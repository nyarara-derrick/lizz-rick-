package com.example.data

import android.content.Context
import android.net.Uri
import com.example.data.local.AlbumPhotoEntity
import com.example.data.local.ChatMessageEntity
import com.example.data.local.CountdownEntity
import com.example.data.local.EnvelopeEntity
import com.example.data.local.LoveNoteEntity
import com.example.data.local.ReunionPreferences
import com.example.data.local.SeedData
import com.example.data.local.StoryMilestoneEntity
import com.example.data.local.TruthOrDarePromptEntity
import com.example.data.local.UsDao
import com.example.data.remote.CallSessionState
import com.example.data.remote.FirebaseSyncManager
import com.example.data.remote.SyncStatusUi
import com.example.data.remote.TruthOrDareActiveState
import com.example.media.ChatMediaHelper
import com.example.media.VideoMediaHelper
import com.example.ui.TimeUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

class UsRepository(
    private val context: Context,
    private val dao: UsDao,
    private val preferences: ReunionPreferences,
    private val syncScope: CoroutineScope
) {
    private val seedMutex = Mutex()
    private val migrationManager = VaultMigrationManager(context, dao, preferences)
    private val syncManager = FirebaseSyncManager(context, dao, preferences, syncScope)

    val loveNotes: Flow<List<LoveNoteEntity>> = dao.observeLoveNotes()
    val favoriteLoveNotes: Flow<List<LoveNoteEntity>> = dao.observeFavoriteLoveNotes()
    val envelopes: Flow<List<EnvelopeEntity>> = dao.observeEnvelopes()
    val milestones: Flow<List<StoryMilestoneEntity>> = dao.observeMilestones()
    val countdowns: Flow<List<CountdownEntity>> = dao.observeCountdowns()
    val albumPhotos: Flow<List<AlbumPhotoEntity>> = dao.observeAlbumPhotos()
    val chatMessages: Flow<List<ChatMessageEntity>> = dao.observeChatMessages()
    val truthOrDarePrompts: Flow<List<TruthOrDarePromptEntity>> = dao.observeTruthOrDarePrompts()

    val backgroundMusicPath: Flow<String?> = preferences.backgroundMusicPath
    val selectedAppIconKey: Flow<String> = preferences.selectedAppIconKey
    val chatThemeId: Flow<String> = preferences.chatThemeId
    val appThemeId: Flow<String> = preferences.appThemeId
    val activeSender: Flow<String> = preferences.activeSender
    val syncStatus: StateFlow<SyncStatusUi> = syncManager.syncStatus
    val syncErrorBanner: StateFlow<String?> = syncManager.syncErrorBanner
    val callSessionState: StateFlow<CallSessionState> = syncManager.callSessionState
    val truthOrDareActiveState: StateFlow<TruthOrDareActiveState> = syncManager.truthOrDareActiveState
    val chatMediaError: StateFlow<String?> = syncManager.chatMediaError

    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        seedMutex.withLock {
            if (dao.getLoveNoteCount() == 0) {
                dao.insertLoveNotes(SeedData.generate1000LoveNotes())
            }
            if (dao.getEnvelopeCount() == 0) {
                dao.insertEnvelopes(SeedData.initialEnvelopes)
            }
            if (dao.getMilestoneCount() == 0) {
                dao.insertMilestones(SeedData.initialMilestones)
            } else {
                // Ensure seeded milestones carry identical deterministic timestamps on all phones
                dao.getAllMilestonesSync().forEach { milestone ->
                    val seedDate = SeedData.seedMilestoneDateMillis(milestone.remoteId)
                    if (seedDate != null && milestone.milestoneDateMillis != seedDate) {
                        dao.updateMilestone(
                            milestone.copy(
                                milestoneDateMillis = seedDate,
                                createdAt = seedDate
                            )
                        )
                    }
                }
            }
            if (dao.getCountdownCount() == 0) {
                dao.insertCountdowns(SeedData.initialCountdowns)
            }
            if (dao.getTruthOrDareCount() == 0) {
                dao.insertTruthOrDarePrompts(SeedData.initialTruthOrDarePrompts)
            }
        }
        syncManager.startSync()
    }

    fun syncNow() {
        syncScope.launch {
            syncManager.pushPendingChanges()
        }
    }

    fun stopSync() {
        syncManager.stopSync()
    }

    // Love Jar
    suspend fun addLoveNote(text: String) {
        val trimmed = text.trim()
        if (trimmed.isNotEmpty()) {
            val now = System.currentTimeMillis()
            val nextNumber = dao.getMaxLoveNoteNumber() + 1
            dao.insertLoveNote(
                LoveNoteEntity(
                    remoteId = "note_${UUID.randomUUID()}",
                    noteNumber = nextNumber,
                    text = trimmed,
                    hasBeenOpened = false,
                    isFavorite = false,
                    isDefault = false,
                    createdAt = now,
                    updatedAt = now,
                    pendingSync = true
                )
            )
            syncNow()
        }
    }

    suspend fun markLoveNoteOpened(id: Int) {
        val existing = dao.getLoveNoteById(id)
        if (existing != null && existing.remoteId.isBlank()) {
            val rId = if (existing.isDefault) "seed_note_%04d".format(existing.noteNumber) else "note_${UUID.randomUUID()}"
            dao.insertLoveNote(
                existing.copy(
                    remoteId = rId,
                    hasBeenOpened = true,
                    updatedAt = System.currentTimeMillis(),
                    pendingSync = true
                )
            )
        } else {
            dao.markLoveNoteOpened(id)
        }
        syncNow()
    }

    suspend fun setLoveNoteFavorite(id: Int, isFavorite: Boolean) {
        val existing = dao.getLoveNoteById(id)
        if (existing != null && existing.remoteId.isBlank()) {
            val rId = if (existing.isDefault) "seed_note_%04d".format(existing.noteNumber) else "note_${UUID.randomUUID()}"
            dao.insertLoveNote(
                existing.copy(
                    remoteId = rId,
                    isFavorite = isFavorite,
                    updatedAt = System.currentTimeMillis(),
                    pendingSync = true
                )
            )
        } else {
            dao.setLoveNoteFavorite(id, isFavorite)
        }
        syncNow()
    }

    suspend fun resetLoveJar() {
        val now = System.currentTimeMillis()
        dao.resetAllLoveNotesOpened(now)
        preferences.updateLastJarResetAt(now)
        syncScope.launch {
            syncManager.pushLoveJarReset(now)
        }
    }

    // Envelopes
    suspend fun addEnvelope(
        title: String,
        content: String,
        unlockAtMillis: Long?,
        voiceNotePath: String? = null,
        voiceDurationMs: Long = 0L
    ) {
        val cleanTitle = title.trim()
        val cleanContent = content.trim()
        val cleanVoicePath = voiceNotePath?.takeIf { it.isNotBlank() }
        if (cleanTitle.isEmpty() || (cleanContent.isEmpty() && cleanVoicePath == null)) {
            return
        }
        var encodedVoiceData: String? = null
        if (cleanVoicePath != null) {
            syncManager.clearChatMediaError()
            val encoded = withContext(Dispatchers.IO) {
                ChatMediaHelper.encodeAudioFileToBase64(cleanVoicePath)
            }
            encodedVoiceData = encoded.getOrElse { ex ->
                syncManager.reportChatMediaError(
                    ex.localizedMessage ?: "Envelope voice message is too large (must be under 250 KB)."
                )
                return
            }
        }
        val now = System.currentTimeMillis()
        dao.insertEnvelope(
            EnvelopeEntity(
                remoteId = "env_${UUID.randomUUID()}",
                title = cleanTitle,
                content = cleanContent,
                unlockAtMillis = unlockAtMillis,
                isOpened = false,
                voiceNotePath = cleanVoicePath,
                voiceData = encodedVoiceData,
                voiceDurationMs = if (cleanVoicePath != null) {
                    voiceDurationMs.coerceAtMost(ChatMediaHelper.MAX_VOICE_DURATION_MS.toLong())
                } else {
                    0L
                },
                isLiked = false,
                isDefault = false,
                createdAt = now,
                updatedAt = now,
                isDeleted = false,
                pendingSync = true
            )
        )
        syncNow()
    }

    suspend fun updateEnvelope(envelope: EnvelopeEntity) {
        val rId = envelope.remoteId.ifBlank { "env_${envelope.id}" }
        val existing = dao.getEnvelopeById(envelope.id)
        val cleanVoicePath = envelope.voiceNotePath?.takeIf { it.isNotBlank() }
        val resolvedVoiceData: String?
        val resolvedDuration: Long
        when {
            cleanVoicePath == null && envelope.voiceData.isNullOrBlank() -> {
                resolvedVoiceData = null
                resolvedDuration = 0L
            }
            cleanVoicePath != null && (cleanVoicePath != existing?.voiceNotePath || envelope.voiceData.isNullOrBlank()) -> {
                syncManager.clearChatMediaError()
                val encoded = withContext(Dispatchers.IO) {
                    ChatMediaHelper.encodeAudioFileToBase64(cleanVoicePath)
                }
                resolvedVoiceData = encoded.getOrElse { ex ->
                    syncManager.reportChatMediaError(
                        ex.localizedMessage ?: "Envelope voice message is too large (must be under 250 KB)."
                    )
                    return
                }
                resolvedDuration = envelope.voiceDurationMs.coerceAtMost(ChatMediaHelper.MAX_VOICE_DURATION_MS.toLong())
            }
            else -> {
                resolvedVoiceData = envelope.voiceData
                resolvedDuration = envelope.voiceDurationMs
            }
        }
        dao.updateEnvelope(
            envelope.copy(
                remoteId = rId,
                voiceNotePath = cleanVoicePath,
                voiceData = resolvedVoiceData,
                voiceDurationMs = resolvedDuration,
                updatedAt = System.currentTimeMillis(),
                pendingSync = true
            )
        )
        syncNow()
    }

    suspend fun markEnvelopeOpened(id: Int) {
        val existing = dao.getEnvelopeById(id) ?: return
        if (existing.isOpened && existing.openedAt != null) {
            return
        }
        val now = System.currentTimeMillis()
        val rId = existing.remoteId.ifBlank { "env_${existing.id}" }
        dao.updateEnvelope(
            existing.copy(
                remoteId = rId,
                isOpened = true,
                openedAt = existing.openedAt ?: now,
                updatedAt = now,
                pendingSync = true
            )
        )
        syncNow()
    }

    suspend fun toggleEnvelopeLike(id: Int) {
        val existing = dao.getEnvelopeById(id) ?: return
        val now = System.currentTimeMillis()
        val rId = existing.remoteId.ifBlank { "env_${existing.id}" }
        dao.updateEnvelope(
            existing.copy(
                remoteId = rId,
                isLiked = !existing.isLiked,
                updatedAt = now,
                pendingSync = true
            )
        )
        syncNow()
    }

    // Milestones + voice notes + photos
    suspend fun addMilestone(
        title: String,
        dateLabel: String,
        storyNote: String,
        category: String,
        addedBy: String,
        pickedImageUri: Uri?,
        voiceNotePath: String?,
        voiceDurationMs: Long,
        milestoneDateMillis: Long? = null
    ) {
        val cleanTitle = title.trim()
        val cleanDate = dateLabel.trim()
        val cleanNote = storyNote.trim()
        if (cleanTitle.isEmpty() || cleanNote.isEmpty()) return

        val now = System.currentTimeMillis()
        val resolvedDateMillis = milestoneDateMillis
            ?: TimeUtils.parseDateMillis(cleanDate)
            ?: TimeUtils.startOfDayMillis(now)
        val persistedImagePath = pickedImageUri?.let { copyUriToInternalStorage(it, "memories", "memory", ".jpg") }
        dao.insertMilestone(
            StoryMilestoneEntity(
                remoteId = "milestone_${UUID.randomUUID()}",
                title = cleanTitle,
                dateLabel = cleanDate.ifEmpty { "A Special Day" },
                storyNote = cleanNote,
                category = category.ifBlank { "Major Milestone" },
                addedBy = addedBy.ifBlank { "Rick" },
                imageUri = persistedImagePath,
                voiceNotePath = voiceNotePath,
                voiceDurationMs = voiceDurationMs,
                isDefault = false,
                milestoneDateMillis = resolvedDateMillis,
                createdAt = now,
                updatedAt = now,
                isDeleted = false,
                pendingSync = true
            )
        )
        syncNow()
    }

    suspend fun deleteMilestone(id: Int) {
        dao.softDeleteMilestoneById(id)
        syncNow()
    }

    suspend fun toggleMilestoneLike(id: Int) {
        val existing = dao.getMilestoneById(id) ?: return
        val now = System.currentTimeMillis()
        val rId = existing.remoteId.ifBlank { "milestone_${existing.id}" }
        dao.updateMilestone(
            existing.copy(
                remoteId = rId,
                isLiked = !existing.isLiked,
                updatedAt = now,
                pendingSync = true
            )
        )
        syncNow()
    }

    // Custom Countdowns
    suspend fun selectCountdown(id: Int) {
        dao.selectCountdown(id)
        val selected = dao.getAllCountdownsSync().firstOrNull { it.id == id }
        val selectedRemoteId = selected?.remoteId?.takeIf { it.isNotBlank() }
        if (selectedRemoteId != null) {
            syncScope.launch {
                syncManager.pushActiveCountdownSelection(selectedRemoteId, System.currentTimeMillis())
                syncManager.pushPendingChanges()
            }
        } else {
            syncNow()
        }
    }

    suspend fun addCountdown(title: String, targetMillis: Long) {
        val clean = title.trim().ifEmpty { "Special Countdown" }
        val now = System.currentTimeMillis()
        dao.clearCountdownSelections(now)
        dao.insertCountdown(
            CountdownEntity(
                remoteId = "countdown_${UUID.randomUUID()}",
                title = clean,
                targetMillis = targetMillis,
                isSelected = true,
                isDefault = false,
                createdAt = now,
                updatedAt = now,
                isDeleted = false,
                pendingSync = true
            )
        )
        syncNow()
    }

    suspend fun updateCountdown(countdown: CountdownEntity) {
        val rId = countdown.remoteId.ifBlank { "countdown_${countdown.id}" }
        dao.updateCountdown(
            countdown.copy(
                remoteId = rId,
                updatedAt = System.currentTimeMillis(),
                pendingSync = true
            )
        )
        syncNow()
    }

    suspend fun deleteCountdown(countdown: CountdownEntity) {
        val now = System.currentTimeMillis()
        dao.softDeleteCountdownById(countdown.id, now)
        val remaining = dao.getAllCountdownsSync()
        if (remaining.isNotEmpty() && remaining.none { it.isSelected }) {
            dao.selectCountdown(remaining.first().id)
        }
        syncNow()
    }

    // Love Album & Music
    suspend fun addAlbumPhoto(pickedImageUri: Uri, caption: String, dateLabel: String) {
        val persistedUri = copyUriToInternalStorage(pickedImageUri, "album", "album", ".jpg") ?: return
        val now = System.currentTimeMillis()
        dao.insertAlbumPhoto(
            AlbumPhotoEntity(
                remoteId = "album_${UUID.randomUUID()}",
                imageUri = persistedUri,
                caption = caption.trim(),
                dateLabel = dateLabel.trim(),
                createdAt = now,
                updatedAt = now,
                isDeleted = false,
                pendingSync = true
            )
        )
        syncNow()
    }

    suspend fun deleteAlbumPhoto(id: Int) {
        dao.softDeleteAlbumPhotoById(id)
        syncNow()
    }

    suspend fun toggleAlbumPhotoLike(id: Int) {
        val existing = dao.getAlbumPhotoById(id) ?: return
        val now = System.currentTimeMillis()
        val rId = existing.remoteId.ifBlank { "album_${existing.id}" }
        dao.updateAlbumPhoto(
            existing.copy(
                remoteId = rId,
                isLiked = !existing.isLiked,
                updatedAt = now,
                pendingSync = true
            )
        )
        syncNow()
    }

    suspend fun setBackgroundMusicFromUri(uri: Uri): String? {
        val copiedFile = copyUriToInternalFile(uri, "music", "track", ".audio") ?: return null
        preferences.updateBackgroundMusicPath(copiedFile.absolutePath)
        return copiedFile.absolutePath
    }

    suspend fun clearBackgroundMusic() {
        preferences.updateBackgroundMusicPath(null)
    }

    suspend fun updateSelectedAppIconKey(iconKey: String) {
        preferences.updateSelectedAppIconKey(iconKey)
    }

    // Private Couple DMs, Themes & Calls
    suspend fun setActiveSender(sender: String) {
        val normalized = if (sender == "Lizz") "Lizz" else "Rick"
        preferences.updateActiveSender(normalized)
    }

    suspend fun selectChatTheme(themeId: String) {
        preferences.updateChatThemeId(themeId)
        syncManager.pushChatTheme(themeId)
    }

    suspend fun selectAppTheme(themeId: String) {
        preferences.updateAppThemeId(themeId)
    }

    suspend fun sendTextMessage(sender: String, text: String) {
        val cleanText = text.trim()
        if (cleanText.isEmpty()) return
        val now = System.currentTimeMillis()
        dao.insertChatMessage(
            ChatMessageEntity(
                remoteId = "msg_${UUID.randomUUID()}",
                sender = if (sender == "Lizz") "Lizz" else "Rick",
                text = cleanText,
                mediaType = "text",
                timestamp = now,
                isDeleted = false,
                pendingSync = true
            )
        )
        syncNow()
    }

    suspend fun sendImageMessage(sender: String, uri: Uri, caption: String = "") {
        syncManager.clearChatMediaError()
        val compressedResult = ChatMediaHelper.compressUriToJpegBase64(
            context = context,
            uri = uri,
            subfolder = "chat_photos",
            prefix = "chat"
        )
        val payload = compressedResult.getOrElse { ex ->
            syncManager.reportChatMediaError(
                ex.localizedMessage ?: "Couldn't compress photo under 250 KB."
            )
            return
        }
        val now = System.currentTimeMillis()
        dao.insertChatMessage(
            ChatMessageEntity(
                remoteId = "msg_${UUID.randomUUID()}",
                sender = if (sender == "Lizz") "Lizz" else "Rick",
                text = caption.trim(),
                mediaData = payload.base64Data,
                localMediaPath = payload.localPathOrUri,
                mediaType = "image",
                timestamp = now,
                isDeleted = false,
                pendingSync = true
            )
        )
        syncNow()
    }

    suspend fun sendVoiceMessage(sender: String, voiceNotePath: String, durationMs: Long) {
        if (voiceNotePath.isBlank()) return
        syncManager.clearChatMediaError()
        val encodedResult = withContext(Dispatchers.IO) {
            ChatMediaHelper.encodeAudioFileToBase64(voiceNotePath)
        }
        val base64Audio = encodedResult.getOrElse { ex ->
            syncManager.reportChatMediaError(
                ex.localizedMessage ?: "Voice note is too large (must be under 250 KB)."
            )
            return
        }
        val now = System.currentTimeMillis()
        dao.insertChatMessage(
            ChatMessageEntity(
                remoteId = "msg_${UUID.randomUUID()}",
                sender = if (sender == "Lizz") "Lizz" else "Rick",
                text = "",
                mediaData = base64Audio,
                localMediaPath = voiceNotePath,
                mediaType = "audio",
                voiceDurationMs = durationMs.coerceAtMost(ChatMediaHelper.MAX_VOICE_DURATION_MS.toLong()),
                timestamp = now,
                updatedAt = now,
                isDeleted = false,
                pendingSync = true
            )
        )
        syncNow()
    }

    suspend fun sendVideoMessage(sender: String, uri: Uri, caption: String = "") {
        syncManager.clearChatMediaError()
        val compressedResult = VideoMediaHelper.compressAndTrimVideoUri(
            context = context,
            uri = uri,
            subfolder = "chat_videos",
            prefix = "chat_video"
        )
        val payload = compressedResult.getOrElse { ex ->
            syncManager.reportChatMediaError(
                ex.localizedMessage ?: "Couldn't compress video under 500 KB (700 KB Base64 limit)."
            )
            return
        }
        val now = System.currentTimeMillis()
        dao.insertChatMessage(
            ChatMessageEntity(
                remoteId = "msg_${UUID.randomUUID()}",
                sender = if (sender == "Lizz") "Lizz" else "Rick",
                text = caption.trim(),
                mediaData = payload.base64Data,
                localMediaPath = payload.localFilePath,
                mediaType = "video",
                voiceDurationMs = payload.durationMs,
                timestamp = now,
                updatedAt = now,
                isDeleted = false,
                pendingSync = true
            )
        )
        syncNow()
    }

    suspend fun toggleChatMessageLike(messageId: Int, liker: String) {
        val existing = dao.getChatMessageById(messageId) ?: return
        val now = System.currentTimeMillis()
        val nextLiked = !existing.isLiked
        val normalizedLiker = if (liker == "Lizz") "Lizz" else "Rick"
        dao.updateChatMessage(
            existing.copy(
                isLiked = nextLiked,
                likedBy = if (nextLiked) normalizedLiker else null,
                likedAt = if (nextLiked) now else null,
                updatedAt = now,
                pendingSync = true
            )
        )
        syncNow()
    }

    suspend fun deleteChatMessage(messageId: Int) {
        val existing = dao.getChatMessageById(messageId) ?: return
        val now = System.currentTimeMillis()
        dao.updateChatMessage(
            existing.copy(
                isDeleted = true,
                mediaData = null,
                updatedAt = now,
                pendingSync = true
            )
        )
        syncNow()
    }

    fun clearChatMediaError() {
        syncManager.clearChatMediaError()
    }

    fun clearSyncError() {
        syncManager.clearSyncError()
    }

    suspend fun updateCallState(state: CallSessionState) {
        syncManager.pushCallState(state)
    }

    // Shared Truth or Dare Game
    suspend fun pickTruthOrDare(type: String, pickedBy: String, currentDeck: List<TruthOrDarePromptEntity>) {
        val normalizedType = if (type.lowercase() == TruthOrDareActiveState.TYPE_DARE) {
            TruthOrDareActiveState.TYPE_DARE
        } else {
            TruthOrDareActiveState.TYPE_TRUTH
        }
        val pool = currentDeck.filter { !it.isDeleted && it.type.lowercase() == normalizedType }
        val fallbackPool = pool.ifEmpty {
            SeedData.initialTruthOrDarePrompts.filter { it.type == normalizedType }
        }
        if (fallbackPool.isEmpty()) return

        val currentActiveId = syncManager.truthOrDareActiveState.value.activePromptId
        val candidates = fallbackPool.filter { it.remoteId != currentActiveId }.ifEmpty { fallbackPool }
        val chosen = candidates.random()
        val now = System.currentTimeMillis()
        val nextState = TruthOrDareActiveState(
            activePromptId = chosen.remoteId.ifBlank { "tod_${chosen.id}" },
            activeType = normalizedType,
            activePromptText = chosen.prompt,
            activeAddedBy = chosen.addedBy,
            pickedBy = if (pickedBy == "Lizz") "Lizz" else "Rick",
            roundCount = syncManager.truthOrDareActiveState.value.roundCount + 1L,
            updatedAt = now
        )
        syncManager.pushTruthOrDareActiveState(nextState)
    }

    suspend fun selectSpecificTruthOrDare(prompt: TruthOrDarePromptEntity, pickedBy: String) {
        val now = System.currentTimeMillis()
        val nextState = TruthOrDareActiveState(
            activePromptId = prompt.remoteId.ifBlank { "tod_${prompt.id}" },
            activeType = prompt.type,
            activePromptText = prompt.prompt,
            activeAddedBy = prompt.addedBy,
            pickedBy = if (pickedBy == "Lizz") "Lizz" else "Rick",
            roundCount = syncManager.truthOrDareActiveState.value.roundCount + 1L,
            updatedAt = now
        )
        syncManager.pushTruthOrDareActiveState(nextState)
    }

    suspend fun addCustomTruthOrDare(type: String, prompt: String, addedBy: String) {
        val cleanPrompt = prompt.trim()
        if (cleanPrompt.isEmpty()) return
        val normalizedType = if (type.lowercase() == TruthOrDareActiveState.TYPE_DARE) {
            TruthOrDareActiveState.TYPE_DARE
        } else {
            TruthOrDareActiveState.TYPE_TRUTH
        }
        val normalizedAddedBy = if (addedBy == "Lizz") "Lizz" else "Rick"
        val now = System.currentTimeMillis()
        val rId = "tod_custom_${UUID.randomUUID()}"
        dao.insertTruthOrDarePrompt(
            TruthOrDarePromptEntity(
                remoteId = rId,
                type = normalizedType,
                prompt = cleanPrompt,
                addedBy = normalizedAddedBy,
                isDefault = false,
                createdAt = now,
                updatedAt = now,
                isDeleted = false,
                pendingSync = true
            )
        )
        syncNow()
    }

    suspend fun deleteTruthOrDarePrompt(id: Int) {
        dao.softDeleteTruthOrDareById(id)
        syncNow()
    }

    // Vault Migration ZIP
    suspend fun exportVaultToZip(destinationUri: Uri): Result<VaultMigrationSummary> {
        return migrationManager.exportVaultToZip(destinationUri)
    }

    suspend fun importVaultFromZip(sourceUri: Uri): Result<VaultMigrationSummary> {
        return migrationManager.importVaultFromZip(sourceUri)
    }

    private suspend fun copyUriToInternalStorage(
        uri: Uri,
        subfolder: String,
        prefix: String,
        extension: String
    ): String? {
        val file = copyUriToInternalFile(uri, subfolder, prefix, extension) ?: return null
        return Uri.fromFile(file).toString()
    }

    private suspend fun copyUriToInternalFile(
        uri: Uri,
        subfolder: String,
        prefix: String,
        extension: String
    ): File? = withContext(Dispatchers.IO) {
        runCatching {
            val dir = File(context.filesDir, subfolder).apply {
                if (!exists()) mkdirs()
            }
            val destFile = File(dir, "${prefix}_${UUID.randomUUID()}$extension")
            context.contentResolver.openInputStream(uri)?.use { input ->
                destFile.outputStream().use { output ->
                    input.copyTo(output)
                }
            }
            destFile
        }.getOrNull()
    }
}
