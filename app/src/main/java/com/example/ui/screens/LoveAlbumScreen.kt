package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Slideshow
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.LoveAlbumSlide
import com.example.ui.TimeUtils
import com.example.ui.components.ButterflyDivider
import com.example.ui.components.ButterflyMark
import com.example.ui.components.FloatingButterfliesOverlay
import com.example.ui.components.royalTextFieldColors
import com.example.ui.theme.LocalUsAppTheme
import kotlinx.coroutines.delay

private enum class AlbumCategoryFilter(val label: String, val tag: String) {
    ALL("All Photos", "album_filter_all"),
    FAVORITES("Favorites", "album_filter_favorites"),
    JOY_THE_CAT("Joy the Cat", "album_filter_cat"),
    TRAVEL("Travel", "album_filter_travel"),
    VIDEOS("Videos", "album_filter_videos")
}

@Composable
fun LoveAlbumScreen(
    slides: List<LoveAlbumSlide>,
    backgroundMusicPath: String?,
    isMusicPlaying: Boolean,
    onAddAlbumPhoto: (Uri, caption: String, dateLabel: String) -> Unit,
    onDeleteAlbumPhoto: (Int) -> Unit,
    onToggleSlideLike: (LoveAlbumSlide) -> Unit = {},
    onPickMusicUri: (Uri) -> Unit,
    onUseBuiltInAmbientMusic: () -> Unit,
    onStartSlideshowMusic: () -> Unit,
    onToggleSlideshowMusic: () -> Unit,
    onStopSlideshowMusic: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    val appTheme = LocalUsAppTheme.current
    var pendingPickedPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var slideshowStartIndex by remember { mutableStateOf<Int?>(null) }
    var selectedCategory by remember { mutableStateOf(AlbumCategoryFilter.ALL) }

    val filteredSlides = remember(slides, selectedCategory) {
        when (selectedCategory) {
            AlbumCategoryFilter.ALL -> slides
            AlbumCategoryFilter.FAVORITES -> slides.filter { it.isLiked }
            AlbumCategoryFilter.JOY_THE_CAT -> slides.filter {
                it.caption.contains("cat", ignoreCase = true) ||
                    it.caption.contains("joy", ignoreCase = true) ||
                    it.caption.contains("kitty", ignoreCase = true)
            }
            AlbumCategoryFilter.TRAVEL -> slides.filter {
                it.fromStory ||
                    it.caption.contains("travel", ignoreCase = true) ||
                    it.caption.contains("trip", ignoreCase = true) ||
                    it.caption.contains("date", ignoreCase = true)
            }
            AlbumCategoryFilter.VIDEOS -> slides.filter {
                it.caption.contains("video", ignoreCase = true) ||
                    it.imageUri.endsWith(".mp4", ignoreCase = true)
            }
        }
    }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            pendingPickedPhotoUri = uri
        }
    }

    val musicPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            onPickMusicUri(uri)
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .padding(contentPadding),
        contentAlignment = Alignment.TopCenter
    ) {
        val compactViewport = maxHeight < 520.dp
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = if (compactViewport) 6.dp else 12.dp,
                bottom = 32.dp
            ),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(if (compactViewport) 8.dp else 12.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .testTag("love_album_grid")
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(if (compactViewport) 8.dp else 12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (!compactViewport) {
                        Column {
                            Text(
                                text = stringResource(R.string.love_album_title),
                                style = MaterialTheme.typography.displayMedium,
                                color = appTheme.textPrimary
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = stringResource(R.string.love_album_subtitle),
                                style = MaterialTheme.typography.bodyMedium,
                                color = appTheme.textSecondary
                            )
                        }
                    }

                    // Category filter pills
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .testTag("album_filter_row"),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AlbumCategoryFilter.entries.forEach { category ->
                            val isSelected = selectedCategory == category
                            FilterChip(
                                selected = isSelected,
                                onClick = { selectedCategory = category },
                                label = { Text(category.label) },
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
                                modifier = Modifier.testTag(category.tag)
                            )
                        }
                    }

                    // Featured Photo Spotlight when slides are present
                    if (!compactViewport && filteredSlides.isNotEmpty()) {
                        val spotlight = filteredSlides.first()
                        Surface(
                            onClick = { slideshowStartIndex = 0 },
                            shape = RoundedCornerShape(24.dp),
                            color = appTheme.surface,
                            border = BorderStroke(1.dp, appTheme.glowBorder.copy(alpha = 0.55f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(188.dp)
                                .testTag("album_featured_card")
                        ) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                AsyncImage(
                                    model = spotlight.imageUri,
                                    contentDescription = "Featured memory ${spotlight.caption}",
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .matchParentSize()
                                        .background(
                                            Brush.verticalGradient(
                                                listOf(
                                                    Color.Transparent,
                                                    appTheme.background.copy(alpha = 0.88f)
                                                )
                                            )
                                        )
                                )
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = appTheme.container.copy(alpha = 0.92f),
                                    border = BorderStroke(1.dp, appTheme.highlight.copy(alpha = 0.55f)),
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.AutoAwesome,
                                            contentDescription = null,
                                            tint = appTheme.highlight,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = "Featured Memory",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = appTheme.highlight,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                                Column(
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(14.dp)
                                ) {
                                    Text(
                                        text = spotlight.caption,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = appTheme.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = spotlight.dateLabel,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = appTheme.textSecondary
                                    )
                                }
                            }
                        }
                    }

                    // Cinematic Slideshow & Add Photo Hero Controls
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = appTheme.surface,
                        border = BorderStroke(1.dp, appTheme.glowBorder.copy(alpha = 0.5f)),
                        tonalElevation = 6.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(if (compactViewport) 10.dp else 16.dp),
                            verticalArrangement = Arrangement.spacedBy(if (compactViewport) 8.dp else 12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = { slideshowStartIndex = 0 },
                                    enabled = filteredSlides.isNotEmpty(),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = appTheme.primary,
                                        contentColor = appTheme.textPrimary
                                    ),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .weight(1.3f)
                                        .height(48.dp)
                                        .testTag("play_slideshow_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Slideshow,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Play Slideshow", maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }

                                OutlinedButton(
                                    onClick = {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    border = BorderStroke(1.dp, appTheme.glowBorder.copy(alpha = 0.6f)),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("album_add_photo_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AddPhotoAlternate,
                                        contentDescription = "Upload photo to Love Album",
                                        tint = appTheme.highlight,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Add Photo", color = appTheme.highlight)
                                }
                            }

                            if (!compactViewport) {
                                // Background Music Picker Row
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = appTheme.surfaceHigh,
                                    border = BorderStroke(1.dp, appTheme.outline),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Filled.MusicNote,
                                                contentDescription = null,
                                                tint = appTheme.highlight,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Column {
                                                Text(
                                                    text = if (backgroundMusicPath != null) "Custom Song Ready" else "Built-in Romantic Piano",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = appTheme.textPrimary
                                                )
                                                Text(
                                                    text = if (backgroundMusicPath != null) "Plays automatically in slideshow" else "Soft ambient melody fallback",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = appTheme.textSecondary
                                                )
                                            }
                                        }

                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            if (backgroundMusicPath != null) {
                                                TextButton(onClick = onUseBuiltInAmbientMusic) {
                                                    Text("Reset", color = appTheme.textSecondary)
                                                }
                                            }
                                            TextButton(
                                                onClick = { musicPickerLauncher.launch("audio/*") },
                                                modifier = Modifier.testTag("pick_album_music_button")
                                            ) {
                                                Text("Pick Song", color = appTheme.highlight)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (filteredSlides.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = appTheme.surface,
                        border = BorderStroke(1.dp, appTheme.outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 36.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ButterflyMark(
                                modifier = Modifier.size(38.dp),
                                animated = true,
                                wingColor = appTheme.primary,
                                highlightColor = appTheme.highlight
                            )
                            Icon(
                                imageVector = Icons.Filled.PhotoLibrary,
                                contentDescription = null,
                                tint = appTheme.secondary,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = if (slides.isEmpty()) {
                                    "Your Love Album Awaits"
                                } else {
                                    "No ${selectedCategory.label} Yet"
                                },
                                style = MaterialTheme.typography.headlineMedium,
                                color = appTheme.textPrimary,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = if (slides.isEmpty()) {
                                    "Every photo you add in Our Story—or upload directly right here—automatically appears in this gallery for your cinematic slideshow with music."
                                } else {
                                    "Tap \"All Photos\" or upload a new photo to fill this collection."
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = appTheme.textSecondary,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                itemsIndexed(
                    items = filteredSlides,
                    key = { _, item -> item.key }
                ) { index, slide ->
                    AlbumPhotoCard(
                        slide = slide,
                        onClick = { slideshowStartIndex = index },
                        onToggleLike = { onToggleSlideLike(slide) },
                        onDelete = slide.albumPhotoId?.let { id -> { onDeleteAlbumPhoto(id) } }
                    )
                }
            }
        }
    }

    if (pendingPickedPhotoUri != null) {
        AddAlbumPhotoCaptionDialog(
            imageUri = pendingPickedPhotoUri!!,
            onSave = { caption, dateLabel ->
                onAddAlbumPhoto(pendingPickedPhotoUri!!, caption, dateLabel)
                pendingPickedPhotoUri = null
            },
            onDismiss = { pendingPickedPhotoUri = null }
        )
    }

    if (slideshowStartIndex != null && filteredSlides.isNotEmpty()) {
        CinematicSlideshowOverlay(
            slides = filteredSlides,
            initialIndex = slideshowStartIndex!!.coerceIn(0, filteredSlides.lastIndex),
            isMusicPlaying = isMusicPlaying,
            onToggleSlideLike = onToggleSlideLike,
            onStartMusic = onStartSlideshowMusic,
            onToggleMusic = onToggleSlideshowMusic,
            onStopMusic = onStopSlideshowMusic,
            onDismiss = { slideshowStartIndex = null }
        )
    }
}

@Composable
private fun AlbumPhotoCard(
    slide: LoveAlbumSlide,
    onClick: () -> Unit,
    onToggleLike: () -> Unit,
    onDelete: (() -> Unit)?
) {
    val appTheme = LocalUsAppTheme.current
    val haptics = LocalHapticFeedback.current
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = appTheme.surface,
        border = BorderStroke(1.dp, appTheme.glowBorder.copy(alpha = 0.45f)),
        tonalElevation = 4.dp,
        modifier = Modifier
            .fillMaxWidth()
            .height(210.dp)
            .clickable(onClick = onClick)
            .testTag("album_photo_${slide.key}")
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            AsyncImage(
                model = slide.imageUri,
                contentDescription = slide.caption,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Transparent,
                                appTheme.background.copy(alpha = 0.88f)
                            )
                        )
                    )
            )

            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleLike()
                    },
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .testTag("like_album_${slide.key}")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(appTheme.background.copy(alpha = 0.68f))
                    ) {
                        Icon(
                            imageVector = if (slide.isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = if (slide.isLiked) "Unlike photo" else "Like photo",
                            tint = if (slide.isLiked) appTheme.highlight else appTheme.textPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                if (onDelete != null) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(CircleShape)
                                .background(appTheme.background.copy(alpha = 0.68f))
                        ) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = "Delete album photo",
                                tint = appTheme.textPrimary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(12.dp)
            ) {
                if (slide.fromStory) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = appTheme.container.copy(alpha = 0.92f)
                    ) {
                        Text(
                            text = "Our Story",
                            style = MaterialTheme.typography.labelSmall,
                            color = appTheme.highlight,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                }
                Text(
                    text = slide.caption,
                    style = MaterialTheme.typography.titleSmall,
                    color = appTheme.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = slide.dateLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = appTheme.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun AddAlbumPhotoCaptionDialog(
    imageUri: Uri,
    onSave: (caption: String, dateLabel: String) -> Unit,
    onDismiss: () -> Unit
) {
    val appTheme = LocalUsAppTheme.current
    var caption by remember { mutableStateOf("") }
    var dateLabel by remember { mutableStateOf(TimeUtils.formatDateOnly(System.currentTimeMillis())) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = appTheme.surface,
        titleContentColor = appTheme.textPrimary,
        textContentColor = appTheme.textSecondary,
        title = {
            Text("Add Photo to Love Album", style = MaterialTheme.typography.headlineMedium)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                AsyncImage(
                    model = imageUri,
                    contentDescription = "Selected album photo",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(150.dp)
                        .clip(RoundedCornerShape(16.dp))
                )
                OutlinedTextField(
                    value = caption,
                    onValueChange = { caption = it },
                    label = { Text("Romantic caption") },
                    placeholder = { Text("e.g., My favorite smile") },
                    singleLine = true,
                    colors = royalTextFieldColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = dateLabel,
                    onValueChange = { dateLabel = it },
                    label = { Text("Date") },
                    singleLine = true,
                    colors = royalTextFieldColors(),
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(caption, dateLabel) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = appTheme.primary,
                    contentColor = appTheme.textPrimary
                )
            ) {
                Text("Add to Album")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = appTheme.textSecondary)
            }
        }
    )
}

@Composable
private fun CinematicSlideshowOverlay(
    slides: List<LoveAlbumSlide>,
    initialIndex: Int,
    isMusicPlaying: Boolean,
    onToggleSlideLike: (LoveAlbumSlide) -> Unit,
    onStartMusic: () -> Unit,
    onToggleMusic: () -> Unit,
    onStopMusic: () -> Unit,
    onDismiss: () -> Unit
) {
    val appTheme = LocalUsAppTheme.current
    var currentIndex by remember { mutableIntStateOf(initialIndex) }
    var isSlideshowPlaying by remember { mutableStateOf(true) }
    val activeSlideForHeader = slides[currentIndex % slides.size]

    DisposableEffect(Unit) {
        onStartMusic()
        onDispose {
            onStopMusic()
        }
    }

    LaunchedEffect(isSlideshowPlaying, currentIndex, slides.size) {
        if (isSlideshowPlaying && slides.size > 1) {
            delay(5500L)
            currentIndex = (currentIndex + 1) % slides.size
        }
    }

    val kenBurnsTransition = rememberInfiniteTransition(label = "ken_burns")
    val zoom by kenBurnsTransition.animateFloat(
        initialValue = 1.0f,
        targetValue = 1.15f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ken_burns_zoom"
    )
    val panX by kenBurnsTransition.animateFloat(
        initialValue = -14f,
        targetValue = 14f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 8500, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ken_burns_pan"
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(appTheme.background)
                .testTag("cinematic_slideshow_overlay")
        ) {
            AnimatedContent(
                targetState = currentIndex,
                transitionSpec = {
                    fadeIn(tween(900)) togetherWith fadeOut(tween(900))
                },
                label = "slideshow_crossfade"
            ) { index ->
                val slide = slides[index % slides.size]
                Box(modifier = Modifier.fillMaxSize()) {
                    AsyncImage(
                        model = slide.imageUri,
                        contentDescription = slide.caption,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                scaleX = zoom
                                scaleY = zoom
                                translationX = panX
                            }
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        appTheme.background.copy(alpha = 0.55f),
                                        Color.Transparent,
                                        appTheme.background.copy(alpha = 0.88f)
                                    )
                                )
                            )
                    )
                }
            }

            // Floating Butterflies & Heart Sparkles across the slideshow
            FloatingButterfliesOverlay(
                count = 8,
                includeSparkleHearts = true
            )

            // Top Cinema Controls
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .safeDrawingPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = appTheme.background.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, appTheme.glowBorder.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = "${currentIndex + 1} / ${slides.size}",
                        style = MaterialTheme.typography.labelLarge,
                        color = appTheme.textPrimary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconButton(
                        onClick = { onToggleSlideLike(activeSlideForHeader) },
                        modifier = Modifier
                            .background(appTheme.background.copy(alpha = 0.75f), CircleShape)
                            .minimumInteractiveComponentSize()
                            .testTag("slideshow_like_button")
                    ) {
                        Icon(
                            imageVector = if (activeSlideForHeader.isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = if (activeSlideForHeader.isLiked) "Unlike slideshow photo" else "Like slideshow photo",
                            tint = if (activeSlideForHeader.isLiked) appTheme.highlight else appTheme.textPrimary
                        )
                    }

                    Surface(
                        onClick = onToggleMusic,
                        shape = CircleShape,
                        color = appTheme.background.copy(alpha = 0.75f),
                        border = BorderStroke(1.dp, appTheme.glowBorder.copy(alpha = 0.5f)),
                        modifier = Modifier.minimumInteractiveComponentSize()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MusicNote,
                                contentDescription = if (isMusicPlaying) "Mute music" else "Play music",
                                tint = if (isMusicPlaying) appTheme.highlight else appTheme.textSecondary,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (isMusicPlaying) "Music On" else "Paused",
                                style = MaterialTheme.typography.labelSmall,
                                color = appTheme.textPrimary
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .background(appTheme.background.copy(alpha = 0.75f), CircleShape)
                            .minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Exit slideshow",
                            tint = appTheme.textPrimary
                        )
                    }
                }
            }

            // Bottom Romantic Caption & Playback Controls
            val activeSlide = slides[currentIndex % slides.size]
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .safeDrawingPadding()
                    .padding(horizontal = 24.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ButterflyDivider(modifier = Modifier.padding(horizontal = 36.dp))

                Text(
                    text = activeSlide.caption,
                    style = MaterialTheme.typography.headlineLarge,
                    color = appTheme.textPrimary,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = activeSlide.dateLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    color = appTheme.highlight,
                    textAlign = TextAlign.Center
                )

                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            currentIndex = if (currentIndex == 0) slides.lastIndex else currentIndex - 1
                        },
                        modifier = Modifier
                            .background(appTheme.surface.copy(alpha = 0.8f), CircleShape)
                            .minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = "Previous photo",
                            tint = appTheme.textPrimary
                        )
                    }

                    Surface(
                        onClick = { isSlideshowPlaying = !isSlideshowPlaying },
                        shape = CircleShape,
                        color = appTheme.primary,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(54.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isSlideshowPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = if (isSlideshowPlaying) "Pause slideshow" else "Resume slideshow",
                                tint = appTheme.textPrimary,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            currentIndex = (currentIndex + 1) % slides.size
                        },
                        modifier = Modifier
                            .background(appTheme.surface.copy(alpha = 0.8f), CircleShape)
                            .minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Next photo",
                            tint = appTheme.textPrimary
                        )
                    }
                }
            }
        }
    }
}
