package com.example.data.remote

import com.example.data.model.AdminSolvedQuestionItem
import com.example.data.model.AdminSolvedSingleQuestion
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okio.ByteString
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

object ImgBbDirectClient {
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    // 1x1 transparent PNG used solely for live API key verification
    private const val PING_PNG_BASE64 =
        "iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mNkYAAAAAYAAjCB0C8AAAAASUVORK5CYII="

    suspend fun testConnection(apiKey: String): Result<String> = withContext(Dispatchers.IO) {
        uploadImage(apiKey = apiKey, base64Image = PING_PNG_BASE64, name = "onlinequiz_ping")
            .map { "connected" }
    }

    suspend fun uploadImage(
        apiKey: String,
        base64Image: String,
        name: String = "onlinequiz_upload"
    ): Result<String> = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        if (cleanKey.isBlank()) {
            return@withContext Result.failure(IllegalStateException("ImgBB API key is not configured."))
        }
        try {
            val form = MultipartBody.Builder()
                .setType(MultipartBody.FORM)
                .addFormDataPart("key", cleanKey)
                .addFormDataPart("image", base64Image)
                .addFormDataPart("name", name.take(48))
                .build()
            val req = Request.Builder()
                .url("https://api.imgbb.com/1/upload")
                .post(form)
                .build()
            client.newCall(req).execute().use { resp ->
                val bodyStr = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    val msg = runCatching {
                        JSONObject(bodyStr).optJSONObject("error")?.optString("message")
                    }.getOrNull()
                    return@withContext Result.failure(
                        IllegalStateException(msg?.takeIf { it.isNotBlank() } ?: "ImgBB error (${resp.code})")
                    )
                }
                val json = JSONObject(bodyStr)
                val data = json.optJSONObject("data")
                val url = data?.optString("display_url")?.takeIf { it.isNotBlank() }
                    ?: data?.optString("url")?.takeIf { it.isNotBlank() }
                if (url.isNullOrBlank()) {
                    Result.failure(IllegalStateException("ImgBB did not return a hosted image URL"))
                } else {
                    Result.success(url)
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}

data class GeminiGenerationOutput(
    val text: String,
    val modelUsed: String,
    val transport: String
)

data class BidiMessageParseResult(
    val setupComplete: Boolean = false,
    val turnComplete: Boolean = false,
    val textChunk: String = "",
    val errorMessage: String? = null
)

object GeminiDirectClient {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private const val BIDI_WS_ENDPOINT =
        "wss://generativelanguage.googleapis.com/ws/google.ai.generativelanguage.v1beta.GenerativeService.BidiGenerateContent"

    val LIVE_WEBSOCKET_MODELS: List<String> = GeminiModelCatalog.LIVE_WEBSOCKET_MODELS

    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .pingInterval(15, TimeUnit.SECONDS)
        .build()

    internal fun buildBidiWsUrl(apiKey: String): String {
        val encodedKey = URLEncoder.encode(apiKey.trim(), "UTF-8")
        return "$BIDI_WS_ENDPOINT?key=$encodedKey"
    }

    internal fun buildBidiSetupPayload(
        modelName: String,
        systemInstruction: String? = null,
        temperature: Double = 0.4
    ): String {
        val normalizedModel = modelName.trim().removePrefix("models/")
        val setup = JSONObject().apply {
            put("model", "models/$normalizedModel")
            put(
                "generationConfig",
                JSONObject().apply {
                    put("responseModalities", JSONArray().put("TEXT"))
                    put("temperature", temperature)
                }
            )
            val cleanSystem = systemInstruction?.trim().orEmpty()
            if (cleanSystem.isNotBlank()) {
                put(
                    "systemInstruction",
                    JSONObject().put(
                        "parts",
                        JSONArray().put(JSONObject().put("text", cleanSystem))
                    )
                )
            }
        }
        return JSONObject().put("setup", setup).toString()
    }

    internal fun buildBidiClientContentPayload(prompt: String): String {
        val part = JSONObject().put("text", prompt)
        val turn = JSONObject().apply {
            put("role", "user")
            put("parts", JSONArray().put(part))
        }
        val clientContent = JSONObject().apply {
            put("turns", JSONArray().put(turn))
            put("turnComplete", true)
        }
        return JSONObject().put("clientContent", clientContent).toString()
    }

    internal fun parseBidiServerMessage(rawJson: String): BidiMessageParseResult {
        val trimmed = rawJson.trim()
        if (trimmed.isBlank()) return BidiMessageParseResult()
        return runCatching {
            val root = JSONObject(trimmed)
            val errorObj = root.optJSONObject("error")
            if (errorObj != null) {
                val msg = errorObj.optString("message").ifBlank {
                    errorObj.optString("status").ifBlank { "Gemini Live WebSocket error" }
                }
                return@runCatching BidiMessageParseResult(errorMessage = msg)
            }
            val setupDone = root.has("setupComplete")
            val serverContent = root.optJSONObject("serverContent")
            val partsText = StringBuilder()
            val modelTurn = serverContent?.optJSONObject("modelTurn")
            val parts = modelTurn?.optJSONArray("parts")
            if (parts != null) {
                for (i in 0 until parts.length()) {
                    val partObj = parts.optJSONObject(i) ?: continue
                    val t = partObj.optString("text")
                    if (t.isNotEmpty()) partsText.append(t)
                }
            }
            val turnDone = serverContent?.optBoolean("turnComplete", false) == true ||
                serverContent?.optBoolean("generationComplete", false) == true
            BidiMessageParseResult(
                setupComplete = setupDone,
                turnComplete = turnDone,
                textChunk = partsText.toString(),
                errorMessage = null
            )
        }.getOrElse {
            BidiMessageParseResult(
                setupComplete = trimmed.contains("setupComplete"),
                turnComplete = trimmed.contains("turnComplete"),
                textChunk = ""
            )
        }
    }

    internal fun extractJsonObject(raw: String): String {
        val stripped = raw.trim()
            .removePrefix("```json")
            .removePrefix("```JSON")
            .removePrefix("```")
            .removeSuffix("```")
            .trim()
        val firstBrace = stripped.indexOf('{')
        val lastBrace = stripped.lastIndexOf('}')
        if (firstBrace >= 0 && lastBrace > firstBrace) {
            return stripped.substring(firstBrace, lastBrace + 1)
        }
        return stripped
    }

    /**
     * Tests real-time Gemini Bidi WebSocket round-trip AND REST generateContent independently.
     */
    suspend fun testConnection(
        apiKey: String,
        modelName: String = GeminiModelCatalog.DEFAULT_REST_MODEL,
        liveModelName: String = GeminiModelCatalog.DEFAULT_LIVE_MODEL
    ): Result<String> = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        if (cleanKey.isBlank()) {
            return@withContext Result.failure(IllegalStateException("Gemini API key is not configured."))
        }
        val effectiveLive = liveModelName.ifBlank { GeminiModelCatalog.DEFAULT_LIVE_MODEL }
        val wsCheck = callGenerateViaWebSocket(
            apiKey = cleanKey,
            prompt = "Respond with exactly one word: READY",
            preferredLiveModel = effectiveLive,
            timeoutMs = 12_000L
        )
        val restModel = if (modelName.contains("live", ignoreCase = true)) {
            GeminiModelCatalog.DEFAULT_REST_MODEL
        } else {
            modelName.ifBlank { GeminiModelCatalog.DEFAULT_REST_MODEL }
        }
        val restCheck = callGenerateContent(
            apiKey = cleanKey,
            modelName = restModel,
            prompt = "Respond with exactly one word: READY",
            responseMimeType = "text/plain"
        )
        when {
            wsCheck.isSuccess && restCheck.isSuccess -> {
                Result.success("connected (WebSocket Live + REST)")
            }
            wsCheck.isSuccess -> {
                Result.success("connected (WebSocket Live: ${wsCheck.getOrThrow().modelUsed})")
            }
            restCheck.isSuccess -> {
                Result.success("connected (REST: $restModel; Live WS unavailable)")
            }
            else -> {
                Result.failure(
                    IllegalStateException(
                        GeminiDiagnosticsSanitizer.sanitize(
                            wsCheck.exceptionOrNull()?.message
                                ?: restCheck.exceptionOrNull()?.message
                                ?: "Gemini API error"
                        )
                    )
                )
            }
        }
    }

    /**
     * Verifies real-time Gemini Multimodal Live WebSocket connectivity (`BidiGenerateContent`).
     */
    suspend fun testWebSocketSetup(
        apiKey: String,
        liveModel: String = GeminiModelCatalog.DEFAULT_LIVE_MODEL
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        if (cleanKey.isBlank()) return@withContext Result.failure(IllegalStateException("Missing API key"))
        val res = callGenerateViaWebSocket(
            apiKey = cleanKey,
            prompt = "READY",
            preferredLiveModel = liveModel,
            timeoutMs = 10_000L
        )
        Result.success(res.isSuccess)
    }

    suspend fun callGenerateViaWebSocket(
        apiKey: String,
        prompt: String,
        preferredLiveModel: String? = null,
        systemInstruction: String? = null,
        timeoutMs: Long = 35_000L
    ): Result<GeminiGenerationOutput> = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        if (cleanKey.isBlank()) {
            return@withContext Result.failure(IllegalStateException("Gemini API key is not configured."))
        }
        val targetModel = preferredLiveModel?.trim()?.takeIf { it.isNotBlank() }
            ?: GeminiModelCatalog.DEFAULT_LIVE_MODEL

        executeSingleWebSocketTurn(
            apiKey = cleanKey,
            liveModel = targetModel,
            prompt = prompt,
            systemInstruction = systemInstruction,
            timeoutMs = timeoutMs
        )
    }

    private suspend fun executeSingleWebSocketTurn(
        apiKey: String,
        liveModel: String,
        prompt: String,
        systemInstruction: String?,
        timeoutMs: Long
    ): Result<GeminiGenerationOutput> {
        val deferred = CompletableDeferred<Result<GeminiGenerationOutput>>()
        val req = Request.Builder().url(buildBidiWsUrl(apiKey)).build()
        val textBuffer = StringBuilder()
        var promptDispatched = false
        var socket: WebSocket? = null

        fun handleFrame(rawText: String, webSocket: WebSocket) {
            val parsed = parseBidiServerMessage(rawText)
            if (!parsed.errorMessage.isNullOrBlank()) {
                if (!deferred.isCompleted) {
                    deferred.complete(
                        Result.failure(IllegalStateException(GeminiDiagnosticsSanitizer.sanitize(parsed.errorMessage)))
                    )
                }
                webSocket.close(1000, "Error")
                return
            }
            if (parsed.textChunk.isNotEmpty()) {
                synchronized(textBuffer) {
                    textBuffer.append(parsed.textChunk)
                }
            }
            if (parsed.setupComplete && !promptDispatched) {
                promptDispatched = true
                val sent = webSocket.send(buildBidiClientContentPayload(prompt))
                if (!sent && !deferred.isCompleted) {
                    deferred.complete(Result.failure(IllegalStateException("Failed to send prompt over WebSocket")))
                    webSocket.close(1000, "Send failed")
                }
            }
            if (parsed.turnComplete) {
                val collected = synchronized(textBuffer) { textBuffer.toString().trim() }
                if (!deferred.isCompleted) {
                    if (collected.isNotBlank()) {
                        deferred.complete(
                            Result.success(
                                GeminiGenerationOutput(
                                    text = collected,
                                    modelUsed = liveModel,
                                    transport = "WebSocket"
                                )
                            )
                        )
                    } else {
                        deferred.complete(Result.failure(IllegalStateException("Gemini WebSocket returned empty text")))
                    }
                }
                webSocket.close(1000, "Done")
            }
        }

        return try {
            socket = client.newWebSocket(
                req,
                object : WebSocketListener() {
                    override fun onOpen(webSocket: WebSocket, response: Response) {
                        val setupJson = buildBidiSetupPayload(
                            modelName = liveModel,
                            systemInstruction = systemInstruction
                        )
                        val sent = webSocket.send(setupJson)
                        if (!sent && !deferred.isCompleted) {
                            deferred.complete(Result.failure(IllegalStateException("Failed to send WebSocket setup")))
                            webSocket.close(1000, "Setup send failed")
                        }
                    }

                    override fun onMessage(webSocket: WebSocket, text: String) {
                        handleFrame(text, webSocket)
                    }

                    override fun onMessage(webSocket: WebSocket, bytes: ByteString) {
                        handleFrame(bytes.utf8(), webSocket)
                    }

                    override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                        if (!deferred.isCompleted) {
                            val httpInfo = response?.code?.let { " (HTTP $it)" }.orEmpty()
                            deferred.complete(
                                Result.failure(
                                    IllegalStateException(
                                        GeminiDiagnosticsSanitizer.sanitize((t.message ?: "WebSocket failure") + httpInfo),
                                        t
                                    )
                                )
                            )
                        }
                    }

                    override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                        if (!deferred.isCompleted) {
                            val collected = synchronized(textBuffer) { textBuffer.toString().trim() }
                            if (collected.isNotBlank()) {
                                deferred.complete(
                                    Result.success(
                                        GeminiGenerationOutput(
                                            text = collected,
                                            modelUsed = liveModel,
                                            transport = "WebSocket"
                                        )
                                    )
                                )
                            } else {
                                deferred.complete(
                                    Result.failure(
                                        IllegalStateException(
                                            GeminiDiagnosticsSanitizer.sanitize(
                                                "WebSocket closed ($code): ${reason.ifBlank { "no response" }}"
                                            )
                                        )
                                    )
                                )
                            }
                        }
                    }
                }
            )
            val result = withTimeoutOrNull(timeoutMs) { deferred.await() }
                ?: Result.failure(IllegalStateException("Gemini WebSocket timed out after ${timeoutMs / 1000}s"))
            runCatching { socket.close(1000, "Finished") }
            result
        } catch (e: Exception) {
            runCatching { socket?.close(1000, "Error") }
            Result.failure(IllegalStateException(GeminiDiagnosticsSanitizer.sanitize(e.message), e))
        }
    }

    private suspend fun generateWithWebSocketFirst(
        apiKey: String,
        restModelName: String,
        liveModelName: String,
        prompt: String,
        responseMimeType: String,
        systemInstruction: String? = null,
        preferWebSocket: Boolean = true
    ): Result<GeminiGenerationOutput> {
        if (preferWebSocket) {
            val wsRes = callGenerateViaWebSocket(
                apiKey = apiKey,
                prompt = prompt,
                preferredLiveModel = liveModelName,
                systemInstruction = systemInstruction
            )
            if (wsRes.isSuccess) {
                val out = wsRes.getOrThrow()
                if (responseMimeType != "application/json") {
                    return Result.success(out)
                }
                val candidateJson = extractJsonObject(out.text)
                val validJson = runCatching { JSONObject(candidateJson) }.isSuccess
                if (validJson) {
                    return Result.success(out.copy(text = candidateJson))
                }
            }
        }
        val effectiveRestModel = if (restModelName.contains("live", ignoreCase = true)) {
            GeminiModelCatalog.DEFAULT_REST_MODEL
        } else {
            restModelName.ifBlank { GeminiModelCatalog.DEFAULT_REST_MODEL }
        }
        return callGenerateContent(
            apiKey = apiKey,
            modelName = effectiveRestModel,
            prompt = prompt,
            responseMimeType = responseMimeType,
            systemInstruction = systemInstruction
        ).map { text ->
            GeminiGenerationOutput(
                text = if (responseMimeType == "application/json") extractJsonObject(text) else text,
                modelUsed = effectiveRestModel,
                transport = "REST fallback"
            )
        }
    }

    suspend fun generateQuizQuestions(
        apiKey: String,
        topic: String,
        difficulty: String,
        language: String,
        questionCount: Int,
        modelName: String = GeminiModelCatalog.DEFAULT_REST_MODEL,
        liveModelName: String = GeminiModelCatalog.DEFAULT_LIVE_MODEL,
        systemPrefix: String = "",
        requireExplanations: Boolean = true
    ): Result<Pair<List<AdminSolvedQuestionItem>, String>> = withContext(Dispatchers.IO) {
        val count = questionCount.coerceIn(1, 10)
        val explanationClause = if (requireExplanations) {
            "include clear Bengali and English explanations."
        } else {
            "keep explanationEn and explanationBn concise."
        }
        val prompt = """
            Generate $count high-quality educational MCQ questions on the topic "$topic" (difficulty: $difficulty, language mode: $language).
            Return ONLY a valid JSON object matching:
            {
              "questions": [
                {
                  "questionTextEn": "...",
                  "questionTextBn": "...",
                  "optionAEn": "...",
                  "optionBEn": "...",
                  "optionCEn": "...",
                  "optionDEn": "...",
                  "correctOption": "A",
                  "explanationEn": "...",
                  "explanationBn": "..."
                }
              ]
            }
            Ensure every correctOption is strictly A, B, C, or D and $explanationClause
        """.trimIndent()

        val output = generateWithWebSocketFirst(
            apiKey = apiKey,
            restModelName = modelName,
            liveModelName = liveModelName,
            prompt = prompt,
            responseMimeType = "application/json",
            systemInstruction = systemPrefix.takeIf { it.isNotBlank() }
        ).getOrElse { return@withContext Result.failure(it) }

        try {
            val cleaned = extractJsonObject(output.text)
            val root = JSONObject(cleaned)
            val arr = root.optJSONArray("questions") ?: JSONArray()
            val out = mutableListOf<AdminSolvedQuestionItem>()
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val correct = obj.optString("correctOption", "A").trim().uppercase().take(1)
                    .takeIf { it in setOf("A", "B", "C", "D") } ?: "A"
                out += AdminSolvedQuestionItem(
                    number = i + 1,
                    id = "gen_${i + 1}",
                    questionTextEn = obj.optString("questionTextEn"),
                    questionTextBn = obj.optString("questionTextBn").ifBlank { obj.optString("questionTextEn") },
                    optionAEn = obj.optString("optionAEn"),
                    optionBEn = obj.optString("optionBEn"),
                    optionCEn = obj.optString("optionCEn"),
                    optionDEn = obj.optString("optionDEn"),
                    correctOption = correct,
                    explanationEn = obj.optString("explanationEn"),
                    explanationBn = obj.optString("explanationBn").ifBlank { obj.optString("explanationEn") }
                )
            }
            if (out.isEmpty()) {
                Result.failure(IllegalStateException("Gemini returned empty questions list"))
            } else {
                Result.success(out.take(count) to output.transport)
            }
        } catch (e: Exception) {
            Result.failure(IllegalStateException("Could not parse Gemini quiz JSON: ${e.message}"))
        }
    }

    suspend fun solveQuestion(
        apiKey: String,
        questionText: String,
        optionA: String,
        optionB: String,
        optionC: String,
        optionD: String,
        modelName: String = GeminiModelCatalog.DEFAULT_REST_MODEL,
        liveModelName: String = GeminiModelCatalog.DEFAULT_LIVE_MODEL,
        systemPrefix: String = ""
    ): Result<AdminSolvedSingleQuestion> = withContext(Dispatchers.IO) {
        val prompt = """
            Solve this multiple-choice or academic question accurately and return ONLY JSON:
            Question: $questionText
            A) $optionA
            B) $optionB
            C) $optionC
            D) $optionD
            Return JSON: {"correctOption":"A/B/C/D or N/A","answerText":"...","explanationEn":"...","explanationBn":"..."}
        """.trimIndent()
        val output = generateWithWebSocketFirst(
            apiKey = apiKey,
            restModelName = modelName,
            liveModelName = liveModelName,
            prompt = prompt,
            responseMimeType = "application/json",
            systemInstruction = systemPrefix.takeIf { it.isNotBlank() }
        ).getOrElse { return@withContext Result.failure(it) }

        try {
            val cleaned = extractJsonObject(output.text)
            val obj = JSONObject(cleaned)
            Result.success(
                AdminSolvedSingleQuestion(
                    correctOption = obj.optString("correctOption", "N/A"),
                    answerText = obj.optString("answerText"),
                    explanationEn = obj.optString("explanationEn"),
                    explanationBn = obj.optString("explanationBn").ifBlank { obj.optString("explanationEn") },
                    transport = output.transport
                )
            )
        } catch (e: Exception) {
            Result.failure(IllegalStateException("Could not parse Gemini solver output: ${e.message}"))
        }
    }

    suspend fun explainQuestion(
        apiKey: String,
        questionText: String,
        selectedOption: String?,
        correctOption: String,
        existingExplanation: String,
        languageCode: String,
        modelName: String = GeminiModelCatalog.DEFAULT_REST_MODEL,
        liveModelName: String = GeminiModelCatalog.DEFAULT_LIVE_MODEL,
        systemPrefix: String = ""
    ): Result<GeminiGenerationOutput> = withContext(Dispatchers.IO) {
        val targetLang = if (languageCode == "bn") "Bengali (বাংলা)" else "English"
        val prompt = buildString {
            appendLine("You are an encouraging tutor helping a student review a quiz question.")
            appendLine("Question: $questionText")
            appendLine("Student Selected: ${selectedOption ?: "Skipped"}")
            appendLine("Correct Option: $correctOption")
            if (existingExplanation.isNotBlank()) {
                appendLine("Reference note: $existingExplanation")
            }
            appendLine("Provide a clear 2-4 sentence step-by-step explanation in $targetLang explaining why option $correctOption is correct.")
        }.trim()

        generateWithWebSocketFirst(
            apiKey = apiKey,
            restModelName = modelName,
            liveModelName = liveModelName,
            prompt = prompt,
            responseMimeType = "text/plain",
            systemInstruction = systemPrefix.takeIf { it.isNotBlank() }
        )
    }

    internal fun callGenerateContent(
        apiKey: String,
        modelName: String,
        prompt: String,
        responseMimeType: String,
        systemInstruction: String? = null
    ): Result<String> {
        val cleanKey = apiKey.trim()
        if (cleanKey.isBlank()) {
            return Result.failure(IllegalStateException("Gemini API key is not configured."))
        }
        return try {
            val encodedKey = URLEncoder.encode(cleanKey, "UTF-8")
            val normalizedModel = modelName.trim().removePrefix("models/")
            val url =
                "https://generativelanguage.googleapis.com/v1beta/models/$normalizedModel:generateContent?key=$encodedKey"
            val bodyJson = JSONObject().apply {
                val cleanSystem = systemInstruction?.trim().orEmpty()
                if (cleanSystem.isNotBlank()) {
                    put(
                        "systemInstruction",
                        JSONObject().put(
                            "parts",
                            JSONArray().put(JSONObject().put("text", cleanSystem))
                        )
                    )
                }
                put(
                    "contents",
                    JSONArray().put(
                        JSONObject().put(
                            "parts",
                            JSONArray().put(JSONObject().put("text", prompt))
                        )
                    )
                )
                put(
                    "generationConfig",
                    JSONObject().put("responseMimeType", responseMimeType)
                )
            }
            val req = Request.Builder()
                .url(url)
                .post(bodyJson.toString().toRequestBody(jsonMediaType))
                .build()
            client.newCall(req).execute().use { resp ->
                val rawBody = resp.body?.string().orEmpty()
                if (!resp.isSuccessful) {
                    val errMsg = runCatching {
                        JSONObject(rawBody).optJSONObject("error")?.optString("message")
                    }.getOrNull()
                    return Result.failure(
                        IllegalStateException(
                            GeminiDiagnosticsSanitizer.sanitize(
                                errMsg?.takeIf { it.isNotBlank() } ?: "Gemini HTTP ${resp.code}"
                            )
                        )
                    )
                }
                val root = JSONObject(rawBody)
                val text = root.optJSONArray("candidates")
                    ?.optJSONObject(0)
                    ?.optJSONObject("content")
                    ?.optJSONArray("parts")
                    ?.optJSONObject(0)
                    ?.optString("text")
                    .orEmpty()
                if (text.isBlank()) {
                    Result.failure(IllegalStateException("Empty response from Gemini API"))
                } else {
                    Result.success(text)
                }
            }
        } catch (e: Exception) {
            Result.failure(IllegalStateException(GeminiDiagnosticsSanitizer.sanitize(e.message), e))
        }
    }
}
