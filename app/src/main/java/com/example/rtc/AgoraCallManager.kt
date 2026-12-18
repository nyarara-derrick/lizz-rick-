package com.example.rtc

import android.Manifest
import android.app.Application
import android.content.Context
import android.content.pm.PackageManager
import android.util.Log
import android.view.SurfaceView
import android.widget.FrameLayout
import androidx.core.content.ContextCompat
import com.example.BuildConfig
import com.example.UsApplication
import io.agora.rtc2.ChannelMediaOptions
import io.agora.rtc2.Constants
import io.agora.rtc2.IRtcEngineEventHandler
import io.agora.rtc2.RtcEngine
import io.agora.rtc2.RtcEngineConfig
import io.agora.rtc2.video.VideoCanvas
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class AgoraEngineUiState(
    val isSdkConfigured: Boolean = false,
    val hasAppCertificate: Boolean = false,
    val isInChannel: Boolean = false,
    val isVideoMode: Boolean = false,
    val isMuted: Boolean = false,
    val isSpeakerOn: Boolean = true,
    val remoteUid: Int? = null,
    val elapsedSeconds: Long = 0L,
    val lastErrorCode: Int? = null,
    val statusMessage: String? = null
)

class AgoraCallManager(
    private val context: Context,
    private val scope: CoroutineScope
) {
    companion object {
        private const val TAG = "AgoraCallManager"
        private const val ERR_MISSING_PERMISSION = -3

        internal fun resolveSafeAppContext(context: Context): Context {
            return (context as? Application)
                ?: context.applicationContext
                ?: UsApplication.appContextOrNull()
                ?: UsApplication.ensureInitialized(context)
        }
    }

    private val safeAppContext: Context by lazy { resolveSafeAppContext(context) }
    private var rtcEngine: RtcEngine? = null
    private var timerJob: Job? = null

    private val appId: String
        get() = BuildConfig.AGORA_APP_ID.trim()

    private val appCertificate: String?
        get() = BuildConfig.AGORA_APP_CERTIFICATE.trim().takeIf {
            AgoraRtcTokenGenerator.isConfiguredCredential(
                it,
                AgoraRtcTokenGenerator.PLACEHOLDER_APP_CERTIFICATE
            )
        }

    private val tempToken: String?
        get() = BuildConfig.AGORA_TEMP_TOKEN.trim().takeIf {
            AgoraRtcTokenGenerator.isConfiguredCredential(
                it,
                AgoraRtcTokenGenerator.PLACEHOLDER_TEMP_TOKEN
            )
        }

    val isConfigured: Boolean
        get() = AgoraRtcTokenGenerator.isConfiguredCredential(
            appId,
            AgoraRtcTokenGenerator.PLACEHOLDER_APP_ID
        )

    val hasCertificate: Boolean
        get() = appCertificate != null

    private val _state = MutableStateFlow(
        AgoraEngineUiState(
            isSdkConfigured = isConfigured,
            hasAppCertificate = hasCertificate
        )
    )
    val state: StateFlow<AgoraEngineUiState> = _state.asStateFlow()

    private val eventHandler = object : IRtcEngineEventHandler() {
        override fun onJoinChannelSuccess(channel: String?, uid: Int, elapsed: Int) {
            runCatching {
                rtcEngine?.muteLocalAudioStream(_state.value.isMuted)
                rtcEngine?.setEnableSpeakerphone(_state.value.isSpeakerOn)
            }
            val isVideo = _state.value.isVideoMode
            OngoingCallService.startOrUpdate(
                context = safeAppContext,
                peerName = "Partner",
                isVideo = isVideo,
                statusLabel = if (isVideo) "Ongoing video call • Tap to return" else "Ongoing voice call • Tap to return"
            )
            _state.value = _state.value.copy(
                isInChannel = true,
                lastErrorCode = null,
                statusMessage = null
            )
            startCallTimer()
        }

        override fun onUserJoined(uid: Int, elapsed: Int) {
            _state.value = _state.value.copy(
                remoteUid = uid,
                lastErrorCode = null,
                statusMessage = null
            )
        }

        override fun onUserOffline(uid: Int, reason: Int) {
            if (_state.value.remoteUid == uid) {
                _state.value = _state.value.copy(remoteUid = null)
            }
        }

        override fun onConnectionStateChanged(state: Int, reason: Int) {
            if (state == Constants.CONNECTION_STATE_FAILED) {
                val msg = "Agora connection failed (reason code $reason)."
                Log.e(TAG, msg)
                _state.value = _state.value.copy(
                    lastErrorCode = reason,
                    statusMessage = msg
                )
            }
        }

        override fun onError(err: Int) {
            Log.e(TAG, "Agora RTC onError code: $err")
            val message = when (err) {
                101 -> "Agora error 101: Invalid App ID. Verify AGORA_APP_ID."
                109 -> "Agora error 109: Token expired. End and rejoin call to refresh token."
                110 -> "Agora error 110: Invalid token. Verify AGORA_APP_ID and AGORA_APP_CERTIFICATE in Secrets."
                else -> "Agora error $err: Call media failed. Check network & Agora credentials."
            }
            _state.value = _state.value.copy(
                lastErrorCode = err,
                statusMessage = message
            )
        }
    }

    private fun ensureEngine(): RtcEngine? {
        if (!isConfigured) return null
        rtcEngine?.let { return it }
        return runCatching {
            val engineContext = resolveSafeAppContext(safeAppContext).let { candidate ->
                if (candidate.applicationContext != null) candidate else UsApplication.ensureInitialized(candidate)
            }
            val config = RtcEngineConfig().apply {
                mContext = engineContext
                mAppId = appId
                mEventHandler = eventHandler
            }
            RtcEngine.create(config).also { engine ->
                rtcEngine = engine
            }
        }.onFailure { ex ->
            Log.e(TAG, "Failed to create Agora RtcEngine", ex)
            _state.value = _state.value.copy(
                lastErrorCode = -1,
                statusMessage = "Agora init failed: ${ex.localizedMessage ?: ex.javaClass.simpleName}"
            )
        }.getOrNull()
    }

    fun hasRequiredCallPermissions(isVideo: Boolean): Boolean {
        val hasMic = ContextCompat.checkSelfPermission(
            safeAppContext,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (!hasMic) return false
        if (!isVideo) return true
        return ContextCompat.checkSelfPermission(
            safeAppContext,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
    }

    fun joinCall(channelName: String, isVideo: Boolean) {
        val targetChannel = channelName.trim().ifBlank {
            com.example.data.remote.CallSessionState.DEFAULT_CHANNEL_NAME
        }
        val tokenResolution = AgoraRtcTokenGenerator.resolveJoinToken(
            appId = appId,
            appCertificate = appCertificate,
            tempToken = tempToken,
            channelName = targetChannel,
            uid = 0
        )

        val joinToken: String? = when (tokenResolution) {
            is AgoraJoinTokenResolution.Generated -> tokenResolution.token
            is AgoraJoinTokenResolution.TempTokenFallback -> tokenResolution.token
            AgoraJoinTokenResolution.TestingMode -> null
            is AgoraJoinTokenResolution.Failed -> null
        }

        val hasMicPermission = ContextCompat.checkSelfPermission(
            safeAppContext,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        val hasCameraPermission = !isVideo || ContextCompat.checkSelfPermission(
            safeAppContext,
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED
        val permissionsGranted = hasMicPermission && hasCameraPermission

        val initialErrorCode: Int? = when {
            !permissionsGranted -> ERR_MISSING_PERMISSION
            tokenResolution is AgoraJoinTokenResolution.Failed -> -2
            else -> null
        }
        val initialNotice: String? = when {
            !hasMicPermission ->
                "Microphone permission is required for voice & video calls. Allow Mic in Android settings."
            !hasCameraPermission ->
                "Camera permission is required for video calls. Allow Camera in Android settings."
            !isConfigured ->
                "Signaling active • Add AGORA_APP_ID in Secrets / .env to stream live voice & video"
            tokenResolution is AgoraJoinTokenResolution.Failed ->
                "Agora token error: ${tokenResolution.reason}"
            else -> null
        }

        val speakerDefault = true

        _state.value = AgoraEngineUiState(
            isSdkConfigured = isConfigured,
            hasAppCertificate = hasCertificate,
            isInChannel = false,
            isVideoMode = isVideo,
            isMuted = false,
            isSpeakerOn = speakerDefault,
            remoteUid = null,
            elapsedSeconds = 0L,
            lastErrorCode = initialErrorCode,
            statusMessage = initialNotice
        )

        if (!permissionsGranted) {
            OngoingCallService.stop(safeAppContext)
            return
        }

        OngoingCallService.startOrUpdate(
            context = safeAppContext,
            peerName = "Partner",
            isVideo = isVideo,
            statusLabel = if (isVideo) "Ongoing video call • Tap to return" else "Ongoing voice call • Tap to return"
        )

        val engine = ensureEngine() ?: run {
            startCallTimer()
            return
        }

        runCatching {
            engine.enableAudio()
            engine.enableLocalAudio(true)
            engine.muteLocalAudioStream(false)
            if (isVideo) {
                engine.enableVideo()
                engine.startPreview()
            } else {
                engine.disableVideo()
            }
            engine.setDefaultAudioRoutetoSpeakerphone(speakerDefault)
            engine.setEnableSpeakerphone(speakerDefault)

            val options = ChannelMediaOptions().apply {
                channelProfile = Constants.CHANNEL_PROFILE_COMMUNICATION
                clientRoleType = Constants.CLIENT_ROLE_BROADCASTER
                publishMicrophoneTrack = true
                publishCameraTrack = isVideo
                autoSubscribeAudio = true
                autoSubscribeVideo = isVideo
            }
            val res = engine.joinChannel(joinToken, targetChannel, 0, options)
            if (res != 0) {
                _state.value = _state.value.copy(
                    lastErrorCode = res,
                    statusMessage = "Agora joinChannel failed (code $res). Verify AGORA_APP_ID & AGORA_APP_CERTIFICATE."
                )
            }
        }.onFailure { ex ->
            Log.e(TAG, "joinCall failed", ex)
            _state.value = _state.value.copy(
                lastErrorCode = -1,
                statusMessage = "Agora call error: ${ex.localizedMessage ?: "Could not start media stream"}"
            )
        }
    }

    fun bindLocalVideo(container: FrameLayout) {
        val engine = rtcEngine ?: return
        runCatching {
            val viewContext = container.context ?: safeAppContext
            val surface = SurfaceView(viewContext).apply {
                setZOrderMediaOverlay(true)
            }
            container.removeAllViews()
            container.addView(surface)
            engine.setupLocalVideo(VideoCanvas(surface, VideoCanvas.RENDER_MODE_HIDDEN, 0))
            engine.startPreview()
        }.onFailure { ex ->
            Log.w(TAG, "bindLocalVideo error", ex)
        }
    }

    fun bindRemoteVideo(uid: Int, container: FrameLayout) {
        val engine = rtcEngine ?: return
        runCatching {
            val viewContext = container.context ?: safeAppContext
            val surface = SurfaceView(viewContext)
            container.removeAllViews()
            container.addView(surface)
            engine.setupRemoteVideo(VideoCanvas(surface, VideoCanvas.RENDER_MODE_HIDDEN, uid))
        }.onFailure { ex ->
            Log.w(TAG, "bindRemoteVideo error", ex)
        }
    }

    fun toggleMute() {
        val next = !_state.value.isMuted
        _state.value = _state.value.copy(isMuted = next)
        runCatching { rtcEngine?.muteLocalAudioStream(next) }
    }

    fun toggleSpeaker() {
        val next = !_state.value.isSpeakerOn
        _state.value = _state.value.copy(isSpeakerOn = next)
        runCatching { rtcEngine?.setEnableSpeakerphone(next) }
    }

    fun switchCamera() {
        if (!_state.value.isVideoMode) return
        runCatching { rtcEngine?.switchCamera() }
    }

    fun leaveCall() {
        timerJob?.cancel()
        timerJob = null
        OngoingCallService.stop(safeAppContext)
        runCatching {
            rtcEngine?.stopPreview()
            rtcEngine?.leaveChannel()
        }
        _state.value = AgoraEngineUiState(
            isSdkConfigured = isConfigured,
            hasAppCertificate = hasCertificate
        )
    }

    fun destroy() {
        leaveCall()
        runCatching { RtcEngine.destroy() }
        rtcEngine = null
    }

    private fun startCallTimer() {
        timerJob?.cancel()
        timerJob = scope.launch(Dispatchers.Main) {
            while (isActive) {
                delay(1000L)
                _state.value = _state.value.copy(elapsedSeconds = _state.value.elapsedSeconds + 1L)
            }
        }
    }
}
