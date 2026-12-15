package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.R
import com.example.audio.RecordedVoiceNote
import com.example.audio.VoicePlaybackState
import com.example.data.local.StoryMilestoneEntity
import com.example.ui.TimeUtils
import com.example.ui.components.royalTextFieldColors
import com.example.ui.theme.CrispWhiteText
import com.example.ui.theme.ElectricLavender
import com.example.ui.theme.ErrorBlush
import com.example.ui.theme.LavenderPinkHighlight
import com.example.ui.theme.OrchidPrimary
import com.example.ui.theme.RoyalAmethystSurface
import com.example.ui.theme.RoyalAmethystSurfaceHigh
import com.example.ui.theme.RoyalOutline
import com.example.ui.theme.RoyalVelvetBackground
import com.example.ui.theme.RoyalVioletContainer
import com.example.ui.theme.SoftLilacText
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
        voiceDurationMs: Long,
        milestoneDateMillis: Long
    ) -> Unit,
    onDeleteMilestone: (Int) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    var showAddSheet by remember { mutableStateOf(false) }
    var previewImageUri by remember { mutableStateOf<String?>(null) }

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(contentPadding),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            contentPadding = PaddingValues(start = 16.dp, end = 20.dp, top = 16.dp, bottom = 104.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 660.dp)
                .testTag("our_story_timeline")
        ) {
            item {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 8.dp, bottom = 20.dp)
                ) {
                    Text(
                        text = stringResource(R.string.our_story_title),
                        style = MaterialTheme.typography.displayMedium,
                        color = CrispWhiteText
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.our_story_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = SoftLilacText
                    )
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
                    onDeleteClick = { onDeleteMilestone(milestone.id) }
                )
            }
        }

        ExtendedFloatingActionButton(
            onClick = { showAddSheet = true },
            containerColor = OrchidPrimary,
            contentColor = CrispWhiteText,
            icon = {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = null
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.add_major_moment),
                    style = MaterialTheme.typography.labelLarge
                )
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .testTag("add_memory_fab")
        )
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
            onSave = { title, dateLabel, note, category, addedBy, uri, voicePath, voiceDuration, milestoneDateMillis ->
                onAddMilestone(
                    title,
                    dateLabel,
                    note,
                    category,
                    addedBy,
                    uri,
                    voicePath,
                    voiceDuration,
                    milestoneDateMillis
                )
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
                    .background(RoyalVelvetBackground.copy(alpha = 0.94f))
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
                        tint = CrispWhiteText
                    )
                }
            }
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
    onDeleteClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .width(36.dp)
                .fillMaxHeight()
        ) {
            Box(
                modifier = Modifier
                    .width(2.5.dp)
                    .height(22.dp)
                    .background(
                        if (isFirst) {
                            Brush.verticalGradient(listOf(Color.Transparent, OrchidPrimary.copy(alpha = 0.7f)))
                        } else {
                            Brush.verticalGradient(listOf(OrchidPrimary.copy(alpha = 0.7f), LavenderPinkHighlight))
                        }
                    )
            )

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(22.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .background(
                            brush = Brush.radialGradient(
                                colors = listOf(LavenderPinkHighlight.copy(alpha = 0.65f), Color.Transparent)
                            ),
                            shape = CircleShape
                        )
                )
                Box(
                    modifier = Modifier
                        .size(11.dp)
                        .clip(CircleShape)
                        .background(LavenderPinkHighlight)
                )
            }

            Box(
                modifier = Modifier
                    .width(2.5.dp)
                    .weight(1f)
                    .background(
                        if (isLast) {
                            Brush.verticalGradient(listOf(OrchidPrimary.copy(alpha = 0.7f), Color.Transparent))
                        } else {
                            Brush.verticalGradient(listOf(LavenderPinkHighlight, OrchidPrimary.copy(alpha = 0.7f)))
                        }
                    )
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        Surface(
            shape = RoundedCornerShape(24.dp),
            color = RoyalAmethystSurface,
            border = BorderStroke(1.dp, OrchidPrimary.copy(alpha = 0.42f)),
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
                            color = RoyalVioletContainer,
                            border = BorderStroke(1.dp, ElectricLavender.copy(alpha = 0.5f))
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    tint = LavenderPinkHighlight,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = milestone.category,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CrispWhiteText
                                )
                            }
                        }

                        Text(
                            text = milestone.dateLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = SoftLilacText
                        )
                    }

                    if (!milestone.isDefault) {
                        IconButton(
                            onClick = onDeleteClick,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(36.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = "Delete memory",
                                tint = SoftLilacText.copy(alpha = 0.75f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = milestone.title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = CrispWhiteText
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = milestone.storyNote,
                    style = MaterialTheme.typography.bodyMedium,
                    color = SoftLilacText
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

                Surface(
                    shape = RoundedCornerShape(50),
                    color = RoyalAmethystSurfaceHigh,
                    border = BorderStroke(1.dp, RoyalOutline)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Favorite,
                            contentDescription = null,
                            tint = if (milestone.addedBy.equals("Lizz", ignoreCase = true)) {
                                LavenderPinkHighlight
                            } else {
                                ElectricLavender
                            },
                            modifier = Modifier.size(11.dp)
                        )
                        Text(
                            text = "Logged by ${milestone.addedBy}",
                            style = MaterialTheme.typography.labelSmall,
                            color = SoftLilacText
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
    val isThisActive = playbackState.activePath == voicePath
    val isPlaying = isThisActive && playbackState.isPlaying
    val totalMs = if (isThisActive && playbackState.durationMs > 0L) playbackState.durationMs else savedDurationMs.coerceAtLeast(1000L)
    val posMs = if (isThisActive) playbackState.positionMs else 0L
    val progress = (posMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f)

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = RoyalAmethystSurfaceHigh,
        border = BorderStroke(1.dp, ElectricLavender.copy(alpha = 0.45f)),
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
                color = OrchidPrimary,
                modifier = Modifier
                    .size(40.dp)
                    .minimumInteractiveComponentSize()
                    .testTag("voice_play_pause_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (isPlaying) "Pause voice note" else "Play voice note",
                        tint = CrispWhiteText,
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
                            tint = LavenderPinkHighlight,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Voice Note",
                            style = MaterialTheme.typography.labelMedium,
                            color = CrispWhiteText
                        )
                    }
                    Text(
                        text = "${formatDuration(posMs)} / ${formatDuration(totalMs)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = SoftLilacText
                    )
                }

                LinearProgressIndicator(
                    progress = { progress },
                    color = LavenderPinkHighlight,
                    trackColor = RoyalVelvetBackground,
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
        voiceDurationMs: Long,
        milestoneDateMillis: Long
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var title by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf(MilestoneCategories.first()) }
    var selectedDateMillis by remember { mutableLongStateOf(TimeUtils.startOfDayMillis(System.currentTimeMillis())) }
    var dateLabel by remember { mutableStateOf(TimeUtils.formatDateOnly(selectedDateMillis)) }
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
        containerColor = RoyalAmethystSurface,
        contentColor = CrispWhiteText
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
                color = CrispWhiteText
            )
            Text(
                text = "Log a milestone, photo, or voice note together",
                style = MaterialTheme.typography.bodySmall,
                color = SoftLilacText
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
                    color = SoftLilacText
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
                                selectedContainerColor = RoyalVioletContainer,
                                selectedLabelColor = LavenderPinkHighlight,
                                containerColor = RoyalAmethystSurfaceHigh,
                                labelColor = SoftLilacText
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = isSelected,
                                borderColor = RoyalOutline,
                                selectedBorderColor = ElectricLavender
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
                    color = SoftLilacText
                )
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    listOf("Rick", "Lizz").forEachIndexed { index, person ->
                        SegmentedButton(
                            selected = addedBy == person,
                            onClick = { addedBy = person },
                            shape = SegmentedButtonDefaults.itemShape(index = index, count = 2),
                            colors = SegmentedButtonDefaults.colors(
                                activeContainerColor = RoyalVioletContainer,
                                activeContentColor = LavenderPinkHighlight,
                                inactiveContainerColor = RoyalAmethystSurfaceHigh,
                                inactiveContentColor = SoftLilacText
                            ),
                            icon = {
                                Icon(
                                    imageVector = Icons.Filled.Person,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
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
                            tint = LavenderPinkHighlight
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
                        color = RoyalVelvetBackground.copy(alpha = 0.85f),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Remove photo",
                            tint = CrispWhiteText,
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
                    border = BorderStroke(1.dp, ElectricLavender.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("pick_memory_photo_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.AddPhotoAlternate,
                        contentDescription = "Add photo from gallery",
                        tint = LavenderPinkHighlight,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Add Photo from Gallery (Optional)", color = LavenderPinkHighlight)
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
                                color = CrispWhiteText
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
                                contentColor = RoyalVelvetBackground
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
                    border = BorderStroke(1.dp, ElectricLavender.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("record_voice_note_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Mic,
                        contentDescription = "Record Voice Note",
                        tint = LavenderPinkHighlight,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Record Voice Note (Optional)", color = LavenderPinkHighlight)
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
                    val resolvedMillis = TimeUtils.parseDateMillis(dateLabel) ?: selectedDateMillis
                    onSave(
                        title,
                        dateLabel,
                        storyNote,
                        selectedCategory,
                        addedBy,
                        selectedImageUri,
                        recordedVoicePath,
                        recordedVoiceDurationMs,
                        resolvedMillis
                    )
                },
                enabled = title.isNotBlank() && storyNote.isNotBlank() && !isRecordingVoice,
                colors = ButtonDefaults.buttonColors(
                    containerColor = OrchidPrimary,
                    contentColor = CrispWhiteText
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
        val pickerState = rememberDatePickerState(initialSelectedDateMillis = selectedDateMillis)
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
                                set(Calendar.HOUR_OF_DAY, 12)
                                set(Calendar.MINUTE, 0)
                                set(Calendar.SECOND, 0)
                                set(Calendar.MILLISECOND, 0)
                            }
                            selectedDateMillis = localCal.timeInMillis
                            dateLabel = TimeUtils.formatDateOnly(localCal.timeInMillis)
                        }
                        showDatePicker = false
                    }
                ) {
                    Text("Use Date", color = LavenderPinkHighlight)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel", color = SoftLilacText)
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
