package com.itachi.assistant.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.itachi.assistant.core.model.AssistantVisualState
import com.itachi.assistant.ui.theme.ItachiColors
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun SharinganOrb(
    state: AssistantVisualState,
    size: Dp = 72.dp,
    modifier: Modifier = Modifier
) {
    val transition = rememberInfiniteTransition(label = "sharingan_orb")
    val isActiveFast = state == AssistantVisualState.THINKING || state == AssistantVisualState.PROCESSING
    val isStopped = state == AssistantVisualState.STOPPED

    val durationMs = when (state) {
        AssistantVisualState.THINKING -> 1600
        AssistantVisualState.PROCESSING -> 1200
        AssistantVisualState.LISTENING, AssistantVisualState.SPEAKING -> 2600
        AssistantVisualState.OBSERVING -> 3600
        AssistantVisualState.ONLINE -> 7500
        AssistantVisualState.WAITING_APPROVAL -> 5200
        AssistantVisualState.ERROR -> 4000
        AssistantVisualState.OFFLINE -> 18000
        AssistantVisualState.STOPPED -> 20000
        AssistantVisualState.IDLE -> 10000
    }

    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = durationMs, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "orb_rotation"
    )

    val pulse by transition.animateFloat(
        initialValue = if (isActiveFast) 0.85f else 0.92f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (isActiveFast) 700 else 2200),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_pulse"
    )

    val targetColor = when (state) {
        AssistantVisualState.STOPPED -> Color(0xFF475569)
        AssistantVisualState.OFFLINE -> ItachiColors.Offline
        AssistantVisualState.WAITING_APPROVAL -> ItachiColors.Warning
        AssistantVisualState.ERROR -> ItachiColors.CrimsonGlow
        AssistantVisualState.ONLINE -> ItachiColors.Crimson
        AssistantVisualState.PROCESSING, AssistantVisualState.THINKING -> ItachiColors.CrimsonGlow
        else -> ItachiColors.Crimson
    }

    val primaryColor by animateColorAsState(
        targetValue = targetColor,
        animationSpec = tween(durationMillis = 350),
        label = "orb_color"
    )

    val rimAccent = when (state) {
        AssistantVisualState.ONLINE -> ItachiColors.Success.copy(alpha = 0.55f)
        AssistantVisualState.WAITING_APPROVAL -> ItachiColors.Warning.copy(alpha = 0.65f)
        AssistantVisualState.ERROR -> ItachiColors.Error.copy(alpha = 0.8f)
        AssistantVisualState.OFFLINE, AssistantVisualState.STOPPED -> ItachiColors.Outline
        else -> ItachiColors.PurpleAccent.copy(alpha = 0.35f)
    }

    Canvas(
        modifier = modifier
            .size(size)
            .semantics {
                contentDescription = "ITACHI optical indicator, state ${state.name}"
            }
    ) {
        val radius = this.size.minDimension / 2f
        val center = Offset(this.size.width / 2f, this.size.height / 2f)

        // Outer ambient crimson glow
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    primaryColor.copy(alpha = if (isStopped) 0.12f else 0.42f * pulse),
                    Color.Transparent
                ),
                center = center,
                radius = radius
            ),
            radius = radius,
            center = center
        )

        // Subtle outer status halo ring
        drawCircle(
            color = rimAccent,
            radius = radius * 0.89f,
            center = center,
            style = Stroke(width = radius * 0.028f)
        )

        // Iris disc
        val irisRadius = radius * 0.77f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    primaryColor.copy(alpha = if (isStopped) 0.4f else 0.96f),
                    ItachiColors.CrimsonDark.copy(alpha = if (isStopped) 0.25f else 0.7f),
                    Color.Black
                ),
                center = center,
                radius = irisRadius
            ),
            radius = irisRadius,
            center = center
        )

        // Outer dark iris rim
        drawCircle(
            color = Color.Black,
            radius = irisRadius,
            center = center,
            style = Stroke(width = radius * 0.065f)
        )

        // Inner tracking ring
        val ringRadius = radius * 0.47f
        drawCircle(
            color = Color.Black.copy(alpha = 0.88f),
            radius = ringRadius,
            center = center,
            style = Stroke(width = radius * 0.04f)
        )

        // Three rotating Sharingan-inspired optical nodes
        val rotationDeg = if (isStopped) 0f else angle
        rotate(degrees = rotationDeg, pivot = center) {
            for (i in 0 until 3) {
                val theta = Math.toRadians((i * 120).toDouble())
                val nodeCenter = Offset(
                    x = center.x + (ringRadius * cos(theta)).toFloat(),
                    y = center.y + (ringRadius * sin(theta)).toFloat()
                )
                drawCircle(
                    color = Color.Black,
                    radius = radius * 0.105f,
                    center = nodeCenter
                )
                val tailTheta = Math.toRadians((i * 120 + 23).toDouble())
                val tailCenter = Offset(
                    x = center.x + (ringRadius * 1.03f * cos(tailTheta)).toFloat(),
                    y = center.y + (ringRadius * 1.03f * sin(tailTheta)).toFloat()
                )
                drawCircle(
                    color = Color.Black,
                    radius = radius * 0.042f,
                    center = tailCenter
                )
            }
        }

        // Pupil
        drawCircle(
            color = Color.Black,
            radius = radius * 0.175f * if (isActiveFast) pulse else 1f,
            center = center
        )
        // Minimal optical glint
        if (!isStopped) {
            drawCircle(
                color = Color.White.copy(alpha = 0.28f),
                radius = radius * 0.05f,
                center = Offset(center.x - radius * 0.22f, center.y - radius * 0.22f)
            )
        }
    }
}
