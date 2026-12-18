package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "love_notes")
data class LoveNoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val remoteId: String = "",
    val noteNumber: Int = 1,
    val text: String,
    val hasBeenOpened: Boolean = false,
    val isFavorite: Boolean = false,
    val isDefault: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = createdAt,
    val pendingSync: Boolean = false
)

@Entity(tableName = "envelopes")
data class EnvelopeEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val remoteId: String = "",
    val title: String,
    val content: String,
    val unlockAtMillis: Long? = null,
    val isOpened: Boolean = false,
    val openedAt: Long? = null,
    val voiceNotePath: String? = null,
    val voiceData: String? = null,
    val voiceDurationMs: Long = 0L,
    val isLiked: Boolean = false,
    val isDefault: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = createdAt,
    val isDeleted: Boolean = false,
    val pendingSync: Boolean = false
)

@Entity(tableName = "story_milestones")
data class StoryMilestoneEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val remoteId: String = "",
    val title: String,
    val dateLabel: String,
    val storyNote: String,
    val category: String = "Major Milestone",
    val addedBy: String = "Rick",
    val imageUri: String? = null,
    val remoteImageUrl: String? = null,
    val voiceNotePath: String? = null,
    val remoteVoiceUrl: String? = null,
    val voiceDurationMs: Long = 0L,
    val isLiked: Boolean = false,
    val isDefault: Boolean = false,
    val milestoneDateMillis: Long = System.currentTimeMillis(),
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = createdAt,
    val isDeleted: Boolean = false,
    val pendingSync: Boolean = false
)

@Entity(tableName = "countdowns")
data class CountdownEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val remoteId: String = "",
    val title: String,
    val targetMillis: Long,
    val isSelected: Boolean = false,
    val isDefault: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = createdAt,
    val isDeleted: Boolean = false,
    val pendingSync: Boolean = false
)

@Entity(tableName = "album_photos")
data class AlbumPhotoEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val remoteId: String = "",
    val imageUri: String,
    val remoteImageUrl: String? = null,
    val caption: String = "",
    val dateLabel: String = "",
    val sourceMilestoneId: Int? = null,
    val isLiked: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = createdAt,
    val isDeleted: Boolean = false,
    val pendingSync: Boolean = false
)

@Entity(tableName = "chat_messages")
data class ChatMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val remoteId: String = "",
    val sender: String = "Rick",
    val text: String = "",
    val mediaUrl: String? = null,
    val mediaData: String? = null,
    val localMediaPath: String? = null,
    val mediaType: String = "text",
    val voiceDurationMs: Long = 0L,
    val isLiked: Boolean = false,
    val likedBy: String? = null,
    val likedAt: Long? = null,
    val timestamp: Long = System.currentTimeMillis(),
    val updatedAt: Long = timestamp,
    val isDeleted: Boolean = false,
    val pendingSync: Boolean = false
)

@Entity(tableName = "truth_or_dare_prompts")
data class TruthOrDarePromptEntity(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val remoteId: String = "",
    val type: String = "truth",
    val prompt: String,
    val addedBy: String = "Us",
    val isDefault: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = createdAt,
    val isDeleted: Boolean = false,
    val pendingSync: Boolean = false
)
