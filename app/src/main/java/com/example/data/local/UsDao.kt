package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface UsDao {
    // Love Notes (1,000+ non-repeating & favorites)
    @Query("SELECT * FROM love_notes ORDER BY noteNumber ASC, id ASC")
    fun observeLoveNotes(): Flow<List<LoveNoteEntity>>

    @Query("SELECT * FROM love_notes WHERE isFavorite = 1 ORDER BY noteNumber ASC, id ASC")
    fun observeFavoriteLoveNotes(): Flow<List<LoveNoteEntity>>

    @Query("SELECT COUNT(*) FROM love_notes")
    suspend fun getLoveNoteCount(): Int

    @Query("SELECT COALESCE(MAX(noteNumber), 0) FROM love_notes")
    suspend fun getMaxLoveNoteNumber(): Int

    @Query("SELECT * FROM love_notes")
    suspend fun getAllLoveNotesSync(): List<LoveNoteEntity>

    @Query("SELECT * FROM love_notes WHERE remoteId = :remoteId LIMIT 1")
    suspend fun getLoveNoteByRemoteId(remoteId: String): LoveNoteEntity?

    @Query("SELECT * FROM love_notes WHERE id = :id LIMIT 1")
    suspend fun getLoveNoteById(id: Int): LoveNoteEntity?

    @Query("SELECT * FROM love_notes WHERE pendingSync = 1")
    suspend fun getPendingLoveNotes(): List<LoveNoteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLoveNote(note: LoveNoteEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLoveNotes(notes: List<LoveNoteEntity>)

    @Query("UPDATE love_notes SET hasBeenOpened = 1, updatedAt = :updatedAt, pendingSync = 1 WHERE id = :id")
    suspend fun markLoveNoteOpened(id: Int, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE love_notes SET isFavorite = :isFavorite, updatedAt = :updatedAt, pendingSync = 1 WHERE id = :id")
    suspend fun setLoveNoteFavorite(id: Int, isFavorite: Boolean, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE love_notes SET hasBeenOpened = 0, updatedAt = :updatedAt, pendingSync = 0")
    suspend fun resetAllLoveNotesOpened(updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE love_notes SET pendingSync = 0 WHERE id = :id")
    suspend fun clearLoveNotePending(id: Int)

    @Query("DELETE FROM love_notes")
    suspend fun clearLoveNotes()

    // Envelopes
    @Query("SELECT * FROM envelopes WHERE isDeleted = 0 ORDER BY id ASC")
    fun observeEnvelopes(): Flow<List<EnvelopeEntity>>

    @Query("SELECT COUNT(*) FROM envelopes WHERE isDeleted = 0")
    suspend fun getEnvelopeCount(): Int

    @Query("SELECT * FROM envelopes WHERE isDeleted = 0")
    suspend fun getAllEnvelopesSync(): List<EnvelopeEntity>

    @Query("SELECT * FROM envelopes WHERE remoteId = :remoteId LIMIT 1")
    suspend fun getEnvelopeByRemoteId(remoteId: String): EnvelopeEntity?

    @Query("SELECT * FROM envelopes WHERE pendingSync = 1")
    suspend fun getPendingEnvelopes(): List<EnvelopeEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEnvelope(envelope: EnvelopeEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEnvelopes(envelopes: List<EnvelopeEntity>)

    @Update
    suspend fun updateEnvelope(envelope: EnvelopeEntity)

    @Query("UPDATE envelopes SET isOpened = 1, openedAt = COALESCE(openedAt, :updatedAt), updatedAt = :updatedAt, pendingSync = 1 WHERE id = :id")
    suspend fun markEnvelopeOpened(id: Int, updatedAt: Long = System.currentTimeMillis())

    @Query("SELECT * FROM envelopes WHERE id = :id LIMIT 1")
    suspend fun getEnvelopeById(id: Int): EnvelopeEntity?

    @Query("UPDATE envelopes SET pendingSync = 0 WHERE id = :id")
    suspend fun clearEnvelopePending(id: Int)

    @Query("DELETE FROM envelopes")
    suspend fun clearEnvelopes()

    // Story Milestones
    @Query("SELECT * FROM story_milestones WHERE isDeleted = 0 ORDER BY milestoneDateMillis ASC, createdAt ASC, remoteId ASC, id ASC")
    fun observeMilestones(): Flow<List<StoryMilestoneEntity>>

    @Query("SELECT COUNT(*) FROM story_milestones WHERE isDeleted = 0")
    suspend fun getMilestoneCount(): Int

    @Query("SELECT * FROM story_milestones WHERE isDeleted = 0")
    suspend fun getAllMilestonesSync(): List<StoryMilestoneEntity>

    @Query("SELECT * FROM story_milestones WHERE remoteId = :remoteId LIMIT 1")
    suspend fun getMilestoneByRemoteId(remoteId: String): StoryMilestoneEntity?

    @Query("SELECT * FROM story_milestones WHERE id = :id LIMIT 1")
    suspend fun getMilestoneById(id: Int): StoryMilestoneEntity?

    @Query("SELECT * FROM story_milestones WHERE pendingSync = 1")
    suspend fun getPendingMilestones(): List<StoryMilestoneEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMilestone(milestone: StoryMilestoneEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMilestones(milestones: List<StoryMilestoneEntity>)

    @Update
    suspend fun updateMilestone(milestone: StoryMilestoneEntity)

    @Query("UPDATE story_milestones SET isDeleted = 1, updatedAt = :updatedAt, pendingSync = 1 WHERE id = :id")
    suspend fun softDeleteMilestoneById(id: Int, updatedAt: Long = System.currentTimeMillis())

    @Query("DELETE FROM story_milestones WHERE id = :id")
    suspend fun deleteMilestoneById(id: Int)

    @Query("UPDATE story_milestones SET pendingSync = 0 WHERE id = :id")
    suspend fun clearMilestonePending(id: Int)

    @Query("DELETE FROM story_milestones")
    suspend fun clearMilestones()

    // Custom Countdowns
    @Query("SELECT * FROM countdowns WHERE isDeleted = 0 ORDER BY createdAt ASC, id ASC")
    fun observeCountdowns(): Flow<List<CountdownEntity>>

    @Query("SELECT COUNT(*) FROM countdowns WHERE isDeleted = 0")
    suspend fun getCountdownCount(): Int

    @Query("SELECT * FROM countdowns WHERE isDeleted = 0")
    suspend fun getAllCountdownsSync(): List<CountdownEntity>

    @Query("SELECT * FROM countdowns WHERE remoteId = :remoteId LIMIT 1")
    suspend fun getCountdownByRemoteId(remoteId: String): CountdownEntity?

    @Query("SELECT * FROM countdowns WHERE pendingSync = 1")
    suspend fun getPendingCountdowns(): List<CountdownEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCountdown(countdown: CountdownEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCountdowns(countdowns: List<CountdownEntity>)

    @Update
    suspend fun updateCountdown(countdown: CountdownEntity)

    @Query("UPDATE countdowns SET isSelected = 0, updatedAt = :updatedAt")
    suspend fun clearCountdownSelections(updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE countdowns SET isSelected = 1, updatedAt = :updatedAt, pendingSync = 1 WHERE id = :id")
    suspend fun markCountdownSelected(id: Int, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE countdowns SET isSelected = (remoteId = :remoteId)")
    suspend fun selectCountdownByRemoteId(remoteId: String)

    @Transaction
    suspend fun selectCountdown(id: Int) {
        val now = System.currentTimeMillis()
        clearCountdownSelections(now)
        markCountdownSelected(id, now)
    }

    @Query("UPDATE countdowns SET isDeleted = 1, isSelected = 0, updatedAt = :updatedAt, pendingSync = 1 WHERE id = :id")
    suspend fun softDeleteCountdownById(id: Int, updatedAt: Long = System.currentTimeMillis())

    @Query("DELETE FROM countdowns WHERE id = :id")
    suspend fun deleteCountdownById(id: Int)

    @Query("UPDATE countdowns SET pendingSync = 0 WHERE id = :id")
    suspend fun clearCountdownPending(id: Int)

    @Query("DELETE FROM countdowns")
    suspend fun clearCountdowns()

    // Love Album Photos
    @Query("SELECT * FROM album_photos WHERE isDeleted = 0 ORDER BY createdAt DESC, id DESC")
    fun observeAlbumPhotos(): Flow<List<AlbumPhotoEntity>>

    @Query("SELECT * FROM album_photos WHERE isDeleted = 0")
    suspend fun getAllAlbumPhotosSync(): List<AlbumPhotoEntity>

    @Query("SELECT * FROM album_photos WHERE remoteId = :remoteId LIMIT 1")
    suspend fun getAlbumPhotoByRemoteId(remoteId: String): AlbumPhotoEntity?

    @Query("SELECT * FROM album_photos WHERE id = :id LIMIT 1")
    suspend fun getAlbumPhotoById(id: Int): AlbumPhotoEntity?

    @Query("SELECT * FROM album_photos WHERE pendingSync = 1")
    suspend fun getPendingAlbumPhotos(): List<AlbumPhotoEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAlbumPhoto(photo: AlbumPhotoEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAlbumPhotos(photos: List<AlbumPhotoEntity>)

    @Update
    suspend fun updateAlbumPhoto(photo: AlbumPhotoEntity)

    @Query("UPDATE album_photos SET isDeleted = 1, updatedAt = :updatedAt, pendingSync = 1 WHERE id = :id")
    suspend fun softDeleteAlbumPhotoById(id: Int, updatedAt: Long = System.currentTimeMillis())

    @Query("DELETE FROM album_photos WHERE id = :id")
    suspend fun deleteAlbumPhotoById(id: Int)

    @Query("UPDATE album_photos SET pendingSync = 0 WHERE id = :id")
    suspend fun clearAlbumPhotoPending(id: Int)

    @Query("DELETE FROM album_photos")
    suspend fun clearAlbumPhotos()

    // Private Couple DMs
    @Query("SELECT * FROM chat_messages WHERE isDeleted = 0 ORDER BY timestamp ASC, id ASC")
    fun observeChatMessages(): Flow<List<ChatMessageEntity>>

    @Query("SELECT * FROM chat_messages WHERE remoteId = :remoteId LIMIT 1")
    suspend fun getChatMessageByRemoteId(remoteId: String): ChatMessageEntity?

    @Query("SELECT * FROM chat_messages WHERE id = :id LIMIT 1")
    suspend fun getChatMessageById(id: Int): ChatMessageEntity?

    @Query("SELECT * FROM chat_messages WHERE pendingSync = 1")
    suspend fun getPendingChatMessages(): List<ChatMessageEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChatMessage(message: ChatMessageEntity): Long

    @Update
    suspend fun updateChatMessage(message: ChatMessageEntity)

    @Query("UPDATE chat_messages SET pendingSync = 0 WHERE id = :id")
    suspend fun clearChatMessagePending(id: Int)

    // Truth or Dare Shared Prompts
    @Query("SELECT * FROM truth_or_dare_prompts WHERE isDeleted = 0 ORDER BY isDefault ASC, createdAt DESC, remoteId ASC, id DESC")
    fun observeTruthOrDarePrompts(): Flow<List<TruthOrDarePromptEntity>>

    @Query("SELECT COUNT(*) FROM truth_or_dare_prompts WHERE isDeleted = 0")
    suspend fun getTruthOrDareCount(): Int

    @Query("SELECT * FROM truth_or_dare_prompts WHERE remoteId = :remoteId LIMIT 1")
    suspend fun getTruthOrDareByRemoteId(remoteId: String): TruthOrDarePromptEntity?

    @Query("SELECT * FROM truth_or_dare_prompts WHERE pendingSync = 1")
    suspend fun getPendingTruthOrDarePrompts(): List<TruthOrDarePromptEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTruthOrDarePrompt(prompt: TruthOrDarePromptEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTruthOrDarePrompts(prompts: List<TruthOrDarePromptEntity>)

    @Update
    suspend fun updateTruthOrDarePrompt(prompt: TruthOrDarePromptEntity)

    @Query("UPDATE truth_or_dare_prompts SET isDeleted = 1, updatedAt = :updatedAt, pendingSync = 1 WHERE id = :id")
    suspend fun softDeleteTruthOrDareById(id: Int, updatedAt: Long = System.currentTimeMillis())

    @Query("UPDATE truth_or_dare_prompts SET pendingSync = 0 WHERE id = :id")
    suspend fun clearTruthOrDarePending(id: Int)

    // Pending count for UI sync status indicator
    @Query(
        """
        SELECT (
            (SELECT COUNT(*) FROM love_notes WHERE pendingSync = 1) +
            (SELECT COUNT(*) FROM envelopes WHERE pendingSync = 1) +
            (SELECT COUNT(*) FROM story_milestones WHERE pendingSync = 1) +
            (SELECT COUNT(*) FROM countdowns WHERE pendingSync = 1) +
            (SELECT COUNT(*) FROM album_photos WHERE pendingSync = 1) +
            (SELECT COUNT(*) FROM chat_messages WHERE pendingSync = 1) +
            (SELECT COUNT(*) FROM truth_or_dare_prompts WHERE pendingSync = 1)
        )
        """
    )
    fun observePendingSyncCount(): Flow<Int>

    // Atomic full vault replacement for Cross-Phone ZIP Import
    @Transaction
    suspend fun replaceAllVaultData(
        notes: List<LoveNoteEntity>,
        envelopes: List<EnvelopeEntity>,
        milestones: List<StoryMilestoneEntity>,
        countdowns: List<CountdownEntity>,
        albumPhotos: List<AlbumPhotoEntity>
    ) {
        clearLoveNotes()
        clearEnvelopes()
        clearMilestones()
        clearCountdowns()
        clearAlbumPhotos()

        if (notes.isNotEmpty()) insertLoveNotes(notes)
        if (envelopes.isNotEmpty()) insertEnvelopes(envelopes)
        if (milestones.isNotEmpty()) insertMilestones(milestones)
        if (countdowns.isNotEmpty()) insertCountdowns(countdowns)
        if (albumPhotos.isNotEmpty()) insertAlbumPhotos(albumPhotos)
    }
}
