package com.example

import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.core.common.QrCodeGenerator
import com.example.core.localization.AppLanguage
import com.example.core.localization.BanglaStrings
import com.example.core.localization.EnglishStrings
import com.example.core.localization.LocalAppLanguage
import com.example.core.localization.LocalAppStrings
import com.example.core.localization.bilingualText
import com.example.core.localization.formatBdtPrice
import com.example.core.localization.formatNumberForLanguage
import com.example.core.theme.AccentPreset
import com.example.core.theme.AppThemeId
import com.example.core.theme.AppThemeMode
import com.example.core.theme.MidnightNavyDarkColors
import com.example.core.theme.OnlineQuizTheme
import com.example.core.theme.ThemeAppearance
import com.example.core.theme.applyAccentPreset
import com.example.data.local.LocalSettings
import com.example.data.remote.RealtimeDatabaseManager
import com.example.feature.auth.OnboardingScreen
import com.example.feature.explore.extractSheetCodeFromQr
import com.google.firebase.FirebaseApp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class OnlineQuizRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `formatNumberForLanguage converts Arabic digits to Bengali numerals`() {
        assertEquals("১২৩৪৫৬৭৮৯০", formatNumberForLanguage(1234567890, AppLanguage.BANGLA))
        assertEquals("98.5", formatNumberForLanguage(98.5, AppLanguage.ENGLISH))
    }

    @Test
    fun `formatBdtPrice formats Taka amounts cleanly in English and Bangla`() {
        assertEquals("৳150", formatBdtPrice(150.0, AppLanguage.ENGLISH))
        assertEquals("৳১৫০", formatBdtPrice(150.0, AppLanguage.BANGLA))
        assertEquals("৳49.50", formatBdtPrice(49.5, AppLanguage.ENGLISH))
        assertEquals("৳৪৯.৫০", formatBdtPrice(49.5, AppLanguage.BANGLA))
        assertEquals("৳0", formatBdtPrice(-10.0, AppLanguage.ENGLISH))
    }

    @Test
    fun `bilingualText selects target language with graceful fallback`() {
        val (bnText, bnFallback) = bilingualText("Physics", "পদার্থবিজ্ঞান", AppLanguage.BANGLA)
        assertEquals("পদার্থবিজ্ঞান", bnText)
        assertNull(bnFallback)

        val (fallbackText, fallbackNote) = bilingualText("Physics", "", AppLanguage.BANGLA)
        assertEquals("Physics", fallbackText)
        assertEquals("English fallback", fallbackNote)
    }

    @Test
    fun `theme enums map all five color themes, modes, and accent presets`() {
        assertEquals(AppThemeId.MIDNIGHT_NAVY, AppThemeId.fromId("midnight_navy"))
        assertEquals(AppThemeId.ROYAL_INDIGO, AppThemeId.fromId("royal_indigo"))
        assertEquals(AppThemeId.EMERALD_FOCUS, AppThemeId.fromId("emerald_focus"))
        assertEquals(AppThemeId.LIGHT_ACADEMIC, AppThemeId.fromId("light_academic"))
        assertEquals(AppThemeId.SUNSET_CORAL, AppThemeId.fromId("sunset_coral"))
        assertEquals(AppThemeMode.DARK, AppThemeMode.fromId("dark"))

        assertEquals(AccentPreset.SKY_CYAN, AccentPreset.fromId("sky_cyan"))
        assertEquals(AccentPreset.DEFAULT, AccentPreset.fromId("unknown"))

        val defaultScheme = applyAccentPreset(MidnightNavyDarkColors, AccentPreset.DEFAULT, isLight = false)
        assertEquals(MidnightNavyDarkColors.primary, defaultScheme.primary)

        val coralScheme = applyAccentPreset(MidnightNavyDarkColors, AccentPreset.CORAL_ROSE, isLight = false)
        assertNotEquals(MidnightNavyDarkColors.primary, coralScheme.primary)
    }

    @Test
    fun `local settings defaults include notification toggles, accent preset, and quiet hours`() {
        val defaults = LocalSettings()
        assertEquals(AccentPreset.DEFAULT, defaults.accentPreset)
        assertTrue(defaults.notifyExams)
        assertTrue(defaults.notifyResults)
        assertTrue(defaults.notifyAnnouncements)
        assertTrue(defaults.notifySupport)
        assertFalse(defaults.quietHoursEnabled)
        assertEquals(AccentPreset.DEFAULT, defaults.appearance.accentPreset)
    }

    @Test
    fun `qr code generator renders non-null bitmap for deep link and rejects blank`() {
        assertNull(QrCodeGenerator.generateQrBitmap("   "))
        val bmp = QrCodeGenerator.generateQrBitmap("onlinequiz://quiz/QZ2026", 256)
        assertNotNull(bmp)
        assertEquals(256, bmp!!.width)
        assertEquals(256, bmp.height)
    }

    @Test
    fun `onboarding screen renders bilingual toggles and fires callbacks`() {
        var chosenLang: AppLanguage? = null
        var continued = false

        composeRule.setContent {
            OnlineQuizTheme(appearance = ThemeAppearance(themeId = AppThemeId.ROYAL_INDIGO)) {
                CompositionLocalProvider(
                    LocalAppLanguage provides AppLanguage.BANGLA,
                    LocalAppStrings provides BanglaStrings
                ) {
                    OnboardingScreen(
                        onSelectLanguage = { chosenLang = it },
                        onContinue = { continued = true }
                    )
                }
            }
        }

        composeRule.waitForIdle()
        composeRule.onNodeWithText(BanglaStrings.welcomeTitle).assertIsDisplayed()
        composeRule.onNodeWithTag("lang_chip_en").performScrollTo().performClick()
        assertEquals(AppLanguage.ENGLISH, chosenLang)

        composeRule.onNodeWithTag("onboarding_continue_button").performScrollTo().performClick()
        assertTrue(continued)
    }

    @Test
    fun `firebase auth and realtime database initialize with expected root references`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }
        val auth = RealtimeDatabaseManager.initializeAuth()
        val db = RealtimeDatabaseManager.initializeDatabase()
        assertNotNull(auth)
        assertNotNull(db)
        assertEquals("users", RealtimeDatabaseManager.usersRef(db).key)
        assertEquals("categories", RealtimeDatabaseManager.categoriesRef(db).key)
        assertEquals("cat_physics", RealtimeDatabaseManager.questionsRef("cat_physics", db).key)
        assertEquals("questions", RealtimeDatabaseManager.questionsRef("cat_physics", db).parent?.key)
        assertEquals("highScores", RealtimeDatabaseManager.highScoresRef("cat_physics", db).parent?.key)
    }

    @Test
    fun `fcm auto init and facebook init provider are disabled on startup`() = kotlinx.coroutines.test.runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        com.example.core.notifications.OnlineQuizMessagingService.ensureAutoInitDisabledOnStartup(context)
        if (FirebaseApp.getApps(context).isEmpty()) {
            FirebaseApp.initializeApp(context)
        }
        val appInfo = context.packageManager.getApplicationInfo(
            context.packageName,
            android.content.pm.PackageManager.GET_META_DATA
        )
        assertEquals(false, appInfo.metaData.getBoolean("firebase_messaging_auto_init_enabled", true))
        assertNull(context.packageManager.resolveContentProvider("${context.packageName}.FacebookInitProvider", 0))
        assertEquals(false, com.facebook.FacebookSdk.isInitialized())
        assertEquals(false, com.facebook.FacebookSdk.isFullyInitialized())

        // On SDK 36 without POST_NOTIFICATIONS granted, syncFcmTokenIfEligible exits safely without calling Play Services
        com.example.core.notifications.OnlineQuizMessagingService.syncFcmTokenIfEligible(
            context = context,
            userId = "user_123",
            language = "en"
        )
        assertEquals(false, com.google.firebase.messaging.FirebaseMessaging.getInstance().isAutoInitEnabled)

        // Legacy com.google.firebase.iid.FirebaseInstanceId and Cloud Functions SDK must not be relied upon
        val legacyIidPresent = runCatching {
            Class.forName("com.google.firebase.iid.FirebaseInstanceId")
        }.isSuccess
        assertEquals(false, legacyIidPresent)
        val cloudFunctionsBundled = runCatching {
            Class.forName("com.google.firebase.functions.FirebaseFunctions")
        }.isSuccess
        assertEquals(false, cloudFunctionsBundled)
    }

    @Test
    fun `extractSheetCodeFromQr parses deep links, query params, plain codes, and rejects invalid URLs`() {
        assertEquals("PHY101", extractSheetCodeFromQr("onlinequiz://quiz/phy101"))
        assertEquals("QZ2026", extractSheetCodeFromQr("  qz2026  "))
        assertEquals("MATH_9", extractSheetCodeFromQr("https://onlinequiz.app/open?sheetCode=math_9"))
        assertNull(extractSheetCodeFromQr("https://example.com/untrusted/path"))
        assertNull(extractSheetCodeFromQr("   "))
    }

    @Test
    fun `new bilingual labels are populated and recentSearches defaults empty`() {
        assertTrue(LocalSettings().recentSearches.isEmpty())
        assertTrue(EnglishStrings.qrScannerTitle.isNotBlank())
        assertTrue(BanglaStrings.qrScannerTitle.isNotBlank())
        assertTrue(EnglishStrings.leaderboardTitle.isNotBlank())
        assertTrue(BanglaStrings.leaderboardTitle.isNotBlank())
        assertTrue(EnglishStrings.printCertificateBtn.isNotBlank())
        assertTrue(BanglaStrings.printCertificateBtn.isNotBlank())
    }
}
