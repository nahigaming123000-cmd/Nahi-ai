package com.example.ui.components

import android.provider.Settings
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.domain.model.AssistantMode
import com.example.ui.theme.LocalNahiColors
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun rememberReducedMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        try {
            val scale = Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            )
            scale == 0f
        } catch (_: Exception) {
            false
        }
    }
}

@Composable
fun NahiOrb(
    mode: AssistantMode,
    rmsLevel: Float = 0f,
    modifier: Modifier = Modifier,
    size: Dp = 210.dp,
    animateWhenVisible: Boolean = true
) {
    val colors = LocalNahiColors.current
    val reducedMotion = rememberReducedMotion()
    val shouldAnimate = animateWhenVisible && !reducedMotion

    val smoothedRms by animateFloatAsState(
        targetValue = if (mode == AssistantMode.LISTENING) rmsLevel.coerceIn(0f, 1f) else 0f,
        animationSpec = spring(stiffness = 450f, dampingRatio = 0.7f),
        label = "orb_rms"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "nahi_orb_motion")

    val breathPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (mode) {
                    AssistantMode.LISTENING -> 1100
                    AssistantMode.SPEAKING -> 950
                    AssistantMode.PROCESSING -> 1400
                    AssistantMode.ERROR -> 1600
                    AssistantMode.IDLE -> 3200
                },
                easing = FastOutSlowInEasing
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_breath"
    )

    val rotationDegrees by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (mode) {
                    AssistantMode.PROCESSING -> 2200
                    AssistantMode.LISTENING -> 4200
                    AssistantMode.SPEAKING -> 3200
                    else -> 9000
                },
                easing = LinearEasing
            ),
            repeatMode = RepeatMode.Restart
        ),
        label = "orb_rotation"
    )

    val activeBreath = if (shouldAnimate) breathPhase else 0.35f
    val activeRotation = if (shouldAnimate) rotationDegrees else 0f

    val primaryColor = when (mode) {
        AssistantMode.LISTENING -> colors.cyanActive
        AssistantMode.PROCESSING -> colors.blueAccent
        AssistantMode.SPEAKING -> colors.purpleAccent
        AssistantMode.ERROR -> colors.error
        AssistantMode.IDLE -> colors.purpleAccent
    }
    val secondaryColor = when (mode) {
        AssistantMode.LISTENING -> colors.blueAccent
        AssistantMode.PROCESSING -> colors.purpleAccent
        AssistantMode.SPEAKING -> colors.cyanActive
        AssistantMode.ERROR -> colors.purpleAccent
        AssistantMode.IDLE -> colors.blueAccent
    }

    val stateDescription = when (mode) {
        AssistantMode.IDLE -> "NAHI AI orb idle and ready"
        AssistantMode.LISTENING -> "NAHI AI orb actively listening"
        AssistantMode.PROCESSING -> "NAHI AI orb thinking"
        AssistantMode.SPEAKING -> "NAHI AI orb speaking response"
        AssistantMode.ERROR -> "NAHI AI orb error state"
    }

    Box(
        modifier = modifier
            .size(size)
            .semantics { contentDescription = stateDescription },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(this.size.width / 2f, this.size.height / 2f)
            val maxRadius = this.size.minDimension / 2f

            // Outer diffused radial aura (no heavy GPU blur needed)
            val auraScale = when (mode) {
                AssistantMode.LISTENING -> 0.88f + (smoothedRms * 0.12f) + (activeBreath * 0.05f)
                AssistantMode.SPEAKING -> 0.86f + (activeBreath * 0.10f)
                else -> 0.82f + (activeBreath * 0.06f)
            }
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        primaryColor.copy(alpha = 0.38f),
                        secondaryColor.copy(alpha = 0.16f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = maxRadius * auraScale
                ),
                radius = maxRadius * auraScale,
                center = center
            )

            // Expanding rings for Listening / Speaking
            if (mode == AssistantMode.LISTENING || mode == AssistantMode.SPEAKING) {
                val ring1Radius = maxRadius * (0.64f + activeBreath * 0.22f + smoothedRms * 0.08f)
                val ring2Radius = maxRadius * (0.72f + ((1f - activeBreath) * 0.18f))
                drawCircle(
                    color = primaryColor.copy(alpha = 0.36f * (1f - activeBreath * 0.6f)),
                    radius = ring1Radius,
                    center = center,
                    style = Stroke(width = 2.5.dp.toPx())
                )
                drawCircle(
                    color = secondaryColor.copy(alpha = 0.24f),
                    radius = ring2Radius,
                    center = center,
                    style = Stroke(width = 1.5.dp.toPx())
                )
            }

            // Rotating orbital gradient arcs
            rotate(degrees = activeRotation, pivot = center) {
                val arcRadius = maxRadius * 0.64f
                drawArc(
                    brush = Brush.sweepGradient(
                        colors = listOf(
                            primaryColor.copy(alpha = 0.9f),
                            secondaryColor.copy(alpha = 0.45f),
                            Color.Transparent,
                            primaryColor.copy(alpha = 0.9f)
                        ),
                        center = center
                    ),
                    startAngle = 0f,
                    sweepAngle = if (mode == AssistantMode.PROCESSING) 260f else 190f,
                    useCenter = false,
                    topLeft = Offset(center.x - arcRadius, center.y - arcRadius),
                    size = Size(arcRadius * 2f, arcRadius * 2f),
                    style = Stroke(
                        width = if (mode == AssistantMode.PROCESSING) 4.dp.toPx() else 2.5.dp.toPx(),
                        cap = StrokeCap.Round
                    )
                )
            }

            // Secondary counter-rotating ring during processing
            if (mode == AssistantMode.PROCESSING) {
                rotate(degrees = -activeRotation * 1.3f, pivot = center) {
                    val innerArc = maxRadius * 0.54f
                    drawArc(
                        color = colors.cyanActive.copy(alpha = 0.75f),
                        startAngle = 40f,
                        sweepAngle = 140f,
                        useCenter = false,
                        topLeft = Offset(center.x - innerArc, center.y - innerArc),
                        size = Size(innerArc * 2f, innerArc * 2f),
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }

            // Core glowing sphere
            val coreScale = when (mode) {
                AssistantMode.LISTENING -> 0.46f + (smoothedRms * 0.08f) + (activeBreath * 0.03f)
                AssistantMode.SPEAKING -> 0.46f + (activeBreath * 0.05f)
                else -> 0.45f + (activeBreath * 0.025f)
            }
            val coreRadius = maxRadius * coreScale

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.White.copy(alpha = 0.92f),
                        primaryColor,
                        secondaryColor.copy(alpha = 0.92f)
                    ),
                    center = Offset(center.x - coreRadius * 0.22f, center.y - coreRadius * 0.22f),
                    radius = coreRadius * 1.25f
                ),
                radius = coreRadius,
                center = center
            )

            // Crisp inner specular rim
            drawCircle(
                color = Color.White.copy(alpha = 0.28f),
                radius = coreRadius * 0.94f,
                center = center,
                style = Stroke(width = 1.2.dp.toPx())
            )
        }
    }
}

@Composable
fun NahiWaveformBar(
    isActive: Boolean,
    isListeningMode: Boolean,
    rmsLevel: Float = 0f,
    barCount: Int = 22,
    modifier: Modifier = Modifier
) {
    val colors = LocalNahiColors.current
    val reducedMotion = rememberReducedMotion()
    val infiniteTransition = rememberInfiniteTransition(label = "waveform")
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )

    val phase = if (isActive && !reducedMotion) wavePhase else 0f
    val barColor = if (isListeningMode) colors.cyanActive else colors.purpleAccent

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (i in 0 until barCount) {
            val ratio = if (isActive) {
                val harmonic = (sin(phase + i * 0.55f) + 1f) / 2f
                val envelope = sin((i.toFloat() / (barCount - 1)) * PI).toFloat().coerceAtLeast(0.25f)
                val amplitudeBoost = if (isListeningMode) (0.35f + rmsLevel * 0.65f) else 0.85f
                (0.18f + harmonic * 0.82f * envelope * amplitudeBoost).coerceIn(0.15f, 1f)
            } else {
                0.15f
            }

            Canvas(
                modifier = Modifier
                    .size(width = 4.dp, height = 40.dp)
            ) {
                val barHeight = this.size.height * ratio
                val top = (this.size.height - barHeight) / 2f
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(barColor, colors.blueAccent)
                    ),
                    topLeft = Offset(0f, top),
                    size = Size(this.size.width, barHeight),
                    cornerRadius = CornerRadius(this.size.width / 2f)
                )
            }
        }
    }
}
