package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MailOutline
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.audio.RecordedVoiceNote
import com.example.audio.VoicePlaybackState
import com.example.data.local.EnvelopeEntity
import com.example.media.ChatMediaHelper
import com.example.ui.TimeUtils
import com.example.ui.theme.ErrorBlush
import com.example.ui.theme.LocalUsAppTheme
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone

private enum class UnlockTimerMode {
    NONE,
    DATE_TIME,
    DURATION
}

@Composable
fun CreatorConfirmDialog(
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val appTheme = LocalUsAppTheme.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = appTheme.surface,
        titleContentColor = appTheme.textPrimary,
        textContentColor = appTheme.textSecondary,
        icon = {
            Icon(
                imageVector = Icons.Filled.AutoAwesome,
                contentDescription = "Creator Studio",
                tint = appTheme.highlight
            )
        },
        title = {
            Text(
                text = "Open Rick's Creator Studio?",
                style = MaterialTheme.typography.headlineMedium
            )
        },
        text = {
            Text(
                text = "Add new \"Open When...\" envelopes (with optional voice messages or date locks) or tuck extra sweet notes into Lizz's Love Jar.",
                style = MaterialTheme.typography.bodyMedium
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = appTheme.primary,
                    contentColor = appTheme.textPrimary
                ),
                modifier = Modifier.testTag("creator_confirm_button")
            ) {
                Text("Enter Studio")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = appTheme.textSecondary)
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddLoveNoteSheet(
    onSaveNote: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val appTheme = LocalUsAppTheme.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var noteText by remember { mutableStateOf("") }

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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Favorite,
                    contentDescription = null,
                    tint = appTheme.highlight,
                    modifier = Modifier.size(22.dp)
                )
                Column {
                    Text(
                        text = "Add to the Love Jar",
                        style = MaterialTheme.typography.headlineMedium,
                        color = appTheme.textPrimary
                    )
                    Text(
                        text = "Drop a new love note or rizz line inside",
                        style = MaterialTheme.typography.bodySmall,
                        color = appTheme.textSecondary
                    )
                }
            }

            OutlinedTextField(
                value = noteText,
                onValueChange = { noteText = it },
                label = { Text("Love note or rizz line") },
                placeholder = { Text("Write something sweet for Lizz...") },
                minLines = 3,
                maxLines = 6,
                colors = royalTextFieldColors(),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("direct_note_input")
            )

            Button(
                onClick = {
                    onSaveNote(noteText)
                    onDismiss()
                },
                enabled = noteText.isNotBlank(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = appTheme.primary,
                    contentColor = appTheme.textPrimary
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("direct_save_note_button")
            ) {
                Text("Drop into Love Jar", style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddEnvelopeSheet(
    editingEnvelope: EnvelopeEntity? = null,
    isRecordingVoice: Boolean = false,
    recordingElapsedMs: Long = 0L,
    voicePlaybackState: VoicePlaybackState = VoicePlaybackState(),
    autoCompletedVoiceNote: RecordedVoiceNote? = null,
    onStartVoiceRecording: () -> Boolean = { false },
    onStopVoiceRecording: () -> RecordedVoiceNote? = { null },
    onCancelVoiceRecording: () -> Unit = {},
    onConsumeAutoCompletedVoiceNote: () -> Unit = {},
    onToggleVoicePlayback: (String, Long) -> Unit = { _, _ -> },
    onSaveEnvelope: (
        title: String,
        content: String,
        unlockAtMillis: Long?,
        voiceNotePath: String?,
        voiceDurationMs: Long
    ) -> Unit,
    onDismiss: () -> Unit
) {
    val appTheme = LocalUsAppTheme.current
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var envTitle by remember(editingEnvelope) { mutableStateOf(editingEnvelope?.title ?: "") }
    var envContent by remember(editingEnvelope) { mutableStateOf(editingEnvelope?.content ?: "") }
    var recordedVoicePath by remember(editingEnvelope) { mutableStateOf(editingEnvelope?.voiceNotePath) }
    var recordedVoiceData by remember(editingEnvelope) { mutableStateOf(editingEnvelope?.voiceData) }
    var recordedVoiceDurationMs by remember(editingEnvelope) {
        mutableLongStateOf(editingEnvelope?.voiceDurationMs ?: 0L)
    }

    LaunchedEffect(editingEnvelope?.id) {
        val env = editingEnvelope ?: return@LaunchedEffect
        if (env.voiceNotePath.isNullOrBlank() && !env.voiceData.isNullOrBlank()) {
            val cached = ChatMediaHelper.ensureAudioFilePath(
                context = context,
                remoteId = env.remoteId,
                localMediaPath = env.voiceNotePath,
                mediaData = env.voiceData,
                cachePrefix = "env_audio_"
            )
            if (!cached.isNullOrBlank()) {
                recordedVoicePath = cached
            }
        }
    }

    LaunchedEffect(autoCompletedVoiceNote) {
        autoCompletedVoiceNote?.let { completed ->
            recordedVoicePath = completed.filePath
            recordedVoiceData = null
            recordedVoiceDurationMs = completed.durationMs
            onConsumeAutoCompletedVoiceNote()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            if (isRecordingVoice) {
                onCancelVoiceRecording()
            }
        }
    }

    val initialMode = remember(editingEnvelope) {
        if (editingEnvelope?.unlockAtMillis != null) UnlockTimerMode.DATE_TIME else UnlockTimerMode.NONE
    }
    var timerMode by remember(editingEnvelope) { mutableStateOf(initialMode) }

    val defaultUnlockCal = remember(editingEnvelope) {
        Calendar.getInstance().apply {
            if (editingEnvelope?.unlockAtMillis != null) {
                timeInMillis = editingEnvelope.unlockAtMillis
            } else {
                add(Calendar.DAY_OF_YEAR, 7)
            }
        }
    }
    var unlockDateMillis by remember(editingEnvelope) { mutableLongStateOf(defaultUnlockCal.timeInMillis) }
    var durationHoursText by remember { mutableStateOf("2") }
    var durationMinutesText by remember { mutableStateOf("0") }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = {
            if (isRecordingVoice) onCancelVoiceRecording()
            onDismiss()
        },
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.MailOutline,
                    contentDescription = null,
                    tint = appTheme.highlight,
                    modifier = Modifier.size(24.dp)
                )
                Column {
                    Text(
                        text = if (editingEnvelope == null) {
                            "New \"Open When...\" Letter"
                        } else {
                            "Edit Envelope & Timer"
                        },
                        style = MaterialTheme.typography.headlineMedium,
                        color = appTheme.textPrimary
                    )
                    Text(
                        text = "Write a letter, record a voice message, or both",
                        style = MaterialTheme.typography.bodySmall,
                        color = appTheme.textSecondary
                    )
                }
            }

            EnvelopeEditorForm(
                envTitle = envTitle,
                onTitleChange = { envTitle = it },
                envContent = envContent,
                onContentChange = { envContent = it },
                recordedVoicePath = recordedVoicePath,
                hasRemoteVoiceData = !recordedVoiceData.isNullOrBlank(),
                recordedVoiceDurationMs = recordedVoiceDurationMs,
                isRecordingVoice = isRecordingVoice,
                recordingElapsedMs = recordingElapsedMs,
                voicePlaybackState = voicePlaybackState,
                onStartVoiceRecording = onStartVoiceRecording,
                onStopVoiceRecording = {
                    val recorded = onStopVoiceRecording()
                    if (recorded != null) {
                        recordedVoicePath = recorded.filePath
                        recordedVoiceData = null
                        recordedVoiceDurationMs = recorded.durationMs
                    }
                },
                onClearVoiceNote = {
                    recordedVoicePath = null
                    recordedVoiceData = null
                    recordedVoiceDurationMs = 0L
                },
                onToggleVoicePlayback = {
                    val path = recordedVoicePath
                    if (!path.isNullOrBlank()) {
                        onToggleVoicePlayback(path, recordedVoiceDurationMs)
                    }
                },
                timerMode = timerMode,
                onTimerModeChange = { timerMode = it },
                unlockDateMillis = unlockDateMillis,
                durationHoursText = durationHoursText,
                onDurationHoursChange = { durationHoursText = it.filter { ch -> ch.isDigit() }.take(4) },
                durationMinutesText = durationMinutesText,
                onDurationMinutesChange = { durationMinutesText = it.filter { ch -> ch.isDigit() }.take(2) },
                onApplyPresetDuration = { hours ->
                    durationHoursText = hours.toString()
                    durationMinutesText = "0"
                },
                onPickDateClick = { showDatePicker = true },
                saveLabel = if (editingEnvelope == null) "Seal & Add Envelope" else "Save Envelope Changes",
                onSave = {
                    val computedUnlock = when (timerMode) {
                        UnlockTimerMode.NONE -> null
                        UnlockTimerMode.DATE_TIME -> unlockDateMillis
                        UnlockTimerMode.DURATION -> {
                            val hrs = durationHoursText.toLongOrNull() ?: 0L
                            val mins = durationMinutesText.toLongOrNull() ?: 0L
                            val deltaMs = (hrs * 3_600_000L) + (mins * 60_000L)
                            if (deltaMs > 0L) System.currentTimeMillis() + deltaMs else null
                        }
                    }
                    onSaveEnvelope(
                        envTitle,
                        envContent,
                        computedUnlock,
                        recordedVoicePath,
                        recordedVoiceDurationMs
                    )
                    onDismiss()
                }
            )
        }
    }

    if (showDatePicker) {
        EnvelopeDatePickerDialog(
            initialMillis = unlockDateMillis,
            onDateSelected = { updatedMillis ->
                unlockDateMillis = updatedMillis
                showDatePicker = false
                showTimePicker = true
            },
            onDismiss = { showDatePicker = false }
        )
    }

    if (showTimePicker) {
        EnvelopeTimePickerDialog(
            initialMillis = unlockDateMillis,
            onTimeSelected = { updatedMillis ->
                unlockDateMillis = updatedMillis
                showTimePicker = false
            },
            onDismiss = { showTimePicker = false }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreatorStudioSheet(
    isRecordingVoice: Boolean = false,
    recordingElapsedMs: Long = 0L,
    voicePlaybackState: VoicePlaybackState = VoicePlaybackState(),
    autoCompletedVoiceNote: RecordedVoiceNote? = null,
    onStartVoiceRecording: () -> Boolean = { false },
    onStopVoiceRecording: () -> RecordedVoiceNote? = { null },
    onCancelVoiceRecording: () -> Unit = {},
    onConsumeAutoCompletedVoiceNote: () -> Unit = {},
    onToggleVoicePlayback: (String, Long) -> Unit = { _, _ -> },
    onAddLoveNote: (String) -> Unit,
    onAddEnvelope: (title: String, content: String, unlockAtMillis: Long?) -> Unit = { _, _, _ -> },
    onAddEnvelopeWithVoice: (
        (
            title: String,
            content: String,
            unlockAtMillis: Long?,
            voiceNotePath: String?,
            voiceDurationMs: Long
        ) -> Unit
    )? = null,
    onDismiss: () -> Unit
) {
    val appTheme = LocalUsAppTheme.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedTab by remember { mutableIntStateOf(0) }

    var noteText by remember { mutableStateOf("") }
    var envTitle by remember { mutableStateOf("") }
    var envContent by remember { mutableStateOf("") }
    var recordedVoicePath by remember { mutableStateOf<String?>(null) }
    var recordedVoiceDurationMs by remember { mutableLongStateOf(0L) }
    var timerMode by remember { mutableStateOf(UnlockTimerMode.NONE) }

    LaunchedEffect(autoCompletedVoiceNote) {
        autoCompletedVoiceNote?.let { completed ->
            recordedVoicePath = completed.filePath
            recordedVoiceDurationMs = completed.durationMs
            onConsumeAutoCompletedVoiceNote()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            if (isRecordingVoice) {
                onCancelVoiceRecording()
            }
        }
    }

    val defaultUnlockCal = remember {
        Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 7) }
    }
    var unlockDateMillis by remember { mutableLongStateOf(defaultUnlockCal.timeInMillis) }
    var durationHoursText by remember { mutableStateOf("2") }
    var durationMinutesText by remember { mutableStateOf("0") }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    ModalBottomSheet(
        onDismissRequest = {
            if (isRecordingVoice) onCancelVoiceRecording()
            onDismiss()
        },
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = appTheme.highlight,
                    modifier = Modifier.size(24.dp)
                )
                Column {
                    Text(
                        text = "Rick's Creator Studio",
                        style = MaterialTheme.typography.headlineMedium,
                        color = appTheme.textPrimary
                    )
                    Text(
                        text = "Synced privately between your devices",
                        style = MaterialTheme.typography.bodySmall,
                        color = appTheme.textSecondary
                    )
                }
            }

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    colors = SegmentedButtonDefaults.colors(
                        activeContainerColor = appTheme.container,
                        activeContentColor = appTheme.highlight,
                        inactiveContainerColor = appTheme.surfaceHigh,
                        inactiveContentColor = appTheme.textSecondary
                    ),
                    icon = {
                        Icon(
                            imageVector = Icons.Filled.Favorite,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                ) {
                    Text("Love Jar Note")
                }
                SegmentedButton(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
                    colors = SegmentedButtonDefaults.colors(
                        activeContainerColor = appTheme.container,
                        activeContentColor = appTheme.highlight,
                        inactiveContainerColor = appTheme.surfaceHigh,
                        inactiveContentColor = appTheme.textSecondary
                    ),
                    icon = {
                        Icon(
                            imageVector = Icons.Filled.MailOutline,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                ) {
                    Text("Open When...")
                }
            }

            if (selectedTab == 0) {
                OutlinedTextField(
                    value = noteText,
                    onValueChange = { noteText = it },
                    label = { Text("New Love Jar note or rizz line") },
                    placeholder = { Text("Write something sweet for Lizz...") },
                    minLines = 3,
                    maxLines = 6,
                    colors = royalTextFieldColors(),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("creator_note_input")
                )

                Button(
                    onClick = {
                        onAddLoveNote(noteText)
                        onDismiss()
                    },
                    enabled = noteText.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = appTheme.primary,
                        contentColor = appTheme.textPrimary
                    ),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("creator_save_note_button")
                ) {
                    Text("Drop into Love Jar", style = MaterialTheme.typography.labelLarge)
                }
            } else {
                EnvelopeEditorForm(
                    envTitle = envTitle,
                    onTitleChange = { envTitle = it },
                    envContent = envContent,
                    onContentChange = { envContent = it },
                    recordedVoicePath = recordedVoicePath,
                    hasRemoteVoiceData = false,
                    recordedVoiceDurationMs = recordedVoiceDurationMs,
                    isRecordingVoice = isRecordingVoice,
                    recordingElapsedMs = recordingElapsedMs,
                    voicePlaybackState = voicePlaybackState,
                    onStartVoiceRecording = onStartVoiceRecording,
                    onStopVoiceRecording = {
                        val recorded = onStopVoiceRecording()
                        if (recorded != null) {
                            recordedVoicePath = recorded.filePath
                            recordedVoiceDurationMs = recorded.durationMs
                        }
                    },
                    onClearVoiceNote = {
                        recordedVoicePath = null
                        recordedVoiceDurationMs = 0L
                    },
                    onToggleVoicePlayback = {
                        recordedVoicePath?.let { path ->
                            onToggleVoicePlayback(path, recordedVoiceDurationMs)
                        }
                    },
                    timerMode = timerMode,
                    onTimerModeChange = { timerMode = it },
                    unlockDateMillis = unlockDateMillis,
                    durationHoursText = durationHoursText,
                    onDurationHoursChange = { durationHoursText = it.filter { ch -> ch.isDigit() }.take(4) },
                    durationMinutesText = durationMinutesText,
                    onDurationMinutesChange = { durationMinutesText = it.filter { ch -> ch.isDigit() }.take(2) },
                    onApplyPresetDuration = { hours ->
                        durationHoursText = hours.toString()
                        durationMinutesText = "0"
                    },
                    onPickDateClick = { showDatePicker = true },
                    saveLabel = "Seal & Add Envelope",
                    onSave = {
                        val computedUnlock = when (timerMode) {
                            UnlockTimerMode.NONE -> null
                            UnlockTimerMode.DATE_TIME -> unlockDateMillis
                            UnlockTimerMode.DURATION -> {
                                val hrs = durationHoursText.toLongOrNull() ?: 0L
                                val mins = durationMinutesText.toLongOrNull() ?: 0L
                                val deltaMs = (hrs * 3_600_000L) + (mins * 60_000L)
                                if (deltaMs > 0L) System.currentTimeMillis() + deltaMs else null
                            }
                        }
                        if (onAddEnvelopeWithVoice != null) {
                            onAddEnvelopeWithVoice(
                                envTitle,
                                envContent,
                                computedUnlock,
                                recordedVoicePath,
                                recordedVoiceDurationMs
                            )
                        } else {
                            onAddEnvelope(envTitle, envContent, computedUnlock)
                        }
                        onDismiss()
                    }
                )
            }
        }
    }

    if (showDatePicker) {
        EnvelopeDatePickerDialog(
            initialMillis = unlockDateMillis,
            onDateSelected = { updatedMillis ->
                unlockDateMillis = updatedMillis
                showDatePicker = false
                showTimePicker = true
            },
            onDismiss = { showDatePicker = false }
        )
    }

    if (showTimePicker) {
        EnvelopeTimePickerDialog(
            initialMillis = unlockDateMillis,
            onTimeSelected = { updatedMillis ->
                unlockDateMillis = updatedMillis
                showTimePicker = false
            },
            onDismiss = { showTimePicker = false }
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EnvelopeEditorForm(
    envTitle: String,
    onTitleChange: (String) -> Unit,
    envContent: String,
    onContentChange: (String) -> Unit,
    recordedVoicePath: String?,
    hasRemoteVoiceData: Boolean,
    recordedVoiceDurationMs: Long,
    isRecordingVoice: Boolean,
    recordingElapsedMs: Long,
    voicePlaybackState: VoicePlaybackState,
    onStartVoiceRecording: () -> Boolean,
    onStopVoiceRecording: () -> Unit,
    onClearVoiceNote: () -> Unit,
    onToggleVoicePlayback: () -> Unit,
    timerMode: UnlockTimerMode,
    onTimerModeChange: (UnlockTimerMode) -> Unit,
    unlockDateMillis: Long,
    durationHoursText: String,
    onDurationHoursChange: (String) -> Unit,
    durationMinutesText: String,
    onDurationMinutesChange: (String) -> Unit,
    onApplyPresetDuration: (Int) -> Unit,
    onPickDateClick: () -> Unit,
    saveLabel: String,
    onSave: () -> Unit
) {
    val appTheme = LocalUsAppTheme.current
    val context = LocalContext.current
    var micPermissionNotice by remember { mutableStateOf<String?>(null) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            micPermissionNotice = null
            if (!onStartVoiceRecording()) {
                micPermissionNotice = "Microphone is busy right now. Try again in a moment."
            }
        } else {
            micPermissionNotice = "Microphone permission is needed to record an envelope voice message."
        }
    }

    val hasVoiceAttached = !recordedVoicePath.isNullOrBlank() || hasRemoteVoiceData
    val canSave = envTitle.isNotBlank() &&
        (envContent.isNotBlank() || hasVoiceAttached) &&
        !isRecordingVoice

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        OutlinedTextField(
            value = envTitle,
            onValueChange = onTitleChange,
            label = { Text("Envelope prompt title") },
            placeholder = { Text("e.g., Open when you miss my voice") },
            singleLine = true,
            colors = royalTextFieldColors(),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("creator_envelope_title_input")
        )

        OutlinedTextField(
            value = envContent,
            onValueChange = onContentChange,
            label = { Text("Poem or letter content (optional if voice added)") },
            placeholder = { Text("Pour your heart out here, or leave a voice note below...") },
            minLines = 4,
            maxLines = 10,
            colors = royalTextFieldColors(),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("creator_envelope_content_input")
        )

        Text(
            text = "Voice Message (Optional)",
            style = MaterialTheme.typography.titleSmall,
            color = appTheme.highlight
        )

        when {
            isRecordingVoice -> {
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
                                text = "Recording • ${formatEnvDuration(recordingElapsedMs)} / 00:30",
                                style = MaterialTheme.typography.titleSmall,
                                color = appTheme.textPrimary
                            )
                        }
                        Button(
                            onClick = onStopVoiceRecording,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ErrorBlush,
                                contentColor = appTheme.background
                            ),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("envelope_stop_voice_button")
                        ) {
                            Icon(Icons.Filled.Stop, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Stop")
                        }
                    }
                }
            }

            hasVoiceAttached -> {
                val activePath = recordedVoicePath
                val isThisActive = !activePath.isNullOrBlank() && voicePlaybackState.activePath == activePath
                val isPlaying = isThisActive && voicePlaybackState.isPlaying
                val totalMs = if (isThisActive && voicePlaybackState.durationMs > 0L) {
                    voicePlaybackState.durationMs
                } else {
                    recordedVoiceDurationMs.coerceAtLeast(1000L)
                }
                val posMs = if (isThisActive) voicePlaybackState.positionMs else 0L
                val progress = (posMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f)

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = appTheme.surfaceHigh,
                        border = BorderStroke(1.dp, appTheme.glowBorder.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("envelope_editor_voice_player")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                onClick = onToggleVoicePlayback,
                                enabled = !activePath.isNullOrBlank(),
                                shape = CircleShape,
                                color = appTheme.primary,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(48.dp)
                                    .testTag("envelope_editor_voice_play_button")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                        contentDescription = if (isPlaying) "Pause voice message" else "Play voice message",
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
                                            text = "Voice Message",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = appTheme.textPrimary
                                        )
                                    }
                                    Text(
                                        text = "${formatEnvDuration(posMs)} / ${formatEnvDuration(totalMs)}",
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

                    TextButton(
                        onClick = onClearVoiceNote,
                        modifier = Modifier
                            .align(Alignment.End)
                            .testTag("envelope_remove_voice_button")
                    ) {
                        Text("Remove Voice Message", color = ErrorBlush)
                    }
                }
            }

            else -> {
                OutlinedButton(
                    onClick = {
                        val hasPermission = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.RECORD_AUDIO
                        ) == PackageManager.PERMISSION_GRANTED
                        if (hasPermission) {
                            micPermissionNotice = null
                            if (!onStartVoiceRecording()) {
                                micPermissionNotice = "Microphone is busy right now."
                            }
                        } else {
                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    },
                    border = BorderStroke(1.dp, appTheme.glowBorder.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("envelope_record_voice_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Mic,
                        contentDescription = "Record voice message for envelope",
                        tint = appTheme.highlight,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Record Voice Message (Optional)", color = appTheme.highlight)
                }
            }
        }

        if (micPermissionNotice != null) {
            Text(
                text = micPermissionNotice!!,
                style = MaterialTheme.typography.bodySmall,
                color = ErrorBlush
            )
        }

        Text(
            text = "Unlock Timer",
            style = MaterialTheme.typography.titleSmall,
            color = appTheme.highlight
        )

        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            SegmentedButton(
                selected = timerMode == UnlockTimerMode.NONE,
                onClick = { onTimerModeChange(UnlockTimerMode.NONE) },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 3),
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = appTheme.container,
                    activeContentColor = appTheme.highlight,
                    inactiveContainerColor = appTheme.surfaceHigh,
                    inactiveContentColor = appTheme.textSecondary
                ),
                icon = {
                    Icon(Icons.Filled.LockOpen, null, modifier = Modifier.size(15.dp))
                }
            ) {
                Text("Now", style = MaterialTheme.typography.labelMedium)
            }
            SegmentedButton(
                selected = timerMode == UnlockTimerMode.DATE_TIME,
                onClick = { onTimerModeChange(UnlockTimerMode.DATE_TIME) },
                shape = SegmentedButtonDefaults.itemShape(index = 1, count = 3),
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = appTheme.container,
                    activeContentColor = appTheme.highlight,
                    inactiveContainerColor = appTheme.surfaceHigh,
                    inactiveContentColor = appTheme.textSecondary
                ),
                icon = {
                    Icon(Icons.Filled.CalendarMonth, null, modifier = Modifier.size(15.dp))
                }
            ) {
                Text("Date", style = MaterialTheme.typography.labelMedium)
            }
            SegmentedButton(
                selected = timerMode == UnlockTimerMode.DURATION,
                onClick = { onTimerModeChange(UnlockTimerMode.DURATION) },
                shape = SegmentedButtonDefaults.itemShape(index = 2, count = 3),
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = appTheme.container,
                    activeContentColor = appTheme.highlight,
                    inactiveContainerColor = appTheme.surfaceHigh,
                    inactiveContentColor = appTheme.textSecondary
                ),
                icon = {
                    Icon(Icons.Filled.Timer, null, modifier = Modifier.size(15.dp))
                }
            ) {
                Text("Timer", style = MaterialTheme.typography.labelMedium)
            }
        }

        when (timerMode) {
            UnlockTimerMode.NONE -> {
                Text(
                    text = "This envelope can be opened right away.",
                    style = MaterialTheme.typography.bodySmall,
                    color = appTheme.textSecondary
                )
            }
            UnlockTimerMode.DATE_TIME -> {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = appTheme.surfaceHigh,
                    border = BorderStroke(1.dp, appTheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Unlocks on: ${TimeUtils.formatDateTime(unlockDateMillis)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = appTheme.textPrimary,
                        modifier = Modifier.padding(12.dp)
                    )
                }
                OutlinedButton(
                    onClick = onPickDateClick,
                    border = BorderStroke(1.dp, appTheme.glowBorder.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Filled.CalendarMonth,
                        contentDescription = "Choose unlock date",
                        tint = appTheme.highlight,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text("Pick Unlock Date & Time", color = appTheme.highlight)
                }
            }
            UnlockTimerMode.DURATION -> {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val presets = listOf(
                        2 to "2 hrs",
                        12 to "12 hrs",
                        24 to "24 hrs",
                        72 to "3 days",
                        168 to "7 days"
                    )
                    presets.forEach { (hrs, label) ->
                        val selected = durationHoursText == hrs.toString() &&
                            (durationMinutesText == "0" || durationMinutesText.isBlank())
                        FilterChip(
                            selected = selected,
                            onClick = { onApplyPresetDuration(hrs) },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = appTheme.container,
                                selectedLabelColor = appTheme.highlight,
                                containerColor = appTheme.surfaceHigh,
                                labelColor = appTheme.textSecondary
                            )
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedTextField(
                        value = durationHoursText,
                        onValueChange = onDurationHoursChange,
                        label = { Text("Hours") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = royalTextFieldColors(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = durationMinutesText,
                        onValueChange = onDurationMinutesChange,
                        label = { Text("Minutes") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        colors = royalTextFieldColors(),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        Button(
            onClick = onSave,
            enabled = canSave,
            colors = ButtonDefaults.buttonColors(
                containerColor = appTheme.primary,
                contentColor = appTheme.textPrimary
            ),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("creator_save_envelope_button")
        ) {
            Text(saveLabel, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EnvelopeDatePickerDialog(
    initialMillis: Long,
    onDateSelected: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val appTheme = LocalUsAppTheme.current
    val datePickerState = rememberDatePickerState(initialSelectedDateMillis = initialMillis)
    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val updated = datePickerState.selectedDateMillis?.let { selectedUtcMillis ->
                        val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                            timeInMillis = selectedUtcMillis
                        }
                        Calendar.getInstance().apply {
                            timeInMillis = initialMillis
                            set(Calendar.YEAR, utcCal.get(Calendar.YEAR))
                            set(Calendar.MONTH, utcCal.get(Calendar.MONTH))
                            set(Calendar.DAY_OF_MONTH, utcCal.get(Calendar.DAY_OF_MONTH))
                        }.timeInMillis
                    } ?: initialMillis
                    onDateSelected(updated)
                }
            ) {
                Text("Next: Time", color = appTheme.highlight)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = appTheme.textSecondary)
            }
        }
    ) {
        DatePicker(state = datePickerState)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EnvelopeTimePickerDialog(
    initialMillis: Long,
    onTimeSelected: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val appTheme = LocalUsAppTheme.current
    val cal = remember(initialMillis) {
        Calendar.getInstance().apply { timeInMillis = initialMillis }
    }
    val timePickerState = rememberTimePickerState(
        initialHour = cal.get(Calendar.HOUR_OF_DAY),
        initialMinute = cal.get(Calendar.MINUTE),
        is24Hour = false
    )
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = appTheme.surface,
        title = { Text("Unlock Time", color = appTheme.textPrimary) },
        text = { TimePicker(state = timePickerState) },
        confirmButton = {
            TextButton(
                onClick = {
                    val updated = Calendar.getInstance().apply {
                        timeInMillis = initialMillis
                        set(Calendar.HOUR_OF_DAY, timePickerState.hour)
                        set(Calendar.MINUTE, timePickerState.minute)
                        set(Calendar.SECOND, 0)
                        set(Calendar.MILLISECOND, 0)
                    }
                    onTimeSelected(updated.timeInMillis)
                }
            ) {
                Text("Set", color = appTheme.highlight)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = appTheme.textSecondary)
            }
        }
    )
}

private fun formatEnvDuration(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return String.format(Locale.US, "%02d:%02d", mins, secs)
}

@Composable
fun royalTextFieldColors() = LocalUsAppTheme.current.let { appTheme ->
    OutlinedTextFieldDefaults.colors(
        focusedBorderColor = appTheme.glowBorder,
        unfocusedBorderColor = appTheme.outline,
        focusedTextColor = appTheme.textPrimary,
        unfocusedTextColor = appTheme.textPrimary,
        focusedLabelColor = appTheme.highlight,
        unfocusedLabelColor = appTheme.textSecondary,
        cursorColor = appTheme.highlight
    )
}
