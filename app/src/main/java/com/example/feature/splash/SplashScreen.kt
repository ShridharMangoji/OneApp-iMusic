package com.example.feature.splash

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.ui.theme.AccentCyan
import com.example.ui.theme.AccentPink
import com.example.ui.theme.AccentPurple
import com.example.ui.theme.BgMidnight
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.sin

@Composable
fun SplashScreen(onFinished: () -> Unit) {
    var progress by remember { mutableFloatStateOf(0f) }

    val transition = rememberInfiniteTransition(label = "splash")
    val pulse by transition.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(tween(1100, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "pulse"
    )
    val wavePhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 6.283f,
        animationSpec = infiniteRepeatable(tween(1600), RepeatMode.Restart),
        label = "wave"
    )

    LaunchedEffect(Unit) {
        val steps = 30
        for (i in 1..steps) {
            progress = i.toFloat() / steps
            delay(48L)
        }
        delay(120L)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(AccentPurple.copy(alpha = 0.35f), AccentPink.copy(alpha = 0.12f), BgMidnight),
                    radius = 900f
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = stringResource(R.string.brand_parent),
                style = MaterialTheme.typography.titleMedium.copy(
                    color = Color.White.copy(alpha = 0.85f),
                    letterSpacing = 6.sp,
                    fontWeight = FontWeight.Bold
                )
            )
            Spacer(Modifier.height(28.dp))

            // Glowing logo emblem
            Box(
                modifier = Modifier
                    .size(168.dp)
                    .scale(pulse)
                    .clip(CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(R.drawable.ic_imusic_logo),
                    contentDescription = stringResource(R.string.app_name),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Spacer(Modifier.height(28.dp))
            Text(
                text = stringResource(R.string.brand_parent),
                style = MaterialTheme.typography.labelLarge.copy(
                    color = Color.White.copy(alpha = 0.72f),
                    letterSpacing = 4.sp
                )
            )
            Text(
                text = stringResource(R.string.brand_product),
                style = MaterialTheme.typography.displayLarge.copy(
                    fontSize = 48.sp,
                    fontStyle = FontStyle.Italic,
                    fontWeight = FontWeight.ExtraBold,
                    brush = Brush.horizontalGradient(listOf(AccentPink, Color.White, AccentCyan))
                )
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = stringResource(R.string.tagline),
                style = MaterialTheme.typography.bodyLarge.copy(
                    color = Color.White.copy(alpha = 0.82f),
                    letterSpacing = 1.sp
                )
            )

            Spacer(Modifier.height(34.dp))

            // Animated neon waveform
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
            ) {
                val barCount = 32
                val gap = 4.dp.toPx()
                val bw = ((size.width - gap * (barCount - 1)) / barCount).coerceAtLeast(2f)
                val brush = Brush.horizontalGradient(listOf(AccentPink, AccentPurple, AccentCyan))
                for (i in 0 until barCount) {
                    val centerFactor = 1f - abs((i - barCount / 2f) / (barCount / 2f))
                    val osc = (0.35f + 0.65f * abs(sin(wavePhase + i * 0.42f)))
                    val bh = (size.height * centerFactor * osc).coerceAtLeast(4.dp.toPx())
                    val x = i * (bw + gap)
                    drawRoundRect(
                        brush = brush,
                        topLeft = Offset(x, (size.height - bh) / 2f),
                        size = Size(bw, bh),
                        cornerRadius = CornerRadius(bw / 2f, bw / 2f)
                    )
                }
            }

            Spacer(Modifier.height(28.dp))

            // Sleek gradient loading bar
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.75f)
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Color.White.copy(alpha = 0.14f))
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress)
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(Brush.horizontalGradient(listOf(AccentPink, AccentPurple, AccentCyan)))
                )
            }
            Spacer(Modifier.height(10.dp))
            Text(
                text = "Initializing Spatial Audio Engine…",
                style = MaterialTheme.typography.bodySmall.copy(color = Color.White.copy(alpha = 0.65f))
            )
        }
    }
}
