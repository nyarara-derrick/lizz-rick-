package com.example

import com.example.data.local.SeedData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SeedDataTest {

    @Test
    fun loveNotes_hasExactly1000UniqueUnreadEntries() {
        val notes = SeedData.generate1000LoveNotes()
        assertEquals(1000, notes.size)
        assertEquals((1..1000).toList(), notes.map { it.noteNumber })
        assertEquals(1000, notes.map { it.text }.toSet().size)
        assertEquals(1000, notes.map { it.remoteId }.filter { it.isNotBlank() }.toSet().size)
        assertTrue(notes.all { it.text.isNotBlank() && !it.hasBeenOpened && !it.isFavorite })
        assertTrue(SeedData.initialEnvelopes.all { it.remoteId.isNotBlank() })
        assertTrue(SeedData.initialMilestones.all { it.remoteId.isNotBlank() })
        assertTrue(SeedData.initialCountdowns.all { it.remoteId.isNotBlank() })
        assertTrue(SeedData.initialTruthOrDarePrompts.any { it.type == "truth" })
        assertTrue(SeedData.initialTruthOrDarePrompts.any { it.type == "dare" })
        assertEquals(
            SeedData.initialTruthOrDarePrompts.size,
            SeedData.initialTruthOrDarePrompts.map { it.remoteId }.toSet().size
        )
        assertTrue(
            SeedData.initialMilestones[0].milestoneDateMillis < SeedData.initialMilestones[1].milestoneDateMillis
        )
    }

    @Test
    fun preloadedContent_hasZeroPastRelationshipMentions() {
        val forbiddenTerms = listOf(
            "ex-boyfriend",
            "your ex",
            "her ex",
            "exes",
            "broke up with",
            "break up with",
            "leaving him",
            "left him",
            "past relationship",
            "previous boyfriend"
        )

        val allTexts = SeedData.generate1000LoveNotes().map { it.text } +
            SeedData.initialEnvelopes.flatMap { listOf(it.title, it.content) } +
            SeedData.initialMilestones.flatMap { listOf(it.title, it.storyNote) } +
            SeedData.initialCountdowns.map { it.title } +
            SeedData.initialTruthOrDarePrompts.map { it.prompt }

        allTexts.forEach { text ->
            val lower = text.lowercase()
            forbiddenTerms.forEach { forbidden ->
                assertFalse("Found forbidden term '$forbidden' in: $text", lower.contains(forbidden))
            }
        }
    }

    @Test
    fun chatThemes_containsExpectedSyncedThemes() {
        val ids = com.example.ui.theme.ChatThemes.all.map { it.id }
        assertTrue(ids.contains("royal_purple_butterfly"))
        assertTrue(ids.contains("velvet_plum"))
        assertTrue(ids.contains("lavender_mist"))
        assertTrue(ids.contains("midnight_rose"))
        assertEquals(
            com.example.ui.theme.ChatThemes.RoyalPurpleButterfly,
            com.example.ui.theme.ChatThemes.byId("unknown_theme")
        )
    }
}
