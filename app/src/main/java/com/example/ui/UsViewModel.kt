package com.example.ui

import android.app.Application
import android.net.Uri
import android.widget.FrameLayout
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.RecordedVoiceNote
import com.example.audio.SlideshowMusicPlayer
import com.example.audio.StoryAudioPlayer
import com.example.audio.VoicePlaybackState
import com.example.audio.VoiceRecorderManager
import com.example.data.UsRepository
import com.example.data.VaultMigrationSummary
import com.example.data.local.ChatMessageEntity
import com.example.data.local.CountdownEntity
import com.example.data.local.EnvelopeEntity
import com.example.data.local.LoveNoteEntity
import com.example.data.local.ReunionPreferences
import com.example.data.local.SeedData
import com.example.data.local.StoryMilestoneEntity
import com.example.data.local.TruthOrDarePromptEntity
import com.example.data.local.UsDatabase
import com.example.data.remote.CallSessionState
import com.example.data.remote.SyncStatusUi
import com.example.data.remote.TruthOrDareActiveState
import com.example.media.ChatMediaHelper
import com.example.rtc.AgoraCallManager
import com.example.rtc.AgoraEngineUiState
import com.example.ui.theme.ChatThemes
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

data class LoveAlbumSlide(
    val key: String,
    val imageUri: String,
    val caption: String,
    val dateLabel: String,
    val albumPhotoId: Int? = null,
    val fromStory: Boolean = false
)

sealed interface MigrationUiStatus {
    data object Idle : MigrationUiStatus
    data object Working : MigrationUiStatus
    data class Success(val message: String) : MigrationUiStatus
    data class Error(val message: String) : MigrationUiStatus
}

class UsViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: UsRepository
    val voiceRecorder = VoiceRecorderManager(application, viewModelScope)
    val storyAudioPlayer = StoryAudioPlayer(viewModelScope)
    val slideshowMusicPlayer = SlideshowMusicPlayer(viewModelScope)
    val agoraCallManager = AgoraCallManager(application, viewModelScope)

    init {
        val database = UsDatabase.getInstance(application)
        val prefs = ReunionPreferences(application)
        repository = UsRepository(application, database.usDao(), prefs, viewModelScope)
        viewModelScope.launch {
            repository.ensureSeeded()
        }
        viewModelScope.launch {
            repository.callSessionState.collect { session ->
                if (session.status == CallSessionState.STATUS_ENDED ||
                    session.status == CallSessionState.STATUS_IDLE
                ) {
                    if (agoraCallManager.state.value.isInChannel ||
                        agoraCallManager.state.value.elapsedSeconds > 0L
                    ) {
                        agoraCallManager.leaveCall()
                    }
                }
            }
        }
    }

    companion object {
        private const val CORRECT_PIN = "0112"
    }

    // Live 1-second clock ticker
    val nowMillis: StateFlow<Long> = flow {
        while (true) {
            emit(System.currentTimeMillis())
            delay(1000L)
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = System.currentTimeMillis()
    )

    // PIN Lock state
    private val _isUnlocked = MutableStateFlow(false)
    val isUnlocked: StateFlow<Boolean> = _isUnlocked.asStateFlow()

    private val _enteredPin = MutableStateFlow("")
    val enteredPin: StateFlow<String> = _enteredPin.asStateFlow()

    private val _pinErrorMessage = MutableStateFlow<String?>(null)
    val pinErrorMessage: StateFlow<String?> = _pinErrorMessage.asStateFlow()

    private val _pinShakeTrigger = MutableStateFlow(0)
    val pinShakeTrigger: StateFlow<Int> = _pinShakeTrigger.asStateFlow()

    // Persisted Flows
    val loveNotes: StateFlow<List<LoveNoteEntity>> = repository.loveNotes.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = emptyList()
    )

    val favoriteLoveNotes: StateFlow<List<LoveNoteEntity>> = repository.favoriteLoveNotes.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = emptyList()
    )

    val envelopes: StateFlow<List<EnvelopeEntity>> = repository.envelopes.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = emptyList()
    )

    val milestones: StateFlow<List<StoryMilestoneEntity>> = repository.milestones.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = emptyList()
    )

    val countdowns: StateFlow<List<CountdownEntity>> = repository.countdowns.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = SeedData.initialCountdowns
    )

    val albumSlides: StateFlow<List<LoveAlbumSlide>> = combine(
        repository.milestones,
        repository.albumPhotos
    ) { storyList, extraPhotos ->
        val fromExtra = extraPhotos.map { p ->
            LoveAlbumSlide(
                key = "album_${p.id}",
                imageUri = p.imageUri,
                caption = p.caption.ifBlank { "Us Forever 💜" },
                dateLabel = p.dateLabel.ifBlank { "Captured Memory" },
                albumPhotoId = p.id,
                fromStory = false
            )
        }
        val fromStory = storyList.mapNotNull { m ->
            val uri = m.imageUri?.takeIf { it.isNotBlank() } ?: return@mapNotNull null
            LoveAlbumSlide(
                key = "story_${m.id}",
                imageUri = uri,
                caption = m.title,
                dateLabel = m.dateLabel,
                albumPhotoId = null,
                fromStory = true
            )
        }.reversed()
        fromExtra + fromStory
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = emptyList()
    )

    val backgroundMusicPath: StateFlow<String?> = repository.backgroundMusicPath.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = null
    )

    val selectedAppIconKey: StateFlow<String> = repository.selectedAppIconKey.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = ReunionPreferences.ICON_BUTTERFLY
    )

    val chatMessages: StateFlow<List<ChatMessageEntity>> = repository.chatMessages.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = emptyList()
    )

    val chatThemeId: StateFlow<String> = repository.chatThemeId.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = ChatThemes.RoyalPurpleButterfly.id
    )

    val activeSender: StateFlow<String> = repository.activeSender.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = "Rick"
    )

    val syncStatus: StateFlow<SyncStatusUi> = repository.syncStatus
    val syncErrorBanner: StateFlow<String?> = repository.syncErrorBanner
    val callSessionState: StateFlow<CallSessionState> = repository.callSessionState
    val truthOrDarePrompts: StateFlow<List<TruthOrDarePromptEntity>> = repository.truthOrDarePrompts.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = emptyList()
    )
    val truthOrDareActiveState: StateFlow<TruthOrDareActiveState> = repository.truthOrDareActiveState
    val chatMediaError: StateFlow<String?> = repository.chatMediaError
    val agoraState: StateFlow<AgoraEngineUiState> = agoraCallManager.state

    private val _localOutgoingCallId = MutableStateFlow<String?>(null)
    val localOutgoingCallId: StateFlow<String?> = _localOutgoingCallId.asStateFlow()

    // Audio states
    val voicePlaybackState: StateFlow<VoicePlaybackState> = storyAudioPlayer.state
    val isRecordingVoice: StateFlow<Boolean> = voiceRecorder.isRecording
    val recordingElapsedMs: StateFlow<Long> = voiceRecorder.elapsedMs
    val autoCompletedVoiceNote: StateFlow<RecordedVoiceNote?> = voiceRecorder.autoCompletedNote
    val isSlideshowMusicPlaying: StateFlow<Boolean> = slideshowMusicPlayer.isPlaying

    // Love Jar active drawn note + exhausted state
    private val _drawnNoteId = MutableStateFlow<Int?>(null)
    val drawnNote: StateFlow<LoveNoteEntity?> = combine(loveNotes, _drawnNoteId) { allNotes, activeId ->
        if (activeId == null) null else allNotes.firstOrNull { it.id == activeId }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = null
    )

    private val _isJarEmptyDialogVisible = MutableStateFlow(false)
    val isJarEmptyDialogVisible: StateFlow<Boolean> = _isJarEmptyDialogVisible.asStateFlow()

    // Migration status
    private val _migrationStatus = MutableStateFlow<MigrationUiStatus>(MigrationUiStatus.Idle)
    val migrationStatus: StateFlow<MigrationUiStatus> = _migrationStatus.asStateFlow()

    // PIN actions
    fun onPinDigit(digit: String) {
        if (_isUnlocked.value) return
        val current = _enteredPin.value
        if (current.length >= 4) return

        _pinErrorMessage.value = null
        val updated = current + digit
        _enteredPin.value = updated

        if (updated.length == 4) {
            if (updated == CORRECT_PIN) {
                viewModelScope.launch {
                    delay(140L)
                    _isUnlocked.value = true
                }
            } else {
                _pinShakeTrigger.value += 1
                _pinErrorMessage.value = "Not quite, try our special date (0112)"
                viewModelScope.launch {
                    delay(550L)
                    _enteredPin.value = ""
                }
            }
        }
    }

    fun onPinBackspace() {
        if (_isUnlocked.value) return
        _pinErrorMessage.value = null
        if (_enteredPin.value.isNotEmpty()) {
            _enteredPin.value = _enteredPin.value.dropLast(1)
        }
    }

    // Strict Non-Repeating Love Jar Draw
    fun drawRandomLoveNote() {
        val allNotes = loveNotes.value
        if (allNotes.isEmpty()) return

        val unread = allNotes.filter { !it.hasBeenOpened }
        if (unread.isEmpty()) {
            _drawnNoteId.value = null
            _isJarEmptyDialogVisible.value = true
            return
        }

        val picked = unread.random()
        _drawnNoteId.value = picked.id
        viewModelScope.launch {
            repository.markLoveNoteOpened(picked.id)
        }
    }

    fun clearDrawnNote() {
        _drawnNoteId.value = null
    }

    fun dismissJarEmptyDialog() {
        _isJarEmptyDialogVisible.value = false
    }

    fun resetLoveJar() {
        viewModelScope.launch {
            repository.resetLoveJar()
            _isJarEmptyDialogVisible.value = false
        }
    }

    fun toggleFavoriteLoveNote(note: LoveNoteEntity) {
        viewModelScope.launch {
            repository.setLoveNoteFavorite(note.id, !note.isFavorite)
        }
    }

    fun addLoveNote(text: String) {
        viewModelScope.launch {
            repository.addLoveNote(text)
        }
    }

    // Custom Countdowns
    fun selectCountdown(id: Int) {
        viewModelScope.launch {
            repository.selectCountdown(id)
        }
    }

    fun addCountdown(title: String, targetMillis: Long) {
        viewModelScope.launch {
            repository.addCountdown(title, targetMillis)
        }
    }

    fun updateCountdown(countdown: CountdownEntity) {
        viewModelScope.launch {
            repository.updateCountdown(countdown)
        }
    }

    fun deleteCountdown(countdown: CountdownEntity) {
        viewModelScope.launch {
            repository.deleteCountdown(countdown)
        }
    }

    // Envelopes
    fun markEnvelopeOpened(id: Int) {
        viewModelScope.launch {
            repository.markEnvelopeOpened(id)
        }
    }

    fun addEnvelope(title: String, content: String, unlockAtMillis: Long?) {
        viewModelScope.launch {
            repository.addEnvelope(title, content, unlockAtMillis)
        }
    }

    fun updateEnvelope(envelope: EnvelopeEntity) {
        viewModelScope.launch {
            repository.updateEnvelope(envelope)
        }
    }

    // Milestones + Voice Notes
    fun startVoiceRecording(): Boolean = voiceRecorder.startRecording()

    fun stopVoiceRecording(): RecordedVoiceNote? = voiceRecorder.stopRecording()

    fun cancelVoiceRecording() = voiceRecorder.cancelRecording()

    fun toggleVoicePlayback(filePath: String, durationMs: Long = 0L) {
        storyAudioPlayer.togglePlayPause(filePath, durationMs)
    }

    fun addMilestone(
        title: String,
        dateLabel: String,
        storyNote: String,
        category: String,
        addedBy: String,
        imageUri: Uri?,
        voiceNotePath: String?,
        voiceDurationMs: Long,
        milestoneDateMillis: Long? = null
    ) {
        viewModelScope.launch {
            repository.addMilestone(
                title = title,
                dateLabel = dateLabel,
                storyNote = storyNote,
                category = category,
                addedBy = addedBy,
                pickedImageUri = imageUri,
                voiceNotePath = voiceNotePath,
                voiceDurationMs = voiceDurationMs,
                milestoneDateMillis = milestoneDateMillis
            )
        }
    }

    fun deleteMilestone(id: Int) {
        viewModelScope.launch {
            repository.deleteMilestone(id)
        }
    }

    // Love Album & Slideshow Music
    fun addAlbumPhoto(imageUri: Uri, caption: String, dateLabel: String) {
        viewModelScope.launch {
            repository.addAlbumPhoto(imageUri, caption, dateLabel)
        }
    }

    fun deleteAlbumPhoto(id: Int) {
        viewModelScope.launch {
            repository.deleteAlbumPhoto(id)
        }
    }

    fun pickBackgroundMusic(uri: Uri) {
        viewModelScope.launch {
            val newPath = repository.setBackgroundMusicFromUri(uri)
            if (isSlideshowMusicPlaying.value && newPath != null) {
                slideshowMusicPlayer.start(newPath)
            }
        }
    }

    fun useBuiltInAmbientMusic() {
        viewModelScope.launch {
            repository.clearBackgroundMusic()
            if (isSlideshowMusicPlaying.value) {
                slideshowMusicPlayer.start(null)
            }
        }
    }

    fun startSlideshowMusic() {
        slideshowMusicPlayer.start(backgroundMusicPath.value)
    }

    fun toggleSlideshowMusic() {
        slideshowMusicPlayer.togglePlayPause(backgroundMusicPath.value)
    }

    fun stopSlideshowMusic() {
        slideshowMusicPlayer.stop()
    }

    // Switchable App Icon
    fun changeAppIcon(iconKey: String) {
        viewModelScope.launch {
            AppIconSwitcher.applyAppIcon(getApplication(), iconKey)
            repository.updateSelectedAppIconKey(iconKey)
        }
    }

    // Cross-Phone ZIP Migration
    fun exportVault(destinationUri: Uri) {
        viewModelScope.launch {
            _migrationStatus.value = MigrationUiStatus.Working
            val result = repository.exportVaultToZip(destinationUri)
            _migrationStatus.value = result.fold(
                onSuccess = { summary: VaultMigrationSummary ->
                    MigrationUiStatus.Success(
                        "Vault Exported! Saved ${summary.notesCount} notes, ${summary.envelopesCount} letters, ${summary.milestonesCount} milestones & ${summary.mediaFilesCount} media files."
                    )
                },
                onFailure = { ex ->
                    MigrationUiStatus.Error(ex.message ?: "Export failed. Please try another location.")
                }
            )
        }
    }

    fun importVault(sourceUri: Uri) {
        viewModelScope.launch {
            _migrationStatus.value = MigrationUiStatus.Working
            val result = repository.importVaultFromZip(sourceUri)
            _migrationStatus.value = result.fold(
                onSuccess = { summary: VaultMigrationSummary ->
                    val restoredIcon = repository.selectedAppIconKey.first()
                    AppIconSwitcher.applyAppIcon(getApplication(), restoredIcon)
                    MigrationUiStatus.Success(
                        "Vault Restored Successfully! Loaded ${summary.notesCount} notes, ${summary.envelopesCount} letters, ${summary.milestonesCount} milestones & ${summary.mediaFilesCount} media files."
                    )
                },
                onFailure = { ex ->
                    MigrationUiStatus.Error(ex.message ?: "Import failed. Make sure you selected a valid Us Vault .zip file.")
                }
            )
        }
    }

    fun clearMigrationStatus() {
        _migrationStatus.value = MigrationUiStatus.Idle
    }

    fun triggerManualSync() {
        repository.syncNow()
    }

    // Private Couple DMs & Themes
    fun setActiveSender(sender: String) {
        viewModelScope.launch {
            repository.setActiveSender(sender)
        }
    }

    fun selectChatTheme(themeId: String) {
        viewModelScope.launch {
            repository.selectChatTheme(themeId)
        }
    }

    fun sendChatText(text: String) {
        val sender = activeSender.value
        viewModelScope.launch {
            repository.sendTextMessage(sender, text)
        }
    }

    fun sendChatImage(uri: Uri, caption: String = "") {
        val sender = activeSender.value
        viewModelScope.launch {
            repository.sendImageMessage(sender, uri, caption)
        }
    }

    fun sendChatVoice(filePath: String, durationMs: Long) {
        val sender = activeSender.value
        viewModelScope.launch {
            repository.sendVoiceMessage(sender, filePath, durationMs)
        }
    }

    fun consumeAutoCompletedVoiceNote() {
        voiceRecorder.consumeAutoCompletedNote()
    }

    fun toggleChatVoicePlayback(message: ChatMessageEntity) {
        viewModelScope.launch {
            val resolvedPath = ChatMediaHelper.ensureAudioFilePath(
                context = getApplication(),
                remoteId = message.remoteId,
                localMediaPath = message.localMediaPath,
                mediaData = message.mediaData
            ) ?: message.mediaUrl
            if (!resolvedPath.isNullOrBlank()) {
                storyAudioPlayer.togglePlayPause(resolvedPath, message.voiceDurationMs)
            }
        }
    }

    fun clearChatMediaError() {
        repository.clearChatMediaError()
    }

    fun clearVoicePlaybackError() {
        storyAudioPlayer.clearError()
    }

    fun clearSyncError() {
        repository.clearSyncError()
    }

    // Audio & Video Calling (Agora + Firestore Signaling)
    fun startOutgoingCall(isVideo: Boolean) {
        val caller = activeSender.value
        val callee = if (caller == "Lizz") "Rick" else "Lizz"
        val now = System.currentTimeMillis()
        val callId = "call_${UUID.randomUUID()}"
        _localOutgoingCallId.value = callId
        val session = CallSessionState(
            callId = callId,
            channelName = CallSessionState.DEFAULT_CHANNEL_NAME,
            caller = caller,
            callee = callee,
            callType = if (isVideo) CallSessionState.CALL_TYPE_VIDEO else CallSessionState.CALL_TYPE_AUDIO,
            status = CallSessionState.STATUS_RINGING,
            startedAt = now,
            updatedAt = now
        )
        viewModelScope.launch {
            repository.updateCallState(session)
            agoraCallManager.joinCall(CallSessionState.DEFAULT_CHANNEL_NAME, isVideo = isVideo)
        }
    }

    fun acceptIncomingCall() {
        val current = callSessionState.value
        if (current.status != CallSessionState.STATUS_RINGING) return
        val isVideo = current.callType == CallSessionState.CALL_TYPE_VIDEO
        val targetChannel = current.channelName.ifBlank { CallSessionState.DEFAULT_CHANNEL_NAME }
        val updated = current.copy(
            channelName = targetChannel,
            status = CallSessionState.STATUS_ACTIVE,
            updatedAt = System.currentTimeMillis()
        )
        viewModelScope.launch {
            repository.updateCallState(updated)
            agoraCallManager.joinCall(targetChannel, isVideo = isVideo)
        }
    }

    fun declineOrEndCall() {
        val current = callSessionState.value
        _localOutgoingCallId.value = null
        agoraCallManager.leaveCall()
        val ended = current.copy(
            status = CallSessionState.STATUS_ENDED,
            updatedAt = System.currentTimeMillis()
        )
        viewModelScope.launch {
            repository.updateCallState(ended)
        }
    }

    fun toggleCallMute() = agoraCallManager.toggleMute()

    fun toggleCallSpeaker() = agoraCallManager.toggleSpeaker()

    fun switchCallCamera() = agoraCallManager.switchCamera()

    fun bindLocalCallVideo(container: FrameLayout) = agoraCallManager.bindLocalVideo(container)

    fun bindRemoteCallVideo(uid: Int, container: FrameLayout) =
        agoraCallManager.bindRemoteVideo(uid, container)

    // Shared Truth or Dare
    fun pickTruthOrDare(type: String) {
        val picker = activeSender.value
        val currentDeck = truthOrDarePrompts.value
        viewModelScope.launch {
            repository.pickTruthOrDare(type = type, pickedBy = picker, currentDeck = currentDeck)
        }
    }

    fun selectSpecificTruthOrDare(prompt: TruthOrDarePromptEntity) {
        val picker = activeSender.value
        viewModelScope.launch {
            repository.selectSpecificTruthOrDare(prompt = prompt, pickedBy = picker)
        }
    }

    fun addCustomTruthOrDare(type: String, prompt: String) {
        val author = activeSender.value
        viewModelScope.launch {
            repository.addCustomTruthOrDare(type = type, prompt = prompt, addedBy = author)
        }
    }

    fun deleteTruthOrDarePrompt(id: Int) {
        viewModelScope.launch {
            repository.deleteTruthOrDarePrompt(id)
        }
    }

    override fun onCleared() {
        super.onCleared()
        repository.stopSync()
        storyAudioPlayer.stop()
        slideshowMusicPlayer.stop()
        voiceRecorder.cancelRecording()
        agoraCallManager.destroy()
    }
}
