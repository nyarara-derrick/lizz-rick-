package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.widget.FrameLayout
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeDown
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.Cameraswitch
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.example.data.remote.CallSessionState
import com.example.rtc.AgoraEngineUiState
import com.example.ui.theme.CrispWhiteText
import com.example.ui.theme.ElectricLavender
import com.example.ui.theme.ErrorBlush
import com.example.ui.theme.LavenderPinkHighlight
import com.example.ui.theme.OrchidPrimary
import com.example.ui.theme.RoyalAmethystSurface
import com.example.ui.theme.RoyalVelvetBackground
import com.example.ui.theme.SoftLilacText
import com.example.ui.theme.SoftSuccess
import java.util.Locale

@Composable
fun CallOverlay(
    callSession: CallSessionState,
    agoraState: AgoraEngineUiState,
    activeSender: String,
    localOutgoingCallId: String? = null,
    onAcceptCall: () -> Unit,
    onDeclineOrEndCall: () -> Unit,
    onToggleMute: () -> Unit,
    onToggleSpeaker: () -> Unit,
    onSwitchCamera: () -> Unit,
    onBindLocalVideo: (FrameLayout) -> Unit,
    onBindRemoteVideo: (Int, FrameLayout) -> Unit
) {
    val shouldShow = callSession.status == CallSessionState.STATUS_RINGING ||
        callSession.status == CallSessionState.STATUS_ACTIVE
    if (!shouldShow) return

    val context = LocalContext.current
    val isVideo = callSession.callType == CallSessionState.CALL_TYPE_VIDEO
    val isOutgoingFromThisDevice = !localOutgoingCallId.isNullOrBlank() &&
        localOutgoingCallId == callSession.callId
    val isIncomingRinging = callSession.status == CallSessionState.STATUS_RINGING &&
        !isOutgoingFromThisDevice &&
        (localOutgoingCallId != null || callSession.caller != activeSender || callSession.callId.isNotBlank())
    val partnerName = if (callSession.caller == activeSender) callSession.callee else callSession.caller

    var permissionWarning by remember { mutableStateOf<String?>(null) }

    val acceptPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val micOk = results[Manifest.permission.RECORD_AUDIO] == true
        val camOk = !isVideo || results[Manifest.permission.CAMERA] == true
        if (micOk && camOk) {
            permissionWarning = null
            onAcceptCall()
        } else {
            permissionWarning = if (isVideo) {
                "Microphone and Camera permissions are required to answer a video call."
            } else {
                "Microphone permission is required to answer a voice call."
            }
        }
    }

    fun handleAcceptTap() {
        val needed = buildList {
            if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) !=
                PackageManager.PERMISSION_GRANTED
            ) {
                add(Manifest.permission.RECORD_AUDIO)
            }
            if (isVideo && ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) !=
                PackageManager.PERMISSION_GRANTED
            ) {
                add(Manifest.permission.CAMERA)
            }
        }
        if (needed.isEmpty()) {
            onAcceptCall()
        } else {
            acceptPermissionLauncher.launch(needed.toTypedArray())
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "call_pulse")
    val pulseScale by pulseTransition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(1000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    Dialog(
        onDismissRequest = {},
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = false,
            dismissOnClickOutside = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF1E0B38), RoyalVelvetBackground)
                    )
                )
                .safeDrawingPadding()
        ) {
            if (isVideo && !isIncomingRinging) {
                // Remote Video Canvas (full-screen background)
                if (agoraState.remoteUid != null) {
                    val uid = agoraState.remoteUid
                    AndroidView(
                        factory = { ctx ->
                            FrameLayout(ctx).also { frame ->
                                onBindRemoteVideo(uid, frame)
                            }
                        },
                        update = { frame ->
                            onBindRemoteVideo(uid, frame)
                        },
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Column(
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(110.dp)
                                .scale(pulseScale)
                                .clip(CircleShape)
                                .background(RoyalAmethystSurface)
                                .border(2.dp, OrchidPrimary, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            ButterflyMark(modifier = Modifier.size(56.dp), animated = true)
                        }
                        Text(
                            text = partnerName,
                            style = MaterialTheme.typography.headlineMedium,
                            color = CrispWhiteText,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (callSession.status == CallSessionState.STATUS_RINGING) {
                                "Ringing $partnerName's phone..."
                            } else {
                                "Waiting for $partnerName's video..."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = SoftLilacText
                        )
                    }
                }

                // Floating Local Preview PiP
                if (agoraState.isSdkConfigured) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.5.dp, LavenderPinkHighlight),
                        color = Color.Black,
                        shadowElevation = 10.dp,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 18.dp, end = 16.dp)
                            .size(width = 112.dp, height = 156.dp)
                    ) {
                        AndroidView(
                            factory = { ctx ->
                                FrameLayout(ctx).also { frame ->
                                    onBindLocalVideo(frame)
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                }
            } else {
                // Audio Call or Incoming Call Screen
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(136.dp)
                            .scale(pulseScale)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    listOf(OrchidPrimary.copy(alpha = 0.55f), RoyalAmethystSurface)
                                )
                            )
                            .border(2.dp, LavenderPinkHighlight, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        ButterflyMark(
                            modifier = Modifier.size(66.dp),
                            animated = true,
                            wingColor = ElectricLavender,
                            highlightColor = LavenderPinkHighlight
                        )
                    }

                    Text(
                        text = if (isIncomingRinging) callSession.caller else partnerName,
                        style = MaterialTheme.typography.headlineLarge,
                        color = CrispWhiteText,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        text = when {
                            isIncomingRinging -> "Incoming ${if (isVideo) "Video" else "Voice"} Call"
                            callSession.status == CallSessionState.STATUS_RINGING ->
                                "Calling $partnerName..."
                            else -> formatCallSeconds(agoraState.elapsedSeconds)
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = LavenderPinkHighlight
                    )
                }
            }

            // Top Call Info & Agora Configuration/Permission Notice
            Column(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = RoyalAmethystSurface.copy(alpha = 0.85f),
                    border = BorderStroke(1.dp, OrchidPrimary.copy(alpha = 0.6f))
                ) {
                    Text(
                        text = if (isVideo) "Video Call • Us" else "Voice Call • Us",
                        style = MaterialTheme.typography.labelLarge,
                        color = CrispWhiteText,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }

                val notice = permissionWarning ?: agoraState.statusMessage
                val isErrorNotice = permissionWarning != null || agoraState.lastErrorCode != null
                if (!notice.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isErrorNotice) Color(0xE6581228) else Color(0xCC23113D),
                        border = BorderStroke(
                            1.dp,
                            if (isErrorNotice) ErrorBlush else ElectricLavender.copy(alpha = 0.5f)
                        ),
                        modifier = Modifier
                            .fillMaxWidth(0.84f)
                            .testTag("call_status_notice")
                    ) {
                        Text(
                            text = notice,
                            style = MaterialTheme.typography.bodySmall,
                            color = CrispWhiteText,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }

            // Bottom Call Control Bar
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = RoyalAmethystSurface.copy(alpha = 0.92f),
                border = BorderStroke(1.dp, OrchidPrimary.copy(alpha = 0.45f)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 20.dp, vertical = 24.dp)
            ) {
                if (isIncomingRinging) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 28.dp, vertical = 16.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            IconButton(
                                onClick = onDeclineOrEndCall,
                                modifier = Modifier
                                    .size(62.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFDC2626))
                                    .testTag("call_decline_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CallEnd,
                                    contentDescription = "Decline call",
                                    tint = CrispWhiteText,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Decline",
                                style = MaterialTheme.typography.labelMedium,
                                color = ErrorBlush
                            )
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            IconButton(
                                onClick = { handleAcceptTap() },
                                modifier = Modifier
                                    .size(62.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF16A34A))
                                    .testTag("call_accept_button")
                            ) {
                                Icon(
                                    imageVector = if (isVideo) Icons.Filled.Videocam else Icons.Filled.Call,
                                    contentDescription = "Accept call",
                                    tint = CrispWhiteText,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Accept",
                                style = MaterialTheme.typography.labelMedium,
                                color = SoftSuccess
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CallControlButton(
                            icon = if (agoraState.isMuted) Icons.Filled.MicOff else Icons.Filled.Mic,
                            label = if (agoraState.isMuted) "Unmute" else "Mute",
                            active = agoraState.isMuted,
                            testTag = "call_mute_button",
                            onClick = onToggleMute
                        )

                        CallControlButton(
                            icon = if (agoraState.isSpeakerOn) {
                                Icons.AutoMirrored.Filled.VolumeUp
                            } else {
                                Icons.AutoMirrored.Filled.VolumeDown
                            },
                            label = "Speaker",
                            active = agoraState.isSpeakerOn,
                            testTag = "call_speaker_button",
                            onClick = onToggleSpeaker
                        )

                        if (isVideo) {
                            CallControlButton(
                                icon = Icons.Filled.Cameraswitch,
                                label = "Flip",
                                active = false,
                                testTag = "call_switch_camera_button",
                                onClick = onSwitchCamera
                            )
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            IconButton(
                                onClick = onDeclineOrEndCall,
                                modifier = Modifier
                                    .size(54.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFDC2626))
                                    .testTag("call_hangup_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CallEnd,
                                    contentDescription = "Hang up",
                                    tint = CrispWhiteText
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "End",
                                style = MaterialTheme.typography.labelSmall,
                                color = ErrorBlush,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CallControlButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    active: Boolean,
    testTag: String,
    onClick: () -> Unit
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconButton(
            onClick = onClick,
            modifier = Modifier
                .size(52.dp)
                .clip(CircleShape)
                .background(if (active) OrchidPrimary else Color(0xFF381A63))
                .testTag(testTag)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = CrispWhiteText
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = SoftLilacText
        )
    }
}

private fun formatCallSeconds(seconds: Long): String {
    val mins = seconds / 60L
    val secs = seconds % 60L
    return String.format(Locale.US, "%02d:%02d", mins, secs)
}
