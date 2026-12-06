package com.example

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.example.core.localization.AppLanguage
import com.example.core.localization.LocalAppLanguage
import com.example.core.localization.LocalAppStrings
import com.example.core.localization.localizedOptionLabel
import com.example.core.localization.stringsFor
import com.example.core.theme.AppThemeId
import com.example.core.theme.OnlineQuizTheme
import com.example.core.theme.OrangePinkDarkColors
import com.example.core.theme.OrangePinkLightColors
import com.example.core.theme.ThemeAppearance
import com.example.data.model.BrandingConfig
import com.example.data.model.CategoryItem
import com.example.data.model.DiagnosticCheckItem
import com.example.data.model.FeatureFlagsConfig
import com.example.data.model.LearningPointsAccount
import com.example.data.model.QuizResult
import com.example.data.model.QuizSheet
import com.example.data.model.SavedQuestionItem
import com.example.data.model.WalletConfig
import com.example.feature.admin.AdminPanelScreen
import com.example.feature.auth.AuthValidationError
import com.example.feature.auth.AuthValidator
import com.example.feature.explore.QuizDetailScreen
import com.example.feature.main.AppViewModel
import com.example.feature.results.ResultDetailScreen
import com.example.feature.v8.AchievementsScreen
import com.example.feature.v8.ContactUsScreen
import com.example.feature.v8.SavedQuestionsScreen
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.util.Date

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class V8FeaturesRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `orange pink theme uses expected vibrant primary and secondary colors`() {
        assertEquals(Color(0xFFFF873D), OrangePinkLightColors.primary)
        assertEquals(Color(0xFFF45191), OrangePinkLightColors.secondary)
        assertEquals(Color(0xFFFF873D), OrangePinkDarkColors.primary)
        assertEquals(Color(0xFFF45191), OrangePinkDarkColors.secondary)
    }

    @Test
    fun `localizedOptionLabel converts canonical A-D options to Bengali labels`() {
        assertEquals("ক", localizedOptionLabel("A", AppLanguage.BANGLA))
        assertEquals("খ", localizedOptionLabel("b", AppLanguage.BANGLA))
        assertEquals("গ", localizedOptionLabel("C", AppLanguage.BANGLA))
        assertEquals("ঘ", localizedOptionLabel("D", AppLanguage.BANGLA))
        assertEquals("A", localizedOptionLabel("a", AppLanguage.ENGLISH))
        assertEquals("C", localizedOptionLabel("C", AppLanguage.ENGLISH))
    }

    @Test
    fun `auth validator enforces required phone flag cleanly`() {
        assertEquals(AuthValidationError.PHONE_REQUIRED, AuthValidator.validatePhone("", required = true))
        assertEquals(null, AuthValidator.validatePhone("", required = false))
        assertEquals(null, AuthValidator.validatePhone("01712345678", required = true))
    }

    @Test
    fun `csv parser, csv report builder, streaks, and achievements compute accurate outputs`() {
        val rawCsv = """
            Question,OptionA,OptionB,OptionC,OptionD,Correct,Explanation,Difficulty
            "Capital of Bangladesh?",Dhaka,Chattogram,Khulna,Rajshahi,A,"Dhaka is the capital",easy
            2+2=?,3,4,5,6,B,Basic math,medium
        """.trimIndent()
        val parsed = AppViewModel.parseCsvQuestions(rawCsv)
        assertEquals(2, parsed.size)
        assertEquals("Capital of Bangladesh?", parsed[0].questionTextEn)
        assertEquals("A", parsed[0].correctOption)
        assertEquals("easy", parsed[0].difficulty)
        assertEquals("B", parsed[1].correctOption)

        val dayMs = 86_400_000L
        val nowMs = 1_750_000_000_000L
        val sampleResults = listOf(
            QuizResult(
                id = "r1",
                sheetCode = "QZ01",
                titleEn = "Physics Quiz",
                userId = "u1",
                score = 9.0,
                totalMarks = 10.0,
                percentage = 90.0,
                passed = true,
                verificationCode = "VRF-1001",
                createdAt = Timestamp(Date(nowMs))
            ),
            QuizResult(
                id = "r2",
                sheetCode = "QZ02",
                titleEn = "Math Quiz",
                userId = "u1",
                score = 7.0,
                totalMarks = 10.0,
                percentage = 70.0,
                passed = true,
                verificationCode = "VRF-1002",
                createdAt = Timestamp(Date(nowMs - dayMs))
            )
        )
        assertEquals(2, AppViewModel.computeStreakDays(sampleResults, nowMs))
        val badges = AppViewModel.computeAchievements(sampleResults, savedCount = 3, unlockCount = 0, nowMs = nowMs)
        assertTrue(badges.first { it.id == "first_exam" }.unlocked)
        assertTrue(badges.first { it.id == "high_scorer" }.unlocked)
        assertTrue(badges.first { it.id == "curator" }.unlocked)

        val csvReport = AppViewModel.buildResultsCsvReport(sampleResults)
        assertTrue(csvReport.contains("ResultId,SheetCode,Title,UserId"))
        assertTrue(csvReport.contains("VRF-1001"))
    }

    @Test
    fun `saved questions screen renders search and triggers remove callback`() {
        var removedId: String? = null
        val saved = listOf(
            SavedQuestionItem(
                id = "q1",
                questionId = "q1",
                questionTextEn = "What is Newton's second law?",
                correctOption = "B",
                sheetTitleEn = "Physics Basics"
            )
        )

        composeRule.setContent {
            OnlineQuizTheme(appearance = ThemeAppearance(themeId = AppThemeId.ORANGE_PINK)) {
                CompositionLocalProvider(
                    LocalAppLanguage provides AppLanguage.ENGLISH,
                    LocalAppStrings provides stringsFor(AppLanguage.ENGLISH)
                ) {
                    SavedQuestionsScreen(
                        savedQuestions = saved,
                        onBack = {},
                        onRemoveSavedQuestion = { removedId = it }
                    )
                }
            }
        }
        composeRule.onNodeWithTag("saved_questions_search").assertIsDisplayed()
        composeRule.onNodeWithTag("remove_saved_q_q1").performClick()
        assertEquals("q1", removedId)
    }

    @Test
    fun `achievements screen displays streak card`() {
        composeRule.setContent {
            OnlineQuizTheme(appearance = ThemeAppearance(themeId = AppThemeId.ORANGE_PINK)) {
                CompositionLocalProvider(
                    LocalAppLanguage provides AppLanguage.ENGLISH,
                    LocalAppStrings provides stringsFor(AppLanguage.ENGLISH)
                ) {
                    AchievementsScreen(
                        results = emptyList(),
                        savedCount = 1,
                        unlockCount = 0,
                        learningPointsAccount = LearningPointsAccount(availablePoints = 120L),
                        onBack = {}
                    )
                }
            }
        }
        composeRule.onNodeWithTag("achievements_streak_card").assertIsDisplayed()
    }

    @Test
    fun `contact us screen displays branding identity card`() {
        composeRule.setContent {
            OnlineQuizTheme(appearance = ThemeAppearance(themeId = AppThemeId.ORANGE_PINK)) {
                CompositionLocalProvider(
                    LocalAppLanguage provides AppLanguage.ENGLISH,
                    LocalAppStrings provides stringsFor(AppLanguage.ENGLISH)
                ) {
                    ContactUsScreen(
                        branding = BrandingConfig(
                            appDisplayName = "Online Quiz Pro",
                            brandName = "Online Quiz Pro",
                            organizationName = "Dhaka Science Academy",
                            contactEmail = "help@example.com"
                        ),
                        onBack = {},
                        onOpenSupport = {}
                    )
                }
            }
        }
        composeRule.onNodeWithTag("contact_branding_card").assertIsDisplayed()
        composeRule.onNodeWithText("Online Quiz Pro").assertIsDisplayed()
    }

    @Test
    fun `quiz detail shows coming soon when both manual and auto payment are disabled`() {
        val paidSheet = QuizSheet(
            id = "sheet_p",
            titleEn = "Premium Chemistry",
            accessType = "paid_pack",
            priceBdt = 50.0,
            status = "published"
        )
        composeRule.setContent {
            OnlineQuizTheme {
                CompositionLocalProvider(
                    LocalAppLanguage provides AppLanguage.ENGLISH,
                    LocalAppStrings provides stringsFor(AppLanguage.ENGLISH)
                ) {
                    QuizDetailScreen(
                        sheet = paidSheet,
                        previousAttempts = emptyList(),
                        walletBalance = 200.0,
                        walletEnabled = true,
                        walletConfig = WalletConfig(
                            manualPaymentEnabled = false,
                            autoPaymentEnabled = false
                        ),
                        isBusy = false,
                        onBack = {},
                        onStartQuiz = {}
                    )
                }
            }
        }
        composeRule.onNodeWithTag("payments_coming_soon_banner").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `result detail blocks report download buttons when allowReportDownload is false`() {
        val result = QuizResult(
            id = "res_locked",
            titleEn = "Protected Exam",
            score = 8.0,
            totalMarks = 10.0,
            percentage = 80.0,
            passed = true,
            certificateEnabled = true,
            allowReportDownload = false,
            verificationCode = "VRF-999"
        )
        composeRule.setContent {
            OnlineQuizTheme {
                CompositionLocalProvider(
                    LocalAppLanguage provides AppLanguage.ENGLISH,
                    LocalAppStrings provides stringsFor(AppLanguage.ENGLISH)
                ) {
                    ResultDetailScreen(
                        result = result,
                        onBack = {},
                        onReviewAnswers = {},
                        onRetake = {},
                        onBackHome = {}
                    )
                }
            }
        }
        composeRule.onNodeWithTag("report_download_blocked_notice").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("result_print_certificate_btn").performScrollTo().assertIsNotEnabled()
    }

    @Test
    fun `admin panel tabs 12 to 15 render v8 categories, lookup, branding, and diagnostics`() {
        var diagnosticsTriggered = false
        composeRule.setContent {
            OnlineQuizTheme {
                CompositionLocalProvider(
                    LocalAppLanguage provides AppLanguage.ENGLISH,
                    LocalAppStrings provides stringsFor(AppLanguage.ENGLISH)
                ) {
                    AdminPanelScreen(
                        publicConfig = null,
                        walletConfig = WalletConfig(),
                        deposits = emptyList(),
                        withdrawals = emptyList(),
                        autoPayments = emptyList(),
                        banners = emptyList(),
                        backups = emptyList(),
                        integrations = emptyList(),
                        isBusy = false,
                        onReviewDeposit = { _, _, _ -> },
                        onReviewWithdrawal = { _, _, _ -> },
                        onSaveWalletConfig = { _, _, _, _, _, _, _, _ -> },
                        onAddAutoPayRecord = { _, _, _, _ -> },
                        onCreateBanner = { _, _, _, _, _, _, _, _ -> },
                        onDeleteBanner = {},
                        onGrantAdminByEmail = { _, _ -> },
                        onConfigureBackup = { _, _ -> },
                        onRunBackupSync = {},
                        onTestOrSaveIntegration = { _, _ -> },
                        onRemoveIntegration = {},
                        categories = listOf(CategoryItem(id = "c1", nameEn = "Physics")),
                        quizSheets = listOf(QuizSheet(id = "s1", sheetCode = "PHY101", titleEn = "Mechanics", bankId = "b1")),
                        allResults = listOf(QuizResult(id = "res1", sheetCode = "PHY101", titleEn = "Mechanics", percentage = 85.0)),
                        brandingConfig = BrandingConfig(brandName = "Quiz Studio"),
                        featureFlagsConfig = FeatureFlagsConfig(),
                        diagnosticsChecks = listOf(
                            DiagnosticCheckItem(id = "chk1", titleEn = "Sheets Check", titleBn = "শিট যাচাই", status = "ok", detail = "All valid")
                        ),
                        onRunDiagnostics = { diagnosticsTriggered = true }
                    )
                }
            }
        }

        // Tab 12: Categories & Bank
        composeRule.onNodeWithTag("admin_tab_12").performScrollTo().performClick()
        composeRule.onNodeWithTag("admin_category_name_input").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_csv_input").performScrollTo().assertIsDisplayed()

        // Tab 13: Lookup & Moderation
        composeRule.onNodeWithTag("admin_tab_13").performScrollTo().performClick()
        composeRule.onNodeWithTag("admin_lookup_input").performTextInput("PHY101")
        composeRule.onNodeWithTag("admin_lookup_btn").performClick()

        // Tab 14: Branding & Flags
        composeRule.onNodeWithTag("admin_tab_14").performScrollTo().performClick()
        composeRule.onNodeWithTag("admin_brand_name_input").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_save_flags_btn").performScrollTo().assertIsDisplayed()

        // Tab 15: Reports & Diagnostics
        composeRule.onNodeWithTag("admin_tab_15").performScrollTo().performClick()
        composeRule.onNodeWithTag("admin_export_csv_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_run_diagnostics_btn").performScrollTo().performClick()
        assertTrue(diagnosticsTriggered)
    }
}
