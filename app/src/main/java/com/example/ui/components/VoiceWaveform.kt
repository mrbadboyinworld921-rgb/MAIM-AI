package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.dp
import com.example.ai.CoreState
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.CriticalCrimson
import com.example.ui.theme.HoloBlue
import com.example.ui.theme.TacticalAmber
import kotlin.math.abs
import kotlin.math.sin

@Composable
fun VoiceWaveform(
    coreState: CoreState,
    rmsLevel: Float,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "waveform")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1_100, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )

    val barColor = when (coreState) {
        CoreState.LISTENING -> ArcCyan
        CoreState.SPEAKING -> HoloBlue
        CoreState.THINKING -> ArcCyan.copy(alpha = 0.7f)
        CoreState.CONFIRMATION_PENDING -> TacticalAmber
        CoreState.ERROR -> CriticalCrimson
        CoreState.IDLE -> ArcCyan.copy(alpha = 0.35f)
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(34.dp)
    ) {
        val barCount = 29
        val spacing = 4.dp.toPx()
        val totalSpacing = spacing * (barCount - 1)
        val barWidth = ((size.width - totalSpacing) / barCount).coerceAtLeast(2.dp.toPx())
        val midY = size.height / 2f
        val centerIndex = barCount / 2f

        for (i in 0 until barCount) {
            val distanceFactor = 1f - (abs(i - centerIndex) / (centerIndex + 1f))
            val energy = when (coreState) {
                CoreState.LISTENING -> {
                    val live = 0.25f + (rmsLevel * 0.75f)
                    val wave = 0.55f + 0.45f * sin(phase * 1.4f + i * 0.55f)
                    live * wave * distanceFactor
                }
                CoreState.SPEAKING -> {
                    val wave = 0.4f + 0.6f * abs(sin(phase * 1.8f + i * 0.45f))
                    wave * distanceFactor
                }
                CoreState.THINKING -> {
                    val wave = 0.25f + 0.45f * abs(sin(phase * 2.1f + i * 0.35f))
                    wave * distanceFactor
                }
                else -> {
                    0.12f * distanceFactor + 0.06f
                }
            }

            val barHeight = (size.height * energy).coerceIn(3.dp.toPx(), size.height)
            val x = i * (barWidth + spacing)
            drawRoundRect(
                color = barColor,
                topLeft = Offset(x, midY - barHeight / 2f),
                size = Size(barWidth, barHeight),
                cornerRadius = CornerRadius(barWidth / 2f, barWidth / 2f)
            )
        }
    }
}
