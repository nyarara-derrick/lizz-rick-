package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.FlightLand
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.local.ChatMessageEntity
import com.example.data.local.CountdownEntity
import com.example.data.local.LoveNoteEntity
import com.example.data.local.SeedData
import com.example.data.remote.SyncStatusKind
import com.example.data.remote.SyncStatusUi
import com.example.ui.CountdownParts
import com.example.ui.TimeUtils
import com.example.ui.components.AddLoveNoteSheet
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
import com.example.ui.theme.SoftSuccess
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    nowMillis: Long,
    countdowns: List<CountdownEntity>,
    loveNotes: List<LoveNoteEntity>,
    favoriteLoveNotes: List<LoveNoteEntity>,
    drawnNote: LoveNoteEntity?,
    isJarEmptyDialogVisible: Boolean,
    syncStatus: SyncStatusUi,
    onDrawNote: () -> Unit,
    onDismissNote: () -> Unit,
    onToggleFavoriteNote: (LoveNoteEntity) -> Unit,
    onResetLoveJar: () -> Unit,
    onDismissJarEmpty: () -> Unit,
    onAddLoveNote: (String) -> Unit,
    onSelectCountdown: (Int) -> Unit,
    onAddCountdown: (String, Long) -> Unit,
    onUpdateCountdown: (CountdownEntity) -> Unit,
    onDeleteCountdown: (CountdownEntity) -> Unit,
    onOpenSettings: () -> Unit,
    onLongPressTitle: () -> Unit,
    latestChatMessage: ChatMessageEntity? = null,
    totalChatCount: Int = 0,
    onOpenChat: () -> Unit = {},
    onOpenTruthOrDare: () -> Unit = {},
    onStartCall: (Boolean) -> Unit = {},
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val activeCountdown = remember(countdowns) {
        countdowns.firstOrNull { it.isSelected } ?: countdowns.firstOrNull()
            ?: SeedData.initialCountdowns.first()
    }
    val countdownParts = remember(activeCountdown.targetMillis, nowMillis) {
        TimeUtils.calculateCountdown(activeCountdown.targetMillis, nowMillis)
    }
    val daysTogether = remember(nowMillis) {
        TimeUtils.calculateDaysTogether(SeedData.relationshipStartMillis(), nowMillis)
    }

    val totalNotesCount = loveNotes.size
    val unreadNotesCount = remember(loveNotes) { loveNotes.count { !it.hasBeenOpened } }

    var showCountdownEditor by remember { mutableStateOf(false) }
    var editingCountdown by remember { mutableStateOf<CountdownEntity?>(null) }
    var showAddNoteSheet by remember { mutableStateOf(false) }
    var showFavoritesModal by remember { mutableStateOf(false) }

    var isJarBursting by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(contentPadding),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 620.dp)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Header row with subtle Sync Status pill, fluttering purple butterflies & top-right Settings gear
            Box(modifier = Modifier.fillMaxWidth()) {
                SyncStatusPill(
                    syncStatus = syncStatus,
                    onClick = onOpenSettings,
                    modifier = Modifier.align(Alignment.CenterStart)
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                    modifier = Modifier.align(Alignment.Center)
                ) {
                    ButterflyMark(
                        modifier = Modifier.size(24.dp),
                        animated = true
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.displayLarge.copy(fontSize = 48.sp),
                        color = CrispWhiteText,
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .combinedClickable(
                                onClick = {},
                                onLongClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onLongPressTitle()
                                }
                            )
                            .padding(horizontal = 14.dp, vertical = 2.dp)
                            .testTag("home_us_title")
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    ButterflyMark(
                        modifier = Modifier.size(24.dp),
                        animated = true
                    )
                }

                Row(
                    modifier = Modifier.align(Alignment.CenterEnd),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onOpenChat,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("home_top_chat_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Forum,
                            contentDescription = "Open Private Chat",
                            tint = LavenderPinkHighlight
                        )
                    }
                    IconButton(
                        onClick = onOpenSettings,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .testTag("home_settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Settings,
                            contentDescription = "Settings, App Icon & Vault Backup",
                            tint = LavenderPinkHighlight
                        )
                    }
                }
            }

            Text(
                text = "Rick & Lizz",
                style = MaterialTheme.typography.titleSmall,
                color = ElectricLavender,
                letterSpacing = 1.6.sp
            )

            // Relationship Counter Pill Badge
            Surface(
                shape = RoundedCornerShape(50),
                color = RoyalAmethystSurface.copy(alpha = 0.94f),
                border = BorderStroke(1.dp, OrchidPrimary.copy(alpha = 0.45f)),
                tonalElevation = 4.dp,
                modifier = Modifier.testTag("relationship_counter_badge")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.Favorite,
                        contentDescription = null,
                        tint = LavenderPinkHighlight,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = stringResource(R.string.together_since_badge),
                        style = MaterialTheme.typography.labelLarge,
                        color = CrispWhiteText
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = RoyalVioletContainer
                    ) {
                        val dayLabel = when (daysTogether) {
                            0L -> "Day 1"
                            1L -> "1 day"
                            else -> "$daysTogether days"
                        }
                        Text(
                            text = dayLabel,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                            color = LavenderPinkHighlight,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            val quickAudioLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestPermission()
            ) { granted ->
                if (granted) onStartCall(false) else onOpenChat()
            }
            val quickVideoLauncher = rememberLauncherForActivityResult(
                contract = ActivityResultContracts.RequestMultiplePermissions()
            ) { results ->
                val micOk = results[Manifest.permission.RECORD_AUDIO] == true
                val camOk = results[Manifest.permission.CAMERA] == true
                if (micOk && camOk) onStartCall(true) else onOpenChat()
            }

            // Private Chat & Calling Quick-Launch Card (immediately visible above the fold)
            PrivateChatQuickCard(
                latestMessage = latestChatMessage,
                totalChatCount = totalChatCount,
                onOpenChat = onOpenChat,
                onStartAudioCall = {
                    val hasMic = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.RECORD_AUDIO
                    ) == PackageManager.PERMISSION_GRANTED
                    if (hasMic) onStartCall(false) else quickAudioLauncher.launch(Manifest.permission.RECORD_AUDIO)
                },
                onStartVideoCall = {
                    val hasMic = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.RECORD_AUDIO
                    ) == PackageManager.PERMISSION_GRANTED
                    val hasCam = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.CAMERA
                    ) == PackageManager.PERMISSION_GRANTED
                    if (hasMic && hasCam) {
                        onStartCall(true)
                    } else {
                        quickVideoLauncher.launch(
                            arrayOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.CAMERA)
                        )
                    }
                }
            )

            TruthOrDareQuickCard(onOpenTruthOrDare = onOpenTruthOrDare)

            // Flexible Multi-Countdown Card
            MultiCountdownCard(
                countdowns = countdowns,
                activeCountdown = activeCountdown,
                countdownParts = countdownParts,
                onSelectCountdown = onSelectCountdown,
                onEditActiveClick = {
                    editingCountdown = activeCountdown
                    showCountdownEditor = true
                },
                onAddCountdownClick = {
                    editingCountdown = null
                    showCountdownEditor = true
                }
            )

            // Written in the Stars Romantic Narrative Card
            WrittenInTheStarsCard()

            // Interactive 1,000-Note Non-Repeating Love Jar + Favorites + "+ Add Note"
            LoveJarSection(
                isBursting = isJarBursting,
                unreadNotesCount = unreadNotesCount,
                totalNotesCount = totalNotesCount,
                favoritesCount = favoriteLoveNotes.size,
                onTapJar = {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    scope.launch {
                        isJarBursting = true
                        delay(260L)
                        onDrawNote()
                        delay(200L)
                        isJarBursting = false
                    }
                },
                onAddNoteClick = { showAddNoteSheet = true },
                onOpenFavoritesClick = { showFavoritesModal = true }
            )

            Spacer(modifier = Modifier.height(14.dp))
        }
    }

    if (drawnNote != null) {
        LoveNoteModalDialog(
            note = drawnNote,
            unreadCount = unreadNotesCount,
            totalCount = totalNotesCount,
            onToggleFavorite = { onToggleFavoriteNote(drawnNote) },
            onDrawAnother = {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onDrawNote()
            },
            onDismiss = onDismissNote
        )
    }

    if (isJarEmptyDialogVisible) {
        AlertDialog(
            onDismissRequest = onDismissJarEmpty,
            containerColor = RoyalAmethystSurface,
            titleContentColor = CrispWhiteText,
            textContentColor = SoftLilacText,
            icon = {
                ButterflyMark(modifier = Modifier.size(34.dp), animated = true)
            },
            title = {
                Text(
                    text = "All $totalNotesCount Notes Opened!",
                    style = MaterialTheme.typography.headlineMedium,
                    textAlign = TextAlign.Center
                )
            },
            text = {
                Text(
                    text = "You've uncovered every single love note inside the jar! Would you like to reset the jar so you can draw through all $totalNotesCount notes again?",
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center
                )
            },
            confirmButton = {
                Button(
                    onClick = onResetLoveJar,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = OrchidPrimary,
                        contentColor = CrispWhiteText
                    ),
                    modifier = Modifier.testTag("reset_love_jar_button")
                ) {
                    Text("Reset Jar")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissJarEmpty) {
                    Text("Keep Saved", color = SoftLilacText)
                }
            }
        )
    }

    if (showFavoritesModal) {
        SavedFavoritesDialog(
            favorites = favoriteLoveNotes,
            onToggleFavorite = onToggleFavoriteNote,
            onDismiss = { showFavoritesModal = false }
        )
    }

    if (showAddNoteSheet) {
        AddLoveNoteSheet(
            onSaveNote = onAddLoveNote,
            onDismiss = { showAddNoteSheet = false }
        )
    }

    if (showCountdownEditor) {
        CountdownEditorDialog(
            existingCountdown = editingCountdown,
            canDelete = editingCountdown != null && countdowns.size > 1,
            onSave = { title, targetMillis ->
                val current = editingCountdown
                if (current == null) {
                    onAddCountdown(title, targetMillis)
                } else {
                    onUpdateCountdown(current.copy(title = title, targetMillis = targetMillis))
                }
                showCountdownEditor = false
            },
            onDelete = {
                editingCountdown?.let(onDeleteCountdown)
                showCountdownEditor = false
            },
            onDismiss = { showCountdownEditor = false }
        )
    }
}

@Composable
private fun PrivateChatQuickCard(
    latestMessage: ChatMessageEntity?,
    totalChatCount: Int,
    onOpenChat: () -> Unit,
    onStartAudioCall: () -> Unit,
    onStartVideoCall: () -> Unit
) {
    Surface(
        onClick = onOpenChat,
        shape = RoundedCornerShape(22.dp),
        color = RoyalAmethystSurface.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, OrchidPrimary.copy(alpha = 0.55f)),
        tonalElevation = 6.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_private_chat_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = RoyalVioletContainer,
                border = BorderStroke(1.dp, LavenderPinkHighlight.copy(alpha = 0.65f)),
                modifier = Modifier.size(46.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.Forum,
                        contentDescription = "Private Chat",
                        tint = LavenderPinkHighlight
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = "Private DMs • Text & Call",
                    style = MaterialTheme.typography.titleMedium,
                    color = CrispWhiteText,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val previewLine = when {
                    latestMessage == null -> "Texts, photos, voice notes & custom themes ($totalChatCount)"
                    latestMessage.mediaType == "image" -> "${latestMessage.sender} sent a photo"
                    latestMessage.mediaType == "audio" -> "${latestMessage.sender} sent a voice note"
                    else -> "${latestMessage.sender}: ${latestMessage.text}"
                }
                Text(
                    text = previewLine,
                    style = MaterialTheme.typography.bodySmall,
                    color = SoftLilacText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Tap to open chat & themes →",
                    style = MaterialTheme.typography.labelSmall,
                    color = LavenderPinkHighlight
                )
            }

            IconButton(
                onClick = onStartAudioCall,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(RoyalVioletContainer.copy(alpha = 0.85f))
                    .testTag("home_quick_audio_call_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Call,
                    contentDescription = "Voice call",
                    tint = CrispWhiteText
                )
            }

            IconButton(
                onClick = onStartVideoCall,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(OrchidPrimary.copy(alpha = 0.9f))
                    .testTag("home_quick_video_call_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Videocam,
                    contentDescription = "Video call",
                    tint = CrispWhiteText
                )
            }
        }
    }
}

@Composable
private fun TruthOrDareQuickCard(
    onOpenTruthOrDare: () -> Unit
) {
    Surface(
        onClick = onOpenTruthOrDare,
        shape = RoundedCornerShape(20.dp),
        color = RoyalAmethystSurface.copy(alpha = 0.9f),
        border = BorderStroke(1.dp, OrchidPrimary.copy(alpha = 0.48f)),
        tonalElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_truth_or_dare_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = RoyalVioletContainer,
                border = BorderStroke(1.dp, LavenderPinkHighlight.copy(alpha = 0.6f)),
                modifier = Modifier.size(42.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.Casino,
                        contentDescription = "Truth or Dare",
                        tint = LavenderPinkHighlight
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Truth or Dare • Couple Game",
                    style = MaterialTheme.typography.titleSmall,
                    color = CrispWhiteText,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Pick live cards or add custom truths & dares →",
                    style = MaterialTheme.typography.bodySmall,
                    color = SoftLilacText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun SyncStatusPill(
    syncStatus: SyncStatusUi,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dotColor = when (syncStatus.kind) {
        SyncStatusKind.SYNCED -> SoftSuccess
        SyncStatusKind.SYNCING -> LavenderPinkHighlight
        SyncStatusKind.OFFLINE -> SoftLilacText.copy(alpha = 0.7f)
        SyncStatusKind.NOTICE -> ErrorBlush
    }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = RoyalAmethystSurface.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, RoyalOutline.copy(alpha = 0.85f)),
        modifier = modifier.testTag("home_sync_status_badge")
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
            Text(
                text = syncStatus.label,
                style = MaterialTheme.typography.labelSmall,
                color = if (syncStatus.kind == SyncStatusKind.SYNCED) CrispWhiteText else SoftLilacText
            )
        }
    }
}

@Composable
private fun MultiCountdownCard(
    countdowns: List<CountdownEntity>,
    activeCountdown: CountdownEntity,
    countdownParts: CountdownParts,
    onSelectCountdown: (Int) -> Unit,
    onEditActiveClick: () -> Unit,
    onAddCountdownClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = RoyalAmethystSurface,
        border = BorderStroke(
            width = 1.3.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    OrchidPrimary.copy(alpha = 0.85f),
                    LavenderPinkHighlight.copy(alpha = 0.65f),
                    ElectricLavender.copy(alpha = 0.55f)
                )
            )
        ),
        tonalElevation = 8.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("reunion_countdown_card")
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(id = R.drawable.img_reunion_banner),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = 0.45f,
                modifier = Modifier.matchParentSize()
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                RoyalVelvetBackground.copy(alpha = 0.50f),
                                RoyalAmethystSurface.copy(alpha = 0.84f)
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.FlightLand,
                            contentDescription = null,
                            tint = LavenderPinkHighlight,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "COUNTDOWN",
                            style = MaterialTheme.typography.labelMedium,
                            color = ElectricLavender,
                            letterSpacing = 1.4.sp
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onAddCountdownClick,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(38.dp)
                                .testTag("home_add_countdown_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = "Add new custom countdown",
                                tint = LavenderPinkHighlight,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = onEditActiveClick,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(38.dp)
                                .testTag("home_reunion_edit_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Edit,
                                contentDescription = "Edit active countdown",
                                tint = LavenderPinkHighlight.copy(alpha = 0.9f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // Switcher pills between custom countdowns
                if (countdowns.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        countdowns.forEach { cd ->
                            val selected = cd.id == activeCountdown.id
                            FilterChip(
                                selected = selected,
                                onClick = { onSelectCountdown(cd.id) },
                                label = {
                                    Text(
                                        text = cd.title,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = RoyalVioletContainer,
                                    selectedLabelColor = LavenderPinkHighlight,
                                    containerColor = RoyalVelvetBackground.copy(alpha = 0.7f),
                                    labelColor = SoftLilacText
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = RoyalOutline,
                                    selectedBorderColor = ElectricLavender
                                ),
                                modifier = Modifier.testTag("countdown_chip_${cd.id}")
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = activeCountdown.title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = CrispWhiteText,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = TimeUtils.formatDateTime(activeCountdown.targetMillis),
                    style = MaterialTheme.typography.bodySmall,
                    color = SoftLilacText
                )

                Spacer(modifier = Modifier.height(16.dp))

                if (countdownParts.isReached) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = RoyalVioletContainer.copy(alpha = 0.88f),
                        border = BorderStroke(1.dp, LavenderPinkHighlight.copy(alpha = 0.55f))
                    ) {
                        Text(
                            text = "The wait is over — celebrate together! 💜✨",
                            style = MaterialTheme.typography.titleMedium,
                            color = CrispWhiteText,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)
                        )
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CountdownUnitTile(
                            value = countdownParts.days,
                            label = "DAYS",
                            modifier = Modifier.weight(1f)
                        )
                        CountdownUnitTile(
                            value = countdownParts.hours,
                            label = "HRS",
                            modifier = Modifier.weight(1f)
                        )
                        CountdownUnitTile(
                            value = countdownParts.minutes,
                            label = "MIN",
                            modifier = Modifier.weight(1f)
                        )
                        CountdownUnitTile(
                            value = countdownParts.seconds,
                            label = "SEC",
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CountdownUnitTile(
    value: Long,
    label: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = RoyalVelvetBackground.copy(alpha = 0.78f),
        border = BorderStroke(1.dp, OrchidPrimary.copy(alpha = 0.48f)),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 14.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = String.format(Locale.US, "%02d", value),
                style = MaterialTheme.typography.headlineMedium.copy(
                    fontFamily = MaterialTheme.typography.titleMedium.fontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 26.sp
                ),
                color = CrispWhiteText
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = LavenderPinkHighlight,
                letterSpacing = 1.sp
            )
        }
    }
}

@Composable
private fun WrittenInTheStarsCard() {
    Surface(
        shape = RoundedCornerShape(26.dp),
        color = RoyalAmethystSurface.copy(alpha = 0.86f),
        border = BorderStroke(
            width = 1.1.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    ElectricLavender.copy(alpha = 0.55f),
                    RoyalOutline,
                    LavenderPinkHighlight.copy(alpha = 0.45f)
                )
            )
        ),
        tonalElevation = 6.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("written_in_stars_card")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = "Written in the Stars: Rick & Lizz",
                style = MaterialTheme.typography.headlineMedium,
                color = CrispWhiteText,
                textAlign = TextAlign.Center
            )

            ButterflyDivider()

            Text(
                text = "It began so simply—light small talk and quick hellos at the computer hub, where neither of us knew a quiet spark was already rewriting our year. By December 1, 2026, at 18 and 19, we chose each other wholeheartedly and turned a gentle connection into our favorite chapter.\n\nEven while I'm away at my auntie's place, every mile only proves how real this bond is. We're bridging the distance with patience, late-night smiles, and a future we're building side by side—one butterfly, one memory, and one heartbeat at a time.",
                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                color = SoftLilacText,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
private fun LoveJarSection(
    isBursting: Boolean,
    unreadNotesCount: Int,
    totalNotesCount: Int,
    favoritesCount: Int,
    onTapJar: () -> Unit,
    onAddNoteClick: () -> Unit,
    onOpenFavoritesClick: () -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "jar_idle")
    val idleScale by infiniteTransition.animateFloat(
        initialValue = 0.985f,
        targetValue = 1.025f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "jar_idle_scale"
    )
    val tapScale by animateFloatAsState(
        targetValue = if (isBursting) 1.12f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "jar_tap_scale"
    )

    val sparkleProgress = remember { Animatable(0f) }
    LaunchedEffect(isBursting) {
        if (isBursting) {
            sparkleProgress.snapTo(0f)
            sparkleProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing)
            )
        }
    }

    Surface(
        shape = RoundedCornerShape(28.dp),
        color = RoyalAmethystSurface.copy(alpha = 0.78f),
        border = BorderStroke(1.dp, RoyalOutline.copy(alpha = 0.85f)),
        tonalElevation = 4.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 20.dp)
        ) {
            Text(
                text = stringResource(R.string.love_jar_title),
                style = MaterialTheme.typography.headlineMedium,
                color = CrispWhiteText
            )
            Spacer(modifier = Modifier.height(6.dp))
            ButterflyDivider(modifier = Modifier.padding(horizontal = 24.dp))
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "$unreadNotesCount of $totalNotesCount unread notes waiting inside",
                style = MaterialTheme.typography.bodySmall,
                color = SoftLilacText
            )

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(188.dp)
                ) {
                    if (isBursting || sparkleProgress.value in 0.01f..0.99f) {
                        val p = sparkleProgress.value
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val center = Offset(size.width / 2f, size.height / 2f)
                            val maxRadius = size.minDimension * 0.48f
                            for (i in 0 until 12) {
                                val angle = (i * 30.0) * (Math.PI / 180.0)
                                val r = maxRadius * (0.45f + 0.55f * p)
                                val pos = Offset(
                                    x = center.x + (cos(angle) * r).toFloat(),
                                    y = center.y + (sin(angle) * r).toFloat()
                                )
                                drawCircle(
                                    color = LavenderPinkHighlight.copy(alpha = (1f - p).coerceIn(0f, 1f)),
                                    radius = (5.dp.toPx()) * (1f - p * 0.5f),
                                    center = pos
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(182.dp)
                            .scale(idleScale * tapScale)
                            .background(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        OrchidPrimary.copy(alpha = 0.42f),
                                        LavenderPinkHighlight.copy(alpha = 0.18f),
                                        Color.Transparent
                                    )
                                ),
                                shape = CircleShape
                            )
                    )

                    Surface(
                        onClick = onTapJar,
                        shape = CircleShape,
                        color = RoyalVelvetBackground,
                        border = BorderStroke(
                            width = 1.6.dp,
                            brush = Brush.linearGradient(
                                colors = listOf(LavenderPinkHighlight, OrchidPrimary)
                            )
                        ),
                        tonalElevation = 10.dp,
                        modifier = Modifier
                            .size(156.dp)
                            .scale(idleScale * tapScale)
                            .minimumInteractiveComponentSize()
                            .testTag("love_jar_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Image(
                                painter = painterResource(id = R.drawable.img_love_jar),
                                contentDescription = "Glowing Love Jar — tap to draw an unread note",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                            )
                            Surface(
                                shape = CircleShape,
                                color = RoyalVelvetBackground.copy(alpha = 0.84f),
                                border = BorderStroke(1.dp, ElectricLavender.copy(alpha = 0.65f)),
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AutoAwesome,
                                        contentDescription = null,
                                        tint = LavenderPinkHighlight,
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = "Tap to Draw",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CrispWhiteText
                                    )
                                }
                            }
                        }
                    }
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(
                        onClick = onAddNoteClick,
                        shape = RoundedCornerShape(22.dp),
                        color = RoyalAmethystSurfaceHigh,
                        border = BorderStroke(
                            width = 1.2.dp,
                            brush = Brush.verticalGradient(
                                colors = listOf(LavenderPinkHighlight.copy(alpha = 0.7f), OrchidPrimary.copy(alpha = 0.5f))
                            )
                        ),
                        tonalElevation = 6.dp,
                        modifier = Modifier
                            .widthIn(min = 122.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("home_add_note_button")
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = OrchidPrimary,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Add,
                                        contentDescription = "Add new Love Jar note",
                                        tint = CrispWhiteText,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "+ Add Note",
                                style = MaterialTheme.typography.labelLarge,
                                color = CrispWhiteText
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onOpenFavoritesClick,
                        border = BorderStroke(1.dp, ElectricLavender.copy(alpha = 0.55f)),
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier
                            .widthIn(min = 122.dp)
                            .testTag("love_jar_favorites_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Bookmark,
                            contentDescription = null,
                            tint = LavenderPinkHighlight,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Saved ($favoritesCount)",
                            style = MaterialTheme.typography.labelMedium,
                            color = CrispWhiteText
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LoveNoteModalDialog(
    note: LoveNoteEntity,
    unreadCount: Int,
    totalCount: Int,
    onToggleFavorite: () -> Unit,
    onDrawAnother: () -> Unit,
    onDismiss: () -> Unit
) {
    val clipboardManager = LocalClipboardManager.current
    var copied by remember(note.id) { mutableStateOf(false) }

    LaunchedEffect(copied) {
        if (copied) {
            delay(1800L)
            copied = false
        }
    }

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
            tonalElevation = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .widthIn(max = 460.dp)
                .testTag("love_note_modal")
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        ButterflyMark(modifier = Modifier.size(20.dp), animated = true)
                        Column {
                            Text(
                                text = "For My 19-Year-Old Queen",
                                style = MaterialTheme.typography.labelLarge,
                                color = ElectricLavender
                            )
                            Text(
                                text = "Note #${note.noteNumber} of $totalCount • $unreadCount unread left",
                                style = MaterialTheme.typography.labelSmall,
                                color = SoftLilacText
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onToggleFavorite,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(38.dp)
                                .testTag("favorite_note_toggle")
                        ) {
                            Icon(
                                imageVector = if (note.isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                contentDescription = if (note.isFavorite) "Remove from Saved Favorites" else "Save to Favorites",
                                tint = if (note.isFavorite) LavenderPinkHighlight else SoftLilacText
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(38.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Close note",
                                tint = SoftLilacText
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                AnimatedContent(
                    targetState = note,
                    transitionSpec = {
                        (fadeIn(tween(240)) + scaleIn(initialScale = 0.94f)) togetherWith fadeOut(tween(140))
                    },
                    label = "love_note_transition"
                ) { activeNote ->
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = RoyalAmethystSurfaceHigh.copy(alpha = 0.8f),
                        border = BorderStroke(1.dp, RoyalOutline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = activeNote.text,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontSize = 17.sp,
                                lineHeight = 26.sp
                            ),
                            color = CrispWhiteText,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 22.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            clipboardManager.setText(AnnotatedString(note.text))
                            copied = true
                        },
                        border = BorderStroke(
                            1.dp,
                            if (copied) SoftSuccess else ElectricLavender.copy(alpha = 0.6f)
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("copy_note_button")
                    ) {
                        Icon(
                            imageVector = if (copied) Icons.Filled.Check else Icons.Filled.ContentCopy,
                            contentDescription = "Copy note text",
                            tint = if (copied) SoftSuccess else LavenderPinkHighlight,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (copied) "Copied!" else stringResource(R.string.copy_note),
                            color = if (copied) SoftSuccess else LavenderPinkHighlight
                        )
                    }

                    Button(
                        onClick = onDrawAnother,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = OrchidPrimary,
                            contentColor = CrispWhiteText
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier
                            .weight(1.3f)
                            .height(48.dp)
                            .testTag("draw_another_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(stringResource(R.string.draw_another))
                    }
                }
            }
        }
    }
}

@Composable
private fun SavedFavoritesDialog(
    favorites: List<LoveNoteEntity>,
    onToggleFavorite: (LoveNoteEntity) -> Unit,
    onDismiss: () -> Unit
) {
    val clipboardManager = LocalClipboardManager.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = RoyalAmethystSurface,
            border = BorderStroke(1.2.dp, ElectricLavender.copy(alpha = 0.6f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 24.dp)
                .widthIn(max = 520.dp)
                .heightIn(max = 600.dp)
                .testTag("saved_favorites_modal")
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Bookmark,
                            contentDescription = null,
                            tint = LavenderPinkHighlight
                        )
                        Text(
                            text = "Saved Favorites (${favorites.size})",
                            style = MaterialTheme.typography.headlineMedium,
                            color = CrispWhiteText
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close favorites", tint = SoftLilacText)
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                if (favorites.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 36.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.BookmarkBorder,
                            contentDescription = null,
                            tint = SoftLilacText.copy(alpha = 0.7f),
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = "No favorite notes saved yet.\nTap the heart icon on any drawn Love Jar note to keep it here!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = SoftLilacText,
                            textAlign = TextAlign.Center
                        )
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(favorites, key = { it.id }) { fav ->
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = RoyalAmethystSurfaceHigh,
                                border = BorderStroke(1.dp, RoyalOutline)
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Note #${fav.noteNumber}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = LavenderPinkHighlight
                                        )
                                        Row {
                                            IconButton(
                                                onClick = { clipboardManager.setText(AnnotatedString(fav.text)) },
                                                modifier = Modifier.size(34.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.ContentCopy,
                                                    contentDescription = "Copy favorite note",
                                                    tint = ElectricLavender,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                            IconButton(
                                                onClick = { onToggleFavorite(fav) },
                                                modifier = Modifier.size(34.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Favorite,
                                                    contentDescription = "Remove from favorites",
                                                    tint = LavenderPinkHighlight,
                                                    modifier = Modifier.size(17.dp)
                                                )
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = fav.text,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = CrispWhiteText
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun CountdownEditorDialog(
    existingCountdown: CountdownEntity?,
    canDelete: Boolean,
    onSave: (title: String, targetMillis: Long) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember(existingCountdown) {
        mutableStateOf(existingCountdown?.title ?: "")
    }
    var targetMillis by remember(existingCountdown) {
        mutableStateOf(
            existingCountdown?.targetMillis ?: Calendar.getInstance().apply {
                add(Calendar.DAY_OF_YEAR, 14)
            }.timeInMillis
        )
    }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = RoyalAmethystSurface,
        titleContentColor = CrispWhiteText,
        textContentColor = SoftLilacText,
        title = {
            Text(
                text = if (existingCountdown == null) "New Countdown" else "Edit Countdown",
                style = MaterialTheme.typography.headlineMedium
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Countdown title") },
                    placeholder = { Text("e.g., Next Date Night") },
                    singleLine = true,
                    colors = royalTextFieldColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = RoyalAmethystSurfaceHigh,
                    border = BorderStroke(1.dp, RoyalOutline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = TimeUtils.formatDateTime(targetMillis),
                        style = MaterialTheme.typography.bodyMedium,
                        color = CrispWhiteText,
                        modifier = Modifier.padding(12.dp)
                    )
                }

                OutlinedButton(
                    onClick = { showDatePicker = true },
                    border = BorderStroke(1.dp, ElectricLavender.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Filled.CalendarMonth,
                        contentDescription = null,
                        tint = LavenderPinkHighlight,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Change Target Date & Time", color = LavenderPinkHighlight)
                }

                if (canDelete) {
                    TextButton(
                        onClick = onDelete,
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = null,
                            tint = ErrorBlush,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Delete Countdown", color = ErrorBlush)
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(title.ifBlank { "Special Countdown" }, targetMillis) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = OrchidPrimary,
                    contentColor = CrispWhiteText
                )
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = SoftLilacText)
            }
        }
    )

    if (showDatePicker) {
        val datePickerState = rememberDatePickerState(initialSelectedDateMillis = targetMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(
                    onClick = {
                        datePickerState.selectedDateMillis?.let { utcMillis ->
                            val utcCal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
                                timeInMillis = utcMillis
                            }
                            val localCal = Calendar.getInstance().apply {
                                timeInMillis = targetMillis
                                set(Calendar.YEAR, utcCal.get(Calendar.YEAR))
                                set(Calendar.MONTH, utcCal.get(Calendar.MONTH))
                                set(Calendar.DAY_OF_MONTH, utcCal.get(Calendar.DAY_OF_MONTH))
                            }
                            targetMillis = localCal.timeInMillis
                        }
                        showDatePicker = false
                        showTimePicker = true
                    }
                ) {
                    Text("Next: Time", color = LavenderPinkHighlight)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel", color = SoftLilacText)
                }
            }
        ) {
            DatePicker(state = datePickerState)
        }
    }

    if (showTimePicker) {
        val cal = remember(targetMillis) {
            Calendar.getInstance().apply { timeInMillis = targetMillis }
        }
        val timePickerState = rememberTimePickerState(
            initialHour = cal.get(Calendar.HOUR_OF_DAY),
            initialMinute = cal.get(Calendar.MINUTE),
            is24Hour = false
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            containerColor = RoyalAmethystSurface,
            title = { Text("Target Time", color = CrispWhiteText) },
            text = { TimePicker(state = timePickerState) },
            confirmButton = {
                TextButton(
                    onClick = {
                        val updated = Calendar.getInstance().apply {
                            timeInMillis = targetMillis
                            set(Calendar.HOUR_OF_DAY, timePickerState.hour)
                            set(Calendar.MINUTE, timePickerState.minute)
                            set(Calendar.SECOND, 0)
                            set(Calendar.MILLISECOND, 0)
                        }
                        targetMillis = updated.timeInMillis
                        showTimePicker = false
                    }
                ) {
                    Text("Set", color = LavenderPinkHighlight)
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text("Cancel", color = SoftLilacText)
                }
            }
        )
    }
}
