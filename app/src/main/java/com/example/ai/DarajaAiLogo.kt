package com.example.ai

import androidx.compose.animation.core.CubicBezierEasing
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
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.components.rememberReducedMotion
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val StarRotateEasing = CubicBezierEasing(0.65f, 0f, 0.35f, 1f)

/**
 * Native Jetpack Compose vector recreation of the animated **Daraja AI** squircle logo.
 * Strictly reserved for the Daraja AI section (Home AI entry card, AI screen header/empty state,
 * and the Daraja AI spotlight dialog) — does not replace the main Daraja app logo elsewhere.
 */
@Composable
fun DarajaAiLogo(
    modifier: Modifier = Modifier,
    size: Dp = 54.dp,
    animate: Boolean = true
) {
    val reducedMotion = rememberReducedMotion()
    val shouldAnimate = animate && !reducedMotion
    val cornerRadius = size * 0.26f
    val shape = RoundedCornerShape(cornerRadius)

    // Base continuous clock in [0f, 1f) over 1800ms for staggered steps, stars, and glow pulse.
    val cycle1800: Float
    // Linear comet trail clock in [0f, 1f) over 1200ms.
    val cometClock: Float

    if (shouldAnimate) {
        val infinite = rememberInfiniteTransition(label = "daraja_ai_logo")
        val p1800 by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1800, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "daraja_ai_logo_cycle"
        )
        val p1200 by infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1200, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "daraja_ai_logo_comet"
        )
        cycle1800 = p1800
        cometClock = p1200
    } else {
        cycle1800 = 0.22f
        cometClock = 0.42f
    }

    // Pre-build normalized 4-point sparkle star path & comet Bézier path once.
    val starUnitPath = remember {
        Path().apply {
            moveTo(0f, -1f)
            quadraticTo(0.14f, -0.14f, 1f, 0f)
            quadraticTo(0.14f, 0.14f, 0f, 1f)
            quadraticTo(-0.14f, 0.14f, -1f, 0f)
            quadraticTo(-0.14f, -0.14f, 0f, -1f)
            close()
        }
    }
    val cometRawPath = remember {
        Path().apply {
            moveTo(30f, 122f)
            cubicTo(55f, 50f, 90f, 40f, 148f, 50f)
        }
    }
    val cometMeasure = remember { PathMeasure() }
    val cometSegment = remember { Path() }
    val cometWrapSegment = remember { Path() }

    Box(
        modifier = modifier
            .size(size)
            .shadow(
                elevation = (size.value * 0.16f).coerceIn(3f, 14f).dp,
                shape = shape,
                ambientColor = Color(0xFF3EE6A0).copy(alpha = 0.35f),
                spotColor = Color(0xFF3EE6A0).copy(alpha = 0.35f)
            )
            .clip(shape)
            .background(
                Brush.linearGradient(
                    0.0f to Color(0xFF2C5F4E),
                    0.45f to Color(0xFF0E2A22),
                    1.0f to Color(0xFF0A1F19),
                    start = Offset(0f, 0f),
                    end = Offset(160f, 280f) // ~150° diagonal fallback under Canvas
                )
            )
            .border(
                BorderStroke(
                    width = (size.value * 0.018f).coerceIn(0.8f, 1.8f).dp,
                    color = Color(0xFFBEFFE0).copy(alpha = 0.40f)
                ),
                shape = shape
            )
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val scaleFactor = this.size.minDimension / 200f

            // True 150° gradient overlay matching exact angle across canvas pixels
            val angleRad = (150.0 * PI / 180.0)
            val dx = sin(angleRad).toFloat() * this.size.width * 0.5f
            val dy = -cos(angleRad).toFloat() * this.size.height * 0.5f
            val cx = this.size.width * 0.5f
            val cy = this.size.height * 0.5f
            drawRect(
                brush = Brush.linearGradient(
                    0.0f to Color(0xFF2C5F4E),
                    0.45f to Color(0xFF0E2A22),
                    1.0f to Color(0xFF0A1F19),
                    start = Offset(cx - dx, cy - dy),
                    end = Offset(cx + dx, cy + dy)
                )
            )

            // Phase helper mirroring CSS negative animation-delay in [0, 1)
            fun phasedProgress(base: Float, delaySeconds: Float, periodSeconds: Float = 1.8f): Float {
                val shift = (-delaySeconds) / periodSeconds
                val raw = (base + shift) % 1f
                return if (raw < 0f) raw + 1f else raw
            }

            // Smooth cosine pulse 1.0 -> 0.6 -> 1.0 (ease-in-out)
            fun pulseOpacity(t: Float): Float =
                0.8f + 0.2f * cos(t * 2f * PI.toFloat())

            // Star rotation (0° -> 45° -> 90°) & scale (1.0 -> 1.2 -> 1.0) using cubic-bezier (0.65, 0, 0.35, 1)
            fun starAnim(t: Float): Pair<Float, Float> {
                return if (t < 0.5f) {
                    val eased = StarRotateEasing.transform(t / 0.5f)
                    (45f * eased) to (1f + 0.2f * eased)
                } else {
                    val eased = StarRotateEasing.transform((t - 0.5f) / 0.5f)
                    (45f + 45f * eased) to (1.2f - 0.2f * eased)
                }
            }

            withTransform({
                scale(scaleX = scaleFactor, scaleY = scaleFactor, pivot = Offset.Zero)
            }) {
                // 1. Radial glow halo at (148, 50), r=48, pulsing opacity (phase -1.2s)
                val glowAlpha = if (shouldAnimate) {
                    pulseOpacity(phasedProgress(cycle1800, -1.2f))
                } else 0.92f
                drawCircle(
                    brush = Brush.radialGradient(
                        0.0f to Color(0xFF4FFFB0).copy(alpha = 0.60f * glowAlpha),
                        1.0f to Color(0xFF4FFFB0).copy(alpha = 0f),
                        center = Offset(148f, 50f),
                        radius = 48f
                    ),
                    radius = 48f,
                    center = Offset(148f, 50f)
                )

                // 2. Comet trail cubic Bézier: M 30 122 C 55 50 90 40 148 50
                cometMeasure.setPath(cometRawPath, forceClosed = false)
                val pathLen = cometMeasure.length
                if (pathLen > 0f) {
                    val segLen = pathLen * 0.25f
                    val startDist = (cometClock * pathLen) % pathLen
                    val endDist = startDist + segLen
                    cometSegment.reset()
                    if (endDist <= pathLen) {
                        cometMeasure.getSegment(startDist, endDist, cometSegment, true)
                        drawPath(
                            path = cometSegment,
                            color = Color(0xFFB6FFD9).copy(alpha = if (shouldAnimate) 0.92f else 0.65f),
                            style = Stroke(width = 2.5f, cap = StrokeCap.Round)
                        )
                    } else {
                        cometMeasure.getSegment(startDist, pathLen, cometSegment, true)
                        drawPath(
                            path = cometSegment,
                            color = Color(0xFFB6FFD9).copy(alpha = if (shouldAnimate) 0.92f else 0.65f),
                            style = Stroke(width = 2.5f, cap = StrokeCap.Round)
                        )
                        cometWrapSegment.reset()
                        cometMeasure.getSegment(0f, endDist - pathLen, cometWrapSegment, true)
                        drawPath(
                            path = cometWrapSegment,
                            color = Color(0xFFB6FFD9).copy(alpha = if (shouldAnimate) 0.92f else 0.65f),
                            style = Stroke(width = 2.5f, cap = StrokeCap.Round)
                        )
                    }
                }

                // 3. Three ascending rounded stair steps (vertical gradient #FFFFFF -> #A9C9BC, rx=10)
                val steps = listOf(
                    Triple(28f, 146f, -1.8f),
                    Triple(76f, 118f, -1.5f),
                    Triple(124f, 90f, -1.2f)
                )
                for ((x, y, delaySec) in steps) {
                    val stepAlpha = if (shouldAnimate) {
                        pulseOpacity(phasedProgress(cycle1800, delaySec))
                    } else 1f
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            0f to Color.White.copy(alpha = stepAlpha),
                            1f to Color(0xFFA9C9BC).copy(alpha = stepAlpha),
                            startY = y,
                            endY = y + 20f
                        ),
                        topLeft = Offset(x, y),
                        size = Size(48f, 20f),
                        cornerRadius = CornerRadius(10f, 10f)
                    )
                }

                // 4. Three ascending 4-point sparkle stars
                val stars = listOf(
                    StarSpec(cx = 52f, cy = 128f, scale = 13f, delaySec = -1.8f),
                    StarSpec(cx = 100f, cy = 93f, scale = 19f, delaySec = -1.5f),
                    StarSpec(cx = 148f, cy = 50f, scale = 33f, delaySec = -1.2f)
                )
                for (star in stars) {
                    val (angleDeg, animScale) = if (shouldAnimate) {
                        starAnim(phasedProgress(cycle1800, star.delaySec))
                    } else 0f to 1f
                    val totalScale = star.scale * animScale
                    withTransform({
                        translate(left = star.cx, top = star.cy)
                        rotate(degrees = angleDeg, pivot = Offset.Zero)
                        scale(scaleX = totalScale, scaleY = totalScale, pivot = Offset.Zero)
                    }) {
                        drawPath(
                            path = starUnitPath,
                            brush = Brush.linearGradient(
                                0.0f to Color(0xFFF0FFF8),
                                0.5f to Color(0xFF6FF2B4),
                                1.0f to Color(0xFF1FB57B),
                                start = Offset(-1f, -1f),
                                end = Offset(1f, 1f)
                            )
                        )
                    }
                }
            }
        }
    }
}

private data class StarSpec(
    val cx: Float,
    val cy: Float,
    val scale: Float,
    val delaySec: Float
)

/**
 * Clean **Daraja AI** wordmark: bold `Daraja` + outlined mint `AI` pill (`#6FEDB4` / `#8CF5C4`).
 */
@Composable
fun DarajaAiWordmark(
    textColor: Color,
    isDark: Boolean,
    modifier: Modifier = Modifier,
    fontSize: TextUnit = 17.sp
) {
    val pillStroke = if (isDark) Color(0xFF6FEDB4) else Color(0xFF10B981)
    val pillText = if (isDark) Color(0xFF8CF5C4) else Color(0xFF047857)
    val pillBg = if (isDark) Color(0xFF6FEDB4).copy(alpha = 0.14f) else Color(0xFF10B981).copy(alpha = 0.10f)

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = "Daraja",
            color = textColor,
            fontSize = fontSize,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1
        )
        Surface(
            color = pillBg,
            shape = RoundedCornerShape(99.dp),
            border = BorderStroke(1.dp, pillStroke.copy(alpha = 0.72f))
        ) {
            Text(
                text = "AI",
                color = pillText,
                fontSize = (fontSize.value * 0.68f).sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 0.6.sp,
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.5.dp)
            )
        }
    }
}
