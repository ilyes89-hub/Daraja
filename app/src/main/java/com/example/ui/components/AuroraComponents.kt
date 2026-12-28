package com.example.ui.components

import android.provider.Settings
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.api.VerbatimNumber
import com.example.i18n.BidiText
import com.example.ui.theme.BadgeAcademicBg
import com.example.ui.theme.BadgeAcademicFg
import com.example.ui.theme.BadgeSettingsBg
import com.example.ui.theme.BadgeSettingsFg
import com.example.ui.theme.LocalDarajaStrings
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.MatteBackground
import com.example.ui.theme.MatteCardBorder
import com.example.ui.theme.MatteCardSurface
import com.example.ui.theme.MatteDarkBackground
import com.example.ui.theme.MatteDarkBorder
import com.example.ui.theme.MatteDarkPrimary
import com.example.ui.theme.MatteDarkSurface
import com.example.ui.theme.MatteDarkTinted
import com.example.ui.theme.MatteHeroBadgeBg
import com.example.ui.theme.MatteHeroSubtext
import com.example.ui.theme.MatteHeroSurface
import com.example.ui.theme.MatteHeroText
import com.example.ui.theme.MattePrimary
import com.example.ui.theme.MatteTintedSurface
import com.example.ui.theme.StatusErrorBg
import com.example.ui.theme.StatusErrorFg
import com.example.ui.theme.StatusWarningBg
import com.example.ui.theme.StatusWarningFg
import com.example.ui.theme.TabularGradeTextStyle
import com.example.ui.theme.gradeBgColorFor
import com.example.ui.theme.gradeColorFor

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

/**
 * Daraja Pearl-Mint (Light) / Obsidian-Emerald (Dark) ambient background
 * drawing 3 slow drifting, breathing emerald/mint/sky radial gradient orbs on a single GPU Canvas.
 */
@Composable
fun DarajaAmbientBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = com.example.ui.theme.LocalDarajaPalette.current
    val reducedMotion = rememberReducedMotion()
    val infinite = rememberInfiniteTransition(label = "ambient_orbs_drift")
    val drift by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 12_000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ambient_orb_phase"
    )
    val phase = if (reducedMotion) 0.5f else drift

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(palette.bgBrush)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val minDim = size.minDimension
            val breath = 0.94f + 0.12f * phase

            if (palette.isDark) {
                // Orb 1: top-end emerald #34D399 @ 18% drifting gently
                val c1 = Offset(w * (0.86f - 0.06f * phase), h * (0.07f + 0.05f * phase))
                val r1 = minDim * 0.90f * breath
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF34D399).copy(alpha = 0.18f), Color.Transparent),
                        center = c1,
                        radius = r1
                    ),
                    radius = r1,
                    center = c1
                )
                // Orb 2: mid-start deep mint #10B981 @ 11%
                val c2 = Offset(w * (0.08f + 0.07f * phase), h * (0.45f - 0.05f * phase))
                val r2 = minDim * 0.86f * (1.06f - 0.10f * phase)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF10B981).copy(alpha = 0.11f), Color.Transparent),
                        center = c2,
                        radius = r2
                    ),
                    radius = r2,
                    center = c2
                )
                // Orb 3: bottom-end sky #0EA5E9 @ 9%
                val c3 = Offset(w * (0.84f - 0.05f * phase), h * (0.88f - 0.04f * phase))
                val r3 = minDim * 0.82f * breath
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF0EA5E9).copy(alpha = 0.09f), Color.Transparent),
                        center = c3,
                        radius = r3
                    ),
                    radius = r3,
                    center = c3
                )
            } else {
                // Orb 1: top-end emerald #10B981 @ 22% drifting gently
                val c1 = Offset(w * (0.88f - 0.06f * phase), h * (0.06f + 0.05f * phase))
                val r1 = minDim * 0.94f * breath
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF10B981).copy(alpha = 0.22f), Color.Transparent),
                        center = c1,
                        radius = r1
                    ),
                    radius = r1,
                    center = c1
                )
                // Orb 2: mid-start sky #0EA5E9 @ 12%
                val c2 = Offset(w * (0.06f + 0.07f * phase), h * (0.42f - 0.05f * phase))
                val r2 = minDim * 0.86f * (1.06f - 0.10f * phase)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF0EA5E9).copy(alpha = 0.12f), Color.Transparent),
                        center = c2,
                        radius = r2
                    ),
                    radius = r2,
                    center = c2
                )
                // Orb 3: bottom-end deep green #0D5C3D @ 10%
                val c3 = Offset(w * (0.84f - 0.05f * phase), h * (0.86f - 0.04f * phase))
                val r3 = minDim * 0.80f * breath
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF0D5C3D).copy(alpha = 0.10f), Color.Transparent),
                        center = c3,
                        radius = r3
                    ),
                    radius = r3,
                    center = c3
                )
            }
        }
        content()
    }
}

@Composable
fun AuroraBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) = DarajaAmbientBackground(modifier = modifier, content = content)

/**
 * Shared frosted Daraja Glass Card:
 * - RoundedCornerShape(24.dp), translucent glass fill, 1.dp directional border (brighter top-left)
 * - Soft emerald-tinted shadow elevation + subtle top inner specular sheen
 * - Optional universal press physics (`darajaTactile` 0.96f spring bounce + haptics/sound)
 */
@Composable
fun DarajaGlassCard(
    modifier: Modifier = Modifier,
    glowColor: Color? = null,
    cornerRadius: Dp = 24.dp,
    contentPadding: Dp = 16.dp,
    elevation: Dp = 8.dp,
    backgroundColorOverride: Color? = null,
    backgroundBrush: Brush? = null,
    borderColorOverride: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val palette = com.example.ui.theme.LocalDarajaPalette.current
    val shape = RoundedCornerShape(cornerRadius)
    val surfaceColor = backgroundColorOverride ?: palette.surface
    val resolvedBorderBrush = when {
        borderColorOverride != null -> Brush.linearGradient(
            colors = listOf(borderColorOverride, borderColorOverride.copy(alpha = borderColorOverride.alpha * 0.55f))
        )
        glowColor != null -> Brush.linearGradient(
            colors = listOf(glowColor, glowColor.copy(alpha = glowColor.alpha * 0.45f))
        )
        palette.isDark -> Brush.linearGradient(
            colors = listOf(
                Color(0xFF34D399).copy(alpha = 0.30f),
                Color(0xFF34D399).copy(alpha = 0.14f),
                Color.White.copy(alpha = 0.05f)
            )
        )
        else -> Brush.linearGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.98f),
                Color.White.copy(alpha = 0.84f),
                Color(0xFF0D5C3D).copy(alpha = 0.08f)
            )
        )
    }

    val visualCard = modifier
        .shadow(
            elevation = if (palette.isDark) (elevation + 2.dp) else elevation,
            shape = shape,
            ambientColor = palette.greenGlow.copy(alpha = if (palette.isDark) 0.22f else 0.16f),
            spotColor = if (palette.isDark) Color.Black.copy(alpha = 0.44f) else Color(0xFF093624).copy(alpha = 0.11f)
        )
        .clip(shape)
        .let { m ->
            if (backgroundBrush != null) m.background(backgroundBrush)
            else m.background(surfaceColor)
        }
        .border(BorderStroke(1.dp, resolvedBorderBrush), shape = shape)

    val interactiveCard = if (onClick != null) {
        visualCard.darajaTactile(
            pressedScale = 0.96f,
            pressedOffsetY = 2.dp,
            rippleColor = palette.green.copy(alpha = 0.14f),
            onClick = onClick
        )
    } else {
        visualCard
    }

    Box(modifier = interactiveCard) {
        Box(
            modifier = Modifier
                .drawBehind {
                    val sheenHeight = 22.dp.toPx().coerceAtMost(size.height)
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = if (palette.isDark) 0.07f else 0.55f),
                                Color.Transparent
                            ),
                            startY = 0f,
                            endY = sheenHeight
                        ),
                        size = androidx.compose.ui.geometry.Size(size.width, sheenHeight)
                    )
                }
                .padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    glowColor: Color? = null,
    cornerRadius: Dp = 24.dp,
    contentPadding: Dp = 16.dp,
    backgroundColorOverride: Color? = null,
    backgroundBrush: Brush? = null,
    borderColorOverride: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) = DarajaGlassCard(
    modifier = modifier,
    glowColor = glowColor,
    cornerRadius = cornerRadius,
    contentPadding = contentPadding,
    backgroundColorOverride = backgroundColorOverride,
    backgroundBrush = backgroundBrush,
    borderColorOverride = borderColorOverride,
    onClick = onClick,
    content = content
)

/**
 * Tinted squircle icon badge (44.dp × 44.dp, 16.dp radius, 22.dp rounded icon).
 */
@Composable
fun MintIconBadge(
    icon: ImageVector,
    contentDescription: String? = null,
    modifier: Modifier = Modifier,
    containerSize: Dp = 44.dp,
    iconSize: Dp = 22.dp,
    cornerRadius: Dp = 16.dp,
    tint: Color? = null,
    backgroundColor: Color? = null
) {
    val palette = com.example.ui.theme.LocalDarajaPalette.current
    val resolvedBg = backgroundColor ?: palette.emeraldBg
    val resolvedTint = tint ?: palette.emeraldFg
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(containerSize)
            .clip(RoundedCornerShape(cornerRadius))
            .background(resolvedBg)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = resolvedTint,
            modifier = Modifier.size(iconSize)
        )
    }
}

/**
 * Clean Screen Header with glass 44.dp rounded refresh button.
 */
@Composable
fun DarajaScreenHeader(
    title: String,
    subtitle: String? = null,
    lastSyncedIso: String? = null,
    isStaleOffline: Boolean = false,
    onRefresh: (() -> Unit)? = null,
    @androidx.annotation.DrawableRes leadingIconResId: Int? = null,
    modifier: Modifier = Modifier
) {
    val palette = com.example.ui.theme.LocalDarajaPalette.current
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (leadingIconResId != null) {
                Daraja3DPngIcon(
                    resId = leadingIconResId,
                    size = 42.dp
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = palette.ink,
                modifier = Modifier.weight(1f)
            )
            if (onRefresh != null) {
                val strings = LocalDarajaStrings.current
                IconButton(
                    onClick = onRefresh,
                    modifier = Modifier.testTag("refresh_progres_button")
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(palette.greenSoft)
                            .border(
                                BorderStroke(1.dp, palette.border),
                                RoundedCornerShape(16.dp)
                            )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = strings.refreshData,
                            tint = palette.green,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }

        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.muted
            )
        }

        if (lastSyncedIso != null || isStaleOffline) {
            OfficialSourceHeader(
                lastSyncedIso = lastSyncedIso,
                isStaleOffline = isStaleOffline,
                onRefresh = null
            )
        }
    }
}

@Composable
fun OfficialSourceHeader(
    lastSyncedIso: String?,
    isStaleOffline: Boolean,
    onRefresh: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val strings = LocalDarajaStrings.current
    val isDark = LocalIsDarkTheme.current
    val formattedSync = remember(lastSyncedIso, strings.missingDash) {
        if (lastSyncedIso.isNullOrBlank()) {
            strings.missingDash
        } else {
            BidiText.ltr(
                lastSyncedIso
                    .replace("T", " ")
                    .removeSuffix("Z")
                    .take(16)
            )
        }
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .testTag("official_source_banner"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.weight(1f)
        ) {
            Text(
                text = "${strings.lastSyncedPrefix} $formattedSync",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )

            if (isStaleOffline) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(if (isDark) Color(0xFF3A281A) else StatusWarningBg)
                        .border(
                            1.dp,
                            if (isDark) Color(0xFF6B4728) else MatteCardBorder,
                            RoundedCornerShape(10.dp)
                        )
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                        .testTag("stale_offline_badge")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CloudOff,
                        contentDescription = strings.staleOfflineBadge,
                        tint = if (isDark) Color(0xFFE8A472) else StatusWarningFg,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = strings.staleOfflineBadge,
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isDark) Color(0xFFE8A472) else StatusWarningFg,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        if (onRefresh != null) {
            IconButton(
                onClick = onRefresh,
                modifier = Modifier.testTag("refresh_progres_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = strings.refreshData,
                    tint = if (isDark) MatteDarkPrimary else MattePrimary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }
    }
}

@Composable
fun VerbatimGradeBadge(
    number: VerbatimNumber?,
    modifier: Modifier = Modifier,
    showScaleSuffix: Boolean = false
) {
    val strings = LocalDarajaStrings.current
    val isDark = LocalIsDarkTheme.current
    val fgColor = gradeColorFor(number?.numericValue, isDark = isDark)
    val bgColor = gradeBgColorFor(number?.numericValue, isDark = isDark)

    if (number == null) {
        Column(
            horizontalAlignment = Alignment.End,
            modifier = modifier
        ) {
            Text(
                text = strings.missingDash,
                style = TabularGradeTextStyle,
                color = fgColor
            )
            Text(
                text = strings.notPublishedYet,
                style = MaterialTheme.typography.labelSmall,
                color = fgColor
            )
        }
        return
    }

    val displayValue = if (showScaleSuffix) {
        BidiText.ltr("${number.rawText} / 20")
    } else {
        BidiText.ltr(number.rawText)
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(bgColor)
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(
            text = displayValue,
            style = TabularGradeTextStyle.copy(fontWeight = FontWeight.Bold),
            color = fgColor
        )
    }
}

/**
 * Matte circular average ring.
 * Set `onDarkHero = true` when placed inside the deep matte pine #1B4D3E hero card.
 */
@Composable
fun VerbatimCircularAverageRing(
    average: VerbatimNumber?,
    label: String,
    size: Dp = 92.dp,
    strokeWidthDp: Dp = 9.dp,
    onDarkHero: Boolean = false,
    modifier: Modifier = Modifier
) {
    val strings = LocalDarajaStrings.current
    val isDark = LocalIsDarkTheme.current

    val activeColor = when {
        onDarkHero && average == null -> MatteHeroSubtext
        onDarkHero && average != null && average.numericValue >= 10.0 -> MatteHeroText
        onDarkHero -> Color(0xFFF2B588)
        average == null -> MaterialTheme.colorScheme.onSurfaceVariant
        else -> gradeColorFor(average.numericValue, isDark = isDark)
    }
    val trackColor = when {
        onDarkHero -> MatteHeroBadgeBg
        isDark -> MatteDarkTinted
        else -> MatteTintedSurface
    }
    val valueTextColor = when {
        onDarkHero -> MatteHeroText
        average == null -> MaterialTheme.colorScheme.onSurfaceVariant
        else -> MaterialTheme.colorScheme.onSurface
    }
    val subTextColor = when {
        onDarkHero -> MatteHeroSubtext
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(size)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeWidth = strokeWidthDp.toPx()
                val arcW = maxOf(this.size.width - strokeWidth, 4f)
                val arcH = maxOf(this.size.height - strokeWidth, 4f)
                val arcSize = Size(arcW, arcH)
                val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)

                drawArc(
                    color = trackColor,
                    startAngle = -90f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )

                if (average != null) {
                    val fraction = ((average.numericValue / 20.0).coerceIn(0.0, 1.0)).toFloat()
                    drawArc(
                        color = activeColor,
                        startAngle = -90f,
                        sweepAngle = 360f * fraction,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                    )
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (average == null) {
                    Text(
                        text = strings.missingDash,
                        style = TabularGradeTextStyle.copy(fontSize = 18.sp),
                        color = subTextColor
                    )
                    Text(
                        text = strings.notPublishedYet,
                        style = MaterialTheme.typography.labelSmall,
                        color = subTextColor,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 8.dp),
                        maxLines = 2
                    )
                } else {
                    Text(
                        text = BidiText.ltr(average.rawText),
                        style = TabularGradeTextStyle.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold),
                        color = valueTextColor
                    )
                    Text(
                        text = BidiText.ltr("/ 20"),
                        style = MaterialTheme.typography.labelSmall,
                        color = subTextColor
                    )
                }
            }
        }
        if (label.isNotBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = subTextColor,
                textAlign = TextAlign.Center
            )
        }
    }
}

@Composable
fun DarajaLoadingSkeleton(
    cardCount: Int = 3,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val reducedMotion = rememberReducedMotion()
    val transition = rememberInfiniteTransition(label = "skeleton_pulse")
    val alpha by if (reducedMotion) {
        remember { androidx.compose.runtime.mutableFloatStateOf(0.8f) }
    } else {
        transition.animateFloat(
            initialValue = 0.55f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 850, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "skeleton_alpha"
        )
    }

    val barBase = if (isDark) MatteDarkTinted else MatteTintedSurface
    val barColor = barBase.copy(alpha = alpha)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("loading_skeleton"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        repeat(cardCount) {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.55f)
                            .height(16.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(barColor)
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.35f)
                            .height(12.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(barColor)
                    )
                }
            }
        }
    }
}

@Composable
fun AuroraStateIllustration(
    title: String,
    subtitle: String? = null,
    accentColor: Color = MattePrimary,
    badgeBgColor: Color? = null,
    actionButton: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    val resolvedBg = badgeBgColor ?: if (isDark) MatteDarkTinted else MatteTintedSurface
    val resolvedFg = if (isDark) MatteDarkPrimary else accentColor
    GlassCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("empty_or_error_state_card")
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
        ) {
            MintIconBadge(
                icon = Icons.Rounded.Inbox,
                containerSize = 48.dp,
                iconSize = 26.dp,
                cornerRadius = 14.dp,
                tint = resolvedFg,
                backgroundColor = resolvedBg
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
            if (actionButton != null) {
                Spacer(modifier = Modifier.height(4.dp))
                actionButton()
            }
        }
    }
}

@Composable
fun GlobalErrorBoundaryScreen(
    diagnosticMessage: String,
    onRetrySync: () -> Unit,
    onSignOutAndReset: () -> Unit,
    modifier: Modifier = Modifier
) {
    val strings = LocalDarajaStrings.current
    val isDark = LocalIsDarkTheme.current

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
            .testTag("global_error_boundary_screen")
    ) {
        GlassCard(
            cornerRadius = 24.dp,
            contentPadding = 20.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                MintIconBadge(
                    icon = Icons.Rounded.ErrorOutline,
                    tint = if (isDark) Color(0xFFE58288) else StatusErrorFg,
                    backgroundColor = if (isDark) Color(0xFF3C1A1E) else StatusErrorBg,
                    containerSize = 52.dp,
                    iconSize = 28.dp,
                    cornerRadius = 14.dp
                )
                Text(
                    text = strings.serverDownError,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Button(
                        onClick = onRetrySync,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MatteHeroSurface,
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text(strings.retryButton)
                    }
                    OutlinedButton(
                        onClick = onSignOutAndReset,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, StatusErrorFg),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text(strings.wipeAndLogoutButton, color = StatusErrorFg)
                    }
                }
            }
        }
    }
}
