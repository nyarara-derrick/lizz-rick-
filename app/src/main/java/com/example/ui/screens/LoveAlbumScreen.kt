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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Slideshow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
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
import com.example.ui.theme.CrispWhiteText
import com.example.ui.theme.ElectricLavender
import com.example.ui.theme.LavenderPinkHighlight
import com.example.ui.theme.OrchidPrimary
import com.example.ui.theme.RoyalAmethystSurface
import com.example.ui.theme.RoyalAmethystSurfaceHigh
import com.example.ui.theme.RoyalOutline
import com.example.ui.theme.RoyalVelvetBackground
import com.example.ui.theme.RoyalVioletContainer
import com.example.ui.theme.SoftLilacText
import kotlinx.coroutines.delay

@Composable
fun LoveAlbumScreen(
    slides: List<LoveAlbumSlide>,
    backgroundMusicPath: String?,
    isMusicPlaying: Boolean,
    onAddAlbumPhoto: (Uri, caption: String, dateLabel: String) -> Unit,
    onDeleteAlbumPhoto: (Int) -> Unit,
    onPickMusicUri: (Uri) -> Unit,
    onUseBuiltInAmbientMusic: () -> Unit,
    onStartSlideshowMusic: () -> Unit,
    onToggleSlideshowMusic: () -> Unit,
    onStopSlideshowMusic: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    var pendingPickedPhotoUri by remember { mutableStateOf<Uri?>(null) }
    var slideshowStartIndex by remember { mutableStateOf<Int?>(null) }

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

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(contentPadding),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 32.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 680.dp)
                .testTag("love_album_grid")
        ) {
            item(span = { GridItemSpan(maxLineSpan) }) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Text(
                            text = stringResource(R.string.love_album_title),
                            style = MaterialTheme.typography.displayMedium,
                            color = CrispWhiteText
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = stringResource(R.string.love_album_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = SoftLilacText
                        )
                    }

                    // Cinematic Slideshow & Add Photo Hero Controls
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = RoyalAmethystSurface,
                        border = BorderStroke(1.dp, OrchidPrimary.copy(alpha = 0.5f)),
                        tonalElevation = 6.dp,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Button(
                                    onClick = { slideshowStartIndex = 0 },
                                    enabled = slides.isNotEmpty(),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = OrchidPrimary,
                                        contentColor = CrispWhiteText
                                    ),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .weight(1.3f)
                                        .height(50.dp)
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
                                    border = BorderStroke(1.dp, ElectricLavender.copy(alpha = 0.6f)),
                                    shape = RoundedCornerShape(16.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(50.dp)
                                        .testTag("album_add_photo_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.AddPhotoAlternate,
                                        contentDescription = "Upload photo to Love Album",
                                        tint = LavenderPinkHighlight,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Add Photo", color = LavenderPinkHighlight)
                                }
                            }

                            // Background Music Picker Row
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = RoyalAmethystSurfaceHigh,
                                border = BorderStroke(1.dp, RoyalOutline),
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
                                            tint = LavenderPinkHighlight,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Column {
                                            Text(
                                                text = if (backgroundMusicPath != null) "Custom Song Ready" else "Built-in Romantic Piano",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = CrispWhiteText
                                            )
                                            Text(
                                                text = if (backgroundMusicPath != null) "Plays automatically in slideshow" else "Soft ambient melody fallback",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = SoftLilacText
                                            )
                                        }
                                    }

                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        if (backgroundMusicPath != null) {
                                            TextButton(onClick = onUseBuiltInAmbientMusic) {
                                                Text("Reset", color = SoftLilacText)
                                            }
                                        }
                                        TextButton(
                                            onClick = { musicPickerLauncher.launch("audio/*") },
                                            modifier = Modifier.testTag("pick_album_music_button")
                                        ) {
                                            Text("Pick Song", color = LavenderPinkHighlight)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (slides.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Surface(
                        shape = RoundedCornerShape(24.dp),
                        color = RoyalAmethystSurface.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, RoyalOutline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 36.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            ButterflyMark(modifier = Modifier.size(38.dp), animated = true)
                            Icon(
                                imageVector = Icons.Filled.PhotoLibrary,
                                contentDescription = null,
                                tint = ElectricLavender,
                                modifier = Modifier.size(36.dp)
                            )
                            Text(
                                text = "Your Love Album Awaits",
                                style = MaterialTheme.typography.headlineMedium,
                                color = CrispWhiteText,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = "Every photo you add in Our Story—or upload directly right here—automatically appears in this gallery for your cinematic slideshow with music.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = SoftLilacText,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            } else {
                itemsIndexed(
                    items = slides,
                    key = { _, item -> item.key }
                ) { index, slide ->
                    AlbumPhotoCard(
                        slide = slide,
                        onClick = { slideshowStartIndex = index },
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

    if (slideshowStartIndex != null && slides.isNotEmpty()) {
        CinematicSlideshowOverlay(
            slides = slides,
            initialIndex = slideshowStartIndex!!.coerceIn(0, slides.lastIndex),
            isMusicPlaying = isMusicPlaying,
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
    onDelete: (() -> Unit)?
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = RoyalAmethystSurface,
        border = BorderStroke(1.dp, OrchidPrimary.copy(alpha = 0.45f)),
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
                                RoyalVelvetBackground.copy(alpha = 0.88f)
                            )
                        )
                    )
            )

            if (onDelete != null) {
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(4.dp)
                        .size(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = "Delete album photo",
                        tint = CrispWhiteText,
                        modifier = Modifier.size(18.dp)
                    )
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
                        color = RoyalVioletContainer.copy(alpha = 0.9f)
                    ) {
                        Text(
                            text = "Our Story",
                            style = MaterialTheme.typography.labelSmall,
                            color = LavenderPinkHighlight,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                }
                Text(
                    text = slide.caption,
                    style = MaterialTheme.typography.titleSmall,
                    color = CrispWhiteText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = slide.dateLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = SoftLilacText,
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
    var caption by remember { mutableStateOf("") }
    var dateLabel by remember { mutableStateOf(TimeUtils.formatDateOnly(System.currentTimeMillis())) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = RoyalAmethystSurface,
        titleContentColor = CrispWhiteText,
        textContentColor = SoftLilacText,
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
                    containerColor = OrchidPrimary,
                    contentColor = CrispWhiteText
                )
            ) {
                Text("Add to Album")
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
private fun CinematicSlideshowOverlay(
    slides: List<LoveAlbumSlide>,
    initialIndex: Int,
    isMusicPlaying: Boolean,
    onStartMusic: () -> Unit,
    onToggleMusic: () -> Unit,
    onStopMusic: () -> Unit,
    onDismiss: () -> Unit
) {
    var currentIndex by remember { mutableIntStateOf(initialIndex) }
    var isSlideshowPlaying by remember { mutableStateOf(true) }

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
                .background(RoyalVelvetBackground)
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
                                        RoyalVelvetBackground.copy(alpha = 0.55f),
                                        Color.Transparent,
                                        RoyalVelvetBackground.copy(alpha = 0.88f)
                                    )
                                )
                            )
                    )
                }
            }

            // Floating Purple Butterflies & Heart Sparkles across the slideshow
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
                    color = RoyalVelvetBackground.copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, ElectricLavender.copy(alpha = 0.5f))
                ) {
                    Text(
                        text = "${currentIndex + 1} / ${slides.size}",
                        style = MaterialTheme.typography.labelLarge,
                        color = CrispWhiteText,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        onClick = onToggleMusic,
                        shape = CircleShape,
                        color = RoyalVelvetBackground.copy(alpha = 0.75f),
                        border = BorderStroke(1.dp, ElectricLavender.copy(alpha = 0.5f)),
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
                                tint = if (isMusicPlaying) LavenderPinkHighlight else SoftLilacText,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = if (isMusicPlaying) "Music On" else "Paused",
                                style = MaterialTheme.typography.labelSmall,
                                color = CrispWhiteText
                            )
                        }
                    }

                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .background(RoyalVelvetBackground.copy(alpha = 0.75f), CircleShape)
                            .minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Exit slideshow",
                            tint = CrispWhiteText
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
                    color = CrispWhiteText,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = activeSlide.dateLabel,
                    style = MaterialTheme.typography.bodyMedium,
                    color = LavenderPinkHighlight,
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
                            .background(RoyalAmethystSurface.copy(alpha = 0.75f), CircleShape)
                            .minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDescription = "Previous photo",
                            tint = CrispWhiteText
                        )
                    }

                    Surface(
                        onClick = { isSlideshowPlaying = !isSlideshowPlaying },
                        shape = CircleShape,
                        color = OrchidPrimary,
                        modifier = Modifier
                            .size(54.dp)
                            .minimumInteractiveComponentSize()
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isSlideshowPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = if (isSlideshowPlaying) "Pause slideshow" else "Resume slideshow",
                                tint = CrispWhiteText,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            currentIndex = (currentIndex + 1) % slides.size
                        },
                        modifier = Modifier
                            .background(RoyalAmethystSurface.copy(alpha = 0.75f), CircleShape)
                            .minimumInteractiveComponentSize()
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDescription = "Next photo",
                            tint = CrispWhiteText
                        )
                    }
                }
            }
        }
    }
}
