package com.example.feature.quiz

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.core.common.UiState
import com.example.core.common.asUiState
import com.example.data.model.QuizResponse
import com.example.data.model.QuizSession
import com.example.data.remote.FunctionsRepository
import com.example.data.remote.QuizRepository
import com.example.data.remote.SubmittedQuizResult
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

class QuizSessionViewModel(
    private val repository: QuizRepository,
    private val functionsRepository: FunctionsRepository,
    private val sessionId: String,
    private val currentUserId: String
) : ViewModel() {

    private val submitIdempotencyKey = UUID.randomUUID().toString()

    val sessionState: StateFlow<UiState<QuizSession?>> = repository.observeSession(sessionId)
        .asUiState("QuizSessionVM", "Failed to load exam session")
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val responses: StateFlow<List<QuizResponse>> = repository.observeSessionResponses(sessionId, currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private var initializedResumeIndex = false

    private val _currentIndex = MutableStateFlow(0)
    val currentIndex: StateFlow<Int> = _currentIndex.asStateFlow()

    private val _remainingSeconds = MutableStateFlow<Long?>(null)
    val remainingSeconds: StateFlow<Long?> = _remainingSeconds.asStateFlow()

    private val _perQuestionRemainingSeconds = MutableStateFlow<Long?>(null)
    val perQuestionRemainingSeconds: StateFlow<Long?> = _perQuestionRemainingSeconds.asStateFlow()

    private val _isSubmitting = MutableStateFlow(false)
    val isSubmitting: StateFlow<Boolean> = _isSubmitting.asStateFlow()

    private val _savingQuestionId = MutableStateFlow<String?>(null)
    val savingQuestionId: StateFlow<String?> = _savingQuestionId.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    private val _submittedResult = MutableStateFlow<SubmittedQuizResult?>(null)
    val submittedResult: StateFlow<SubmittedQuizResult?> = _submittedResult.asStateFlow()

    init {
        viewModelScope.launch {
            sessionState.collect { state ->
                val session = (state as? UiState.Success)?.data ?: return@collect
                if (!initializedResumeIndex && session.questions.isNotEmpty()) {
                    initializedResumeIndex = true
                    if (!session.allowQuestionBackNav && session.currentQuestionIndex > 0L) {
                        val safeResume = session.currentQuestionIndex.toInt().coerceIn(0, session.questions.lastIndex)
                        if (safeResume > _currentIndex.value) {
                            _currentIndex.value = safeResume
                        }
                    }
                }
                val expiresAtMillis = session.expiresAt?.toDate()?.time ?: return@collect
                if (session.status != "in_progress") {
                    _remainingSeconds.value = 0L
                    return@collect
                }
                while (true) {
                    val remMs = expiresAtMillis - System.currentTimeMillis()
                    val left = if (remMs <= 0L) 0L else (remMs + 999L) / 1000L
                    _remainingSeconds.value = left
                    if (remMs <= 0L) {
                        if (!_isSubmitting.value && _submittedResult.value == null) {
                            submitExam()
                        }
                        break
                    }
                    delay(minOf(250L, remMs))
                }
            }
        }

        // DB-persisted per-question countdown when perQuestionSeconds > 0 (never resets on reopen)
        viewModelScope.launch {
            combine(
                sessionState.map { (it as? UiState.Success)?.data },
                _currentIndex
            ) { session, idx -> session to idx }
                .distinctUntilChanged { a, b ->
                    a.first?.id == b.first?.id &&
                        a.first?.status == b.first?.status &&
                        a.first?.perQuestionSeconds == b.first?.perQuestionSeconds &&
                        a.second == b.second
                }
                .collectLatest { (session, idx) ->
                    if (session == null || session.status != "in_progress" || session.perQuestionSeconds <= 0L) {
                        _perQuestionRemainingSeconds.value = null
                        return@collectLatest
                    }
                    val total = session.questions.size
                    if (total <= 0) {
                        _perQuestionRemainingSeconds.value = null
                        return@collectLatest
                    }
                    val idxKey = idx.coerceIn(0, total - 1).toString()
                    val persistedDeadline = session.questionDeadlinesMs[idxKey]?.takeIf { it > 0L }
                    val rawDeadlineMs = persistedDeadline ?: repository.ensureQuestionDeadline(
                        sessionId = session.id,
                        questionIndex = idx,
                        perQuestionSeconds = session.perQuestionSeconds
                    ).getOrElse {
                        System.currentTimeMillis() + (session.perQuestionSeconds * 1000L)
                    }
                    val sheetExpiresMs = session.expiresAt?.toDate()?.time ?: Long.MAX_VALUE
                    val deadlineMs = minOf(rawDeadlineMs, sheetExpiresMs)

                    while (true) {
                        val remMs = deadlineMs - System.currentTimeMillis()
                        val left = if (remMs <= 0L) 0L else (remMs + 999L) / 1000L
                        _perQuestionRemainingSeconds.value = left
                        if (remMs <= 0L) {
                            if (session.autoAdvanceOnQuestionTimeout) {
                                if (idx < total - 1) {
                                    val nextIdx = idx + 1
                                    _currentIndex.value = nextIdx
                                    repository.updateCurrentQuestionIndex(session.id, nextIdx)
                                } else if (!_isSubmitting.value && _submittedResult.value == null) {
                                    submitExam()
                                }
                            }
                            break
                        }
                        delay(minOf(250L, remMs))
                    }
                }
        }
    }

    fun jumpToQuestion(index: Int, total: Int, allowBackNav: Boolean = true) {
        if (total <= 0) return
        val target = index.coerceIn(0, total - 1)
        if (!allowBackNav && target < _currentIndex.value) return
        if (target != _currentIndex.value) {
            _currentIndex.value = target
            viewModelScope.launch {
                repository.updateCurrentQuestionIndex(sessionId, target)
            }
        }
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun selectOption(
        questionId: String,
        option: String,
        answerPolicy: String,
        existingResponse: QuizResponse?
    ) {
        if ((_remainingSeconds.value ?: 1L) <= 0L) return
        if ((_perQuestionRemainingSeconds.value ?: 1L) <= 0L) {
            _feedbackMessage.value = "Time is up for this question."
            return
        }
        if (_isSubmitting.value || _savingQuestionId.value != null) return
        if (answerPolicy == "lock_on_first_select" && existingResponse?.locked == true) {
            _feedbackMessage.value = "Answer is already locked for this question."
            return
        }
        val activeIndex = _currentIndex.value
        viewModelScope.launch {
            _savingQuestionId.value = questionId
            val res = functionsRepository.saveQuizAnswer(
                sessionId = sessionId,
                questionId = questionId,
                selectedOption = option,
                answerPolicy = answerPolicy,
                questionIndex = activeIndex
            )
            _savingQuestionId.value = null
            res.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Failed to save answer"
            }
        }
    }

    fun submitExam() {
        if (_isSubmitting.value || _submittedResult.value != null) return
        viewModelScope.launch {
            _isSubmitting.value = true
            val res = functionsRepository.submitQuiz(sessionId, submitIdempotencyKey)
            _isSubmitting.value = false
            res.onSuccess { submitted ->
                _submittedResult.value = submitted
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Failed to submit exam"
            }
        }
    }
}
