package com.example

import android.Manifest
import android.app.Application
import android.content.Context
import android.content.ContextWrapper
import android.os.Looper
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.example.rtc.AgoraCallManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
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
import java.time.Duration

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h915dp-xxhdpi")
class AgoraCallMultitaskingTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun agoraCallManager_resolveSafeAppContext_neverReturnsNullWhenBaseContextReturnsNullAppContext() {
        val realApp = ApplicationProvider.getApplicationContext<Application>()
        UsApplication.ensureInitialized(realApp)

        val brokenWrapper = object : ContextWrapper(realApp) {
            override fun getApplicationContext(): Context? = null
        }

        val resolved = AgoraCallManager.resolveSafeAppContext(brokenWrapper)
        assertNotNull(resolved)
        assertNotNull(resolved.applicationContext)
    }

    @Test
    fun agoraCallManager_missingMicPermissionReportsClearNoticeWithoutCrashing() {
        val realApp = ApplicationProvider.getApplicationContext<Application>()
        Shadows.shadowOf(realApp).denyPermissions(Manifest.permission.RECORD_AUDIO)

        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
        try {
            val manager = AgoraCallManager(realApp, scope)
            manager.joinCall("rick_lizz_2026_12_01_call", isVideo = false)

            val uiState = manager.state.value
            assertFalse(uiState.isInChannel)
            assertEquals(-3, uiState.lastErrorCode)
            assertTrue(uiState.statusMessage?.contains("Microphone permission") == true)
        } finally {
            scope.cancel()
        }
    }

    @Test
    fun activeCall_canBeMinimized_toUseChatAndTruthOrDare_andReopenedOrEnded() {
        val realApp = ApplicationProvider.getApplicationContext<Application>()
        Shadows.shadowOf(realApp).grantPermissions(
            Manifest.permission.RECORD_AUDIO,
            Manifest.permission.CAMERA
        )

        composeRule.mainClock.autoAdvance = false

        // 1. Unlock with PIN 0112
        composeRule.mainClock.advanceTimeBy(100)
        composeRule.onNodeWithTag("pin_digit_0").performClick()
        composeRule.mainClock.advanceTimeBy(50)
        composeRule.onNodeWithTag("pin_digit_1").performClick()
        composeRule.mainClock.advanceTimeBy(50)
        composeRule.onNodeWithTag("pin_digit_1").performClick()
        composeRule.mainClock.advanceTimeBy(50)
        composeRule.onNodeWithTag("pin_digit_2").performClick()

        Shadows.shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(300))
        repeat(10) { composeRule.mainClock.advanceTimeByFrame() }
        composeRule.mainClock.advanceTimeBy(600)

        // 2. Open Chat tab and start an Audio Call
        composeRule.onNodeWithTag("tab_chat").performClick()
        composeRule.waitUntil(timeoutMillis = 5000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            composeRule.mainClock.advanceTimeByFrame()
            composeRule.onAllNodesWithTag("chat_audio_call_button").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("chat_audio_call_button").performClick()

        // 3. Verify full-screen CallOverlay shows Minimize ("Back to App") and Hangup buttons
        composeRule.waitUntil(timeoutMillis = 5000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            composeRule.mainClock.advanceTimeByFrame()
            composeRule.onAllNodesWithTag("call_minimize_button").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("call_minimize_button").assertIsDisplayed()
        composeRule.onNodeWithTag("call_hangup_button").assertIsDisplayed()
        composeRule.onNodeWithTag("active_call_banner").assertDoesNotExist()

        // 4. Minimize call -> full-screen overlay closes, persistent Active Call banner appears
        composeRule.onNodeWithTag("call_minimize_button").performClick()
        composeRule.waitUntil(timeoutMillis = 5000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            composeRule.mainClock.advanceTimeByFrame()
            composeRule.onAllNodesWithTag("active_call_banner").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("call_minimize_button").assertDoesNotExist()
        composeRule.onNodeWithTag("active_call_banner").assertIsDisplayed()
        composeRule.onNodeWithTag("active_call_banner_mute").assertIsDisplayed()
        composeRule.onNodeWithTag("active_call_banner_end").assertIsDisplayed()

        // 5. Text in Chat while call stays active in background
        composeRule.onNodeWithTag("chat_message_input").performTextInput("Chatting during our call!")
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.onNodeWithTag("chat_send_button").performClick()
        composeRule.waitUntil(timeoutMillis = 5000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            composeRule.mainClock.advanceTimeByFrame()
            composeRule.onAllNodesWithText("Chatting during our call!").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.mainClock.advanceTimeBy(400)
        repeat(6) { composeRule.mainClock.advanceTimeByFrame() }
        composeRule.onNodeWithText("Chatting during our call!").assertIsDisplayed()
        composeRule.onNodeWithTag("active_call_banner").assertIsDisplayed()

        // 6. Switch to Truth or Dare while call remains active
        composeRule.onNodeWithTag("tab_truth_or_dare").performClick()
        composeRule.waitUntil(timeoutMillis = 5000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            composeRule.mainClock.advanceTimeByFrame()
            composeRule.onAllNodesWithTag("tod_pick_truth_button").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("tod_pick_truth_button").assertIsDisplayed()
        composeRule.onNodeWithTag("active_call_banner").assertIsDisplayed()

        // 7. Toggle mute from floating top banner without leaving call
        composeRule.onNodeWithTag("active_call_banner_mute").performClick()
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.onNodeWithTag("active_call_banner").assertIsDisplayed()

        // 8. Tap Active Call banner to reopen full-screen CallOverlay, then end call cleanly
        composeRule.onNodeWithTag("active_call_banner").performClick()
        composeRule.waitUntil(timeoutMillis = 5000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            composeRule.mainClock.advanceTimeByFrame()
            composeRule.onAllNodesWithTag("call_hangup_button").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("call_hangup_button").assertIsDisplayed()
        composeRule.onNodeWithTag("call_hangup_button").performClick()

        composeRule.waitUntil(timeoutMillis = 5000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            composeRule.mainClock.advanceTimeByFrame()
            composeRule.onAllNodesWithTag("call_hangup_button").fetchSemanticsNodes().isEmpty() &&
                composeRule.onAllNodesWithTag("active_call_banner").fetchSemanticsNodes().isEmpty()
        }
        composeRule.onNodeWithTag("call_hangup_button").assertDoesNotExist()
        composeRule.onNodeWithTag("active_call_banner").assertDoesNotExist()
    }
}
