package com.example

import android.Manifest
import android.app.Application
import android.app.NotificationManager
import android.content.Context
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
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
import com.example.data.model.AppPublicConfig
import com.example.data.model.BannerItem
import com.example.data.model.EducationalBenefit
import com.example.data.model.FcmInstallationItem
import com.example.data.model.GlobalAnnouncement
import com.example.data.model.NotificationItem
import com.example.data.model.PublicCouponItem
import com.example.data.model.PushNotificationConfig
import com.example.data.model.QuestionReportItem
import com.example.data.model.WalletConfig
import com.example.feature.activity.NotificationsScreen
import com.example.feature.admin.AdminPanelScreen
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
        var deletedId = ""
        var savedVapid = ""
        var testPushTriggered = false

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
                        onEditNotice = { id, title, body, _, _, _, _ ->
                            editedId = id
                            editedTitle = title
                            editedBody = body
                        },
                        onPushScheduledNow = { pushedNowId = it.id },
                        onDeleteNotice = { deletedId = it },
                        onSavePushConfig = { key, _, _ -> savedVapid = key },
                        onSendTestPush = { testPushTriggered = true }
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

        // Save VAPID Web Push Certificate & trigger test push
        composeRule.onNodeWithTag("admin_save_push_cfg_btn").performScrollTo().performClick()
        assertEquals(vapidCert, savedVapid)

        composeRule.onNodeWithTag("admin_test_push_btn").performScrollTo().performClick()
        assertTrue(testPushTriggered)

        // Push scheduled item now
        composeRule.onNodeWithTag("push_now_n_sched_1").performScrollTo().performClick()
        assertEquals("n_sched_1", pushedNowId)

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
    fun `notifications screen shows push status card, vapid preview, and test push action`() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        Shadows.shadowOf(app).grantPermissions(Manifest.permission.POST_NOTIFICATIONS)
        var testPushClicked = false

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
                        onMarkAllRead = {},
                        onSendTestPush = { testPushClicked = true }
                    )
                }
            }
        }

        composeRule.onNodeWithTag("notif_push_status_card").assertIsDisplayed()
        composeRule.onNodeWithText("Quiz Ready").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithTag("test_local_push_btn").performScrollTo().performClick()
        assertTrue(testPushClicked)
    }
}
