package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoStories
import androidx.compose.material.icons.filled.Casino
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.MarkEmailRead
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Casino
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MarkEmailUnread
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.data.remote.CallSessionState
import com.example.ui.components.ActiveCallBanner
import com.example.ui.components.AppThemePickerSheet
import com.example.ui.components.CallOverlay
import com.example.ui.components.CreatorConfirmDialog
import com.example.ui.components.CreatorStudioSheet
import com.example.ui.components.PlumVelvetBackground
import com.example.ui.components.RetractableSenderChip
import com.example.ui.components.SettingsMigrationSheet
import com.example.ui.components.UpdateAvailableDialog
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LoveAlbumScreen
import com.example.ui.screens.OpenWhenScreen
import com.example.ui.screens.OurStoryScreen
import com.example.ui.screens.PinLockScreen
import com.example.ui.screens.TruthOrDareScreen
import com.example.ui.theme.CrispWhiteText
import com.example.ui.theme.ErrorBlush
import com.example.ui.theme.LocalUsAppTheme
import com.example.ui.theme.UsTheme

private data class UsTabDestination(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val UsTabs = listOf(
    UsTabDestination(
        route = "home",
        labelRes = R.string.nav_home,
        selectedIcon = Icons.Filled.Home,
        unselectedIcon = Icons.Outlined.Home,
        testTag = "tab_home"
    ),
    UsTabDestination(
        route = "chat",
        labelRes = R.string.nav_chat,
        selectedIcon = Icons.Filled.Forum,
        unselectedIcon = Icons.Outlined.Forum,
        testTag = "tab_chat"
    ),
    UsTabDestination(
        route = "our_story",
        labelRes = R.string.nav_our_story,
        selectedIcon = Icons.Filled.AutoStories,
        unselectedIcon = Icons.Outlined.AutoStories,
        testTag = "tab_our_story"
    ),
    UsTabDestination(
        route = "open_when",
        labelRes = R.string.nav_open_when,
        selectedIcon = Icons.Filled.MarkEmailRead,
        unselectedIcon = Icons.Outlined.MarkEmailUnread,
        testTag = "tab_open_when"
    ),
    UsTabDestination(
        route = "love_album",
        labelRes = R.string.nav_love_album,
        selectedIcon = Icons.Filled.PhotoLibrary,
        unselectedIcon = Icons.Outlined.PhotoLibrary,
        testTag = "tab_love_album"
    ),
    UsTabDestination(
        route = "truth_or_dare",
        labelRes = R.string.nav_truth_or_dare,
        selectedIcon = Icons.Filled.Casino,
        unselectedIcon = Icons.Outlined.Casino,
        testTag = "tab_truth_or_dare"
    )
)

@Composable
fun UsApp(
    viewModel: UsViewModel = viewModel()
) {
    val context = LocalContext.current
    val startupPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        // Denial is handled gracefully wherever voice notes, calls, or notifications are used.
    }

    LaunchedEffect(Unit) {
        val missing = buildList {
            if (ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.RECORD_AUDIO
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                add(Manifest.permission.RECORD_AUDIO)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS
                ) != PackageManager.PERMISSION_GRANTED
            ) {
                add(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        if (missing.isNotEmpty()) {
            startupPermissionLauncher.launch(missing.toTypedArray())
        }
    }

    val isUnlocked by viewModel.isUnlocked.collectAsStateWithLifecycle()
    val enteredPin by viewModel.enteredPin.collectAsStateWithLifecycle()
    val pinErrorMessage by viewModel.pinErrorMessage.collectAsStateWithLifecycle()
    val pinShakeTrigger by viewModel.pinShakeTrigger.collectAsStateWithLifecycle()
    val pinCooldownSeconds by viewModel.pinCooldownSeconds.collectAsStateWithLifecycle()
    val appThemeId by viewModel.appThemeId.collectAsStateWithLifecycle()

    UsTheme(themeId = appThemeId) {
        AnimatedContent(
            targetState = isUnlocked,
            transitionSpec = {
                (fadeIn(tween(420)) + scaleIn(initialScale = 0.96f, animationSpec = tween(420))) togetherWith
                    fadeOut(tween(260))
            },
            label = "pin_to_main_transition"
        ) { unlocked ->
            if (!unlocked) {
                PinLockScreen(
                    enteredPin = enteredPin,
                    errorMessage = pinErrorMessage,
                    shakeTrigger = pinShakeTrigger,
                    cooldownSeconds = pinCooldownSeconds,
                    onDigitPress = viewModel::onPinDigit,
                    onBackspacePress = viewModel::onPinBackspace
                )
            } else {
                MainUsScaffold(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun MainUsScaffold(
    viewModel: UsViewModel
) {
    val appTheme = LocalUsAppTheme.current
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: "home"

    val nowMillis by viewModel.nowMillis.collectAsStateWithLifecycle()
    val countdowns by viewModel.countdowns.collectAsStateWithLifecycle()
    val loveNotes by viewModel.loveNotes.collectAsStateWithLifecycle()
    val favoriteLoveNotes by viewModel.favoriteLoveNotes.collectAsStateWithLifecycle()
    val drawnNote by viewModel.drawnNote.collectAsStateWithLifecycle()
    val isJarEmptyDialogVisible by viewModel.isJarEmptyDialogVisible.collectAsStateWithLifecycle()
    val envelopes by viewModel.envelopes.collectAsStateWithLifecycle()
    val milestones by viewModel.milestones.collectAsStateWithLifecycle()
    val albumSlides by viewModel.albumSlides.collectAsStateWithLifecycle()
    val backgroundMusicPath by viewModel.backgroundMusicPath.collectAsStateWithLifecycle()
    val isSlideshowMusicPlaying by viewModel.isSlideshowMusicPlaying.collectAsStateWithLifecycle()
    val voicePlaybackState by viewModel.voicePlaybackState.collectAsStateWithLifecycle()
    val isRecordingVoice by viewModel.isRecordingVoice.collectAsStateWithLifecycle()
    val recordingElapsedMs by viewModel.recordingElapsedMs.collectAsStateWithLifecycle()
    val autoCompletedVoiceNote by viewModel.autoCompletedVoiceNote.collectAsStateWithLifecycle()
    val isCompressingVideo by viewModel.isCompressingVideo.collectAsStateWithLifecycle()
    val selectedAppIconKey by viewModel.selectedAppIconKey.collectAsStateWithLifecycle()
    val migrationStatus by viewModel.migrationStatus.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val syncStatus by viewModel.syncStatus.collectAsStateWithLifecycle()
    val syncErrorBanner by viewModel.syncErrorBanner.collectAsStateWithLifecycle()
    val chatMessages by viewModel.chatMessages.collectAsStateWithLifecycle()
    val chatThemeId by viewModel.chatThemeId.collectAsStateWithLifecycle()
    val appThemeId by viewModel.appThemeId.collectAsStateWithLifecycle()
    val activeSender by viewModel.activeSender.collectAsStateWithLifecycle()
    val chatMediaError by viewModel.chatMediaError.collectAsStateWithLifecycle()
    val callSessionState by viewModel.callSessionState.collectAsStateWithLifecycle()
    val truthOrDarePrompts by viewModel.truthOrDarePrompts.collectAsStateWithLifecycle()
    val truthOrDareActiveState by viewModel.truthOrDareActiveState.collectAsStateWithLifecycle()
    val agoraState by viewModel.agoraState.collectAsStateWithLifecycle()
    val localOutgoingCallId by viewModel.localOutgoingCallId.collectAsStateWithLifecycle()
    val isCallMinimized by viewModel.isCallMinimized.collectAsStateWithLifecycle()
    val appUpdateState by viewModel.appUpdateState.collectAsStateWithLifecycle()
    val requestUnknownSourcesSettings by viewModel.requestUnknownSourcesSettings.collectAsStateWithLifecycle()
    val pendingUpdateInstallIntent by viewModel.pendingUpdateInstallIntent.collectAsStateWithLifecycle()

    val unknownSourcesLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        viewModel.onUnknownSourcesSettingsReturned()
    }

    LaunchedEffect(requestUnknownSourcesSettings) {
        if (requestUnknownSourcesSettings) {
            viewModel.onUnknownSourcesSettingsLaunched()
            runCatching {
                unknownSourcesLauncher.launch(viewModel.appUpdateManager.createManageUnknownSourcesIntent())
            }
        }
    }

    LaunchedEffect(pendingUpdateInstallIntent) {
        val installIntent = pendingUpdateInstallIntent ?: return@LaunchedEffect
        viewModel.consumePendingUpdateInstallIntent()
        runCatching {
            context.startActivity(installIntent)
        }.onFailure {
            Toast.makeText(context, "Unable to launch package installer.", Toast.LENGTH_LONG).show()
        }
    }

    LaunchedEffect(syncErrorBanner) {
        syncErrorBanner?.let { msg ->
            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
        }
    }

    LaunchedEffect(agoraState.lastErrorCode, agoraState.statusMessage) {
        val code = agoraState.lastErrorCode
        val msg = agoraState.statusMessage
        if (code != null && !msg.isNullOrBlank()) {
            Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
        }
    }

    var showCreatorConfirm by remember { mutableStateOf(false) }
    var showCreatorStudio by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }
    var showAppThemePicker by remember { mutableStateOf(false) }

    val navigateToTab: (String) -> Unit = { route ->
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    PlumVelvetBackground {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                topBar = {
                    val hasLiveCall = callSessionState.status == CallSessionState.STATUS_RINGING ||
                        callSessionState.status == CallSessionState.STATUS_ACTIVE
                    val showMinimizedCallBanner = hasLiveCall && isCallMinimized
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .statusBarsPadding()
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // Top bar with Retractable Sender Chip ("Speaking as") + Palette Theme Icon
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            RetractableSenderChip(
                                activeSender = activeSender,
                                onSelectSender = viewModel::setActiveSender,
                                modifier = Modifier.weight(1f, fill = false)
                            )

                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = appTheme.surface.copy(alpha = 0.94f),
                                border = BorderStroke(1.dp, appTheme.outline),
                                shadowElevation = 4.dp
                            ) {
                                IconButton(
                                    onClick = { showAppThemePicker = true },
                                    modifier = Modifier
                                        .minimumInteractiveComponentSize()
                                        .testTag("top_bar_theme_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Palette,
                                        contentDescription = "Change app dark theme",
                                        tint = appTheme.highlight
                                    )
                                }
                            }
                        }

                        if (showMinimizedCallBanner) {
                            ActiveCallBanner(
                                callSession = callSessionState,
                                agoraState = agoraState,
                                activeSender = activeSender,
                                onExpandCall = viewModel::expandCall,
                                onToggleMute = viewModel::toggleCallMute,
                                onEndCall = viewModel::declineOrEndCall
                            )
                        }
                        syncErrorBanner?.let { errorMsg ->
                            Surface(
                                color = Color(0xEC5A1228),
                                border = BorderStroke(1.dp, ErrorBlush),
                                shape = RoundedCornerShape(16.dp),
                                shadowElevation = 8.dp,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("global_firestore_error_banner")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.ErrorOutline,
                                        contentDescription = "Sync error",
                                        tint = ErrorBlush,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = errorMsg,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = CrispWhiteText,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 3,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    TextButton(
                                        onClick = {
                                            viewModel.clearSyncError()
                                            viewModel.triggerManualSync()
                                        }
                                    ) {
                                        Text("Retry", color = appTheme.highlight)
                                    }
                                    IconButton(
                                        onClick = viewModel::clearSyncError,
                                        modifier = Modifier.minimumInteractiveComponentSize()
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
                },
                bottomBar = {
                    if (!useRail) {
                        Column(modifier = Modifier.fillMaxWidth()) {
                            HorizontalDivider(
                                thickness = 1.dp,
                                color = appTheme.outline.copy(alpha = 0.7f)
                            )
                            NavigationBar(
                                containerColor = appTheme.surface.copy(alpha = 0.98f),
                                tonalElevation = 0.dp,
                                windowInsets = WindowInsets.navigationBars
                            ) {
                                UsTabs.forEach { tab ->
                                    val selected = currentRoute == tab.route
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { navigateToTab(tab.route) },
                                        icon = {
                                            Column(
                                                horizontalAlignment = Alignment.CenterHorizontally,
                                                verticalArrangement = Arrangement.spacedBy(3.dp)
                                            ) {
                                                Icon(
                                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                    contentDescription = stringResource(tab.labelRes)
                                                )
                                                if (selected) {
                                                    Box(
                                                        modifier = Modifier
                                                            .width(18.dp)
                                                            .height(2.5.dp)
                                                            .clip(RoundedCornerShape(50))
                                                            .background(appTheme.highlight)
                                                    )
                                                }
                                            }
                                        },
                                        label = {
                                            Text(
                                                text = stringResource(tab.labelRes),
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = appTheme.textPrimary,
                                            selectedTextColor = appTheme.highlight,
                                            indicatorColor = appTheme.container,
                                            unselectedIconColor = appTheme.textSecondary,
                                            unselectedTextColor = appTheme.textSecondary
                                        ),
                                        modifier = Modifier.testTag(tab.testTag)
                                    )
                                }
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(modifier = Modifier.fillMaxSize()) {
                    if (useRail) {
                        NavigationRail(
                            containerColor = appTheme.surface.copy(alpha = 0.98f)
                        ) {
                            UsTabs.forEach { tab ->
                                val selected = currentRoute == tab.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateToTab(tab.route) },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = stringResource(tab.labelRes)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(tab.labelRes),
                                            style = MaterialTheme.typography.labelSmall
                                        )
                                    },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = appTheme.textPrimary,
                                        selectedTextColor = appTheme.highlight,
                                        indicatorColor = appTheme.container,
                                        unselectedIconColor = appTheme.textSecondary,
                                        unselectedTextColor = appTheme.textSecondary
                                    ),
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }

                    NavHost(
                        navController = navController,
                        startDestination = "home",
                        modifier = Modifier.weight(1f)
                    ) {
                        composable("home") {
                            HomeScreen(
                                nowMillis = nowMillis,
                                countdowns = countdowns,
                                loveNotes = loveNotes,
                                favoriteLoveNotes = favoriteLoveNotes,
                                drawnNote = drawnNote,
                                isJarEmptyDialogVisible = isJarEmptyDialogVisible,
                                syncStatus = syncStatus,
                                onDrawNote = viewModel::drawRandomLoveNote,
                                onDismissNote = viewModel::clearDrawnNote,
                                onToggleFavoriteNote = viewModel::toggleFavoriteLoveNote,
                                onResetLoveJar = viewModel::resetLoveJar,
                                onDismissJarEmpty = viewModel::dismissJarEmptyDialog,
                                onAddLoveNote = viewModel::addLoveNote,
                                onSelectCountdown = viewModel::selectCountdown,
                                onAddCountdown = viewModel::addCountdown,
                                onUpdateCountdown = viewModel::updateCountdown,
                                onDeleteCountdown = viewModel::deleteCountdown,
                                onOpenSettings = { showSettingsSheet = true },
                                onLongPressTitle = { showCreatorConfirm = true },
                                latestChatMessage = chatMessages.lastOrNull(),
                                totalChatCount = chatMessages.size,
                                onOpenChat = { navigateToTab("chat") },
                                onOpenTruthOrDare = { navigateToTab("truth_or_dare") },
                                onStartCall = viewModel::startOutgoingCall,
                                onOpenThemePicker = { showAppThemePicker = true },
                                contentPadding = innerPadding
                            )
                        }
                        composable("open_when") {
                            OpenWhenScreen(
                                envelopes = envelopes,
                                nowMillis = nowMillis,
                                activeSender = activeSender,
                                voicePlaybackState = voicePlaybackState,
                                isRecordingVoice = isRecordingVoice,
                                recordingElapsedMs = recordingElapsedMs,
                                autoCompletedVoiceNote = autoCompletedVoiceNote,
                                onStartVoiceRecording = viewModel::startVoiceRecording,
                                onStopVoiceRecording = viewModel::stopVoiceRecording,
                                onCancelVoiceRecording = viewModel::cancelVoiceRecording,
                                onConsumeAutoCompletedVoiceNote = viewModel::consumeAutoCompletedVoiceNote,
                                onToggleVoicePlayback = viewModel::toggleVoicePlayback,
                                onToggleEnvelopeVoicePlayback = viewModel::toggleEnvelopeVoicePlayback,
                                onEnvelopeOpened = viewModel::markEnvelopeOpened,
                                onToggleEnvelopeLike = viewModel::toggleEnvelopeLike,
                                onAddEnvelopeWithVoice = viewModel::addEnvelope,
                                onUpdateEnvelope = viewModel::updateEnvelope,
                                contentPadding = innerPadding
                            )
                        }
                        composable("our_story") {
                            OurStoryScreen(
                                milestones = milestones,
                                nowMillis = nowMillis,
                                voicePlaybackState = voicePlaybackState,
                                isRecordingVoice = isRecordingVoice,
                                recordingElapsedMs = recordingElapsedMs,
                                onStartVoiceRecording = viewModel::startVoiceRecording,
                                onStopVoiceRecording = viewModel::stopVoiceRecording,
                                onCancelVoiceRecording = viewModel::cancelVoiceRecording,
                                onToggleVoicePlayback = viewModel::toggleVoicePlayback,
                                onAddMilestone = viewModel::addMilestone,
                                onDeleteMilestone = viewModel::deleteMilestone,
                                onToggleMilestoneLike = viewModel::toggleMilestoneLike,
                                contentPadding = innerPadding
                            )
                        }
                        composable("love_album") {
                            LoveAlbumScreen(
                                slides = albumSlides,
                                backgroundMusicPath = backgroundMusicPath,
                                isMusicPlaying = isSlideshowMusicPlaying,
                                onAddAlbumPhoto = viewModel::addAlbumPhoto,
                                onDeleteAlbumPhoto = viewModel::deleteAlbumPhoto,
                                onToggleSlideLike = viewModel::toggleAlbumSlideLike,
                                onPickMusicUri = viewModel::pickBackgroundMusic,
                                onUseBuiltInAmbientMusic = viewModel::useBuiltInAmbientMusic,
                                onStartSlideshowMusic = viewModel::startSlideshowMusic,
                                onToggleSlideshowMusic = viewModel::toggleSlideshowMusic,
                                onStopSlideshowMusic = viewModel::stopSlideshowMusic,
                                contentPadding = innerPadding
                            )
                        }
                        composable("chat") {
                            ChatScreen(
                                messages = chatMessages,
                                activeSender = activeSender,
                                chatThemeId = chatThemeId,
                                voicePlaybackState = voicePlaybackState,
                                isRecordingVoice = isRecordingVoice,
                                recordingElapsedMs = recordingElapsedMs,
                                autoCompletedVoiceNote = autoCompletedVoiceNote,
                                isCompressingVideo = isCompressingVideo,
                                chatMediaError = chatMediaError,
                                onSelectSender = viewModel::setActiveSender,
                                onSelectTheme = viewModel::selectChatTheme,
                                onOpenAppThemePicker = { showAppThemePicker = true },
                                onSendText = viewModel::sendChatText,
                                onSendImage = viewModel::sendChatImage,
                                onSendVoice = viewModel::sendChatVoice,
                                onSendVideo = viewModel::sendChatVideo,
                                onToggleMessageLike = viewModel::toggleChatMessageLike,
                                onDeleteMessage = viewModel::deleteChatMessage,
                                onStartVoiceRecording = viewModel::startVoiceRecording,
                                onStopVoiceRecording = viewModel::stopVoiceRecording,
                                onCancelVoiceRecording = viewModel::cancelVoiceRecording,
                                onConsumeAutoCompletedVoiceNote = viewModel::consumeAutoCompletedVoiceNote,
                                onToggleVoicePlayback = viewModel::toggleVoicePlayback,
                                onToggleChatVoicePlayback = viewModel::toggleChatVoicePlayback,
                                onStartCall = viewModel::startOutgoingCall,
                                onClearChatMediaError = viewModel::clearChatMediaError,
                                onClearVoicePlaybackError = viewModel::clearVoicePlaybackError,
                                contentPadding = innerPadding
                            )
                        }
                        composable("truth_or_dare") {
                            TruthOrDareScreen(
                                prompts = truthOrDarePrompts,
                                activeState = truthOrDareActiveState,
                                activeSender = activeSender,
                                onSelectSender = viewModel::setActiveSender,
                                onPickTruth = { viewModel.pickTruthOrDare(com.example.data.remote.TruthOrDareActiveState.TYPE_TRUTH) },
                                onPickDare = { viewModel.pickTruthOrDare(com.example.data.remote.TruthOrDareActiveState.TYPE_DARE) },
                                onSelectSpecificPrompt = viewModel::selectSpecificTruthOrDare,
                                onAddCustomPrompt = viewModel::addCustomTruthOrDare,
                                onDeletePrompt = viewModel::deleteTruthOrDarePrompt,
                                onOpenChat = { navigateToTab("chat") },
                                onStartCall = { viewModel.startOutgoingCall(false) },
                                contentPadding = innerPadding
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAppThemePicker) {
        AppThemePickerSheet(
            activeThemeId = appThemeId,
            onSelectTheme = viewModel::selectAppTheme,
            onDismiss = { showAppThemePicker = false }
        )
    }

    if (showSettingsSheet) {
        SettingsMigrationSheet(
            selectedIconKey = selectedAppIconKey,
            migrationStatus = migrationStatus,
            syncStatus = syncStatus,
            onSyncNow = viewModel::triggerManualSync,
            onSelectAppIcon = viewModel::changeAppIcon,
            onExportVault = viewModel::exportVault,
            onImportVault = viewModel::importVault,
            onClearMigrationStatus = viewModel::clearMigrationStatus,
            onDismiss = { showSettingsSheet = false }
        )
    }

    if (showCreatorConfirm) {
        CreatorConfirmDialog(
            onConfirm = {
                showCreatorConfirm = false
                showCreatorStudio = true
            },
            onDismiss = { showCreatorConfirm = false }
        )
    }

    if (showCreatorStudio) {
        CreatorStudioSheet(
            isRecordingVoice = isRecordingVoice,
            recordingElapsedMs = recordingElapsedMs,
            voicePlaybackState = voicePlaybackState,
            autoCompletedVoiceNote = autoCompletedVoiceNote,
            onStartVoiceRecording = viewModel::startVoiceRecording,
            onStopVoiceRecording = viewModel::stopVoiceRecording,
            onCancelVoiceRecording = viewModel::cancelVoiceRecording,
            onConsumeAutoCompletedVoiceNote = viewModel::consumeAutoCompletedVoiceNote,
            onToggleVoicePlayback = viewModel::toggleVoicePlayback,
            onAddLoveNote = viewModel::addLoveNote,
            onAddEnvelopeWithVoice = viewModel::addEnvelope,
            onDismiss = { showCreatorStudio = false }
        )
    }

    CallOverlay(
        callSession = callSessionState,
        agoraState = agoraState,
        activeSender = activeSender,
        localOutgoingCallId = localOutgoingCallId,
        isMinimized = isCallMinimized,
        onMinimizeCall = viewModel::minimizeCall,
        onMessageBack = {
            viewModel.declineOrEndCall()
            navigateToTab("chat")
        },
        onAcceptCall = viewModel::acceptIncomingCall,
        onDeclineOrEndCall = viewModel::declineOrEndCall,
        onToggleMute = viewModel::toggleCallMute,
        onToggleSpeaker = viewModel::toggleCallSpeaker,
        onSwitchCamera = viewModel::switchCallCamera,
        onBindLocalVideo = viewModel::bindLocalCallVideo,
        onBindRemoteVideo = viewModel::bindRemoteCallVideo
    )

    UpdateAvailableDialog(
        state = appUpdateState,
        onConfirmUpdateNow = viewModel::onUpdateNowClicked,
        onDismissLater = viewModel::dismissUpdateDialog
    )
}
