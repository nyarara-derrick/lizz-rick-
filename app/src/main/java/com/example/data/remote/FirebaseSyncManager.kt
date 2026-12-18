package com.example.data.remote

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.Uri
import android.util.Log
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
import com.example.media.ChatMediaHelper
import com.example.ui.TimeUtils
import com.google.android.gms.tasks.Task
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.PersistentCacheSettings
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.firestore
import com.google.firebase.firestore.firestoreSettings
import java.util.Date
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.URL
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

enum class SyncStatusKind {
    SYNCED,
    SYNCING,
    OFFLINE,
    NOTICE
}

data class SyncStatusUi(
    val kind: SyncStatusKind = SyncStatusKind.OFFLINE,
    val label: String = "Offline",
    val detail: String = "Saved locally on device",
    val storageFallbackActive: Boolean = false,
    val pendingCount: Int = 0
)

enum class OperationType(val value: String) {
    CREATE("create"),
    UPDATE("update"),
    DELETE("delete"),
    LIST("list"),
    GET("get"),
    WRITE("write")
}

class FirebaseSyncManager(
    private val context: Context,
    private val dao: UsDao,
    private val preferences: ReunionPreferences,
    private val scope: CoroutineScope
) {
    companion object {
        private const val TAG = "FirebaseSync"
        const val COUPLE_ID = "rick_lizz_2026_12_01"
        private const val COLLECTION_COUPLES = "couples"
        private const val SUB_LOVE_NOTES = "love_notes"
        private const val SUB_ENVELOPES = "envelopes"
        private const val SUB_MILESTONES = "milestones"
        private const val SUB_COUNTDOWNS = "countdowns"
        private const val SUB_ALBUM_PHOTOS = "album_photos"
        private const val SUB_MESSAGES = "messages"
        private const val SUB_CALLS = "calls"
        private const val DOC_ACTIVE_CALL = "active_call"
        private const val SUB_TRUTH_OR_DARE = "truth_or_dare"
        private const val DOC_TOD_ACTIVE_STATE = "active_state"
    }

    private val firestore: FirebaseFirestore? by lazy {
        if ("robolectric".equals(android.os.Build.FINGERPRINT, ignoreCase = true)) {
            return@lazy null
        }
        runCatching {
            if (FirebaseApp.getApps(context).isEmpty()) {
                FirebaseApp.initializeApp(context)
            }
            Firebase.firestore.apply {
                firestoreSettings = firestoreSettings {
                    setLocalCacheSettings(
                        PersistentCacheSettings.newBuilder()
                            .setSizeBytes(100L * 1024L * 1024L)
                            .build()
                    )
                }
            }
        }.onFailure { ex ->
            Log.e(TAG, "Firestore init failed", ex)
            val msg = "Firestore init failed: ${ex.localizedMessage ?: ex.javaClass.simpleName}"
            _listenerNotice.value = msg
            _syncErrorBanner.value = msg
        }.getOrNull()
    }

    private val pushMutex = Mutex()
    private val registrations = mutableListOf<ListenerRegistration>()
    private var started = false
    @Volatile
    private var latestRemoteActiveCountdownId: String? = null

    private val _isNetworkOnline = MutableStateFlow(checkCurrentlyOnline())
    private val _isUploadingOrPushing = MutableStateFlow(false)
    private val _storageFallbackActive = MutableStateFlow(false)
    private val _listenerNotice = MutableStateFlow<String?>(null)
    private val _syncErrorBanner = MutableStateFlow<String?>(null)
    val syncErrorBanner: StateFlow<String?> = _syncErrorBanner.asStateFlow()

    private val _syncStatus = MutableStateFlow(SyncStatusUi())
    val syncStatus: StateFlow<SyncStatusUi> = _syncStatus.asStateFlow()

    private val _callSessionState = MutableStateFlow(CallSessionState())
    val callSessionState: StateFlow<CallSessionState> = _callSessionState.asStateFlow()

    private val _truthOrDareActiveState = MutableStateFlow(TruthOrDareActiveState())
    val truthOrDareActiveState: StateFlow<TruthOrDareActiveState> = _truthOrDareActiveState.asStateFlow()

    @Volatile
    private var hasAttemptedCloudTodSeed = false

    private val _chatMediaError = MutableStateFlow<String?>(null)
    val chatMediaError: StateFlow<String?> = _chatMediaError.asStateFlow()

    private val connectivityManager: ConnectivityManager? =
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager

    private val networkCallback = object : ConnectivityManager.NetworkCallback() {
        override fun onAvailable(network: Network) {
            _isNetworkOnline.value = true
            _listenerNotice.value = null
            scope.launch { pushPendingChanges() }
        }

        override fun onLost(network: Network) {
            _isNetworkOnline.value = checkCurrentlyOnline()
        }

        override fun onCapabilitiesChanged(network: Network, capabilities: NetworkCapabilities) {
            val validated = capabilities.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            _isNetworkOnline.value = validated
            if (validated) {
                scope.launch { pushPendingChanges() }
            }
        }
    }

    fun startSync() {
        if (started) return
        started = true

        runCatching {
            val request = NetworkRequest.Builder()
                .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                .build()
            connectivityManager?.registerNetworkCallback(request, networkCallback)
        }

        scope.launch {
            combine(
                _isNetworkOnline,
                _isUploadingOrPushing,
                _storageFallbackActive,
                _listenerNotice,
                dao.observePendingSyncCount()
            ) { online, pushing, storageFallback, notice, pending ->
                buildStatusUi(online, pushing, storageFallback, notice, pending)
            }.collect { ui ->
                _syncStatus.value = ui
            }
        }

        attachListeners()
        scope.launch {
            pushPendingChanges()
        }
    }

    fun stopSync() {
        registrations.forEach { runCatching { it.remove() } }
        registrations.clear()
        runCatching { connectivityManager?.unregisterNetworkCallback(networkCallback) }
        started = false
    }

    private fun buildStatusUi(
        online: Boolean,
        pushing: Boolean,
        storageFallback: Boolean,
        notice: String?,
        pending: Int
    ): SyncStatusUi {
        return when {
            !online -> SyncStatusUi(
                kind = SyncStatusKind.OFFLINE,
                label = if (pending > 0) "Offline ($pending)" else "Offline",
                detail = if (pending > 0) {
                    "$pending change(s) queued — will sync automatically when back online"
                } else {
                    "Offline-first cache active on device"
                },
                storageFallbackActive = storageFallback,
                pendingCount = pending
            )
            pushing -> SyncStatusUi(
                kind = SyncStatusKind.SYNCING,
                label = "Syncing...",
                detail = "Syncing memories between Rick & Lizz",
                storageFallbackActive = storageFallback,
                pendingCount = pending
            )
            notice != null -> SyncStatusUi(
                kind = SyncStatusKind.NOTICE,
                label = "Offline",
                detail = notice,
                storageFallbackActive = storageFallback,
                pendingCount = pending
            )
            else -> SyncStatusUi(
                kind = SyncStatusKind.SYNCED,
                label = "Synced",
                detail = if (storageFallback) {
                    "Firestore synced (Spark-tier inline media fallback active)"
                } else {
                    "Live sync active for couples/$COUPLE_ID"
                },
                storageFallbackActive = storageFallback,
                pendingCount = pending
            )
        }
    }

    private fun attachListeners() {
        val db = firestore ?: return
        val coupleDoc = db.collection(COLLECTION_COUPLES).document(COUPLE_ID)

        // 1. Couple metadata (active countdown + jar reset epoch)
        registrations += coupleDoc.addSnapshotListener { snapshot, error ->
            if (error != null) {
                handleSyncListenerError(error, OperationType.GET, coupleDoc.path)
                return@addSnapshotListener
            }
            if (snapshot != null && snapshot.exists()) {
                scope.launch(Dispatchers.IO) {
                    mergeCoupleMetadata(snapshot)
                }
            }
        }

        // 2. Love Notes
        val notesCol = coupleDoc.collection(SUB_LOVE_NOTES)
        registrations += notesCol.addSnapshotListener { snapshot, error ->
            if (error != null) {
                handleSyncListenerError(error, OperationType.LIST, notesCol.path)
                return@addSnapshotListener
            }
            if (snapshot != null) {
                _listenerNotice.value = null
                val docs = snapshot.documents
                scope.launch(Dispatchers.IO) {
                    mergeLoveNotes(docs)
                }
            }
        }

        // 3. Envelopes
        val envCol = coupleDoc.collection(SUB_ENVELOPES)
        registrations += envCol.addSnapshotListener { snapshot, error ->
            if (error != null) {
                handleSyncListenerError(error, OperationType.LIST, envCol.path)
                return@addSnapshotListener
            }
            if (snapshot != null) {
                _listenerNotice.value = null
                val docs = snapshot.documents
                scope.launch(Dispatchers.IO) {
                    mergeEnvelopes(docs)
                }
            }
        }

        // 4. Story Milestones
        val milestonesCol = coupleDoc.collection(SUB_MILESTONES)
        registrations += milestonesCol.addSnapshotListener { snapshot, error ->
            if (error != null) {
                handleSyncListenerError(error, OperationType.LIST, milestonesCol.path)
                return@addSnapshotListener
            }
            if (snapshot != null) {
                _listenerNotice.value = null
                val docs = snapshot.documents
                scope.launch(Dispatchers.IO) {
                    mergeMilestones(docs)
                }
            }
        }

        // 5. Countdowns
        val countdownsCol = coupleDoc.collection(SUB_COUNTDOWNS)
        registrations += countdownsCol.addSnapshotListener { snapshot, error ->
            if (error != null) {
                handleSyncListenerError(error, OperationType.LIST, countdownsCol.path)
                return@addSnapshotListener
            }
            if (snapshot != null) {
                _listenerNotice.value = null
                val docs = snapshot.documents
                scope.launch(Dispatchers.IO) {
                    mergeCountdowns(docs)
                }
            }
        }

        // 6. Love Album Photos
        val albumCol = coupleDoc.collection(SUB_ALBUM_PHOTOS)
        registrations += albumCol.addSnapshotListener { snapshot, error ->
            if (error != null) {
                handleSyncListenerError(error, OperationType.LIST, albumCol.path)
                return@addSnapshotListener
            }
            if (snapshot != null) {
                _listenerNotice.value = null
                val docs = snapshot.documents
                scope.launch(Dispatchers.IO) {
                    mergeAlbumPhotos(docs)
                }
            }
        }

        // 7. Private Couple DMs ordered by timestamp
        val messagesCol = coupleDoc.collection(SUB_MESSAGES)
            .orderBy("timestamp", Query.Direction.ASCENDING)
        registrations += messagesCol.addSnapshotListener { snapshot, error ->
            if (error != null) {
                handleSyncListenerError(error, OperationType.LIST, "${coupleDoc.path}/$SUB_MESSAGES")
                return@addSnapshotListener
            }
            if (snapshot != null) {
                _listenerNotice.value = null
                val docs = snapshot.documents
                scope.launch(Dispatchers.IO) {
                    mergeChatMessages(docs)
                }
            }
        }

        // 8. Active Audio/Video Call Signaling Doc
        val callDoc = coupleDoc.collection(SUB_CALLS).document(DOC_ACTIVE_CALL)
        registrations += callDoc.addSnapshotListener { snapshot, error ->
            if (error != null) {
                handleSyncListenerError(error, OperationType.GET, callDoc.path)
                return@addSnapshotListener
            }
            if (snapshot != null && snapshot.exists()) {
                val parsed = CallSessionState(
                    callId = snapshot.safeString("callId") ?: "",
                    channelName = snapshot.safeString("channelName")
                        ?.takeIf { it.isNotBlank() }
                        ?: CallSessionState.DEFAULT_CHANNEL_NAME,
                    caller = snapshot.safeString("caller") ?: "Rick",
                    callee = snapshot.safeString("callee") ?: "Lizz",
                    callType = snapshot.safeString("callType") ?: CallSessionState.CALL_TYPE_AUDIO,
                    status = snapshot.safeString("status") ?: CallSessionState.STATUS_IDLE,
                    startedAt = snapshot.safeLong("startedAt") ?: 0L,
                    updatedAt = snapshot.safeLong("updatedAt") ?: 0L
                )
                val isStaleRinging = parsed.status == CallSessionState.STATUS_RINGING &&
                    parsed.updatedAt > 0L &&
                    (System.currentTimeMillis() - parsed.updatedAt) > 10L * 60L * 1000L
                _callSessionState.value = if (isStaleRinging) CallSessionState() else parsed
            } else {
                _callSessionState.value = CallSessionState()
            }
        }

        // 9. Truth or Dare Prompts & Shared Active Card State
        val todCol = coupleDoc.collection(SUB_TRUTH_OR_DARE)
        registrations += todCol.addSnapshotListener { snapshot, error ->
            if (error != null) {
                handleSyncListenerError(error, OperationType.LIST, todCol.path)
                return@addSnapshotListener
            }
            if (snapshot != null) {
                _listenerNotice.value = null
                val docs = snapshot.documents
                val isFromCache = snapshot.metadata.isFromCache
                scope.launch(Dispatchers.IO) {
                    mergeTruthOrDareSnapshot(docs, isFromCache)
                }
            }
        }
    }

    private fun handleSyncListenerError(
        error: Exception,
        op: OperationType,
        path: String
    ) {
        handleFirestoreError(error, op, path)
    }

    private suspend fun mergeCoupleMetadata(doc: DocumentSnapshot) {
        val activeCountdownId = doc.safeString("activeCountdownRemoteId")
        if (!activeCountdownId.isNullOrBlank()) {
            latestRemoteActiveCountdownId = activeCountdownId
            val localMatch = dao.getCountdownByRemoteId(activeCountdownId)
            if (localMatch != null && !localMatch.isSelected && !localMatch.pendingSync) {
                dao.selectCountdownByRemoteId(activeCountdownId)
            }
        }

        val remoteResetAt = doc.safeLong("jarResetAt") ?: 0L
        val lastResetAt = preferences.getLastJarResetAtSync()
        if (remoteResetAt > lastResetAt) {
            dao.resetAllLoveNotesOpened(remoteResetAt)
            preferences.updateLastJarResetAt(remoteResetAt)
        }

        val remoteThemeId = doc.safeString("chatThemeId")
        if (!remoteThemeId.isNullOrBlank()) {
            preferences.updateChatThemeId(remoteThemeId)
        }
    }

    private suspend fun mergeLoveNotes(docs: List<DocumentSnapshot>) {
        val lastResetAt = preferences.getLastJarResetAtSync()
        docs.forEach { doc ->
            runCatching {
                val remoteId = doc.id
                val text = doc.safeString("text") ?: return@runCatching
                val noteNumber = (doc.safeLong("noteNumber") ?: 1L).toInt()
                val remoteOpened = doc.safeBoolean("hasBeenOpened") ?: false
                val remoteFav = doc.safeBoolean("isFavorite") ?: false
                val remoteDefault = doc.safeBoolean("isDefault") ?: false
                val createdAt = doc.safeLong("createdAt") ?: System.currentTimeMillis()
                val updatedAt = doc.safeLong("updatedAt") ?: createdAt

                val existing = dao.getLoveNoteByRemoteId(remoteId)
                if (existing == null) {
                    dao.insertLoveNote(
                        LoveNoteEntity(
                            remoteId = remoteId,
                            noteNumber = noteNumber,
                            text = text,
                            hasBeenOpened = if (updatedAt < lastResetAt) false else remoteOpened,
                            isFavorite = remoteFav,
                            isDefault = remoteDefault,
                            createdAt = createdAt,
                            updatedAt = updatedAt,
                            pendingSync = false
                        )
                    )
                } else if (!existing.pendingSync || updatedAt >= existing.updatedAt) {
                    val effectiveOpened = if (updatedAt < lastResetAt) existing.hasBeenOpened else remoteOpened
                    if (
                        existing.text != text ||
                        existing.hasBeenOpened != effectiveOpened ||
                        existing.isFavorite != remoteFav ||
                        existing.noteNumber != noteNumber
                    ) {
                        dao.insertLoveNote(
                            existing.copy(
                                noteNumber = noteNumber,
                                text = text,
                                hasBeenOpened = effectiveOpened,
                                isFavorite = remoteFav,
                                updatedAt = updatedAt,
                                pendingSync = false
                            )
                        )
                    }
                }
            }.onFailure { ex ->
                Log.w(TAG, "Skipping malformed love_note doc ${doc.id}", ex)
            }
        }
    }

    private suspend fun mergeEnvelopes(docs: List<DocumentSnapshot>) {
        docs.forEach { doc ->
            runCatching {
                val remoteId = doc.id
                val content = doc.safeString("content", "body", "message", "text") ?: ""
                val voiceBase64 = doc.safeString("voiceBase64", "voiceData", "inlineAudioBase64", "audioBase64")
                val voiceDurationMs = doc.safeLong("voiceDurationMs") ?: 0L
                val isLiked = doc.safeBoolean("isLiked") ?: false
                val title = doc.safeString("title", "name", "subject")
                    ?: if (content.isNotBlank() || !voiceBase64.isNullOrBlank()) "Love Letter" else return@runCatching
                val unlockAtMillis = doc.safeLong("unlockAtMillis")
                val isOpened = doc.safeBoolean("isOpened") ?: false
                val isDefault = doc.safeBoolean("isDefault") ?: false
                val isDeleted = doc.safeBoolean("isDeleted") ?: false
                val createdAt = doc.safeLong("createdAt") ?: System.currentTimeMillis()
                val updatedAt = doc.safeLong("updatedAt") ?: createdAt
                val existing = dao.getEnvelopeByRemoteId(remoteId)
                val openedAt = doc.safeLong("openedAt")
                    ?: existing?.openedAt
                    ?: if (isOpened) updatedAt else null

                if (existing != null && existing.pendingSync && existing.updatedAt > updatedAt) {
                    return@runCatching
                }

                val resolvedVoicePath = if (!voiceBase64.isNullOrBlank()) {
                    val existingValid = existing?.voiceNotePath
                        ?.takeIf { existing.voiceData == voiceBase64 && localFileExists(it) }
                    existingValid ?: resolveRemoteMediaToLocalCache(
                        remoteUrl = null,
                        inlineBase64 = voiceBase64,
                        cacheKey = "env_voice_$remoteId",
                        extension = ".m4a",
                        asFileUri = false
                    )
                } else {
                    null
                }

                if (existing == null) {
                    if (!isDeleted) {
                        dao.insertEnvelope(
                            EnvelopeEntity(
                                remoteId = remoteId,
                                title = title,
                                content = content,
                                unlockAtMillis = unlockAtMillis,
                                isOpened = isOpened,
                                openedAt = openedAt,
                                voiceNotePath = resolvedVoicePath,
                                voiceData = voiceBase64,
                                voiceDurationMs = voiceDurationMs,
                                isLiked = isLiked,
                                isDefault = isDefault,
                                createdAt = createdAt,
                                updatedAt = updatedAt,
                                isDeleted = false,
                                pendingSync = false
                            )
                        )
                    }
                } else if (!existing.pendingSync || updatedAt >= existing.updatedAt) {
                    dao.insertEnvelope(
                        existing.copy(
                            title = title,
                            content = content,
                            unlockAtMillis = unlockAtMillis,
                            isOpened = isOpened,
                            openedAt = openedAt,
                            voiceNotePath = resolvedVoicePath,
                            voiceData = voiceBase64,
                            voiceDurationMs = voiceDurationMs,
                            isLiked = isLiked,
                            isDeleted = isDeleted,
                            updatedAt = updatedAt,
                            pendingSync = false
                        )
                    )
                }
            }.onFailure { ex ->
                Log.w(TAG, "Skipping malformed envelope doc ${doc.id}", ex)
            }
        }
    }

    private suspend fun mergeMilestones(docs: List<DocumentSnapshot>) {
        docs.forEach { doc ->
            runCatching {
                val remoteId = doc.id
                val title = doc.safeString("title", "name") ?: return@runCatching
                val dateLabel = doc.safeString("dateLabel", "date") ?: "A Special Day"
                val storyNote = doc.safeString("storyNote", "note", "description", "text") ?: ""
                val category = doc.safeString("category") ?: "Major Milestone"
                val addedBy = doc.safeString("addedBy") ?: "Rick"
                val remoteImageUrl = doc.safeString("remoteImageUrl", "imageUrl")
                val remoteVoiceUrl = doc.safeString("remoteVoiceUrl", "voiceUrl", "audioUrl")
                val inlinePhotoBase64 = doc.safeString(
                    "inlinePhotoBase64",
                    "mediaBase64",
                    "photoBase64",
                    "imageBase64"
                )
                val inlineAudioBase64 = doc.safeString(
                    "inlineAudioBase64",
                    "audioBase64",
                    "voiceBase64"
                )
                val voiceDurationMs = doc.safeLong("voiceDurationMs") ?: 0L
                val isLiked = doc.safeBoolean("isLiked") ?: false
                val isDefault = doc.safeBoolean("isDefault") ?: false
                val isDeleted = doc.safeBoolean("isDeleted") ?: false
                val createdAt = doc.safeLong("createdAt") ?: System.currentTimeMillis()
                val updatedAt = doc.safeLong("updatedAt") ?: createdAt
                val milestoneDateMillis = doc.safeLong("milestoneDateMillis", "dateMillis")
                    ?: SeedData.seedMilestoneDateMillis(remoteId)
                    ?: TimeUtils.parseDateMillis(dateLabel)
                    ?: createdAt

                val existing = dao.getMilestoneByRemoteId(remoteId)
                if (existing != null && existing.pendingSync && existing.updatedAt > updatedAt) {
                    return@runCatching
                }

                if (isDeleted) {
                    if (existing != null) {
                        dao.insertMilestone(
                            existing.copy(
                                isDeleted = true,
                                updatedAt = updatedAt,
                                pendingSync = false
                            )
                        )
                    }
                    return@runCatching
                }

                val existingImageValid = existing?.imageUri?.takeIf { localFileExists(it) }
                val resolvedLocalImage = existingImageValid ?: resolveRemoteMediaToLocalCache(
                    remoteUrl = remoteImageUrl,
                    inlineBase64 = inlinePhotoBase64,
                    cacheKey = "story_img_$remoteId",
                    extension = ".jpg",
                    asFileUri = true
                ) ?: remoteImageUrl

                val existingVoiceValid = existing?.voiceNotePath?.takeIf { localFileExists(it) }
                val resolvedLocalVoice = existingVoiceValid ?: resolveRemoteMediaToLocalCache(
                    remoteUrl = remoteVoiceUrl,
                    inlineBase64 = inlineAudioBase64,
                    cacheKey = "story_voice_$remoteId",
                    extension = ".m4a",
                    asFileUri = false
                ) ?: remoteVoiceUrl

                val merged = (existing ?: StoryMilestoneEntity(
                    remoteId = remoteId,
                    title = title,
                    dateLabel = dateLabel,
                    storyNote = storyNote
                )).copy(
                    title = title,
                    dateLabel = dateLabel,
                    storyNote = storyNote,
                    category = category,
                    addedBy = addedBy,
                    imageUri = resolvedLocalImage,
                    remoteImageUrl = remoteImageUrl ?: existing?.remoteImageUrl,
                    voiceNotePath = resolvedLocalVoice,
                    remoteVoiceUrl = remoteVoiceUrl ?: existing?.remoteVoiceUrl,
                    voiceDurationMs = voiceDurationMs,
                    isLiked = isLiked,
                    isDefault = isDefault,
                    milestoneDateMillis = milestoneDateMillis,
                    createdAt = createdAt,
                    updatedAt = updatedAt,
                    isDeleted = false,
                    pendingSync = false
                )
                dao.insertMilestone(merged)
            }.onFailure { ex ->
                Log.w(TAG, "Skipping malformed milestone doc ${doc.id}", ex)
            }
        }
    }

    private suspend fun mergeCountdowns(docs: List<DocumentSnapshot>) {
        var cloudSelectedRemoteId: String? = null
        docs.forEach { doc ->
            runCatching {
                val remoteId = doc.id
                val title = doc.safeString("title") ?: return@runCatching
                val targetMillis = doc.safeLong("targetMillis") ?: return@runCatching
                val isSelected = doc.safeBoolean("isSelected") ?: false
                val isDefault = doc.safeBoolean("isDefault") ?: false
                val isDeleted = doc.safeBoolean("isDeleted") ?: false
                val createdAt = doc.safeLong("createdAt") ?: System.currentTimeMillis()
                val updatedAt = doc.safeLong("updatedAt") ?: createdAt

                if (isSelected && !isDeleted) {
                    cloudSelectedRemoteId = remoteId
                }

                val existing = dao.getCountdownByRemoteId(remoteId)
                if (existing == null) {
                    if (!isDeleted) {
                        dao.insertCountdown(
                            CountdownEntity(
                                remoteId = remoteId,
                                title = title,
                                targetMillis = targetMillis,
                                isSelected = isSelected,
                                isDefault = isDefault,
                                createdAt = createdAt,
                                updatedAt = updatedAt,
                                isDeleted = false,
                                pendingSync = false
                            )
                        )
                    }
                } else if (!existing.pendingSync || updatedAt >= existing.updatedAt) {
                    dao.insertCountdown(
                        existing.copy(
                            title = title,
                            targetMillis = targetMillis,
                            isSelected = isSelected,
                            isDeleted = isDeleted,
                            updatedAt = updatedAt,
                            pendingSync = false
                        )
                    )
                }
            }.onFailure { ex ->
                Log.w(TAG, "Skipping malformed countdown doc ${doc.id}", ex)
            }
        }

        val targetActiveId = latestRemoteActiveCountdownId ?: cloudSelectedRemoteId
        if (!targetActiveId.isNullOrBlank()) {
            val match = dao.getCountdownByRemoteId(targetActiveId)
            val hasPendingSelection = dao.getPendingCountdowns().any { it.isSelected && !it.isDeleted }
            if (match != null && !match.isDeleted && !hasPendingSelection) {
                dao.selectCountdownByRemoteId(targetActiveId)
            }
        }
    }

    private suspend fun mergeAlbumPhotos(docs: List<DocumentSnapshot>) {
        docs.forEach { doc ->
            runCatching {
                val remoteId = doc.id
                val caption = doc.safeString("caption") ?: ""
                val dateLabel = doc.safeString("dateLabel", "date") ?: ""
                val remoteImageUrl = doc.safeString("remoteImageUrl", "imageUrl")
                val inlinePhotoBase64 = doc.safeString(
                    "inlinePhotoBase64",
                    "mediaBase64",
                    "photoBase64",
                    "imageBase64"
                )
                val isLiked = doc.safeBoolean("isLiked") ?: false
                val isDeleted = doc.safeBoolean("isDeleted") ?: false
                val createdAt = doc.safeLong("createdAt") ?: System.currentTimeMillis()
                val updatedAt = doc.safeLong("updatedAt") ?: createdAt

                val existing = dao.getAlbumPhotoByRemoteId(remoteId)
                if (existing != null && existing.pendingSync && existing.updatedAt > updatedAt) {
                    return@runCatching
                }

                if (isDeleted) {
                    if (existing != null) {
                        dao.insertAlbumPhoto(
                            existing.copy(
                                isDeleted = true,
                                updatedAt = updatedAt,
                                pendingSync = false
                            )
                        )
                    }
                    return@runCatching
                }

                val existingImageValid = existing?.imageUri?.takeIf { localFileExists(it) }
                val resolvedLocalImage = existingImageValid ?: resolveRemoteMediaToLocalCache(
                    remoteUrl = remoteImageUrl,
                    inlineBase64 = inlinePhotoBase64,
                    cacheKey = "album_img_$remoteId",
                    extension = ".jpg",
                    asFileUri = true
                ) ?: remoteImageUrl ?: return@runCatching

                val merged = (existing ?: AlbumPhotoEntity(
                    remoteId = remoteId,
                    imageUri = resolvedLocalImage
                )).copy(
                    imageUri = resolvedLocalImage,
                    remoteImageUrl = remoteImageUrl ?: existing?.remoteImageUrl,
                    caption = caption,
                    dateLabel = dateLabel,
                    isLiked = isLiked,
                    createdAt = createdAt,
                    updatedAt = updatedAt,
                    isDeleted = false,
                    pendingSync = false
                )
                dao.insertAlbumPhoto(merged)
            }.onFailure { ex ->
                Log.w(TAG, "Skipping malformed album doc ${doc.id}", ex)
            }
        }
    }

    private suspend fun mergeChatMessages(docs: List<DocumentSnapshot>) {
        docs.forEach { doc ->
            runCatching {
                val remoteId = doc.id
                val sender = doc.safeString("sender") ?: "Rick"
                val text = doc.safeString("text") ?: ""
                val mediaUrl = doc.safeString("mediaUrl")
                val mediaData = doc.safeString("mediaBase64", "mediaData", "inlineMediaBase64")
                val mediaType = doc.safeString("mediaType") ?: "text"
                val voiceDurationMs = doc.safeLong("voiceDurationMs") ?: 0L
                val isLiked = doc.safeBoolean("isLiked") ?: false
                val likedBy = doc.safeString("likedBy")
                val likedAt = doc.safeLong("likedAt")
                val timestamp = doc.safeLong("timestamp") ?: System.currentTimeMillis()
                val updatedAt = doc.safeLong("updatedAt") ?: likedAt ?: timestamp
                val isDeleted = doc.safeBoolean("isDeleted") ?: false

                val existing = dao.getChatMessageByRemoteId(remoteId)
                if (existing != null && existing.pendingSync && existing.updatedAt >= updatedAt) {
                    return@runCatching
                }

                if (isDeleted) {
                    if (existing != null) {
                        dao.updateChatMessage(
                            existing.copy(
                                isDeleted = true,
                                mediaData = null,
                                updatedAt = updatedAt,
                                pendingSync = false
                            )
                        )
                    }
                    return@runCatching
                }

                val existingLocalValid = existing?.localMediaPath?.takeIf { localFileExists(it) }
                val resolvedLocalMedia = existingLocalValid ?: when (mediaType) {
                    "image" -> resolveRemoteMediaToLocalCache(
                        remoteUrl = mediaUrl,
                        inlineBase64 = mediaData,
                        cacheKey = "chat_img_$remoteId",
                        extension = ".jpg",
                        asFileUri = true
                    )
                    "audio" -> resolveRemoteMediaToLocalCache(
                        remoteUrl = mediaUrl,
                        inlineBase64 = mediaData,
                        cacheKey = "chat_audio_$remoteId",
                        extension = ".m4a",
                        asFileUri = false
                    )
                    "video" -> resolveRemoteMediaToLocalCache(
                        remoteUrl = mediaUrl,
                        inlineBase64 = mediaData,
                        cacheKey = "chat_video_$remoteId",
                        extension = ".mp4",
                        asFileUri = false
                    )
                    else -> null
                }

                val merged = (existing ?: ChatMessageEntity(
                    remoteId = remoteId,
                    sender = sender,
                    text = text
                )).copy(
                    sender = sender,
                    text = text,
                    mediaUrl = mediaUrl ?: existing?.mediaUrl,
                    mediaData = mediaData ?: existing?.mediaData,
                    localMediaPath = resolvedLocalMedia ?: existing?.localMediaPath,
                    mediaType = mediaType,
                    voiceDurationMs = voiceDurationMs,
                    isLiked = isLiked,
                    likedBy = likedBy,
                    likedAt = likedAt,
                    timestamp = timestamp,
                    updatedAt = updatedAt,
                    isDeleted = false,
                    pendingSync = false
                )
                dao.insertChatMessage(merged)
            }.onFailure { ex ->
                Log.w(TAG, "Skipping malformed message doc ${doc.id}", ex)
            }
        }
    }

    suspend fun pushPendingChanges() = withContext(Dispatchers.IO) {
        val db = firestore ?: return@withContext
        if (!_isNetworkOnline.value) return@withContext

        pushMutex.withLock {
            _isUploadingOrPushing.value = true
            try {
                val coupleDoc = db.collection(COLLECTION_COUPLES).document(COUPLE_ID)

                // 1. Push pending Love Notes
                dao.getPendingLoveNotes().forEach { note ->
                    val rId = note.remoteId.ifBlank { "note_${note.id}" }
                    val payload = hashMapOf<String, Any?>(
                        "noteNumber" to note.noteNumber,
                        "text" to note.text,
                        "hasBeenOpened" to note.hasBeenOpened,
                        "isFavorite" to note.isFavorite,
                        "isDefault" to note.isDefault,
                        "createdAt" to note.createdAt,
                        "updatedAt" to note.updatedAt
                    )
                    val path = "${coupleDoc.path}/$SUB_LOVE_NOTES/$rId"
                    try {
                        coupleDoc.collection(SUB_LOVE_NOTES).document(rId)
                            .set(payload, SetOptions.merge())
                            .awaitTask()
                        dao.clearLoveNotePending(note.id)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        handleFirestoreError(e, OperationType.WRITE, path)
                    }
                }

                // 2. Push pending Envelopes
                dao.getPendingEnvelopes().forEach { env ->
                    val rId = env.remoteId.ifBlank { "env_${env.id}" }
                    val path = "${coupleDoc.path}/$SUB_ENVELOPES/$rId"
                    try {
                        var encodedVoiceData = env.voiceData
                        if (!env.isDeleted && !env.voiceNotePath.isNullOrBlank() && encodedVoiceData.isNullOrBlank()) {
                            encodedVoiceData = encodeInlineMedia(env.voiceNotePath, isImage = false)
                        }
                        if (encodedVoiceData != null && encodedVoiceData.length > ChatMediaHelper.MAX_BASE64_CHARS) {
                            _chatMediaError.value =
                                "Envelope voice note Base64 (${encodedVoiceData.length / 1024} KB) exceeds 700 KB limit."
                            encodedVoiceData = null
                        }

                        val payload = hashMapOf<String, Any?>(
                            "title" to env.title,
                            "content" to env.content,
                            "unlockAtMillis" to env.unlockAtMillis,
                            "isOpened" to env.isOpened,
                            "openedAt" to env.openedAt,
                            "voiceBase64" to encodedVoiceData,
                            "voiceDurationMs" to env.voiceDurationMs,
                            "isLiked" to env.isLiked,
                            "isDefault" to env.isDefault,
                            "isDeleted" to env.isDeleted,
                            "createdAt" to env.createdAt,
                            "updatedAt" to env.updatedAt
                        )
                        coupleDoc.collection(SUB_ENVELOPES).document(rId)
                            .set(payload, SetOptions.merge())
                            .awaitTask()
                        dao.updateEnvelope(
                            env.copy(
                                voiceData = encodedVoiceData,
                                pendingSync = false
                            )
                        )
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        handleFirestoreError(e, OperationType.WRITE, path)
                    }
                }

                // 3. Push pending Countdowns
                dao.getPendingCountdowns().forEach { cd ->
                    val rId = cd.remoteId.ifBlank { "countdown_${cd.id}" }
                    val payload = hashMapOf<String, Any?>(
                        "title" to cd.title,
                        "targetMillis" to cd.targetMillis,
                        "isSelected" to cd.isSelected,
                        "isDefault" to cd.isDefault,
                        "isDeleted" to cd.isDeleted,
                        "createdAt" to cd.createdAt,
                        "updatedAt" to cd.updatedAt
                    )
                    val path = "${coupleDoc.path}/$SUB_COUNTDOWNS/$rId"
                    try {
                        coupleDoc.collection(SUB_COUNTDOWNS).document(rId)
                            .set(payload, SetOptions.merge())
                            .awaitTask()
                        if (cd.isSelected && !cd.isDeleted) {
                            coupleDoc.set(
                                mapOf(
                                    "activeCountdownRemoteId" to rId,
                                    "updatedAt" to cd.updatedAt
                                ),
                                SetOptions.merge()
                            ).awaitTask()
                        }
                        dao.clearCountdownPending(cd.id)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        handleFirestoreError(e, OperationType.WRITE, path)
                    }
                }

                // 4. Push pending Story Milestones (Firestore inline Base64 on Spark tier)
                dao.getPendingMilestones().forEach { m ->
                    val rId = m.remoteId.ifBlank { "milestone_${m.id}" }
                    val path = "${coupleDoc.path}/$SUB_MILESTONES/$rId"
                    try {
                        val inlineImg = if (!m.isDeleted && !m.imageUri.isNullOrBlank()) {
                            encodeInlineMedia(m.imageUri, isImage = true)
                        } else null
                        val inlineVoice = if (!m.isDeleted && !m.voiceNotePath.isNullOrBlank()) {
                            encodeInlineMedia(m.voiceNotePath, isImage = false)
                        } else null

                        val payload = hashMapOf<String, Any?>(
                            "title" to m.title,
                            "dateLabel" to m.dateLabel,
                            "storyNote" to m.storyNote,
                            "category" to m.category,
                            "addedBy" to m.addedBy,
                            "remoteImageUrl" to m.remoteImageUrl,
                            "remoteVoiceUrl" to m.remoteVoiceUrl,
                            "voiceDurationMs" to m.voiceDurationMs,
                            "isLiked" to m.isLiked,
                            "isDefault" to m.isDefault,
                            "isDeleted" to m.isDeleted,
                            "milestoneDateMillis" to m.milestoneDateMillis,
                            "createdAt" to m.createdAt,
                            "updatedAt" to m.updatedAt
                        )
                        if (inlineImg != null) payload["inlinePhotoBase64"] = inlineImg
                        if (inlineVoice != null) payload["inlineAudioBase64"] = inlineVoice

                        coupleDoc.collection(SUB_MILESTONES).document(rId)
                            .set(payload, SetOptions.merge())
                            .awaitTask()

                        dao.updateMilestone(m.copy(pendingSync = false))
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        handleFirestoreError(e, OperationType.WRITE, path)
                    }
                }

                // 5. Push pending Album Photos (Firestore inline Base64 on Spark tier)
                dao.getPendingAlbumPhotos().forEach { p ->
                    val rId = p.remoteId.ifBlank { "album_${p.id}" }
                    val path = "${coupleDoc.path}/$SUB_ALBUM_PHOTOS/$rId"
                    try {
                        val inlineImg = if (!p.isDeleted && p.imageUri.isNotBlank()) {
                            encodeInlineMedia(p.imageUri, isImage = true)
                        } else null

                        val payload = hashMapOf<String, Any?>(
                            "caption" to p.caption,
                            "dateLabel" to p.dateLabel,
                            "remoteImageUrl" to p.remoteImageUrl,
                            "isLiked" to p.isLiked,
                            "isDeleted" to p.isDeleted,
                            "createdAt" to p.createdAt,
                            "updatedAt" to p.updatedAt
                        )
                        if (inlineImg != null) payload["inlinePhotoBase64"] = inlineImg

                        coupleDoc.collection(SUB_ALBUM_PHOTOS).document(rId)
                            .set(payload, SetOptions.merge())
                            .awaitTask()

                        dao.updateAlbumPhoto(p.copy(pendingSync = false))
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        handleFirestoreError(e, OperationType.WRITE, path)
                    }
                }

                // 6. Push pending Private Couple DMs (Base64 directly inside Firestore messages)
                dao.getPendingChatMessages().forEach { msg ->
                    val rId = msg.remoteId.ifBlank { "msg_${msg.id}" }
                    val path = "${coupleDoc.path}/$SUB_MESSAGES/$rId"
                    try {
                        var encodedMediaData = msg.mediaData
                        if (!msg.isDeleted && msg.mediaType != "text" && encodedMediaData.isNullOrBlank()) {
                            val localPath = msg.localMediaPath
                            if (!localPath.isNullOrBlank()) {
                                encodedMediaData = when (msg.mediaType) {
                                    "image" -> encodeInlineMedia(localPath, isImage = true)
                                    "video" -> ChatMediaHelper.encodeVideoFileToBase64(localPath).getOrNull()
                                    else -> encodeInlineMedia(localPath, isImage = false)
                                }
                                if (encodedMediaData == null) {
                                    _chatMediaError.value = when (msg.mediaType) {
                                        "image" -> "Photo couldn't be compressed under 250 KB."
                                        "video" -> "Video couldn't be compressed under 500 KB."
                                        else -> "Voice note couldn't be encoded under 250 KB."
                                    }
                                }
                            }
                        }

                        val payload = hashMapOf<String, Any?>(
                            "sender" to msg.sender,
                            "text" to if (msg.isDeleted) "" else msg.text,
                            "mediaType" to msg.mediaType,
                            "voiceDurationMs" to msg.voiceDurationMs,
                            "isLiked" to msg.isLiked,
                            "likedBy" to msg.likedBy,
                            "likedAt" to msg.likedAt,
                            "timestamp" to msg.timestamp,
                            "updatedAt" to msg.updatedAt,
                            "isDeleted" to msg.isDeleted
                        )
                        if (msg.isDeleted) {
                            payload["mediaBase64"] = FieldValue.delete()
                        } else if (!encodedMediaData.isNullOrBlank()) {
                            if (encodedMediaData.length > ChatMediaHelper.MAX_BASE64_CHARS) {
                                _chatMediaError.value =
                                    "Media Base64 (${encodedMediaData.length / 1024} KB) exceeds 700 KB limit."
                                return@forEach
                            }
                            payload["mediaBase64"] = encodedMediaData
                        }
                        if (!msg.isDeleted && !msg.mediaUrl.isNullOrBlank()) {
                            payload["mediaUrl"] = msg.mediaUrl
                        }

                        coupleDoc.collection(SUB_MESSAGES).document(rId)
                            .set(payload, SetOptions.merge())
                            .awaitTask()

                        dao.updateChatMessage(
                            msg.copy(
                                mediaData = if (msg.isDeleted) null else (encodedMediaData ?: msg.mediaData),
                                pendingSync = false
                            )
                        )
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        handleFirestoreError(e, OperationType.WRITE, path)
                        _chatMediaError.value = "Failed to sync message: ${e.localizedMessage ?: "check connection"}"
                    }
                }

                // 7. Push pending Truth or Dare Prompts
                dao.getPendingTruthOrDarePrompts().forEach { item ->
                    val rId = item.remoteId.ifBlank { "tod_${item.id}" }
                    val path = "${coupleDoc.path}/$SUB_TRUTH_OR_DARE/$rId"
                    try {
                        val payload = hashMapOf<String, Any?>(
                            "type" to item.type,
                            "prompt" to item.prompt,
                            "addedBy" to item.addedBy,
                            "isDefault" to item.isDefault,
                            "isCustom" to !item.isDefault,
                            "isDeleted" to item.isDeleted,
                            "createdAt" to item.createdAt,
                            "updatedAt" to item.updatedAt
                        )
                        coupleDoc.collection(SUB_TRUTH_OR_DARE).document(rId)
                            .set(payload, SetOptions.merge())
                            .awaitTask()
                        dao.clearTruthOrDarePending(item.id)
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        handleFirestoreError(e, OperationType.WRITE, path)
                    }
                }
            } finally {
                _isUploadingOrPushing.value = false
            }
        }
    }

    private suspend fun mergeTruthOrDareSnapshot(
        docs: List<DocumentSnapshot>,
        isFromCache: Boolean
    ) {
        val stateDoc = docs.firstOrNull { it.id == DOC_TOD_ACTIVE_STATE }
        if (stateDoc != null && stateDoc.exists()) {
            _truthOrDareActiveState.value = TruthOrDareActiveState(
                activePromptId = stateDoc.safeString("activePromptId") ?: "",
                activeType = stateDoc.safeString("activeType")
                    ?.lowercase()
                    ?.takeIf { it == TruthOrDareActiveState.TYPE_DARE }
                    ?: TruthOrDareActiveState.TYPE_TRUTH,
                activePromptText = stateDoc.safeString("activePromptText") ?: "",
                activeAddedBy = stateDoc.safeString("activeAddedBy") ?: "Us",
                pickedBy = stateDoc.safeString("pickedBy") ?: "Rick",
                roundCount = stateDoc.safeLong("roundCount") ?: 0L,
                updatedAt = stateDoc.safeLong("updatedAt") ?: 0L
            )
        }

        val promptDocs = docs.filter { it.id != DOC_TOD_ACTIVE_STATE }
        if (promptDocs.isEmpty() && !isFromCache && !hasAttemptedCloudTodSeed) {
            hasAttemptedCloudTodSeed = true
            pushDefaultTruthOrDarePrompts()
            return
        }

        promptDocs.forEach { doc ->
            runCatching {
                val remoteId = doc.id
                val promptText = doc.safeString("prompt", "text", "question") ?: return@runCatching
                val rawType = (doc.safeString("type", "mode") ?: "truth").lowercase()
                val normalizedType = if (rawType == TruthOrDareActiveState.TYPE_DARE) {
                    TruthOrDareActiveState.TYPE_DARE
                } else {
                    TruthOrDareActiveState.TYPE_TRUTH
                }
                val addedBy = doc.safeString("addedBy") ?: "Us"
                val isDefault = doc.safeBoolean("isDefault") ?: false
                val isDeleted = doc.safeBoolean("isDeleted") ?: false
                val createdAt = doc.safeLong("createdAt") ?: System.currentTimeMillis()
                val updatedAt = doc.safeLong("updatedAt") ?: createdAt

                val existing = dao.getTruthOrDareByRemoteId(remoteId)
                if (existing == null) {
                    if (!isDeleted) {
                        dao.insertTruthOrDarePrompt(
                            TruthOrDarePromptEntity(
                                remoteId = remoteId,
                                type = normalizedType,
                                prompt = promptText,
                                addedBy = addedBy,
                                isDefault = isDefault,
                                createdAt = createdAt,
                                updatedAt = updatedAt,
                                isDeleted = false,
                                pendingSync = false
                            )
                        )
                    }
                } else if (!existing.pendingSync || updatedAt >= existing.updatedAt) {
                    dao.insertTruthOrDarePrompt(
                        existing.copy(
                            type = normalizedType,
                            prompt = promptText,
                            addedBy = addedBy,
                            isDefault = isDefault,
                            isDeleted = isDeleted,
                            updatedAt = updatedAt,
                            pendingSync = false
                        )
                    )
                }
            }.onFailure { ex ->
                Log.w(TAG, "Skipping malformed truth_or_dare doc ${doc.id}", ex)
            }
        }
    }

    private suspend fun pushDefaultTruthOrDarePrompts() {
        val db = firestore ?: return
        val todCol = db.collection(COLLECTION_COUPLES)
            .document(COUPLE_ID)
            .collection(SUB_TRUTH_OR_DARE)
        try {
            val batch = db.batch()
            SeedData.initialTruthOrDarePrompts.forEach { item ->
                val payload = hashMapOf<String, Any?>(
                    "type" to item.type,
                    "prompt" to item.prompt,
                    "addedBy" to item.addedBy,
                    "isDefault" to true,
                    "isCustom" to false,
                    "isDeleted" to false,
                    "createdAt" to item.createdAt,
                    "updatedAt" to item.updatedAt
                )
                batch.set(todCol.document(item.remoteId), payload, SetOptions.merge())
            }
            batch.commit().awaitTask()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, todCol.path)
        }
    }

    suspend fun pushTruthOrDareActiveState(state: TruthOrDareActiveState) = withContext(Dispatchers.IO) {
        _truthOrDareActiveState.value = state
        val db = firestore ?: return@withContext
        val stateDoc = db.collection(COLLECTION_COUPLES)
            .document(COUPLE_ID)
            .collection(SUB_TRUTH_OR_DARE)
            .document(DOC_TOD_ACTIVE_STATE)
        try {
            val payload = mapOf(
                "activePromptId" to state.activePromptId,
                "activeType" to state.activeType,
                "activePromptText" to state.activePromptText,
                "activeAddedBy" to state.activeAddedBy,
                "pickedBy" to state.pickedBy,
                "roundCount" to state.roundCount,
                "updatedAt" to state.updatedAt
            )
            stateDoc.set(payload, SetOptions.merge()).awaitTask()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, stateDoc.path)
        }
    }

    fun reportChatMediaError(message: String) {
        _chatMediaError.value = message
    }

    fun clearChatMediaError() {
        _chatMediaError.value = null
    }

    fun clearSyncError() {
        _syncErrorBanner.value = null
        _listenerNotice.value = null
    }

    suspend fun pushChatTheme(themeId: String) = withContext(Dispatchers.IO) {
        val db = firestore ?: return@withContext
        val coupleDoc = db.collection(COLLECTION_COUPLES).document(COUPLE_ID)
        try {
            coupleDoc.set(
                mapOf(
                    "chatThemeId" to themeId,
                    "updatedAt" to System.currentTimeMillis()
                ),
                SetOptions.merge()
            ).awaitTask()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, coupleDoc.path)
        }
    }

    suspend fun pushCallState(state: CallSessionState) = withContext(Dispatchers.IO) {
        _callSessionState.value = state
        val db = firestore ?: return@withContext
        val callDoc = db.collection(COLLECTION_COUPLES)
            .document(COUPLE_ID)
            .collection(SUB_CALLS)
            .document(DOC_ACTIVE_CALL)
        try {
            val payload = mapOf(
                "callId" to state.callId,
                "channelName" to state.channelName,
                "caller" to state.caller,
                "callee" to state.callee,
                "callType" to state.callType,
                "status" to state.status,
                "startedAt" to state.startedAt,
                "updatedAt" to state.updatedAt
            )
            callDoc.set(payload, SetOptions.merge()).awaitTask()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, callDoc.path)
        }
    }

    suspend fun pushLoveJarReset(resetAtMillis: Long) = withContext(Dispatchers.IO) {
        val db = firestore ?: return@withContext
        val coupleDoc = db.collection(COLLECTION_COUPLES).document(COUPLE_ID)
        try {
            coupleDoc.set(mapOf("jarResetAt" to resetAtMillis), SetOptions.merge()).awaitTask()
            val openedDocs = coupleDoc.collection(SUB_LOVE_NOTES)
                .whereEqualTo("hasBeenOpened", true)
                .get()
                .awaitTask()
            if (!openedDocs.isEmpty) {
                val batch = db.batch()
                openedDocs.documents.forEach { doc ->
                    batch.update(
                        doc.reference,
                        mapOf("hasBeenOpened" to false, "updatedAt" to resetAtMillis)
                    )
                }
                batch.commit().awaitTask()
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, coupleDoc.path)
        }
    }

    suspend fun pushActiveCountdownSelection(selectedRemoteId: String, nowMillis: Long) =
        withContext(Dispatchers.IO) {
            val db = firestore ?: return@withContext
            val coupleDoc = db.collection(COLLECTION_COUPLES).document(COUPLE_ID)
            try {
                coupleDoc.set(
                    mapOf("activeCountdownRemoteId" to selectedRemoteId, "updatedAt" to nowMillis),
                    SetOptions.merge()
                ).awaitTask()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.WRITE, coupleDoc.path)
            }
        }

    private suspend fun encodeInlineMedia(
        localPathOrUri: String,
        isImage: Boolean
    ): String? {
        return if (isImage) {
            ChatMediaHelper.compressFileToJpegBase64(localPathOrUri).getOrNull()
        } else {
            ChatMediaHelper.encodeAudioFileToBase64(localPathOrUri).getOrNull()
        }
    }

    private suspend fun resolveRemoteMediaToLocalCache(
        remoteUrl: String?,
        inlineBase64: String?,
        cacheKey: String,
        extension: String,
        asFileUri: Boolean
    ): String? = withContext(Dispatchers.IO) {
        if (!inlineBase64.isNullOrBlank()) {
            val cachedFromBase64 = ChatMediaHelper.decodeBase64ToCacheFile(
                context = context,
                base64Data = inlineBase64,
                cacheKey = cacheKey,
                extension = extension,
                asFileUri = asFileUri
            )
            if (cachedFromBase64 != null) return@withContext cachedFromBase64
        }

        val cacheDir = File(context.cacheDir, "synced_media").apply {
            if (!exists()) mkdirs()
        }
        val targetFile = File(cacheDir, "$cacheKey$extension")
        if (targetFile.exists() && targetFile.length() > 0L) {
            return@withContext if (asFileUri) Uri.fromFile(targetFile).toString() else targetFile.absolutePath
        }

        if (!remoteUrl.isNullOrBlank() && (remoteUrl.startsWith("http://") || remoteUrl.startsWith("https://"))) {
            val downloaded = runCatching {
                URL(remoteUrl).openStream().use { input ->
                    targetFile.outputStream().use { output ->
                        input.copyTo(output)
                    }
                }
                targetFile.exists() && targetFile.length() > 0L
            }.getOrDefault(false)

            if (downloaded) {
                return@withContext if (asFileUri) Uri.fromFile(targetFile).toString() else targetFile.absolutePath
            }
        }

        null
    }

    private fun resolveLocalFile(pathOrUri: String): File? {
        val path = if (pathOrUri.startsWith("file://")) {
            Uri.parse(pathOrUri).path
        } else {
            pathOrUri
        } ?: return null
        return File(path)
    }

    private fun localFileExists(pathOrUri: String): Boolean {
        val f = resolveLocalFile(pathOrUri) ?: return false
        return f.exists() && f.isFile && f.length() > 0L
    }

    private fun checkCurrentlyOnline(): Boolean {
        val cm = connectivityManager ?: return false
        val activeNetwork = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(activeNetwork) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
    }

    private fun DocumentSnapshot.safeString(vararg keys: String): String? {
        for (key in keys) {
            val raw = get(key) ?: continue
            val value = when (raw) {
                is String -> raw
                is Number, is Boolean -> raw.toString()
                else -> null
            }
            if (value != null) return value
        }
        return null
    }

    private fun DocumentSnapshot.safeLong(vararg keys: String): Long? {
        for (key in keys) {
            val raw = get(key) ?: continue
            val value = when (raw) {
                is Number -> raw.toLong()
                is Timestamp -> raw.toDate().time
                is Date -> raw.time
                is String -> raw.trim().toLongOrNull()
                else -> null
            }
            if (value != null) return value
        }
        return null
    }

    private fun DocumentSnapshot.safeBoolean(vararg keys: String): Boolean? {
        for (key in keys) {
            val raw = get(key) ?: continue
            val value = when (raw) {
                is Boolean -> raw
                is String -> raw.trim().lowercase().let {
                    when (it) {
                        "true" -> true
                        "false" -> false
                        else -> null
                    }
                }
                is Number -> raw.toInt() != 0
                else -> null
            }
            if (value != null) return value
        }
        return null
    }

    private fun handleFirestoreError(
        exception: Throwable,
        operationType: OperationType,
        path: String?
    ) {
        val causes = generateSequence(exception) { it.cause }
        val firestoreEx = causes.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
        val rootError = firestoreEx
            ?: causes.firstOrNull { it !is CancellationException }
            ?: exception

        val json = JSONObject().apply {
            put("error", rootError.message ?: rootError.toString())
            put("operationType", operationType.value)
            put("path", path)
            put("coupleId", COUPLE_ID)
        }.toString()
        Log.e("FirestoreError", "Firestore Error: $json")

        val code = firestoreEx?.code
        val isOfflineUnavailable = !_isNetworkOnline.value &&
            code == FirebaseFirestoreException.Code.UNAVAILABLE
        if (!isOfflineUnavailable) {
            val shortTarget = path?.substringAfterLast("/") ?: "Firestore"
            val codeLabel = code?.name ?: rootError.javaClass.simpleName
            val detailMsg = rootError.localizedMessage ?: "Check connection & Firestore rules"
            val userMsg = "Firestore ${operationType.value} error ($shortTarget • $codeLabel): $detailMsg"
            _listenerNotice.value = userMsg
            _syncErrorBanner.value = userMsg
        }
    }

    private suspend fun <T> Task<T>.awaitTask(): T = suspendCancellableCoroutine { cont ->
        addOnSuccessListener { result ->
            if (cont.isActive) cont.resume(result)
        }
        addOnFailureListener { ex ->
            if (cont.isActive) cont.resumeWithException(ex)
        }
        addOnCanceledListener {
            if (cont.isActive) cont.cancel()
        }
    }
}
