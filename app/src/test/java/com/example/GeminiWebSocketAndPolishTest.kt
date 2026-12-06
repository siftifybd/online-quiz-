package com.example

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.example.core.common.NetworkMonitor
import com.example.core.localization.AppLanguage
import com.example.core.localization.BanglaStrings
import com.example.core.localization.EnglishStrings
import com.example.core.localization.LocalAppLanguage
import com.example.core.localization.LocalAppStrings
import com.example.core.localization.stringsFor
import com.example.core.theme.OnlineQuizTheme
import com.example.data.model.QuestionGenConfig
import com.example.data.remote.FirestoreProvider
import com.example.data.remote.FunctionsRepository
import com.example.data.remote.GeminiDiagnosticsSanitizer
import com.example.data.remote.GeminiDiagnosticsSnapshot
import com.example.data.remote.GeminiDirectClient
import com.example.data.remote.GeminiLiveConnectionState
import com.example.data.remote.GeminiLiveErrorCategory
import com.example.data.remote.GeminiLiveManager
import com.example.feature.admin.AdminGeminiLiveSettingsScreen
import com.example.feature.admin.AdminQuestionConfigScreen
import com.google.firebase.firestore.PersistentCacheSettings
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import java.net.SocketTimeoutException
import java.net.UnknownHostException

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class GeminiWebSocketAndPolishTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `buildBidiWsUrl encodes key cleanly`() {
        val url = GeminiDirectClient.buildBidiWsUrl("AIzaTest Key+1")
        assertTrue(url.startsWith("wss://generativelanguage.googleapis.com/ws/google.ai.generativelanguage.v1beta.GenerativeService.BidiGenerateContent?key="))
        assertTrue(url.contains("AIzaTest+Key%2B1"))
    }

    @Test
    fun `buildBidiSetupPayload normalizes model name and attaches optional system instruction`() {
        val withSys = GeminiDirectClient.buildBidiSetupPayload(
            modelName = "models/gemini-2.0-flash-live-001",
            systemInstruction = "Use Bangla and English.",
            temperature = 0.35
        )
        val setup1 = org.json.JSONObject(withSys).getJSONObject("setup")
        assertEquals("models/gemini-2.0-flash-live-001", setup1.getString("model"))
        assertEquals(
            "TEXT",
            setup1.getJSONObject("generationConfig").getJSONArray("responseModalities").getString(0)
        )
        assertEquals(
            "Use Bangla and English.",
            setup1.getJSONObject("systemInstruction").getJSONArray("parts").getJSONObject(0).getString("text")
        )

        val withoutSys = GeminiDirectClient.buildBidiSetupPayload(
            modelName = "gemini-live-2.5-flash-preview",
            systemInstruction = "   "
        )
        val setup2 = org.json.JSONObject(withoutSys).getJSONObject("setup")
        assertEquals("models/gemini-live-2.5-flash-preview", setup2.getString("model"))
        assertFalse(setup2.has("systemInstruction"))
    }

    @Test
    fun `buildBidiClientContentPayload formats user turn and turnComplete`() {
        val payload = GeminiDirectClient.buildBidiClientContentPayload("Solve Q1")
        val content = org.json.JSONObject(payload).getJSONObject("clientContent")
        assertTrue(content.getBoolean("turnComplete"))
        val turn = content.getJSONArray("turns").getJSONObject(0)
        assertEquals("user", turn.getString("role"))
        assertEquals("Solve Q1", turn.getJSONArray("parts").getJSONObject(0).getString("text"))
    }

    @Test
    fun `parseBidiServerMessage handles setupComplete, text chunks, turnComplete, and errors`() {
        val setupRes = GeminiDirectClient.parseBidiServerMessage("""{"setupComplete":{}}""")
        assertTrue(setupRes.setupComplete)
        assertFalse(setupRes.turnComplete)
        assertEquals("", setupRes.textChunk)
        assertNull(setupRes.errorMessage)

        val chunkRes = GeminiDirectClient.parseBidiServerMessage(
            """{"serverContent":{"modelTurn":{"parts":[{"text":"{\"correctOption\":\"B\"}"}]},"turnComplete":true}}"""
        )
        assertFalse(chunkRes.setupComplete)
        assertTrue(chunkRes.turnComplete)
        assertEquals("""{"correctOption":"B"}""", chunkRes.textChunk)

        val errRes = GeminiDirectClient.parseBidiServerMessage(
            """{"error":{"code":400,"message":"Invalid model"}}"""
        )
        assertEquals("Invalid model", errRes.errorMessage)
    }

    @Test
    fun `extractJsonObject strips markdown fences and surrounding prose`() {
        val fenced = """
            Here is your JSON:
            ```json
            {"questions":[{"number":1}]}
            ```
            Done.
        """.trimIndent()
        assertEquals("""{"questions":[{"number":1}]}""", GeminiDirectClient.extractJsonObject(fenced))
    }

    @Test
    fun `FirestoreProvider resolves configured named db and builds 100MB persistent cache settings`() {
        val ctx = RuntimeEnvironment.getApplication()
        val resolved = FirestoreProvider.resolveDatabaseId(ctx)
        assertEquals(FirestoreProvider.DEFAULT_DATABASE_ID, resolved)
        assertEquals(FirestoreProvider.DEFAULT_DATABASE_ID, FirestoreProvider.resolveDatabaseId(null))

        val settings = FirestoreProvider.buildPersistentSettings()
        assertTrue(settings.cacheSettings is PersistentCacheSettings)
    }

    @Test
    fun `NetworkMonitor override toggles online state reliably`() {
        try {
            NetworkMonitor.testingOverrideOnline = false
            val ctx = RuntimeEnvironment.getApplication()
            val monitor = NetworkMonitor(ctx)
            assertFalse(monitor.refreshNow())
            assertFalse(monitor.isOnline.value)

            NetworkMonitor.testingOverrideOnline = true
            assertTrue(monitor.refreshNow())
            assertTrue(monitor.isOnline.value)
        } finally {
            NetworkMonitor.testingOverrideOnline = null
        }
    }

    @Test
    fun `GeminiDiagnosticsSanitizer redacts keys and bearer tokens from reports`() {
        val raw = "Failed wss://host/ws?key=AIzaSyDummySecret123456 with Bearer tok_98765"
        val clean = GeminiDiagnosticsSanitizer.sanitize(raw)
        assertFalse(clean.contains("AIzaSyDummySecret123456"))
        assertFalse(clean.contains("tok_98765"))
        assertTrue(clean.contains("[REDACTED]"))

        val snap = GeminiDiagnosticsSnapshot(
            liveState = GeminiLiveConnectionState.ERROR,
            restStatus = "error",
            hasKeyConfigured = true,
            maskedKeyHint = "••••3456",
            safeErrorMessage = "Error key=AIzaSyHiddenKey9999999",
            restMessage = "REST AIzaSyHiddenKey9999999 denied"
        )
        val report = snap.toSanitizedReport()
        assertFalse(report.contains("AIzaSyHiddenKey9999999"))
        assertTrue(report.contains("••••3456"))
    }

    @Test
    fun `GeminiLiveManager classifies errors and transitions to NOT_CONFIGURED without key`() {
        val manager = GeminiLiveManager(context = null)
        assertEquals(GeminiLiveConnectionState.NOT_CONFIGURED, manager.diagnostics.value.liveState)
        assertEquals("not_configured", manager.diagnostics.value.restStatus)

        val connectResult = runBlocking { manager.connect(apiKey = "") }
        assertTrue(connectResult.isFailure)
        assertEquals(GeminiLiveConnectionState.NOT_CONFIGURED, manager.diagnostics.value.liveState)
        assertEquals(GeminiLiveErrorCategory.AUTH_REQUIRED, manager.diagnostics.value.errorCategory)

        assertEquals(
            GeminiLiveErrorCategory.PERMISSION_DENIED,
            manager.classifyError("API key not valid", httpCode = 403)
        )
        assertEquals(
            GeminiLiveErrorCategory.QUOTA_EXCEEDED,
            manager.classifyError("RESOURCE_EXHAUSTED quota exceeded", httpCode = 429)
        )
        assertEquals(
            GeminiLiveErrorCategory.MODEL_UNAVAILABLE,
            manager.classifyError("Model is not found for api version", httpCode = 404)
        )
        assertEquals(
            GeminiLiveErrorCategory.TIMEOUT,
            manager.classifyError("connect timed out", SocketTimeoutException("timeout"))
        )
        assertEquals(
            GeminiLiveErrorCategory.NETWORK_ERROR,
            manager.classifyError("Unable to resolve host", UnknownHostException("host"))
        )
    }

    @Test
    fun `QuestionGenConfig clamps values and computes effective exam durations cleanly`() {
        val raw = QuestionGenConfig(
            questionCount = 25,
            perQuestionTimerEnabled = true,
            perQuestionSeconds = 2,
            totalDurationCustomSeconds = 50000,
            passPercentage = 150,
            marksPerQuestion = 0.0,
            negativeMarks = -2.0
        )
        val norm = raw.normalized()
        assertEquals(10, norm.questionCount)
        assertEquals(5, norm.perQuestionSeconds)
        assertEquals(14400, norm.totalDurationCustomSeconds)
        assertEquals(100, norm.passPercentage)
        assertEquals(0.5, norm.marksPerQuestion, 0.001)
        assertEquals(0.0, norm.negativeMarks, 0.001)
        assertEquals(50L, norm.calculatedTotalSeconds())
        assertEquals(14400L, norm.effectiveTotalExamSeconds())

        val noPerTimer = QuestionGenConfig(
            questionCount = 4,
            perQuestionTimerEnabled = false,
            perQuestionSeconds = 30
        ).normalized()
        assertEquals(0L, noPerTimer.effectivePerQuestionSeconds())
        assertEquals(240L, noPerTimer.effectiveTotalExamSeconds())
    }

    @Test
    fun `QuestionGenConfig supports zero count clamping to 1`() {
        val clamped = QuestionGenConfig(questionCount = 0).normalized()
        assertEquals(1, clamped.questionCount)
    }

    @Test
    fun `FunctionsRepository contains no FirebaseFunctions runtime fields or methods`() {
        val fields = FunctionsRepository::class.java.declaredFields.map { it.type.name }
        val methods = FunctionsRepository::class.java.declaredMethods.map { it.returnType.name }
        assertFalse(fields.any { it.contains("FirebaseFunctions", ignoreCase = true) })
        assertFalse(methods.any { it.contains("FirebaseFunctions", ignoreCase = true) })
    }

    @Test
    fun `AdminQuestionConfigScreen validates custom seconds and triggers apply and reset callbacks`() {
        var appliedConfig: QuestionGenConfig? = null
        var resetTriggered = false

        composeRule.setContent {
            OnlineQuizTheme {
                CompositionLocalProvider(
                    LocalAppLanguage provides AppLanguage.ENGLISH,
                    LocalAppStrings provides stringsFor(AppLanguage.ENGLISH)
                ) {
                    AdminQuestionConfigScreen(
                        initialConfig = QuestionGenConfig(questionCount = 5, perQuestionSeconds = 30),
                        onApply = { appliedConfig = it },
                        onResetDefaults = { resetTriggered = true },
                        onBack = {}
                    )
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithText(EnglishStrings.questionConfigTitle).assertIsDisplayed()

        // Increase question count from 5 to 6 via + button
        composeRule.onNodeWithTag("qc_count_plus").performScrollTo().performClick()
        composeRule.waitForIdle()

        // Invalid custom seconds (< 5) disables Apply button
        composeRule.onNodeWithTag("qc_custom_seconds_input").performScrollTo().performTextInput("2")
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("qc_apply_btn").performScrollTo().assertIsNotEnabled()

        // Pick 45s preset (clears custom invalid input) and re-enables Apply
        composeRule.onNodeWithTag("qc_preset_45").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("qc_apply_btn").performScrollTo().assertIsEnabled().performClick()
        composeRule.waitForIdle()

        assertEquals(6, appliedConfig?.questionCount)
        assertEquals(45, appliedConfig?.perQuestionSeconds)

        composeRule.onNodeWithTag("qc_reset_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        assertTrue(resetTriggered)
    }

    @Test
    fun `AdminGeminiLiveSettingsScreen shows separated statuses, invokes WS actions and Clear dialog in Bangla`() {
        var connected = false
        var disconnected = false
        var pinged = false
        var textTested = false
        var reconnected = false
        var cleared = false

        val snapshot = GeminiDiagnosticsSnapshot(
            liveState = GeminiLiveConnectionState.CONNECTED,
            restStatus = "connected",
            restLatencyMs = 210L,
            wsHandshakeRttMs = 145L,
            geminiTextRttMs = 420L,
            hasKeyConfigured = true,
            maskedKeyHint = "••••9999"
        )

        composeRule.setContent {
            OnlineQuizTheme {
                CompositionLocalProvider(
                    LocalAppLanguage provides AppLanguage.BANGLA,
                    LocalAppStrings provides stringsFor(AppLanguage.BANGLA)
                ) {
                    AdminGeminiLiveSettingsScreen(
                        diagnostics = snapshot,
                        onSaveAndValidateKey = { _, _, _, _ -> },
                        onClearKey = { cleared = true },
                        onSaveModels = { _, _ -> },
                        onConnectLiveWs = { connected = true },
                        onDisconnectLiveWs = { disconnected = true },
                        onRunWsPingCheck = { pinged = true },
                        onRunTextTest = { textTested = true },
                        onReconnectLiveWs = { reconnected = true },
                        onBack = {}
                    )
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithText(BanglaStrings.geminiLiveSettingsTitle).assertIsDisplayed()
        composeRule.onNodeWithTag("gemini_live_overview_card").performScrollTo().assertIsDisplayed()
        composeRule.onAllNodesWithText("CONNECTED", substring = false).assertCountEquals(2)

        composeRule.onNodeWithTag("gemini_live_connect_btn").performScrollTo().performClick()
        composeRule.onNodeWithTag("gemini_live_disconnect_btn").performScrollTo().performClick()
        composeRule.onNodeWithTag("gemini_live_ping_btn").performScrollTo().performClick()
        composeRule.onNodeWithTag("gemini_live_text_test_btn").performScrollTo().performClick()
        composeRule.onNodeWithTag("gemini_live_reconnect_btn").performScrollTo().performClick()
        composeRule.waitForIdle()

        assertTrue(connected)
        assertTrue(disconnected)
        assertTrue(pinged)
        assertTrue(textTested)
        assertTrue(reconnected)

        composeRule.onNodeWithTag("gemini_live_clear_key_btn").performScrollTo().performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("gemini_live_confirm_clear_btn").performClick()
        composeRule.waitForIdle()
        assertTrue(cleared)
    }
}

