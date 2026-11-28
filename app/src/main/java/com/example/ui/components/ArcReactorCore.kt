package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ai.CoreState
import com.example.ui.theme.ArcCyan
import com.example.ui.theme.CriticalCrimson
import com.example.ui.theme.HoloBlue
import com.example.ui.theme.IceWhite
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.TacticalAmber
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun ArcReactorCore(
    coreState: CoreState,
    rmsLevel: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    coreSize: Dp = 188.dp
) {
    val description = stringResource(R.string.cd_arc_reactor)
    val infiniteTransition = rememberInfiniteTransition(label = "arc_reactor")

    val slowRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "outer_rotation"
    )

    val fastRotation by infiniteTransition.animateFloat(
        initialValue = 360f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4_200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "inner_rotation"
    )

    val pulseScale by infiniteTransition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1_400),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    val primaryGlow by animateColorAsState(
        targetValue = when (coreState) {
            CoreState.IDLE -> ArcCyan
            CoreState.LISTENING -> Color(0xFF40F3FF)
            CoreState.THINKING -> HoloBlue
            CoreState.SPEAKING -> Color(0xFF18FFFF)
            CoreState.CONFIRMATION_PENDING -> TacticalAmber
            CoreState.ERROR -> CriticalCrimson
        },
        animationSpec = tween(250),
        label = "core_color"
    )

    val reactiveBoost by animateFloatAsState(
        targetValue = when (coreState) {
            CoreState.LISTENING -> 0.14f + (rmsLevel * 0.22f)
            CoreState.SPEAKING -> 0.16f
            CoreState.THINKING -> 0.12f
            else -> 0f
        },
        animationSpec = spring(),
        label = "reactive_boost"
    )

    val statusText = when (coreState) {
        CoreState.IDLE -> "STANDBY"
        CoreState.LISTENING -> "LISTENING"
        CoreState.THINKING -> "PROCESSING"
        CoreState.SPEAKING -> "VOCALIZING"
        CoreState.CONFIRMATION_PENDING -> "AUTH REQ"
        CoreState.ERROR -> "FAULT"
    }

    Box(
        modifier = modifier
            .size(coreSize)
            .minimumInteractiveComponentSize()
            .clip(CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(bounded = true, color = primaryGlow),
                role = Role.Button,
                onClick = onClick
            )
            .semantics { contentDescription = "$description - $statusText" }
            .testTag("arc_reactor_core"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val maxR = size.minDimension / 2f

            // Ambient radial reactor aura
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryGlow.copy(alpha = 0.28f + reactiveBoost),
                        primaryGlow.copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = maxR
                ),
                radius = maxR,
                center = center
            )

            // Outer precision tick dial
            val tickRadius = maxR * 0.90f
            for (i in 0 until 36) {
                val angleRad = Math.toRadians((i * 10.0))
                val len = if (i % 3 == 0) 9.dp.toPx() else 4.dp.toPx()
                val start = Offset(
                    center.x + (tickRadius - len) * cos(angleRad).toFloat(),
                    center.y + (tickRadius - len) * sin(angleRad).toFloat()
                )
                val end = Offset(
                    center.x + tickRadius * cos(angleRad).toFloat(),
                    center.y + tickRadius * sin(angleRad).toFloat()
                )
                drawLine(
                    color = primaryGlow.copy(alpha = if (i % 3 == 0) 0.75f else 0.28f),
                    start = start,
                    end = end,
                    strokeWidth = if (i % 3 == 0) 2.dp.toPx() else 1.dp.toPx()
                )
            }

            // Segmented outer rotating arc ring
            val outerSpeed = if (coreState == CoreState.THINKING) fastRotation * 1.4f else slowRotation
            rotate(degrees = outerSpeed, pivot = center) {
                val r = maxR * 0.74f
                val arcSize = Size(r * 2, r * 2)
                val topLeft = Offset(center.x - r, center.y - r)
                for (seg in 0 until 4) {
                    drawArc(
                        color = primaryGlow.copy(alpha = 0.85f),
                        startAngle = seg * 90f + 10f,
                        sweepAngle = 62f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }

            // Inner counter-rotating ring
            rotate(degrees = fastRotation, pivot = center) {
                val r = maxR * 0.56f
                val arcSize = Size(r * 2, r * 2)
                val topLeft = Offset(center.x - r, center.y - r)
                for (seg in 0 until 6) {
                    drawArc(
                        color = HoloBlue.copy(alpha = 0.9f),
                        startAngle = seg * 60f + 8f,
                        sweepAngle = 38f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Butt)
                    )
                }
            }

            // Central dark containment ring + glowing energy nucleus
            val nucleusRadius = maxR * 0.36f * (pulseScale + reactiveBoost * 0.35f)
            drawCircle(
                color = ObsidianVoid,
                radius = maxR * 0.40f,
                center = center
            )
            drawCircle(
                color = primaryGlow.copy(alpha = 0.8f),
                radius = maxR * 0.40f,
                center = center,
                style = Stroke(width = 1.5.dp.toPx())
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        IceWhite.copy(alpha = 0.92f),
                        primaryGlow.copy(alpha = 0.72f),
                        primaryGlow.copy(alpha = 0.15f)
                    ),
                    center = center,
                    radius = nucleusRadius
                ),
                radius = nucleusRadius,
                center = center
            )
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = "MAIM",
                style = MaterialTheme.typography.labelLarge,
                color = ObsidianVoid
            )
            Spacer(modifier = Modifier.height(1.dp))
            Text(
                text = statusText,
                style = MaterialTheme.typography.labelSmall,
                color = ObsidianVoid.copy(alpha = 0.85f)
            )
        }
    }
}
