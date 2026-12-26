package com.itachi.assistant.ui.components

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
    val transition = rememberInfiniteTransition(label = "optical_orb")
    val durationMs = when (state) {
        AssistantVisualState.THINKING -> 1400
        AssistantVisualState.LISTENING, AssistantVisualState.SPEAKING -> 2400
        AssistantVisualState.OBSERVING -> 3200
        AssistantVisualState.WAITING_APPROVAL -> 5000
        AssistantVisualState.STOPPED -> 20000
        AssistantVisualState.IDLE -> 9000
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
        initialValue = 0.88f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = if (state == AssistantVisualState.THINKING) 650 else 1800),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_pulse"
    )

    val primaryColor = when (state) {
        AssistantVisualState.STOPPED -> Color(0xFF555568)
        AssistantVisualState.WAITING_APPROVAL -> ItachiColors.Warning
        else -> ItachiColors.Crimson
    }

    Canvas(modifier = modifier.size(size)) {
        val radius = this.size.minDimension / 2f
        val center = Offset(this.size.width / 2f, this.size.height / 2f)

        // Outer subtle glow
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(primaryColor.copy(alpha = 0.45f * pulse), Color.Transparent),
                center = center,
                radius = radius
            ),
            radius = radius,
            center = center
        )

        // Iris disc
        val irisRadius = radius * 0.78f
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(primaryColor.copy(alpha = 0.95f), primaryColor.copy(alpha = 0.45f)),
                center = center,
                radius = irisRadius
            ),
            radius = irisRadius,
            center = center
        )

        // Outer dark rim
        drawCircle(
            color = Color.Black,
            radius = irisRadius,
            center = center,
            style = Stroke(width = radius * 0.07f)
        )

        // Inner tracking ring
        val ringRadius = radius * 0.46f
        drawCircle(
            color = Color.Black.copy(alpha = 0.85f),
            radius = ringRadius,
            center = center,
            style = Stroke(width = radius * 0.045f)
        )

        // Three rotating optical nodes
        val rotationDeg = if (state == AssistantVisualState.STOPPED) 0f else angle
        rotate(degrees = rotationDeg, pivot = center) {
            for (i in 0 until 3) {
                val theta = Math.toRadians((i * 120).toDouble())
                val nodeCenter = Offset(
                    x = center.x + (ringRadius * cos(theta)).toFloat(),
                    y = center.y + (ringRadius * sin(theta)).toFloat()
                )
                drawCircle(
                    color = Color.Black,
                    radius = radius * 0.11f,
                    center = nodeCenter
                )
                // Small specular tail dot
                val tailTheta = Math.toRadians((i * 120 + 22).toDouble())
                val tailCenter = Offset(
                    x = center.x + (ringRadius * 1.03f * cos(tailTheta)).toFloat(),
                    y = center.y + (ringRadius * 1.03f * sin(tailTheta)).toFloat()
                )
                drawCircle(
                    color = Color.Black,
                    radius = radius * 0.045f,
                    center = tailCenter
                )
            }
        }

        // Pupil
        drawCircle(
            color = Color.Black,
            radius = radius * 0.18f * if (state == AssistantVisualState.THINKING) pulse else 1f,
            center = center
        )
    }
}
