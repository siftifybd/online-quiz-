package com.example.data.remote

import android.content.Context
import com.example.core.security.SecureApiKeyStore
import com.example.data.model.IntegrationStatusItem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.flow.updateAndGet
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okio.ByteString
import java.io.IOException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.util.concurrent.TimeUnit

object GeminiModelCatalog {
    const val DEFAULT_REST_MODEL = "gemini-2.5-flash"
    const val DEFAULT_LIVE_MODEL = "gemini-2.0-flash-live-001"

    val REST_MODELS: List<String> = listOf(
        "gemini-2.5-flash",
        "gemini-2.5-pro",
        "gemini-2.0-flash"
    )

    val LIVE_WEBSOCKET_MODELS: List<String> = listOf(
        "gemini-2.0-flash-live-001",
        "gemini-live-2.5-flash-preview",
        "gemini-2.0-flash-exp"
    )
}

enum class GeminiLiveConnectionState {
    NOT_CONFIGURED,
    IDLE,
    CONNECTING,
    WAITING_SETUP,
    CONNECTED,
    TESTING,
    DISCONNECTED,
    ERROR
}

enum class GeminiLiveErrorCategory {
    NONE,
    AUTH_REQUIRED,
    PERMISSION_DENIED,
    TOKEN_EXPIRED,
    NETWORK_ERROR,
    TIMEOUT,
    MODEL_UNAVAILABLE,
    QUOTA_EXCEEDED,
    PROVIDER_ERROR
}

object GeminiDiagnosticsSanitizer {
    private val googleKeyRegex = Regex("AIza[0-9A-Za-z_\\-]{8,}")
    private val queryKeyRegex = Regex("([?&]key=)[^&\\s\"']+", RegexOption.IGNORE_CASE)
    private val bearerRegex = Regex("(bearer\\s+)[A-Za-z0-9._\\-]+", RegexOption.IGNORE_CASE)

    fun sanitize(raw: String?): String {
        val text = raw?.trim().orEmpty()
        if (text.isBlank()) return ""
        return text
            .replace(googleKeyRegex, "[REDACTED_API_KEY]")
            .replace(queryKeyRegex, "$1[REDACTED]")
            .replace(bearerRegex, "$1[REDACTED]")
    }
}

data class GeminiDiagnosticsSnapshot(
    val liveState: GeminiLiveConnectionState = GeminiLiveConnectionState.NOT_CONFIGURED,
    val restStatus: String = "not_configured",
    val restModel: String = GeminiModelCatalog.DEFAULT_REST_MODEL,
    val liveModel: String = GeminiModelCatalog.DEFAULT_LIVE_MODEL,
    val restLatencyMs: Long = 0L,
    val wsHandshakeRttMs: Long = 0L,
    val wsSetupRttMs: Long = 0L,
    val geminiTextRttMs: Long = 0L,
    val lastCheckedAtMs: Long = 0L,
    val lastCloseCode: Int? = null,
    val lastCloseReason: String = "",
    val errorCategory: GeminiLiveErrorCategory = GeminiLiveErrorCategory.NONE,
    val safeErrorMessage: String = "",
    val restMessage: String = "",
    val lastTextTestPreview: String = "",
    val maskedKeyHint: String = "",
    val reconnectAttempts: Int = 0,
    val hasKeyConfigured: Boolean = false
) {
    fun toSanitizedReport(): String = buildString {
        appendLine("Gemini Diagnostics Report (Sanitized)")
        appendLine("Key Configured: ${if (hasKeyConfigured) "Yes ($maskedKeyHint)" else "No"}")
        appendLine("REST API Status: $restStatus (model=$restModel, latency=${restLatencyMs}ms)")
        if (restMessage.isNotBlank()) {
            appendLine("REST Detail: ${GeminiDiagnosticsSanitizer.sanitize(restMessage)}")
        }
        appendLine("Live WebSocket State: ${liveState.name} (model=$liveModel)")
        appendLine("WS Handshake+Setup RTT: ${wsHandshakeRttMs}ms (Setup frame=${wsSetupRttMs}ms)")
        appendLine("Gemini Text Turn RTT: ${geminiTextRttMs}ms")
        if (lastCloseCode != null) {
            appendLine("Last Close: $lastCloseCode (${GeminiDiagnosticsSanitizer.sanitize(lastCloseReason)})")
        }
        if (errorCategory != GeminiLiveErrorCategory.NONE || safeErrorMessage.isNotBlank()) {
            appendLine("Error Category: ${errorCategory.name}")
            appendLine("Error Message: ${GeminiDiagnosticsSanitizer.sanitize(safeErrorMessage)}")
        }
        if (lastTextTestPreview.isNotBlank()) {
            appendLine("Last Test Preview: ${GeminiDiagnosticsSanitizer.sanitize(lastTextTestPreview.take(120))}")
        }
        append("Checked Epoch Ms: $lastCheckedAtMs")
    }
}

class GeminiLiveManager(
    private val context: Context? = null,
    private val client: OkHttpClient = defaultOkHttpClient()
) {
    private val operationMutex = Mutex()
    private val turnLock = Any()

    private var activeSocket: WebSocket? = null
    private var activeSessionModel: String? = null
    private var activeGeneration: Long = 0L
    private var setupCompleteDeferred: CompletableDeferred<Result<Unit>>? = null
    private var activeTurnDeferred: CompletableDeferred<Result<String>>? = null
    private var activeTurnBuffer: StringBuilder = StringBuilder()

    private val _diagnostics = MutableStateFlow(buildInitialSnapshot())
    val diagnostics: StateFlow<GeminiDiagnosticsSnapshot> = _diagnostics.asStateFlow()

    private fun buildInitialSnapshot(): GeminiDiagnosticsSnapshot {
        val existingKey = SecureApiKeyStore.getKey(context, "gemini")
        val hasKey = !existingKey.isNullOrBlank()
        return GeminiDiagnosticsSnapshot(
            liveState = if (hasKey) GeminiLiveConnectionState.IDLE else GeminiLiveConnectionState.NOT_CONFIGURED,
            restStatus = if (hasKey) "idle" else "not_configured",
            hasKeyConfigured = hasKey,
            maskedKeyHint = existingKey?.let { SecureApiKeyStore.maskedHint(it) }.orEmpty()
        )
    }

    fun refreshKeyStatus(restModel: String? = null, liveModel: String? = null) {
        val existingKey = SecureApiKeyStore.getKey(context, "gemini")
        val hasKey = !existingKey.isNullOrBlank()
        _diagnostics.update { cur ->
            cur.copy(
                hasKeyConfigured = hasKey,
                maskedKeyHint = existingKey?.let { SecureApiKeyStore.maskedHint(it) }.orEmpty(),
                restModel = restModel?.trim()?.takeIf { it.isNotBlank() } ?: cur.restModel,
                liveModel = liveModel?.trim()?.takeIf { it.isNotBlank() } ?: cur.liveModel,
                liveState = if (!hasKey) GeminiLiveConnectionState.NOT_CONFIGURED
                else if (cur.liveState == GeminiLiveConnectionState.NOT_CONFIGURED) GeminiLiveConnectionState.IDLE
                else cur.liveState,
                restStatus = if (!hasKey) "not_configured"
                else if (cur.restStatus == "not_configured") "idle"
                else cur.restStatus
            )
        }
    }

    fun updateModels(restModel: String, liveModel: String) {
        _diagnostics.update { cur ->
            cur.copy(
                restModel = restModel.trim().ifBlank { GeminiModelCatalog.DEFAULT_REST_MODEL },
                liveModel = liveModel.trim().ifBlank { GeminiModelCatalog.DEFAULT_LIVE_MODEL }
            )
        }
    }

    fun syncFromStoredStatus(item: IntegrationStatusItem?) {
        if (item == null) return
        val existingKey = SecureApiKeyStore.getKey(context, "gemini")
        val hasKey = !existingKey.isNullOrBlank()
        _diagnostics.update { cur ->
            cur.copy(
                hasKeyConfigured = hasKey || item.maskedKeyHint.isNotBlank(),
                maskedKeyHint = existingKey?.let { SecureApiKeyStore.maskedHint(it) }
                    ?: item.maskedKeyHint,
                restStatus = item.restStatus.ifBlank {
                    when (item.status.lowercase()) {
                        "connected" -> "connected"
                        "error" -> "error"
                        else -> if (hasKey) "idle" else "not_configured"
                    }
                },
                restModel = item.restModel.ifBlank { item.modelName.ifBlank { cur.restModel } },
                liveModel = item.liveModel.ifBlank { cur.liveModel },
                restLatencyMs = if (item.restLatencyMs > 0L) item.restLatencyMs else item.latencyMs,
                wsHandshakeRttMs = if (item.liveHandshakeMs > 0L) item.liveHandshakeMs else cur.wsHandshakeRttMs,
                geminiTextRttMs = if (item.liveTextLatencyMs > 0L) item.liveTextLatencyMs else cur.geminiTextRttMs,
                lastCheckedAtMs = if (item.checkedAtMs > 0L) item.checkedAtMs else cur.lastCheckedAtMs
            )
        }
    }

    suspend fun connect(
        apiKey: String? = null,
        liveModel: String? = null,
        systemInstruction: String? = null,
        timeoutMs: Long = 15_000L
    ): Result<GeminiDiagnosticsSnapshot> = operationMutex.withLock {
        withContext(Dispatchers.IO) {
            val effectiveKey = resolveKey(apiKey)
            val model = (liveModel?.trim()?.takeIf { it.isNotBlank() }
                ?: _diagnostics.value.liveModel.ifBlank { GeminiModelCatalog.DEFAULT_LIVE_MODEL })
                .removePrefix("models/")

            if (effectiveKey.isNullOrBlank()) {
                val err = IllegalStateException("Gemini API key is not configured on this device.")
                _diagnostics.update {
                    it.copy(
                        liveState = GeminiLiveConnectionState.NOT_CONFIGURED,
                        hasKeyConfigured = false,
                        maskedKeyHint = "",
                        errorCategory = GeminiLiveErrorCategory.AUTH_REQUIRED,
                        safeErrorMessage = err.message.orEmpty(),
                        lastCheckedAtMs = System.currentTimeMillis()
                    )
                }
                return@withContext Result.failure(err)
            }

            closeActiveSocketInternal(code = 1000, reason = "Replacing connection")

            val startNs = System.nanoTime()
            var openedNs = 0L
            val setupDeferred = CompletableDeferred<Result<Unit>>()
            val myGen: Long
            synchronized(turnLock) {
                myGen = ++activeGeneration
                setupCompleteDeferred = setupDeferred
            }

            _diagnostics.update {
                it.copy(
                    liveState = GeminiLiveConnectionState.CONNECTING,
                    liveModel = model,
                    hasKeyConfigured = true,
                    maskedKeyHint = SecureApiKeyStore.maskedHint(effectiveKey),
                    errorCategory = GeminiLiveErrorCategory.NONE,
                    safeErrorMessage = "",
                    lastCloseCode = null,
                    lastCloseReason = ""
                )
            }

            val req = Request.Builder().url(GeminiDirectClient.buildBidiWsUrl(effectiveKey)).build()
            var createdSocket: WebSocket? = null

            try {
                createdSocket = client.newWebSocket(
                    req,
                    object : WebSocketListener() {
                        override fun onOpen(webSocket: WebSocket, response: Response) {
                            if (synchronized(turnLock) { activeGeneration != myGen }) return
                            openedNs = System.nanoTime()
                            _diagnostics.update {
                                it.copy(liveState = GeminiLiveConnectionState.WAITING_SETUP)
                            }
                            val setupJson = GeminiDirectClient.buildBidiSetupPayload(
                                modelName = model,
                                systemInstruction = systemInstruction
                            )
                            val sent = webSocket.send(setupJson)
                            if (!sent) {
                                setupDeferred.complete(
                                    Result.failure(IllegalStateException("Failed to dispatch Gemini Live setup frame"))
                                )
                            }
                        }

                        override fun onMessage(webSocket: WebSocket, text: String) {
                            if (synchronized(turnLock) { activeGeneration != myGen }) return
                            handleIncomingFrame(text, setupDeferred)
                        }

                        override fun onMessage(webSocket: WebSocket, bytes: ByteString) {
                            if (synchronized(turnLock) { activeGeneration != myGen }) return
                            handleIncomingFrame(bytes.utf8(), setupDeferred)
                        }

                        override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                            val httpCode = response?.code
                            val rawMsg = GeminiDiagnosticsSanitizer.sanitize(
                                listOfNotNull(t.message, httpCode?.let { "HTTP $it" }).joinToString(" • ")
                            ).ifBlank { "WebSocket connection failed" }
                            val cat = classifyError(rawMsg, t, httpCode = httpCode, closeCode = null)
                            val ex = IllegalStateException(rawMsg, t)

                            val stillActive = synchronized(turnLock) {
                                if (activeGeneration != myGen) return@synchronized false
                                if (activeSocket === webSocket) {
                                    activeSocket = null
                                    activeSessionModel = null
                                }
                                if (!setupDeferred.isCompleted) {
                                    setupDeferred.complete(Result.failure(ex))
                                }
                                activeTurnDeferred?.let { turnDef ->
                                    if (!turnDef.isCompleted) turnDef.complete(Result.failure(ex))
                                }
                                activeTurnDeferred = null
                                true
                            }
                            if (!stillActive) return
                            _diagnostics.update {
                                it.copy(
                                    liveState = GeminiLiveConnectionState.ERROR,
                                    errorCategory = cat,
                                    safeErrorMessage = rawMsg,
                                    lastCheckedAtMs = System.currentTimeMillis()
                                )
                            }
                        }

                        override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                            val cleanReason = GeminiDiagnosticsSanitizer.sanitize(reason)
                            val closeSummary = buildString {
                                append("WebSocket closed ($code)")
                                if (cleanReason.isNotBlank()) append(": $cleanReason")
                            }
                            val cat = classifyError(cleanReason, closeCode = code)

                            val stillActive = synchronized(turnLock) {
                                if (activeGeneration != myGen) return@synchronized false
                                if (activeSocket === webSocket) {
                                    activeSocket = null
                                    activeSessionModel = null
                                }
                                if (!setupDeferred.isCompleted) {
                                    setupDeferred.complete(Result.failure(IllegalStateException(closeSummary)))
                                }
                                activeTurnDeferred?.let { turnDef ->
                                    if (!turnDef.isCompleted) {
                                        val collected = activeTurnBuffer.toString().trim()
                                        if (collected.isNotBlank() && code == 1000) {
                                            turnDef.complete(Result.success(collected))
                                        } else {
                                            turnDef.complete(Result.failure(IllegalStateException(closeSummary)))
                                        }
                                    }
                                }
                                activeTurnDeferred = null
                                true
                            }
                            if (!stillActive) return

                            _diagnostics.update { cur ->
                                val isAbnormal = code != 1000 && code != 1001
                                cur.copy(
                                    liveState = if (isAbnormal) GeminiLiveConnectionState.ERROR else GeminiLiveConnectionState.DISCONNECTED,
                                    lastCloseCode = code,
                                    lastCloseReason = cleanReason,
                                    errorCategory = if (isAbnormal) cat else cur.errorCategory,
                                    safeErrorMessage = if (isAbnormal) closeSummary else cur.safeErrorMessage,
                                    lastCheckedAtMs = System.currentTimeMillis()
                                )
                            }
                        }
                    }
                )

                synchronized(turnLock) {
                    if (activeGeneration == myGen) {
                        activeSocket = createdSocket
                        activeSessionModel = model
                    }
                }

                val setupOutcome = withTimeoutOrNull(timeoutMs) { setupDeferred.await() }
                if (setupOutcome == null) {
                    closeActiveSocketInternal(1000, "Setup timeout")
                    val msg = "Gemini Live setup timed out after ${timeoutMs / 1000}s"
                    _diagnostics.update {
                        it.copy(
                            liveState = GeminiLiveConnectionState.ERROR,
                            errorCategory = GeminiLiveErrorCategory.TIMEOUT,
                            safeErrorMessage = msg,
                            lastCheckedAtMs = System.currentTimeMillis()
                        )
                    }
                    return@withContext Result.failure(IllegalStateException(msg))
                }

                if (setupOutcome.isFailure) {
                    val err = setupOutcome.exceptionOrNull() ?: IllegalStateException("Setup failed")
                    val safeMsg = GeminiDiagnosticsSanitizer.sanitize(err.message)
                    val cat = classifyError(safeMsg, err)
                    closeActiveSocketInternal(1000, "Setup failed")
                    _diagnostics.update {
                        it.copy(
                            liveState = GeminiLiveConnectionState.ERROR,
                            errorCategory = cat,
                            safeErrorMessage = safeMsg,
                            lastCheckedAtMs = System.currentTimeMillis()
                        )
                    }
                    return@withContext Result.failure(IllegalStateException(safeMsg, err))
                }

                val totalMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNs).coerceAtLeast(1L)
                val setupOnlyMs = if (openedNs > 0L) {
                    TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - openedNs).coerceAtLeast(1L)
                } else totalMs

                val updated = _diagnostics.updateAndGet {
                    it.copy(
                        liveState = GeminiLiveConnectionState.CONNECTED,
                        liveModel = model,
                        wsHandshakeRttMs = totalMs,
                        wsSetupRttMs = setupOnlyMs,
                        errorCategory = GeminiLiveErrorCategory.NONE,
                        safeErrorMessage = "",
                        reconnectAttempts = 0,
                        lastCheckedAtMs = System.currentTimeMillis()
                    )
                }
                Result.success(updated)
            } catch (e: CancellationException) {
                closeActiveSocketInternal(1000, "Cancelled")
                throw e
            } catch (e: Exception) {
                closeActiveSocketInternal(1000, "Connect exception")
                val safeMsg = GeminiDiagnosticsSanitizer.sanitize(e.message).ifBlank { "WebSocket connect error" }
                val cat = classifyError(safeMsg, e)
                _diagnostics.update {
                    it.copy(
                        liveState = GeminiLiveConnectionState.ERROR,
                        errorCategory = cat,
                        safeErrorMessage = safeMsg,
                        lastCheckedAtMs = System.currentTimeMillis()
                    )
                }
                Result.failure(IllegalStateException(safeMsg, e))
            }
        }
    }

    private fun handleIncomingFrame(
        rawText: String,
        setupDeferred: CompletableDeferred<Result<Unit>>
    ) {
        val parsed = GeminiDirectClient.parseBidiServerMessage(rawText)
        if (!parsed.errorMessage.isNullOrBlank()) {
            val safeErr = GeminiDiagnosticsSanitizer.sanitize(parsed.errorMessage)
            val err = IllegalStateException(safeErr)
            synchronized(turnLock) {
                if (!setupDeferred.isCompleted) {
                    setupDeferred.complete(Result.failure(err))
                }
                activeTurnDeferred?.let { td ->
                    if (!td.isCompleted) td.complete(Result.failure(err))
                }
                activeTurnDeferred = null
            }
            return
        }
        if (parsed.setupComplete && !setupDeferred.isCompleted) {
            setupDeferred.complete(Result.success(Unit))
        }
        if (parsed.textChunk.isNotEmpty()) {
            synchronized(turnLock) {
                activeTurnBuffer.append(parsed.textChunk)
            }
        }
        if (parsed.turnComplete) {
            synchronized(turnLock) {
                val td = activeTurnDeferred
                val out = activeTurnBuffer.toString().trim()
                if (td != null && !td.isCompleted) {
                    if (out.isNotBlank()) {
                        td.complete(Result.success(out))
                    } else {
                        td.complete(Result.failure(IllegalStateException("Gemini Live returned an empty text turn")))
                    }
                }
                activeTurnDeferred = null
            }
        }
    }

    suspend fun disconnect(reason: String = "Disconnected by admin") {
        operationMutex.withLock {
            closeActiveSocketInternal(1000, reason)
            val hasKey = !SecureApiKeyStore.getKey(context, "gemini").isNullOrBlank()
            _diagnostics.update {
                it.copy(
                    liveState = if (hasKey) GeminiLiveConnectionState.DISCONNECTED else GeminiLiveConnectionState.NOT_CONFIGURED,
                    lastCloseCode = 1000,
                    lastCloseReason = reason,
                    lastCheckedAtMs = System.currentTimeMillis()
                )
            }
        }
    }

    suspend fun reconnect(
        apiKey: String? = null,
        liveModel: String? = null
    ): Result<GeminiDiagnosticsSnapshot> {
        val attempts = _diagnostics.value.reconnectAttempts
        if (attempts >= MAX_RECONNECT_ATTEMPTS) {
            return Result.failure(
                IllegalStateException("Bounded reconnect limit ($MAX_RECONNECT_ATTEMPTS attempts) reached. Verify API key or network and connect again.")
            )
        }
        _diagnostics.update { it.copy(reconnectAttempts = attempts + 1) }
        return connect(apiKey = apiKey, liveModel = liveModel)
    }

    /**
     * Measures genuine WebSocket upgrade + Gemini `setupComplete` handshake latency
     * without requesting LLM token generation.
     */
    suspend fun runSocketHandshakePingCheck(
        apiKey: String? = null,
        liveModel: String? = null
    ): Result<Long> {
        val snapRes = connect(apiKey = apiKey, liveModel = liveModel)
        return snapRes.map { it.wsHandshakeRttMs }
    }

    suspend fun runTextTest(
        prompt: String = "Respond with exactly one word: READY",
        apiKey: String? = null,
        liveModel: String? = null
    ): Result<GeminiGenerationOutput> = generateTextTurn(
        prompt = prompt,
        systemInstruction = null,
        apiKey = apiKey,
        liveModel = liveModel,
        timeoutMs = 20_000L
    )

    suspend fun generateTextTurn(
        prompt: String,
        systemInstruction: String? = null,
        apiKey: String? = null,
        liveModel: String? = null,
        timeoutMs: Long = 35_000L
    ): Result<GeminiGenerationOutput> {
        val effectiveModel = (liveModel?.trim()?.takeIf { it.isNotBlank() }
            ?: _diagnostics.value.liveModel.ifBlank { GeminiModelCatalog.DEFAULT_LIVE_MODEL })
            .removePrefix("models/")

        val needReconnect = synchronized(turnLock) {
            activeSocket == null ||
                activeSessionModel != effectiveModel ||
                !systemInstruction.isNullOrBlank()
        }
        if (needReconnect) {
            val connRes = connect(
                apiKey = apiKey,
                liveModel = effectiveModel,
                systemInstruction = systemInstruction
            )
            if (connRes.isFailure) {
                return Result.failure(connRes.exceptionOrNull() ?: IllegalStateException("Live WebSocket unavailable"))
            }
        }

        return operationMutex.withLock {
            withContext(Dispatchers.IO) {
                val socket = synchronized(turnLock) { activeSocket }
                if (socket == null) {
                    return@withContext Result.failure(IllegalStateException("Gemini Live WebSocket is not connected"))
                }

                val turnDeferred = CompletableDeferred<Result<String>>()
                synchronized(turnLock) {
                    activeTurnBuffer = StringBuilder()
                    activeTurnDeferred = turnDeferred
                }
                _diagnostics.update { it.copy(liveState = GeminiLiveConnectionState.TESTING) }

                val turnStartNs = System.nanoTime()
                val sent = socket.send(GeminiDirectClient.buildBidiClientContentPayload(prompt))
                if (!sent) {
                    synchronized(turnLock) { activeTurnDeferred = null }
                    val err = IllegalStateException("Failed to send prompt frame to Gemini Live socket")
                    _diagnostics.update {
                        it.copy(
                            liveState = GeminiLiveConnectionState.ERROR,
                            errorCategory = GeminiLiveErrorCategory.NETWORK_ERROR,
                            safeErrorMessage = err.message.orEmpty(),
                            lastCheckedAtMs = System.currentTimeMillis()
                        )
                    }
                    return@withContext Result.failure(err)
                }

                val awaited = withTimeoutOrNull(timeoutMs) { turnDeferred.await() }
                if (awaited == null) {
                    synchronized(turnLock) { activeTurnDeferred = null }
                    val msg = "Gemini Live turn timed out after ${timeoutMs / 1000}s"
                    _diagnostics.update {
                        it.copy(
                            liveState = GeminiLiveConnectionState.ERROR,
                            errorCategory = GeminiLiveErrorCategory.TIMEOUT,
                            safeErrorMessage = msg,
                            lastCheckedAtMs = System.currentTimeMillis()
                        )
                    }
                    return@withContext Result.failure(IllegalStateException(msg))
                }

                val rttMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - turnStartNs).coerceAtLeast(1L)
                awaited.fold(
                    onSuccess = { replyText ->
                        _diagnostics.update {
                            it.copy(
                                liveState = GeminiLiveConnectionState.CONNECTED,
                                geminiTextRttMs = rttMs,
                                lastTextTestPreview = GeminiDiagnosticsSanitizer.sanitize(replyText.take(180)),
                                errorCategory = GeminiLiveErrorCategory.NONE,
                                safeErrorMessage = "",
                                lastCheckedAtMs = System.currentTimeMillis()
                            )
                        }
                        Result.success(
                            GeminiGenerationOutput(
                                text = replyText,
                                modelUsed = effectiveModel,
                                transport = "WebSocket"
                            )
                        )
                    },
                    onFailure = { err ->
                        val safeErr = GeminiDiagnosticsSanitizer.sanitize(err.message)
                        val cat = classifyError(safeErr, err)
                        _diagnostics.update {
                            it.copy(
                                liveState = GeminiLiveConnectionState.ERROR,
                                geminiTextRttMs = rttMs,
                                errorCategory = cat,
                                safeErrorMessage = safeErr,
                                lastCheckedAtMs = System.currentTimeMillis()
                            )
                        }
                        Result.failure(IllegalStateException(safeErr, err))
                    }
                )
            }
        }
    }

    suspend fun testRestConnection(
        apiKey: String? = null,
        restModel: String? = null
    ): Result<String> = withContext(Dispatchers.IO) {
        val effectiveKey = resolveKey(apiKey)
        val model = (restModel?.trim()?.takeIf { it.isNotBlank() }
            ?: _diagnostics.value.restModel.ifBlank { GeminiModelCatalog.DEFAULT_REST_MODEL })
            .removePrefix("models/")

        if (effectiveKey.isNullOrBlank()) {
            _diagnostics.update {
                it.copy(
                    restStatus = "not_configured",
                    restModel = model,
                    hasKeyConfigured = false,
                    restMessage = "Gemini API key is not configured.",
                    lastCheckedAtMs = System.currentTimeMillis()
                )
            }
            return@withContext Result.failure(IllegalStateException("Gemini API key is not configured."))
        }

        _diagnostics.update {
            it.copy(
                restStatus = "testing",
                restModel = model,
                hasKeyConfigured = true,
                maskedKeyHint = SecureApiKeyStore.maskedHint(effectiveKey)
            )
        }

        val startNs = System.nanoTime()
        val res = GeminiDirectClient.callGenerateContent(
            apiKey = effectiveKey,
            modelName = model,
            prompt = "Respond with exactly one word: READY",
            responseMimeType = "text/plain"
        )
        val latencyMs = TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNs).coerceAtLeast(1L)
        res.fold(
            onSuccess = { reply ->
                val clean = GeminiDiagnosticsSanitizer.sanitize(reply.take(80))
                _diagnostics.update {
                    it.copy(
                        restStatus = "connected",
                        restModel = model,
                        restLatencyMs = latencyMs,
                        restMessage = "HTTP 200 OK ($clean) • ${latencyMs}ms",
                        lastCheckedAtMs = System.currentTimeMillis()
                    )
                }
                Result.success("connected (${latencyMs}ms)")
            },
            onFailure = { err ->
                val safeMsg = GeminiDiagnosticsSanitizer.sanitize(err.message).ifBlank { "REST check failed" }
                _diagnostics.update {
                    it.copy(
                        restStatus = "error",
                        restModel = model,
                        restLatencyMs = latencyMs,
                        restMessage = safeMsg,
                        lastCheckedAtMs = System.currentTimeMillis()
                    )
                }
                Result.failure(IllegalStateException(safeMsg, err))
            }
        )
    }

    suspend fun saveKeyAndValidate(
        apiKey: String?,
        restModel: String,
        liveModel: String
    ): Result<GeminiDiagnosticsSnapshot> {
        val candidateKey = apiKey?.trim()?.takeIf { it.isNotBlank() }
            ?: SecureApiKeyStore.getKey(context, "gemini")
        if (candidateKey.isNullOrBlank()) {
            val err = IllegalStateException("Enter a Gemini API key first.")
            _diagnostics.update {
                it.copy(
                    liveState = GeminiLiveConnectionState.NOT_CONFIGURED,
                    restStatus = "not_configured",
                    errorCategory = GeminiLiveErrorCategory.AUTH_REQUIRED,
                    safeErrorMessage = err.message.orEmpty()
                )
            }
            return Result.failure(err)
        }

        val restRes = testRestConnection(apiKey = candidateKey, restModel = restModel)
        val textRes = runTextTest(
            prompt = "Respond with exactly one word: READY",
            apiKey = candidateKey,
            liveModel = liveModel
        )

        val anySucceeded = restRes.isSuccess || textRes.isSuccess
        if (anySucceeded) {
            SecureApiKeyStore.saveKey(context, "gemini", candidateKey)
            val updated = _diagnostics.updateAndGet {
                it.copy(
                    hasKeyConfigured = true,
                    maskedKeyHint = SecureApiKeyStore.maskedHint(candidateKey),
                    lastCheckedAtMs = System.currentTimeMillis()
                )
            }
            return Result.success(updated)
        }

        val failureErr = textRes.exceptionOrNull()
            ?: restRes.exceptionOrNull()
            ?: IllegalStateException("Gemini API key validation failed")
        return Result.failure(failureErr)
    }

    suspend fun clearKeyAndDisconnect() {
        operationMutex.withLock {
            closeActiveSocketInternal(1000, "Key cleared")
            SecureApiKeyStore.removeKey(context, "gemini")
            _diagnostics.update {
                GeminiDiagnosticsSnapshot(
                    liveState = GeminiLiveConnectionState.NOT_CONFIGURED,
                    restStatus = "not_configured",
                    restModel = it.restModel,
                    liveModel = it.liveModel,
                    hasKeyConfigured = false,
                    maskedKeyHint = "",
                    lastCheckedAtMs = System.currentTimeMillis()
                )
            }
        }
    }

    private fun resolveKey(overrideKey: String?): String? =
        overrideKey?.trim()?.takeIf { it.isNotBlank() }
            ?: SecureApiKeyStore.getKey(context, "gemini")?.trim()?.takeIf { it.isNotBlank() }

    private fun closeActiveSocketInternal(code: Int, reason: String) {
        val sock: WebSocket?
        synchronized(turnLock) {
            sock = activeSocket
            activeSocket = null
            activeSessionModel = null
            setupCompleteDeferred?.takeIf { !it.isCompleted }?.cancel()
            setupCompleteDeferred = null
            activeTurnDeferred?.takeIf { !it.isCompleted }?.cancel()
            activeTurnDeferred = null
        }
        runCatching { sock?.close(code, reason.take(60)) }
    }

    internal fun classifyError(
        message: String?,
        throwable: Throwable? = null,
        httpCode: Int? = null,
        closeCode: Int? = null
    ): GeminiLiveErrorCategory {
        val lower = message.orEmpty().lowercase()
        return when {
            throwable is UnknownHostException -> GeminiLiveErrorCategory.NETWORK_ERROR
            throwable is SocketTimeoutException || lower.contains("timed out") || lower.contains("timeout") ->
                GeminiLiveErrorCategory.TIMEOUT
            lower.contains("not configured") || lower.contains("missing api key") || httpCode == 401 || lower.contains("unauthenticated") ->
                GeminiLiveErrorCategory.AUTH_REQUIRED
            lower.contains("expired") -> GeminiLiveErrorCategory.TOKEN_EXPIRED
            httpCode == 403 || lower.contains("permission_denied") || lower.contains("api key not valid") || lower.contains("invalid api key") ->
                GeminiLiveErrorCategory.PERMISSION_DENIED
            httpCode == 429 || lower.contains("quota") || lower.contains("resource_exhausted") || lower.contains("rate limit") ->
                GeminiLiveErrorCategory.QUOTA_EXCEEDED
            httpCode == 404 || lower.contains("not found for api version") || lower.contains("invalid model") ||
                lower.contains("model is not supported") || (closeCode == 1008 && lower.contains("model")) ->
                GeminiLiveErrorCategory.MODEL_UNAVAILABLE
            throwable is IOException || lower.contains("unable to resolve host") || lower.contains("failed to connect") ||
                lower.contains("network") || lower.contains("socket closed") ->
                GeminiLiveErrorCategory.NETWORK_ERROR
            else -> GeminiLiveErrorCategory.PROVIDER_ERROR
        }
    }

    companion object {
        const val MAX_RECONNECT_ATTEMPTS = 3

        private fun defaultOkHttpClient(): OkHttpClient = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(45, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .pingInterval(15, TimeUnit.SECONDS)
            .build()
    }
}
