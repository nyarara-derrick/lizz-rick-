package com.example.ui.screens

import android.Manifest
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
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Videocam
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
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.audio.RecordedVoiceNote
import com.example.audio.VoicePlaybackState
import com.example.data.local.ChatMessageEntity
import com.example.media.ChatMediaHelper
import com.example.ui.TimeUtils
import com.example.ui.components.ButterflyMark
import com.example.ui.components.FloatingButterfliesOverlay
import com.example.ui.theme.ChatThemePalette
import com.example.ui.theme.ChatThemes
import com.example.ui.theme.CrispWhiteText
import com.example.ui.theme.ErrorBlush
import com.example.ui.theme.RoyalAmethystSurface
import com.example.ui.theme.SoftLilacText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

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
    chatMediaError: String?,
    onSelectSender: (String) -> Unit,
    onSelectTheme: (String) -> Unit,
    onSendText: (String) -> Unit,
    onSendImage: (Uri, String) -> Unit,
    onSendVoice: (String, Long) -> Unit,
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
    val theme = remember(chatThemeId) { ChatThemes.byId(chatThemeId) }

    val bgTop by animateColorAsState(theme.backgroundTop, tween(450), label = "chat_bg_top")
    val bgBottom by animateColorAsState(theme.backgroundBottom, tween(450), label = "chat_bg_bottom")
    val headerBg by animateColorAsState(theme.headerSurface, tween(450), label = "chat_header_bg")
    val accent by animateColorAsState(theme.accentColor, tween(450), label = "chat_accent")

    var draftText by remember { mutableStateOf("") }
    var showThemeSheet by remember { mutableStateOf(false) }
    var previewImageModel by remember { mutableStateOf<Any?>(null) }
    var permissionNotice by remember { mutableStateOf<String?>(null) }
    var pendingVideoCall by remember { mutableStateOf(false) }

    val listState = rememberLazyListState()

    // Auto-scroll to newest message
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    // Automatically send voice note if it reaches the 30-second / 250 KB cap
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
            pendingVideoCall = false
            onStartCall(true)
        } else {
            pendingVideoCall = false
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
                pendingVideoCall = true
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
            // Top Private DM Header with Theme Picker & Audio/Video Call Actions
            Surface(
                color = headerBg.copy(alpha = 0.94f),
                shadowElevation = 6.dp,
                border = BorderStroke(1.dp, theme.cardBorder.copy(alpha = 0.32f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ButterflyMark(
                        modifier = Modifier.size(30.dp),
                        animated = true,
                        wingColor = accent,
                        highlightColor = theme.highlightColor
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Rick & Lizz • Private DMs",
                            style = MaterialTheme.typography.titleMedium,
                            color = CrispWhiteText,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "Theme: ${theme.displayName}",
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
                            tint = CrispWhiteText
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

            // Clean error notice banner for upload, playback, or permission failures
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
                                color = CrispWhiteText,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = {
                                    permissionNotice = null
                                    onClearChatMediaError()
                                    onClearVoicePlaybackError()
                                },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Close,
                                    contentDescription = "Dismiss error",
                                    tint = CrispWhiteText,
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
                        colors = CardDefaults.cardColors(containerColor = theme.cardSurface.copy(alpha = 0.9f)),
                        border = BorderStroke(1.dp, theme.cardBorder.copy(alpha = 0.45f)),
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
                                color = CrispWhiteText,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Send sweet texts, cute photos, voice notes, or tap the phone/video icons above anytime.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SoftLilacText,
                                textAlign = TextAlign.Center
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf("Miss you 💜", "Hey gorgeous 🦋").forEach { quick ->
                                    Surface(
                                        shape = RoundedCornerShape(999.dp),
                                        color = theme.myBubbleStart.copy(alpha = 0.35f),
                                        border = BorderStroke(1.dp, accent.copy(alpha = 0.6f)),
                                        modifier = Modifier.clickable { onSendText(quick) }
                                    ) {
                                        Text(
                                            text = quick,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = CrispWhiteText,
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
                            onToggleVoicePlayback = onToggleVoicePlayback,
                            onToggleChatVoicePlayback = onToggleChatVoicePlayback
                        )
                    }
                }
            }

            // Bottom Composer Card: Sender Selector ("Rick" or "Lizz") + Media + Text Input
            Surface(
                color = headerBg.copy(alpha = 0.96f),
                tonalElevation = 8.dp,
                border = BorderStroke(1.dp, theme.cardBorder.copy(alpha = 0.35f)),
                shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Sender Selector right above the message composer
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Sending as:",
                            style = MaterialTheme.typography.labelMedium,
                            color = SoftLilacText
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            listOf("Rick", "Lizz").forEach { name ->
                                val isSelected = activeSender == name
                                val chipBg = if (isSelected) accent else theme.cardSurface
                                val chipText = if (isSelected) Color(0xFF140924) else SoftLilacText
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = chipBg,
                                    border = BorderStroke(
                                        width = 1.dp,
                                        color = if (isSelected) theme.highlightColor else theme.cardBorder.copy(alpha = 0.4f)
                                    ),
                                    modifier = Modifier
                                        .heightIn(min = 36.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                        .clickable { onSelectSender(name) }
                                        .testTag("sender_toggle_${name.lowercase(Locale.US)}")
                                ) {
                                    Text(
                                        text = if (name == "Rick") "💜 Rick" else "🦋 Lizz",
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = chipText,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    }

                    if (isRecordingVoice) {
                        // Active Voice Recording Strip
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = theme.cardSurface,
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
                                    color = CrispWhiteText,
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
                        // Standard Text + Photo + Voice Composer
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            IconButton(
                                onClick = {
                                    photoPickerLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("chat_attach_photo_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AddPhotoAlternate,
                                    contentDescription = "Attach photo",
                                    tint = theme.highlightColor
                                )
                            }

                            IconButton(
                                onClick = { handleRecordButtonTap() },
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag("chat_record_voice_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Mic,
                                    contentDescription = "Record voice note",
                                    tint = accent
                                )
                            }

                            OutlinedTextField(
                                value = draftText,
                                onValueChange = { draftText = it },
                                placeholder = {
                                    Text(
                                        text = "Message as $activeSender...",
                                        color = SoftLilacText.copy(alpha = 0.65f)
                                    )
                                },
                                singleLine = false,
                                maxLines = 4,
                                shape = RoundedCornerShape(22.dp),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = CrispWhiteText,
                                    unfocusedTextColor = CrispWhiteText,
                                    focusedContainerColor = theme.cardSurface.copy(alpha = 0.85f),
                                    unfocusedContainerColor = theme.cardSurface.copy(alpha = 0.72f),
                                    focusedBorderColor = accent,
                                    unfocusedBorderColor = theme.cardBorder.copy(alpha = 0.45f),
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
                                        if (canSend) accent else theme.cardSurface.copy(alpha = 0.6f)
                                    )
                                    .testTag("chat_send_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                    contentDescription = "Send message",
                                    tint = if (canSend) Color(0xFF140924) else SoftLilacText.copy(alpha = 0.45f)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    // Theme Picker ModalBottomSheet (Synced via Firestore)
    if (showThemeSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showThemeSheet = false },
            sheetState = sheetState,
            containerColor = RoyalAmethystSurface,
            contentColor = CrispWhiteText
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ButterflyMark(modifier = Modifier.size(26.dp), animated = true)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Synced Chat Themes",
                        style = MaterialTheme.typography.titleLarge,
                        color = CrispWhiteText
                    )
                }
                Text(
                    text = "Pick a mood for your DMs — it syncs live on both Rick's and Lizz's phones.",
                    style = MaterialTheme.typography.bodySmall,
                    color = SoftLilacText
                )

                ChatThemes.all.forEach { option ->
                    val selected = option.id == theme.id
                    Card(
                        onClick = {
                            onSelectTheme(option.id)
                            showThemeSheet = false
                        },
                        colors = CardDefaults.cardColors(
                            containerColor = option.cardSurface
                        ),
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
                                    color = CrispWhiteText,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = option.subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = SoftLilacText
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
                        tint = CrispWhiteText
                    )
                }
            }
        }
    }
}

@Composable
private fun ChatMessageBubble(
    message: ChatMessageEntity,
    isOwnMessage: Boolean,
    theme: ChatThemePalette,
    voicePlaybackState: VoicePlaybackState,
    onImageClick: (Any) -> Unit,
    onToggleVoicePlayback: (String, Long) -> Unit,
    onToggleChatVoicePlayback: ((ChatMessageEntity) -> Unit)?
) {
    val context = LocalContext.current
    val alignment = if (isOwnMessage) Alignment.End else Alignment.Start
    val bubbleShape = RoundedCornerShape(
        topStart = 18.dp,
        topEnd = 18.dp,
        bottomStart = if (isOwnMessage) 18.dp else 4.dp,
        bottomEnd = if (isOwnMessage) 4.dp else 18.dp
    )

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = alignment
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
        ) {
            Text(
                text = message.sender,
                style = MaterialTheme.typography.labelSmall,
                color = if (isOwnMessage) theme.highlightColor else theme.accentColor,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "• ${TimeUtils.formatMessageTime(message.timestamp)}",
                style = MaterialTheme.typography.labelSmall,
                color = SoftLilacText.copy(alpha = 0.7f)
            )
            if (message.pendingSync) {
                Icon(
                    imageVector = Icons.Filled.Schedule,
                    contentDescription = "Pending sync",
                    tint = SoftLilacText.copy(alpha = 0.7f),
                    modifier = Modifier.size(12.dp)
                )
            }
        }

        val bubbleModifier = if (isOwnMessage) {
            Modifier
                .widthIn(max = 310.dp)
                .clip(bubbleShape)
                .background(Brush.linearGradient(listOf(theme.myBubbleStart, theme.myBubbleEnd)))
        } else {
            Modifier
                .widthIn(max = 310.dp)
                .clip(bubbleShape)
                .background(theme.partnerBubble)
                .border(1.dp, theme.partnerBubbleBorder.copy(alpha = 0.55f), bubbleShape)
        }

        Box(modifier = bubbleModifier) {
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
                                    contentColor = Color(0xFF140924)
                                ),
                                modifier = Modifier.size(48.dp)
                            ) {
                                Icon(
                                    imageVector = if (isPlayingThis) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                    contentDescription = if (isPlayingThis) "Pause voice note" else "Play voice note"
                                )
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                LinearProgressIndicator(
                                    progress = { progress },
                                    color = theme.highlightColor,
                                    trackColor = Color.White.copy(alpha = 0.2f),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(999.dp))
                                )
                                Spacer(modifier = Modifier.height(4.dp))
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
    }
}

private fun formatDurationMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return String.format(Locale.US, "%d:%02d", min, sec)
}
