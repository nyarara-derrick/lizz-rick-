package com.example

import androidx.compose.foundation.layout.PaddingValues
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
import com.example.data.local.EnvelopeEntity
import com.example.data.local.StoryMilestoneEntity
import com.example.data.local.TruthOrDarePromptEntity
import com.example.data.local.UsDatabase
import com.example.data.remote.TruthOrDareActiveState
import com.example.ui.TimeUtils
import com.example.ui.screens.OpenWhenScreen
import com.example.ui.screens.TruthOrDareScreen
import com.example.ui.theme.UsTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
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
}
