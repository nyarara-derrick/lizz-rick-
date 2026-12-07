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
import com.example.data.local.StoryMilestoneEntity
import com.example.data.local.UsDao
import com.example.media.ChatMediaHelper
import com.google.android.gms.tasks.Task
import com.google.firebase.Firebase
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.PersistentCacheSettings
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.firestore
import com.google.firebase.firestore.firestoreSettings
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
    }

    private val firestore: FirebaseFirestore? by lazy {
        runCatching {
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
            Log.w(TAG, "Firestore init failed, staying offline-first", ex)
        }.getOrNull()
    }

    private val pushMutex = Mutex()
    private val registrations = mutableListOf<ListenerRegistration>()
    private var started = false

    private val _isNetworkOnline = MutableStateFlow(checkCurrentlyOnline())
    private val _isUploadingOrPushing = MutableStateFlow(false)
    private val _storageFallbackActive = MutableStateFlow(false)
    private val _listenerNotice = MutableStateFlow<String?>(null)
    private val _syncStatus = MutableStateFlow(SyncStatusUi())
    val syncStatus: StateFlow<SyncStatusUi> = _syncStatus.asStateFlow()

    private val _callSessionState = MutableStateFlow(CallSessionState())
    val callSessionState: StateFlow<CallSessionState> = _callSessionState.asStateFlow()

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
                    callId = snapshot.getString("callId") ?: "",
                    channelName = snapshot.getString("channelName") ?: CallSessionState.DEFAULT_CHANNEL_NAME,
                    caller = snapshot.getString("caller") ?: "Rick",
                    callee = snapshot.getString("callee") ?: "Lizz",
                    callType = snapshot.getString("callType") ?: CallSessionState.CALL_TYPE_AUDIO,
                    status = snapshot.getString("status") ?: CallSessionState.STATUS_IDLE,
                    startedAt = snapshot.getLong("startedAt") ?: 0L,
                    updatedAt = snapshot.getLong("updatedAt") ?: 0L
                )
                _callSessionState.value = parsed
            } else {
                _callSessionState.value = CallSessionState()
            }
        }
    }

    private fun handleSyncListenerError(
        error: Exception,
        op: OperationType,
        path: String
    ) {
        handleFirestoreError(error, op, path)
        if (error is FirebaseFirestoreException &&
            error.code == FirebaseFirestoreException.Code.PERMISSION_DENIED
        ) {
            _listenerNotice.value = "Firestore permissions needed for couples/$COUPLE_ID — working offline"
        } else if (!_isNetworkOnline.value) {
            _listenerNotice.value = null
        }
    }

    private suspend fun mergeCoupleMetadata(doc: DocumentSnapshot) {
        val activeCountdownId = doc.getString("activeCountdownRemoteId")
        if (!activeCountdownId.isNullOrBlank()) {
            val localMatch = dao.getCountdownByRemoteId(activeCountdownId)
            if (localMatch != null && !localMatch.isSelected && !localMatch.pendingSync) {
                dao.selectCountdownByRemoteId(activeCountdownId)
            }
        }

        val remoteResetAt = doc.getLong("jarResetAt") ?: 0L
        val lastResetAt = preferences.getLastJarResetAtSync()
        if (remoteResetAt > lastResetAt) {
            dao.resetAllLoveNotesOpened(remoteResetAt)
            preferences.updateLastJarResetAt(remoteResetAt)
        }

        val remoteThemeId = doc.getString("chatThemeId")
        if (!remoteThemeId.isNullOrBlank()) {
            preferences.updateChatThemeId(remoteThemeId)
        }
    }

    private suspend fun mergeLoveNotes(docs: List<DocumentSnapshot>) {
        val lastResetAt = preferences.getLastJarResetAtSync()
        docs.forEach { doc ->
            val remoteId = doc.id
            val text = doc.getString("text") ?: return@forEach
            val noteNumber = (doc.getLong("noteNumber") ?: 1L).toInt()
            val remoteOpened = doc.getBoolean("hasBeenOpened") ?: false
            val remoteFav = doc.getBoolean("isFavorite") ?: false
            val remoteDefault = doc.getBoolean("isDefault") ?: false
            val createdAt = doc.getLong("createdAt") ?: System.currentTimeMillis()
            val updatedAt = doc.getLong("updatedAt") ?: createdAt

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
        }
    }

    private suspend fun mergeEnvelopes(docs: List<DocumentSnapshot>) {
        docs.forEach { doc ->
            val remoteId = doc.id
            val title = doc.getString("title") ?: return@forEach
            val content = doc.getString("content") ?: ""
            val unlockAtMillis = doc.getLong("unlockAtMillis")
            val isOpened = doc.getBoolean("isOpened") ?: false
            val isDefault = doc.getBoolean("isDefault") ?: false
            val isDeleted = doc.getBoolean("isDeleted") ?: false
            val createdAt = doc.getLong("createdAt") ?: System.currentTimeMillis()
            val updatedAt = doc.getLong("updatedAt") ?: createdAt

            val existing = dao.getEnvelopeByRemoteId(remoteId)
            if (existing == null) {
                if (!isDeleted) {
                    dao.insertEnvelope(
                        EnvelopeEntity(
                            remoteId = remoteId,
                            title = title,
                            content = content,
                            unlockAtMillis = unlockAtMillis,
                            isOpened = isOpened,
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
                        isDeleted = isDeleted,
                        updatedAt = updatedAt,
                        pendingSync = false
                    )
                )
            }
        }
    }

    private suspend fun mergeMilestones(docs: List<DocumentSnapshot>) {
        docs.forEach { doc ->
            val remoteId = doc.id
            val title = doc.getString("title") ?: return@forEach
            val dateLabel = doc.getString("dateLabel") ?: "A Special Day"
            val storyNote = doc.getString("storyNote") ?: ""
            val category = doc.getString("category") ?: "Major Milestone"
            val addedBy = doc.getString("addedBy") ?: "Rick"
            val remoteImageUrl = doc.getString("remoteImageUrl")
            val remoteVoiceUrl = doc.getString("remoteVoiceUrl")
            val inlinePhotoBase64 = doc.getString("inlinePhotoBase64")
            val inlineAudioBase64 = doc.getString("inlineAudioBase64")
            val voiceDurationMs = doc.getLong("voiceDurationMs") ?: 0L
            val isDefault = doc.getBoolean("isDefault") ?: false
            val isDeleted = doc.getBoolean("isDeleted") ?: false
            val createdAt = doc.getLong("createdAt") ?: System.currentTimeMillis()
            val updatedAt = doc.getLong("updatedAt") ?: createdAt

            val existing = dao.getMilestoneByRemoteId(remoteId)
            if (existing != null && existing.pendingSync && existing.updatedAt > updatedAt) {
                return@forEach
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
                return@forEach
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
                isDefault = isDefault,
                createdAt = createdAt,
                updatedAt = updatedAt,
                isDeleted = false,
                pendingSync = false
            )
            dao.insertMilestone(merged)
        }
    }

    private suspend fun mergeCountdowns(docs: List<DocumentSnapshot>) {
        docs.forEach { doc ->
            val remoteId = doc.id
            val title = doc.getString("title") ?: return@forEach
            val targetMillis = doc.getLong("targetMillis") ?: return@forEach
            val isSelected = doc.getBoolean("isSelected") ?: false
            val isDefault = doc.getBoolean("isDefault") ?: false
            val isDeleted = doc.getBoolean("isDeleted") ?: false
            val createdAt = doc.getLong("createdAt") ?: System.currentTimeMillis()
            val updatedAt = doc.getLong("updatedAt") ?: createdAt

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
        }
    }

    private suspend fun mergeAlbumPhotos(docs: List<DocumentSnapshot>) {
        docs.forEach { doc ->
            val remoteId = doc.id
            val caption = doc.getString("caption") ?: ""
            val dateLabel = doc.getString("dateLabel") ?: ""
            val remoteImageUrl = doc.getString("remoteImageUrl")
            val inlinePhotoBase64 = doc.getString("inlinePhotoBase64")
            val isDeleted = doc.getBoolean("isDeleted") ?: false
            val createdAt = doc.getLong("createdAt") ?: System.currentTimeMillis()
            val updatedAt = doc.getLong("updatedAt") ?: createdAt

            val existing = dao.getAlbumPhotoByRemoteId(remoteId)
            if (existing != null && existing.pendingSync && existing.updatedAt > updatedAt) {
                return@forEach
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
                return@forEach
            }

            val existingImageValid = existing?.imageUri?.takeIf { localFileExists(it) }
            val resolvedLocalImage = existingImageValid ?: resolveRemoteMediaToLocalCache(
                remoteUrl = remoteImageUrl,
                inlineBase64 = inlinePhotoBase64,
                cacheKey = "album_img_$remoteId",
                extension = ".jpg",
                asFileUri = true
            ) ?: remoteImageUrl ?: return@forEach

            val merged = (existing ?: AlbumPhotoEntity(
                remoteId = remoteId,
                imageUri = resolvedLocalImage
            )).copy(
                imageUri = resolvedLocalImage,
                remoteImageUrl = remoteImageUrl ?: existing?.remoteImageUrl,
                caption = caption,
                dateLabel = dateLabel,
                createdAt = createdAt,
                updatedAt = updatedAt,
                isDeleted = false,
                pendingSync = false
            )
            dao.insertAlbumPhoto(merged)
        }
    }

    private suspend fun mergeChatMessages(docs: List<DocumentSnapshot>) {
        docs.forEach { doc ->
            val remoteId = doc.id
            val sender = doc.getString("sender") ?: "Rick"
            val text = doc.getString("text") ?: ""
            val mediaUrl = doc.getString("mediaUrl")
            val mediaData = doc.getString("mediaData") ?: doc.getString("inlineMediaBase64")
            val mediaType = doc.getString("mediaType") ?: "text"
            val voiceDurationMs = doc.getLong("voiceDurationMs") ?: 0L
            val timestamp = doc.getLong("timestamp") ?: System.currentTimeMillis()
            val isDeleted = doc.getBoolean("isDeleted") ?: false

            val existing = dao.getChatMessageByRemoteId(remoteId)
            if (existing != null && existing.pendingSync && existing.timestamp > timestamp) {
                return@forEach
            }

            if (isDeleted) {
                if (existing != null) {
                    dao.updateChatMessage(existing.copy(isDeleted = true, pendingSync = false))
                }
                return@forEach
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
                timestamp = timestamp,
                isDeleted = false,
                pendingSync = false
            )
            dao.insertChatMessage(merged)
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
                    val payload = hashMapOf<String, Any?>(
                        "title" to env.title,
                        "content" to env.content,
                        "unlockAtMillis" to env.unlockAtMillis,
                        "isOpened" to env.isOpened,
                        "isDefault" to env.isDefault,
                        "isDeleted" to env.isDeleted,
                        "createdAt" to env.createdAt,
                        "updatedAt" to env.updatedAt
                    )
                    val path = "${coupleDoc.path}/$SUB_ENVELOPES/$rId"
                    try {
                        coupleDoc.collection(SUB_ENVELOPES).document(rId)
                            .set(payload, SetOptions.merge())
                            .awaitTask()
                        dao.clearEnvelopePending(env.id)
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
                            "isDefault" to m.isDefault,
                            "isDeleted" to m.isDeleted,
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
                                val isImage = msg.mediaType == "image"
                                encodedMediaData = encodeInlineMedia(localPath, isImage = isImage)
                                if (encodedMediaData == null) {
                                    _chatMediaError.value = if (isImage) {
                                        "Photo couldn't be compressed under 250 KB."
                                    } else {
                                        "Voice note couldn't be encoded under 250 KB."
                                    }
                                }
                            }
                        }

                        val payload = hashMapOf<String, Any?>(
                            "sender" to msg.sender,
                            "text" to msg.text,
                            "mediaType" to msg.mediaType,
                            "voiceDurationMs" to msg.voiceDurationMs,
                            "timestamp" to msg.timestamp,
                            "isDeleted" to msg.isDeleted
                        )
                        if (!encodedMediaData.isNullOrBlank()) {
                            payload["mediaData"] = encodedMediaData
                        }
                        if (!msg.mediaUrl.isNullOrBlank()) {
                            payload["mediaUrl"] = msg.mediaUrl
                        }

                        coupleDoc.collection(SUB_MESSAGES).document(rId)
                            .set(payload, SetOptions.merge())
                            .awaitTask()

                        dao.updateChatMessage(
                            msg.copy(
                                mediaData = encodedMediaData ?: msg.mediaData,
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
            } finally {
                _isUploadingOrPushing.value = false
            }
        }
    }

    fun reportChatMediaError(message: String) {
        _chatMediaError.value = message
    }

    fun clearChatMediaError() {
        _chatMediaError.value = null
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

        val cacheDir = File(context.filesDir, "synced_media").apply {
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

    private fun handleFirestoreError(
        exception: Throwable,
        operationType: OperationType,
        path: String?
    ) {
        val causes = generateSequence(exception) { it.cause }
        val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
            ?: causes.firstOrNull { it !is CancellationException }
            ?: exception

        val json = JSONObject().apply {
            put("error", rootError.message ?: rootError.toString())
            put("operationType", operationType.value)
            put("path", path)
            put("coupleId", COUPLE_ID)
        }.toString()
        Log.e("FirestoreError", "Firestore Error: $json")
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
