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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.example.api.VerbatimNumber
import com.example.ui.theme.AuroraCyan
import com.example.ui.theme.AuroraDarkBackground
import com.example.ui.theme.AuroraLightBackground
import com.example.ui.theme.AuroraMagenta
import com.example.ui.theme.AuroraViolet
import com.example.ui.theme.GradeAmber
import com.example.ui.theme.GradeCoral
import com.example.ui.theme.GradeEmerald
import com.example.ui.theme.GradeUnpublished
import com.example.ui.theme.LocalDarajaStrings
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.TabularGradeTextStyle
import com.example.ui.theme.gradeColorFor
import com.example.viewmodel.StepStatus
import com.example.viewmodel.SyncStepDiagnostic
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
 * Full-screen Aurora Glass background (#0B0B1A dark / #F5F6FF pearl light).
 *
 * Layout Safety Guarantees:
 * - Solid fallback background color on the root Box (#0B0B1A dark / #F5F6FF light).
 * - Decorative Aurora Canvas layer is explicitly fixed at `zIndex(-1f)` with zero pointer/touch
 *   consumption (`pointer-events: none` equivalent).
 * - Foreground content is placed in a `zIndex(1f)` Box above the aurora layer.
 * - All radialGradient radii are clamped with `maxOf(..., 1f)` so zero-dimension layout passes
 *   can never throw an IllegalArgumentException.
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
                animation = tween(durationMillis = 22000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "aurora_phase"
        )
    }

    val baseBg = if (isDark) AuroraDarkBackground else AuroraLightBackground
    val blobAlphaMultiplier = if (isDark) 0.22f else 0.14f

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(baseBg)
    ) {
        // Fixed background canvas layer at zIndex(-1f), non-interactive (pointer-events: none)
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
                    x = w * (0.22f + 0.12f * cos(phase)),
                    y = h * (0.18f + 0.08f * sin(phase))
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

                val cRadius = maxOf(r * 0.95f, 10f)
                val cCenter = Offset(
                    x = w * (0.82f + 0.10f * sin(phase * 0.8f)),
                    y = h * (0.46f + 0.10f * cos(phase * 0.8f))
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            AuroraCyan.copy(alpha = blobAlphaMultiplier * 0.9f),
                            Color.Transparent
                        ),
                        center = cCenter,
                        radius = cRadius
                    ),
                    radius = cRadius,
                    center = cCenter
                )

                val mRadius = maxOf(r * 0.9f, 10f)
                val mCenter = Offset(
                    x = w * (0.35f + 0.14f * sin(phase + 1.4f)),
                    y = h * (0.82f + 0.08f * cos(phase + 1.4f))
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            AuroraMagenta.copy(alpha = blobAlphaMultiplier * 0.8f),
                            Color.Transparent
                        ),
                        center = mCenter,
                        radius = mRadius
                    ),
                    radius = mRadius,
                    center = mCenter
                )
            }
        }

        // Foreground content strictly above the background at zIndex(1f)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .zIndex(1f),
            content = content
        )
    }
}

/**
 * Glass surface card:
 * - 24.dp corner radius
 * - 1.dp white 10% hairline border
 * - subtle inner top highlight
 * - optional soft colored glow (with safe >1f radius check)
 * - press-scale 0.97 when interactive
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
        targetValue = if (onClick != null && isPressed) 0.97f else 1f,
        animationSpec = tween(durationMillis = 120),
        label = "press_scale"
    )

    val shape = RoundedCornerShape(24.dp)
    val surfaceColor = if (isDark) {
        Color(0xFF15162E).copy(alpha = 0.88f)
    } else {
        Color.White.copy(alpha = 0.90f)
    }
    val borderColor = if (isDark) {
        Color.White.copy(alpha = 0.12f)
    } else {
        AuroraViolet.copy(alpha = 0.18f)
    }

    val baseMod = modifier
        .scale(scale.coerceIn(0.95f, 1.0f))
        .clip(shape)
        .background(
            brush = Brush.verticalGradient(
                colors = listOf(
                    if (isDark) Color(0xFF1D1F3E).copy(alpha = 0.92f) else Color.White.copy(alpha = 0.96f),
                    surfaceColor
                )
            )
        )
        .let { m ->
            if (glowColor != null) {
                m.drawBehind {
                    val safeRadius = maxOf(size.maxDimension * 0.75f, 10f)
                    if (size.width > 1f && size.height > 1f) {
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(
                                    glowColor.copy(alpha = if (isDark) 0.15f else 0.10f),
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
        .border(
            BorderStroke(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        if (isDark) Color.White.copy(alpha = 0.22f) else AuroraViolet.copy(alpha = 0.24f),
                        borderColor
                    )
                )
            ),
            shape = shape
        )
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
        modifier = baseMod.padding(18.dp),
        content = content
    )
}

/**
 * Mandatory provenance bar shown at the top of every data screen:
 * - "Official source: PROGRES"
 * - "Last synced: <time>"
 * - Visible "Stale – offline" badge when cached/offline data is shown.
 */
@Composable
fun OfficialSourceHeader(
    lastSyncedIso: String?,
    isStaleOffline: Boolean,
    onRefresh: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val strings = LocalDarajaStrings.current
    val isDark = LocalIsDarkTheme.current

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("official_source_banner"),
        shape = RoundedCornerShape(16.dp),
        color = if (isDark) Color(0xFF171934) else AuroraViolet.copy(alpha = 0.08f),
        border = BorderStroke(
            1.dp,
            if (isStaleOffline) GradeAmber.copy(alpha = 0.55f)
            else Color.White.copy(alpha = 0.14f)
        )
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Default.VerifiedUser,
                        contentDescription = strings.officialSource,
                        tint = AuroraCyan,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = strings.officialSource,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                if (onRefresh != null) {
                    IconButton(
                        onClick = onRefresh,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("refresh_progres_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Refresh,
                            contentDescription = strings.refreshData,
                            tint = AuroraCyan,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${strings.lastSyncedPrefix} ${lastSyncedIso ?: strings.missingDash}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (isStaleOffline) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(GradeAmber.copy(alpha = 0.18f))
                            .border(1.dp, GradeAmber.copy(alpha = 0.5f), RoundedCornerShape(50))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                            .testTag("stale_offline_badge")
                    ) {
                        Icon(
                            imageVector = Icons.Default.CloudOff,
                            contentDescription = strings.staleOfflineBadge,
                            tint = GradeAmber,
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = strings.staleOfflineBadge,
                            style = MaterialTheme.typography.labelSmall,
                            color = GradeAmber,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

/**
 * Verbatim grade badge:
 * - If `number == null`: renders "—" and "Not published yet" (NEVER shows 0).
 * - If `number != null`: renders `number.rawText` verbatim from the server immediately
 *   with guaranteed 100% visibility (never stuck at 0 or opacity 0).
 * - Applies visual-only color cues on the /20 scale: >=16 emerald #34D399, 12-16 cyan, 10-12 amber #FBBF24, <10 coral #FB7185.
 */
@Composable
fun VerbatimGradeBadge(
    number: VerbatimNumber?,
    modifier: Modifier = Modifier,
    showScaleSuffix: Boolean = true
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
                style = TabularGradeTextStyle.copy(fontSize = 20.sp),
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

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(badgeColor.copy(alpha = 0.16f))
            .border(1.dp, badgeColor.copy(alpha = 0.50f), RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = number.rawText,
                style = TabularGradeTextStyle.copy(fontSize = 18.sp),
                color = badgeColor
            )
            if (showScaleSuffix) {
                Text(
                    text = " /20",
                    style = TabularGradeTextStyle.copy(fontSize = 11.sp),
                    color = badgeColor.copy(alpha = 0.80f)
                )
            }
        }
    }
}

/**
 * Circular progress ring for official semester/annual averages.
 * Displays the exact verbatim server value `average.rawText` immediately with safe fallback.
 * If `average == null`, displays "—" and "Not published yet".
 */
@Composable
fun VerbatimCircularAverageRing(
    average: VerbatimNumber?,
    label: String,
    size: Dp = 116.dp,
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
                val strokeWidth = 10.dp.toPx()
                val arcW = maxOf(this.size.width - strokeWidth, 4f)
                val arcH = maxOf(this.size.height - strokeWidth, 4f)
                val arcSize = Size(arcW, arcH)
                val topLeft = Offset(strokeWidth / 2f, strokeWidth / 2f)

                drawArc(
                    color = ringColor.copy(alpha = 0.18f),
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
                        brush = Brush.sweepGradient(
                            colors = listOf(AuroraViolet, ringColor, AuroraCyan, AuroraViolet)
                        ),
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
                        style = TabularGradeTextStyle.copy(fontSize = 24.sp),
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
                        text = average.rawText,
                        style = TabularGradeTextStyle.copy(fontSize = 22.sp),
                        color = ringColor
                    )
                    Text(
                        text = "/ 20",
                        style = TabularGradeTextStyle.copy(fontSize = 11.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center
        )
    }
}

/**
 * Post-Login Loading & Sync Pipeline Card:
 * Shows immediate visual progress right after login ("Login OK → loading student profile & enrollments...")
 * and lists each endpoint's status so the screen is never empty or ambiguous.
 */
@Composable
fun PostLoginSyncPipelineCard(
    isLoading: Boolean,
    currentLoadingStep: String?,
    diagnostics: List<SyncStepDiagnostic>,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    GlassCard(
        glowColor = if (diagnostics.any { it.status == StepStatus.FAILED }) GradeAmber else AuroraCyan,
        modifier = modifier
            .fillMaxWidth()
            .testTag("post_login_sync_pipeline_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    if (isLoading) {
                        CircularProgressIndicator(
                            color = AuroraCyan,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(18.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = GradeEmerald,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = currentLoadingStep ?: "Login OK → PROGRES Sync Status",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                if (!isLoading) {
                    OutlinedButton(
                        onClick = onRetry,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, AuroraCyan.copy(alpha = 0.5f))
                    ) {
                        Text("Retry", color = AuroraCyan, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }

            diagnostics.forEach { diag ->
                val statusColor = when (diag.status) {
                    StepStatus.SUCCESS -> GradeEmerald
                    StepStatus.CACHED_OFFLINE -> GradeAmber
                    StepStatus.LOADING -> AuroraCyan
                    StepStatus.FAILED -> GradeCoral
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "• ${diag.stepName}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = diag.detail,
                        style = TabularGradeTextStyle.copy(fontSize = 11.sp),
                        color = statusColor
                    )
                }
            }
        }
    }
}

/**
 * Visible Global ErrorBoundary Screen:
 * Rendered if any fatal or unhandled error occurs, showing the exact failing step and error type
 * without ever exposing passwords, tokens, or personal data.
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
            .background(AuroraDarkBackground)
            .padding(24.dp)
            .testTag("global_error_boundary_screen")
    ) {
        GlassCard(
            glowColor = GradeCoral,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(
                    imageVector = Icons.Default.ErrorOutline,
                    contentDescription = "Error Boundary",
                    tint = GradeCoral,
                    modifier = Modifier.size(48.dp)
                )
                Text(
                    text = "Error Boundary — Diagnostic Report",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = diagnosticMessage,
                    style = TabularGradeTextStyle.copy(fontSize = 13.sp),
                    color = GradeCoral,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(GradeCoral.copy(alpha = 0.14f))
                        .padding(12.dp)
                )
                Text(
                    text = "No passwords, session tokens, or personal student identifiers are included in this message.",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFB4B9D6),
                    textAlign = TextAlign.Center
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Button(
                        onClick = onRetrySync,
                        colors = ButtonDefaults.buttonColors(containerColor = AuroraViolet),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(strings.refreshData, color = Color.White)
                    }
                    OutlinedButton(
                        onClick = onSignOutAndReset,
                        border = BorderStroke(1.dp, GradeCoral),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(strings.wipeAndLogoutButton, color = GradeCoral)
                    }
                }
            }
        }
    }
}

/**
 * Custom inline vector/canvas illustration for empty, error, or unverified states.
 */
@Composable
fun AuroraStateIllustration(
    title: String,
    subtitle: String,
    accentColor: Color = AuroraCyan,
    actionButton: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    GlassCard(
        glowColor = accentColor,
        modifier = modifier
            .fillMaxWidth()
            .testTag("empty_or_error_state_card")
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp)
        ) {
            Canvas(modifier = Modifier.size(72.dp)) {
                val w = size.width
                val h = size.height
                if (w > 1f && h > 1f) {
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(accentColor.copy(alpha = 0.32f), Color.Transparent),
                            radius = maxOf(w * 0.5f, 4f)
                        ),
                        radius = maxOf(w * 0.5f, 4f)
                    )
                    val diamond = Path().apply {
                        moveTo(w * 0.5f, h * 0.12f)
                        lineTo(w * 0.86f, h * 0.5f)
                        lineTo(w * 0.5f, h * 0.88f)
                        lineTo(w * 0.14f, h * 0.5f)
                        close()
                    }
                    drawPath(
                        path = diamond,
                        color = accentColor,
                        style = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round)
                    )
                    drawCircle(
                        color = AuroraViolet,
                        radius = 5.dp.toPx(),
                        center = Offset(w * 0.5f, h * 0.5f)
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (actionButton != null) {
                Spacer(modifier = Modifier.height(14.dp))
                actionButton()
            }
        }
    }
}
