package com.example

import android.app.Application
import android.os.Looper
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.PinLockPreferences
import com.example.ui.UsViewModel
import com.example.ui.screens.PinLockScreen
import com.example.ui.theme.UsTheme
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import java.time.Duration

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h915dp-xxhdpi")
class PinLockScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private var fakeEpochMillis = 1_700_000_000_000L

    @Before
    fun setupPinLockTest() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        PinLockPreferences(app).clear()
        fakeEpochMillis = 1_700_000_000_000L
        UsViewModel.epochClock = { fakeEpochMillis }
    }

    @After
    fun tearDownPinLockTest() {
        UsViewModel.epochClock = { System.currentTimeMillis() }
    }

    @Test
    fun pinLockScreen_minimalLayout_showsOnlyLogoTitleAndPinControls_withoutDateOrPinHints() {
        composeRule.setContent {
            UsTheme {
                PinLockScreen(
                    enteredPin = "",
                    errorMessage = null,
                    shakeTrigger = 0,
                    cooldownSeconds = 0,
                    onDigitPress = {},
                    onBackspacePress = {}
                )
            }
        }

        // Only app logo, app title ("Us"), and PIN controls are shown
        composeRule.onNodeWithTag("pin_app_logo").assertIsDisplayed()
        composeRule.onNodeWithTag("pin_app_title").assertIsDisplayed()
        composeRule.onNodeWithText("Us").assertIsDisplayed()
        for (digit in 0..9) {
            composeRule.onNodeWithTag("pin_digit_$digit").assertIsDisplayed()
            composeRule.onNodeWithTag("pin_digit_$digit").assertIsEnabled()
        }
        composeRule.onNodeWithTag("pin_backspace_button").assertIsDisplayed()
        composeRule.onNodeWithTag("pin_backspace_button").assertIsEnabled()

        // No date footer, "dating since" copy, or leaked PIN anywhere on screen
        assertTrue(composeRule.onAllNodesWithText("December", substring = true, ignoreCase = true).fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("Dec 1", substring = true, ignoreCase = true).fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("Est.", substring = true, ignoreCase = true).fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("dating", substring = true, ignoreCase = true).fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("special", substring = true, ignoreCase = true).fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("0112", substring = true).fetchSemanticsNodes().isEmpty())
        assertTrue(composeRule.onAllNodesWithText("Rick & Lizz", substring = true).fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun pinLockScreen_displaysExactWrongPinMessage_andDisablesKeypadDuringCooldown() {
        var errorMsg by mutableStateOf<String?>(UsViewModel.WRONG_PIN_MESSAGE)
        var cooldown by mutableIntStateOf(0)

        composeRule.setContent {
            UsTheme {
                PinLockScreen(
                    enteredPin = "",
                    errorMessage = errorMsg,
                    shakeTrigger = 1,
                    cooldownSeconds = cooldown,
                    onDigitPress = {},
                    onBackspacePress = {}
                )
            }
        }

        // Before lockout: exact wrong PIN message shown and keypad stays enabled
        composeRule.onNodeWithTag("pin_error_message").assertIsDisplayed()
        composeRule.onNodeWithText("woi gai ushasahao ss").assertIsDisplayed()
        composeRule.onNodeWithTag("pin_digit_1").assertIsEnabled()
        composeRule.onNodeWithTag("pin_backspace_button").assertIsEnabled()
        assertTrue(composeRule.onAllNodesWithText("0112", substring = true).fetchSemanticsNodes().isEmpty())

        // During 40s cooldown: countdown is shown and keypad + backspace are disabled
        composeRule.runOnUiThread {
            cooldown = 40
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pin_cooldown_message").assertIsDisplayed()
        composeRule.onNodeWithText("40s", substring = true).assertIsDisplayed()
        for (digit in 0..9) {
            composeRule.onNodeWithTag("pin_digit_$digit").assertIsNotEnabled()
        }
        composeRule.onNodeWithTag("pin_backspace_button").assertIsNotEnabled()

        // Ticking down cooldown updates live seconds cleanly
        composeRule.runOnUiThread {
            cooldown = 12
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithText("12s", substring = true).assertIsDisplayed()

        // Cooldown completed (0s): keypad re-enables
        composeRule.runOnUiThread {
            cooldown = 0
            errorMsg = null
        }
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("pin_digit_0").assertIsEnabled()
        composeRule.onNodeWithTag("pin_backspace_button").assertIsEnabled()
    }

    @Test
    fun viewModel_threeWrongPinsTrigger40SecondCooldown_andResetAfterCooldownEnds() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = UsViewModel(app)
        val looper = Shadows.shadowOf(Looper.getMainLooper())
        looper.idle()

        fun enterPin(pin: String) {
            pin.forEach { vm.onPinDigit(it.toString()) }
        }

        // Attempt 1
        enterPin("9999")
        assertEquals(1, vm.failedPinAttempts.value)
        assertEquals(0, vm.pinCooldownSeconds.value)
        assertEquals("woi gai ushasahao ss", vm.pinErrorMessage.value)
        assertFalse(vm.isUnlocked.value)

        // Attempt 2
        enterPin("8888")
        assertEquals(2, vm.failedPinAttempts.value)
        assertEquals(0, vm.pinCooldownSeconds.value)
        assertEquals("woi gai ushasahao ss", vm.pinErrorMessage.value)
        assertFalse(vm.isUnlocked.value)

        // Attempt 3 -> triggers 40s cooldown
        enterPin("7777")
        assertEquals(3, vm.failedPinAttempts.value)
        assertEquals(40, vm.pinCooldownSeconds.value)
        assertEquals("woi gai ushasahao ss", vm.pinErrorMessage.value)
        assertEquals("", vm.enteredPin.value)
        assertFalse(vm.isUnlocked.value)

        // Further PIN digits (even 0112) and backspace are ignored while cooldown is active
        enterPin("0112")
        vm.onPinBackspace()
        looper.idleFor(Duration.ofMillis(200))
        assertFalse(vm.isUnlocked.value)
        assertEquals("", vm.enteredPin.value)

        fun advanceSeconds(seconds: Long) {
            repeat(seconds.toInt()) {
                fakeEpochMillis += 1_000L
                looper.idleFor(Duration.ofSeconds(1))
            }
        }

        // Live countdown ticks down 1s at a time
        advanceSeconds(1)
        assertEquals(39, vm.pinCooldownSeconds.value)

        advanceSeconds(38)
        assertEquals(1, vm.pinCooldownSeconds.value)
        assertEquals(3, vm.failedPinAttempts.value)

        // Final second completes cooldown -> resets failedPinAttempts back to 0
        advanceSeconds(1)
        assertEquals(0, vm.pinCooldownSeconds.value)
        assertEquals(0, vm.failedPinAttempts.value)
        assertNull(vm.pinErrorMessage.value)

        // Counter reset allows 3 fresh attempts again (1st wrong attempt does NOT lock out)
        enterPin("1234")
        assertEquals(1, vm.failedPinAttempts.value)
        assertEquals(0, vm.pinCooldownSeconds.value)
        assertEquals("woi gai ushasahao ss", vm.pinErrorMessage.value)

        // Correct PIN unlocks and clears failed attempts
        enterPin("0112")
        looper.idleFor(Duration.ofMillis(200))
        assertTrue(vm.isUnlocked.value)
        assertEquals(0, vm.failedPinAttempts.value)
    }

    @Test
    fun viewModel_successfulUnlockResetsFailedAttemptsImmediately() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = UsViewModel(app)
        val looper = Shadows.shadowOf(Looper.getMainLooper())
        looper.idle()

        // 2 wrong attempts
        "5555".forEach { vm.onPinDigit(it.toString()) }
        "6666".forEach { vm.onPinDigit(it.toString()) }
        assertEquals(2, vm.failedPinAttempts.value)

        // Unlock with 0112 immediately resets attempts counter to 0
        "0112".forEach { vm.onPinDigit(it.toString()) }
        assertEquals(0, vm.failedPinAttempts.value)
        assertNull(vm.pinErrorMessage.value)

        looper.idleFor(Duration.ofMillis(200))
        assertTrue(vm.isUnlocked.value)
    }

    @Test
    fun interactiveLockFlow_rendersViewModelStateThroughPinLockScreen() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val vm = UsViewModel(app)
        val looper = Shadows.shadowOf(Looper.getMainLooper())
        composeRule.mainClock.autoAdvance = false

        composeRule.setContent {
            val enteredPin by vm.enteredPin.collectAsState()
            val errorMessage by vm.pinErrorMessage.collectAsState()
            val shakeTrigger by vm.pinShakeTrigger.collectAsState()
            val cooldownSeconds by vm.pinCooldownSeconds.collectAsState()

            UsTheme {
                PinLockScreen(
                    enteredPin = enteredPin,
                    errorMessage = errorMessage,
                    shakeTrigger = shakeTrigger,
                    cooldownSeconds = cooldownSeconds,
                    onDigitPress = vm::onPinDigit,
                    onBackspacePress = vm::onPinBackspace
                )
            }
        }

        // Wait a frame and enter 3 wrong 4-digit PINs via keypad clicks
        composeRule.mainClock.advanceTimeByFrame()
        repeat(3) {
            repeat(4) {
                composeRule.onNodeWithTag("pin_digit_9").performClick()
            }
            looper.idle()
            composeRule.mainClock.advanceTimeBy(100)
        }

        repeat(4) { composeRule.mainClock.advanceTimeByFrame() }
        assertEquals(3, vm.failedPinAttempts.value)
        assertEquals(40, vm.pinCooldownSeconds.value)
        composeRule.onNodeWithText("woi gai ushasahao ss").assertIsDisplayed()
        composeRule.onNodeWithText("40s", substring = true).assertIsDisplayed()
        composeRule.onNodeWithTag("pin_digit_0").assertIsNotEnabled()
    }

    @Test
    fun viewModel_persistsAttemptsAndRemaining40sCooldownAcrossAppRestarts() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val prefs = PinLockPreferences(app).apply { clear() }
        val looper = Shadows.shadowOf(Looper.getMainLooper())
        looper.idle()

        // 1. Two wrong attempts saved before first ViewModel exits
        val vm1 = UsViewModel(app)
        "9999".forEach { vm1.onPinDigit(it.toString()) }
        "8888".forEach { vm1.onPinDigit(it.toString()) }
        assertEquals(2, vm1.failedPinAttempts.value)
        assertEquals(2, prefs.getFailedAttempts())
        assertEquals(0L, prefs.getCooldownEndMillis())

        // 2. Simulate app restart (new UsViewModel): restores attempts = 2; 3rd failure locks for 40s
        val vm2 = UsViewModel(app)
        looper.idle()
        assertEquals(2, vm2.failedPinAttempts.value)
        "7777".forEach { vm2.onPinDigit(it.toString()) }
        assertEquals(3, vm2.failedPinAttempts.value)
        assertEquals(40, vm2.pinCooldownSeconds.value)
        assertEquals(3, prefs.getFailedAttempts())
        assertTrue(prefs.getCooldownEndMillis() > fakeEpochMillis)

        fun advanceSeconds(seconds: Long) {
            repeat(seconds.toInt()) {
                fakeEpochMillis += 1_000L
                looper.idleFor(Duration.ofSeconds(1))
            }
        }

        // Advance 15 seconds mid-cooldown
        advanceSeconds(15)
        assertEquals(25, vm2.pinCooldownSeconds.value)

        // 3. Simulate force-close & reopen mid-cooldown (new UsViewModel)
        val vm3 = UsViewModel(app)
        looper.idle()
        assertEquals(3, vm3.failedPinAttempts.value)
        assertEquals(25, vm3.pinCooldownSeconds.value)
        assertEquals("woi gai ushasahao ss", vm3.pinErrorMessage.value)

        // Unlock attempt 0112 stays blocked during persisted cooldown
        "0112".forEach { vm3.onPinDigit(it.toString()) }
        looper.idleFor(Duration.ofMillis(200))
        assertFalse(vm3.isUnlocked.value)

        // Advance remaining 25 seconds so cooldown completes cleanly and resets persisted prefs
        advanceSeconds(25)
        assertEquals(0, vm3.pinCooldownSeconds.value)
        assertEquals(0, vm3.failedPinAttempts.value)
        assertNull(vm3.pinErrorMessage.value)
        assertEquals(0, prefs.getFailedAttempts())
        assertEquals(0L, prefs.getCooldownEndMillis())

        // Unlock with 0112 now succeeds cleanly
        "0112".forEach { vm3.onPinDigit(it.toString()) }
        looper.idleFor(Duration.ofMillis(200))
        assertTrue(vm3.isUnlocked.value)
        assertEquals(0, prefs.getFailedAttempts())
        assertEquals(0L, prefs.getCooldownEndMillis())
    }
}
