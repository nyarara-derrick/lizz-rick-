package com.example

import android.app.Application
import android.os.Looper
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.example.audio.VoicePlaybackState
import com.example.data.local.CountdownEntity
import com.example.data.local.EnvelopeEntity
import com.example.data.local.ReunionPreferences
import com.example.data.local.SeedData
import com.example.data.local.StoryMilestoneEntity
import com.example.data.local.TruthOrDarePromptEntity
import com.example.data.remote.CallSessionState
import com.example.data.remote.SyncStatusKind
import com.example.data.remote.SyncStatusUi
import com.example.data.remote.TruthOrDareActiveState
import com.example.rtc.AgoraEngineUiState
import com.example.ui.LoveAlbumSlide
import com.example.ui.components.AppThemePickerSheet
import com.example.ui.components.CallOverlay
import com.example.ui.components.RetractableSenderChip
import com.example.ui.components.ThemeSwitcherPill
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LoveAlbumScreen
import com.example.ui.screens.OpenWhenScreen
import com.example.ui.screens.OurStoryScreen
import com.example.ui.screens.TruthOrDareScreen
import com.example.ui.theme.UsAppThemes
import com.example.ui.theme.UsTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h915dp-xxhdpi")
class ThemeAndRedesignTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun appThemes_includeFiveDarkThemes_andPersistInPreferences() = runBlocking {
        assertEquals(5, UsAppThemes.all.size)
        assertEquals(UsAppThemes.MidnightViolet, UsAppThemes.byId(null))
        assertEquals(
            listOf(
                "Midnight Violet",
                "Rose Velvet",
                "Oceanic Dusk",
                "Emerald Ember",
                "Amethyst Noir"
            ),
            UsAppThemes.all.map { it.displayName }
        )

        val app = ApplicationProvider.getApplicationContext<Application>()
        val prefs = ReunionPreferences(app)
        assertEquals(ReunionPreferences.DEFAULT_APP_THEME, prefs.appThemeId.first())

        prefs.updateAppThemeId(UsAppThemes.OceanicDusk.id)
        assertEquals(UsAppThemes.OceanicDusk.id, prefs.appThemeId.first())

        prefs.updateAppThemeId(UsAppThemes.MidnightViolet.id)
        assertEquals(UsAppThemes.MidnightViolet.id, prefs.appThemeId.first())
    }

    @Test
    fun themeSwitcherPill_andPickerSheet_selectThemeCleanly() {
        var activeThemeId by mutableStateOf(UsAppThemes.MidnightViolet.id)
        var showSheet by mutableStateOf(false)

        composeRule.setContent {
            UsTheme(themeId = activeThemeId) {
                ThemeSwitcherPill(onClick = { showSheet = true })
                if (showSheet) {
                    AppThemePickerSheet(
                        activeThemeId = activeThemeId,
                        onSelectTheme = { activeThemeId = it },
                        onDismiss = { showSheet = false }
                    )
                }
            }
        }

        composeRule.onNodeWithText("Theme: Midnight Violet • Tap to Change").assertIsDisplayed()
        composeRule.onNodeWithTag("theme_switcher_pill").performClick()

        composeRule.waitUntil(3000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            composeRule.onAllNodesWithTag("app_theme_option_emerald_ember").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("app_theme_option_emerald_ember").performClick()

        composeRule.waitUntil(3000L) {
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            composeRule.onAllNodesWithTag("app_theme_option_emerald_ember").fetchSemanticsNodes().isEmpty()
        }

        assertEquals(UsAppThemes.EmeraldEmber.id, activeThemeId)
        composeRule.onNodeWithText("Theme: Emerald Ember • Tap to Change").assertIsDisplayed()
    }

    @Test
    fun retractableSenderChip_expandsSelectsAndCollapses() {
        var activeSender by mutableStateOf("Rick")

        composeRule.setContent {
            UsTheme {
                RetractableSenderChip(
                    activeSender = activeSender,
                    onSelectSender = { activeSender = it }
                )
            }
        }

        composeRule.onNodeWithText("Speaking as Rick").assertIsDisplayed()
        composeRule.onNodeWithTag("retractable_sender_chip").performClick()

        composeRule.waitUntil(3000L) {
            composeRule.onAllNodesWithTag("top_sender_option_lizz").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("top_sender_option_rick").assertIsDisplayed()
        composeRule.onNodeWithTag("top_sender_option_lizz").performClick()

        composeRule.waitUntil(3000L) {
            composeRule.onAllNodesWithTag("retractable_sender_menu").fetchSemanticsNodes().isEmpty()
        }
        assertEquals("Lizz", activeSender)
        composeRule.onNodeWithText("Speaking as Lizz").assertIsDisplayed()
    }

    @Test
    fun homeScreen_rendersRedesignedCardsAndThemePill() {
        var themePickerOpened = false
        val now = SeedData.relationshipStartMillis() + (10L * 86_400_000L)

        composeRule.setContent {
            UsTheme {
                HomeScreen(
                    nowMillis = now,
                    countdowns = listOf(
                        CountdownEntity(
                            id = 1,
                            remoteId = "c1",
                            title = "Reunion",
                            targetMillis = now + 5_000_000L,
                            isSelected = true
                        )
                    ),
                    loveNotes = emptyList(),
                    favoriteLoveNotes = emptyList(),
                    drawnNote = null,
                    isJarEmptyDialogVisible = false,
                    syncStatus = SyncStatusUi(SyncStatusKind.SYNCED, "Synced"),
                    onDrawNote = {},
                    onDismissNote = {},
                    onToggleFavoriteNote = {},
                    onResetLoveJar = {},
                    onDismissJarEmpty = {},
                    onAddLoveNote = {},
                    onSelectCountdown = {},
                    onAddCountdown = { _, _ -> },
                    onUpdateCountdown = {},
                    onDeleteCountdown = {},
                    onOpenSettings = {},
                    onLongPressTitle = {},
                    onOpenThemePicker = { themePickerOpened = true },
                    contentPadding = PaddingValues(0.dp)
                )
            }
        }

        composeRule.onNodeWithText("Our Love Jar").assertIsDisplayed()
        composeRule.onNodeWithText("+ Add to Jar").assertIsDisplayed()
        composeRule.onNodeWithText("Poem of the Day").assertIsDisplayed()
        composeRule.onNodeWithText("For Lizz").assertIsDisplayed()
        composeRule.onNodeWithText("— Rick").assertIsDisplayed()
        composeRule.onNodeWithText("Next Anniversary").assertIsDisplayed()
        composeRule.onNodeWithText("Next Reunion").assertIsDisplayed()
        composeRule.onNodeWithText("Our Days Together").assertIsDisplayed()

        composeRule.onNodeWithTag("theme_switcher_pill").performScrollTo().performClick()
        assertTrue(themePickerOpened)
    }

    @Test
    fun ourStory_openWhen_loveAlbum_and_playScreen_renderNewFilterControls() {
        val now = SeedData.relationshipStartMillis() + (4L * 86_400_000L)
        val sealedEnv = EnvelopeEntity(
            id = 1,
            remoteId = "env_sealed",
            title = "Open when you need a smile",
            content = "You are glowing!",
            isOpened = false
        )
        val openedEnv = EnvelopeEntity(
            id = 2,
            remoteId = "env_opened",
            title = "Already Opened",
            content = "Sweet note",
            isOpened = true,
            openedAt = now - 10_000L
        )

        composeRule.setContent {
            UsTheme {
                OpenWhenScreen(
                    envelopes = listOf(sealedEnv, openedEnv),
                    nowMillis = now,
                    activeSender = "Lizz",
                    onEnvelopeOpened = {},
                    onUpdateEnvelope = {},
                    contentPadding = PaddingValues(0.dp)
                )
            }
        }

        composeRule.onNodeWithTag("envelope_filter_all").assertIsDisplayed()
        composeRule.onNodeWithTag("envelope_filter_unopened").assertIsDisplayed()
        composeRule.onNodeWithTag("envelope_filter_opened").assertIsDisplayed()
        composeRule.onNodeWithTag("envelope_filter_created_by_me").assertIsDisplayed()
        composeRule.onNodeWithTag("seal_new_envelope_card").assertIsDisplayed()

        // Filter to Unopened only -> Opened Envelopes section hides
        composeRule.onNodeWithTag("envelope_filter_unopened").performClick()
        composeRule.onNodeWithTag("opened_envelopes_section").assertDoesNotExist()
        composeRule.onNodeWithTag("envelope_card_1").assertIsDisplayed()
    }

    @Test
    fun ourStory_rendersSummaryChipsAndDashedTimeline() {
        val now = SeedData.relationshipStartMillis() + (8L * 86_400_000L)

        composeRule.setContent {
            UsTheme {
                OurStoryScreen(
                    milestones = listOf(
                        StoryMilestoneEntity(
                            id = 1,
                            remoteId = "m1",
                            title = "First Date",
                            dateLabel = "Dec 1, 2026",
                            storyNote = "Magic",
                            addedBy = "Rick"
                        )
                    ),
                    nowMillis = now,
                    voicePlaybackState = VoicePlaybackState(),
                    isRecordingVoice = false,
                    recordingElapsedMs = 0L,
                    onStartVoiceRecording = { false },
                    onStopVoiceRecording = { null },
                    onCancelVoiceRecording = {},
                    onToggleVoicePlayback = { _, _ -> },
                    onAddMilestone = { _, _, _, _, _, _, _, _, _ -> },
                    onDeleteMilestone = {},
                    contentPadding = PaddingValues(0.dp)
                )
            }
        }

        composeRule.onNodeWithTag("our_story_summary_chips").assertIsDisplayed()
        composeRule.onNodeWithText("First Date").assertIsDisplayed()
        composeRule.onNodeWithTag("add_memory_fab").assertIsDisplayed()
        composeRule.onNodeWithTag("add_memory_fab").assertTextContains("+ Add Memory")
    }

    @Test
    fun loveAlbum_rendersCategoryFiltersAndFeaturedCard() {
        composeRule.setContent {
            UsTheme {
                LoveAlbumScreen(
                    slides = listOf(
                        LoveAlbumSlide(
                            key = "a1",
                            imageUri = "file:///cat.jpg",
                            caption = "Joy the Cat nap",
                            dateLabel = "Dec 5, 2026",
                            albumPhotoId = 1,
                            isLiked = true
                        )
                    ),
                    backgroundMusicPath = null,
                    isMusicPlaying = false,
                    onAddAlbumPhoto = { _, _, _ -> },
                    onDeleteAlbumPhoto = {},
                    onPickMusicUri = {},
                    onUseBuiltInAmbientMusic = {},
                    onStartSlideshowMusic = {},
                    onToggleSlideshowMusic = {},
                    onStopSlideshowMusic = {},
                    contentPadding = PaddingValues(0.dp)
                )
            }
        }

        composeRule.onNodeWithTag("album_filter_favorites").assertIsDisplayed()
        composeRule.onNodeWithTag("album_filter_cat").assertIsDisplayed()
        composeRule.onNodeWithTag("album_featured_card").assertIsDisplayed()
    }

    @Test
    fun truthOrDare_rendersModePillsAndCallChatActions() {
        var chatOpened = false
        var callStarted = false

        composeRule.setContent {
            UsTheme {
                TruthOrDareScreen(
                    prompts = listOf(
                        TruthOrDarePromptEntity(
                            id = 1,
                            remoteId = "t1",
                            type = "truth",
                            prompt = "First smile?",
                            addedBy = "Us",
                            isDefault = true
                        )
                    ),
                    activeState = TruthOrDareActiveState(
                        activePromptId = "t1",
                        activeType = "truth",
                        activePromptText = "First smile?",
                        pickedBy = "Rick",
                        roundCount = 2L
                    ),
                    activeSender = "Rick",
                    onSelectSender = {},
                    onPickTruth = {},
                    onPickDare = {},
                    onSelectSpecificPrompt = {},
                    onAddCustomPrompt = { _, _ -> },
                    onDeletePrompt = {},
                    onOpenChat = { chatOpened = true },
                    onStartCall = { callStarted = true },
                    contentPadding = PaddingValues(0.dp)
                )
            }
        }

        composeRule.onNodeWithTag("play_mode_quiz").assertIsDisplayed()
        composeRule.onNodeWithTag("play_mode_nhie").assertIsDisplayed()
        composeRule.onNodeWithTag("play_mode_daily").assertIsDisplayed()

        composeRule.onNodeWithTag("tod_answer_in_call_button").performClick()
        assertTrue(callStarted)
        composeRule.onNodeWithTag("tod_answer_in_chat_button").performClick()
        assertTrue(chatOpened)
    }

    @Test
    fun callOverlay_incomingRinging_rendersQuickActionsAndAcceptDecline() {
        var messageBackTapped = false
        var declined = false

        composeRule.setContent {
            UsTheme {
                CallOverlay(
                    callSession = CallSessionState(
                        callId = "incoming_1",
                        caller = "Lizz",
                        callee = "Rick",
                        callType = CallSessionState.CALL_TYPE_VIDEO,
                        status = CallSessionState.STATUS_RINGING
                    ),
                    agoraState = AgoraEngineUiState(isSdkConfigured = true),
                    activeSender = "Rick",
                    localOutgoingCallId = null,
                    isMinimized = false,
                    onMessageBack = { messageBackTapped = true },
                    onAcceptCall = {},
                    onDeclineOrEndCall = { declined = true },
                    onToggleMute = {},
                    onToggleSpeaker = {},
                    onSwitchCamera = {},
                    onBindLocalVideo = {},
                    onBindRemoteVideo = { _, _ -> }
                )
            }
        }

        composeRule.onNodeWithText("Lizz").assertIsDisplayed()
        composeRule.onNodeWithText("Incoming Video Call...").assertIsDisplayed()
        composeRule.onNodeWithTag("call_accept_button").assertIsDisplayed()
        composeRule.onNodeWithTag("call_decline_button").assertIsDisplayed()
        composeRule.onNodeWithTag("call_message_back_button").performClick()
        assertTrue(messageBackTapped)
        composeRule.onNodeWithTag("call_decline_voice_note_button").performClick()
        assertTrue(declined)
    }
}
