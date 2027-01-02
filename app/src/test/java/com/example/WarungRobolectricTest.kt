package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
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
import androidx.compose.ui.unit.dp
import com.example.ui.theme.WarungKuTheme
import com.example.ui.theme.WarungStrokeTokens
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
    fun `app name matches Warung Tiga Siti`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("Warung Tiga Siti", context.getString(R.string.app_name))
    }

    @Test
    fun `stroke tokens scale sharply for xxxhdpi displays`() {
        val xxxhdpi = WarungStrokeTokens.forDensity(4f)
        assertEquals(0.5.dp, xxxhdpi.hairline)
        assertEquals(0.5.dp, xxxhdpi.border)
        assertEquals(0.75.dp, xxxhdpi.strongBorder)
        assertEquals(1.25.dp, xxxhdpi.focusedBorder)

        val xhdpi = WarungStrokeTokens.forDensity(2f)
        assertEquals(0.75.dp, xhdpi.hairline)
        assertEquals(1.dp, xhdpi.strongBorder)
    }

    @Test
    fun `app launches directly into dashboard and navigates across adaptive tabs without login`() {
        composeRule.setContent {
            WarungKuTheme {
                WarungApp()
            }
        }
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("preview_mode_badge").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("preview_mode_badge").assertIsDisplayed()

        // Navigate to Kasir (POS) directly without role switcher or PIN
        composeRule.onNodeWithTag("nav_pos").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("pos_tab_new").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("pos_tab_new").assertIsDisplayed()

        // Navigate to dedicated Catering tab and verify overview & master segments
        composeRule.onNodeWithTag("nav_catering").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("catering_overview_list").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("catering_tab_4").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("add_customer_btn").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("add_customer_btn").assertIsDisplayed()

        // Navigate to Catatan (Reports) and verify reset data control is reachable
        composeRule.onNodeWithTag("nav_reports").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("reports_list").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("reports_list")
            .performScrollToNode(hasText("Kembalikan Catatan Awal", substring = true))
        composeRule.onNodeWithTag("reset_preview_data_button").assertIsDisplayed()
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

    @Test
    fun `pos checkout shows animated confirmation for Cash and QRIS payments`() {
        composeRule.setContent {
            WarungKuTheme {
                WarungApp()
            }
        }
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("nav_pos").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("nav_pos").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("pos_menu_card_menu-nasi-putih").fetchSemanticsNodes().isNotEmpty()
        }

        // Complete a Cash payment
        composeRule.onNodeWithTag("pos_menu_card_menu-nasi-putih").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("pos_open_cart_button").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("pos_open_cart_button").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("pos_confirm_sale_button").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("pos_confirm_sale_button").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("pos_success_animation").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("pos_success_animation").assertIsDisplayed()
        composeRule.onNodeWithTag("receipt_new_tx_button").performClick()

        // Complete a QRIS payment
        composeRule.onNodeWithTag("pos_menu_card_menu-nasi-putih").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("pos_open_cart_button").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("pos_open_cart_button").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("pos_pay_qris").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("pos_pay_qris").performScrollTo().performClick()
        composeRule.onNodeWithTag("pos_confirm_sale_button").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("pos_success_animation").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("pos_success_animation").assertIsDisplayed()
        composeRule.onNodeWithTag("receipt_new_tx_button").assertIsDisplayed()
    }

    @Test
    fun `catering order with new customer, WA number, and DP QRIS opens nota receipt sheet`() {
        composeRule.setContent {
            WarungKuTheme {
                WarungApp()
            }
        }
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("nav_catering").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("nav_catering").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("catering_tab_1").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("catering_tab_1").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("catering_orders_add_btn").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("catering_orders_add_btn").performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("order_customer_mode_1").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("order_customer_mode_1").performScrollTo().performClick()
        composeRule.onNodeWithTag("order_new_cust_name").performScrollTo().performTextReplacement("Bu Rina")
        composeRule.onNodeWithTag("order_new_cust_wa").performScrollTo().performTextReplacement("081234567890")
        composeRule.onNodeWithTag("order_event_name_input").performScrollTo().performTextReplacement("Arisan Keluarga")

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("order_menu_chip_menu-nasi-putih").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Diskon (Rp)").performScrollTo()
        composeRule.onNodeWithTag("order_menu_chip_menu-nasi-putih").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("order_pay_mode_1").performScrollTo().performClick()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("order_pay_method_qris").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("order_pay_method_qris").performScrollTo().performClick()
        composeRule.onNodeWithTag("order_dp_amount").performScrollTo()
        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("order_dp_preset_30").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("order_dp_preset_30").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("save_catering_order_btn").performClick()

        composeRule.waitUntil(timeoutMillis = 5_000) {
            composeRule.onAllNodesWithTag("catering_receipt_sheet").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("catering_receipt_hero").assertIsDisplayed()
        composeRule.onNodeWithTag("catering_receipt_wa_direct_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("catering_receipt_share_btn").assertIsDisplayed()
        composeRule.onNodeWithTag("catering_receipt_close_btn").performClick()
    }
}
