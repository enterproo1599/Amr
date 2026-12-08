package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.data.GroundTruthLoader
import com.example.domain.AppLanguage
import com.example.domain.AppThemeMode
import com.example.ui.AuthUiState
import com.example.ui.components.AuthGateScreen
import com.example.ui.theme.AlRifAlMasryTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `app name and ground truth assets load cleanly`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        assertEquals("الريف المصرى", context.getString(R.string.app_name))

        val gt = GroundTruthLoader.loadFromAssets(context)
        assertEquals(46, gt.roads.size)
        assertTrue(gt.deliverySections.size >= 770)
        assertEquals(153.5, gt.comps154Total.totalLengthKm, 0.2)
        assertEquals(6.73, gt.complex7Total.totalLengthKm, 0.1)
        assertEquals(32, gt.basinsTotal.count6000Target)
    }

    @Test
    fun `auth screen renders access code sign in button and mandatory credit footer`() {
        composeTestRule.setContent {
            AlRifAlMasryTheme(themeMode = AppThemeMode.DAY, language = AppLanguage.AR) {
                AuthGateScreen(
                    authState = AuthUiState.SignedOut,
                    language = AppLanguage.AR,
                    onSignInWithCode = { _, _ -> },
                )
            }
        }
        composeTestRule.onNodeWithTag("access_code_input").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("code_signin_button").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithTag("credit_footer_card").performScrollTo().assertIsDisplayed()
    }
}
