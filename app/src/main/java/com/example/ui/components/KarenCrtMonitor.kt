package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.ExecutedStep
import com.example.model.KarenMood
import com.example.model.TaskStepStatus
import com.example.ui.theme.BioCyan
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CriticalCoral
import com.example.ui.theme.CrtGlass
import com.example.ui.theme.PhosphorLime
import com.example.ui.theme.SarcasticAmber
import com.example.ui.theme.SteelBezel
import com.example.ui.theme.SteelChassis
import com.example.ui.theme.SteelElevated
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

@Composable
fun KarenCrtMonitor(
    mood: KarenMood,
    audioLevel: Float,
    partialTranscript: String,
    activeSteps: List<ExecutedStep>,
    modifier: Modifier = Modifier,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "karen_crt_anim")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "wave_phase",
    )
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "led_pulse",
    )

    val traceColor = when (mood) {
        KarenMood.IDLE -> PhosphorLime
        KarenMood.LISTENING -> BioCyan
        KarenMood.THINKING, KarenMood.EXECUTING -> PhosphorLime
        KarenMood.SPEAKING -> PhosphorLime
        KarenMood.ANNOYED -> CriticalCoral
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        color = SteelChassis,
        border = BorderStroke(1.5.dp, SteelBezel),
        tonalElevation = 6.dp,
    ) {
        Column(
            modifier = Modifier
                .background(
                    Brush.verticalGradient(
                        listOf(SteelElevated, SteelChassis),
                    ),
                )
                .padding(12.dp),
        ) {
            // Recessed CRT Glass Bezel
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = true)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.radialGradient(
                            colors = listOf(
                                traceColor.copy(alpha = 0.09f),
                                CrtGlass,
                                Color(0xFF010A06),
                            ),
                        ),
                    )
                    .border(1.5.dp, BorderSubtle, RoundedCornerShape(14.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
            ) {
                // Live Oscilloscope & Scanlines Canvas
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val w = size.width
                    val h = size.height

                    // Subtle CRT scanlines
                    val scanStep = 6.dp.toPx()
                    var y = 0f
                    while (y < h) {
                        drawLine(
                            color = Color.Black.copy(alpha = 0.28f),
                            start = Offset(0f, y),
                            end = Offset(w, y),
                            strokeWidth = 1.dp.toPx(),
                        )
                        y += scanStep
                    }

                    // Faint oscilloscope reticle grid
                    drawLine(
                        color = traceColor.copy(alpha = 0.09f),
                        start = Offset(0f, h * 0.56f),
                        end = Offset(w, h * 0.56f),
                        strokeWidth = 1.dp.toPx(),
                    )
                    drawLine(
                        color = traceColor.copy(alpha = 0.07f),
                        start = Offset(w * 0.5f, 0f),
                        end = Offset(w * 0.5f, h),
                        strokeWidth = 1.dp.toPx(),
                    )

                    // Sarcastic CRT Eyes & Unimpressed Brows
                    val eyeY = h * 0.28f
                    val eyeRadius = (h * 0.055f).coerceIn(5.dp.toPx(), 10.dp.toPx())
                    val leftEyeX = w * 0.36f
                    val rightEyeX = w * 0.64f

                    // Brow angles reflect mood
                    val browTilt = when (mood) {
                        KarenMood.ANNOYED -> 7.dp.toPx()
                        KarenMood.THINKING, KarenMood.EXECUTING -> 4.dp.toPx()
                        KarenMood.LISTENING -> -3.dp.toPx()
                        else -> 3.dp.toPx()
                    }
                    drawLine(
                        color = traceColor.copy(alpha = 0.85f),
                        start = Offset(leftEyeX - eyeRadius * 1.9f, eyeY - eyeRadius * 1.7f - browTilt * 0.3f),
                        end = Offset(leftEyeX + eyeRadius * 1.8f, eyeY - eyeRadius * 1.5f + browTilt),
                        strokeWidth = 2.5.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                    drawLine(
                        color = traceColor.copy(alpha = 0.85f),
                        start = Offset(rightEyeX - eyeRadius * 1.8f, eyeY - eyeRadius * 1.5f + browTilt),
                        end = Offset(rightEyeX + eyeRadius * 1.9f, eyeY - eyeRadius * 1.7f - browTilt * 0.3f),
                        strokeWidth = 2.5.dp.toPx(),
                        cap = StrokeCap.Round,
                    )

                    // Half-lidded glowing CRT eyes
                    val eyeHeight = when (mood) {
                        KarenMood.LISTENING -> eyeRadius * 1.3f
                        KarenMood.IDLE -> eyeRadius * 0.7f
                        else -> eyeRadius
                    }
                    drawOval(
                        color = traceColor.copy(alpha = 0.24f),
                        topLeft = Offset(leftEyeX - eyeRadius * 1.4f, eyeY - eyeHeight),
                        size = androidx.compose.ui.geometry.Size(eyeRadius * 2.8f, eyeHeight * 2f),
                    )
                    drawOval(
                        color = traceColor.copy(alpha = 0.24f),
                        topLeft = Offset(rightEyeX - eyeRadius * 1.4f, eyeY - eyeHeight),
                        size = androidx.compose.ui.geometry.Size(eyeRadius * 2.8f, eyeHeight * 2f),
                    )
                    drawLine(
                        color = traceColor,
                        start = Offset(leftEyeX - eyeRadius * 1.2f, eyeY),
                        end = Offset(leftEyeX + eyeRadius * 1.2f, eyeY),
                        strokeWidth = 3.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                    drawLine(
                        color = traceColor,
                        start = Offset(rightEyeX - eyeRadius * 1.2f, eyeY),
                        end = Offset(rightEyeX + eyeRadius * 1.2f, eyeY),
                        strokeWidth = 3.dp.toPx(),
                        cap = StrokeCap.Round,
                    )

                    // Karen's Iconic Oscilloscope Waveform Mouth
                    val mouthCenterY = h * 0.58f
                    val baseAmp = when (mood) {
                        KarenMood.IDLE -> h * 0.03f
                        KarenMood.LISTENING -> (h * 0.07f) + (audioLevel.coerceIn(0f, 1f) * h * 0.19f)
                        KarenMood.THINKING, KarenMood.EXECUTING -> h * 0.12f
                        KarenMood.SPEAKING -> h * 0.17f
                        KarenMood.ANNOYED -> h * 0.11f
                    }

                    val path = Path()
                    val points = 72
                    val startX = w * 0.08f
                    val spanW = w * 0.84f
                    for (i in 0..points) {
                        val t = i / points.toFloat()
                        val x = startX + t * spanW
                        // Taper amplitude cleanly at both edges
                        val envelope = sin(t * PI).toFloat()
                        val wave = when (mood) {
                            KarenMood.IDLE -> {
                                sin(t * 2f * PI.toFloat() + phase) * 0.5f
                            }
                            KarenMood.LISTENING -> {
                                sin(t * 8f * PI.toFloat() + phase * 2f) * 0.7f +
                                    sin(t * 16f * PI.toFloat() - phase) * 0.3f
                            }
                            KarenMood.THINKING, KarenMood.EXECUTING -> {
                                val saw = ((t * 6f + phase / (2f * PI.toFloat())) % 1f) * 2f - 1f
                                saw * 0.8f
                            }
                            KarenMood.SPEAKING -> {
                                val mod = 0.55f + 0.45f * abs(sin(phase * 1.8f + t * 4f))
                                (sin(t * 10f * PI.toFloat() + phase * 3f) * 0.65f +
                                    sin(t * 22f * PI.toFloat() - phase * 2f) * 0.35f) * mod
                            }
                            KarenMood.ANNOYED -> {
                                val jagged = if ((i + (phase * 4).toInt()) % 2 == 0) 1f else -1f
                                jagged * 0.75f
                            }
                        }
                        val py = mouthCenterY + wave * baseAmp * envelope
                        if (i == 0) path.moveTo(x, py) else path.lineTo(x, py)
                    }

                    // Phosphor outer bloom + crisp inner core
                    drawPath(
                        path = path,
                        color = traceColor.copy(alpha = 0.28f),
                        style = Stroke(width = 8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                    )
                    drawPath(
                        path = path,
                        color = traceColor,
                        style = Stroke(width = 2.8.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                    )
                }

                // Top-left Mood Telemetry Tag inside CRT
                Row(
                    modifier = Modifier.align(Alignment.TopStart),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(traceColor.copy(alpha = pulse)),
                    )
                    Text(
                        text = mood.label,
                        style = MaterialTheme.typography.labelSmall,
                        color = traceColor,
                    )
                }

                // Bottom Overlay inside CRT: live partial transcript or active autonomous step
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    AnimatedVisibility(visible = partialTranscript.isNotBlank()) {
                        Surface(
                            color = SteelChassis.copy(alpha = 0.85f),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, BioCyan.copy(alpha = 0.5f)),
                        ) {
                            Text(
                                text = "\"$partialTranscript\"",
                                style = MaterialTheme.typography.bodySmall,
                                color = BioCyan,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }

                    val runningStep = activeSteps.firstOrNull { it.status == TaskStepStatus.RUNNING }
                        ?: activeSteps.lastOrNull()
                    AnimatedVisibility(visible = runningStep != null) {
                        if (runningStep != null) {
                            Surface(
                                color = SteelChassis.copy(alpha = 0.9f),
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, SarcasticAmber.copy(alpha = 0.6f)),
                            ) {
                                Text(
                                    text = "EXEC [${activeSteps.count { it.status == TaskStepStatus.SUCCEEDED }}/${activeSteps.size}]: ${runningStep.summary}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = SarcasticAmber,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            // Brushed Metallic Monitor Chin with Speaker Vents & Model Badge
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    repeat(6) {
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height(10.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(Color(0xFF07110C)),
                        )
                    }
                }

                Text(
                    text = "W.I.F.E. // MODEL K-4R3N",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(if (mood == KarenMood.ANNOYED) CriticalCoral else PhosphorLime),
                    )
                    Text(
                        text = "PWR",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
