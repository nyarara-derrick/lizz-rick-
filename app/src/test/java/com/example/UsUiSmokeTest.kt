package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h915dp-xxhdpi")
class UsUiSmokeTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun unlockPin_displaysPrivateChatCardAndChatTab_andOpensChatScreen() {
        composeRule.mainClock.autoAdvance = false

        // 1. Verify PIN lock screen renders
        composeRule.mainClock.advanceTimeBy(100)
        composeRule.onNodeWithTag("pin_digit_0").assertIsDisplayed()

        // 2. Enter PIN 0112
        composeRule.onNodeWithTag("pin_digit_0").performClick()
        composeRule.mainClock.advanceTimeBy(50)
        composeRule.onNodeWithTag("pin_digit_1").performClick()
        composeRule.mainClock.advanceTimeBy(50)
        composeRule.onNodeWithTag("pin_digit_1").performClick()
        composeRule.mainClock.advanceTimeBy(50)
        composeRule.onNodeWithTag("pin_digit_2").performClick()

        // Advance Robolectric MainLooper so ViewModel's viewModelScope delay(140L) executes
        org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper())
            .idleFor(java.time.Duration.ofMillis(300))
        repeat(10) { composeRule.mainClock.advanceTimeByFrame() }
        composeRule.mainClock.advanceTimeBy(600)

        // 3. Verify Home Screen shows Private Chat Quick Card, Truth or Dare Card, and Chat + Play tabs
        composeRule.onNodeWithTag("home_private_chat_card").assertIsDisplayed()
        composeRule.onNodeWithTag("home_truth_or_dare_card").assertIsDisplayed()
        composeRule.onNodeWithTag("tab_chat").assertIsDisplayed()
        composeRule.onNodeWithTag("tab_truth_or_dare").assertIsDisplayed()

        // 4. Tap the Chat tab and verify ChatScreen features render cleanly
        composeRule.onNodeWithTag("tab_chat").performClick()
        repeat(6) { composeRule.mainClock.advanceTimeByFrame() }
        composeRule.mainClock.advanceTimeBy(400)

        composeRule.onNodeWithText("Rick & Lizz • Private DMs").assertIsDisplayed()
        composeRule.onNodeWithTag("sender_toggle_rick").assertIsDisplayed()
        composeRule.onNodeWithTag("sender_toggle_lizz").assertIsDisplayed()
        composeRule.onNodeWithTag("chat_theme_button").assertIsDisplayed()
        composeRule.onNodeWithTag("chat_audio_call_button").assertIsDisplayed()
        composeRule.onNodeWithTag("chat_video_call_button").assertIsDisplayed()
        composeRule.onNodeWithTag("chat_attach_photo_button").assertIsDisplayed()
        composeRule.onNodeWithTag("chat_record_voice_button").assertIsDisplayed()
        composeRule.onNodeWithTag("chat_message_input").assertIsDisplayed()

        // 5. Switch sender to Lizz, type a message, send, and verify bubble renders
        composeRule.onNodeWithTag("sender_toggle_lizz").performClick()
        composeRule.onNodeWithTag("chat_message_input").performTextInput("Love you Rick!")
        repeat(4) { composeRule.mainClock.advanceTimeByFrame() }
        composeRule.onNodeWithTag("chat_send_button").performClick()
        composeRule.waitUntil(timeoutMillis = 6000L) {
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
            composeRule.mainClock.advanceTimeByFrame()
            composeRule.onAllNodesWithText("Love you Rick!").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithText("Love you Rick!").assertIsDisplayed()

        // 6. Open Synced Chat Themes sheet and apply Velvet Plum (which closes the sheet)
        composeRule.onNodeWithTag("chat_theme_button").performClick()
        composeRule.waitUntil(timeoutMillis = 5000L) {
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
            composeRule.mainClock.advanceTimeByFrame()
            composeRule.onAllNodesWithTag("chat_theme_option_velvet_plum").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("chat_theme_option_velvet_plum").performClick()
        composeRule.waitUntil(timeoutMillis = 5000L) {
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
            composeRule.mainClock.advanceTimeByFrame()
            composeRule.onAllNodesWithTag("chat_theme_option_velvet_plum").fetchSemanticsNodes().isEmpty()
        }

        // 7. Navigate to Truth or Dare tab
        composeRule.onNodeWithTag("tab_truth_or_dare").performClick()
        composeRule.waitUntil(timeoutMillis = 5000L) {
            org.robolectric.Shadows.shadowOf(android.os.Looper.getMainLooper()).idle()
            composeRule.mainClock.advanceTimeByFrame()
            composeRule.onAllNodesWithTag("tod_pick_truth_button").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("tod_pick_truth_button").assertIsDisplayed()
        composeRule.onNodeWithTag("tod_pick_dare_button").assertIsDisplayed()
    }
}
