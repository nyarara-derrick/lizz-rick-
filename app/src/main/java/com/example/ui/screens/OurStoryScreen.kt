package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.R
import com.example.audio.RecordedVoiceNote
import com.example.audio.VoicePlaybackState
import com.example.data.local.SeedData
import com.example.data.local.StoryMilestoneEntity
import com.example.ui.TimeUtils
import com.example.ui.components.SenderAvatar
import com.example.ui.components.royalTextFieldColors
import com.example.ui.theme.ErrorBlush
import com.example.ui.theme.LocalUsAppTheme
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

private val MilestoneCategories = listOf(
    "Major Milestone",
    "Date Night",
    "Inside Joke",
    "Firsts",
    "Adventure"
)

@Composable
fun OurStoryScreen(
    milestones: List<StoryMilestoneEntity>,
    nowMillis: Long = System.currentTimeMillis(),
    voicePlaybackState: VoicePlaybackState,
    isRecordingVoice: Boolean,
    recordingElapsedMs: Long,
    onStartVoiceRecording: () -> Boolean,
    onStopVoiceRecording: () -> RecordedVoiceNote?,
    onCancelVoiceRecording: () -> Unit,
    onToggleVoicePlayback: (String, Long) -> Unit,
    onAddMilestone: (
        title: String,
        dateLabel: String,
        storyNote: String,
        category: String,
        addedBy: String,
        imageUri: Uri?,
        voiceNotePath: String?,
        voiceDurationMs: Long
    ) -> Unit,
    onDeleteMilestone: (Int) -> Unit,
    onToggleMilestoneLike: (Int) -> Unit = {},
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    val appTheme = LocalUsAppTheme.current
    var showAddSheet by remember { mutableStateOf(false) }
    var previewImageUri by remember { mutableStateOf<String?>(null) }

    val daysTogether = remember(nowMillis) {
        TimeUtils.calculateDaysTogether(SeedData.relationshipStartMillis(), nowMillis)
    }
    val nextMonthlyDays = remember(nowMillis) {
        val nextCal = Calendar.getInstance().apply {
            timeInMillis = nowMillis
            set(Calendar.DAY_OF_MONTH, 1)
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (timeInMillis <= nowMillis) {
                add(Calendar.MONTH, 1)
            }
        }
        TimeUtils.calculateCountdown(nextCal.timeInMillis, nowMillis).days
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(contentPadding),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 20.dp, top = 12.dp, bottom = 108.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 660.dp)
                .testTag("our_story_timeline")
        ) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 6.dp, bottom = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.our_story_title),
                            style = MaterialTheme.typography.displayMedium,
                            color = appTheme.textPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.our_story_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = appTheme.textSecondary
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .testTag("our_story_summary_chips"),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StorySummaryChip(
                            icon = Icons.Filled.Favorite,
                            label = "$daysTogether Days Together",
                            accent = appTheme.highlight
                        )
                        StorySummaryChip(
                            icon = Icons.Filled.AutoAwesome,
                            label = "${milestones.size} Memories",
                            accent = appTheme.secondary
                        )
                        StorySummaryChip(
                            icon = Icons.Filled.Schedule,
                            label = "${nextMonthlyDays}d to Anniversary",
                            accent = appTheme.primary
                        )
                    }
                }
            }

            itemsIndexed(
                items = milestones,
                key = { _, item -> item.id }
            ) { index, milestone ->
                TimelineMilestoneRow(
                    milestone = milestone,
                    isFirst = index == 0,
                    isLast = index == milestones.lastIndex,
                    voicePlaybackState = voicePlaybackState,
                    onToggleVoicePlayback = onToggleVoicePlayback,
                    onImageClick = { uri -> previewImageUri = uri },
                    onToggleLike = { onToggleMilestoneLike(milestone.id) },
                    onDeleteClick = { onDeleteMilestone(milestone.id) }
                )
            }
        }

        ExtendedFloatingActionButton(
            onClick = { showAddSheet = true },
            containerColor = appTheme.primary,
            contentColor = appTheme.textPrimary,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .testTag("add_memory_fab")
        ) {
            Icon(
                imageVector = Icons.Filled.Add,
                contentDescription = null
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "+ Add Memory",
                style = MaterialTheme.typography.labelLarge
            )
        }
    }

    if (showAddSheet) {
        AddMajorMomentBottomSheet(
            isRecordingVoice = isRecordingVoice,
            recordingElapsedMs = recordingElapsedMs,
            voicePlaybackState = voicePlaybackState,
            onStartVoiceRecording = onStartVoiceRecording,
            onStopVoiceRecording = onStopVoiceRecording,
            onCancelVoiceRecording = onCancelVoiceRecording,
            onToggleVoicePlayback = onToggleVoicePlayback,
            onSave = { title, dateLabel, note, category, addedBy, uri, voicePath, voiceDuration ->
                onAddMilestone(title, dateLabel, note, category, addedBy, uri, voicePath, voiceDuration)
                showAddSheet = false
            },
            onDismiss = {
                onCancelVoiceRecording()
                showAddSheet = false
            }
        )
    }

    if (previewImageUri != null) {
        Dialog(
            onDismissRequest = { previewImageUri = null },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(appTheme.background.copy(alpha = 0.96f))
                    .clickable { previewImageUri = null },
                contentAlignment = Alignment.Center
            ) {
                AsyncImage(
                    model = previewImageUri,
                    contentDescription = "Memory photo preview",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp)
                        .clip(RoundedCornerShape(20.dp))
                )
                IconButton(
                    onClick = { previewImageUri = null },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(20.dp)
                        .minimumInteractiveComponentSize()
                ) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = "Close photo preview",
                        tint = appTheme.textPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun StorySummaryChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    accent: Color
) {
    val appTheme = LocalUsAppTheme.current
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = appTheme.surface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = appTheme.textPrimary,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@Composable
private fun TimelineMilestoneRow(
    milestone: StoryMilestoneEntity,
    isFirst: Boolean,
    isLast: Boolean,
    voicePlaybackState: VoicePlaybackState,
    onToggleVoicePlayback: (String, Long) -> Unit,
    onImageClick: (String) -> Unit,
    onToggleLike: () -> Unit,
    onDeleteClick: () -> Unit
) {
    val appTheme = LocalUsAppTheme.current
    val haptics = LocalHapticFeedback.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
    ) {
        // Vertical dashed connector with glowing node
        Box(
            modifier = Modifier
                .width(34.dp)
                .fillMaxHeight(),
            contentAlignment = Alignment.TopCenter
        ) {
            val lineColor = appTheme.glowBorder.copy(alpha = 0.55f)
            Canvas(
                modifier = Modifier
                    .width(4.dp)
                    .fillMaxHeight()
            ) {
                val centerX = size.width / 2f
                val startY = if (isFirst) 28.dp.toPx() else 0f
                val endY = if (isLast) (size.height - 24.dp.toPx()).coerceAtLeast(startY) else size.height
                if (endY > startY) {
                    drawLine(
                        color = lineColor,
                        start = Offset(centerX, startY),
                        end = Offset(centerX, endY),
                        strokeWidth = 2.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 9f), 0f)
                    )
                }
            }

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .padding(top = 18.dp)
                    .size(24.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(22.dp)
                        .background(
                            brush = Brush.radialGradient(
                                colors = listOf(appTheme.highlight.copy(alpha = 0.65f), Color.Transparent)
                            ),
                            shape = CircleShape
                        )
                )
                Box(
                    modifier = Modifier
                        .size(11.dp)
                        .clip(CircleShape)
                        .background(appTheme.highlight)
                )
            }
        }

        Spacer(modifier = Modifier.width(10.dp))

        Surface(
            shape = RoundedCornerShape(24.dp),
            color = appTheme.surface,
            border = BorderStroke(1.dp, appTheme.glowBorder.copy(alpha = 0.42f)),
            tonalElevation = 4.dp,
            modifier = Modifier
                .weight(1f)
                .padding(bottom = 18.dp)
                .testTag("milestone_card_${milestone.id}")
        ) {
            Column(
                modifier = Modifier.padding(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = appTheme.container,
                            border = BorderStroke(1.dp, appTheme.glowBorder.copy(alpha = 0.5f))
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    tint = appTheme.highlight,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = milestone.category,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = appTheme.textPrimary
                                )
                            }
                        }

                        Text(
                            text = milestone.dateLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = appTheme.textSecondary
                        )
                    }

                    if (!milestone.isDefault) {
                        IconButton(
                            onClick = onDeleteClick,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = "Delete memory",
                                tint = appTheme.textSecondary.copy(alpha = 0.8f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = milestone.title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = appTheme.textPrimary
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = milestone.storyNote,
                    style = MaterialTheme.typography.bodyMedium,
                    color = appTheme.textSecondary
                )

                if (!milestone.imageUri.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(14.dp))
                    AsyncImage(
                        model = milestone.imageUri,
                        contentDescription = "Photo for ${milestone.title}",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(185.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { onImageClick(milestone.imageUri) }
                    )
                }

                // Mini Voice Note Player inside Timeline Card
                if (!milestone.voiceNotePath.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(12.dp))
                    MiniVoiceNotePlayer(
                        voicePath = milestone.voiceNotePath,
                        savedDurationMs = milestone.voiceDurationMs,
                        playbackState = voicePlaybackState,
                        onTogglePlayPause = {
                            onToggleVoicePlayback(milestone.voiceNotePath, milestone.voiceDurationMs)
                        }
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = appTheme.surfaceHigh,
                        border = BorderStroke(1.dp, appTheme.outline)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.padding(start = 5.dp, end = 10.dp, top = 4.dp, bottom = 4.dp)
                        ) {
                            SenderAvatar(sender = milestone.addedBy, size = 20.dp)
                            Text(
                                text = "Logged by ${milestone.addedBy}",
                                style = MaterialTheme.typography.labelSmall,
                                color = appTheme.textSecondary
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleLike()
                        },
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("like_milestone_${milestone.id}")
                    ) {
                        Icon(
                            imageVector = if (milestone.isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = if (milestone.isLiked) "Unlike milestone" else "Like milestone",
                            tint = if (milestone.isLiked) appTheme.highlight else appTheme.textSecondary.copy(alpha = 0.8f),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MiniVoiceNotePlayer(
    voicePath: String,
    savedDurationMs: Long,
    playbackState: VoicePlaybackState,
    onTogglePlayPause: () -> Unit
) {
    val appTheme = LocalUsAppTheme.current
    val isThisActive = playbackState.activePath == voicePath
    val isPlaying = isThisActive && playbackState.isPlaying
    val totalMs = if (isThisActive && playbackState.durationMs > 0L) {
        playbackState.durationMs
    } else {
        savedDurationMs.coerceAtLeast(1000L)
    }
    val posMs = if (isThisActive) playbackState.positionMs else 0L
    val progress = (posMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = appTheme.surfaceHigh,
        border = BorderStroke(1.dp, appTheme.glowBorder.copy(alpha = 0.5f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("voice_note_player")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                onClick = onTogglePlayPause,
                shape = CircleShape,
                color = appTheme.primary,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(48.dp)
                    .testTag("voice_play_pause_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (isPlaying) "Pause voice note" else "Play voice note",
                        tint = appTheme.textPrimary,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.GraphicEq,
                            contentDescription = null,
                            tint = appTheme.highlight,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Voice Note",
                            style = MaterialTheme.typography.labelMedium,
                            color = appTheme.textPrimary
                        )
                    }
                    Text(
                        text = "${formatDuration(posMs)} / ${formatDuration(totalMs)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = appTheme.textSecondary
                    )
                }

                LinearProgressIndicator(
                    progress = { progress },
                    color = appTheme.highlight,
                    trackColor = appTheme.background,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(50))
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun AddMajorMomentBottomSheet(
    isRecordingVoice: Boolean,
    recordingElapsedMs: Long,
    voicePlaybackState: VoicePlaybackState,
    onStartVoiceRecording: () -> Boolean,
    onStopVoiceRecording: () -> RecordedVoiceNote?,
    onCancelVoiceRecording: () -> Unit,
    onToggleVoicePlayback: (String, Long) -> Unit,
    onSave: (
        title: String,
        dateLabel: String,
        storyNote: String,
        category: String,
        addedBy: String,
        imageUri: Uri?,
        voiceNotePath: String?,
        voiceDurationMs: Long
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val appTheme = LocalUsAppTheme.current
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(MilestoneCategories.first()) }
    var dateLabel by remember { mutableStateOf(TimeUtils.formatDateOnly(System.currentTimeMillis())) }
    var addedBy by remember { mutableStateOf("Rick") }
    var storyNote by remember { mutableStateOf("") }
    var selectedImageUri by remember { mutableStateOf<Uri?>(null) }
    var recordedVoicePath by remember { mutableStateOf<String?>(null) }
    var recordedVoiceDurationMs by remember { mutableLongStateOf(0L) }
    var micPermissionNotice by remember { mutableStateOf<String?>(null) }
    var showDatePicker by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose {
            if (isRecordingVoice) {
                onCancelVoiceRecording()
            }
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            selectedImageUri = uri
        }
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            micPermissionNotice = null
            onStartVoiceRecording()
        } else {
            micPermissionNotice = "Microphone permission is needed to record a voice note."
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = appTheme.surface,
        contentColor = appTheme.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp)
                .padding(bottom = 28.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Add Major Moment",
                style = MaterialTheme.typography.headlineMedium,
                color = appTheme.textPrimary
            )
            Text(
                text = "Log a milestone, photo, or voice note together",
                style = MaterialTheme.typography.bodySmall,
                color = appTheme.textSecondary
            )

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Moment title") },
                placeholder = { Text("e.g., First Date Back Home") },
                singleLine = true,
                colors = royalTextFieldColors(),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("memory_title_input")
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Category",
                    style = MaterialTheme.typography.labelLarge,
                    color = appTheme.textSecondary
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MilestoneCategories.forEach { cat ->
                        val isSelected = selectedCategory == cat
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = appTheme.container,
                                selectedLabelColor = appTheme.highlight,
                                containerColor = appTheme.surfaceHigh,
                                labelColor = appTheme.textSecondary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isSelected,
                                borderColor = appTheme.outline,
                                selectedBorderColor = appTheme.glowBorder
                            ),
                            modifier = Modifier.testTag("category_chip_$cat")
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Added By",
                    style = MaterialTheme.typography.labelLarge,
                    color = appTheme.textSecondary
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    listOf("Rick", "Lizz").forEachIndexed { index, person ->
                        SegmentedButton(
                            selected = addedBy == person,
                            onClick = { addedBy = person },
                            shape = SegmentedButtonDefaults.itemShape(index = index, count = 2),
                            colors = SegmentedButtonDefaults.colors(
                                activeContainerColor = appTheme.container,
                                activeContentColor = appTheme.highlight,
                                inactiveContainerColor = appTheme.surfaceHigh,
                                inactiveContentColor = appTheme.textSecondary
                            ),
                            icon = {
                                SenderAvatar(sender = person, size = 18.dp)
                            },
                            modifier = Modifier.testTag("added_by_$person")
                        ) {
                            Text(person)
                        }
                    }
                }
            }

            OutlinedTextField(
                value = dateLabel,
                onValueChange = { dateLabel = it },
                label = { Text("Date") },
                singleLine = true,
                trailingIcon = {
                    IconButton(onClick = { showDatePicker = true }) {
                        Icon(
                            imageVector = Icons.Filled.CalendarToday,
                            contentDescription = "Pick date",
                            tint = appTheme.highlight
                        )
                    }
                },
                colors = royalTextFieldColors(),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("memory_date_input")
            )

            OutlinedTextField(
                value = storyNote,
                onValueChange = { storyNote = it },
                label = { Text("Story / Description") },
                placeholder = { Text("Write what made this moment unforgettable...") },
                minLines = 3,
                maxLines = 6,
                colors = royalTextFieldColors(),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("memory_note_input")
            )

            // Photo Picker Preview or Button
            if (selectedImageUri != null) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    AsyncImage(
                        model = selectedImageUri,
                        contentDescription = "Selected memory photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(160.dp)
                            .clip(RoundedCornerShape(16.dp))
                    )
                    Surface(
                        onClick = { selectedImageUri = null },
                        shape = CircleShape,
                        color = appTheme.background.copy(alpha = 0.85f),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Remove photo",
                            tint = appTheme.textPrimary,
                            modifier = Modifier.padding(6.dp)
                        )
                    }
                }
            } else {
                OutlinedButton(
                    onClick = {
                        photoPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    border = BorderStroke(1.dp, appTheme.glowBorder.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("pick_memory_photo_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.AddPhotoAlternate,
                        contentDescription = "Add photo from gallery",
                        tint = appTheme.highlight,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Add Photo from Gallery (Optional)", color = appTheme.highlight)
                }
            }

            // Record Voice Note Controls
            if (isRecordingVoice) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = ErrorBlush.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, ErrorBlush.copy(alpha = 0.7f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Mic,
                                contentDescription = null,
                                tint = ErrorBlush
                            )
                            Text(
                                text = "Recording • ${formatDuration(recordingElapsedMs)}",
                                style = MaterialTheme.typography.titleSmall,
                                color = appTheme.textPrimary
                            )
                        }
                        Button(
                            onClick = {
                                val recorded = onStopVoiceRecording()
                                if (recorded != null) {
                                    recordedVoicePath = recorded.filePath
                                    recordedVoiceDurationMs = recorded.durationMs
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ErrorBlush,
                                contentColor = appTheme.background
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("stop_voice_recording_button")
                        ) {
                            Icon(Icons.Filled.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Stop")
                        }
                    }
                }
            } else if (recordedVoicePath != null) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    MiniVoiceNotePlayer(
                        voicePath = recordedVoicePath!!,
                        savedDurationMs = recordedVoiceDurationMs,
                        playbackState = voicePlaybackState,
                        onTogglePlayPause = {
                            onToggleVoicePlayback(recordedVoicePath!!, recordedVoiceDurationMs)
                        }
                    )
                    TextButton(
                        onClick = {
                            recordedVoicePath = null
                            recordedVoiceDurationMs = 0L
                        },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("Remove Voice Note", color = ErrorBlush)
                    }
                }
            } else {
                OutlinedButton(
                    onClick = {
                        val hasPermission = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.RECORD_AUDIO
                        ) == PackageManager.PERMISSION_GRANTED
                        if (hasPermission) {
                            micPermissionNotice = null
                            onStartVoiceRecording()
                        } else {
                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    border = BorderStroke(1.dp, appTheme.glowBorder.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("record_voice_note_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Mic,
                        contentDescription = "Record Voice Note",
                        tint = appTheme.highlight,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Record Voice Note (Optional)", color = appTheme.highlight)
                }
            }

            if (micPermissionNotice != null) {
                Text(
                    text = micPermissionNotice!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = ErrorBlush
                )
            }

            Button(
                onClick = {
                    onSave(
                        title,
                        dateLabel,
                        storyNote,
                        selectedCategory,
                        addedBy,
                        selectedImageUri,
                        recordedVoicePath,
                        recordedVoiceDurationMs
                    )
                },
                enabled = title.isNotBlank() && storyNote.isNotBlank() && !isRecordingVoice,
                colors = ButtonDefaults.buttonColors(
                    containerColor = appTheme.primary,
                    contentColor = appTheme.textPrimary
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("save_memory_button")
            ) {
                Text("Save to Our Story", style = MaterialTheme.typography.labelLarge)
            }
        }
    }

    if (showDatePicker) {
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = System.currentTimeMillis())
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        pickerState.selectedDateMillis?.let { utcMillis ->
                            val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                                timeInMillis = utcMillis
                            }
                            val localCal = Calendar.getInstance().apply {
                                set(Calendar.YEAR, utcCal.get(Calendar.YEAR))
                                set(Calendar.MONTH, utcCal.get(Calendar.MONTH))
                                set(Calendar.DAY_OF_MONTH, utcCal.get(Calendar.DAY_OF_MONTH))
                            }
                            dateLabel = TimeUtils.formatDateOnly(localCal.timeInMillis)
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("Use Date", color = appTheme.highlight)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel", color = appTheme.textSecondary)
                }
            }
        ) {
            DatePicker(state = pickerState)
        }
    }
}

private fun formatDuration(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return String.format(Locale.US, "%02d:%02d", mins, secs)
}
