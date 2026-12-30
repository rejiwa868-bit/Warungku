package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextReplacement
import androidx.test.core.app.ApplicationProvider
import com.example.domain.StaffProfile
import com.example.domain.UserRole
import com.example.ui.WarungApp
import com.example.ui.screens.CloudLoginScreen
import com.example.ui.screens.StaffPinScreen
import com.example.ui.theme.WarungKuTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class WarungRobolectricTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `app name matches WarungKu`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("WarungKu", context.getString(R.string.app_name))
    }

    @Test
    fun `app launches directly into owner dashboard with one-tap role switcher and cloud mode toggle`() {
        composeRule.setContent {
            WarungKuTheme {
                WarungApp()
            }
        }
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("preview_mode_badge").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("preview_mode_badge").assertIsDisplayed()
        composeRule.onNodeWithTag("topbar_role_switcher").assertIsDisplayed().performClick()
        composeRule.waitForIdle()

        // Quick switch to Cashier without PIN
        composeRule.onNodeWithTag("role_switcher_dialog").assertIsDisplayed()
        composeRule.onNodeWithTag("quick_role_card_u-kasir-1").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("pos_tab_new").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("pos_tab_new").assertIsDisplayed()

        // Switch back to Owner
        composeRule.onNodeWithTag("topbar_role_switcher").performClick()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("quick_role_card_u-owner").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("nav_reports").fetchSemanticsNodes().isNotEmpty()
        }

        // Open Reports -> switch to Cloud Mode -> return to Preview Mode
        composeRule.onNodeWithTag("nav_reports").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("reports_list").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("reports_list")
            .performScrollToNode(hasText("Audit Log Aktivitas Sensitif", substring = true))
        composeRule.onNodeWithTag("enable_cloud_mode_button").performScrollTo()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("enable_cloud_mode_button").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("back_to_preview_button").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("back_to_preview_button").performScrollTo()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("back_to_preview_button").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("preview_mode_badge").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("preview_mode_badge").assertIsDisplayed()
    }

    @Test
    fun `cloud login screen displays setup guidance when unconfigured and submits credentials`() {
        var submittedEmail = ""
        var submittedPassword = ""
        composeRule.setContent {
            WarungKuTheme {
                CloudLoginScreen(
                    isSupabaseConfigured = false,
                    isBusy = false,
                    errorMessage = null,
                    onLogin = { e, p ->
                        submittedEmail = e
                        submittedPassword = p
                    },
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("login_email_input")
            .performScrollTo()
            .performTextReplacement("owner@warungku.id")
        composeRule.onNodeWithTag("login_password_input")
            .performScrollTo()
            .performTextReplacement("secret123")
        composeRule.onNodeWithTag("login_submit_button").performScrollTo()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("login_submit_button").performClick()
        composeRule.waitForIdle()

        assertEquals("owner@warungku.id", submittedEmail)
        assertEquals("secret123", submittedPassword)
    }

    @Test
    fun `staff PIN keypad triggers verification after 4 digits`() {
        var verifiedId = ""
        var verifiedPin = ""
        val staff = listOf(
            StaffProfile("u1", "Pak Hendra", "owner@warungku.id", "0812", UserRole.OWNER, true),
            StaffProfile("u2", "Siti", "siti@warungku.id", "0813", UserRole.CASHIER, true),
        )
        composeRule.setContent {
            WarungKuTheme {
                StaffPinScreen(
                    cloudEmail = "owner@warungku.id",
                    staffList = staff,
                    isBusy = false,
                    pinError = null,
                    onRefreshStaff = {},
                    onVerifyPin = { id, pin ->
                        verifiedId = id
                        verifiedPin = pin
                    },
                    onLogoutCloud = {},
                )
            }
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("staff_card_cashier").performClick()
        composeRule.onNodeWithTag("pin_key_1").performScrollTo().assertIsDisplayed().performClick()
        composeRule.onNodeWithTag("pin_key_1").performClick()
        composeRule.onNodeWithTag("pin_key_1").performClick()
        composeRule.onNodeWithTag("pin_key_1").performClick()
        composeRule.waitForIdle()

        assertEquals("u2", verifiedId)
        assertEquals("1111", verifiedPin)
    }
}
