package com.example.ui

import android.app.Application
import android.content.Intent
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
import com.example.data.local.PinLockPreferences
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
import com.example.rtc.OngoingCallService
import com.example.ui.theme.ChatThemes
import com.example.ui.theme.UsAppThemes
import com.example.update.AppUpdateManager
import com.example.update.AppUpdateUiState
import com.example.update.GitHubReleaseUpdate
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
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
    val storyMilestoneId: Int? = null,
    val isLiked: Boolean = false,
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

    private val pinLockPrefs = PinLockPreferences(application)
    internal var appUpdateManager: AppUpdateManager = AppUpdateManager(application)

    private val _localOutgoingCallId = MutableStateFlow<String?>(null)
    val localOutgoingCallId: StateFlow<String?> = _localOutgoingCallId.asStateFlow()

    private val _isCallMinimized = MutableStateFlow(false)
    val isCallMinimized: StateFlow<Boolean> = _isCallMinimized.asStateFlow()

    // In-app self-updater state
    private val _appUpdateState = MutableStateFlow<AppUpdateUiState>(AppUpdateUiState.Hidden)
    val appUpdateState: StateFlow<AppUpdateUiState> = _appUpdateState.asStateFlow()

    private val _pendingUpdateInstallIntent = MutableStateFlow<Intent?>(null)
    val pendingUpdateInstallIntent: StateFlow<Intent?> = _pendingUpdateInstallIntent.asStateFlow()

    private val _requestUnknownSourcesSettings = MutableStateFlow(false)
    val requestUnknownSourcesSettings: StateFlow<Boolean> = _requestUnknownSourcesSettings.asStateFlow()

    private var hasCheckedUpdateThisSession = false
    private var updateDownloadJob: Job? = null

    // PIN Lock state (declared above init so restorePinLockState initializes safely)
    private val _isUnlocked = MutableStateFlow(false)
    val isUnlocked: StateFlow<Boolean> = _isUnlocked.asStateFlow()

    private val _enteredPin = MutableStateFlow("")
    val enteredPin: StateFlow<String> = _enteredPin.asStateFlow()

    private val _pinErrorMessage = MutableStateFlow<String?>(null)
    val pinErrorMessage: StateFlow<String?> = _pinErrorMessage.asStateFlow()

    private val _pinShakeTrigger = MutableStateFlow(0)
    val pinShakeTrigger: StateFlow<Int> = _pinShakeTrigger.asStateFlow()

    private val _failedPinAttempts = MutableStateFlow(0)
    val failedPinAttempts: StateFlow<Int> = _failedPinAttempts.asStateFlow()

    private val _pinCooldownSeconds = MutableStateFlow(0)
    val pinCooldownSeconds: StateFlow<Int> = _pinCooldownSeconds.asStateFlow()

    private var pinCooldownJob: Job? = null
    private var pinResetEntryJob: Job? = null

    init {
        val database = UsDatabase.getInstance(application)
        val prefs = ReunionPreferences(application)
        repository = UsRepository(application, database.usDao(), prefs, viewModelScope)
        restorePinLockState()
        viewModelScope.launch {
            repository.ensureSeeded()
        }
        viewModelScope.launch {
            OngoingCallService.endCallRequests.collect {
                declineOrEndCall()
            }
        }
        viewModelScope.launch {
            var lastObservedCallId: String? = null
            repository.callSessionState.collect { session ->
                val normalizedId = session.callId.ifBlank { null }
                if (session.status == CallSessionState.STATUS_ENDED ||
                    session.status == CallSessionState.STATUS_IDLE
                ) {
                    _isCallMinimized.value = false
                    if (session.status == CallSessionState.STATUS_ENDED) {
                        _localOutgoingCallId.value = null
                    }
                    OngoingCallService.stop(getApplication())
                    if (agoraCallManager.state.value.isInChannel ||
                        agoraCallManager.state.value.elapsedSeconds > 0L
                    ) {
                        agoraCallManager.leaveCall()
                    }
                    lastObservedCallId = normalizedId
                } else if (session.status == CallSessionState.STATUS_RINGING ||
                    session.status == CallSessionState.STATUS_ACTIVE
                ) {
                    if (normalizedId != null && normalizedId != lastObservedCallId) {
                        lastObservedCallId = normalizedId
                        _isCallMinimized.value = false
                    }
                    val isVideo = session.callType == CallSessionState.CALL_TYPE_VIDEO
                    val peerName = if (activeSender.value == session.caller) {
                        session.callee.ifBlank { "Partner" }
                    } else {
                        session.caller.ifBlank { "Partner" }
                    }
                    val statusLabel = when {
                        session.status == CallSessionState.STATUS_RINGING -> "Ringing..."
                        isVideo -> "Ongoing video call • Tap to return"
                        else -> "Ongoing voice call • Tap to return"
                    }
                    OngoingCallService.startOrUpdate(
                        context = getApplication(),
                        peerName = peerName,
                        isVideo = isVideo,
                        statusLabel = statusLabel
                    )
                }
            }
        }
    }

    companion object {
        private const val CORRECT_PIN = "0112"
        const val WRONG_PIN_MESSAGE = "woi gai ushasahao ss"
        const val MAX_PIN_ATTEMPTS = 3
        const val PIN_COOLDOWN_SECONDS = 40
        internal var epochClock: () -> Long = { System.currentTimeMillis() }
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
                storyMilestoneId = null,
                isLiked = p.isLiked,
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
                storyMilestoneId = m.id,
                isLiked = m.isLiked,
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

    val appThemeId: StateFlow<String> = repository.appThemeId.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = UsAppThemes.MidnightViolet.id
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

    // Audio & video states
    val voicePlaybackState: StateFlow<VoicePlaybackState> = storyAudioPlayer.state
    val isRecordingVoice: StateFlow<Boolean> = voiceRecorder.isRecording
    val recordingElapsedMs: StateFlow<Long> = voiceRecorder.elapsedMs
    val autoCompletedVoiceNote: StateFlow<RecordedVoiceNote?> = voiceRecorder.autoCompletedNote
    val isSlideshowMusicPlaying: StateFlow<Boolean> = slideshowMusicPlayer.isPlaying
    private val _isCompressingVideo = MutableStateFlow(false)
    val isCompressingVideo: StateFlow<Boolean> = _isCompressingVideo.asStateFlow()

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
    private fun restorePinLockState() {
        val savedAttempts = pinLockPrefs.getFailedAttempts()
        val savedEndMillis = pinLockPrefs.getCooldownEndMillis()
        val now = epochClock()
        when {
            savedEndMillis > now -> {
                _failedPinAttempts.value = savedAttempts.coerceAtLeast(MAX_PIN_ATTEMPTS)
                startPinCooldown(savedEndMillis)
            }
            savedEndMillis > 0L -> {
                clearPinLockoutState()
            }
            savedAttempts > 0 -> {
                _failedPinAttempts.value = savedAttempts.coerceAtMost(MAX_PIN_ATTEMPTS - 1)
            }
        }
    }

    fun onPinDigit(digit: String) {
        if (_isUnlocked.value || _pinCooldownSeconds.value > 0) return
        if (digit.length != 1 || !digit[0].isDigit()) return

        val activeEntry = if (_pinErrorMessage.value != null && _enteredPin.value.length >= 4) {
            pinResetEntryJob?.cancel()
            ""
        } else {
            _enteredPin.value
        }
        if (activeEntry.length >= 4) return

        pinResetEntryJob?.cancel()
        _pinErrorMessage.value = null
        val updated = activeEntry + digit
        _enteredPin.value = updated

        if (updated.length == 4) {
            if (updated == CORRECT_PIN) {
                clearPinLockoutState(keepEnteredPin = true)
                viewModelScope.launch {
                    delay(140L)
                    _isUnlocked.value = true
                    checkForAppUpdateOnUnlock()
                }
            } else {
                val nextAttempts = _failedPinAttempts.value + 1
                _failedPinAttempts.value = nextAttempts
                _pinShakeTrigger.value += 1
                _pinErrorMessage.value = WRONG_PIN_MESSAGE
                if (nextAttempts >= MAX_PIN_ATTEMPTS) {
                    pinResetEntryJob?.cancel()
                    _enteredPin.value = ""
                    val cooldownEndMillis = epochClock() + PIN_COOLDOWN_SECONDS * 1000L
                    pinLockPrefs.saveLockoutState(nextAttempts, cooldownEndMillis)
                    startPinCooldown(cooldownEndMillis)
                } else {
                    pinLockPrefs.saveFailedAttempts(nextAttempts)
                    pinResetEntryJob = viewModelScope.launch {
                        delay(550L)
                        _enteredPin.value = ""
                    }
                }
            }
        }
    }

    fun onPinBackspace() {
        if (_isUnlocked.value || _pinCooldownSeconds.value > 0) return
        pinResetEntryJob?.cancel()
        _pinErrorMessage.value = null
        if (_enteredPin.value.isNotEmpty()) {
            _enteredPin.value = _enteredPin.value.dropLast(1)
        }
    }

    private fun startPinCooldown(cooldownEndMillis: Long) {
        pinCooldownJob?.cancel()
        val initialRemainingMs = (cooldownEndMillis - epochClock()).coerceAtLeast(0L)
        if (initialRemainingMs <= 0L) {
            clearPinLockoutState()
            return
        }
        _pinCooldownSeconds.value = ((initialRemainingMs + 999L) / 1000L).toInt().coerceAtLeast(1)
        _pinErrorMessage.value = WRONG_PIN_MESSAGE
        pinCooldownJob = viewModelScope.launch {
            while (true) {
                val remainingMs = cooldownEndMillis - epochClock()
                if (remainingMs <= 0L) break
                val stepDelay = ((remainingMs - 1L) % 1000L) + 1L
                delay(stepDelay)
                val updatedRemainingMs = (cooldownEndMillis - epochClock()).coerceAtLeast(0L)
                if (updatedRemainingMs <= 0L) break
                _pinCooldownSeconds.value = ((updatedRemainingMs + 999L) / 1000L).toInt()
            }
            clearPinLockoutState()
        }
    }

    private fun clearPinLockoutState(keepEnteredPin: Boolean = false) {
        pinCooldownJob?.cancel()
        _failedPinAttempts.value = 0
        _pinCooldownSeconds.value = 0
        _pinErrorMessage.value = null
        if (!keepEnteredPin) {
            _enteredPin.value = ""
        }
        pinLockPrefs.clear()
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

    fun addEnvelope(
        title: String,
        content: String,
        unlockAtMillis: Long?,
        voiceNotePath: String? = null,
        voiceDurationMs: Long = 0L
    ) {
        viewModelScope.launch {
            repository.addEnvelope(title, content, unlockAtMillis, voiceNotePath, voiceDurationMs)
        }
    }

    fun updateEnvelope(envelope: EnvelopeEntity) {
        viewModelScope.launch {
            repository.updateEnvelope(envelope)
        }
    }

    fun toggleEnvelopeLike(id: Int) {
        viewModelScope.launch {
            repository.toggleEnvelopeLike(id)
        }
    }

    fun toggleEnvelopeVoicePlayback(envelope: EnvelopeEntity) {
        viewModelScope.launch {
            val resolvedPath = ChatMediaHelper.ensureAudioFilePath(
                context = getApplication(),
                remoteId = envelope.remoteId,
                localMediaPath = envelope.voiceNotePath,
                mediaData = envelope.voiceData,
                cachePrefix = "env_audio_"
            )
            if (!resolvedPath.isNullOrBlank()) {
                storyAudioPlayer.togglePlayPause(resolvedPath, envelope.voiceDurationMs)
            }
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

    fun toggleMilestoneLike(id: Int) {
        viewModelScope.launch {
            repository.toggleMilestoneLike(id)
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

    fun toggleAlbumSlideLike(slide: LoveAlbumSlide) {
        viewModelScope.launch {
            when {
                slide.albumPhotoId != null -> repository.toggleAlbumPhotoLike(slide.albumPhotoId)
                slide.storyMilestoneId != null -> repository.toggleMilestoneLike(slide.storyMilestoneId)
            }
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

    fun selectAppTheme(themeId: String) {
        viewModelScope.launch {
            repository.selectAppTheme(themeId)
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

    fun sendChatVideo(uri: Uri, caption: String = "") {
        val sender = activeSender.value
        viewModelScope.launch {
            _isCompressingVideo.value = true
            try {
                repository.sendVideoMessage(sender, uri, caption)
            } finally {
                _isCompressingVideo.value = false
            }
        }
    }

    fun toggleChatMessageLike(messageId: Int) {
        val liker = activeSender.value
        viewModelScope.launch {
            repository.toggleChatMessageLike(messageId, liker)
        }
    }

    fun deleteChatMessage(messageId: Int) {
        viewModelScope.launch {
            repository.deleteChatMessage(messageId)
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
        val currentStatus = callSessionState.value.status
        if (currentStatus == CallSessionState.STATUS_ACTIVE ||
            currentStatus == CallSessionState.STATUS_RINGING
        ) {
            _isCallMinimized.value = false
            return
        }
        val caller = activeSender.value
        val callee = if (caller == "Lizz") "Rick" else "Lizz"
        val now = System.currentTimeMillis()
        val callId = "call_${UUID.randomUUID()}"
        _localOutgoingCallId.value = callId
        _isCallMinimized.value = false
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
        _isCallMinimized.value = false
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
        _isCallMinimized.value = false
        agoraCallManager.leaveCall()
        OngoingCallService.stop(getApplication())
        val ended = current.copy(
            status = CallSessionState.STATUS_ENDED,
            updatedAt = System.currentTimeMillis()
        )
        viewModelScope.launch {
            repository.updateCallState(ended)
        }
    }

    fun minimizeCall() {
        val status = callSessionState.value.status
        if (status == CallSessionState.STATUS_RINGING || status == CallSessionState.STATUS_ACTIVE) {
            _isCallMinimized.value = true
        }
    }

    fun expandCall() {
        _isCallMinimized.value = false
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

    // In-App GitHub Releases Self-Updater
    fun checkForAppUpdateOnUnlock(force: Boolean = false) {
        if (hasCheckedUpdateThisSession && !force) return
        hasCheckedUpdateThisSession = true
        viewModelScope.launch {
            val update = appUpdateManager.checkForLatestUpdate() ?: return@launch
            if (_appUpdateState.value is AppUpdateUiState.Hidden) {
                _appUpdateState.value = AppUpdateUiState.Available(update)
            }
        }
    }

    fun onUpdateNowClicked() {
        val release = when (val current = _appUpdateState.value) {
            is AppUpdateUiState.Available -> current.release
            is AppUpdateUiState.NeedsInstallPermission -> current.release
            is AppUpdateUiState.Error -> current.release
            else -> return
        }
        if (!appUpdateManager.canInstallPackages()) {
            _appUpdateState.value = AppUpdateUiState.NeedsInstallPermission(release)
            _requestUnknownSourcesSettings.value = true
            return
        }
        startUpdateDownload(release)
    }

    fun onUnknownSourcesSettingsLaunched() {
        _requestUnknownSourcesSettings.value = false
    }

    fun onUnknownSourcesSettingsReturned() {
        val current = _appUpdateState.value as? AppUpdateUiState.NeedsInstallPermission ?: return
        if (appUpdateManager.canInstallPackages()) {
            startUpdateDownload(current.release)
        }
    }

    fun consumePendingUpdateInstallIntent() {
        _pendingUpdateInstallIntent.value = null
    }

    fun dismissUpdateDialog() {
        updateDownloadJob?.cancel()
        updateDownloadJob = null
        _appUpdateState.value = AppUpdateUiState.Hidden
    }

    private fun startUpdateDownload(release: GitHubReleaseUpdate) {
        updateDownloadJob?.cancel()
        _appUpdateState.value = AppUpdateUiState.Downloading(
            release = release,
            progress = null,
            downloadedBytes = 0L,
            totalBytes = release.apkSizeBytes
        )
        updateDownloadJob = viewModelScope.launch {
            val result = appUpdateManager.downloadApk(
                apkDownloadUrl = release.apkDownloadUrl,
                expectedSizeBytes = release.apkSizeBytes
            ) { downloaded, total ->
                val pct = if (total > 0L) {
                    (downloaded.toFloat() / total.toFloat()).coerceIn(0f, 1f)
                } else {
                    null
                }
                _appUpdateState.value = AppUpdateUiState.Downloading(
                    release = release,
                    progress = pct,
                    downloadedBytes = downloaded,
                    totalBytes = total
                )
            }
            result.onSuccess { apkFile ->
                _appUpdateState.value = AppUpdateUiState.Hidden
                _pendingUpdateInstallIntent.value = appUpdateManager.createInstallApkIntent(apkFile)
            }.onFailure { ex ->
                if (ex is CancellationException) throw ex
                _appUpdateState.value = AppUpdateUiState.Error(
                    release = release,
                    message = ex.localizedMessage ?: "Download failed. Please try again."
                )
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        pinCooldownJob?.cancel()
        pinResetEntryJob?.cancel()
        updateDownloadJob?.cancel()
        OngoingCallService.stop(getApplication())
        repository.stopSync()
        storyAudioPlayer.stop()
        slideshowMusicPlayer.stop()
        voiceRecorder.cancelRecording()
        agoraCallManager.destroy()
    }
}
