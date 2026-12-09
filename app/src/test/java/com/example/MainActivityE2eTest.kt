package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class MainActivityE2eTest {

    @get:Rule
    val composeRule = androidx.compose.ui.test.junit4.createAndroidComposeRule<MainActivity>()

    @Test
    fun `real MainActivity login with AMR-2026 enters AuthenticatedShell and navigates all tabs cleanly`() {
        // Wait for animated splash and tap Skip so AuthGateScreen is active on top
        composeRule.waitUntil(timeoutMillis = 10_000L) {
            composeRule.onAllNodesWithTag("splash_overlay").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("splash_skip_button").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithTag("splash_overlay").fetchSemanticsNodes().isEmpty()
        }

        // Wait until login screen is ready
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithTag("access_code_input").fetchSemanticsNodes().isNotEmpty()
        }

        composeRule.onNodeWithTag("access_code_input").performScrollTo().performTextInput("AMR-2026")
        composeRule.onNodeWithTag("code_signin_button").performScrollTo().performClick()

        // Verify AuthenticatedShell mounts with all 6 navigation destinations cleanly (no NPE on AppDestination)
        composeRule.waitUntil(timeoutMillis = 10_000L) {
            composeRule.onAllNodesWithTag("nav_home").fetchSemanticsNodes().isNotEmpty()
        }

        val tabs = listOf("nav_home", "nav_map", "nav_roads", "nav_wir", "nav_lab", "nav_more")
        tabs.forEach { tag ->
            assertTrue("Expected navigation item $tag", composeRule.onAllNodesWithTag(tag).fetchSemanticsNodes().isNotEmpty())
            composeRule.onNodeWithTag(tag).performClick()
            composeRule.waitForIdle()
        }

        // Verify Settings tab and in-app Access Code switching works without crashing
        composeRule.onNodeWithTag("nav_more").performClick()
        composeRule.onNodeWithTag("more_tab_SETTINGS").performClick()
        composeRule.onNodeWithTag("in_app_switch_code_input").assertIsDisplayed()
        composeRule.onNodeWithTag("settings_admin_lazy_list")
            .performScrollToNode(androidx.compose.ui.test.hasTestTag("admin_add_code_btn"))
        composeRule.onNodeWithTag("admin_add_code_btn").assertIsDisplayed()

        // Sign out returns cleanly to login screen
        composeRule.onNodeWithTag("settings_admin_lazy_list")
            .performScrollToNode(androidx.compose.ui.test.hasTestTag("sign_out_button"))
        composeRule.onNodeWithTag("sign_out_button").performClick()
        composeRule.waitUntil(timeoutMillis = 5_000L) {
            composeRule.onAllNodesWithTag("access_code_input").fetchSemanticsNodes().isNotEmpty()
        }
    }
}
