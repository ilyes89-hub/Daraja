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
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.i18n.BidiText
import com.example.ui.theme.LocalDarajaPalette
import kotlin.math.cos
import kotlin.math.sin

/**
 * Centered 3D animated post-update celebration popup shown once on the first launch
 * after upgrading to a newer versionName or versionCode.
 */
@Composable
fun UpdateSuccessDialog(
    versionName: String,
    versionCode: Long,
    onExploreWhatsNew: () -> Unit,
    onLater: () -> Unit
) {
    val palette = LocalDarajaPalette.current
    val solidSurface = palette.surface.copy(alpha = 1f)
    val cardShape = RoundedCornerShape(28.dp)

    val entranceScale = remember { Animatable(0.84f) }
    val entranceAlpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        entranceAlpha.animateTo(1f, tween(durationMillis = 240, easing = FastOutSlowInEasing))
        entranceScale.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = 0.68f,
                stiffness = Spring.StiffnessMediumLow
            )
        )
    }

    Dialog(
        onDismissRequest = onLater,
        properties = DialogProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
            usePlatformDefaultWidth = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.54f))
                .padding(horizontal = 24.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 400.dp)
                    .graphicsLayer {
                        scaleX = entranceScale.value
                        scaleY = entranceScale.value
                        alpha = entranceAlpha.value
                    }
                    .shadow(
                        elevation = 24.dp,
                        shape = cardShape,
                        ambientColor = palette.green.copy(alpha = 0.28f),
                        spotColor = palette.greenDark.copy(alpha = 0.36f)
                    )
                    .border(
                        width = 1.5.dp,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                palette.greenLight.copy(alpha = 0.68f),
                                palette.border.copy(alpha = 0.45f),
                                palette.green.copy(alpha = 0.36f)
                            )
                        ),
                        shape = cardShape
                    )
                    .testTag("update_success_dialog"),
                shape = cardShape,
                color = solidSurface
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 26.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // 3D Animated Daraja Stepped-Stairs Emblem with Sparkles & Radial Glow
                    Daraja3DAnimatedCelebrationLogo(
                        accentLight = palette.greenLight,
                        accentPrimary = palette.green,
                        accentDark = palette.greenDark
                    )

                    // Dynamic Version Badge
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = palette.greenSoft,
                        border = BorderStroke(1.dp, palette.green.copy(alpha = 0.35f))
                    ) {
                        Text(
                            text = BidiText.ltr("v$versionName • #$versionCode"),
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = palette.green,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                    }

                    Text(
                        text = "تم تحديث تطبيق درجة بنجاح! 🎉",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = palette.ink,
                        textAlign = TextAlign.Center
                    )

                    Text(
                        text = "استمتع بأحدث التحسينات والمزايا الجديدة في هذا الإصدار.",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = palette.muted,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Button(
                        onClick = onExploreWhatsNew,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .testTag("update_success_explore_button"),
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.green,
                            contentColor = Color.White
                        )
                    ) {
                        Text(
                            text = "استكشف أبرز الميزات الجديدة",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                        )
                    }

                    TextButton(
                        onClick = onLater,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("update_success_later_button")
                    ) {
                        Text(
                            text = "لاحقاً",
                            color = palette.muted,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Smooth 3D animated Daraja stepped-stairs logo rendered with Canvas + graphicsLayer:
 * - cameraDistance perspective tilt (smooth rotationY & rotationX oscillation)
 * - Floating Y bobbing
 * - Radial pulsing glow + orbiting shimmering diamond sparkles
 * - Exact Daraja 3 ascending rounded bars + diamond cap inside a dynamic-accent rounded emblem
 */
@Composable
private fun Daraja3DAnimatedCelebrationLogo(
    accentLight: Color,
    accentPrimary: Color,
    accentDark: Color,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current.density
    val infinite = rememberInfiniteTransition(label = "daraja_3d_celebration")

    val tiltY by infinite.animateFloat(
        initialValue = -14f,
        targetValue = 14f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "tilt_y"
    )
    val tiltX by infinite.animateFloat(
        initialValue = -7f,
        targetValue = 7f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "tilt_x"
    )
    val floatY by infinite.animateFloat(
        initialValue = -6f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "float_y"
    )
    val glowPulse by infinite.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow_pulse"
    )
    val sparklePhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2.0).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 4800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sparkle_phase"
    )

    val sheenSlide by infinite.animateFloat(
        initialValue = -0.6f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "sheen_slide"
    )

    Box(
        modifier = modifier.size(144.dp),
        contentAlignment = Alignment.Center
    ) {
        // Soft radial ambient glow & orbiting celebratory sparkles behind the 3D emblem
        Canvas(modifier = Modifier.fillMaxSize()) {
            val c = center
            val maxR = size.minDimension * 0.5f

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accentLight.copy(alpha = 0.36f),
                        accentPrimary.copy(alpha = 0.14f),
                        Color.Transparent
                    ),
                    center = c,
                    radius = maxR * glowPulse
                ),
                radius = maxR * glowPulse,
                center = c
            )

            // 6 subtle diamond sparkles around the emblem
            val sparkleRadii = listOf(0.84f, 0.90f, 0.80f, 0.88f, 0.82f, 0.92f)
            val sparkleSizes = listOf(5.5f, 4.0f, 6.2f, 4.2f, 5.0f, 3.6f)
            val sparkleColors = listOf(
                Color(0xFFFFD166),
                accentLight,
                Color.White,
                Color(0xFF6EE7B7),
                Color(0xFFFFD166),
                accentLight
            )
            for (i in 0 until 6) {
                val baseAngle = (i * (Math.PI * 2.0) / 6.0).toFloat()
                val angle = baseAngle + sparklePhase * 0.25f
                val dist = maxR * sparkleRadii[i]
                val pulseAlpha = (0.45f + 0.55f * (0.5f + 0.5f * sin(sparklePhase * 2f + i * 1.3f)))
                val sx = c.x + cos(angle) * dist
                val sy = c.y + sin(angle) * dist
                val sr = sparkleSizes[i] * density * (0.78f + 0.25f * pulseAlpha)
                val star = Path().apply {
                    moveTo(sx, sy - sr)
                    lineTo(sx + sr * 0.34f, sy - sr * 0.34f)
                    lineTo(sx + sr, sy)
                    lineTo(sx + sr * 0.34f, sy + sr * 0.34f)
                    lineTo(sx, sy + sr)
                    lineTo(sx - sr * 0.34f, sy + sr * 0.34f)
                    lineTo(sx - sr, sy)
                    lineTo(sx - sr * 0.34f, sy - sr * 0.34f)
                    close()
                }
                drawPath(
                    path = star,
                    color = sparkleColors[i].copy(alpha = pulseAlpha.coerceIn(0f, 1f))
                )
            }
        }

        // 3D tilted stepped-stairs emblem
        Box(
            modifier = Modifier
                .size(104.dp)
                .graphicsLayer {
                    cameraDistance = 12f * density
                    rotationY = tiltY
                    rotationX = tiltX
                    translationY = floatY * density
                }
                .clip(RoundedCornerShape(28.dp)),
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val s = size.minDimension / 120f
                val outerLeft = 6f * s
                val outerTop = 6f * s
                val outerSize = 108f * s
                val rxOuter = 30f * s

                // Subtle 3D thickness extrusion underneath
                drawRoundRect(
                    color = accentDark.copy(alpha = 0.65f),
                    topLeft = Offset(outerLeft, outerTop + 5f * s),
                    size = Size(outerSize, outerSize),
                    cornerRadius = CornerRadius(rxOuter, rxOuter)
                )

                // Main glossy rounded square body
                drawRoundRect(
                    brush = Brush.linearGradient(
                        colors = listOf(accentLight, accentPrimary, accentDark),
                        start = Offset(outerLeft, outerTop),
                        end = Offset(outerLeft + outerSize, outerTop + outerSize)
                    ),
                    topLeft = Offset(outerLeft, outerTop),
                    size = Size(outerSize, outerSize),
                    cornerRadius = CornerRadius(rxOuter, rxOuter)
                )

                val outerPath = Path().apply {
                    addRoundRect(
                        RoundRect(
                            left = outerLeft,
                            top = outerTop,
                            right = outerLeft + outerSize,
                            bottom = outerTop + outerSize,
                            cornerRadius = CornerRadius(rxOuter, rxOuter)
                        )
                    )
                }

                clipPath(outerPath) {
                    val stepBrush = Brush.linearGradient(
                        colors = listOf(Color.White.copy(alpha = 0.94f), accentLight.copy(alpha = 0.72f)),
                        start = Offset(28f * s, 50f * s),
                        end = Offset(72f * s, 90f * s)
                    )

                    // Subtle inner top gloss
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(Color.White.copy(alpha = 0.28f), Color.Transparent),
                            startY = outerTop,
                            endY = outerTop + 44f * s
                        ),
                        topLeft = Offset(outerLeft, outerTop),
                        size = Size(outerSize, 44f * s)
                    )

                    // Step 1
                    drawRoundRect(
                        brush = stepBrush,
                        topLeft = Offset(28f * s, 72f * s),
                        size = Size(22f * s, 18f * s),
                        cornerRadius = CornerRadius(5.5f * s, 5.5f * s),
                        alpha = 0.76f
                    )

                    // Step 2
                    drawRoundRect(
                        brush = stepBrush,
                        topLeft = Offset(49f * s, 54f * s),
                        size = Size(22f * s, 36f * s),
                        cornerRadius = CornerRadius(5.5f * s, 5.5f * s),
                        alpha = 0.90f
                    )

                    // Step 3 (tallest crisp white bar)
                    drawRoundRect(
                        color = Color.White,
                        topLeft = Offset(70f * s, 34f * s),
                        size = Size(22f * s, 56f * s),
                        cornerRadius = CornerRadius(5.5f * s, 5.5f * s)
                    )

                    // Diamond cap above Step 1
                    val diamond = Path().apply {
                        moveTo(40f * s, 29f * s)
                        lineTo(47.5f * s, 36.5f * s)
                        lineTo(40f * s, 44f * s)
                        lineTo(32.5f * s, 36.5f * s)
                        close()
                    }
                    drawPath(
                        path = diamond,
                        color = Color(0xFFD9F9E6)
                    )

                    // Moving diagonal sheen highlight across the 3D surface
                    val sheenX = size.width * sheenSlide
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.34f),
                                Color.Transparent
                            ),
                            start = Offset(sheenX - 24f * s, 0f),
                            end = Offset(sheenX + 24f * s, size.height)
                        ),
                        topLeft = Offset.Zero,
                        size = size
                    )
                }

                // Bright beveled glass inner rim
                drawRoundRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.72f),
                            Color.White.copy(alpha = 0.14f)
                        )
                    ),
                    topLeft = Offset(outerLeft + 1f * s, outerTop + 1f * s),
                    size = Size(outerSize - 2f * s, outerSize - 2f * s),
                    cornerRadius = CornerRadius(rxOuter - 1f * s, rxOuter - 1f * s),
                    style = Stroke(width = 2.2f * s)
                )
            }
        }
    }
}
