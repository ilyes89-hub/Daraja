package com.example.ui.components

import android.graphics.Matrix
import android.graphics.Path as AndroidPath
import android.graphics.PathMeasure
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalDarajaPalette

private const val CALLIGRAPHY_VIEW_W = 220f
private const val CALLIGRAPHY_VIEW_H = 74f

private data class MeasuredStroke(
    val path: AndroidPath,
    val length: Float
)

/**
 * Calligraphic stroke-written progress indicator:
 * - Arabic (RTL): connected cursive vector path spelling "درجة" drawn right-to-left.
 * - French / English (LTR): connected cursive vector path spelling "Daraja" drawn left-to-right.
 *
 * Uses `android.graphics.PathMeasure.getSegment` driven directly by `progress` (0f..1f)
 * with a faint ghost trace underneath, a rich emerald gradient active stroke, and a tiny
 * luminous nib gliding at the active writing tip.
 */
@Composable
fun DarajaCalligraphicProgress(
    progress: Float,
    isArabic: Boolean,
    modifier: Modifier = Modifier
) {
    val palette = LocalDarajaPalette.current
    val reducedMotion = rememberReducedMotion()
    val clampedProgress = if (reducedMotion) 1f else progress.coerceIn(0f, 1f)

    // Pre-build raw normalized strokes once per language mode
    val rawStrokes = remember(isArabic) {
        val source = if (isArabic) buildArabicDarajaPath() else buildLatinDarajaPath()
        extractMeasuredStrokes(source)
    }
    val totalLength = remember(rawStrokes) {
        rawStrokes.sumOf { it.length.toDouble() }.toFloat().coerceAtLeast(1f)
    }

    // Reused scratch objects to avoid per-frame allocations during 60/120fps animation
    val drawMatrix = remember { Matrix() }
    val scaledGhost = remember { AndroidPath() }
    val scaledActive = remember { AndroidPath() }
    val segmentScratch = remember { AndroidPath() }
    val posScratch = remember { FloatArray(2) }
    val tanScratch = remember { FloatArray(2) }

    val ghostColor = if (palette.isDark) {
        Color(0xFF34D399).copy(alpha = 0.16f)
    } else {
        Color(0xFF0D5C3D).copy(alpha = 0.13f)
    }
    val strokeColors = if (palette.isDark) {
        listOf(Color(0xFF10B981), Color(0xFF34D399), Color(0xFFA7F3D0))
    } else {
        listOf(Color(0xFF0B5239), Color(0xFF0F6A4A), Color(0xFF10B981))
    }
    val activeBrush = remember(isArabic, palette.isDark) {
        // Gradient flows along the writing direction (RTL for Arabic, LTR for Latin)
        if (isArabic) {
            Brush.horizontalGradient(
                colors = strokeColors.reversed()
            )
        } else {
            Brush.horizontalGradient(
                colors = strokeColors
            )
        }
    }
    val nibGlowColor = if (palette.isDark) Color(0xFF6EE7B7) else Color(0xFF10B981)
    val nibCoreColor = if (palette.isDark) Color.White else Color(0xFFECFDF5)

    Canvas(
        modifier = modifier.size(width = 216.dp, height = 72.dp)
    ) {
        val padX = 12.dp.toPx()
        val padY = 6.dp.toPx()
        val availW = (size.width - padX * 2f).coerceAtLeast(1f)
        val availH = (size.height - padY * 2f).coerceAtLeast(1f)
        val scale = minOf(availW / CALLIGRAPHY_VIEW_W, availH / CALLIGRAPHY_VIEW_H)
        val offsetX = (size.width - CALLIGRAPHY_VIEW_W * scale) / 2f
        val offsetY = (size.height - CALLIGRAPHY_VIEW_H * scale) / 2f

        drawMatrix.reset()
        drawMatrix.setScale(scale, scale)
        drawMatrix.postTranslate(offsetX, offsetY)

        val strokeWidthPx = (3.3f * scale).coerceIn(2.6.dp.toPx(), 4.6.dp.toPx())
        val ghostStroke = Stroke(
            width = strokeWidthPx * 0.88f,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )
        val activeStroke = Stroke(
            width = strokeWidthPx,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round
        )

        // 1. Build ghost silhouette and active trimmed path up to targetLength
        scaledGhost.reset()
        scaledActive.reset()

        val targetLength = totalLength * clampedProgress
        var accumulated = 0f
        var tipFound = false
        var tipX = 0f
        var tipY = 0f

        for (i in rawStrokes.indices) {
            val stroke = rawStrokes[i]
            scaledGhost.addPath(stroke.path, drawMatrix)

            val remaining = targetLength - accumulated
            if (remaining >= stroke.length) {
                scaledActive.addPath(stroke.path, drawMatrix)
                if (i == rawStrokes.lastIndex && clampedProgress > 0.01f && clampedProgress < 0.995f) {
                    val pm = PathMeasure(stroke.path, false)
                    if (pm.getPosTan(stroke.length, posScratch, tanScratch)) {
                        drawMatrix.mapPoints(posScratch)
                        tipX = posScratch[0]
                        tipY = posScratch[1]
                        tipFound = true
                    }
                }
            } else if (remaining > 0f) {
                val pm = PathMeasure(stroke.path, false)
                segmentScratch.reset()
                if (pm.getSegment(0f, remaining, segmentScratch, true)) {
                    scaledActive.addPath(segmentScratch, drawMatrix)
                }
                if (pm.getPosTan(remaining, posScratch, tanScratch)) {
                    drawMatrix.mapPoints(posScratch)
                    tipX = posScratch[0]
                    tipY = posScratch[1]
                    tipFound = true
                }
            }
            accumulated += stroke.length
        }

        // Draw faint guide trace underneath
        drawPath(
            path = scaledGhost.asComposePath(),
            color = ghostColor,
            style = ghostStroke
        )

        // Draw rich emerald calligraphic stroke
        if (clampedProgress > 0.004f) {
            drawPath(
                path = scaledActive.asComposePath(),
                brush = activeBrush,
                style = activeStroke
            )
        }

        // Draw luminous glowing nib right at the live writing tip
        if (!reducedMotion && tipFound && clampedProgress > 0.015f && clampedProgress < 0.992f) {
            val tipCenter = Offset(tipX, tipY)
            val haloRadius = strokeWidthPx * 2.9f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        nibGlowColor.copy(alpha = 0.65f),
                        nibGlowColor.copy(alpha = 0.18f),
                        Color.Transparent
                    ),
                    center = tipCenter,
                    radius = haloRadius
                ),
                radius = haloRadius,
                center = tipCenter
            )
            drawCircle(
                color = nibGlowColor,
                radius = strokeWidthPx * 0.92f,
                center = tipCenter
            )
            drawCircle(
                color = nibCoreColor,
                radius = strokeWidthPx * 0.45f,
                center = tipCenter
            )
        }
    }
}

private fun extractMeasuredStrokes(source: AndroidPath): List<MeasuredStroke> {
    val result = mutableListOf<MeasuredStroke>()
    val pm = PathMeasure(source, false)
    do {
        val len = pm.length
        if (len > 0.5f) {
            val contour = AndroidPath()
            pm.getSegment(0f, len, contour, true)
            result.add(MeasuredStroke(path = contour, length = len))
        }
    } while (pm.nextContour())
    return result
}

/**
 * Connected cursive Arabic calligraphy spelling "درجة" strictly ordered Right-to-Left (RTL).
 * Baseline sits near y=46 inside 220x74 viewBox.
 */
private fun buildArabicDarajaPath(): AndroidPath = AndroidPath().apply {
    // 1. د (Dal) — graceful curved chevron descending top-right to baseline-left
    moveTo(192f, 25f)
    cubicTo(203f, 29f, 206f, 40f, 196f, 45f)
    cubicTo(189f, 48f, 179f, 47f, 171f, 44f)

    // 2. ر (Ra) — sweeping calligraphic crescent descending smoothly below baseline
    moveTo(160f, 32f)
    cubicTo(157f, 44f, 149f, 56f, 134f, 60f)
    cubicTo(127f, 62f, 121f, 61f, 117f, 58f)

    // 3. جـ connected seamlessly into ـة (Jeem + Ta Marbuta) written RTL as one flowing phrase
    moveTo(114f, 34f)
    cubicTo(108f, 26f, 94f, 26f, 88f, 31f)
    cubicTo(97f, 34f, 106f, 39f, 96f, 44f)
    cubicTo(86f, 47f, 70f, 47f, 58f, 46f)
    // Flowing upward stroke into connected Ta Marbuta loop (ـة)
    cubicTo(53f, 46f, 51f, 36f, 44f, 30f)
    cubicTo(36f, 24f, 25f, 29f, 26f, 39f)
    cubicTo(27f, 48f, 39f, 50f, 47f, 45f)
    cubicTo(51f, 42f, 52f, 38f, 51f, 34f)

    // 4. Dot under ج (nuqta)
    moveTo(92.5f, 56.5f)
    cubicTo(93.8f, 55.2f, 95.8f, 56.2f, 94.8f, 58f)
    cubicTo(93.8f, 59.4f, 91.5f, 58.6f, 92.5f, 56.5f)

    // 5. Two dots above ة (right dot then left dot, RTL)
    moveTo(42.5f, 18.5f)
    cubicTo(43.8f, 17.2f, 45.6f, 18.2f, 44.6f, 20f)
    cubicTo(43.6f, 21.4f, 41.5f, 20.6f, 42.5f, 18.5f)

    moveTo(31.5f, 18.5f)
    cubicTo(32.8f, 17.2f, 34.6f, 18.2f, 33.6f, 20f)
    cubicTo(32.6f, 21.4f, 30.5f, 20.6f, 31.5f, 18.5f)
}

/**
 * Connected cursive Latin script spelling "Daraja" strictly ordered Left-to-Right (LTR).
 * Baseline sits near y=48 inside 220x74 viewBox.
 */
private fun buildLatinDarajaPath(): AndroidPath = AndroidPath().apply {
    // 1. Capital D — graceful slanted calligraphic stem with subtle foot serif
    moveTo(27f, 16f)
    cubicTo(24f, 29f, 21f, 41f, 18f, 51f)
    cubicTo(17f, 54f, 14f, 54f, 13f, 51f)

    // 2. Capital D sweeping upper-to-lower bowl
    moveTo(15f, 20f)
    cubicTo(24f, 12f, 46f, 11f, 50f, 25f)
    cubicTo(54f, 40f, 40f, 52f, 21f, 51f)

    // 3. Connected cursive "araja" drawn seamlessly left-to-right
    // Lead-in to first 'a'
    moveTo(49f, 47f)
    cubicTo(54f, 41f, 60f, 32f, 68f, 32f)
    cubicTo(72f, 32f, 75f, 34f, 75f, 35f)
    // Back over & round oval of 'a'
    cubicTo(69f, 30f, 56f, 34f, 55f, 44f)
    cubicTo(54f, 50f, 62f, 52f, 70f, 44f)
    cubicTo(73f, 40f, 75f, 35f, 75f, 33f)
    // Downstroke of 'a' curving smoothly up into 'r'
    cubicTo(73f, 41f, 72f, 49f, 77f, 50f)
    cubicTo(82f, 51f, 86f, 41f, 89f, 32f)
    // Shoulder and descent of cursive 'r'
    cubicTo(90f, 30f, 94f, 33f, 98f, 33f)
    cubicTo(96f, 41f, 95f, 48f, 100f, 50f)
    cubicTo(105f, 51f, 110f, 43f, 116f, 34f)
    // Second 'a'
    cubicTo(120f, 32f, 124f, 33f, 125f, 35f)
    cubicTo(119f, 30f, 107f, 34f, 106f, 44f)
    cubicTo(105f, 50f, 113f, 52f, 120f, 44f)
    cubicTo(123f, 40f, 125f, 35f, 125f, 33f)
    cubicTo(123f, 41f, 122f, 49f, 128f, 50f)
    // Smooth entry up into 'j' + graceful sweeping descender loop
    cubicTo(133f, 51f, 138f, 41f, 141f, 32f)
    cubicTo(138f, 46f, 134f, 60f, 127f, 66f)
    cubicTo(122f, 70f, 116f, 66f, 120f, 59f)
    cubicTo(124f, 53f, 136f, 47f, 147f, 40f)
    // Final 'a'
    cubicTo(152f, 35f, 159f, 31f, 166f, 33f)
    cubicTo(168f, 34f, 169f, 35f, 169f, 35f)
    cubicTo(163f, 30f, 150f, 34f, 149f, 44f)
    cubicTo(148f, 50f, 156f, 52f, 164f, 44f)
    cubicTo(167f, 40f, 169f, 35f, 169f, 33f)
    cubicTo(167f, 41f, 166f, 49f, 173f, 50f)
    // Refined exit flourish tail
    cubicTo(182f, 51f, 192f, 45f, 200f, 39f)

    // 4. Dot above 'j'
    moveTo(142.5f, 20.5f)
    cubicTo(143.8f, 19.2f, 145.6f, 20.2f, 144.6f, 22f)
    cubicTo(143.6f, 23.4f, 141.5f, 22.6f, 142.5f, 20.5f)
}
