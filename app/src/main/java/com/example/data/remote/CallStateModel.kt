package com.example.data.remote

import androidx.annotation.Keep
import com.google.firebase.firestore.IgnoreExtraProperties

@Keep
@IgnoreExtraProperties
data class CallSessionState(
    val callId: String = "",
    val channelName: String = DEFAULT_CHANNEL_NAME,
    val caller: String = "Rick",
    val callee: String = "Lizz",
    val callType: String = CALL_TYPE_AUDIO,
    val status: String = STATUS_IDLE,
    val startedAt: Long = 0L,
    val updatedAt: Long = 0L
) {
    companion object {
        const val DEFAULT_CHANNEL_NAME = "rick_lizz_2026_12_01_call"
        const val CALL_TYPE_AUDIO = "audio"
        const val CALL_TYPE_VIDEO = "video"
        const val STATUS_IDLE = "idle"
        const val STATUS_RINGING = "ringing"
        const val STATUS_ACTIVE = "active"
        const val STATUS_ENDED = "ended"
    }
}
