package com.example

import android.Manifest
import android.app.Application
import android.app.NotificationManager
import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextClearance
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.core.common.UiState
import com.example.core.localization.AppLanguage
import com.example.core.localization.LocalAppLanguage
import com.example.core.localization.LocalAppStrings
import com.example.core.localization.stringsFor
import com.example.core.notifications.OnlineQuizMessagingService
import com.example.core.theme.OnlineQuizTheme
import com.example.data.model.AdminAuditLogItem
import com.example.data.model.AdminQuestionItem
import com.example.data.model.AppPublicConfig
import com.example.data.model.BannerItem
import com.example.data.model.EducationalBenefit
import com.example.data.model.FcmInstallationItem
import com.example.data.model.GlobalAnnouncement
import com.example.data.model.NotificationItem
import com.example.data.model.PublicCouponItem
import com.example.data.model.PushNotificationConfig
import com.example.data.model.QuestionReportItem
import com.example.data.model.QuizResult
import com.example.data.model.QuizSession
import com.example.data.model.WalletConfig
import com.example.feature.activity.NotificationsScreen
import com.example.feature.admin.AdminPanelScreen
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class NotificationPushRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `showSystemPushNotification creates high priority notification and deduplicates by id`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val nm = app.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        Shadows.shadowOf(app).denyPermissions(Manifest.permission.POST_NOTIFICATIONS)
        val deniedResult = OnlineQuizMessagingService.showSystemPushNotification(
            context = app,
            notificationId = "n_denied",
            title = "Blocked Notice",
            body = "Should not post without permission"
        )
        assertFalse(deniedResult)

        Shadows.shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        val postedFirst = OnlineQuizMessagingService.showSystemPushNotification(
            context = app,
            notificationId = "push_test_1",
            title = "Live Quiz Alert",
            body = "New Physics Quiz is live now!",
            category = "exams",
            deepLink = "notifications"
        )
        assertTrue(postedFirst)

        val channel = nm.getNotificationChannel("online_quiz_push")
        assertNotNull(channel)
        assertEquals(NotificationManager.IMPORTANCE_HIGH, channel.importance)

        val postedNotifs = Shadows.shadowOf(nm).allNotifications
        assertEquals(1, postedNotifs.size)

        // Second call with same notificationId should be deduplicated unless bypassDedup = true
        val postedDup = OnlineQuizMessagingService.showSystemPushNotification(
            context = app,
            notificationId = "push_test_1",
            title = "Live Quiz Alert",
            body = "New Physics Quiz is live now!",
            bypassDedup = false
        )
        assertFalse(postedDup)

        val postedBypass = OnlineQuizMessagingService.showSystemPushNotification(
            context = app,
            notificationId = "push_test_1",
            title = "Live Quiz Alert",
            body = "Updated message",
            bypassDedup = true
        )
        assertTrue(postedBypass)

        // Different dedupKey (versioned re-send / edit) should post cleanly without bypassDedup and emit an InAppPushAlert
        runBlocking {
            val alertDeferred = async(start = kotlinx.coroutines.CoroutineStart.UNDISPATCHED) {
                OnlineQuizMessagingService.inAppPushAlerts.first()
            }
            val postedVersioned = OnlineQuizMessagingService.showSystemPushNotification(
                context = app,
                notificationId = "push_test_1",
                title = "Live Quiz Alert v2",
                body = "Edited push body",
                dedupKey = "push_test_1_2000",
                emitInAppAlert = true
            )
            assertTrue(postedVersioned)
            val alert = kotlinx.coroutines.withTimeout(3000L) { alertDeferred.await() }
            assertEquals("push_test_1", alert.id)
            assertEquals("Live Quiz Alert v2", alert.title)
        }

        // Installation document IDs are scoped per userId so switching accounts never hits cross-user Firestore rules
        val docUserA = OnlineQuizMessagingService.computeInstallationDocId(app, "uid_alpha")
        val docUserB = OnlineQuizMessagingService.computeInstallationDocId(app, "uid_beta")
        assertTrue(docUserA.startsWith("uid_alpha_"))
        assertTrue(docUserB.startsWith("uid_beta_"))
        assertNotEquals(docUserA, docUserB)
    }

    @Test
    fun `admin push center supports publish, schedule, push now, edit, delete, and vapid save`() {
        var publishedTitle = ""
        var publishedBody = ""
        var publishedAudience = ""
        var publishedTargetUid = ""
        var publishedScheduledMs = -1L

        var editedId = ""
        var editedTitle = ""
        var editedBody = ""
        var pushedNowId = ""
        var resentId = ""
        var deletedId = ""
        var savedVapid = ""
        var reviewedDraftId = ""
        var reviewedDraftApprove = false
        var publishedResultId = ""
        var finalizedSessionId = ""

        val vapidCert = "BCX3txyGs6unrrcvgk0est6SN7C80YlXBARWgrATafgPz7LUV0H2Pi4SM-rWiipjcQWdV7iiJX9btBAgwV7ptgo"

        val existingNotices = listOf(
            GlobalAnnouncement(
                id = "n_sched_1",
                titleEn = "Scheduled Exam",
                bodyEn = "Starts at 8 PM",
                category = "exams",
                status = "scheduled",
                scheduledAtMs = System.currentTimeMillis() + 300_000L
            ),
            GlobalAnnouncement(
                id = "n_sent_1",
                titleEn = "Sent Welcome",
                bodyEn = "Welcome to Online Quiz",
                category = "announcements",
                status = "sent",
                deliveredCount = 12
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
                        notifications = existingNotices,
                        fcmInstallations = listOf(
                            FcmInstallationItem(
                                id = "dev_1",
                                userId = "u_student",
                                token = "fcm_sample_token_1234567890",
                                platform = "android"
                            )
                        ),
                        pushConfig = PushNotificationConfig(
                            webPushVapidKey = vapidCert,
                            pushEnabled = true,
                            autoDispatchScheduled = true
                        ),
                        onPublishOrScheduleNotice = { title, body, _, _, schedMs, audience, uid ->
                            publishedTitle = title
                            publishedBody = body
                            publishedScheduledMs = schedMs
                            publishedAudience = audience
                            publishedTargetUid = uid
                        },
                        onEditNotice = { id, title, body, _, _, _, _, _, _ ->
                            editedId = id
                            editedTitle = title
                            editedBody = body
                        },
                        onPushScheduledNow = { pushedNowId = it.id },
                        onResendNotice = { resentId = it.id },
                        onDeleteNotice = { deletedId = it },
                        onSavePushConfig = { key, _, _ -> savedVapid = key },
                        draftQuestions = listOf(
                            AdminQuestionItem(
                                id = "dq_1",
                                questionTextEn = "What is the speed of light?",
                                optionAEn = "3e8 m/s",
                                optionBEn = "3e5 m/s",
                                correctOption = "A",
                                status = "draft"
                            )
                        ),
                        pendingResults = listOf(
                            QuizResult(
                                id = "res_1",
                                userId = "u_student",
                                titleEn = "Physics Mock",
                                score = 9.0,
                                totalMarks = 10.0,
                                published = false
                            )
                        ),
                        activeSessions = listOf(
                            QuizSession(
                                id = "sess_1",
                                userId = "u_student",
                                titleEn = "Chemistry Live",
                                status = "in_progress",
                                questionCount = 10,
                                acceptedCount = 6
                            )
                        ),
                        auditLogs = listOf(
                            AdminAuditLogItem(
                                id = "log_1",
                                actorEmail = "mdaponww2025@gmail.com",
                                action = "PUBLISH_PUSH_NOTIFICATION",
                                targetType = "notification",
                                targetId = "n_sent_1",
                                details = "Delivered to 12 devices"
                            )
                        ),
                        onReviewDraftQuestion = { qId, approve ->
                            reviewedDraftId = qId
                            reviewedDraftApprove = approve
                        },
                        onPublishResult = { publishedResultId = it },
                        onFinalizeSession = { finalizedSessionId = it }
                    )
                }
            }
        }

        // Open Push Notifications Center tab (index 10)
        composeRule.onNodeWithTag("admin_tab_10").performScrollTo().performClick()

        // Publish a scheduled targeted push notification
        composeRule.onNodeWithTag("admin_push_title_input").performScrollTo().performTextInput("Exam Reminder")
        composeRule.onNodeWithTag("admin_push_body_input").performScrollTo().performTextInput("Join Biology test in 10 mins")
        composeRule.onNodeWithTag("target_user_chip").performScrollTo().performClick()
        composeRule.onNodeWithTag("target_user_input").performScrollTo().performTextInput("student_uid_42")
        composeRule.onNodeWithTag("mode_schedule_chip").performScrollTo().performClick()
        composeRule.onNodeWithTag("admin_publish_notice_btn").performScrollTo().performClick()

        assertEquals("Exam Reminder", publishedTitle)
        assertEquals("Join Biology test in 10 mins", publishedBody)
        assertEquals("user", publishedAudience)
        assertEquals("student_uid_42", publishedTargetUid)
        assertTrue(publishedScheduledMs > System.currentTimeMillis())

        // Save VAPID Web Push Certificate & verify no demo test push button exists
        composeRule.onNodeWithTag("admin_save_push_cfg_btn").performScrollTo().performClick()
        assertEquals(vapidCert, savedVapid)
        composeRule.onAllNodesWithTag("admin_test_push_btn").assertCountEquals(0)

        // Push scheduled item now & resend sent item
        composeRule.onNodeWithTag("push_now_n_sched_1").performScrollTo().performClick()
        assertEquals("n_sched_1", pushedNowId)

        composeRule.onNodeWithTag("resend_push_n_sent_1").performScrollTo().performClick()
        assertEquals("n_sent_1", resentId)

        // Edit existing sent notice
        composeRule.onNodeWithTag("edit_notice_n_sent_1").performScrollTo().performClick()
        composeRule.onNodeWithTag("edit_notice_title_input").performTextClearance()
        composeRule.onNodeWithTag("edit_notice_title_input").performTextInput("Updated Welcome")
        composeRule.onNodeWithTag("save_edit_notice_btn").performClick()
        assertEquals("n_sent_1", editedId)
        assertEquals("Updated Welcome", editedTitle)
        assertEquals("Welcome to Online Quiz", editedBody)

        // Delete existing notice with confirmation dialog
        composeRule.onNodeWithTag("delete_notice_n_sent_1").performScrollTo().performClick()
        composeRule.onNodeWithTag("confirm_delete_notice_btn").performClick()
        assertEquals("n_sent_1", deletedId)

        // Switch to Operations tab (index 11) and verify draft approve/reject, result release, session close & audit logs
        composeRule.onNodeWithTag("admin_tab_11").performScrollTo().performClick()
        composeRule.onNodeWithTag("approve_draft_dq_1").performScrollTo().performClick()
        assertEquals("dq_1", reviewedDraftId)
        assertTrue(reviewedDraftApprove)

        composeRule.onNodeWithTag("reject_draft_dq_1").performScrollTo().performClick()
        assertEquals("dq_1", reviewedDraftId)
        assertFalse(reviewedDraftApprove)

        composeRule.onNodeWithTag("publish_result_res_1").performScrollTo().performClick()
        assertEquals("res_1", publishedResultId)

        composeRule.onNodeWithTag("finalize_session_sess_1").performScrollTo().performClick()
        assertEquals("sess_1", finalizedSessionId)

        composeRule.onNodeWithText("PUBLISH PUSH NOTIFICATION").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `admin banner toggle, coupon create, and question report resolve callbacks work`() {
        var toggledBannerId = ""
        var toggledBannerState = true
        var createdCouponCode = ""
        var resolvedReportId = ""
        var resolvedReportStatus = ""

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
                        banners = listOf(
                            BannerItem(id = "ban_1", titleEn = "Hero Banner", placement = "home", active = true)
                        ),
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
                        coupons = listOf(PublicCouponItem(id = "cp1", code = "FREE50", active = true)),
                        benefits = listOf(EducationalBenefit(id = "ben1", titleEn = "Physics Pack", pointsCost = 100L, active = true)),
                        questionReports = listOf(
                            QuestionReportItem(id = "rep_1", questionId = "q_100", sheetId = "s_1", reason = "Wrong answer option", status = "open")
                        ),
                        onToggleBannerActive = { id, active ->
                            toggledBannerId = id
                            toggledBannerState = active
                        },
                        onCreateCoupon = { code, _, _, _, _ ->
                            createdCouponCode = code
                        },
                        onUpdateReportStatus = { id, status ->
                            resolvedReportId = id
                            resolvedReportStatus = status
                        }
                    )
                }
            }
        }

        // Sliders tab (index 3)
        composeRule.onNodeWithTag("admin_tab_3").performScrollTo().performClick()
        composeRule.onNodeWithTag("toggle_banner_ban_1").performScrollTo().performClick()
        assertEquals("ban_1", toggledBannerId)
        assertFalse(toggledBannerState)

        // Subjects & Quizzes / Coupons & Benefits tab (index 7)
        composeRule.onNodeWithTag("admin_tab_7").performScrollTo().performClick()
        composeRule.onNodeWithTag("admin_coupon_code_input").performScrollTo().performTextInput("EID2026")
        composeRule.onNodeWithTag("admin_create_coupon_btn").performScrollTo().performClick()
        assertEquals("EID2026", createdCouponCode)

        // Support & Question Reports tab (index 8)
        composeRule.onNodeWithTag("admin_tab_8").performScrollTo().performClick()
        composeRule.onNodeWithTag("resolve_report_rep_1").performScrollTo().performClick()
        assertEquals("rep_1", resolvedReportId)
        assertEquals("resolved", resolvedReportStatus)
    }

    @Test
    fun `notifications screen shows push status card and excludes demo test push button`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        Shadows.shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)

        composeRule.setContent {
            OnlineQuizTheme {
                CompositionLocalProvider(
                    LocalAppLanguage provides AppLanguage.ENGLISH,
                    LocalAppStrings provides stringsFor(AppLanguage.ENGLISH)
                ) {
                    NotificationsScreen(
                        notificationsState = UiState.Success(
                            listOf(
                                NotificationItem(
                                    id = "n1",
                                    titleEn = "Quiz Ready",
                                    bodyEn = "Your daily quiz is live",
                                    category = "exams",
                                    read = false
                                )
                            )
                        ),
                        onBack = {},
                        onMarkRead = {},
                        onMarkAllRead = {}
                    )
                }
            }
        }

        composeRule.onNodeWithTag("notif_push_status_card").assertIsDisplayed()
        composeRule.onNodeWithText("Quiz Ready").performScrollTo().assertIsDisplayed()
        composeRule.onAllNodesWithTag("test_local_push_btn").assertCountEquals(0)
    }

    @Test
    fun `notifications screen error state card invokes onRetry callback`() {
        var retried = false
        composeRule.setContent {
            OnlineQuizTheme {
                CompositionLocalProvider(
                    LocalAppLanguage provides AppLanguage.ENGLISH,
                    LocalAppStrings provides stringsFor(AppLanguage.ENGLISH)
                ) {
                    NotificationsScreen(
                        notificationsState = UiState.Error("Sync error"),
                        onBack = {},
                        onMarkRead = {},
                        onMarkAllRead = {},
                        onRetry = { retried = true }
                    )
                }
            }
        }

        composeRule.onNodeWithText("Retry").performScrollTo().performClick()
        assertTrue(retried)
    }
}
