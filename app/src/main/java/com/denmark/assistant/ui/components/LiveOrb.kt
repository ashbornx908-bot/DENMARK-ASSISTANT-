package com.denmark.assistant.ui.components

import androidx.compose.animation.animateFloatAsState
import androidx.compose.animation.animateFloat
import androidx.compose.animation.core.animateColorAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.repeatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.denmark.assistant.model.AssistantState
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

@Composable
fun LiveOrb(
    modifier: Modifier = Modifier,
    state: AssistantState,
    rmsLevel: Float,
    onClick: () -> Unit
) {
    val baseSize = 160.dp
    val pulseScale by animateFloatAsState(
        targetValue = when (state) {
            AssistantState.LISTENING -> 1.0f + (rmsLevel * 0.3f)
            AssistantState.SPEAKING -> 1.0f + (rmsLevel * 0.2f)
            AssistantState.THINKING -> 1.05f
            else -> 1.0f
        },
        animationSpec = tween(100)
    )

    val rotationAngle by animateFloatAsState(
        targetValue = when (state) {
            AssistantState.LISTENING -> 360f
            AssistantState.THINKING -> 180f
            AssistantState.SPEAKING -> 360f
            else -> 0f
        },
        animationSpec = infiniteRepeatable(
            animation = tween(4000, delayMillis = 0),
            repeatMode = androidx.compose.animation.core.RepeatMode.Restart
        )
    )

    val ringRotation by animateFloatAsState(
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(8000, delayMillis = 0),
            repeatMode = androidx.compose.animation.core.RepeatMode.Restart
        )
    )

    val innerRingRotation by animateFloatAsState(
        targetValue = -360f,
        animationSpec = infiniteRepeatable(
            animation = tween(6000, delayMillis = 0),
            repeatMode = androidx.compose.animation.core.RepeatMode.Restart
        )
    )

    val coreColor by animateColorAsState(
        targetValue = when (state) {
            AssistantState.LISTENING -> MaterialTheme.colorScheme.primary
            AssistantState.THINKING -> MaterialTheme.colorScheme.secondary
            AssistantState.SPEAKING -> MaterialTheme.colorScheme.tertiary
            AssistantState.ERROR -> MaterialTheme.colorScheme.error
            else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.6f)
        },
        animationSpec = tween(300)
    )

    val ringColor by animateColorAsState(
        targetValue = when (state) {
            AssistantState.LISTENING -> MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
            AssistantState.THINKING -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)
            AssistantState.SPEAKING -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f)
            AssistantState.ERROR -> MaterialTheme.colorScheme.error.copy(alpha = 0.4f)
            else -> MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
        },
        animationSpec = tween(300)
    )

    val particleOffsets = remember { mutableStateOf<List<Particle>>(generateParticles()) }
    
    Box(
        modifier = modifier
            .size(baseSize)
            .fillMaxWidth()
            .wrapContentSize(Alignment.Center)
            .clickable { onClick() }
    ) {
        Canvas(modifier = Modifier.size(baseSize)) {
            val centerX = size.width / 2f
            val centerY = size.height / 2f
            val radius = min(size.width, size.height) / 2f

            // Outer glow ring
            drawCircle(
                color = ringColor.copy(alpha = 0.15f),
                center = androidx.compose.ui.geometry.Offset(centerX, centerY),
                radius = radius * pulseScale * 1.1f,
                style = Stroke(width = 2.dp.toPx())
            )

            // Rotating outer ring
            rotate(degrees = ringRotation) {
                drawCircle(
                    color = ringColor,
                    center = androidx.compose.ui.geometry.Offset(centerX, centerY),
                    radius = radius * pulseScale * 0.95f,
                    style = Stroke(width = 1.5.dp.toPx())
                )
            }

            // Rotating inner ring (reverse)
            rotate(degrees = innerRingRotation) {
                drawCircle(
                    color = ringColor.copy(alpha = 0.7f),
                    center = androidx.compose.ui.geometry.Offset(centerX, centerY),
                    radius = radius * pulseScale * 0.75f,
                    style = Stroke(width = 1.dp.toPx())
                )
            }

            // Core orb
            drawCircle(
                color = coreColor,
                center = androidx.compose.ui.geometry.Offset(centerX, centerY),
                radius = radius * pulseScale * 0.5f
            )

            // Inner glow
            drawCircle(
                color = coreColor.copy(alpha = 0.3f),
                center = androidx.compose.ui.geometry.Offset(centerX, centerY),
                radius = radius * pulseScale * 0.65f,
                style = Stroke(width = 3.dp.toPx())
            )

            // State indicator particles
            if (state == AssistantState.LISTENING || state == AssistantState.SPEAKING) {
                drawParticles(centerX, centerY, radius * pulseScale)
            }

            // Thinking indicator - rotating dots
            if (state == AssistantState.THINKING) {
                drawThinkingDots(centerX, centerY, radius * pulseScale * 0.7f)
            }
        }

        // State label
        androidx.compose.foundation.layout.Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            contentAlignment = Alignment.BottomCenter
        ) {
            androidx.compose.material3.Text(
                text = getStateLabel(state),
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                fontSize = 12.sp,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Medium
            )
        }
    }
}

private data class Particle(
    val angle: Float,
    val distance: Float,
    val size: Float,
    val speed: Float,
    val alpha: Float
)

private fun generateParticles(): List<Particle> {
    return (0 until 12).map { i ->
        Particle(
            angle = (i * 360f / 12),
            distance = 0.7f + (i % 3 * 0.1f),
            size = 3f + (i % 4 * 1f),
            speed = 0.5f + (i % 5 * 0.1f),
            alpha = 0.3f + (i % 3 * 0.2f)
        )
    }
}

private fun Canvas.drawParticles(centerX: Float, centerY: Float, baseRadius: Float) {
    // Simplified particle drawing for performance
    val time = (System.currentTimeMillis() % 2000) / 2000f * 360f
    
    for (i in 0 until 8) {
        val angle = (i * 45f + time) * PI / 180f
        val distance = baseRadius * (0.7f + 0.3f * sin(time * 0.01f + i))
        val x = centerX + distance * cos(angle)
        val y = centerY + distance * sin(angle)
        val alpha = (0.4f + 0.4f * sin(time * 0.02f + i)).coerceIn(0.1f, 0.8f)
        
        drawCircle(
            color = MaterialTheme.colorScheme.primary.copy(alpha = alpha),
            center = androidx.compose.ui.geometry.Offset(x, y),
            radius = 3.dp.toPx()
        )
    }
}

private fun Canvas.drawThinkingDots(centerX: Float, centerY: Float, radius: Float) {
    val time = (System.currentTimeMillis() % 1500) / 1500f * 360f
    
    for (i in 0 until 3) {
        val angle = (i * 120f + time) * PI / 180f
        val x = centerX + radius * cos(angle)
        val y = centerY + radius * sin(angle)
        val alpha = (0.5f + 0.5f * sin(time * 0.03f + i * 2f)).coerceIn(0.3f, 1f)
        
        drawCircle(
            color = MaterialTheme.colorScheme.secondary.copy(alpha = alpha),
            center = androidx.compose.ui.geometry.Offset(x, y),
            radius = 5.dp.toPx()
        )
    }
}

private fun getStateLabel(state: AssistantState): String {
    return when (state) {
        AssistantState.IDLE -> "Ready"
        AssistantState.LISTENING -> "Listening…"
        AssistantState.THINKING -> "Thinking…"
        AssistantState.SPEAKING -> "Speaking…"
        AssistantState.ERROR -> "Error"
    }
}