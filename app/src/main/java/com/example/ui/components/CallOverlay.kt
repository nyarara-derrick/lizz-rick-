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
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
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
import com.example.ui.theme.ErrorBlush
import com.example.ui.theme.LocalUsAppTheme
import com.example.ui.theme.SoftSuccess
import java.util.Locale

@Composable
fun CallOverlay(
    callSession: CallSessionState,
    agoraState: AgoraEngineUiState,
    activeSender: String,
    localOutgoingCallId: String? = null,
    isMinimized: Boolean = false,
    onMinimizeCall: () -> Unit = {},
    onMessageBack: () -> Unit = onMinimizeCall,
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
    if (!shouldShow || isMinimized) return

    val appTheme = LocalUsAppTheme.current
    val context = LocalContext.current
    val isVideo = callSession.callType == CallSessionState.CALL_TYPE_VIDEO
    val isOutgoingFromThisDevice = !localOutgoingCallId.isNullOrBlank() &&
        localOutgoingCallId == callSession.callId
    val isIncomingRinging = callSession.status == CallSessionState.STATUS_RINGING &&
        !isOutgoingFromThisDevice &&
        (localOutgoingCallId != null || callSession.caller != activeSender || callSession.callId.isNotBlank())
    val partnerName = if (callSession.caller == activeSender) callSession.callee else callSession.caller
    val displaySubject = if (isIncomingRinging) callSession.caller else partnerName
    val isLizzSubject = displaySubject.equals("Lizz", ignoreCase = true)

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
        targetValue = 1.09f,
        animationSpec = infiniteRepeatable(
            animation = tween(1050, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    Dialog(
        onDismissRequest = {
            if (!isIncomingRinging) {
                onMinimizeCall()
            }
        },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = !isIncomingRinging,
            dismissOnClickOutside = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            appTheme.background,
                            appTheme.backgroundMid,
                            appTheme.container.copy(alpha = 0.38f),
                            appTheme.background
                        )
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
                        GlowingCallAvatarHero(
                            isLizz = isLizzSubject,
                            pulseScale = pulseScale
                        )
                        Text(
                            text = partnerName,
                            style = MaterialTheme.typography.headlineMedium,
                            color = appTheme.textPrimary,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (callSession.status == CallSessionState.STATUS_RINGING) {
                                "Ringing $partnerName's phone..."
                            } else {
                                "Waiting for $partnerName's video..."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = appTheme.textSecondary
                        )
                    }
                }

                // Floating Local Preview PiP
                if (agoraState.isSdkConfigured) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.5.dp, appTheme.highlight),
                        color = Color.Black,
                        shadowElevation = 10.dp,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 74.dp, end = 16.dp)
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
                // Audio Call or Incoming Call Screen with glowing concentric pulse rings
                Column(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(horizontal = 28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    GlowingCallAvatarHero(
                        isLizz = isLizzSubject,
                        pulseScale = pulseScale
                    )

                    Text(
                        text = displaySubject,
                        style = MaterialTheme.typography.headlineLarge,
                        color = appTheme.textPrimary,
                        fontWeight = FontWeight.Bold
                    )

                    Text(
                        text = when {
                            isIncomingRinging -> "Incoming ${if (isVideo) "Video" else "Voice"} Call..."
                            callSession.status == CallSessionState.STATUS_RINGING ->
                                "Calling $partnerName..."
                            else -> formatCallSeconds(agoraState.elapsedSeconds)
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = appTheme.highlight
                    )

                    if (isIncomingRinging) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(top = 6.dp)
                        ) {
                            OutlinedButton(
                                onClick = onMessageBack,
                                border = BorderStroke(1.dp, appTheme.glowBorder.copy(alpha = 0.55f)),
                                shape = RoundedCornerShape(999.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("call_message_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Forum,
                                    contentDescription = null,
                                    tint = appTheme.highlight,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Message Back",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = appTheme.textPrimary
                                )
                            }

                            OutlinedButton(
                                onClick = onDeclineOrEndCall,
                                border = BorderStroke(1.dp, appTheme.outline),
                                shape = RoundedCornerShape(999.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("call_decline_voice_note_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Mic,
                                    contentDescription = null,
                                    tint = appTheme.secondary,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Decline with Voice Note",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = appTheme.textSecondary
                                )
                            }
                        }
                    }
                }
            }

            // Top Call Info, Minimize / Back to App Action & Notice
            Column(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = appTheme.surface.copy(alpha = 0.88f),
                        border = BorderStroke(1.dp, appTheme.glowBorder.copy(alpha = 0.6f))
                    ) {
                        Text(
                            text = if (isVideo) "Video Call • Us" else "Voice Call • Us",
                            style = MaterialTheme.typography.labelLarge,
                            color = appTheme.textPrimary,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                        )
                    }

                    if (!isIncomingRinging) {
                        Surface(
                            onClick = onMinimizeCall,
                            shape = RoundedCornerShape(999.dp),
                            color = appTheme.surface.copy(alpha = 0.92f),
                            border = BorderStroke(1.dp, appTheme.highlight.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("call_minimize_button")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.KeyboardArrowDown,
                                    contentDescription = "Minimize call and return to app",
                                    tint = appTheme.highlight,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = "Back to App",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = appTheme.textPrimary
                                )
                            }
                        }
                    }
                }

                val notice = permissionWarning ?: agoraState.statusMessage
                val isErrorNotice = permissionWarning != null || agoraState.lastErrorCode != null
                if (!notice.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (isErrorNotice) Color(0xE6581228) else appTheme.surface.copy(alpha = 0.9f),
                        border = BorderStroke(
                            1.dp,
                            if (isErrorNotice) ErrorBlush else appTheme.glowBorder.copy(alpha = 0.55f)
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
                color = appTheme.surface.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, appTheme.glowBorder.copy(alpha = 0.45f)),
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
                                    .minimumInteractiveComponentSize()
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
                                    .minimumInteractiveComponentSize()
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
                                    .minimumInteractiveComponentSize()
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
private fun GlowingCallAvatarHero(
    isLizz: Boolean,
    pulseScale: Float
) {
    val appTheme = LocalUsAppTheme.current
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(182.dp)
    ) {
        // Outer concentric halo ring
        Box(
            modifier = Modifier
                .size(172.dp)
                .scale(pulseScale)
                .clip(CircleShape)
                .border(1.5.dp, appTheme.glowBorder.copy(alpha = 0.28f), CircleShape)
        )
        // Middle concentric halo ring
        Box(
            modifier = Modifier
                .size(148.dp)
                .scale((pulseScale + 1f) / 2f)
                .clip(CircleShape)
                .border(1.5.dp, appTheme.highlight.copy(alpha = 0.42f), CircleShape)
        )
        // Core glowing medallion
        Box(
            modifier = Modifier
                .size(124.dp)
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(
                            appTheme.primary.copy(alpha = 0.48f),
                            appTheme.surface
                        )
                    )
                )
                .border(2.dp, appTheme.highlight, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            if (isLizz) {
                ButterflyMark(
                    modifier = Modifier.size(62.dp),
                    animated = true,
                    wingColor = appTheme.primary,
                    highlightColor = appTheme.highlight
                )
            } else {
                CatEmblem(
                    modifier = Modifier.size(64.dp),
                    coatColor = appTheme.secondary,
                    highlightColor = appTheme.highlight
                )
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
    val appTheme = LocalUsAppTheme.current
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        IconButton(
            onClick = onClick,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .size(52.dp)
                .clip(CircleShape)
                .background(if (active) appTheme.primary else appTheme.surfaceHigh)
                .testTag(testTag)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = appTheme.textPrimary
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = appTheme.textSecondary
        )
    }
}

private fun formatCallSeconds(seconds: Long): String {
    val mins = seconds / 60L
    val secs = seconds % 60L
    return String.format(Locale.US, "%02d:%02d", mins, secs)
}
