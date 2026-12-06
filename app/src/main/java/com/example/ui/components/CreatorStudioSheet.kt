package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.MailOutline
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
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.local.EnvelopeEntity
import com.example.ui.TimeUtils
import com.example.ui.theme.CrispWhiteText
import com.example.ui.theme.ElectricLavender
import com.example.ui.theme.LavenderPinkHighlight
import com.example.ui.theme.OrchidPrimary
import com.example.ui.theme.RoyalAmethystSurface
import com.example.ui.theme.RoyalAmethystSurfaceHigh
import com.example.ui.theme.RoyalOutline
import com.example.ui.theme.RoyalVioletContainer
import com.example.ui.theme.SoftLilacText
import java.util.Calendar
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
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = RoyalAmethystSurface,
        titleContentColor = CrispWhiteText,
        textContentColor = SoftLilacText,
        icon = {
            Icon(
                imageVector = Icons.Filled.AutoAwesome,
                contentDescription = "Creator Studio",
                tint = LavenderPinkHighlight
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
                text = "Add new \"Open When...\" envelopes (with optional date or duration locks) or tuck extra sweet notes into Lizz's Love Jar.",
                style = MaterialTheme.typography.bodyMedium
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = OrchidPrimary,
                    contentColor = CrispWhiteText
                ),
                modifier = Modifier.testTag("creator_confirm_button")
            ) {
                Text("Enter Studio")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = SoftLilacText)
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
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var noteText by remember { mutableStateOf("") }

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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Favorite,
                    contentDescription = null,
                    tint = LavenderPinkHighlight,
                    modifier = Modifier.size(22.dp)
                )
                Column {
                    Text(
                        text = "Add to the Love Jar",
                        style = MaterialTheme.typography.headlineMedium,
                        color = CrispWhiteText
                    )
                    Text(
                        text = "Drop a new love note or rizz line inside",
                        style = MaterialTheme.typography.bodySmall,
                        color = SoftLilacText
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
                    containerColor = OrchidPrimary,
                    contentColor = CrispWhiteText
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
    onSaveEnvelope: (title: String, content: String, unlockAtMillis: Long?) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var envTitle by remember(editingEnvelope) { mutableStateOf(editingEnvelope?.title ?: "") }
    var envContent by remember(editingEnvelope) { mutableStateOf(editingEnvelope?.content ?: "") }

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
    var unlockDateMillis by remember(editingEnvelope) { mutableStateOf(defaultUnlockCal.timeInMillis) }
    var durationHoursText by remember { mutableStateOf("2") }
    var durationMinutesText by remember { mutableStateOf("0") }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.MailOutline,
                    contentDescription = null,
                    tint = LavenderPinkHighlight,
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
                        color = CrispWhiteText
                    )
                    Text(
                        text = "Seal a poem or letter with an optional date or countdown lock",
                        style = MaterialTheme.typography.bodySmall,
                        color = SoftLilacText
                    )
                }
            }

            EnvelopeEditorForm(
                envTitle = envTitle,
                onTitleChange = { envTitle = it },
                envContent = envContent,
                onContentChange = { envContent = it },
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
                    onSaveEnvelope(envTitle, envContent, computedUnlock)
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
    onAddLoveNote: (String) -> Unit,
    onAddEnvelope: (title: String, content: String, unlockAtMillis: Long?) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var selectedTab by remember { mutableIntStateOf(0) }

    var noteText by remember { mutableStateOf("") }
    var envTitle by remember { mutableStateOf("") }
    var envContent by remember { mutableStateOf("") }
    var timerMode by remember { mutableStateOf(UnlockTimerMode.NONE) }

    val defaultUnlockCal = remember {
        Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, 7) }
    }
    var unlockDateMillis by remember { mutableStateOf(defaultUnlockCal.timeInMillis) }
    var durationHoursText by remember { mutableStateOf("2") }
    var durationMinutesText by remember { mutableStateOf("0") }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.AutoAwesome,
                    contentDescription = null,
                    tint = LavenderPinkHighlight,
                    modifier = Modifier.size(24.dp)
                )
                Column {
                    Text(
                        text = "Rick's Creator Studio",
                        style = MaterialTheme.typography.headlineMedium,
                        color = CrispWhiteText
                    )
                    Text(
                        text = "Saved locally on this device for Lizz",
                        style = MaterialTheme.typography.bodySmall,
                        color = SoftLilacText
                    )
                }
            }

            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                SegmentedButton(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
                    colors = SegmentedButtonDefaults.colors(
                        activeContainerColor = RoyalVioletContainer,
                        activeContentColor = LavenderPinkHighlight,
                        inactiveContainerColor = RoyalAmethystSurfaceHigh,
                        inactiveContentColor = SoftLilacText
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
                        activeContainerColor = RoyalVioletContainer,
                        activeContentColor = LavenderPinkHighlight,
                        inactiveContainerColor = RoyalAmethystSurfaceHigh,
                        inactiveContentColor = SoftLilacText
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
                        containerColor = OrchidPrimary,
                        contentColor = CrispWhiteText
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
                        onAddEnvelope(envTitle, envContent, computedUnlock)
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
            label = { Text("Poem or letter content") },
            placeholder = { Text("Pour your heart out here...") },
            minLines = 5,
            maxLines = 10,
            colors = royalTextFieldColors(),
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("creator_envelope_content_input")
        )

        Text(
            text = "Unlock Timer",
            style = MaterialTheme.typography.titleSmall,
            color = LavenderPinkHighlight
        )

        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            SegmentedButton(
                selected = timerMode == UnlockTimerMode.NONE,
                onClick = { onTimerModeChange(UnlockTimerMode.NONE) },
                shape = SegmentedButtonDefaults.itemShape(index = 0, count = 3),
                colors = SegmentedButtonDefaults.colors(
                    activeContainerColor = RoyalVioletContainer,
                    activeContentColor = LavenderPinkHighlight,
                    inactiveContainerColor = RoyalAmethystSurfaceHigh,
                    inactiveContentColor = SoftLilacText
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
                    activeContainerColor = RoyalVioletContainer,
                    activeContentColor = LavenderPinkHighlight,
                    inactiveContainerColor = RoyalAmethystSurfaceHigh,
                    inactiveContentColor = SoftLilacText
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
                    activeContainerColor = RoyalVioletContainer,
                    activeContentColor = LavenderPinkHighlight,
                    inactiveContainerColor = RoyalAmethystSurfaceHigh,
                    inactiveContentColor = SoftLilacText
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
                    color = SoftLilacText
                )
            }
            UnlockTimerMode.DATE_TIME -> {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = RoyalAmethystSurfaceHigh,
                    border = BorderStroke(1.dp, RoyalOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "Unlocks on: ${TimeUtils.formatDateTime(unlockDateMillis)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = CrispWhiteText,
                        modifier = Modifier.padding(12.dp)
                    )
                }
                OutlinedButton(
                    onClick = onPickDateClick,
                    border = BorderStroke(1.dp, ElectricLavender.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Filled.CalendarMonth,
                        contentDescription = "Choose unlock date",
                        tint = LavenderPinkHighlight,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text("Pick Unlock Date & Time", color = LavenderPinkHighlight)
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
                        val selected = durationHoursText == hrs.toString() && (durationMinutesText == "0" || durationMinutesText.isBlank())
                        FilterChip(
                            selected = selected,
                            onClick = { onApplyPresetDuration(hrs) },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RoyalVioletContainer,
                                selectedLabelColor = LavenderPinkHighlight,
                                containerColor = RoyalAmethystSurfaceHigh,
                                labelColor = SoftLilacText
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
            enabled = envTitle.isNotBlank() && envContent.isNotBlank(),
            colors = ButtonDefaults.buttonColors(
                containerColor = OrchidPrimary,
                contentColor = CrispWhiteText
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
                Text("Next: Time", color = LavenderPinkHighlight)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = SoftLilacText)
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
        containerColor = RoyalAmethystSurface,
        title = { Text("Unlock Time", color = CrispWhiteText) },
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
                Text("Set", color = LavenderPinkHighlight)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = SoftLilacText)
            }
        }
    )
}

@Composable
fun royalTextFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedBorderColor = ElectricLavender,
    unfocusedBorderColor = RoyalOutline,
    focusedTextColor = CrispWhiteText,
    unfocusedTextColor = CrispWhiteText,
    focusedLabelColor = LavenderPinkHighlight,
    unfocusedLabelColor = SoftLilacText,
    cursorColor = LavenderPinkHighlight
)
