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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.example.ui.theme.AuroraCyan
import com.example.ui.theme.AuroraDarkBackground
import com.example.ui.theme.AuroraLightBackground
import com.example.ui.theme.AuroraViolet
import com.example.ui.theme.GradeAmber
import com.example.ui.theme.GradeCoral
import com.example.ui.theme.GradeUnpublished
import com.example.ui.theme.LocalDarajaStrings
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.TabularGradeTextStyle
import com.example.ui.theme.gradeColorFor
import kotlin.math.cos
import kotlin.math.sin

/**
 * Checks if the user has reduced motion enabled at the OS level.
 */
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
 * Calm Aurora background (#0B0B1A dark / #F5F6FF pearl light).
 * - Fixed at `zIndex(-1f)` with zero touch interception.
 * - Foreground content sits in a `zIndex(1f)` Box above a solid fallback background.
 * - Uses at most 2 calm accent colors (AuroraViolet & AuroraCyan) at low opacity for AA contrast.
 */
@Composable
fun AuroraBackground(
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val reducedMotion = rememberReducedMotion()
    val infiniteTransition = rememberInfiniteTransition(label = "aurora_blobs")

    val phase by if (reducedMotion) {
        remember { androidx.compose.runtime.mutableFloatStateOf(0.35f) }
    } else {
        infiniteTransition.animateFloat(
            initialValue = 0f,
            targetValue = (2 * Math.PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 28000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "aurora_phase"
        )
    }

    val baseBg = if (isDark) AuroraDarkBackground else AuroraLightBackground
    val blobAlphaMultiplier = if (isDark) 0.10f else 0.06f

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(baseBg)
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .zIndex(-1f)
        ) {
            val w = size.width
            val h = size.height
            if (w > 1f && h > 1f) {
                val r = maxOf(maxOf(w, h) * 0.55f, 10f)

                val vCenter = Offset(
                    x = w * (0.20f + 0.08f * cos(phase)),
                    y = h * (0.16f + 0.06f * sin(phase))
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            AuroraViolet.copy(alpha = blobAlphaMultiplier),
                            Color.Transparent
                        ),
                        center = vCenter,
                        radius = r
                    ),
                    radius = r,
                    center = vCenter
                )

                val cRadius = maxOf(r * 0.90f, 10f)
                val cCenter = Offset(
                    x = w * (0.80f + 0.08f * sin(phase * 0.8f)),
                    y = h * (0.55f + 0.06f * cos(phase * 0.8f))
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            AuroraCyan.copy(alpha = blobAlphaMultiplier * 0.85f),
                            Color.Transparent
                        ),
                        center = cCenter,
                        radius = cRadius
                    ),
                    radius = cRadius,
                    center = cCenter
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
 * Unified Design System Card:
 * - 20.dp corner radius
 * - 16.dp internal padding
 * - Subtle calm border & high-contrast surface
 * - Single subtle press scale animation when clickable
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    glowColor: Color? = null,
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

    val shape = RoundedCornerShape(20.dp)
    val surfaceColor = if (isDark) {
        Color(0xFF14162B).copy(alpha = 0.94f)
    } else {
        Color.White.copy(alpha = 0.96f)
    }
    val borderColor = if (isDark) {
        Color.White.copy(alpha = 0.10f)
    } else {
        Color(0xFFCBD5E1).copy(alpha = 0.75f)
    }

    val baseMod = modifier
        .scale(scale.coerceIn(0.96f, 1.0f))
        .clip(shape)
        .background(surfaceColor)
        .let { m ->
            if (glowColor != null) {
                m.drawBehind {
                    val safeRadius = maxOf(size.maxDimension * 0.75f, 10f)
                    if (size.width > 1f && size.height > 1f) {
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    glowColor.copy(alpha = if (isDark) 0.06f else 0.04f),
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
        modifier = baseMod.padding(16.dp),
        content = content
    )
}

/**
 * Unified Screen Header Pattern:
 * - Screen title (24.sp) + optional subtitle (15.sp)
 * - Small, discreet "Last synced: <time>" line and "Stale – offline" badge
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
                    modifier = Modifier
                        .size(40.dp)
                        .testTag("refresh_progres_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = strings.refreshData,
                        tint = AuroraCyan,
                        modifier = Modifier.size(20.dp)
                    )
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

/**
 * Small, discreet "Last synced: <time>" line and "Stale – offline" badge
 * to protect academic accuracy without visual clutter.
 */
@Composable
fun OfficialSourceHeader(
    lastSyncedIso: String?,
    isStaleOffline: Boolean,
    onRefresh: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val strings = LocalDarajaStrings.current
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
                        .clip(RoundedCornerShape(8.dp))
                        .background(GradeAmber.copy(alpha = 0.16f))
                        .border(1.dp, GradeAmber.copy(alpha = 0.45f), RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                        .testTag("stale_offline_badge")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CloudOff,
                        contentDescription = strings.staleOfflineBadge,
                        tint = GradeAmber,
                        modifier = Modifier.size(12.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = strings.staleOfflineBadge,
                        style = MaterialTheme.typography.labelSmall,
                        color = GradeAmber,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        if (onRefresh != null) {
            IconButton(
                onClick = onRefresh,
                modifier = Modifier
                    .size(36.dp)
                    .testTag("refresh_progres_button")
            ) {
                Icon(
                    imageVector = Icons.Outlined.Refresh,
                    contentDescription = strings.refreshData,
                    tint = AuroraCyan,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

/**
 * Verbatim grade badge:
 * - If `number == null`: renders "—" and "Not published yet" (NEVER shows 0).
 * - If `number != null`: renders `number.rawText` verbatim from the server with Bidi LTR isolation
 *   and tabular numerals (`tnum`).
 */
@Composable
fun VerbatimGradeBadge(
    number: VerbatimNumber?,
    modifier: Modifier = Modifier,
    showScaleSuffix: Boolean = false
) {
    val strings = LocalDarajaStrings.current
    val badgeColor = gradeColorFor(number?.numericValue)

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
            .background(badgeColor.copy(alpha = 0.14f))
            .border(1.dp, badgeColor.copy(alpha = 0.40f), RoundedCornerShape(12.dp))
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
 * Circular progress ring for official semester/annual averages.
 * Displays the exact verbatim server value `average.rawText` with Bidi LTR isolation.
 * If `average == null`, displays "—" and "Not published yet".
 */
@Composable
fun VerbatimCircularAverageRing(
    average: VerbatimNumber?,
    label: String,
    size: Dp = 96.dp,
    modifier: Modifier = Modifier
) {
    val strings = LocalDarajaStrings.current
    val ringColor = gradeColorFor(average?.numericValue)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(size)
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val strokeWidth = 8.dp.toPx()
                val arcW = maxOf(this.size.width - strokeWidth, 4f)
                val arcH = maxOf(this.size.height - strokeWidth, 4f)
                val arcSize = Size(arcW, arcH)
                val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)

                drawArc(
                    color = ringColor.copy(alpha = 0.16f),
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
                        color = ringColor,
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
                        color = GradeUnpublished
                    )
                    Text(
                        text = strings.notPublishedYet,
                        style = MaterialTheme.typography.labelSmall,
                        color = GradeUnpublished,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    )
                } else {
                    Text(
                        text = BidiText.ltr(average.rawText),
                        style = TabularGradeTextStyle.copy(fontSize = 18.sp),
                        color = ringColor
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

/**
 * Clean loading skeleton cards shown while official data is loading.
 */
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
        Color.White.copy(alpha = 0.12f * alpha)
    } else {
        Color(0xFF94A3B8).copy(alpha = 0.35f * alpha)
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

/**
 * Clean, calm empty state card without technical clutter or endpoint strings.
 */
@Composable
fun AuroraStateIllustration(
    title: String,
    subtitle: String? = null,
    accentColor: Color = AuroraCyan,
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
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Inbox,
                contentDescription = null,
                tint = accentColor.copy(alpha = 0.85f),
                modifier = Modifier.size(32.dp)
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

/**
 * Clean Global ErrorBoundary Screen:
 * Shows one short, clear sentence in the user's selected language plus a "Retry" button.
 */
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
                Icon(
                    imageVector = Icons.Outlined.ErrorOutline,
                    contentDescription = null,
                    tint = GradeCoral,
                    modifier = Modifier.size(36.dp)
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
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = AuroraViolet,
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
                        shape = RoundedCornerShape(16.dp),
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
