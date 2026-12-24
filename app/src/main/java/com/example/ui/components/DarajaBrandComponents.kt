package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalDarajaPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Animated Daraja (دارجة) 120×120 vector logo mark in Compose Canvas:
 * - Outer right arc: M60 16 C84 16 104 36 104 60 C104 84 84 104 60 104,
 *   stroke gradient #1DBF6E → #0D8A4F, 5.dp rounded cap, animated draw-in.
 * - Stylized rounded "D" body gradient #1DBF6E → #0D8A4F → #0A6B3D with spring pop.
 * - White inner cutout + horizontal green dash inside (#0D8A4F, animated draw-in).
 * - Top floating spark dot at (60, 16) with soft halo pulse.
 */
@Composable
fun DarajaLogoMark(
    size: Dp = 120.dp,
    animated: Boolean = true,
    showHalo: Boolean = true,
    modifier: Modifier = Modifier
) {
    val palette = LocalDarajaPalette.current
    val reducedMotion = rememberReducedMotion()
    val shouldAnimate = animated && !reducedMotion

    val arcProgress = remember { Animatable(if (shouldAnimate) 0f else 1f) }
    val bodyScale = remember { Animatable(if (shouldAnimate) 0f else 1f) }
    val dashProgress = remember { Animatable(if (shouldAnimate) 0f else 1f) }
    val sparkAlpha = remember { Animatable(if (shouldAnimate) 0f else 1f) }

    LaunchedEffect(shouldAnimate) {
        if (!shouldAnimate) return@LaunchedEffect
        launch {
            arcProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 720, easing = FastOutSlowInEasing)
            )
        }
        launch {
            delay(180)
            bodyScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
        }
        launch {
            delay(460)
            dashProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing)
            )
        }
        launch {
            delay(540)
            sparkAlpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 360)
            )
        }
    }

    val infinite = rememberInfiniteTransition(label = "daraja_logo_pulse")
    val haloScale by infinite.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.10f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "daraja_halo_scale"
    )
    val haloAlpha by infinite.animateFloat(
        initialValue = 0.16f,
        targetValue = 0.34f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "daraja_halo_alpha"
    )

    val effectiveHaloScale = if (reducedMotion) 1f else haloScale
    val effectiveHaloAlpha = if (reducedMotion) 0.22f else haloAlpha

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(size)
    ) {
        if (showHalo) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val radius = this.size.minDimension * 0.48f * effectiveHaloScale
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF1DBF6E).copy(alpha = effectiveHaloAlpha),
                            Color.Transparent
                        ),
                        center = Offset(this.size.width / 2f, this.size.height / 2f),
                        radius = radius
                    ),
                    radius = radius,
                    center = Offset(this.size.width / 2f, this.size.height / 2f)
                )
            }
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            val s = this.size.minDimension / 120f
            fun p(x: Float, y: Float) = Offset(x * s, y * s)

            // 1. Outer right arc: M60 16 C84 16 104 36 104 60 C104 84 84 104 60 104
            val fullArc = Path().apply {
                moveTo(60f * s, 16f * s)
                cubicTo(84f * s, 16f * s, 104f * s, 36f * s, 104f * s, 60f * s)
                cubicTo(104f * s, 84f * s, 84f * s, 104f * s, 60f * s, 104f * s)
            }
            val arcMeasure = PathMeasure().apply { setPath(fullArc, false) }
            val drawnArc = Path()
            arcMeasure.getSegment(0f, arcMeasure.length * arcProgress.value, drawnArc, true)

            drawPath(
                path = drawnArc,
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFF1DBF6E), Color(0xFF0D8A4F)),
                    start = p(60f, 16f),
                    end = p(60f, 104f)
                ),
                style = Stroke(width = 5.dp.toPx() * (s / (this.density)).coerceIn(0.65f, 1.15f), cap = StrokeCap.Round)
            )

            // 2. Stylized rounded "D" body with spring pop
            val pop = bodyScale.value.coerceAtLeast(0.01f)
            scale(scale = pop, pivot = p(60f, 60f)) {
                val dBody = Path().apply {
                    moveTo(32f * s, 28f * s)
                    lineTo(58f * s, 28f * s)
                    cubicTo(78f * s, 28f * s, 91f * s, 41f * s, 91f * s, 60f * s)
                    cubicTo(91f * s, 79f * s, 78f * s, 92f * s, 58f * s, 92f * s)
                    lineTo(32f * s, 92f * s)
                    cubicTo(27.5f * s, 92f * s, 25f * s, 89f * s, 25f * s, 84f * s)
                    lineTo(25f * s, 36f * s)
                    cubicTo(25f * s, 31f * s, 27.5f * s, 28f * s, 32f * s, 28f * s)
                    close()
                }
                drawPath(
                    path = dBody,
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color(0xFF1DBF6E),
                            Color(0xFF0D8A4F),
                            Color(0xFF0A6B3D)
                        ),
                        start = p(25f, 28f),
                        end = p(91f, 92f)
                    )
                )

                // White inner cutout
                val dCutout = Path().apply {
                    moveTo(43f * s, 43f * s)
                    lineTo(57f * s, 43f * s)
                    cubicTo(68f * s, 43f * s, 74f * s, 50f * s, 74f * s, 60f * s)
                    cubicTo(74f * s, 70f * s, 68f * s, 77f * s, 57f * s, 77f * s)
                    lineTo(43f * s, 77f * s)
                    close()
                }
                drawPath(
                    path = dCutout,
                    color = if (palette.isDark) Color(0xFF12201A) else Color.White
                )

                // Horizontal green dash inside cutout (animated draw-in)
                val dashStartX = 48f * s
                val dashEndX = dashStartX + (19f * s * dashProgress.value)
                if (dashProgress.value > 0.02f) {
                    drawLine(
                        color = if (palette.isDark) Color(0xFF1DBF6E) else Color(0xFF0D8A4F),
                        start = Offset(dashStartX, 60f * s),
                        end = Offset(dashEndX, 60f * s),
                        strokeWidth = 5.5f * s,
                        cap = StrokeCap.Round
                    )
                }
            }

            // 3. Top floating spark dot at (60, 16) with soft halo pulse
            val spAlpha = sparkAlpha.value
            if (spAlpha > 0.01f) {
                val sparkCenter = p(60f, 16f)
                drawCircle(
                    color = Color(0xFF1DBF6E).copy(alpha = 0.28f * spAlpha * (if (reducedMotion) 1f else haloScale)),
                    radius = 9.5f * s * (if (reducedMotion) 1f else haloScale),
                    center = sparkCenter
                )
                drawCircle(
                    color = Color(0xFF2EE08A).copy(alpha = spAlpha),
                    radius = 5f * s,
                    center = sparkCenter
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.85f * spAlpha),
                    radius = 1.9f * s,
                    center = Offset(sparkCenter.x - 1.2f * s, sparkCenter.y - 1.2f * s)
                )
            }
        }
    }
}

/**
 * Styled wordmark "دارجة" with "جة" highlighted in emerald green.
 */
@Composable
fun DarajaWordmark(
    fontSize: TextUnit = 34.sp,
    modifier: Modifier = Modifier
) {
    val palette = LocalDarajaPalette.current
    Text(
        text = buildAnnotatedString {
            withStyle(SpanStyle(color = palette.ink, fontWeight = FontWeight.Bold)) {
                append("دار")
            }
            withStyle(SpanStyle(color = palette.green, fontWeight = FontWeight.Bold)) {
                append("جة")
            }
        },
        style = MaterialTheme.typography.headlineLarge.copy(
            fontSize = fontSize,
            lineHeight = fontSize * 1.18f,
            fontWeight = FontWeight.Bold
        ),
        modifier = modifier
    )
}

/**
 * Home header brand row: pulsing 8.dp green dot + "دارجة".
 */
@Composable
fun DarajaBrandMarkRow(modifier: Modifier = Modifier) {
    val palette = LocalDarajaPalette.current
    val reducedMotion = rememberReducedMotion()
    val infinite = rememberInfiniteTransition(label = "brand_dot_pulse")
    val dotScale by infinite.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.24f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "brand_dot_scale"
    )
    val scaleVal = if (reducedMotion) 1f else dotScale

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
    ) {
        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(16.dp)) {
            Box(
                modifier = Modifier
                    .size(14.dp * scaleVal)
                    .clip(CircleShape)
                    .background(palette.green.copy(alpha = 0.22f))
            )
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(palette.green)
            )
        }
        DarajaWordmark(fontSize = 19.sp)
    }
}

/**
 * Animated 2.2s Splash Screen shown on app launch before Login or Home.
 */
@Composable
fun DarajaSplashScreen(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalDarajaPalette.current
    val progress = remember { Animatable(0f) }
    val textAlpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        launch {
            delay(220)
            textAlpha.animateTo(1f, tween(durationMillis = 480))
        }
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 2200, easing = LinearEasing)
        )
        onFinished()
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxSize()
            .background(palette.bgBrush)
            .padding(24.dp)
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            DarajaLogoMark(
                size = 130.dp,
                animated = true,
                showHalo = true
            )
            Spacer(modifier = Modifier.height(16.dp))
            DarajaWordmark(
                fontSize = 36.sp,
                modifier = Modifier.alpha(textAlpha.value)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "منصة الجامعة الذكية",
                style = MaterialTheme.typography.bodyMedium,
                color = palette.muted,
                modifier = Modifier.alpha(textAlpha.value)
            )
            Spacer(modifier = Modifier.height(28.dp))
            // Sliding green progress bar (130.dp × 3.dp)
            Box(
                modifier = Modifier
                    .width(130.dp)
                    .height(3.dp)
                    .clip(RoundedCornerShape(99.dp))
                    .background(palette.greenSoft)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress.value.coerceIn(0f, 1f))
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(99.dp))
                        .background(
                            Brush.horizontalGradient(
                                colors = listOf(palette.greenLight, palette.green)
                            )
                        )
                )
            }
        }
    }
}
