package com.example

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.unit.dp
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.audio.RecordedVoiceNote
import com.example.data.local.ChatMessageEntity
import com.example.data.local.EnvelopeEntity
import com.example.data.local.StoryMilestoneEntity
import com.example.data.local.TruthOrDarePromptEntity
import com.example.data.local.UsDatabase
import com.example.data.remote.TruthOrDareActiveState
import com.example.ui.LoveAlbumSlide
import com.example.ui.TimeUtils
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.LoveAlbumScreen
import com.example.ui.screens.OpenWhenScreen
import com.example.ui.screens.OurStoryScreen
import com.example.ui.screens.TruthOrDareScreen
import com.example.ui.theme.ChatThemes
import com.example.ui.theme.UsTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import java.io.File
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w411dp-h915dp-xxhdpi")
class FeatureSyncAndLockTest {

    @get:Rule
    val composeRule = createComposeRule()

    private lateinit var db: UsDatabase

    @Before
    fun setupDb() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        db = Room.inMemoryDatabaseBuilder(context, UsDatabase::class.java)
            .allowMainThreadQueries()
            .build()
    }

    @After
    fun tearDownDb() {
        db.close()
    }

    @Test
    fun milestones_sortDeterministicallyAcrossDevicesRegardlessOfInsertionOrder() = runBlocking {
        val dao = db.usDao()
        val dec1 = TimeUtils.parseDateMillis("December 1, 2026")!!
        val dec10 = TimeUtils.parseDateMillis("December 10, 2026")!!

        // Insert out of chronological order and with same-date tie-breaker
        dao.insertMilestone(
            StoryMilestoneEntity(
                remoteId = "m_later",
                title = "Later Date",
                dateLabel = "December 10, 2026",
                storyNote = "Note 3",
                milestoneDateMillis = dec10,
                createdAt = 100L
            )
        )
        dao.insertMilestone(
            StoryMilestoneEntity(
                remoteId = "m_b_same_day",
                title = "Second on Dec 1",
                dateLabel = "December 1, 2026",
                storyNote = "Note 2",
                milestoneDateMillis = dec1,
                createdAt = 50L
            )
        )
        dao.insertMilestone(
            StoryMilestoneEntity(
                remoteId = "m_a_same_day",
                title = "First on Dec 1",
                dateLabel = "December 1, 2026",
                storyNote = "Note 1",
                milestoneDateMillis = dec1,
                createdAt = 50L
            )
        )

        val ordered = dao.observeMilestones().first()
        assertEquals(
            listOf("m_a_same_day", "m_b_same_day", "m_later"),
            ordered.map { it.remoteId }
        )
    }

    @Test
    fun markEnvelopeOpened_recordsOpenedAtTimestamp() = runBlocking {
        val dao = db.usDao()
        val id = dao.insertEnvelope(
            EnvelopeEntity(
                remoteId = "env_test_1",
                title = "Open when you smile",
                content = "Secret message",
                isOpened = false,
                openedAt = null
            )
        ).toInt()

        dao.markEnvelopeOpened(id, 1_700_000_123_000L)
        val updated = dao.getEnvelopeById(id)
        assertNotNull(updated)
        assertTrue(updated!!.isOpened)
        assertEquals(1_700_000_123_000L, updated.openedAt)
    }

    @Test
    fun openWhen_addingAndOpeningRequireNoPin() {
        var openedCalledId: Int? = null
        val sealedEnv = EnvelopeEntity(
            id = 1,
            remoteId = "env_1",
            title = "Active Secret",
            content = "Read freely",
            isOpened = false
        )

        composeRule.setContent {
            UsTheme {
                OpenWhenScreen(
                    envelopes = listOf(sealedEnv),
                    nowMillis = 1_700_000_500_000L,
                    onEnvelopeOpened = { openedCalledId = it },
                    onAddEnvelope = { _, _, _ -> },
                    onUpdateEnvelope = {},
                    contentPadding = PaddingValues(0.dp)
                )
            }
        }

        // Tapping active envelope opens it directly without PIN
        composeRule.onNodeWithTag("envelope_card_1").performClick()
        composeRule.waitUntil(timeoutMillis = 3000L) {
            composeRule.onAllNodesWithTag("envelope_letter_modal").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("envelope_letter_modal").assertIsDisplayed()
        composeRule.onNodeWithTag("envelope_edit_pin_dialog").assertDoesNotExist()
        assertEquals(1, openedCalledId)
    }

    @Test
    fun openWhen_addingNewEnvelopeRequiresNoPin() {
        val sealedEnv = EnvelopeEntity(
            id = 1,
            remoteId = "env_1",
            title = "Active Secret",
            content = "Read freely",
            isOpened = false
        )

        composeRule.setContent {
            UsTheme {
                OpenWhenScreen(
                    envelopes = listOf(sealedEnv),
                    nowMillis = 1_700_000_500_000L,
                    onEnvelopeOpened = {},
                    onAddEnvelope = { _, _, _ -> },
                    onUpdateEnvelope = {},
                    contentPadding = PaddingValues(0.dp)
                )
            }
        }

        composeRule.onNodeWithTag("add_envelope_fab").performClick()
        composeRule.waitUntil(timeoutMillis = 3000L) {
            composeRule.onAllNodesWithTag("creator_envelope_title_input").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("creator_envelope_title_input").assertIsDisplayed()
        composeRule.onNodeWithTag("envelope_edit_pin_dialog").assertDoesNotExist()
    }

    @Test
    fun openWhen_splitsOpenedSection_andRequiresPin8581WithZeroHintsOnEdit() {
        val sealedEnv = EnvelopeEntity(
            id = 1,
            remoteId = "env_1",
            title = "Active Secret",
            content = "Read freely",
            isOpened = false
        )
        val openedEnv = EnvelopeEntity(
            id = 2,
            remoteId = "env_2",
            title = "Already Read Letter",
            content = "Old secret",
            isOpened = true,
            openedAt = 1_700_000_000_000L
        )

        composeRule.setContent {
            UsTheme {
                OpenWhenScreen(
                    envelopes = listOf(sealedEnv, openedEnv),
                    nowMillis = 1_700_000_500_000L,
                    onEnvelopeOpened = {},
                    onAddEnvelope = { _, _, _ -> },
                    onUpdateEnvelope = {},
                    contentPadding = PaddingValues(0.dp)
                )
            }
        }

        // 1. Opened Envelopes section header is visible
        composeRule.onNodeWithText("Opened Envelopes").assertIsDisplayed()
        composeRule.onNodeWithTag("opened_envelopes_section").assertIsDisplayed()

        // 2. Tapping edit icon opens PIN dialog with NO hint mentioning 8581
        composeRule.onNodeWithTag("edit_envelope_1").performClick()
        composeRule.waitUntil(timeoutMillis = 3000L) {
            composeRule.onAllNodesWithTag("envelope_edit_pin_dialog").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("envelope_edit_pin_dialog").assertIsDisplayed()
        assertTrue(
            composeRule.onAllNodesWithText("8581", substring = true).fetchSemanticsNodes().isEmpty()
        )

        // Wrong PIN is rejected
        composeRule.onNodeWithTag("envelope_edit_pin_input").performTextInput("1234")
        composeRule.onNodeWithTag("envelope_edit_pin_confirm").performClick()
        composeRule.waitUntil(timeoutMillis = 3000L) {
            composeRule.onAllNodesWithTag("envelope_edit_pin_error").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("envelope_edit_pin_error").assertIsDisplayed()
        composeRule.onNodeWithTag("creator_envelope_title_input").assertDoesNotExist()

        // Correct PIN 8581 unlocks editor
        composeRule.onNodeWithTag("envelope_edit_pin_input").performTextInput("8581")
        composeRule.onNodeWithTag("envelope_edit_pin_confirm").performClick()
        composeRule.waitUntil(timeoutMillis = 3000L) {
            composeRule.onAllNodesWithTag("creator_envelope_title_input").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("creator_envelope_title_input").assertIsDisplayed()
    }

    @Test
    fun truthOrDare_allowsPickingAndAddingCustomPrompt() {
        composeRule.mainClock.autoAdvance = false
        var addedType = ""
        var addedText = ""
        var pickedMode = ""
        val sampleDeck = listOf(
            TruthOrDarePromptEntity(
                id = 1,
                remoteId = "t1",
                type = "truth",
                prompt = "What first made you smile?",
                addedBy = "Us",
                isDefault = true
            ),
            TruthOrDarePromptEntity(
                id = 2,
                remoteId = "d1",
                type = "dare",
                prompt = "Send a voice note!",
                addedBy = "Us",
                isDefault = true
            )
        )

        composeRule.setContent {
            UsTheme {
                TruthOrDareScreen(
                    prompts = sampleDeck,
                    activeState = TruthOrDareActiveState(
                        activePromptId = "t1",
                        activeType = "truth",
                        activePromptText = "What first made you smile?",
                        activeAddedBy = "Us",
                        pickedBy = "Rick",
                        roundCount = 1L
                    ),
                    activeSender = "Lizz",
                    onSelectSender = {},
                    onPickTruth = { pickedMode = "truth" },
                    onPickDare = { pickedMode = "dare" },
                    onSelectSpecificPrompt = {},
                    onAddCustomPrompt = { type, prompt ->
                        addedType = type
                        addedText = prompt
                    },
                    onDeletePrompt = {},
                    contentPadding = PaddingValues(0.dp)
                )
            }
        }

        repeat(4) { composeRule.mainClock.advanceTimeByFrame() }
        assertTrue(
            composeRule.onAllNodesWithText("What first made you smile?").fetchSemanticsNodes().size >= 1
        )
        composeRule.onNodeWithTag("tod_pick_dare_button").performClick()
        repeat(3) { composeRule.mainClock.advanceTimeByFrame() }
        assertEquals("dare", pickedMode)

        composeRule.onNodeWithTag("tod_custom_type_dare").performClick()
        composeRule.onNodeWithTag("tod_custom_input").performTextInput("Send a purple heart selfie")
        repeat(3) { composeRule.mainClock.advanceTimeByFrame() }
        composeRule.onNodeWithTag("tod_add_custom_button").performClick()
        repeat(3) { composeRule.mainClock.advanceTimeByFrame() }
        assertEquals("dare", addedType)
        assertEquals("Send a purple heart selfie", addedText)
    }

    @Test
    fun openWhen_voiceOnlyEnvelopePlaysVoiceAndAllowsLikeToggle() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val voiceFile = File(context.filesDir, "env_voice_test.m4a").apply {
            writeBytes(ByteArray(1024) { 1 })
        }
        var likedEnvelopeId: Int? = null
        val voiceEnvelope = EnvelopeEntity(
            id = 11,
            remoteId = "env_voice_11",
            title = "Open when you miss my laugh",
            content = "",
            voiceNotePath = voiceFile.absolutePath,
            voiceDurationMs = 4500L,
            isLiked = false,
            isOpened = false
        )

        composeRule.setContent {
            UsTheme {
                OpenWhenScreen(
                    envelopes = listOf(voiceEnvelope),
                    nowMillis = 1_700_000_500_000L,
                    onEnvelopeOpened = {},
                    onToggleEnvelopeLike = { likedEnvelopeId = it },
                    onUpdateEnvelope = {},
                    contentPadding = PaddingValues(0.dp)
                )
            }
        }

        // Toggle like right on the card
        composeRule.onNodeWithTag("like_envelope_11").performClick()
        assertEquals(11, likedEnvelopeId)

        // Open envelope -> displays inline voice player even without text content
        composeRule.onNodeWithTag("envelope_card_11").performClick()
        composeRule.waitUntil(timeoutMillis = 3000L) {
            composeRule.onAllNodesWithTag("envelope_voice_player").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("envelope_voice_player").assertIsDisplayed()
        composeRule.onNodeWithTag("envelope_voice_play_button").assertIsDisplayed()
        voiceFile.delete()
    }

    @Test
    fun openWhen_allowsSavingVoiceOnlyEnvelope() {
        val context = ApplicationProvider.getApplicationContext<android.content.Context>()
        val voiceFile = File(context.filesDir, "env_recorded.m4a").apply {
            writeBytes(ByteArray(1024) { 2 })
        }
        var savedTitle = ""
        var savedVoicePath: String? = null

        composeRule.setContent {
            UsTheme {
                OpenWhenScreen(
                    envelopes = emptyList(),
                    nowMillis = 1_700_000_500_000L,
                    autoCompletedVoiceNote = RecordedVoiceNote(
                        filePath = voiceFile.absolutePath,
                        durationMs = 5000L
                    ),
                    onEnvelopeOpened = {},
                    onAddEnvelopeWithVoice = { title, _, _, path, _ ->
                        savedTitle = title
                        savedVoicePath = path
                    },
                    onUpdateEnvelope = {},
                    contentPadding = PaddingValues(0.dp)
                )
            }
        }

        composeRule.onNodeWithTag("add_envelope_fab").performClick()
        composeRule.waitUntil(timeoutMillis = 3000L) {
            composeRule.onAllNodesWithTag("creator_envelope_title_input").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("creator_envelope_title_input").performTextInput("Voice Letter")
        composeRule.onNodeWithTag("creator_save_envelope_button").performClick()

        assertEquals("Voice Letter", savedTitle)
        assertEquals(voiceFile.absolutePath, savedVoicePath)
        voiceFile.delete()
    }

    @Test
    fun ourStory_and_loveAlbum_allowHeartLikeToggles() {
        var likedMilestoneId: Int? = null
        var likedAlbumKey: String? = null
        val milestone = StoryMilestoneEntity(
            id = 5,
            remoteId = "ms_5",
            title = "First Coffee",
            dateLabel = "Dec 3, 2026",
            storyNote = "Unforgettable",
            isLiked = false
        )
        val slide = LoveAlbumSlide(
            key = "album_7",
            imageUri = "file:///nonexistent.jpg",
            caption = "Us",
            dateLabel = "Dec 4, 2026",
            albumPhotoId = 7,
            isLiked = false
        )

        composeRule.setContent {
            UsTheme {
                androidx.compose.foundation.layout.Column {
                    OurStoryScreen(
                        milestones = listOf(milestone),
                        voicePlaybackState = com.example.audio.VoicePlaybackState(),
                        isRecordingVoice = false,
                        recordingElapsedMs = 0L,
                        onStartVoiceRecording = { false },
                        onStopVoiceRecording = { null },
                        onCancelVoiceRecording = {},
                        onToggleVoicePlayback = { _, _ -> },
                        onAddMilestone = { _, _, _, _, _, _, _, _, _ -> },
                        onDeleteMilestone = {},
                        onToggleMilestoneLike = { likedMilestoneId = it },
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier.weight(1f)
                    )
                    LoveAlbumScreen(
                        slides = listOf(slide),
                        backgroundMusicPath = null,
                        isMusicPlaying = false,
                        onAddAlbumPhoto = { _, _, _ -> },
                        onDeleteAlbumPhoto = {},
                        onToggleSlideLike = { likedAlbumKey = it.key },
                        onPickMusicUri = {},
                        onUseBuiltInAmbientMusic = {},
                        onStartSlideshowMusic = {},
                        onToggleSlideshowMusic = {},
                        onStopSlideshowMusic = {},
                        contentPadding = PaddingValues(0.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        composeRule.onNodeWithTag("like_milestone_5").performClick()
        assertEquals(5, likedMilestoneId)
        composeRule.onNodeWithTag("like_album_album_7").performClick()
        assertEquals("album_7", likedAlbumKey)
    }

    @Test
    fun chatScreen_supportsMessageLikesAndIndividualDeletion() {
        var toggledLikeId: Int? = null
        var deletedMessageId: Int? = null
        val msg1 = ChatMessageEntity(
            id = 101,
            remoteId = "msg_101",
            sender = "Rick",
            text = "Good morning love",
            mediaType = "text",
            isLiked = true,
            likedBy = "Lizz",
            likedAt = 1_700_000_000_000L,
            timestamp = 1_700_000_000_000L
        )
        val msg2 = ChatMessageEntity(
            id = 102,
            remoteId = "msg_102",
            sender = "Lizz",
            text = "Miss you too",
            mediaType = "text",
            isLiked = false,
            timestamp = 1_700_000_010_000L
        )

        composeRule.setContent {
            UsTheme {
                ChatScreen(
                    messages = listOf(msg1, msg2),
                    activeSender = "Rick",
                    chatThemeId = ChatThemes.RoyalPurpleButterfly.id,
                    voicePlaybackState = com.example.audio.VoicePlaybackState(),
                    isRecordingVoice = false,
                    recordingElapsedMs = 0L,
                    chatMediaError = null,
                    onSelectSender = {},
                    onSelectTheme = {},
                    onSendText = {},
                    onSendImage = { _, _ -> },
                    onSendVoice = { _, _ -> },
                    onToggleMessageLike = { toggledLikeId = it },
                    onDeleteMessage = { deletedMessageId = it },
                    onStartVoiceRecording = { false },
                    onStopVoiceRecording = { null },
                    onCancelVoiceRecording = {},
                    onToggleVoicePlayback = { _, _ -> },
                    onStartCall = {},
                    onClearChatMediaError = {},
                    onClearVoicePlaybackError = {},
                    contentPadding = PaddingValues(0.dp)
                )
            }
        }

        // Seen & liked badge shown on msg1
        composeRule.onNodeWithTag("chat_liked_badge_101").assertIsDisplayed()
        composeRule.onNodeWithText("Seen & liked by Lizz").assertIsDisplayed()

        // Like toggle on msg2
        composeRule.onNodeWithTag("chat_like_button_102").performClick()
        assertEquals(102, toggledLikeId)

        // Individual delete dialog removes msg1 only
        composeRule.onNodeWithTag("chat_delete_button_101").performClick()
        composeRule.waitUntil(timeoutMillis = 3000L) {
            composeRule.onAllNodesWithTag("chat_delete_dialog").fetchSemanticsNodes().isNotEmpty()
        }
        composeRule.onNodeWithTag("chat_delete_confirm_button").performClick()
        assertEquals(101, deletedMessageId)
        composeRule.onNodeWithText("Miss you too").assertIsDisplayed()
    }
}
