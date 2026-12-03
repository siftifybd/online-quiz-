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

object GeminiDirectClient {
    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()
    private val client = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(45, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .pingInterval(15, TimeUnit.SECONDS)
        .build()

    /**
     * Tests both the Gemini Live BidiGenerateContent WebSocket handshake AND Gemini REST generateContent.
     */
    suspend fun testConnection(apiKey: String, modelName: String = "gemini-2.5-flash"): Result<String> =
        withContext(Dispatchers.IO) {
            val cleanKey = apiKey.trim()
            if (cleanKey.isBlank()) {
                return@withContext Result.failure(IllegalStateException("Gemini API key is not configured."))
            }
            val restCheck = callGenerateContent(
                apiKey = cleanKey,
                modelName = modelName,
                prompt = "Respond with exactly one word: READY",
                responseMimeType = "text/plain"
            )
            if (restCheck.isFailure) {
                return@withContext Result.failure(restCheck.exceptionOrNull() ?: IllegalStateException("Gemini API error"))
            }
            val wsConnected = testWebSocketSetup(cleanKey).getOrDefault(false)
            val status = if (wsConnected) "connected (WebSocket + REST)" else "connected (REST)"
            Result.success(status)
        }

    /**
     * Verifies real-time Gemini Multimodal Live WebSocket connectivity (`BidiGenerateContent`).
     */
    suspend fun testWebSocketSetup(
        apiKey: String,
        liveModel: String = "gemini-2.0-flash-exp"
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        val cleanKey = apiKey.trim()
        if (cleanKey.isBlank()) return@withContext Result.failure(IllegalStateException("Missing API key"))
        val deferred = CompletableDeferred<Boolean>()
        val encodedKey = URLEncoder.encode(cleanKey, "UTF-8")
        val wsUrl =
            "wss://generativelanguage.googleapis.com/ws/google.ai.generativelanguage.v1beta.GenerativeService.BidiGenerateContent?key=$encodedKey"
        val req = Request.Builder().url(wsUrl).build()
        var socket: WebSocket? = null
        try {
            socket = client.newWebSocket(
                req,
                object : WebSocketListener() {
                    override fun onOpen(webSocket: WebSocket, response: Response) {
                        val setupJson = JSONObject().put(
                            "setup",
                            JSONObject().put("model", "models/$liveModel")
                        ).toString()
                        webSocket.send(setupJson)
                    }

                    override fun onMessage(webSocket: WebSocket, text: String) {
                        if (text.contains("setupComplete") || text.contains("serverContent")) {
                            deferred.complete(true)
                            webSocket.close(1000, "OK")
                        }
                    }

                    override fun onMessage(webSocket: WebSocket, bytes: ByteString) {
                        val decoded = bytes.utf8()
                        if (decoded.contains("setupComplete") || decoded.contains("serverContent")) {
                            deferred.complete(true)
                            webSocket.close(1000, "OK")
                        }
                    }

                    override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                        if (!deferred.isCompleted) deferred.complete(false)
                    }

                    override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                        if (!deferred.isCompleted) deferred.complete(false)
                    }
                }
            )
            val ok = withTimeoutOrNull(7000L) { deferred.await() } ?: false
            runCatching { socket.close(1000, "Done") }
            Result.success(ok)
        } catch (e: Exception) {
            runCatching { socket?.close(1000, "Error") }
            Result.failure(e)
        }
    }

    suspend fun generateQuizQuestions(
        apiKey: String,
        topic: String,
        difficulty: String,
        language: String,
        questionCount: Int
    ): Result<List<AdminSolvedQuestionItem>> = withContext(Dispatchers.IO) {
        val count = questionCount.coerceIn(2, 15)
        val prompt = """
            Generate $count high-quality educational MCQ questions on the topic "$topic" (difficulty: $difficulty, language mode: $language).
            Return a JSON object matching:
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
            Ensure every correctOption is strictly A, B, C, or D and include clear Bengali and English explanations.
        """.trimIndent()

        val raw = callGenerateContent(apiKey, "gemini-2.5-flash", prompt, "application/json")
            .getOrElse { return@withContext Result.failure(it) }
        try {
            val cleaned = raw.trim().removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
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
                Result.success(out)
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
        optionD: String
    ): Result<AdminSolvedSingleQuestion> = withContext(Dispatchers.IO) {
        val prompt = """
            Solve this multiple-choice or academic question accurately and return JSON:
            Question: $questionText
            A) $optionA
            B) $optionB
            C) $optionC
            D) $optionD
            Return JSON: {"correctOption":"A/B/C/D or N/A","answerText":"...","explanationEn":"...","explanationBn":"..."}
        """.trimIndent()
        val raw = callGenerateContent(apiKey, "gemini-2.5-flash", prompt, "application/json")
            .getOrElse { return@withContext Result.failure(it) }
        try {
            val cleaned = raw.trim().removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
            val obj = JSONObject(cleaned)
            Result.success(
                AdminSolvedSingleQuestion(
                    correctOption = obj.optString("correctOption", "N/A"),
                    answerText = obj.optString("answerText"),
                    explanationEn = obj.optString("explanationEn"),
                    explanationBn = obj.optString("explanationBn").ifBlank { obj.optString("explanationEn") }
                )
            )
        } catch (e: Exception) {
            Result.failure(IllegalStateException("Could not parse Gemini solver output: ${e.message}"))
        }
    }

    private fun callGenerateContent(
        apiKey: String,
        modelName: String,
        prompt: String,
        responseMimeType: String
    ): Result<String> {
        val cleanKey = apiKey.trim()
        if (cleanKey.isBlank()) {
            return Result.failure(IllegalStateException("Gemini API key is not configured."))
        }
        return try {
            val encodedKey = URLEncoder.encode(cleanKey, "UTF-8")
            val url =
                "https://generativelanguage.googleapis.com/v1beta/models/$modelName:generateContent?key=$encodedKey"
            val bodyJson = JSONObject().apply {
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
                        IllegalStateException(errMsg?.takeIf { it.isNotBlank() } ?: "Gemini HTTP ${resp.code}")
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
            Result.failure(e)
        }
    }
}
