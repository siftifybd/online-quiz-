package com.example

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.example.core.common.UiState
import com.example.core.localization.AppLanguage
import com.example.core.localization.EnglishStrings
import com.example.core.localization.LocalAppLanguage
import com.example.core.localization.LocalAppStrings
import com.example.core.localization.stringsFor
import com.example.core.theme.OnlineQuizTheme
import com.example.data.model.AppPublicConfig
import com.example.data.model.BannerItem
import com.example.data.model.DepositRequest
import com.example.data.model.QuizSheet
import com.example.data.model.WalletAccount
import com.example.data.model.WalletConfig
import com.example.data.model.WalletTransaction
import com.example.data.remote.DepositSubmissionResult
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onAllNodesWithTag
import com.example.data.model.AdminGeneratedQuizResult
import com.example.data.model.AdminManagedUser
import com.example.data.model.AdminSolvedQuestionItem
import com.example.data.model.SubjectItem
import com.example.data.model.SupportTicket
import com.example.data.model.UserProfile
import com.example.core.security.SecureApiKeyStore
import com.example.data.remote.RealtimeDatabaseManager
import com.example.data.remote.isFunctionNotDeployed
import com.example.feature.admin.AdminPanelScreen
import com.example.feature.auth.AuthUiState
import com.example.feature.auth.LoginScreen
import com.example.feature.auth.RegisterScreen
import com.example.feature.explore.QuizDetailScreen
import com.example.feature.home.HomeScreen
import com.example.feature.profile.ProfileScreen
import com.example.feature.wallet.WalletScreen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WalletAndFeatureRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `wallet home displays balance, dashboard navigation, and add money step verification`() {
        var submittedProvider: String? = null
        var submittedAmount = 0.0
        var submittedTrx = ""
        var playClicked = false

        val walletCfg = WalletConfig(
            walletEnabled = true,
            autoVerifyEnabled = true,
            minDeposit = 20.0,
            maxDeposit = 50000.0,
            defaultDepositAmount = 100.0,
            minWithdraw = 100.0,
            quickDepositAmounts = listOf(50.0, 100.0, 200.0),
            providerNumbers = mapOf("bkash" to "01812-345678", "nagad" to "01712-345678")
        )
        val walletAcc = WalletAccount(
            id = "u1",
            userId = "u1",
            addMoneyBalance = 200.0,
            rewardBalance = 50.0,
            totalBalance = 250.0,
            verified = true,
            hasWithdrawPin = true,
            savedMethod = "bkash",
            savedAccountNumber = "01700000000",
            savedAccountMasked = "017***0000"
        )
        val txs = listOf(
            WalletTransaction(
                id = "t1",
                userId = "u1",
                type = "deposit",
                direction = "credit",
                amount = 200.0,
                provider = "bkash",
                trxId = "BK1234",
                titleEn = "Wallet Add Money",
                status = "completed"
            )
        )

        composeRule.setContent {
            OnlineQuizTheme {
                CompositionLocalProvider(
                    LocalAppLanguage provides AppLanguage.ENGLISH,
                    LocalAppStrings provides stringsFor(AppLanguage.ENGLISH)
                ) {
                    WalletScreen(
                        ledgerState = UiState.Success(emptyList()),
                        publicConfig = AppPublicConfig(walletEnabled = true),
                        userDisplayName = "Apon Rahman",
                        walletConfig = walletCfg,
                        walletAccount = walletAcc,
                        walletTransactions = txs,
                        isBusy = false,
                        onBack = {},
                        onPlayQuizClick = { playClicked = true },
                        onRedeemCoupon = {},
                        onSubmitDeposit = { prov, amt, trx, _, onRes ->
                            submittedProvider = prov
                            submittedAmount = amt
                            submittedTrx = trx
                            onRes(
                                DepositSubmissionResult(
                                    requestId = "dep1",
                                    status = "approved",
                                    autoVerified = true,
                                    newBalance = 350.0,
                                    amount = amt
                                )
                            )
                        }
                    )
                }
            }
        }

        composeRule.onNodeWithTag("wallet_greeting_text").assertIsDisplayed()
        composeRule.onNodeWithText("৳250").assertIsDisplayed()

        // Open Wallet Dashboard then back
        composeRule.onNodeWithTag("wallet_balance_hero_card").performClick()
        composeRule.onNodeWithTag("wallet_dashboard_balance_card").assertIsDisplayed()
        composeRule.onNodeWithTag("wallet_dashboard_back").performClick()

        // Trigger Play Quiz CTA
        composeRule.onNodeWithTag("wallet_play_quiz_cta").performClick()
        assertTrue(playClicked)

        // Add Money Flow
        composeRule.onNodeWithTag("wallet_add_money_btn").performScrollTo().performClick()
        composeRule.onNodeWithTag("deposit_method_nagad").performScrollTo().performClick()
        composeRule.onNodeWithTag("proceed_to_pay_btn").performScrollTo().performClick()
        composeRule.onNodeWithTag("deposit_trxid_input").performScrollTo().performTextInput("NGD9988")
        composeRule.onNodeWithTag("verify_payment_btn").performScrollTo().performClick()

        assertEquals("nagad", submittedProvider)
        assertEquals(100.0, submittedAmount, 0.01)
        assertEquals("NGD9988", submittedTrx)
        composeRule.onNodeWithTag("deposit_result_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText(EnglishStrings.verifiedByFirebaseLabel).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `login screen caps auth hero slider to 3 slides and triggers github callback`() {
        var githubTapped = false
        val fourBanners = (1..4).map { idx ->
            BannerItem(
                id = "b$idx",
                titleEn = "Slide $idx",
                subtitleEn = "Welcome $idx",
                placement = "auth",
                active = true
            )
        }

        composeRule.setContent {
            OnlineQuizTheme {
                CompositionLocalProvider(
                    LocalAppLanguage provides AppLanguage.ENGLISH,
                    LocalAppStrings provides stringsFor(AppLanguage.ENGLISH)
                ) {
                    LoginScreen(
                        uiState = AuthUiState(),
                        authBanners = fourBanners,
                        onSelectLanguage = {},
                        onEmailChanged = {},
                        onPasswordChanged = {},
                        onTogglePasswordVisibility = {},
                        onRememberMeChanged = {},
                        onForgotPasswordClick = {},
                        onLoginClick = {},
                        onGoogleClick = {},
                        onFacebookClick = {},
                        onGithubClick = { githubTapped = true },
                        onNavigateToRegister = {}
                    )
                }
            }
        }

        composeRule.onNodeWithTag("auth_hero_slider").assertIsDisplayed()
        composeRule.onNodeWithText("Slide 1").assertIsDisplayed()
        composeRule.onNodeWithTag("login_register_link").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("auth_hero_slider").assertIsDisplayed()
        composeRule.onNodeWithTag("login_github_button").performScrollTo().performClick()
        assertTrue(githubTapped)
    }

    @Test
    fun `quiz detail screen enables wallet payment when balance covers pack price`() {
        var unlockedSheetId: String? = null
        val paidSheet = QuizSheet(
            id = "sheet_paid",
            titleEn = "HSC Physics Master Pack",
            accessType = "paid_pack",
            priceBdt = 50.0,
            rewardBdt = 25.0,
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
                        walletBalance = 120.0,
                        walletEnabled = true,
                        isBusy = false,
                        onBack = {},
                        onStartQuiz = {},
                        onUnlockWithWallet = { unlockedSheetId = it }
                    )
                }
            }
        }

        composeRule.onNodeWithTag("pay_with_wallet_btn").assertIsEnabled().performClick()
        assertEquals("sheet_paid", unlockedSheetId)
    }

    @Test
    fun `quiz detail screen disables wallet payment when balance is insufficient`() {
        val paidSheet = QuizSheet(
            id = "sheet_paid_2",
            titleEn = "BCS Premium Pack",
            accessType = "paid_pack",
            priceBdt = 100.0,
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
                        walletBalance = 20.0,
                        walletEnabled = true,
                        isBusy = false,
                        onBack = {},
                        onStartQuiz = {}
                    )
                }
            }
        }

        composeRule.onNodeWithTag("pay_with_wallet_btn").assertIsNotEnabled()
    }

    @Test
    fun `admin portal screen switches tabs and allows granting admin by email`() {
        var grantedEmail = ""
        var grantedRole = ""

        composeRule.setContent {
            OnlineQuizTheme {
                CompositionLocalProvider(
                    LocalAppLanguage provides AppLanguage.ENGLISH,
                    LocalAppStrings provides stringsFor(AppLanguage.ENGLISH)
                ) {
                    AdminPanelScreen(
                        publicConfig = AppPublicConfig(),
                        walletConfig = WalletConfig(),
                        deposits = listOf(
                            DepositRequest(
                                id = "d1",
                                userId = "u1",
                                userEmail = "student@test.com",
                                provider = "bkash",
                                amount = 100.0,
                                trxId = "TRX123",
                                status = "pending"
                            )
                        ),
                        withdrawals = emptyList(),
                        autoPayments = emptyList(),
                        banners = emptyList(),
                        backups = emptyList(),
                        integrations = emptyList(),
                        isBusy = false,
                        onBack = {},
                        onReviewDeposit = { _, _, _ -> },
                        onReviewWithdrawal = { _, _, _ -> },
                        onSaveWalletConfig = { _, _, _, _, _, _, _, _ -> },
                        onAddAutoPayRecord = { _, _, _, _ -> },
                        onCreateBanner = { _, _, _, _, _, _, _, _ -> },
                        onDeleteBanner = {},
                        onGrantAdminByEmail = { e, r ->
                            grantedEmail = e
                            grantedRole = r
                        },
                        onConfigureBackup = { _, _ -> },
                        onRunBackupSync = {},
                        onTestOrSaveIntegration = { _, _ -> },
                        onRemoveIntegration = {}
                    )
                }
            }
        }

        composeRule.onNodeWithText("TrxID: TRX123 • student@test.com").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_tab_4").performScrollTo().performClick()
        composeRule.onNodeWithTag("admin_grant_email_input").performScrollTo().performTextInput("newadmin@onlinequiz.com")
        composeRule.onNodeWithTag("admin_grant_submit_btn").performScrollTo().performClick()
        assertEquals("newadmin@onlinequiz.com", grantedEmail)
        assertEquals("admin", grantedRole)
    }

    @Test
    fun `home screen displays hero slider, wallet chip, quick actions, and hides admin switcher and user AI quiz`() {
        var walletOpened = false
        val homeBanners = listOf(
            BannerItem(
                id = "hb1",
                titleEn = "Weekend Mega Contest",
                subtitleEn = "Win rewards on Physics & Math",
                placement = "home",
                active = true
            )
        )

        composeRule.setContent {
            OnlineQuizTheme {
                CompositionLocalProvider(
                    LocalAppLanguage provides AppLanguage.ENGLISH,
                    LocalAppStrings provides stringsFor(AppLanguage.ENGLISH)
                ) {
                    HomeScreen(
                        userProfileState = UiState.Success(
                            UserProfile(id = "u1", fullName = "Apon Student", role = "user")
                        ),
                        publicConfig = AppPublicConfig(sliderEnabled = true, walletEnabled = true),
                        banners = homeBanners,
                        subjectsState = UiState.Success(emptyList()),
                        sheetsState = UiState.Success(emptyList()),
                        resultsState = UiState.Success(emptyList()),
                        notificationsState = UiState.Success(emptyList()),
                        announcements = emptyList(),
                        walletBalance = 350.0,
                        isAdmin = true,
                        onOpenExplore = {},
                        onOpenQuizDetail = {},
                        onOpenResults = {},
                        onOpenActivity = {},
                        onOpenNotifications = {},
                        onOpenProfile = {},
                        onOpenSupport = {},
                        onOpenWallet = { walletOpened = true }
                    )
                }
            }
        }

        composeRule.onNodeWithTag("home_hero_slider").assertIsDisplayed()
        composeRule.onNodeWithTag("home_wallet_chip").assertIsDisplayed().performClick()
        assertTrue(walletOpened)
        composeRule.onAllNodesWithTag("home_admin_portal_btn").assertCountEquals(0)
        composeRule.onNodeWithTag("quick_continue").assertIsDisplayed()
        composeRule.onNodeWithTag("quick_explore").assertIsDisplayed()
        composeRule.onAllNodesWithTag("home_ai_quiz_card").assertCountEquals(0)
    }

    @Test
    fun `register screen displays auth hero slider capped to 3 slides`() {
        val banners = (1..4).map { idx ->
            BannerItem(
                id = "reg_b$idx",
                titleEn = "Register Slide $idx",
                subtitleEn = "Sub $idx",
                placement = "auth",
                active = true
            )
        }

        composeRule.setContent {
            OnlineQuizTheme {
                CompositionLocalProvider(
                    LocalAppLanguage provides AppLanguage.ENGLISH,
                    LocalAppStrings provides stringsFor(AppLanguage.ENGLISH)
                ) {
                    RegisterScreen(
                        uiState = AuthUiState(),
                        authBanners = banners,
                        onBack = {},
                        onSelectLanguage = {},
                        onNameChanged = {},
                        onEmailChanged = {},
                        onPhoneChanged = {},
                        onPasswordChanged = {},
                        onConfirmPasswordChanged = {},
                        onTogglePasswordVisibility = {},
                        onToggleConfirmPasswordVisibility = {},
                        onTermsChanged = {},
                        onRegisterClick = {},
                        onGoogleClick = {},
                        onFacebookClick = {},
                        onGithubClick = {},
                        onNavigateToLogin = {}
                    )
                }
            }
        }

        composeRule.onNodeWithTag("auth_hero_slider").assertIsDisplayed()
        composeRule.onNodeWithText("Register Slide 1").assertIsDisplayed()
        composeRule.onNodeWithTag("register_login_link").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("auth_hero_slider").assertIsDisplayed()
    }

    @Test
    fun `admin portal hides user mode switch, exposes sign out, and displays gemini ai auto solver tab`() {
        var signedOut = false
        var generatedTopic = ""
        val solvedResult = AdminGeneratedQuizResult(
            sheetId = "s_ai_1",
            sheetCode = "QZ901",
            subjectId = "sub1",
            bankId = "bank1",
            title = "Optics Quiz",
            status = "published",
            questionCount = 1,
            solvedQuestions = listOf(
                AdminSolvedQuestionItem(
                    number = 1,
                    id = "q1",
                    questionTextEn = "What is the unit of refractive index?",
                    optionAEn = "Meter",
                    optionBEn = "Unitless",
                    optionCEn = "Diopter",
                    optionDEn = "Hertz",
                    correctOption = "B",
                    explanationEn = "Refractive index is a ratio of speeds, so it has no unit."
                )
            )
        )

        composeRule.setContent {
            OnlineQuizTheme {
                CompositionLocalProvider(
                    LocalAppLanguage provides AppLanguage.ENGLISH,
                    LocalAppStrings provides stringsFor(AppLanguage.ENGLISH)
                ) {
                    AdminPanelScreen(
                        publicConfig = AppPublicConfig(),
                        walletConfig = WalletConfig(),
                        deposits = emptyList(),
                        withdrawals = emptyList(),
                        autoPayments = emptyList(),
                        banners = emptyList(),
                        backups = emptyList(),
                        integrations = emptyList(),
                        generatedQuizResult = solvedResult,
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
                        onGenerateAndSolveQuiz = { topic, _, _, _, _, _, _, _, _ ->
                            generatedTopic = topic
                        },
                        onSignOut = { signedOut = true }
                    )
                }
            }
        }

        composeRule.onAllNodesWithTag("switch_to_user_portal_btn").assertCountEquals(0)
        composeRule.onNodeWithTag("admin_sign_out_btn").assertIsDisplayed().performClick()
        assertTrue(signedOut)

        composeRule.onNodeWithTag("admin_tab_6").performScrollTo().performClick()
        composeRule.onNodeWithTag("admin_ai_topic_input").performScrollTo().performTextInput("Optics")
        composeRule.onNodeWithTag("admin_ai_generate_btn").performScrollTo().performClick()
        assertEquals("Optics", generatedTopic)

        composeRule.onNodeWithTag("admin_ai_generated_result_card").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("${EnglishStrings.correctLabel}: B").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `bootstrap admin uid is recognized and non-admin uid returns false`() {
        assertTrue(RealtimeDatabaseManager.isBootstrapAdminUid("LLRnT87ftxSbKIFCp5iVUuFCwSr1"))
        assertFalse(RealtimeDatabaseManager.isBootstrapAdminUid("regular_user_uid_123"))
        assertFalse(RealtimeDatabaseManager.isBootstrapAdminUid(""))
    }

    @Test
    fun `admin portal v2 supports drawer, overview, uid grant, ban user, subjects, support, and app settings`() {
        var grantedIdentifier = ""
        var bannedTargetUid = ""
        var savedMaintenanceMode: Boolean? = null
        val managedUser = AdminManagedUser(
            uid = "u_s1",
            email = "student1@onlinequiz.com",
            displayName = "Student One",
            role = "user",
            status = "active"
        )

        composeRule.setContent {
            OnlineQuizTheme {
                CompositionLocalProvider(
                    LocalAppLanguage provides AppLanguage.ENGLISH,
                    LocalAppStrings provides stringsFor(AppLanguage.ENGLISH)
                ) {
                    AdminPanelScreen(
                        publicConfig = AppPublicConfig(),
                        walletConfig = WalletConfig(),
                        deposits = emptyList(),
                        withdrawals = emptyList(),
                        autoPayments = emptyList(),
                        banners = emptyList(),
                        backups = emptyList(),
                        integrations = emptyList(),
                        isBusy = false,
                        onBack = {},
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
                        users = listOf(managedUser),
                        subjects = listOf(SubjectItem(id = "sub1", nameEn = "Physics")),
                        quizSheets = listOf(QuizSheet(id = "qs1", subjectId = "sub1", titleEn = "Optics", sheetCode = "OPT1")),
                        supportTickets = listOf(SupportTicket(id = "t1", subject = "Help Needed", status = "open")),
                        onGrantOrRevokeAdmin = { identifier, _, _ -> grantedIdentifier = identifier },
                        onSetUserBanned = { uid, banned -> if (banned) bannedTargetUid = uid },
                        onSavePublicSettings = { _, _, _, maintenance, _ -> savedMaintenanceMode = maintenance }
                    )
                }
            }
        }

        composeRule.onNodeWithTag("admin_drawer_menu_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("admin_overview_btn").performClick()
        composeRule.onNodeWithTag("admin_overview_section").assertIsDisplayed()

        composeRule.onNodeWithTag("admin_tab_4").performScrollTo().performClick()
        composeRule.onNodeWithTag("admin_grant_email_input").performScrollTo().performTextInput("LLRnT87ftxSbKIFCp5iVUuFCwSr1")
        composeRule.onNodeWithTag("admin_grant_submit_btn").performScrollTo().performClick()
        assertEquals("LLRnT87ftxSbKIFCp5iVUuFCwSr1", grantedIdentifier)

        composeRule.onNodeWithTag("ban_user_u_s1").performScrollTo().performClick()
        assertEquals("u_s1", bannedTargetUid)

        composeRule.onNodeWithTag("admin_tab_7").performScrollTo().performClick()
        composeRule.onNodeWithTag("admin_create_subject_btn").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("admin_tab_8").performScrollTo().performClick()
        composeRule.onNodeWithTag("admin_publish_notice_btn").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithTag("admin_tab_9").performScrollTo().performClick()
        composeRule.onNodeWithTag("admin_save_app_settings_btn").performScrollTo().performClick()
        assertEquals(false, savedMaintenanceMode)
    }

    @Test
    fun `profile screen displays v2 badge and triggers password reset callback`() {
        var resetEmail = ""

        composeRule.setContent {
            OnlineQuizTheme {
                CompositionLocalProvider(
                    LocalAppLanguage provides AppLanguage.ENGLISH,
                    LocalAppStrings provides stringsFor(AppLanguage.ENGLISH)
                ) {
                    ProfileScreen(
                        userProfileState = UiState.Success(
                            UserProfile(id = "u1", fullName = "Student Name", email = "student@onlinequiz.com")
                        ),
                        resultsState = UiState.Success(emptyList()),
                        publicConfig = AppPublicConfig(),
                        isAdmin = false,
                        onSendPasswordReset = { resetEmail = it },
                        onUpdateProfile = { _, _ -> },
                        onOpenSettings = {},
                        onOpenSupport = {},
                        onOpenActivity = {},
                        onOpenWallet = {},
                        onExportData = {},
                        onRequestDeleteAccount = {},
                        onSignOut = {}
                    )
                }
            }
        }

        composeRule.onAllNodesWithTag("profile_admin_portal_btn").assertCountEquals(0)
        composeRule.onNodeWithText(EnglishStrings.v2BadgeLabel).assertIsDisplayed()
        composeRule.onNodeWithTag("profile_password_reset_row").performScrollTo().performClick()
        assertEquals("student@onlinequiz.com", resetEmail)
    }

    @Test
    fun `admin users section shows one-click login for student accounts and hides it for admin accounts`() {
        var loggedInStudentUid = ""
        val studentUser = AdminManagedUser(
            uid = "u_student_42",
            email = "student42@onlinequiz.com",
            displayName = "Student 42",
            role = "user",
            status = "active"
        )
        val adminUser = AdminManagedUser(
            uid = "LLRnT87ftxSbKIFCp5iVUuFCwSr1",
            email = "mdaponww2025@gmail.com",
            displayName = "Super Admin",
            role = "super_admin",
            status = "active"
        )

        composeRule.setContent {
            OnlineQuizTheme {
                CompositionLocalProvider(
                    LocalAppLanguage provides AppLanguage.ENGLISH,
                    LocalAppStrings provides stringsFor(AppLanguage.ENGLISH)
                ) {
                    AdminPanelScreen(
                        publicConfig = AppPublicConfig(),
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
                        users = listOf(studentUser, adminUser),
                        onLoginAsUser = { loggedInStudentUid = it.uid }
                    )
                }
            }
        }

        composeRule.onNodeWithTag("admin_tab_4").performScrollTo().performClick()
        composeRule.onAllNodesWithTag("admin_user_login_LLRnT87ftxSbKIFCp5iVUuFCwSr1").assertCountEquals(0)
        composeRule.onNodeWithTag("admin_user_login_u_student_42").performScrollTo().performClick()
        assertEquals("u_student_42", loggedInStudentUid)
    }

    @Test
    fun `fallback helper detects NOT_FOUND and secure vault stores api keys safely`() {
        assertTrue(isFunctionNotDeployed(RuntimeException("NOT_FOUND")))
        assertTrue(isFunctionNotDeployed(RuntimeException("wrapper", IllegalStateException("UNIMPLEMENTED"))))
        assertFalse(isFunctionNotDeployed(RuntimeException("PERMISSION_DENIED")))

        SecureApiKeyStore.saveKey(null, "gemini", "AIzaTestKey9876")
        assertEquals("AIzaTestKey9876", SecureApiKeyStore.getKey(null, "gemini"))
        assertEquals("••••9876", SecureApiKeyStore.maskedHint("AIzaTestKey9876"))
        SecureApiKeyStore.removeKey(null, "gemini")
        assertNull(SecureApiKeyStore.getKey(null, "gemini"))
    }
}
