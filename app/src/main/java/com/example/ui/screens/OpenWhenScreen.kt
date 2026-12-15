package com.example.ui.screens

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mail
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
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
import com.example.data.local.EnvelopeEntity
import com.example.ui.TimeUtils
import com.example.ui.components.AddEnvelopeSheet
import com.example.ui.components.ButterflyDivider
import com.example.ui.components.ButterflyMark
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
import com.example.ui.theme.WaxSealViolet
import kotlinx.coroutines.launch

private const val ENVELOPE_EDIT_PIN = "8581"

@Composable
fun OpenWhenScreen(
    envelopes: List<EnvelopeEntity>,
    nowMillis: Long,
    onEnvelopeOpened: (Int) -> Unit,
    onAddEnvelope: (title: String, content: String, unlockAtMillis: Long?) -> Unit,
    onUpdateEnvelope: (EnvelopeEntity) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    var activeEnvelope by remember { mutableStateOf<EnvelopeEntity?>(null) }
    var lockedNoticeEnvelope by remember { mutableStateOf<EnvelopeEntity?>(null) }
    var showEnvelopeEditor by remember { mutableStateOf(false) }
    var editingEnvelope by remember { mutableStateOf<EnvelopeEntity?>(null) }
    var pinTargetEnvelope by remember { mutableStateOf<EnvelopeEntity?>(null) }

    val activeEnvelopes = remember(envelopes) {
        envelopes.filter { !it.isOpened }
    }
    val openedEnvelopes = remember(envelopes) {
        envelopes.filter { it.isOpened }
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
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 96.dp),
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
                        .padding(horizontal = 4.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = stringResource(R.string.open_when_title),
                        style = MaterialTheme.typography.displayMedium,
                        color = CrispWhiteText
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = stringResource(R.string.open_when_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = SoftLilacText
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                }
            }

            if (activeEnvelopes.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = RoyalAmethystSurface.copy(alpha = 0.88f),
                        border = BorderStroke(1.dp, RoyalOutline.copy(alpha = 0.8f)),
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
                                color = CrispWhiteText,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Opened letters move below so this space stays clean for new envelopes.",
                                style = MaterialTheme.typography.bodySmall,
                                color = SoftLilacText,
                                textAlign = TextAlign.Center
                            )
                            OutlinedButton(
                                onClick = {
                                    editingEnvelope = null
                                    showEnvelopeEditor = true
                                },
                                border = BorderStroke(1.dp, ElectricLavender.copy(alpha = 0.65f))
                            ) {
                                Text("Write New Envelope", color = LavenderPinkHighlight)
                            }
                        }
                    }
                }
            } else {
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
                        onClick = {
                            if (isDateLocked) {
                                lockedNoticeEnvelope = envelope
                            } else {
                                onEnvelopeOpened(envelope.id)
                                activeEnvelope = envelope
                            }
                        },
                        onEditClick = {
                            pinTargetEnvelope = envelope
                        }
                    )
                }
            }

            if (openedEnvelopes.isNotEmpty()) {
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
                                color = CrispWhiteText
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = RoyalAmethystSurfaceHigh,
                                border = BorderStroke(1.dp, RoyalOutline)
                            ) {
                                Text(
                                    text = "${openedEnvelopes.size}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = LavenderPinkHighlight,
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
                        onClick = {
                            if (isDateLocked) {
                                lockedNoticeEnvelope = envelope
                            } else {
                                onEnvelopeOpened(envelope.id)
                                activeEnvelope = envelope
                            }
                        },
                        onEditClick = {
                            pinTargetEnvelope = envelope
                        }
                    )
                }
            }
        }

        ExtendedFloatingActionButton(
            onClick = {
                editingEnvelope = null
                showEnvelopeEditor = true
            },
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
            onSaveEnvelope = { title, content, unlockMillis ->
                val current = editingEnvelope
                if (current == null) {
                    onAddEnvelope(title, content, unlockMillis)
                } else {
                    onUpdateEnvelope(
                        current.copy(
                            title = title.trim(),
                            content = content.trim(),
                            unlockAtMillis = unlockMillis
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
            envelope = activeEnvelope!!,
            onDismiss = { activeEnvelope = null }
        )
    }

    if (lockedNoticeEnvelope != null) {
        val targetMillis = lockedNoticeEnvelope!!.unlockAtMillis ?: nowMillis
        val countdown = TimeUtils.calculateCountdown(targetMillis, nowMillis)
        AlertDialog(
            onDismissRequest = { lockedNoticeEnvelope = null },
            containerColor = RoyalAmethystSurface,
            titleContentColor = CrispWhiteText,
            textContentColor = SoftLilacText,
            icon = {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = null,
                    tint = LavenderPinkHighlight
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
                        color = RoyalVioletContainer,
                        border = BorderStroke(1.dp, ElectricLavender.copy(alpha = 0.55f))
                    ) {
                        Text(
                            text = TimeUtils.formatCompactCountdown(countdown),
                            style = MaterialTheme.typography.titleMedium,
                            color = CrispWhiteText,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { lockedNoticeEnvelope = null }) {
                    Text("I'll Wait 💜", color = LavenderPinkHighlight)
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
private fun EnvelopeEditPinDialog(
    onUnlockSuccess: () -> Unit,
    onDismiss: () -> Unit
) {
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
            color = RoyalAmethystSurface,
            border = BorderStroke(1.dp, ElectricLavender.copy(alpha = 0.45f)),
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
                    tint = LavenderPinkHighlight
                )
                Text(
                    text = "Enter PIN",
                    style = MaterialTheme.typography.headlineMedium,
                    color = CrispWhiteText,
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
                        Text("Cancel", color = SoftLilacText)
                    }
                    Button(
                        onClick = tryUnlock,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = OrchidPrimary,
                            contentColor = CrispWhiteText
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
    onClick: () -> Unit,
    onEditClick: () -> Unit
) {
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val flipAnim = remember { Animatable(0f) }
    var isFlipping by remember { mutableStateOf(false) }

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
        color = if (isDateLocked) RoyalVelvetBackground.copy(alpha = 0.9f) else RoyalAmethystSurface,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                colors = if (isDateLocked) {
                    listOf(RoyalOutline, WaxSealViolet)
                } else {
                    listOf(OrchidPrimary.copy(alpha = 0.65f), RoyalOutline)
                }
            )
        ),
        tonalElevation = 6.dp,
        modifier = Modifier
            .fillMaxWidth()
            .height(220.dp)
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
                        ElectricLavender.copy(alpha = 0.34f)
                    },
                    style = Stroke(width = 1.4.dp.toPx())
                )
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(12.dp),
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
                            .size(32.dp)
                            .testTag("edit_envelope_${envelope.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = "Edit envelope timer or message",
                            tint = SoftLilacText.copy(alpha = 0.78f),
                            modifier = Modifier.size(15.dp)
                        )
                    }

                    Surface(
                        shape = RoundedCornerShape(50),
                        color = when {
                            isDateLocked -> WaxSealViolet.copy(alpha = 0.45f)
                            envelope.isOpened -> RoyalAmethystSurfaceHigh
                            else -> RoyalVioletContainer
                        }
                    ) {
                        Text(
                            text = when {
                                isDateLocked -> "Locked"
                                envelope.isOpened -> "Opened"
                                else -> "Sealed"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isDateLocked) LavenderPinkHighlight else CrispWhiteText,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }

                // Wax seal with subtle butterfly accent
                Box(contentAlignment = Alignment.Center) {
                    Surface(
                        shape = CircleShape,
                        color = if (isDateLocked) WaxSealViolet else RoyalVioletContainer,
                        border = BorderStroke(
                            width = 1.5.dp,
                            color = if (isDateLocked) LavenderPinkHighlight.copy(alpha = 0.6f) else ElectricLavender.copy(alpha = 0.7f)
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
                                tint = CrispWhiteText,
                                modifier = Modifier.size(25.dp)
                            )
                        }
                    }
                    ButterflyMark(
                        modifier = Modifier
                            .size(18.dp)
                            .align(Alignment.BottomEnd),
                        animated = false
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = envelope.title,
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            lineHeight = 18.sp
                        ),
                        color = CrispWhiteText,
                        textAlign = TextAlign.Center,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (countdownText != null) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = countdownText,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = LavenderPinkHighlight,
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
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = RoyalAmethystSurface,
            border = BorderStroke(
                width = 1.5.dp,
                brush = Brush.linearGradient(
                    colors = listOf(LavenderPinkHighlight, OrchidPrimary.copy(alpha = 0.55f))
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
                                tint = LavenderPinkHighlight,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "FROM RICK TO LIZZ",
                                style = MaterialTheme.typography.labelSmall,
                                color = ElectricLavender,
                                letterSpacing = 1.2.sp
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = envelope.title,
                            style = MaterialTheme.typography.headlineMedium,
                            color = CrispWhiteText
                        )
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close letter",
                            tint = SoftLilacText
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                ButterflyDivider()
                Spacer(modifier = Modifier.height(14.dp))

                Column(
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        text = envelope.content,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            lineHeight = 25.sp
                        ),
                        color = CrispWhiteText
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                }
            }
        }
    }
}
