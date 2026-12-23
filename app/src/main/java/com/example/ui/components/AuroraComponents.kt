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
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Inbox
import androidx.compose.material.icons.outlined.Refresh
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
import androidx.compose.ui.zIndex
import com.example.api.VerbatimNumber
import com.example.i18n.BidiText
import com.example.ui.theme.AuroraDarkBackground
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.GradeCoral
import com.example.ui.theme.GradeUnpublished
import com.example.ui.theme.LocalDarajaStrings
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.MintAccent
import com.example.ui.theme.MintBgEnd
import com.example.ui.theme.MintBgMid
import com.example.ui.theme.MintBgTop
import com.example.ui.theme.MintGlowStartMid
import com.example.ui.theme.MintGlowTopEnd
import com.example.ui.theme.MintIconBg
import com.example.ui.theme.MintIconFg
import com.example.ui.theme.MintRingText
import com.example.ui.theme.MintRingTrack
import com.example.ui.theme.MintShadowTint
import com.example.ui.theme.MintWarningAmber
import com.example.ui.theme.TabularGradeTextStyle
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
 * Light Glass / Mint Edition background:
 * - Soft diagonal gradient #F8FCF9 -> #EDF7F0 -> #F8FBF8
 * - Two calm static radial mint glows (#97E0B9 at 28% top-end, #CFEFDC at 55% start-middle)
 * - No spinning orbits or distracting animated blobs
 */
@Composable
fun AuroraBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = LocalIsDarkTheme.current

    val bgBrush = remember(isDark) {
        if (isDark) {
            Brush.linearGradient(
                colors = listOf(AuroraDarkBackground, Color(0xFF0F1E18), AuroraDarkBackground)
            )
        } else {
            Brush.linearGradient(
                colors = listOf(MintBgTop, MintBgMid, MintBgEnd)
            )
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgBrush)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .zIndex(-1f)
        ) {
            val w = size.width
            val h = size.height
            if (w > 1f && h > 1f) {
                val topEndRadius = maxOf(w * 0.85f, 12f)
                val topEndCenter = Offset(x = w * 0.92f, y = h * 0.08f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            MintGlowTopEnd.copy(alpha = if (isDark) 0.08f else 0.28f),
                            Color.Transparent
                        ),
                        center = topEndCenter,
                        radius = topEndRadius
                    ),
                    radius = topEndRadius,
                    center = topEndCenter
                )

                val startMidRadius = maxOf(w * 0.78f, 12f)
                val startMidCenter = Offset(x = w * 0.06f, y = h * 0.44f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            MintGlowStartMid.copy(alpha = if (isDark) 0.06f else 0.55f),
                            Color.Transparent
                        ),
                        center = startMidCenter,
                        radius = startMidRadius
                    ),
                    radius = startMidRadius,
                    center = startMidCenter
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .zIndex(1f),
            content = content
        )
    }
}

/**
 * Light Glass Mint Card:
 * - Default 23.dp radius (pass 28.dp for hero, 20.dp for stat/quick tiles)
 * - White 68% translucent surface, 1.dp white 95% border, soft #36694B 7% shadow
 * - Subtle press scale animation when clickable
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    glowColor: Color? = null,
    cornerRadius: Dp = 23.dp,
    contentPadding: Dp = 16.dp,
    backgroundBrush: Brush? = null,
    borderColorOverride: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (onClick != null && isPressed) 0.98f else 1f,
        animationSpec = tween(durationMillis = 120),
        label = "press_scale"
    )

    val shape = RoundedCornerShape(cornerRadius)
    val surfaceColor = if (isDark) {
        Color(0xFF14241E).copy(alpha = 0.88f)
    } else {
        Color.White.copy(alpha = 0.68f)
    }
    val borderColor = borderColorOverride ?: if (isDark) {
        Color.White.copy(alpha = 0.12f)
    } else {
        Color.White.copy(alpha = 0.95f)
    }

    val shadowColor = if (isDark) Color.Black.copy(alpha = 0.35f) else MintShadowTint.copy(alpha = 0.07f)

    val baseMod = modifier
        .scale(scale.coerceIn(0.96f, 1.0f))
        .shadow(
            elevation = if (isDark) 6.dp else 10.dp,
            shape = shape,
            ambientColor = shadowColor,
            spotColor = shadowColor,
            clip = false
        )
        .clip(shape)
        .let { m ->
            if (backgroundBrush != null) m.background(backgroundBrush)
            else m.background(surfaceColor)
        }
        .let { m ->
            if (glowColor != null) {
                m.drawBehind {
                    val safeRadius = maxOf(size.maxDimension * 0.72f, 10f)
                    if (size.width > 1f && size.height > 1f) {
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    glowColor.copy(alpha = if (isDark) 0.07f else 0.06f),
                                    Color.Transparent
                                ),
                                center = Offset(size.width * 0.85f, size.height * 0.2f),
                                radius = safeRadius
                            )
                        )
                    }
                }
            } else m
        }
        .border(BorderStroke(1.dp, borderColor), shape = shape)
        .let { m ->
            if (onClick != null) {
                m.clickable(
                    interactionSource = interactionSource,
                    indication = androidx.compose.material3.ripple(),
                    onClick = onClick
                )
            } else m
        }

    Box(
        modifier = baseMod.padding(contentPadding),
        content = content
    )
}

/**
 * Reusable 15.dp rounded icon badge (#E8F7ED tint with #3A9868 icon in Light mode).
 */
@Composable
fun MintIconBadge(
    icon: ImageVector,
    contentDescription: String? = null,
    modifier: Modifier = Modifier,
    containerSize: Dp = 40.dp,
    iconSize: Dp = 20.dp,
    cornerRadius: Dp = 15.dp,
    tint: Color? = null,
    backgroundColor: Color? = null
) {
    val isDark = LocalIsDarkTheme.current
    val resolvedBg = backgroundColor ?: if (isDark) MintAccent.copy(alpha = 0.16f) else MintIconBg
    val resolvedTint = tint ?: if (isDark) MintAccent else MintIconFg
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
 * Clean Screen Header Pattern (no decorative logos).
 */
@Composable
fun DarajaScreenHeader(
    title: String,
    subtitle: String? = null,
    lastSyncedIso: String? = null,
    isStaleOffline: Boolean = false,
    onRefresh: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isDark = LocalIsDarkTheme.current
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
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
                            .size(38.dp)
                            .clip(RoundedCornerShape(15.dp))
                            .background(if (isDark) MintAccent.copy(alpha = 0.14f) else MintIconBg)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = strings.refreshData,
                            tint = if (isDark) MintAccent else EmeraldDeep,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }

        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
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
                        .background(MintWarningAmber.copy(alpha = 0.14f))
                        .border(1.dp, MintWarningAmber.copy(alpha = 0.42f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                        .testTag("stale_offline_badge")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CloudOff,
                        contentDescription = strings.staleOfflineBadge,
                        tint = MintWarningAmber,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = strings.staleOfflineBadge,
                        style = MaterialTheme.typography.labelSmall,
                        color = MintWarningAmber,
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
                    imageVector = Icons.Outlined.Refresh,
                    contentDescription = strings.refreshData,
                    tint = if (isDark) MintAccent else EmeraldDeep,
                    modifier = Modifier.size(18.dp)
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
    val badgeColor = gradeColorFor(number?.numericValue, isDark = isDark)

    if (number == null) {
        Column(
            horizontalAlignment = Alignment.End,
            modifier = modifier
        ) {
            Text(
                text = strings.missingDash,
                style = TabularGradeTextStyle,
                color = GradeUnpublished
            )
            Text(
                text = strings.notPublishedYet,
                style = MaterialTheme.typography.labelSmall,
                color = GradeUnpublished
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
            .clip(RoundedCornerShape(12.dp))
            .background(badgeColor.copy(alpha = if (isDark) 0.16f else 0.12f))
            .border(1.dp, badgeColor.copy(alpha = 0.28f), RoundedCornerShape(12.dp))
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(
            text = displayValue,
            style = TabularGradeTextStyle,
            color = badgeColor
        )
    }
}

/**
 * Conic-style average ring using #66C991 track over #E2EEE6 with #285A3D text in Light mode.
 */
@Composable
fun VerbatimCircularAverageRing(
    average: VerbatimNumber?,
    label: String,
    size: Dp = 92.dp,
    strokeWidthDp: Dp = 9.dp,
    trackColorOverride: Color? = null,
    modifier: Modifier = Modifier
) {
    val strings = LocalDarajaStrings.current
    val isDark = LocalIsDarkTheme.current
    val activeColor = when {
        average == null -> GradeUnpublished
        !isDark && average.numericValue >= 10.0 -> MintAccent
        !isDark -> MintWarningAmber
        else -> gradeColorFor(average.numericValue, isDark = true)
    }
    val trackColor = trackColorOverride ?: if (isDark) Color.White.copy(alpha = 0.12f) else MintRingTrack
    val textColor = if (average == null) {
        GradeUnpublished
    } else if (isDark) {
        activeColor
    } else {
        MintRingText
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

            // Crisp inner surface circle for clean contrast like the Light Glass Mint hero
            if (!isDark) {
                Box(
                    modifier = Modifier
                        .size(size - (strokeWidthDp * 2) - 4.dp)
                        .clip(RoundedCornerShape(percent = 50))
                        .background(Color.White.copy(alpha = 0.72f))
                )
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                if (average == null) {
                    Text(
                        text = strings.missingDash,
                        style = TabularGradeTextStyle.copy(fontSize = 18.sp),
                        color = GradeUnpublished
                    )
                    Text(
                        text = strings.notPublishedYet,
                        style = MaterialTheme.typography.labelSmall,
                        color = GradeUnpublished,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 8.dp),
                        maxLines = 2
                    )
                } else {
                    Text(
                        text = BidiText.ltr(average.rawText),
                        style = TabularGradeTextStyle.copy(fontSize = 18.sp, fontWeight = FontWeight.Bold),
                        color = textColor
                    )
                    Text(
                        text = BidiText.ltr("/ 20"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        if (label.isNotBlank()) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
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
        remember { androidx.compose.runtime.mutableFloatStateOf(0.5f) }
    } else {
        transition.animateFloat(
            initialValue = 0.35f,
            targetValue = 0.75f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 900, easing = LinearEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "skeleton_alpha"
        )
    }

    val barColor = if (isDark) {
        Color.White.copy(alpha = 0.14f * alpha)
    } else {
        MintAccent.copy(alpha = 0.25f * alpha)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("loading_skeleton"),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        repeat(cardCount) {
            GlassCard(modifier = Modifier.fillMaxWidth()) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
    accentColor: Color = EmeraldDeep,
    actionButton: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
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
                icon = Icons.Outlined.Inbox,
                containerSize = 48.dp,
                iconSize = 24.dp,
                tint = accentColor
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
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

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxSize()
            .padding(16.dp)
            .testTag("global_error_boundary_screen")
    ) {
        GlassCard(modifier = Modifier.fillMaxWidth()) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                MintIconBadge(
                    icon = Icons.Outlined.ErrorOutline,
                    tint = GradeCoral,
                    backgroundColor = GradeCoral.copy(alpha = 0.14f),
                    containerSize = 52.dp,
                    iconSize = 28.dp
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
                        shape = RoundedCornerShape(18.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = EmeraldDeep,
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
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.dp, GradeCoral.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text(strings.wipeAndLogoutButton, color = GradeCoral)
                    }
                }
            }
        }
    }
}
