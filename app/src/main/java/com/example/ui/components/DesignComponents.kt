package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Equalizer
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.audio.AudioVisualizerManager
import com.example.core.common.FormatUtils
import com.example.core.navigation.NavRoutes
import com.example.domain.model.AudioMode
import com.example.domain.model.PlaybackState
import com.example.domain.model.Song
import com.example.ui.theme.LocalIMusicExtras
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun neonPrimaryBrush(): Brush {
    val ex = LocalIMusicExtras.current
    return Brush.horizontalGradient(listOf(ex.accentPink, ex.accentPurple, ex.accentCyan))
}

@Composable
fun neonPinkPurpleBrush(): Brush {
    val ex = LocalIMusicExtras.current
    return Brush.horizontalGradient(listOf(ex.accentPink, ex.accentPurple))
}

@Composable
fun AlbumArtImage(
    artworkUri: String?,
    seedId: Long,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 12.dp
) {
    val fallbackRes = when (kotlin.math.abs(seedId % 3).toInt()) {
        0 -> R.drawable.img_art_dream_bigger
        1 -> R.drawable.img_playlist_headphones
        else -> R.drawable.img_profile_avatar
    }
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(cornerRadius))
            .background(LocalIMusicExtras.current.cardElevated)
    ) {
        if (!artworkUri.isNullOrBlank()) {
            AsyncImage(
                model = artworkUri,
                contentDescription = stringResource(R.string.cd_album_art),
                contentScale = ContentScale.Crop,
                error = painterResource(fallbackRes),
                placeholder = painterResource(fallbackRes),
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Image(
                painter = painterResource(fallbackRes),
                contentDescription = stringResource(R.string.cd_album_art),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

/**
 * Mandatory live 2D / 3D / 4D / 8D audio mode selector pill row.
 */
@Composable
fun AudioModeSelectorStrip(
    activeMode: AudioMode,
    onSelectMode: (AudioMode) -> Unit,
    modifier: Modifier = Modifier,
    showLabel: Boolean = true
) {
    val ex = LocalIMusicExtras.current
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        if (showLabel) {
            Text(
                text = "ACTIVE MODE: ${activeMode.displayName.uppercase()}",
                style = MaterialTheme.typography.labelSmall.copy(
                    color = ex.accentCyan,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp
                ),
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(28.dp))
                .background(ex.cardBg.copy(alpha = 0.85f))
                .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(28.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            AudioMode.entries.forEach { mode ->
                val selected = mode == activeMode
                val bgBrush = if (selected) {
                    Brush.horizontalGradient(listOf(ex.accentPink, ex.accentPurple, ex.accentCyan))
                } else {
                    Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                }
                val textColor by animateColorAsState(
                    if (selected) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                    animationSpec = spring(),
                    label = "mode_text"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(bgBrush)
                        .clickable { onSelectMode(mode) }
                        .testTag("mode_btn_${mode.shortLabel.lowercase()}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = mode.shortLabel,
                        style = MaterialTheme.typography.titleSmall.copy(
                            color = textColor,
                            fontWeight = if (selected) FontWeight.ExtraBold else FontWeight.SemiBold
                        )
                    )
                }
            }
        }
    }
}

/**
 * Live audio-reactive neon spectrum visualizer driven by AudioVisualizerManager.
 */
@Composable
fun LiveSpectrumVisualizer(
    visualizerManager: AudioVisualizerManager,
    isPlaying: Boolean,
    modifier: Modifier = Modifier
) {
    val ex = LocalIMusicExtras.current
    var bands by remember { mutableStateOf(FloatArray(visualizerManager.bandCount) { 0.14f }) }

    LaunchedEffect(isPlaying, ex.animationsEnabled) {
        if (!ex.animationsEnabled) return@LaunchedEffect
        while (true) {
            bands = if (isPlaying) {
                visualizerManager.readBands().copyOf()
            } else {
                FloatArray(visualizerManager.bandCount) { 0.08f }
            }
            delay(50L)
        }
    }

    Canvas(modifier = modifier) {
        val count = bands.size
        if (count == 0) return@Canvas
        val gap = 4.dp.toPx()
        val barWidth = ((size.width - gap * (count - 1)) / count).coerceAtLeast(2f)
        val brush = Brush.horizontalGradient(listOf(ex.accentPink, ex.accentPurple, ex.accentCyan))
        for (i in 0 until count) {
            val v = bands[i].coerceIn(0.06f, 1f)
            val barH = size.height * v
            val x = i * (barWidth + gap)
            val y = (size.height - barH) * 0.5f
            drawRoundRect(
                brush = brush,
                topLeft = Offset(x, y),
                size = Size(barWidth, barH),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}

/**
 * Real-time spatial radar showing sound source azimuth orbiting the listener.
 */
@Composable
fun SpatialRadarVisualizer(
    activeMode: AudioMode,
    azimuthDeg: Float,
    intensity: Float,
    modifier: Modifier = Modifier
) {
    val ex = LocalIMusicExtras.current
    val pulseTransition = rememberInfiniteTransition(label = "radar_pulse")
    val pulse by pulseTransition.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(tween(1400, easing = LinearEasing), RepeatMode.Reverse),
        label = "pulse"
    )

    Canvas(modifier = modifier) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val maxR = size.minDimension * 0.44f

        // Concentric rings
        for (i in 1..3) {
            val r = maxR * (i / 3f)
            drawCircle(
                color = ex.accentPurple.copy(alpha = 0.25f + i * 0.08f),
                radius = r,
                center = Offset(cx, cy),
                style = Stroke(width = 1.5.dp.toPx())
            )
        }
        // Axes
        drawLine(ex.accentCyan.copy(alpha = 0.2f), Offset(cx - maxR, cy), Offset(cx + maxR, cy), 1.dp.toPx())
        drawLine(ex.accentCyan.copy(alpha = 0.2f), Offset(cx, cy - maxR), Offset(cx, cy + maxR), 1.dp.toPx())

        // Listener head in center
        drawCircle(
            brush = Brush.radialGradient(listOf(ex.accentPurple, ex.cardBg), Offset(cx, cy), 18.dp.toPx()),
            radius = 16.dp.toPx(),
            center = Offset(cx, cy)
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.85f),
            radius = 6.dp.toPx(),
            center = Offset(cx, cy)
        )

        // Active sound source orb(s)
        val rad = (azimuthDeg - 90f) * (PI / 180.0)
        val orbitR = maxR * (0.45f + intensity.coerceIn(0f, 1f) * 0.48f)
        val orbColor = when (activeMode) {
            AudioMode.STEREO_2D -> ex.accentCyan
            AudioMode.SPATIAL_3D -> ex.accentPurple
            AudioMode.IMMERSIVE_4D -> ex.accentPink
            AudioMode.BINAURAL_8D -> ex.accentCyan
        }

        if (activeMode == AudioMode.STEREO_2D) {
            // Classic L / R stereo monitors
            drawCircle(orbColor.copy(alpha = 0.35f), 16.dp.toPx(), Offset(cx - maxR * 0.72f, cy))
            drawCircle(orbColor, 8.dp.toPx(), Offset(cx - maxR * 0.72f, cy))
            drawCircle(orbColor.copy(alpha = 0.35f), 16.dp.toPx(), Offset(cx + maxR * 0.72f, cy))
            drawCircle(orbColor, 8.dp.toPx(), Offset(cx + maxR * 0.72f, cy))
        } else {
            val sx = cx + (cos(rad) * orbitR).toFloat()
            val sy = cy + (sin(rad) * orbitR).toFloat()
            // Orbit arc
            drawCircle(
                brush = Brush.sweepGradient(listOf(ex.accentPink, ex.accentPurple, ex.accentCyan, ex.accentPink)),
                radius = orbitR,
                center = Offset(cx, cy),
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
            )
            // Glowing source orb
            drawCircle(
                color = orbColor.copy(alpha = 0.30f),
                radius = 22.dp.toPx() * pulse,
                center = Offset(sx, sy)
            )
            drawCircle(
                color = orbColor,
                radius = 9.dp.toPx(),
                center = Offset(sx, sy)
            )
            drawCircle(Color.White, 3.5.dp.toPx(), Offset(sx, sy))
        }
    }
}

@Composable
fun SongListRow(
    song: Song,
    isCurrent: Boolean,
    isPlaying: Boolean,
    onClick: () -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null
) {
    val ex = LocalIMusicExtras.current
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .testTag("song_row_${song.id}"),
        color = if (isCurrent) ex.cardElevated.copy(alpha = 0.7f) else Color.Transparent,
        shape = RoundedCornerShape(14.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(contentAlignment = Alignment.Center) {
                AlbumArtImage(
                    artworkUri = song.artworkUri,
                    seedId = song.id,
                    modifier = Modifier.size(50.dp),
                    cornerRadius = 10.dp
                )
                if (isCurrent && isPlaying) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.Black.copy(alpha = 0.45f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.GraphicEq,
                            contentDescription = "Playing",
                            tint = ex.accentPink,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = song.title,
                    style = MaterialTheme.typography.titleSmall.copy(
                        color = if (isCurrent) ex.accentPink else MaterialTheme.colorScheme.onBackground,
                        fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${song.artist} • ${FormatUtils.formatDuration(song.durationMs)}",
                    style = MaterialTheme.typography.bodySmall.copy(
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (trailing != null) {
                trailing()
            } else {
                IconButton(
                    onClick = onMoreClick,
                    modifier = Modifier.testTag("song_more_${song.id}")
                ) {
                    Icon(
                        imageVector = Icons.Filled.MoreVert,
                        contentDescription = stringResource(R.string.cd_more_options),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun MiniPlayerBar(
    playbackState: PlaybackState,
    activeMode: AudioMode,
    onExpand: () -> Unit,
    onTogglePlay: () -> Unit,
    onNext: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val song = playbackState.currentSong ?: return
    val ex = LocalIMusicExtras.current
    val progress = if (playbackState.durationMs > 0L) {
        (playbackState.positionMs.toFloat() / playbackState.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .clickable(onClick = onExpand)
            .testTag("mini_player_bar"),
        shape = RoundedCornerShape(18.dp),
        color = ex.cardElevated.copy(alpha = 0.96f),
        border = BorderStroke(1.dp, ex.accentPurple.copy(alpha = 0.45f)),
        shadowElevation = 8.dp
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AlbumArtImage(
                    artworkUri = song.artworkUri,
                    seedId = song.id,
                    modifier = Modifier.size(44.dp),
                    cornerRadius = 10.dp
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = song.title,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = song.artist,
                            style = MaterialTheme.typography.bodySmall.copy(
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Spacer(Modifier.width(6.dp))
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(ex.accentPink.copy(alpha = 0.22f))
                                .padding(horizontal = 5.dp, vertical = 1.dp)
                        ) {
                            Text(
                                text = activeMode.shortLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = ex.accentPink,
                                    fontSize = 9.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                }
                IconButton(onClick = onTogglePlay, modifier = Modifier.testTag("mini_play_btn")) {
                    Icon(
                        imageVector = if (playbackState.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = if (playbackState.isPlaying) stringResource(R.string.cd_pause) else stringResource(R.string.cd_play),
                        tint = Color.White
                    )
                }
                IconButton(onClick = onNext, modifier = Modifier.testTag("mini_next_btn")) {
                    Icon(
                        imageVector = Icons.Filled.SkipNext,
                        contentDescription = stringResource(R.string.cd_next),
                        tint = Color.White
                    )
                }
                IconButton(onClick = onClose, modifier = Modifier.testTag("mini_close_btn")) {
                    Icon(
                        imageVector = Icons.Filled.Close,
                        contentDescription = stringResource(R.string.cd_close_player),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            // Thin glowing progress indicator
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.5.dp)
                    .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.35f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .height(2.5.dp)
                        .background(neonPrimaryBrush())
                )
            }
        }
    }
}

@Composable
fun IMusicBottomNavBar(
    currentRoute: String?,
    onNavigate: (String) -> Unit
) {
    val ex = LocalIMusicExtras.current
    val items = listOf(
        Triple(NavRoutes.HOME, stringResource(R.string.nav_home), Pair(Icons.Filled.Home, Icons.Outlined.Home)),
        Triple(NavRoutes.LIBRARY, stringResource(R.string.nav_library), Pair(Icons.Filled.LibraryMusic, Icons.Outlined.LibraryMusic)),
        Triple(NavRoutes.STUDIO, stringResource(R.string.nav_explore), Pair(Icons.Filled.Equalizer, Icons.Filled.Equalizer)),
        Triple(NavRoutes.PROFILE, stringResource(R.string.nav_profile), Pair(Icons.Filled.Person, Icons.Outlined.Person))
    )
    Surface(
        color = ex.secondaryBg.copy(alpha = 0.98f),
        tonalElevation = 8.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEach { (route, label, icons) ->
                    val selected = currentRoute == route
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .height(56.dp)
                            .clickable { onNavigate(route) }
                            .testTag("nav_$route"),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .background(
                                    if (selected) ex.accentPink.copy(alpha = 0.16f) else Color.Transparent
                                )
                                .padding(horizontal = 14.dp, vertical = 4.dp)
                        ) {
                            Icon(
                                imageVector = if (selected) icons.first else icons.second,
                                contentDescription = label,
                                tint = if (selected) ex.accentPink else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                color = if (selected) ex.accentPink else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            )
                        )
                    }
                }
            }
        }
    }
}

/**
 * Floating neon Share button requested by the user specification.
 */
@Composable
fun ShareFloatingButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ex = LocalIMusicExtras.current
    Box(
        modifier = modifier
            .size(52.dp)
            .clip(CircleShape)
            .background(Brush.linearGradient(listOf(ex.accentPink, ex.accentPurple)))
            .border(1.5.dp, Color.White.copy(alpha = 0.28f), CircleShape)
            .clickable(onClick = onClick)
            .testTag("share_floating_button"),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Filled.Share,
            contentDescription = stringResource(R.string.cd_share),
            tint = Color.White,
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
fun NeonGradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: (@Composable () -> Unit)? = null
) {
    Box(
        modifier = modifier
            .height(50.dp)
            .clip(RoundedCornerShape(25.dp))
            .background(neonPinkPurpleBrush())
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            if (leadingIcon != null) {
                leadingIcon()
                Spacer(Modifier.width(8.dp))
            }
            Text(
                text = text,
                style = MaterialTheme.typography.labelLarge.copy(
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            )
        }
    }
}

@Composable
fun NeonSliderRow(
    label: String,
    value: Float,
    valueText: String,
    onValueChange: (Float) -> Unit,
    modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f
) {
    val ex = LocalIMusicExtras.current
    Column(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onBackground)
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = ex.accentCyan,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
            )
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = Color.White,
                activeTrackColor = ex.accentPink,
                inactiveTrackColor = MaterialTheme.colorScheme.outline
            )
        )
    }
}

@Composable
fun EmptyStateCard(
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val ex = LocalIMusicExtras.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = ex.cardBg,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier.padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(ex.accentPurple.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.MusicNote,
                    contentDescription = null,
                    tint = ex.accentPink,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(Modifier.height(12.dp))
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium.copy(color = MaterialTheme.colorScheme.onSurfaceVariant)
            )
            if (actionLabel != null && onAction != null) {
                Spacer(Modifier.height(14.dp))
                Button(
                    onClick = onAction,
                    colors = ButtonDefaults.buttonColors(containerColor = ex.accentPink)
                ) {
                    Text(actionLabel)
                }
            }
        }
    }
}
