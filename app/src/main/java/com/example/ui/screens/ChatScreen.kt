package com.example.ui.screens

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Mood
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import coil.compose.AsyncImage
import com.example.audio.RecordedVoiceNote
import com.example.audio.VoicePlaybackState
import com.example.data.local.ChatMessageEntity
import com.example.media.ChatMediaHelper
import com.example.ui.TimeUtils
import com.example.ui.components.ButterflyMark
import com.example.ui.components.CatEmblem
import com.example.ui.components.ChatVideoPlayerCard
import com.example.ui.components.FloatingButterfliesOverlay
import com.example.ui.components.FullscreenVideoPlayerDialog
import com.example.ui.components.SenderAvatar
import com.example.ui.components.ThemeSwitcherPill
import com.example.ui.theme.ChatThemePalette
import com.example.ui.theme.ChatThemes
import com.example.ui.theme.ErrorBlush
import com.example.ui.theme.LocalUsAppTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.Locale
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    messages: List<ChatMessageEntity>,
    activeSender: String,
    chatThemeId: String,
    voicePlaybackState: VoicePlaybackState,
    isRecordingVoice: Boolean,
    recordingElapsedMs: Long,
    autoCompletedVoiceNote: RecordedVoiceNote? = null,
    isCompressingVideo: Boolean = false,
    chatMediaError: String?,
    onSelectSender: (String) -> Unit,
    onSelectTheme: (String) -> Unit,
    onOpenAppThemePicker: () -> Unit = {},
    onSendText: (String) -> Unit,
    onSendImage: (Uri, String) -> Unit,
    onSendVoice: (String, Long) -> Unit,
    onSendVideo: (Uri, String) -> Unit = { _, _ -> },
    onToggleMessageLike: (Int) -> Unit = {},
    onDeleteMessage: (Int) -> Unit = {},
    onStartVoiceRecording: () -> Boolean,
    onStopVoiceRecording: () -> RecordedVoiceNote?,
    onCancelVoiceRecording: () -> Unit,
    onConsumeAutoCompletedVoiceNote: () -> Unit = {},
    onToggleVoicePlayback: (String, Long) -> Unit,
    onToggleChatVoicePlayback: ((ChatMessageEntity) -> Unit)? = null,
    onStartCall: (isVideo: Boolean) -> Unit,
    onClearChatMediaError: () -> Unit,
    onClearVoicePlaybackError: () -> Unit,
    contentPadding: PaddingValues
) {
    val context = LocalContext.current
    val appTheme = LocalUsAppTheme.current
    val theme = remember(chatThemeId) { ChatThemes.byId(chatThemeId) }

    val bgTop by animateColorAsState(theme.backgroundTop, tween(450), label = "chat_bg_top")
    val bgBottom by animateColorAsState(theme.backgroundBottom, tween(450), label = "chat_bg_bottom")
    val headerBg by animateColorAsState(theme.headerSurface, tween(450), label = "chat_header_bg")
    val accent by animateColorAsState(theme.accentColor, tween(450), label = "chat_accent")

    var draftText by remember { mutableStateOf("") }
    var showThemeSheet by remember { mutableStateOf(false) }
    var showEmojiStrip by remember { mutableStateOf(false) }
    var showVideoSourceDialog by remember { mutableStateOf(false) }
    var previewImageModel by remember { mutableStateOf<Any?>(null) }
    var previewVideoPath by remember { mutableStateOf<String?>(null) }
    var pendingDeleteMessage by remember { mutableStateOf<ChatMessageEntity?>(null) }
    var pendingCaptureUri by remember { mutableStateOf<Uri?>(null) }
    var permissionNotice by remember { mutableStateOf<String?>(null) }

    val listState = rememberLazyListState()

    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    LaunchedEffect(autoCompletedVoiceNote) {
        autoCompletedVoiceNote?.let { completed ->
            onSendVoice(completed.filePath, completed.durationMs)
            onConsumeAutoCompletedVoiceNote()
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onSendImage(uri, draftText)
            draftText = ""
        }
    }

    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onSendVideo(uri, draftText)
            draftText = ""
        }
    }

    val captureVideoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CaptureVideo()
    ) { saved ->
        val capturedUri = pendingCaptureUri
        pendingCaptureUri = null
        if (saved && capturedUri != null) {
            onSendVideo(capturedUri, draftText)
            draftText = ""
        }
    }

    val cameraVideoPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permissionNotice = null
            val uri = createCaptureVideoUri(context)
            pendingCaptureUri = uri
            captureVideoLauncher.launch(uri)
        } else {
            permissionNotice = "Camera permission is needed to record a video clip."
        }
    }

    val voiceRecordPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permissionNotice = null
            if (!onStartVoiceRecording()) {
                permissionNotice = "Microphone is busy right now. Try again in a moment."
            }
        } else {
            permissionNotice = "Microphone permission is needed to record voice notes."
        }
    }

    val audioCallPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permissionNotice = null
            onStartCall(false)
        } else {
            permissionNotice = "Microphone permission is needed to place a voice call."
        }
    }

    val videoCallPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val micGranted = results[Manifest.permission.RECORD_AUDIO] == true
        val camGranted = results[Manifest.permission.CAMERA] == true
        if (micGranted && camGranted) {
            permissionNotice = null
            onStartCall(true)
        } else {
            permissionNotice = "Microphone and Camera permissions are needed for video calls."
        }
    }

    fun handleRecordButtonTap() {
        if (isRecordingVoice) {
            val recorded = onStopVoiceRecording()
            if (recorded != null) {
                onSendVoice(recorded.filePath, recorded.durationMs)
            } else {
                permissionNotice = "Voice note was too short or failed to save."
            }
        } else {
            val hasMic = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            if (hasMic) {
                if (!onStartVoiceRecording()) {
                    permissionNotice = "Unable to start voice recording right now."
                }
            } else {
                voiceRecordPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    fun handleCallTap(isVideo: Boolean) {
        val hasMic = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED
        if (!isVideo) {
            if (hasMic) {
                onStartCall(false)
            } else {
                audioCallPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        } else {
            val hasCam = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
            if (hasMic && hasCam) {
                onStartCall(true)
            } else {
                videoCallPermissionLauncher.launch(
                    arrayOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.CAMERA)
                )
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(bgTop, bgBottom)))
    ) {
        if (theme.showButterflies) {
            FloatingButterfliesOverlay(
                count = 4,
                includeSparkleHearts = false,
                modifier = Modifier.fillMaxSize()
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(contentPadding)
                .widthIn(max = 680.dp)
                .align(Alignment.Center)
        ) {
            // Top Obsidian Private DM Header with Synced Chat Theme Picker & Call Actions
            Surface(
                color = headerBg.copy(alpha = 0.96f),
                shadowElevation = 6.dp,
                border = BorderStroke(1.dp, appTheme.outline)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SenderAvatar(sender = if (activeSender == "Rick") "Lizz" else "Rick", size = 34.dp, animated = true)
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Rick & Lizz • Private DMs",
                            style = MaterialTheme.typography.titleMedium,
                            color = appTheme.textPrimary,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Chat Mood: ${theme.displayName}",
                            style = MaterialTheme.typography.bodySmall,
                            color = theme.highlightColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(
                        onClick = { showThemeSheet = true },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("chat_theme_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Palette,
                            contentDescription = "Choose chat theme",
                            tint = theme.highlightColor
                        )
                    }
                    IconButton(
                        onClick = { handleCallTap(isVideo = false) },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("chat_audio_call_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Call,
                            contentDescription = "Start audio call",
                            tint = appTheme.textPrimary
                        )
                    }
                    IconButton(
                        onClick = { handleCallTap(isVideo = true) },
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("chat_video_call_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Videocam,
                            contentDescription = "Start video call",
                            tint = accent
                        )
                    }
                }
            }

            // Error notice banner
            val activeError = permissionNotice ?: chatMediaError ?: voicePlaybackState.errorMessage
            AnimatedVisibility(visible = activeError != null) {
                activeError?.let { errorMsg ->
                    Surface(
                        color = Color(0xFF4C1125),
                        border = BorderStroke(1.dp, ErrorBlush.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Filled.ErrorOutline,
                                contentDescription = "Notice",
                                tint = ErrorBlush,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = errorMsg,
                                style = MaterialTheme.typography.bodySmall,
                                color = appTheme.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = {
                                    permissionNotice = null
                                    onClearChatMediaError()
                                    onClearVoicePlaybackError()
                                },
                                modifier = Modifier.minimumInteractiveComponentSize()
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Dismiss error",
                                    tint = appTheme.textPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Messages Stream
            if (messages.isEmpty()) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = appTheme.surface.copy(alpha = 0.94f)),
                        border = BorderStroke(1.dp, appTheme.outline),
                        shape = RoundedCornerShape(24.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ButterflyMark(
                                modifier = Modifier.size(48.dp),
                                animated = true,
                                wingColor = accent,
                                highlightColor = theme.highlightColor
                            )
                            Text(
                                text = "Rick & Lizz's Private Space",
                                style = MaterialTheme.typography.titleMedium,
                                color = appTheme.textPrimary,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Send sweet texts, cute photos, video clips, voice notes, or double-tap any message to like it.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = appTheme.textSecondary,
                                textAlign = TextAlign.Center
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf("Miss you", "Thinking of you").forEach { quick ->
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = appTheme.container,
                                        border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
                                        modifier = Modifier.clickable { onSendText(quick) }
                                    ) {
                                        Text(
                                            text = quick,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = appTheme.textPrimary,
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(messages, key = { it.id }) { message ->
                        ChatMessageBubble(
                            message = message,
                            isOwnMessage = message.sender == activeSender,
                            theme = theme,
                            voicePlaybackState = voicePlaybackState,
                            onImageClick = { previewImageModel = it },
                            onVideoFullscreenClick = { previewVideoPath = it },
                            onToggleVoicePlayback = onToggleVoicePlayback,
                            onToggleChatVoicePlayback = onToggleChatVoicePlayback,
                            onToggleLike = { onToggleMessageLike(message.id) },
                            onRequestDelete = { pendingDeleteMessage = message }
                        )
                    }
                }
            }

            AnimatedVisibility(visible = isCompressingVideo) {
                Surface(
                    color = appTheme.surface.copy(alpha = 0.96f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.55f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                        .testTag("chat_video_compressing_banner")
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Compressing & trimming video to fit under 500 KB...",
                            style = MaterialTheme.typography.labelMedium,
                            color = appTheme.textPrimary
                        )
                        LinearProgressIndicator(
                            color = theme.highlightColor,
                            trackColor = theme.partnerBubble,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(4.dp)
                                .clip(RoundedCornerShape(999.dp))
                        )
                    }
                }
            }

            // Bottom Composer Card + Theme Switcher Pill
            Surface(
                color = headerBg.copy(alpha = 0.98f),
                tonalElevation = 8.dp,
                border = BorderStroke(1.dp, appTheme.outline),
                shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Sender toggle pills with stylized CatEmblem (Rick) & ButterflyMark (Lizz)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Sending as:",
                            style = MaterialTheme.typography.labelMedium,
                            color = appTheme.textSecondary
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            listOf("Rick", "Lizz").forEach { name ->
                                val isSelected = activeSender == name
                                val chipBg = if (isSelected) accent else appTheme.surfaceHigh
                                val chipText = if (isSelected) Color(0xFF0E0D12) else appTheme.textSecondary
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = chipBg,
                                    border = BorderStroke(
                                        width = 1.dp,
                                        color = if (isSelected) theme.highlightColor else appTheme.outline
                                    ),
                                    modifier = Modifier
                                        .heightIn(min = 36.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable { onSelectSender(name) }
                                        .testTag("sender_toggle_${name.lowercase(Locale.US)}")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (name == "Rick") {
                                            CatEmblem(
                                                modifier = Modifier.size(16.dp),
                                                coatColor = if (isSelected) Color(0xFF0E0D12) else appTheme.secondary,
                                                highlightColor = if (isSelected) appTheme.primary else appTheme.highlight
                                            )
                                        } else {
                                            ButterflyMark(
                                                modifier = Modifier.size(16.dp),
                                                animated = false,
                                                wingColor = if (isSelected) Color(0xFF0E0D12) else appTheme.primary,
                                                highlightColor = if (isSelected) appTheme.primary else appTheme.highlight
                                            )
                                        }
                                        Text(
                                            text = name,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = chipText
                                        )
                                    }
                                }
                            }
                        }
                    }

                    AnimatedVisibility(visible = showEmojiStrip) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(vertical = 2.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf("💜", "🦋", "🐱", "✨", "🫶", "🥰", "😘", "🌙").forEach { emoji ->
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = appTheme.surfaceHigh,
                                    border = BorderStroke(1.dp, appTheme.outline),
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .clickable {
                                            draftText += emoji
                                        }
                                ) {
                                    Text(
                                        text = emoji,
                                        style = MaterialTheme.typography.titleMedium,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (isRecordingVoice) {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = appTheme.surfaceHigh,
                            border = BorderStroke(1.dp, ErrorBlush.copy(alpha = 0.7f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(ErrorBlush)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Recording voice note • ${formatDurationMs(recordingElapsedMs)} / 0:30",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = appTheme.textPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = onCancelVoiceRecording,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("chat_cancel_voice_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Close,
                                        contentDescription = "Cancel voice note",
                                        tint = ErrorBlush
                                    )
                                }
                                IconButton(
                                    onClick = { handleRecordButtonTap() },
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("chat_send_voice_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Send,
                                        contentDescription = "Stop and send voice note",
                                        tint = theme.highlightColor
                                    )
                                }
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("chat_attach_photo_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AddPhotoAlternate,
                                    contentDescription = "Attach photo",
                                    tint = theme.highlightColor
                                )
                            }

                            IconButton(
                                onClick = { showVideoSourceDialog = true },
                                enabled = !isCompressingVideo,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("chat_attach_video_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.VideoLibrary,
                                    contentDescription = "Attach or record video",
                                    tint = theme.highlightColor
                                )
                            }

                            IconButton(
                                onClick = { handleRecordButtonTap() },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("chat_record_voice_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Mic,
                                    contentDescription = "Record voice note",
                                    tint = accent
                                )
                            }

                            IconButton(
                                onClick = { showEmojiStrip = !showEmojiStrip },
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("chat_emoji_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Mood,
                                    contentDescription = "Quick emojis",
                                    tint = if (showEmojiStrip) theme.highlightColor else appTheme.textSecondary
                                )
                            }

                            OutlinedTextField(
                                value = draftText,
                                onValueChange = { draftText = it },
                                placeholder = {
                                    Text(
                                        text = "Message as $activeSender...",
                                        color = appTheme.textSecondary.copy(alpha = 0.65f)
                                    )
                                },
                                singleLine = false,
                                maxLines = 4,
                                shape = RoundedCornerShape(22.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = appTheme.textPrimary,
                                    unfocusedTextColor = appTheme.textPrimary,
                                    focusedContainerColor = appTheme.surfaceHigh,
                                    unfocusedContainerColor = appTheme.surface,
                                    focusedBorderColor = accent,
                                    unfocusedBorderColor = appTheme.outline,
                                    cursorColor = theme.highlightColor
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("chat_message_input")
                            )

                            val canSend = draftText.isNotBlank()
                            IconButton(
                                onClick = {
                                    val clean = draftText.trim()
                                    if (clean.isNotEmpty()) {
                                        onSendText(clean)
                                        draftText = ""
                                    }
                                },
                                enabled = canSend,
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (canSend) accent else appTheme.surfaceHigh
                                    )
                                    .testTag("chat_send_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                    contentDescription = "Send message",
                                    tint = if (canSend) Color(0xFF0E0D12) else appTheme.textSecondary.copy(alpha = 0.45f)
                                )
                            }
                        }
                    }

                    // Theme switcher pill above bottom bar
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        ThemeSwitcherPill(
                            activeTheme = appTheme,
                            onClick = onOpenAppThemePicker
                        )
                    }
                }
            }
        }
    }

    // Synced Chat Theme Picker ModalBottomSheet
    if (showThemeSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showThemeSheet = false },
            sheetState = sheetState,
            containerColor = appTheme.surface,
            contentColor = appTheme.textPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ButterflyMark(
                        modifier = Modifier.size(26.dp),
                        animated = true,
                        wingColor = appTheme.primary,
                        highlightColor = appTheme.highlight
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Synced Chat Themes",
                        style = MaterialTheme.typography.titleLarge,
                        color = appTheme.textPrimary
                    )
                }
                Text(
                    text = "Pick a mood for your DMs — it syncs live on both Rick's and Lizz's phones.",
                    style = MaterialTheme.typography.bodySmall,
                    color = appTheme.textSecondary
                )

                ChatThemes.all.forEach { option ->
                    val selected = option.id == theme.id
                    Card(
                        onClick = {
                            onSelectTheme(option.id)
                            showThemeSheet = false
                        },
                        colors = CardDefaults.cardColors(containerColor = option.cardSurface),
                        border = BorderStroke(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) option.highlightColor else option.cardBorder.copy(alpha = 0.5f)
                        ),
                        shape = RoundedCornerShape(18.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("chat_theme_option_${option.id}")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(
                                            listOf(option.myBubbleStart, option.accentColor)
                                        )
                                    )
                                    .border(1.5.dp, option.highlightColor, CircleShape)
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = option.displayName,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = appTheme.textPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = option.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = appTheme.textSecondary
                                )
                            }
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = "Selected theme",
                                    tint = option.highlightColor
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Video source chooser (Gallery or Camera)
    if (showVideoSourceDialog) {
        Dialog(
            onDismissRequest = { showVideoSourceDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = appTheme.surface,
                border = BorderStroke(1.dp, appTheme.outline),
                tonalElevation = 8.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .widthIn(max = 420.dp)
                    .testTag("chat_video_source_dialog")
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Send a Video Clip",
                        style = MaterialTheme.typography.headlineSmall,
                        color = appTheme.textPrimary
                    )
                    Text(
                        text = "Short clips are compressed client-side under 500 KB so they sync cleanly between both phones.",
                        style = MaterialTheme.typography.bodySmall,
                        color = appTheme.textSecondary
                    )
                    Button(
                        onClick = {
                            showVideoSourceDialog = false
                            videoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                            )
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = theme.accentColor,
                            contentColor = Color(0xFF0E0D12)
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("chat_pick_video_gallery_button")
                    ) {
                        Icon(Icons.Filled.VideoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Choose Video from Gallery")
                    }
                    OutlinedButton(
                        onClick = {
                            showVideoSourceDialog = false
                            val hasCam = ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.CAMERA
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasCam) {
                                val uri = createCaptureVideoUri(context)
                                pendingCaptureUri = uri
                                captureVideoLauncher.launch(uri)
                            } else {
                                cameraVideoPermissionLauncher.launch(Manifest.permission.CAMERA)
                            }
                        },
                        border = BorderStroke(1.dp, theme.highlightColor.copy(alpha = 0.6f)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("chat_capture_video_camera_button")
                    ) {
                        Icon(Icons.Filled.Videocam, contentDescription = null, tint = theme.highlightColor, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Record Video Clip", color = theme.highlightColor)
                    }
                    TextButton(
                        onClick = { showVideoSourceDialog = false },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("Cancel", color = appTheme.textSecondary)
                    }
                }
            }
        }
    }

    // Individual Message Delete Confirmation Dialog
    pendingDeleteMessage?.let { target ->
        Dialog(
            onDismissRequest = { pendingDeleteMessage = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = appTheme.surface,
                border = BorderStroke(1.dp, ErrorBlush.copy(alpha = 0.45f)),
                tonalElevation = 8.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp)
                    .widthIn(max = 400.dp)
                    .testTag("chat_delete_dialog")
            ) {
                Column(
                    modifier = Modifier.padding(22.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Delete this message?",
                        style = MaterialTheme.typography.headlineSmall,
                        color = appTheme.textPrimary
                    )
                    Text(
                        text = "Only this message will be removed from your chat on both devices.",
                        style = MaterialTheme.typography.bodySmall,
                        color = appTheme.textSecondary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End)
                    ) {
                        TextButton(onClick = { pendingDeleteMessage = null }) {
                            Text("Cancel", color = appTheme.textSecondary)
                        }
                        Button(
                            onClick = {
                                onDeleteMessage(target.id)
                                pendingDeleteMessage = null
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ErrorBlush,
                                contentColor = Color(0xFF0E0D12)
                            ),
                            modifier = Modifier.testTag("chat_delete_confirm_button")
                        ) {
                            Text("Delete")
                        }
                    }
                }
            }
        }
    }

    // Full-screen Photo Preview Dialog
    previewImageModel?.let { model ->
        Dialog(
            onDismissRequest = { previewImageModel = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.94f))
                    .clickable { previewImageModel = null },
                contentAlignment = Alignment.Center
            ) {
                if (model is Bitmap) {
                    Image(
                        bitmap = model.asImageBitmap(),
                        contentDescription = "Shared photo preview",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp)
                    )
                } else {
                    AsyncImage(
                        model = model,
                        contentDescription = "Shared photo preview",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(16.dp)
                    )
                }
                IconButton(
                    onClick = { previewImageModel = null },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(20.dp)
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.6f))
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close photo preview",
                        tint = Color.White
                    )
                }
            }
        }
    }

    previewVideoPath?.let { path ->
        FullscreenVideoPlayerDialog(
            videoPath = path,
            onDismiss = { previewVideoPath = null }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ChatMessageBubble(
    message: ChatMessageEntity,
    isOwnMessage: Boolean,
    theme: ChatThemePalette,
    voicePlaybackState: VoicePlaybackState,
    onImageClick: (Any) -> Unit,
    onVideoFullscreenClick: (String) -> Unit,
    onToggleVoicePlayback: (String, Long) -> Unit,
    onToggleChatVoicePlayback: ((ChatMessageEntity) -> Unit)?,
    onToggleLike: () -> Unit,
    onRequestDelete: () -> Unit
) {
    val context = LocalContext.current
    val appTheme = LocalUsAppTheme.current
    val haptics = LocalHapticFeedback.current
    val alignment = if (isOwnMessage) Alignment.End else Alignment.Start
    val bubbleShape = RoundedCornerShape(
        topStart = 18.dp,
        topEnd = 18.dp,
        bottomStart = if (isOwnMessage) 18.dp else 4.dp,
        bottomEnd = if (isOwnMessage) 4.dp else 18.dp
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("chat_message_item_${message.id}"),
        horizontalAlignment = alignment
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
        ) {
            SenderAvatar(sender = message.sender, size = 18.dp)
            Text(
                text = message.sender,
                style = MaterialTheme.typography.labelSmall,
                color = if (isOwnMessage) theme.highlightColor else theme.accentColor,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "• ${TimeUtils.formatMessageTime(message.timestamp)}",
                style = MaterialTheme.typography.labelSmall,
                color = appTheme.textSecondary.copy(alpha = 0.72f)
            )
            if (message.pendingSync) {
                Icon(
                    imageVector = Icons.Filled.Schedule,
                    contentDescription = "Pending sync",
                    tint = appTheme.textSecondary.copy(alpha = 0.7f),
                    modifier = Modifier.size(12.dp)
                )
            } else {
                Icon(
                    imageVector = Icons.Filled.DoneAll,
                    contentDescription = "Delivered",
                    tint = theme.highlightColor.copy(alpha = 0.85f),
                    modifier = Modifier.size(13.dp)
                )
            }
        }

        val bubbleModifier = if (isOwnMessage) {
            Modifier
                .widthIn(max = 315.dp)
                .clip(bubbleShape)
                .background(Brush.linearGradient(listOf(theme.myBubbleStart, theme.myBubbleEnd)))
                .border(1.dp, theme.highlightColor.copy(alpha = 0.28f), bubbleShape)
        } else {
            Modifier
                .widthIn(max = 315.dp)
                .clip(bubbleShape)
                .background(theme.partnerBubble)
                .border(1.dp, theme.partnerBubbleBorder.copy(alpha = 0.6f), bubbleShape)
        }

        Box(
            modifier = bubbleModifier
                .combinedClickable(
                    onClick = {},
                    onDoubleClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleLike()
                    },
                    onLongClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onRequestDelete()
                    }
                )
                .testTag("chat_bubble_${message.id}")
        ) {
            Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                when (message.mediaType) {
                    "image" -> {
                        val validLocalImage = remember(message.localMediaPath) {
                            message.localMediaPath?.takeIf { ChatMediaHelper.isLocalMediaAvailable(it) }
                        }
                        val decodedBitmap by produceState<Bitmap?>(
                            initialValue = null,
                            message.remoteId,
                            message.mediaData
                        ) {
                            value = if (!message.mediaData.isNullOrBlank()) {
                                withContext(Dispatchers.IO) {
                                    ChatMediaHelper.decodeBase64ToBitmap(message.mediaData)
                                }
                            } else {
                                null
                            }
                        }
                        val imageModel: Any? = decodedBitmap ?: validLocalImage ?: message.mediaUrl
                        if (decodedBitmap != null) {
                            val bmp = decodedBitmap!!
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Photo from ${message.sender}",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 140.dp, max = 240.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onImageClick(bmp) }
                            )
                        } else if (imageModel != null) {
                            AsyncImage(
                                model = imageModel,
                                contentDescription = "Photo from ${message.sender}",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 140.dp, max = 240.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { onImageClick(imageModel) }
                            )
                        } else {
                            Text(
                                text = "Photo unavailable offline",
                                style = MaterialTheme.typography.bodySmall,
                                color = ErrorBlush
                            )
                        }
                    }

                    "video" -> {
                        val resolvedVideoPath by produceState<String?>(
                            initialValue = message.localMediaPath?.takeIf {
                                ChatMediaHelper.isLocalMediaAvailable(it)
                            },
                            message.remoteId,
                            message.localMediaPath,
                            message.mediaData
                        ) {
                            value = ChatMediaHelper.ensureVideoFilePath(
                                context = context,
                                remoteId = message.remoteId,
                                localMediaPath = message.localMediaPath,
                                mediaData = message.mediaData
                            )
                        }
                        val videoKb = remember(resolvedVideoPath, message.mediaData) {
                            val bytes = when {
                                !resolvedVideoPath.isNullOrBlank() && File(resolvedVideoPath!!).exists() ->
                                    File(resolvedVideoPath!!).length()
                                !message.mediaData.isNullOrBlank() ->
                                    ((message.mediaData.length * 3L) / 4L)
                                else -> 0L
                            }
                            ((bytes + 512L) / 1024L).coerceAtLeast(1L)
                        }
                        if (!resolvedVideoPath.isNullOrBlank()) {
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                ChatVideoPlayerCard(
                                    videoPath = resolvedVideoPath!!,
                                    durationMs = message.voiceDurationMs,
                                    messageId = message.id,
                                    accentColor = theme.accentColor,
                                    highlightColor = theme.highlightColor,
                                    onOpenFullscreen = onVideoFullscreenClick
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = appTheme.background.copy(alpha = 0.72f)
                                    ) {
                                        Text(
                                            text = formatDurationMs(message.voiceDurationMs),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = theme.highlightColor,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = appTheme.background.copy(alpha = 0.72f)
                                    ) {
                                        Text(
                                            text = "$videoKb KB",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = appTheme.textSecondary,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                        } else {
                            Text(
                                text = "Video clip unavailable offline",
                                style = MaterialTheme.typography.bodySmall,
                                color = ErrorBlush
                            )
                        }
                    }

                    "audio" -> {
                        val resolvedAudioPath by produceState<String?>(
                            initialValue = message.localMediaPath?.takeIf {
                                ChatMediaHelper.isLocalMediaAvailable(it)
                            },
                            message.remoteId,
                            message.localMediaPath,
                            message.mediaData,
                            message.mediaUrl
                        ) {
                            value = ChatMediaHelper.ensureAudioFilePath(
                                context = context,
                                remoteId = message.remoteId,
                                localMediaPath = message.localMediaPath,
                                mediaData = message.mediaData
                            ) ?: message.mediaUrl
                        }

                        val canPlay = !resolvedAudioPath.isNullOrBlank() || !message.mediaData.isNullOrBlank()
                        val isActiveTrack = !resolvedAudioPath.isNullOrBlank() &&
                            voicePlaybackState.activePath == resolvedAudioPath
                        val isPlayingThis = isActiveTrack && voicePlaybackState.isPlaying
                        val duration = if (isActiveTrack && voicePlaybackState.durationMs > 0L) {
                            voicePlaybackState.durationMs
                        } else {
                            message.voiceDurationMs.coerceAtLeast(1000L)
                        }
                        val progress = if (isActiveTrack && duration > 0L) {
                            (voicePlaybackState.positionMs.toFloat() / duration.toFloat()).coerceIn(0f, 1f)
                        } else {
                            0f
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Button(
                                onClick = {
                                    val path = resolvedAudioPath
                                    if (!path.isNullOrBlank()) {
                                        onToggleVoicePlayback(path, message.voiceDurationMs)
                                    } else {
                                        onToggleChatVoicePlayback?.invoke(message)
                                    }
                                },
                                enabled = canPlay,
                                shape = CircleShape,
                                contentPadding = PaddingValues(0.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = theme.highlightColor,
                                    contentColor = Color(0xFF0E0D12)
                                ),
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = if (isPlayingThis) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = if (isPlayingThis) "Pause voice note" else "Play voice note"
                                )
                            }

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                VoiceWaveformBars(
                                    progress = progress,
                                    activeColor = theme.highlightColor,
                                    inactiveColor = Color.White.copy(alpha = 0.25f)
                                )
                                val shownMs = if (isActiveTrack && voicePlaybackState.positionMs > 0L) {
                                    voicePlaybackState.positionMs
                                } else {
                                    duration
                                }
                                Text(
                                    text = if (canPlay) {
                                        "Voice note • ${formatDurationMs(shownMs)}"
                                    } else {
                                        "Voice note unavailable"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isOwnMessage) theme.myBubbleText else theme.partnerBubbleText
                                )
                            }
                        }
                    }
                }

                if (message.text.isNotBlank()) {
                    Text(
                        text = message.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (isOwnMessage) theme.myBubbleText else theme.partnerBubbleText
                    )
                }
            }
        }

        // Reaction / "Seen & Liked" status + quick like & delete actions
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
        ) {
            if (message.isLiked) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = appTheme.surface,
                    border = BorderStroke(1.dp, theme.highlightColor.copy(alpha = 0.55f)),
                    modifier = Modifier.testTag("chat_liked_badge_${message.id}")
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Favorite,
                            contentDescription = null,
                            tint = theme.highlightColor,
                            modifier = Modifier.size(11.dp)
                        )
                        Text(
                            text = "Seen & liked by ${message.likedBy ?: "Partner"}",
                            style = MaterialTheme.typography.labelSmall,
                            color = appTheme.textPrimary
                        )
                    }
                }
            }

            IconButton(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onToggleLike()
                },
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("chat_like_button_${message.id}")
            ) {
                Icon(
                    imageVector = if (message.isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                    contentDescription = if (message.isLiked) "Unlike message" else "Like message",
                    tint = if (message.isLiked) theme.highlightColor else appTheme.textSecondary.copy(alpha = 0.7f),
                    modifier = Modifier.size(16.dp)
                )
            }

            IconButton(
                onClick = onRequestDelete,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .testTag("chat_delete_button_${message.id}")
            ) {
                Icon(
                    imageVector = Icons.Filled.DeleteOutline,
                    contentDescription = "Delete message",
                    tint = appTheme.textSecondary.copy(alpha = 0.65f),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun VoiceWaveformBars(
    progress: Float,
    activeColor: Color,
    inactiveColor: Color,
    modifier: Modifier = Modifier
) {
    val heights = remember {
        listOf(0.35f, 0.7f, 0.5f, 0.95f, 0.65f, 0.45f, 0.85f, 0.6f, 0.9f, 0.55f, 0.75f, 0.4f, 0.8f, 0.5f)
    }
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(22.dp)
    ) {
        val barCount = heights.size
        val step = size.width / barCount
        val barWidth = (step * 0.55f).coerceAtLeast(2.dp.toPx())
        heights.forEachIndexed { idx, frac ->
            val barProgress = (idx + 1).toFloat() / barCount.toFloat()
            val color = if (progress > 0f && barProgress <= progress) activeColor else inactiveColor
            val barHeight = size.height * frac
            val top = (size.height - barHeight) / 2f
            drawRoundRect(
                color = color,
                topLeft = Offset(idx * step + (step - barWidth) / 2f, top),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

private fun createCaptureVideoUri(context: Context): Uri {
    val dir = File(context.cacheDir, "chat_video_capture").apply {
        if (!exists()) mkdirs()
    }
    val file = File(dir, "capture_${UUID.randomUUID()}.mp4")
    return FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
}

private fun formatDurationMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return String.format(Locale.US, "%d:%02d", min, sec)
}
