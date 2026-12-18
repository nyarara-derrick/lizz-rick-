package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Drafts
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.R
import com.example.audio.RecordedVoiceNote
import com.example.audio.VoicePlaybackState
import com.example.data.local.EnvelopeEntity
import com.example.media.ChatMediaHelper
import com.example.ui.TimeUtils
import com.example.ui.components.AddEnvelopeSheet
import com.example.ui.components.ButterflyDivider
import com.example.ui.components.ButterflyMark
import com.example.ui.components.CatEmblem
import com.example.ui.components.royalTextFieldColors
import com.example.ui.theme.ErrorBlush
import com.example.ui.theme.LocalUsAppTheme
import com.example.ui.theme.WaxSealViolet
import kotlinx.coroutines.launch
import java.util.Locale

private const val ENVELOPE_EDIT_PIN = "8581"

private enum class EnvelopeFilter(val label: String, val tag: String) {
    ALL("All Envelopes", "envelope_filter_all"),
    UNOPENED("Unopened", "envelope_filter_unopened"),
    OPENED("Opened", "envelope_filter_opened"),
    CREATED_BY_ME("Created by Me", "envelope_filter_created_by_me")
}

@Composable
fun OpenWhenScreen(
    envelopes: List<EnvelopeEntity>,
    nowMillis: Long,
    activeSender: String = "Rick",
    voicePlaybackState: VoicePlaybackState = VoicePlaybackState(),
    isRecordingVoice: Boolean = false,
    recordingElapsedMs: Long = 0L,
    autoCompletedVoiceNote: RecordedVoiceNote? = null,
    onStartVoiceRecording: () -> Boolean = { false },
    onStopVoiceRecording: () -> RecordedVoiceNote? = { null },
    onCancelVoiceRecording: () -> Unit = {},
    onConsumeAutoCompletedVoiceNote: () -> Unit = {},
    onToggleVoicePlayback: (String, Long) -> Unit = { _, _ -> },
    onToggleEnvelopeVoicePlayback: ((EnvelopeEntity) -> Unit)? = null,
    onEnvelopeOpened: (Int) -> Unit,
    onToggleEnvelopeLike: (Int) -> Unit = {},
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
    onUpdateEnvelope: (EnvelopeEntity) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    val appTheme = LocalUsAppTheme.current
    var activeEnvelopeId by remember { mutableStateOf<Int?>(null) }
    var lockedNoticeEnvelope by remember { mutableStateOf<EnvelopeEntity?>(null) }
    var showEnvelopeEditor by remember { mutableStateOf(false) }
    var editingEnvelope by remember { mutableStateOf<EnvelopeEntity?>(null) }
    var pinTargetEnvelope by remember { mutableStateOf<EnvelopeEntity?>(null) }
    var selectedFilter by remember { mutableStateOf(EnvelopeFilter.ALL) }

    val activeEnvelope = remember(envelopes, activeEnvelopeId) {
        activeEnvelopeId?.let { id -> envelopes.firstOrNull { it.id == id } }
    }

    val scopedEnvelopes = remember(envelopes, selectedFilter, activeSender) {
        when (selectedFilter) {
            EnvelopeFilter.ALL -> envelopes
            EnvelopeFilter.UNOPENED -> envelopes.filter { !it.isOpened }
            EnvelopeFilter.OPENED -> envelopes.filter { it.isOpened }
            EnvelopeFilter.CREATED_BY_ME -> {
                if (activeSender.equals("Rick", ignoreCase = true)) {
                    envelopes
                } else {
                    envelopes.filter { !it.isDefault }
                }
            }
        }
    }

    val activeEnvelopes = remember(scopedEnvelopes) {
        scopedEnvelopes.filter { !it.isOpened }
    }
    val openedEnvelopes = remember(scopedEnvelopes) {
        scopedEnvelopes.filter { it.isOpened }
            .sortedByDescending { it.openedAt ?: it.updatedAt }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(contentPadding),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .testTag("open_when_grid")
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.open_when_title),
                            style = MaterialTheme.typography.displayMedium,
                            color = appTheme.textPrimary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.open_when_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = appTheme.textSecondary
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .testTag("envelope_filter_row"),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        EnvelopeFilter.entries.forEach { filter ->
                            val isSelected = selectedFilter == filter
                            FilterChip(
                                selected = isSelected,
                                onClick = { selectedFilter = filter },
                                label = { Text(filter.label) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = appTheme.container,
                                    selectedLabelColor = appTheme.highlight,
                                    containerColor = appTheme.surface,
                                    labelColor = appTheme.textSecondary
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = isSelected,
                                    borderColor = appTheme.outline,
                                    selectedBorderColor = appTheme.glowBorder
                                ),
                                modifier = Modifier.testTag(filter.tag)
                            )
                        }
                    }
                }
            }

            if (activeEnvelopes.isEmpty() && selectedFilter != EnvelopeFilter.OPENED) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = appTheme.surface,
                        border = BorderStroke(1.dp, appTheme.outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("active_envelopes_empty_card")
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Text(
                                text = "Ready for a new secret letter",
                                style = MaterialTheme.typography.titleMedium,
                                color = appTheme.textPrimary,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Opened letters move below so this space stays clean for new envelopes.",
                                style = MaterialTheme.typography.bodySmall,
                                color = appTheme.textSecondary,
                                textAlign = TextAlign.Center
                            )
                            OutlinedButton(
                                onClick = {
                                    editingEnvelope = null
                                    showEnvelopeEditor = true
                                },
                                border = BorderStroke(1.dp, appTheme.glowBorder.copy(alpha = 0.65f))
                            ) {
                                Text("Write New Envelope", color = appTheme.highlight)
                            }
                        }
                    }
                }
            } else if (activeEnvelopes.isNotEmpty()) {
                items(
                    items = activeEnvelopes,
                    key = { it.id }
                ) { envelope ->
                    val unlockAt = envelope.unlockAtMillis
                    val isDateLocked = unlockAt != null && nowMillis < unlockAt
                    EnvelopeGridCard(
                        envelope = envelope,
                        isDateLocked = isDateLocked,
                        nowMillis = nowMillis,
                        activeSender = activeSender,
                        onClick = {
                            if (isDateLocked) {
                                lockedNoticeEnvelope = envelope
                            } else {
                                onEnvelopeOpened(envelope.id)
                                activeEnvelopeId = envelope.id
                            }
                        },
                        onEditClick = {
                            pinTargetEnvelope = envelope
                        },
                        onToggleLike = {
                            onToggleEnvelopeLike(envelope.id)
                        }
                    )
                }
            }

            if (openedEnvelopes.isNotEmpty() && selectedFilter != EnvelopeFilter.UNOPENED) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 12.dp, bottom = 2.dp)
                            .testTag("opened_envelopes_section")
                    ) {
                        ButterflyDivider()
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Opened Envelopes",
                                style = MaterialTheme.typography.headlineMedium,
                                color = appTheme.textPrimary
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = appTheme.surfaceHigh,
                                border = BorderStroke(1.dp, appTheme.outline)
                            ) {
                                Text(
                                    text = "${openedEnvelopes.size}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = appTheme.highlight,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }

                items(
                    items = openedEnvelopes,
                    key = { it.id }
                ) { envelope ->
                    val unlockAt = envelope.unlockAtMillis
                    val isDateLocked = unlockAt != null && nowMillis < unlockAt
                    EnvelopeGridCard(
                        envelope = envelope,
                        isDateLocked = isDateLocked,
                        nowMillis = nowMillis,
                        activeSender = activeSender,
                        onClick = {
                            if (isDateLocked) {
                                lockedNoticeEnvelope = envelope
                            } else {
                                onEnvelopeOpened(envelope.id)
                                activeEnvelopeId = envelope.id
                            }
                        },
                        onEditClick = {
                            pinTargetEnvelope = envelope
                        },
                        onToggleLike = {
                            onToggleEnvelopeLike(envelope.id)
                        }
                    )
                }
            }

            // Dashed "+ Seal a New Envelope" card inside grid
            item(span = { GridItemSpan(maxLineSpan) }) {
                DashedSealNewEnvelopeCard(
                    onClick = {
                        editingEnvelope = null
                        showEnvelopeEditor = true
                    }
                )
            }
        }

        ExtendedFloatingActionButton(
            onClick = {
                editingEnvelope = null
                showEnvelopeEditor = true
            },
            containerColor = appTheme.primary,
            contentColor = appTheme.textPrimary,
            icon = {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = null
                )
            },
            text = {
                Text(
                    text = stringResource(R.string.new_envelope_action),
                    style = MaterialTheme.typography.labelLarge
                )
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .testTag("add_envelope_fab")
        )
    }

    if (showEnvelopeEditor) {
        AddEnvelopeSheet(
            editingEnvelope = editingEnvelope,
            isRecordingVoice = isRecordingVoice,
            recordingElapsedMs = recordingElapsedMs,
            voicePlaybackState = voicePlaybackState,
            autoCompletedVoiceNote = autoCompletedVoiceNote,
            onStartVoiceRecording = onStartVoiceRecording,
            onStopVoiceRecording = onStopVoiceRecording,
            onCancelVoiceRecording = onCancelVoiceRecording,
            onConsumeAutoCompletedVoiceNote = onConsumeAutoCompletedVoiceNote,
            onToggleVoicePlayback = onToggleVoicePlayback,
            onSaveEnvelope = { title, content, unlockMillis, voicePath, voiceDurationMs ->
                val current = editingEnvelope
                if (current == null) {
                    if (onAddEnvelopeWithVoice != null) {
                        onAddEnvelopeWithVoice(title, content, unlockMillis, voicePath, voiceDurationMs)
                    } else {
                        onAddEnvelope(title, content, unlockMillis)
                    }
                } else {
                    val voiceCleared = voicePath.isNullOrBlank()
                    val voiceChanged = voicePath != current.voiceNotePath
                    onUpdateEnvelope(
                        current.copy(
                            title = title.trim(),
                            content = content.trim(),
                            unlockAtMillis = unlockMillis,
                            voiceNotePath = voicePath?.takeIf { it.isNotBlank() },
                            voiceData = when {
                                voiceCleared -> null
                                voiceChanged -> null
                                else -> current.voiceData
                            },
                            voiceDurationMs = if (voiceCleared) 0L else voiceDurationMs
                        )
                    )
                }
            },
            onDismiss = {
                showEnvelopeEditor = false
                editingEnvelope = null
            }
        )
    }

    if (activeEnvelope != null) {
        EnvelopeLetterModal(
            envelope = activeEnvelope,
            voicePlaybackState = voicePlaybackState,
            onToggleVoicePlayback = onToggleVoicePlayback,
            onToggleEnvelopeVoicePlayback = onToggleEnvelopeVoicePlayback,
            onToggleLike = { onToggleEnvelopeLike(activeEnvelope.id) },
            onDismiss = { activeEnvelopeId = null }
        )
    }

    if (lockedNoticeEnvelope != null) {
        val targetMillis = lockedNoticeEnvelope!!.unlockAtMillis ?: nowMillis
        val countdown = TimeUtils.calculateCountdown(targetMillis, nowMillis)
        AlertDialog(
            onDismissRequest = { lockedNoticeEnvelope = null },
            containerColor = appTheme.surface,
            titleContentColor = appTheme.textPrimary,
            textContentColor = appTheme.textSecondary,
            icon = {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = null,
                    tint = appTheme.highlight
                )
            },
            title = {
                Text(
                    text = "Sealed With Patience",
                    style = MaterialTheme.typography.headlineMedium,
                    textAlign = TextAlign.Center
                )
            },
            text = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = "\"${lockedNoticeEnvelope!!.title}\" unlocks on ${TimeUtils.formatDateTime(targetMillis)}.",
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center
                    )
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = appTheme.container,
                        border = BorderStroke(1.dp, appTheme.glowBorder.copy(alpha = 0.55f))
                    ) {
                        Text(
                            text = TimeUtils.formatCompactCountdown(countdown),
                            style = MaterialTheme.typography.titleMedium,
                            color = appTheme.textPrimary,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { lockedNoticeEnvelope = null }) {
                    Text("I'll Wait 💜", color = appTheme.highlight)
                }
            }
        )
    }

    if (pinTargetEnvelope != null) {
        EnvelopeEditPinDialog(
            onUnlockSuccess = {
                editingEnvelope = pinTargetEnvelope
                pinTargetEnvelope = null
                showEnvelopeEditor = true
            },
            onDismiss = {
                pinTargetEnvelope = null
            }
        )
    }
}

@Composable
private fun DashedSealNewEnvelopeCard(
    onClick: () -> Unit
) {
    val appTheme = LocalUsAppTheme.current
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        color = appTheme.surface.copy(alpha = 0.65f),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("seal_new_envelope_card")
    ) {
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.matchParentSize()) {
                drawRoundRect(
                    color = appTheme.glowBorder.copy(alpha = 0.5f),
                    cornerRadius = CornerRadius(22.dp.toPx(), 22.dp.toPx()),
                    style = Stroke(
                        width = 1.5.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 10f), 0f)
                    )
                )
            }
            Row(
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Add,
                    contentDescription = null,
                    tint = appTheme.highlight,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = "+ Seal a New Envelope",
                    style = MaterialTheme.typography.titleSmall,
                    color = appTheme.highlight,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
    }
}

@Composable
private fun EnvelopeEditPinDialog(
    onUnlockSuccess: () -> Unit,
    onDismiss: () -> Unit
) {
    val appTheme = LocalUsAppTheme.current
    var pinInput by remember { mutableStateOf("") }
    var isError by remember { mutableStateOf(false) }

    val tryUnlock = {
        if (pinInput == ENVELOPE_EDIT_PIN) {
            onUnlockSuccess()
        } else {
            isError = true
            pinInput = ""
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = appTheme.surface,
            border = BorderStroke(1.dp, appTheme.glowBorder.copy(alpha = 0.45f)),
            tonalElevation = 8.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .widthIn(max = 420.dp)
                .testTag("envelope_edit_pin_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = "Edit PIN lock",
                    tint = appTheme.highlight
                )
                Text(
                    text = "Enter PIN",
                    style = MaterialTheme.typography.headlineMedium,
                    color = appTheme.textPrimary,
                    textAlign = TextAlign.Center
                )
                OutlinedTextField(
                    value = pinInput,
                    onValueChange = { next ->
                        val digitsOnly = next.filter { it.isDigit() }.take(8)
                        pinInput = digitsOnly
                        if (isError) isError = false
                    },
                    label = { Text("PIN") },
                    singleLine = true,
                    isError = isError,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.NumberPassword,
                        imeAction = ImeAction.Done
                    ),
                    keyboardActions = KeyboardActions(
                        onDone = { tryUnlock() }
                    ),
                    colors = royalTextFieldColors(),
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("envelope_edit_pin_input")
                )
                if (isError) {
                    Text(
                        text = "Incorrect PIN",
                        style = MaterialTheme.typography.bodySmall,
                        color = ErrorBlush,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("envelope_edit_pin_error")
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Cancel", color = appTheme.textSecondary)
                    }
                    Button(
                        onClick = tryUnlock,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = appTheme.primary,
                            contentColor = appTheme.textPrimary
                        ),
                        modifier = Modifier.testTag("envelope_edit_pin_confirm")
                    ) {
                        Text("Unlock")
                    }
                }
            }
        }
    }
}

@Composable
private fun EnvelopeGridCard(
    envelope: EnvelopeEntity,
    isDateLocked: Boolean,
    nowMillis: Long,
    activeSender: String,
    onClick: () -> Unit,
    onEditClick: () -> Unit,
    onToggleLike: () -> Unit
) {
    val appTheme = LocalUsAppTheme.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val flipAnim = remember { Animatable(0f) }
    var isFlipping by remember { mutableStateOf(false) }

    val hasVoice = !envelope.voiceNotePath.isNullOrBlank() || !envelope.voiceData.isNullOrBlank()

    val countdownText = remember(envelope.unlockAtMillis, nowMillis, isDateLocked) {
        val unlockAt = envelope.unlockAtMillis
        if (isDateLocked && unlockAt != null) {
            TimeUtils.formatCompactCountdown(TimeUtils.calculateCountdown(unlockAt, nowMillis))
        } else {
            null
        }
    }

    Surface(
        onClick = {
            if (isFlipping) return@Surface
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            if (isDateLocked) {
                onClick()
            } else {
                scope.launch {
                    isFlipping = true
                    flipAnim.snapTo(0f)
                    flipAnim.animateTo(
                        targetValue = 180f,
                        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing)
                    )
                    onClick()
                    flipAnim.snapTo(0f)
                    isFlipping = false
                }
            }
        },
        shape = RoundedCornerShape(24.dp),
        color = if (isDateLocked) appTheme.backgroundMid else appTheme.surface,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                colors = if (isDateLocked) {
                    listOf(appTheme.outline, WaxSealViolet)
                } else {
                    listOf(appTheme.glowBorder.copy(alpha = 0.65f), appTheme.outline)
                }
            )
        ),
        tonalElevation = 6.dp,
        modifier = Modifier
            .fillMaxWidth()
            .height(236.dp)
            .graphicsLayer {
                val rot = flipAnim.value
                rotationY = if (rot <= 90f) rot else rot - 180f
                cameraDistance = 12f * density
            }
            .testTag("envelope_card_${envelope.id}")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val w = size.width
                val h = size.height
                val flapDepth = h * 0.34f
                val path = Path().apply {
                    moveTo(0f, 0f)
                    lineTo(w * 0.5f, flapDepth)
                    lineTo(w, 0f)
                }
                drawPath(
                    path = path,
                    color = if (isDateLocked) {
                        WaxSealViolet.copy(alpha = 0.5f)
                    } else {
                        appTheme.glowBorder.copy(alpha = 0.34f)
                    },
                    style = Stroke(width = 1.4.dp.toPx())
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onEditClick,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("edit_envelope_${envelope.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = "Edit envelope timer or message",
                            tint = appTheme.textSecondary.copy(alpha = 0.85f),
                            modifier = Modifier.size(16.dp)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = when {
                                isDateLocked -> WaxSealViolet.copy(alpha = 0.45f)
                                envelope.isOpened -> appTheme.surfaceHigh
                                else -> appTheme.container
                            }
                        ) {
                            Text(
                                text = when {
                                    isDateLocked -> "Locked"
                                    envelope.isOpened -> "Opened"
                                    else -> "Sealed"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (isDateLocked) appTheme.highlight else appTheme.textPrimary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }

                        IconButton(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleLike()
                            },
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("like_envelope_${envelope.id}")
                        ) {
                            Icon(
                                imageVector = if (envelope.isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = if (envelope.isLiked) "Unlike envelope" else "Like envelope",
                                tint = if (envelope.isLiked) appTheme.highlight else appTheme.textSecondary.copy(alpha = 0.78f),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }

                // Wax seal with stylized butterfly or cat crest
                Box(contentAlignment = Alignment.Center) {
                    Surface(
                        shape = CircleShape,
                        color = if (isDateLocked) WaxSealViolet else appTheme.container,
                        border = BorderStroke(
                            width = 1.5.dp,
                            color = if (isDateLocked) {
                                appTheme.highlight.copy(alpha = 0.6f)
                            } else {
                                appTheme.glowBorder.copy(alpha = 0.75f)
                            }
                        ),
                        modifier = Modifier.size(56.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = when {
                                    isDateLocked -> Icons.Filled.Lock
                                    envelope.isOpened -> Icons.Filled.Drafts
                                    else -> Icons.Filled.Mail
                                },
                                contentDescription = if (isDateLocked) "Locked wax seal" else "Open envelope",
                                tint = appTheme.textPrimary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                    if (activeSender.equals("Rick", ignoreCase = true) && !envelope.isDefault) {
                        CatEmblem(
                            modifier = Modifier
                                .size(19.dp)
                                .align(Alignment.BottomEnd),
                            coatColor = appTheme.secondary,
                            highlightColor = appTheme.highlight
                        )
                    } else {
                        ButterflyMark(
                            modifier = Modifier
                                .size(19.dp)
                                .align(Alignment.BottomEnd),
                            animated = false,
                            wingColor = appTheme.primary,
                            highlightColor = appTheme.highlight
                        )
                    }
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = envelope.title,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            lineHeight = 18.sp
                        ),
                        color = appTheme.textPrimary,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (hasVoice && !isDateLocked) {
                        Spacer(modifier = Modifier.height(5.dp))
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = appTheme.surfaceHigh,
                            border = BorderStroke(1.dp, appTheme.glowBorder.copy(alpha = 0.45f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Mic,
                                    contentDescription = "Contains voice message",
                                    tint = appTheme.highlight,
                                    modifier = Modifier.size(12.dp)
                                )
                                Text(
                                    text = if (envelope.voiceDurationMs > 0L) {
                                        "Voice • ${formatEnvelopeDuration(envelope.voiceDurationMs)}"
                                    } else {
                                        "Voice included"
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = appTheme.highlight
                                )
                            }
                        }
                    }
                    if (countdownText != null) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = countdownText,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = appTheme.highlight,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EnvelopeLetterModal(
    envelope: EnvelopeEntity,
    voicePlaybackState: VoicePlaybackState,
    onToggleVoicePlayback: (String, Long) -> Unit,
    onToggleEnvelopeVoicePlayback: ((EnvelopeEntity) -> Unit)?,
    onToggleLike: () -> Unit,
    onDismiss: () -> Unit
) {
    val appTheme = LocalUsAppTheme.current
    val context = LocalContext.current
    val hasVoice = !envelope.voiceNotePath.isNullOrBlank() || !envelope.voiceData.isNullOrBlank()
    val resolvedAudioPath by produceState<String?>(
        initialValue = envelope.voiceNotePath?.takeIf { ChatMediaHelper.isLocalMediaAvailable(it) },
        envelope.remoteId,
        envelope.voiceNotePath,
        envelope.voiceData
    ) {
        value = if (hasVoice) {
            ChatMediaHelper.ensureAudioFilePath(
                context = context,
                remoteId = envelope.remoteId,
                localMediaPath = envelope.voiceNotePath,
                mediaData = envelope.voiceData,
                cachePrefix = "env_audio_"
            )
        } else {
            null
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = appTheme.surface,
            border = BorderStroke(
                width = 1.5.dp,
                brush = Brush.linearGradient(
                    colors = listOf(appTheme.highlight, appTheme.glowBorder.copy(alpha = 0.55f))
                )
            ),
            tonalElevation = 14.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 24.dp)
                .widthIn(max = 520.dp)
                .heightIn(max = 640.dp)
                .testTag("envelope_letter_modal")
        ) {
            Column(
                modifier = Modifier.padding(24.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Favorite,
                                contentDescription = null,
                                tint = appTheme.highlight,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "FROM RICK TO LIZZ",
                                style = MaterialTheme.typography.labelSmall,
                                color = appTheme.secondary,
                                letterSpacing = 1.2.sp
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = envelope.title,
                            style = MaterialTheme.typography.headlineMedium,
                            color = appTheme.textPrimary
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onToggleLike,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("modal_like_envelope_${envelope.id}")
                        ) {
                            Icon(
                                imageVector = if (envelope.isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = if (envelope.isLiked) "Unlike envelope" else "Like envelope",
                                tint = if (envelope.isLiked) appTheme.highlight else appTheme.textSecondary
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Close letter",
                                tint = appTheme.textSecondary
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                ButterflyDivider()
                Spacer(modifier = Modifier.height(14.dp))

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (hasVoice) {
                        val isActiveTrack = !resolvedAudioPath.isNullOrBlank() &&
                            voicePlaybackState.activePath == resolvedAudioPath
                        val isPlaying = isActiveTrack && voicePlaybackState.isPlaying
                        val totalMs = if (isActiveTrack && voicePlaybackState.durationMs > 0L) {
                            voicePlaybackState.durationMs
                        } else {
                            envelope.voiceDurationMs.coerceAtLeast(1000L)
                        }
                        val posMs = if (isActiveTrack) voicePlaybackState.positionMs else 0L
                        val progress = (posMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f)

                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = appTheme.surfaceHigh,
                            border = BorderStroke(1.dp, appTheme.glowBorder.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("envelope_voice_player")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    onClick = {
                                        val path = resolvedAudioPath
                                        if (!path.isNullOrBlank()) {
                                            onToggleVoicePlayback(path, envelope.voiceDurationMs)
                                        } else {
                                            onToggleEnvelopeVoicePlayback?.invoke(envelope)
                                        }
                                    },
                                    shape = CircleShape,
                                    color = appTheme.primary,
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .size(48.dp)
                                        .testTag("envelope_voice_play_button")
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                            contentDescription = if (isPlaying) "Pause voice message" else "Play voice message",
                                            tint = appTheme.textPrimary,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                }

                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.GraphicEq,
                                                contentDescription = null,
                                                tint = appTheme.highlight,
                                                modifier = Modifier.size(15.dp)
                                            )
                                            Text(
                                                text = "Voice Message",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = appTheme.textPrimary
                                            )
                                        }
                                        Text(
                                            text = "${formatEnvelopeDuration(posMs)} / ${formatEnvelopeDuration(totalMs)}",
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
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(50))
                                    )
                                }
                            }
                        }
                    }

                    if (envelope.content.isNotBlank()) {
                        Text(
                            text = envelope.content,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                lineHeight = 25.sp
                            ),
                            color = appTheme.textPrimary
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                }
            }
        }
    }
}

private fun formatEnvelopeDuration(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val mins = totalSec / 60L
    val secs = totalSec % 60L
    return String.format(Locale.US, "%02d:%02d", mins, secs)
}
