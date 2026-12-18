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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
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
import com.example.ui.components.CatEmblem
import com.example.ui.components.ThemeSwitcherPill
import com.example.ui.components.royalTextFieldColors
import com.example.ui.theme.ErrorBlush
import com.example.ui.theme.LocalUsAppTheme
import com.example.ui.theme.SoftSuccess
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.Locale
import java.util.TimeZone
import kotlin.math.cos
import kotlin.math.sin

private val DailyPoems = listOf(
    "Even across every mile and quiet night,\nYour voice is the warmth that makes dark skies bright.\nNo distance dims what our hearts already know—\nWith every beat, it's only you I choose and glow.",
    "Like a butterfly resting softly on twilight air,\nEvery thought of you lingers gentle and rare.\nDecember first wrote our names in violet light,\nAnd every tomorrow feels safer in your sight.",
    "When the world grows loud and the hours feel long,\nRemember my heart beats to your quiet song.\nUntil my arms hold you close again,\nYou are my favorite now and always then."
)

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
    onOpenThemePicker: () -> Unit = {},
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    val appTheme = LocalUsAppTheme.current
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
    var isPoemLiked by remember { mutableStateOf(true) }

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
                .padding(horizontal = 16.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header row: Sync Status, "Us" title, Chat & Settings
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
                    CatEmblem(
                        modifier = Modifier.size(20.dp),
                        coatColor = appTheme.secondary,
                        highlightColor = appTheme.highlight
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.displayLarge.copy(fontSize = 36.sp),
                        color = appTheme.textPrimary,
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .combinedClickable(
                                onClick = {},
                                onLongClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onLongPressTitle()
                                }
                            )
                            .padding(horizontal = 10.dp, vertical = 0.dp)
                            .testTag("home_us_title")
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    ButterflyMark(
                        modifier = Modifier.size(20.dp),
                        animated = true,
                        wingColor = appTheme.primary,
                        highlightColor = appTheme.highlight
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
                            tint = appTheme.highlight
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
                            tint = appTheme.highlight
                        )
                    }
                }
            }

            // 1. "Our Love Jar" Centerpiece Card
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

            // 2. "Poem of the Day" Card ("For Lizz" styling)
            PoemOfTheDayCard(
                nowMillis = nowMillis,
                isLiked = isPoemLiked,
                onToggleLike = { isPoemLiked = !isPoemLiked }
            )

            // 3. Side-by-Side "Countdowns" Cards (Next Anniversary & Next Reunion)
            SideBySideCountdownsRow(
                countdowns = countdowns,
                nowMillis = nowMillis,
                onSelectAndEdit = { countdown ->
                    onSelectCountdown(countdown.id)
                    editingCountdown = countdown
                    showCountdownEditor = true
                }
            )

            // 4. "Our Days Together" Tracker Card
            DaysTogetherTrackerCard(daysTogether = daysTogether)

            // 5. Private DMs & Couple Play Quick Cards (kept crisp above the fold / scroll)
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

            // Full Active Reunion Countdown Detail Card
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

            // Theme Switcher Pill
            ThemeSwitcherPill(
                activeTheme = appTheme,
                onClick = onOpenThemePicker
            )

            Spacer(modifier = Modifier.height(10.dp))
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
            containerColor = appTheme.surface,
            titleContentColor = appTheme.textPrimary,
            textContentColor = appTheme.textSecondary,
            icon = {
                ButterflyMark(
                    modifier = Modifier.size(34.dp),
                    animated = true,
                    wingColor = appTheme.primary,
                    highlightColor = appTheme.highlight
                )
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
                        containerColor = appTheme.primary,
                        contentColor = appTheme.textPrimary
                    ),
                    modifier = Modifier.testTag("reset_love_jar_button")
                ) {
                    Text("Reset Jar")
                }
            },
            dismissButton = {
                TextButton(onClick = onDismissJarEmpty) {
                    Text("Keep Saved", color = appTheme.textSecondary)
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
private fun PoemOfTheDayCard(
    nowMillis: Long,
    isLiked: Boolean,
    onToggleLike: () -> Unit
) {
    val appTheme = LocalUsAppTheme.current
    val dayIndex = remember(nowMillis / 86_400_000L) {
        ((nowMillis / 86_400_000L) % DailyPoems.size).toInt().coerceAtLeast(0)
    }
    val dateText = remember(nowMillis / 86_400_000L) {
        TimeUtils.formatDateOnly(nowMillis)
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = appTheme.surface,
        border = BorderStroke(
            width = 1.dp,
            brush = Brush.linearGradient(
                listOf(appTheme.glowBorder.copy(alpha = 0.6f), appTheme.outline)
            )
        ),
        tonalElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_poem_of_the_day_card")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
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
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = appTheme.container
                    ) {
                        Text(
                            text = "Poem of the Day",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = appTheme.highlight,
                            letterSpacing = 0.6.sp,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Text(
                        text = "For Lizz",
                        style = MaterialTheme.typography.labelLarge,
                        color = appTheme.secondary
                    )
                }

                IconButton(
                    onClick = onToggleLike,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("home_poem_heart_button")
                ) {
                    Icon(
                        imageVector = if (isLiked) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = if (isLiked) "Unlike poem" else "Like poem",
                        tint = if (isLiked) appTheme.highlight else appTheme.textSecondary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Text(
                text = DailyPoems[dayIndex],
                style = MaterialTheme.typography.bodySmall.copy(
                    fontStyle = FontStyle.Italic,
                    lineHeight = 18.sp
                ),
                color = appTheme.textPrimary,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "— Rick",
                    style = MaterialTheme.typography.labelMedium,
                    color = appTheme.highlight
                )
                Text(
                    text = dateText,
                    style = MaterialTheme.typography.labelSmall,
                    color = appTheme.textSecondary
                )
            }
        }
    }
}

@Composable
private fun SideBySideCountdownsRow(
    countdowns: List<CountdownEntity>,
    nowMillis: Long,
    onSelectAndEdit: (CountdownEntity) -> Unit
) {
    val appTheme = LocalUsAppTheme.current
    val anniversaryCountdown = countdowns.firstOrNull {
        it.title.contains("Anniversary", ignoreCase = true)
    } ?: countdowns.getOrNull(1) ?: countdowns.firstOrNull() ?: SeedData.initialCountdowns.last()

    val reunionCountdown = countdowns.firstOrNull {
        it.title.contains("Reunion", ignoreCase = true) ||
            it.title.contains("Arms", ignoreCase = true) ||
            it.id != anniversaryCountdown.id
    } ?: countdowns.firstOrNull() ?: SeedData.initialCountdowns.first()

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        listOf(
            "Next Anniversary" to anniversaryCountdown,
            "Next Reunion" to reunionCountdown
        ).forEach { (heading, item) ->
            val parts = TimeUtils.calculateCountdown(item.targetMillis, nowMillis)
            Surface(
                onClick = { onSelectAndEdit(item) },
                shape = RoundedCornerShape(22.dp),
                color = appTheme.surface,
                border = BorderStroke(1.dp, appTheme.outline),
                tonalElevation = 4.dp,
                modifier = Modifier
                    .weight(1f)
                    .testTag("home_countdown_mini_${heading.lowercase().replace(" ", "_")}")
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = heading,
                        style = MaterialTheme.typography.labelMedium,
                        color = appTheme.highlight,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (parts.isReached) "Today" else "${parts.days}d ${parts.hours}h",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        color = appTheme.textPrimary,
                        maxLines = 1
                    )
                    Text(
                        text = item.title,
                        style = MaterialTheme.typography.labelSmall,
                        color = appTheme.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun DaysTogetherTrackerCard(daysTogether: Long) {
    val appTheme = LocalUsAppTheme.current
    val dayLabel = when (daysTogether) {
        0L -> "Day 1"
        1L -> "1 day"
        else -> "$daysTogether days"
    }
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = appTheme.surface,
        border = BorderStroke(1.dp, appTheme.glowBorder.copy(alpha = 0.45f)),
        tonalElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("relationship_counter_badge")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Filled.Favorite,
                    contentDescription = null,
                    tint = appTheme.highlight,
                    modifier = Modifier.size(18.dp)
                )
                Column {
                    Text(
                        text = "Our Days Together",
                        style = MaterialTheme.typography.titleSmall,
                        color = appTheme.textPrimary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = stringResource(R.string.together_since_badge),
                        style = MaterialTheme.typography.bodySmall,
                        color = appTheme.textSecondary
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(50),
                color = appTheme.container,
                border = BorderStroke(1.dp, appTheme.glowBorder.copy(alpha = 0.6f))
            ) {
                Text(
                    text = dayLabel,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = appTheme.highlight,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                )
            }
        }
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
    val appTheme = LocalUsAppTheme.current
    Surface(
        onClick = onOpenChat,
        shape = RoundedCornerShape(22.dp),
        color = appTheme.surface,
        border = BorderStroke(1.dp, appTheme.glowBorder.copy(alpha = 0.5f)),
        tonalElevation = 6.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_private_chat_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = appTheme.container,
                border = BorderStroke(1.dp, appTheme.highlight.copy(alpha = 0.6f)),
                modifier = Modifier.size(42.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.Forum,
                        contentDescription = "Private Chat",
                        tint = appTheme.highlight,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Private DMs • Text & Call",
                    style = MaterialTheme.typography.titleSmall,
                    color = appTheme.textPrimary,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val previewLine = when {
                    latestMessage == null -> "Texts, photos, voice notes & custom themes ($totalChatCount)"
                    latestMessage.mediaType == "image" -> "${latestMessage.sender} sent a photo"
                    latestMessage.mediaType == "audio" -> "${latestMessage.sender} sent a voice note"
                    latestMessage.mediaType == "video" -> "${latestMessage.sender} sent a video"
                    else -> "${latestMessage.sender}: ${latestMessage.text}"
                }
                Text(
                    text = previewLine,
                    style = MaterialTheme.typography.bodySmall,
                    color = appTheme.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            IconButton(
                onClick = onStartAudioCall,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(appTheme.container)
                    .testTag("home_quick_audio_call_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Call,
                    contentDescription = "Voice call",
                    tint = appTheme.textPrimary
                )
            }

            IconButton(
                onClick = onStartVideoCall,
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(appTheme.primary)
                    .testTag("home_quick_video_call_button")
            ) {
                Icon(
                    imageVector = Icons.Filled.Videocam,
                    contentDescription = "Video call",
                    tint = appTheme.textPrimary
                )
            }
        }
    }
}

@Composable
private fun TruthOrDareQuickCard(
    onOpenTruthOrDare: () -> Unit
) {
    val appTheme = LocalUsAppTheme.current
    Surface(
        onClick = onOpenTruthOrDare,
        shape = RoundedCornerShape(20.dp),
        color = appTheme.surface,
        border = BorderStroke(1.dp, appTheme.outline),
        tonalElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_truth_or_dare_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = appTheme.container,
                border = BorderStroke(1.dp, appTheme.highlight.copy(alpha = 0.55f)),
                modifier = Modifier.size(42.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.Casino,
                        contentDescription = "Truth or Dare",
                        tint = appTheme.highlight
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
                    color = appTheme.textPrimary,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Pick live cards or add custom truths & dares",
                    style = MaterialTheme.typography.bodySmall,
                    color = appTheme.textSecondary,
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
    val appTheme = LocalUsAppTheme.current
    val dotColor = when (syncStatus.kind) {
        SyncStatusKind.SYNCED -> SoftSuccess
        SyncStatusKind.SYNCING -> appTheme.highlight
        SyncStatusKind.OFFLINE -> appTheme.textSecondary.copy(alpha = 0.7f)
        SyncStatusKind.NOTICE -> ErrorBlush
    }
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(50),
        color = appTheme.surface.copy(alpha = 0.92f),
        border = BorderStroke(1.dp, appTheme.outline),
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
                color = if (syncStatus.kind == SyncStatusKind.SYNCED) appTheme.textPrimary else appTheme.textSecondary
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
    val appTheme = LocalUsAppTheme.current
    Surface(
        shape = RoundedCornerShape(28.dp),
        color = appTheme.surface,
        border = BorderStroke(
            width = 1.2.dp,
            brush = Brush.linearGradient(
                colors = listOf(
                    appTheme.glowBorder.copy(alpha = 0.75f),
                    appTheme.highlight.copy(alpha = 0.55f),
                    appTheme.outline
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
                alpha = 0.28f,
                modifier = Modifier.matchParentSize()
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                appTheme.background.copy(alpha = 0.55f),
                                appTheme.surface.copy(alpha = 0.90f)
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
                            tint = appTheme.highlight,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "COUNTDOWN",
                            style = MaterialTheme.typography.labelMedium,
                            color = appTheme.secondary,
                            letterSpacing = 1.4.sp
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onAddCountdownClick,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("home_add_countdown_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = "Add new custom countdown",
                                tint = appTheme.highlight,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        IconButton(
                            onClick = onEditActiveClick,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("home_reunion_edit_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Edit,
                                contentDescription = "Edit active countdown",
                                tint = appTheme.highlight.copy(alpha = 0.9f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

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
                                    selectedContainerColor = appTheme.container,
                                    selectedLabelColor = appTheme.highlight,
                                    containerColor = appTheme.background.copy(alpha = 0.8f),
                                    labelColor = appTheme.textSecondary
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = selected,
                                    borderColor = appTheme.outline,
                                    selectedBorderColor = appTheme.glowBorder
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
                    color = appTheme.textPrimary,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = TimeUtils.formatDateTime(activeCountdown.targetMillis),
                    style = MaterialTheme.typography.bodySmall,
                    color = appTheme.textSecondary
                )

                Spacer(modifier = Modifier.height(16.dp))

                if (countdownParts.isReached) {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = appTheme.container.copy(alpha = 0.88f),
                        border = BorderStroke(1.dp, appTheme.highlight.copy(alpha = 0.55f))
                    ) {
                        Text(
                            text = "The wait is over — celebrate together!",
                            style = MaterialTheme.typography.titleMedium,
                            color = appTheme.textPrimary,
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
    val appTheme = LocalUsAppTheme.current
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = appTheme.background.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, appTheme.outline),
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
                color = appTheme.textPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = appTheme.highlight,
                letterSpacing = 1.sp
            )
        }
    }
}

@Composable
private fun WrittenInTheStarsCard() {
    val appTheme = LocalUsAppTheme.current
    Surface(
        shape = RoundedCornerShape(26.dp),
        color = appTheme.surface.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, appTheme.outline),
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
                color = appTheme.textPrimary,
                textAlign = TextAlign.Center
            )

            ButterflyDivider()

            Text(
                text = "It began so simply—light small talk and quick hellos at the computer hub, where neither of us knew a quiet spark was already rewriting our year. By December 1, 2026, at 18 and 19, we chose each other wholeheartedly and turned a gentle connection into our favorite chapter.\n\nEven while I'm away at my auntie's place, every mile only proves how real this bond is. We're bridging the distance with patience, late-night smiles, and a future we're building side by side—one butterfly, one memory, and one heartbeat at a time.",
                style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                color = appTheme.textSecondary,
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
    val appTheme = LocalUsAppTheme.current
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
        color = appTheme.surface,
        border = BorderStroke(
            width = 1.2.dp,
            brush = Brush.linearGradient(
                listOf(appTheme.glowBorder.copy(alpha = 0.72f), appTheme.highlight.copy(alpha = 0.45f))
            )
        ),
        tonalElevation = 6.dp,
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_our_love_jar_card")
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Text(
                text = "Our Love Jar",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = appTheme.textPrimary
            )
            Spacer(modifier = Modifier.height(4.dp))
            ButterflyDivider(modifier = Modifier.padding(horizontal = 24.dp))
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "$unreadNotesCount of $totalNotesCount memories waiting inside",
                style = MaterialTheme.typography.bodySmall,
                color = appTheme.textSecondary
            )

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(124.dp)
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
                                    color = appTheme.highlight.copy(alpha = (1f - p).coerceIn(0f, 1f)),
                                    radius = (4.dp.toPx()) * (1f - p * 0.5f),
                                    center = pos
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(120.dp)
                            .scale(idleScale * tapScale)
                            .background(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        appTheme.primary.copy(alpha = 0.36f),
                                        appTheme.highlight.copy(alpha = 0.16f),
                                        Color.Transparent
                                    )
                                ),
                                shape = CircleShape
                            )
                    )

                    Surface(
                        onClick = onTapJar,
                        shape = CircleShape,
                        color = appTheme.background,
                        border = BorderStroke(
                            width = 1.6.dp,
                            brush = Brush.linearGradient(
                                colors = listOf(appTheme.highlight, appTheme.primary)
                            )
                        ),
                        tonalElevation = 10.dp,
                        modifier = Modifier
                            .size(110.dp)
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
                                color = appTheme.background.copy(alpha = 0.88f),
                                border = BorderStroke(1.dp, appTheme.glowBorder.copy(alpha = 0.65f)),
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .padding(bottom = 6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AutoAwesome,
                                        contentDescription = null,
                                        tint = appTheme.highlight,
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Text(
                                        text = "Tap to Draw",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = appTheme.textPrimary
                                    )
                                }
                            }
                        }
                    }
                }

                Column(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Surface(
                        onClick = onAddNoteClick,
                        shape = RoundedCornerShape(18.dp),
                        color = appTheme.surfaceHigh,
                        border = BorderStroke(
                            width = 1.2.dp,
                            brush = Brush.verticalGradient(
                                colors = listOf(appTheme.highlight.copy(alpha = 0.7f), appTheme.primary.copy(alpha = 0.5f))
                            )
                        ),
                        tonalElevation = 6.dp,
                        modifier = Modifier
                            .widthIn(min = 124.dp)
                            .minimumInteractiveComponentSize()
                            .testTag("home_add_note_button")
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = appTheme.primary,
                                modifier = Modifier.size(28.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Filled.Add,
                                        contentDescription = "Add to Love Jar",
                                        tint = appTheme.textPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "+ Add to Jar",
                                style = MaterialTheme.typography.labelLarge,
                                color = appTheme.textPrimary
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = onOpenFavoritesClick,
                        border = BorderStroke(1.dp, appTheme.glowBorder.copy(alpha = 0.55f)),
                        shape = RoundedCornerShape(14.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier
                            .widthIn(min = 124.dp)
                            .testTag("love_jar_favorites_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Bookmark,
                            contentDescription = null,
                            tint = appTheme.highlight,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Saved ($favoritesCount)",
                            style = MaterialTheme.typography.labelMedium,
                            color = appTheme.textPrimary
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
    val appTheme = LocalUsAppTheme.current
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
            color = appTheme.surface,
            border = BorderStroke(
                width = 1.5.dp,
                brush = Brush.linearGradient(
                    colors = listOf(appTheme.highlight, appTheme.primary.copy(alpha = 0.55f))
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
                        ButterflyMark(
                            modifier = Modifier.size(20.dp),
                            animated = true,
                            wingColor = appTheme.primary,
                            highlightColor = appTheme.highlight
                        )
                        Column {
                            Text(
                                text = "For My 19-Year-Old Queen",
                                style = MaterialTheme.typography.labelLarge,
                                color = appTheme.secondary
                            )
                            Text(
                                text = "Note #${note.noteNumber} of $totalCount • $unreadCount unread left",
                                style = MaterialTheme.typography.labelSmall,
                                color = appTheme.textSecondary
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onToggleFavorite,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("favorite_note_toggle")
                        ) {
                            Icon(
                                imageVector = if (note.isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                                contentDescription = if (note.isFavorite) "Remove from Saved Favorites" else "Save to Favorites",
                                tint = if (note.isFavorite) appTheme.highlight else appTheme.textSecondary
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.minimumInteractiveComponentSize()
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Close note",
                                tint = appTheme.textSecondary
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
                        color = appTheme.surfaceHigh,
                        border = BorderStroke(1.dp, appTheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = activeNote.text,
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontSize = 17.sp,
                                lineHeight = 26.sp
                            ),
                            color = appTheme.textPrimary,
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
                            if (copied) SoftSuccess else appTheme.glowBorder.copy(alpha = 0.6f)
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
                            tint = if (copied) SoftSuccess else appTheme.highlight,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (copied) "Copied!" else stringResource(R.string.copy_note),
                            color = if (copied) SoftSuccess else appTheme.highlight
                        )
                    }

                    Button(
                        onClick = onDrawAnother,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = appTheme.primary,
                            contentColor = appTheme.textPrimary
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
    val appTheme = LocalUsAppTheme.current
    val clipboardManager = LocalClipboardManager.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = appTheme.surface,
            border = BorderStroke(1.2.dp, appTheme.glowBorder.copy(alpha = 0.6f)),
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
                            tint = appTheme.highlight
                        )
                        Text(
                            text = "Saved Favorites (${favorites.size})",
                            style = MaterialTheme.typography.headlineMedium,
                            color = appTheme.textPrimary
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Filled.Close, contentDescription = "Close favorites", tint = appTheme.textSecondary)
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
                            tint = appTheme.textSecondary.copy(alpha = 0.7f),
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = "No favorite notes saved yet.\nTap the heart icon on any drawn Love Jar note to keep it here!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = appTheme.textSecondary,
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
                                color = appTheme.surfaceHigh,
                                border = BorderStroke(1.dp, appTheme.outline)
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
                                            color = appTheme.highlight
                                        )
                                        Row {
                                            IconButton(
                                                onClick = { clipboardManager.setText(AnnotatedString(fav.text)) },
                                                modifier = Modifier.minimumInteractiveComponentSize()
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.ContentCopy,
                                                    contentDescription = "Copy favorite note",
                                                    tint = appTheme.secondary,
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                            IconButton(
                                                onClick = { onToggleFavorite(fav) },
                                                modifier = Modifier.minimumInteractiveComponentSize()
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Favorite,
                                                    contentDescription = "Remove from favorites",
                                                    tint = appTheme.highlight,
                                                    modifier = Modifier.size(17.dp)
                                                )
                                            }
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = fav.text,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = appTheme.textPrimary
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
    val appTheme = LocalUsAppTheme.current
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
        containerColor = appTheme.surface,
        titleContentColor = appTheme.textPrimary,
        textContentColor = appTheme.textSecondary,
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
                    color = appTheme.surfaceHigh,
                    border = BorderStroke(1.dp, appTheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = TimeUtils.formatDateTime(targetMillis),
                        style = MaterialTheme.typography.bodyMedium,
                        color = appTheme.textPrimary,
                        modifier = Modifier.padding(12.dp)
                    )
                }

                OutlinedButton(
                    onClick = { showDatePicker = true },
                    border = BorderStroke(1.dp, appTheme.glowBorder.copy(alpha = 0.6f)),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Filled.CalendarMonth,
                        contentDescription = null,
                        tint = appTheme.highlight,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Change Target Date & Time", color = appTheme.highlight)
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
                    containerColor = appTheme.primary,
                    contentColor = appTheme.textPrimary
                )
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = appTheme.textSecondary)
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
                    Text("Next: Time", color = appTheme.highlight)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) {
                    Text("Cancel", color = appTheme.textSecondary)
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
            containerColor = appTheme.surface,
            title = { Text("Target Time", color = appTheme.textPrimary) },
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
                    Text("Set", color = appTheme.highlight)
                }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) {
                    Text("Cancel", color = appTheme.textSecondary)
                }
            }
        )
    }
}
