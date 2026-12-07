package com.example.rtc

import android.content.Context
import android.util.Log
import android.view.SurfaceView
import android.widget.FrameLayout
import com.example.BuildConfig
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
    val statusMessage: String? = null
)

class AgoraCallManager(
    private val context: Context,
    private val scope: CoroutineScope
) {
    companion object {
        private const val TAG = "AgoraCallManager"
    }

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
            _state.value = _state.value.copy(
                isInChannel = true,
                statusMessage = null
            )
            startCallTimer()
        }

        override fun onUserJoined(uid: Int, elapsed: Int) {
            _state.value = _state.value.copy(
                remoteUid = uid,
                statusMessage = null
            )
        }

        override fun onUserOffline(uid: Int, reason: Int) {
            if (_state.value.remoteUid == uid) {
                _state.value = _state.value.copy(remoteUid = null)
            }
        }

        override fun onError(err: Int) {
            Log.w(TAG, "Agora RTC error code: $err")
            val message = when (err) {
                109, 110 -> "Call authentication failed (code $err). Verify AGORA_APP_ID and AGORA_APP_CERTIFICATE in Secrets."
                else -> "Call media connection notice (code $err). Check your Agora App ID / network."
            }
            _state.value = _state.value.copy(statusMessage = message)
        }
    }

    private fun ensureEngine(): RtcEngine? {
        if (!isConfigured) return null
        rtcEngine?.let { return it }
        return runCatching {
            val config = RtcEngineConfig().apply {
                mContext = context.applicationContext
                mAppId = appId
                mEventHandler = eventHandler
            }
            RtcEngine.create(config).also { engine ->
                rtcEngine = engine
            }
        }.onFailure { ex ->
            Log.e(TAG, "Failed to create Agora RtcEngine", ex)
            _state.value = _state.value.copy(
                statusMessage = ex.localizedMessage ?: "Unable to initialize Agora call engine"
            )
        }.getOrNull()
    }

    fun joinCall(channelName: String, isVideo: Boolean) {
        val tokenResolution = AgoraRtcTokenGenerator.resolveJoinToken(
            appId = appId,
            appCertificate = appCertificate,
            tempToken = tempToken,
            channelName = channelName,
            uid = 0
        )

        val joinToken: String? = when (tokenResolution) {
            is AgoraJoinTokenResolution.Generated -> tokenResolution.token
            is AgoraJoinTokenResolution.TempTokenFallback -> tokenResolution.token
            AgoraJoinTokenResolution.TestingMode -> null
            is AgoraJoinTokenResolution.Failed -> null
        }

        val initialNotice: String? = when {
            !isConfigured ->
                "Signaling active • Add AGORA_APP_ID in Secrets / .env to stream live voice & video"
            tokenResolution is AgoraJoinTokenResolution.Failed ->
                tokenResolution.reason
            else -> null
        }

        _state.value = AgoraEngineUiState(
            isSdkConfigured = isConfigured,
            hasAppCertificate = hasCertificate,
            isInChannel = false,
            isVideoMode = isVideo,
            isMuted = false,
            isSpeakerOn = isVideo,
            remoteUid = null,
            elapsedSeconds = 0L,
            statusMessage = initialNotice
        )

        val engine = ensureEngine() ?: run {
            startCallTimer()
            return
        }

        runCatching {
            engine.enableAudio()
            if (isVideo) {
                engine.enableVideo()
                engine.startPreview()
            } else {
                engine.disableVideo()
            }
            engine.setDefaultAudioRoutetoSpeakerphone(isVideo)
            engine.setEnableSpeakerphone(isVideo)

            val options = ChannelMediaOptions().apply {
                channelProfile = Constants.CHANNEL_PROFILE_COMMUNICATION
                clientRoleType = Constants.CLIENT_ROLE_BROADCASTER
                publishMicrophoneTrack = true
                publishCameraTrack = isVideo
                autoSubscribeAudio = true
                autoSubscribeVideo = isVideo
            }
            val res = engine.joinChannel(joinToken, channelName, 0, options)
            if (res != 0) {
                _state.value = _state.value.copy(
                    statusMessage = "Unable to join Agora channel (code $res). Verify AGORA_APP_ID & AGORA_APP_CERTIFICATE."
                )
            }
        }.onFailure { ex ->
            Log.e(TAG, "joinCall failed", ex)
            _state.value = _state.value.copy(
                statusMessage = ex.localizedMessage ?: "Could not start media stream"
            )
        }
    }

    fun bindLocalVideo(container: FrameLayout) {
        val engine = rtcEngine ?: return
        runCatching {
            val surface = SurfaceView(context).apply {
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
            val surface = SurfaceView(context)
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
        runCatching {
            rtcEngine?.stopPreview()
            rtcEngine?.leaveChannel()
        }
        _state.value = AgoraEngineUiState(isSdkConfigured = isConfigured)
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
