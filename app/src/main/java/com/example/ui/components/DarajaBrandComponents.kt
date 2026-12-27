package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.i18n.AppLanguage
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalDarajaPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Exact Daraja (درجة) 120×120 stepped-stairs vector logo mark in Compose Canvas:
 * - Rounded square (rx=30, rect 8,8,104,104) with gradient #1B6B4A -> #114831 & inner white 20% border
 * - Step 1: (28, 72, 22, 16) rx=5, gradient #CFEADF -> #91CBAE @ 72%
 * - Step 2: (49, 54, 22, 34) rx=5, gradient #CFEADF -> #91CBAE @ 88%
 * - Step 3: (70, 34, 22, 54) rx=5, solid #FFFFFF
 * - Diamond accent above Step 1: M40 31 L46 37 L40 43 L34 37 Z, fill #A6D9BE
 */
@Composable
fun DarajaLogoMark(
    size: Dp = 112.dp,
    animated: Boolean = true,
    showHalo: Boolean = false,
    showSheen: Boolean = false,
    animationKey: Int = 0,
    modifier: Modifier = Modifier
) {
    val reducedMotion = rememberReducedMotion()
    val shouldAnimate = animated && !reducedMotion

    val step1Anim = remember(animationKey) { Animatable(if (shouldAnimate) 0f else 1f) }
    val step2Anim = remember(animationKey) { Animatable(if (shouldAnimate) 0f else 1f) }
    val step3Anim = remember(animationKey) { Animatable(if (shouldAnimate) 0f else 1f) }
    val diamondAnim = remember(animationKey) { Animatable(if (shouldAnimate) 0f else 1f) }

    LaunchedEffect(shouldAnimate, animationKey) {
        if (!shouldAnimate) {
            step1Anim.snapTo(1f)
            step2Anim.snapTo(1f)
            step3Anim.snapTo(1f)
            diamondAnim.snapTo(1f)
            return@LaunchedEffect
        }
        launch {
            delay(80)
            step1Anim.animateTo(
                1f,
                spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow)
            )
        }
        launch {
            delay(220)
            step2Anim.animateTo(
                1f,
                spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow)
            )
        }
        launch {
            delay(360)
            step3Anim.animateTo(
                1f,
                spring(dampingRatio = 0.60f, stiffness = Spring.StiffnessMediumLow)
            )
        }
        launch {
            delay(520)
            diamondAnim.animateTo(
                1f,
                spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium)
            )
        }
    }

    val infinite = rememberInfiniteTransition(label = "daraja_logo_ambient")
    val haloScale by infinite.animateFloat(
        initialValue = 0.90f,
        targetValue = 1.12f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "logo_halo_scale"
    )
    val haloAlpha by infinite.animateFloat(
        initialValue = 0.14f,
        targetValue = 0.34f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "logo_halo_alpha"
    )
    val sheenOffset by infinite.animateFloat(
        initialValue = -0.8f,
        targetValue = 1.8f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "logo_sheen"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier.size(size)
    ) {
        if (showHalo) {
            val hScale = if (reducedMotion) 1f else haloScale
            val hAlpha = if (reducedMotion) 0.2f else haloAlpha
            Canvas(modifier = Modifier.fillMaxSize()) {
                val radius = this.size.minDimension * 0.58f * hScale
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF6FD49B).copy(alpha = hAlpha),
                            Color(0xFF2E7D52).copy(alpha = hAlpha * 0.35f),
                            Color.Transparent
                        ),
                        center = center,
                        radius = radius
                    ),
                    radius = radius,
                    center = center
                )
            }
        }

        Canvas(modifier = Modifier.fillMaxSize()) {
            val s = this.size.minDimension / 120f
            val rxOuter = 30f * s
            val outerLeft = 8f * s
            val outerTop = 8f * s
            val outerSize = 104f * s

            // Outer rounded square (#2BC48A -> #0F6A4A -> #0B5239)
            drawRoundRect(
                brush = Brush.linearGradient(
                    colors = listOf(Color(0xFF2BC48A), Color(0xFF0F6A4A), Color(0xFF0B5239)),
                    start = Offset(outerLeft, outerTop),
                    end = Offset(outerLeft + outerSize, outerTop + outerSize)
                ),
                topLeft = Offset(outerLeft, outerTop),
                size = Size(outerSize, outerSize),
                cornerRadius = CornerRadius(rxOuter, rxOuter)
            )

            // Clip inside square for bars + sheen
            val outerPath = Path().apply {
                addRoundRect(
                    androidx.compose.ui.geometry.RoundRect(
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
                    colors = listOf(Color(0xFFCFEADF), Color(0xFF91CBAE)),
                    start = Offset(28f * s, 54f * s),
                    end = Offset(71f * s, 88f * s)
                )

                // Step 1: (28, 72, 22, 16) rx=5, alpha 0.72
                val p1 = step1Anim.value.coerceIn(0f, 1.15f)
                val h1 = (16f * p1.coerceAtLeast(0f)) * s
                val y1 = (88f * s) - h1
                if (h1 > 0.5f) {
                    drawRoundRect(
                        brush = stepBrush,
                        topLeft = Offset(28f * s, y1),
                        size = Size(22f * s, h1),
                        cornerRadius = CornerRadius(5f * s, 5f * s),
                        alpha = 0.72f * p1.coerceIn(0f, 1f)
                    )
                }

                // Step 2: (49, 54, 22, 34) rx=5, alpha 0.88
                val p2 = step2Anim.value.coerceIn(0f, 1.15f)
                val h2 = (34f * p2.coerceAtLeast(0f)) * s
                val y2 = (88f * s) - h2
                if (h2 > 0.5f) {
                    drawRoundRect(
                        brush = stepBrush,
                        topLeft = Offset(49f * s, y2),
                        size = Size(22f * s, h2),
                        cornerRadius = CornerRadius(5f * s, 5f * s),
                        alpha = 0.88f * p2.coerceIn(0f, 1f)
                    )
                }

                // Step 3: (70, 34, 22, 54) rx=5, solid #FFFFFF
                val p3 = step3Anim.value.coerceIn(0f, 1.15f)
                val h3 = (54f * p3.coerceAtLeast(0f)) * s
                val y3 = (88f * s) - h3
                if (h3 > 0.5f) {
                    drawRoundRect(
                        color = Color.White,
                        topLeft = Offset(70f * s, y3),
                        size = Size(22f * s, h3),
                        cornerRadius = CornerRadius(5f * s, 5f * s),
                        alpha = p3.coerceIn(0f, 1f)
                    )
                }

                // Diamond accent above Step 1: M40 31 L46 37 L40 43 L34 37 Z, fill #A6D9BE
                val pd = diamondAnim.value.coerceIn(0f, 1.2f)
                if (pd > 0.02f) {
                    val riseY = (1f - pd.coerceIn(0f, 1f)) * 10f * s
                    translate(top = riseY) {
                        val diamond = Path().apply {
                            moveTo(40f * s, 31f * s)
                            lineTo(46f * s, 37f * s)
                            lineTo(40f * s, 43f * s)
                            lineTo(34f * s, 37f * s)
                            close()
                        }
                        drawPath(
                            path = diamond,
                            color = Color(0xFFA7F3D0),
                            alpha = pd.coerceIn(0f, 1f)
                        )
                    }
                }

                // Optional subtle diagonal sheen sweep
                if (showSheen && !reducedMotion) {
                    val bandX = sheenOffset * this.size.width
                    drawRect(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                Color.Transparent,
                                Color.White.copy(alpha = 0.22f),
                                Color.Transparent
                            ),
                            start = Offset(bandX - 28f * s, 0f),
                            end = Offset(bandX + 28f * s, 60f * s)
                        ),
                        size = this.size
                    )
                }
            }

            // Inner white 20% border stroke
            drawRoundRect(
                color = Color.White.copy(alpha = 0.20f),
                topLeft = Offset(outerLeft, outerTop),
                size = Size(outerSize, outerSize),
                cornerRadius = CornerRadius(rxOuter, rxOuter),
                style = Stroke(width = 1.5f * s)
            )
        }
    }
}

/**
 * Exact brand wordmark: درجة | Daraja
 */
@Composable
fun DarajaWordmark(
    fontSize: TextUnit = 26.sp,
    compact: Boolean = false,
    modifier: Modifier = Modifier
) {
    val palette = LocalDarajaPalette.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp),
        modifier = modifier
    ) {
        Text(
            text = "درجة",
            style = MaterialTheme.typography.titleLarge.copy(
                fontSize = fontSize,
                fontWeight = FontWeight.Bold,
                lineHeight = fontSize * 1.18f
            ),
            color = palette.ink,
            maxLines = 1
        )
        Box(
            modifier = Modifier
                .width(1.dp)
                .height((fontSize.value * 0.72f).dp)
                .background(palette.border.copy(alpha = 0.55f))
        )
        Text(
            text = "Daraja",
            style = MaterialTheme.typography.titleMedium.copy(
                fontSize = fontSize * 0.76f,
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.2.sp
            ),
            color = palette.green,
            maxLines = 1
        )
    }
}

/**
 * Compact header brand row with stepped-stairs mark + "درجة | Daraja".
 */
@Composable
fun DarajaBrandMarkRow(modifier: Modifier = Modifier) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = modifier
    ) {
        DarajaLogoMark(
            size = 30.dp,
            animated = false,
            showHalo = false
        )
        DarajaWordmark(fontSize = 17.sp, compact = true)
    }
}

/**
 * Top app header bar displayed inside authenticated screens:
 * - Start: Stepped logo + "درجة | Daraja"
 * - End: Live connection status pill (green when connected, amber when offline/cached)
 */
@Composable
fun DarajaTopHeaderBar(
    isOnline: Boolean,
    isSyncing: Boolean = false,
    studentPhotoBase64: String? = null,
    universityLogoBase64: String? = null,
    studentInitials: String? = null,
    showMediaAvatars: Boolean = false,
    modifier: Modifier = Modifier
) {
    val palette = LocalDarajaPalette.current
    val lang = LocalAppLanguage.current

    val pillBg = if (isOnline) palette.emeraldBg else palette.amberBg
    val pillFg = if (isOnline) palette.emeraldFg else palette.amberFg
    val statusText = when {
        isSyncing -> when (lang) {
            AppLanguage.ARABIC -> "جارٍ المزامنة"
            AppLanguage.FRENCH -> "Synchro..."
            AppLanguage.ENGLISH -> "Syncing..."
        }
        isOnline -> when (lang) {
            AppLanguage.ARABIC -> "متصل"
            AppLanguage.FRENCH -> "En ligne"
            AppLanguage.ENGLISH -> "Connected"
        }
        else -> when (lang) {
            AppLanguage.ARABIC -> "غير متصل"
            AppLanguage.FRENCH -> "Hors ligne"
            AppLanguage.ENGLISH -> "Offline"
        }
    }

    val photoBitmap by androidx.compose.runtime.produceState<android.graphics.Bitmap?>(
        initialValue = null,
        key1 = studentPhotoBase64
    ) {
        value = com.example.network.StudentMediaCache.decodeBitmapOffMain(studentPhotoBase64)
    }
    val logoBitmap by androidx.compose.runtime.produceState<android.graphics.Bitmap?>(
        initialValue = null,
        key1 = universityLogoBase64
    ) {
        value = com.example.network.StudentMediaCache.decodeBitmapOffMain(universityLogoBase64)
    }

    val reducedMotion = rememberReducedMotion()
    val infinite = rememberInfiniteTransition(label = "conn_dot_pulse")
    val dotAlpha by infinite.animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "conn_dot_alpha"
    )

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 12.dp)
            .testTag("daraja_top_header")
    ) {
        DarajaBrandMarkRow()

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (showMediaAvatars) {
                // Official university logo (small rounded badge)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(palette.surface)
                        .border(1.dp, palette.border, RoundedCornerShape(10.dp))
                        .testTag("header_university_logo")
                ) {
                    val resolvedLogo = logoBitmap
                    if (resolvedLogo != null) {
                        androidx.compose.foundation.Image(
                            bitmap = resolvedLogo.asImageBitmap(),
                            contentDescription = "University Logo",
                            contentScale = androidx.compose.ui.layout.ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(3.dp)
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.AccountBalance,
                            contentDescription = "University",
                            tint = palette.green,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Official student photo (circular avatar with initials fallback)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(palette.greenSoft)
                        .border(1.5.dp, palette.green.copy(alpha = 0.35f), CircleShape)
                        .testTag("header_student_photo")
                ) {
                    val resolvedPhoto = photoBitmap
                    if (resolvedPhoto != null) {
                        androidx.compose.foundation.Image(
                            bitmap = resolvedPhoto.asImageBitmap(),
                            contentDescription = "Student Photo",
                            contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else if (!studentInitials.isNullOrBlank()) {
                        Text(
                            text = studentInitials.take(2),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.green,
                            maxLines = 1
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Person,
                            contentDescription = "Student",
                            tint = palette.green,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(pillBg)
                    .border(
                        BorderStroke(1.dp, pillFg.copy(alpha = 0.22f)),
                        shape = RoundedCornerShape(999.dp)
                    )
                    .padding(horizontal = 11.dp, vertical = 6.dp)
                    .testTag("connection_status_badge")
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .alpha(if (reducedMotion) 1f else dotAlpha)
                        .clip(CircleShape)
                        .background(pillFg)
                )
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = pillFg,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Animated ~2.0s Splash Screen with ambient green blur orbs, pulsing ring,
 * sequential spring rise of the stepped-stairs emblem, and automatic transition.
 */
@Composable
fun DarajaSplashScreen(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalDarajaPalette.current
    val lang = LocalAppLanguage.current
    val reducedMotion = rememberReducedMotion()
    val titleAlpha = remember { Animatable(if (reducedMotion) 1f else 0f) }
    val ringProgress = remember { Animatable(if (reducedMotion) 1f else 0f) }
    val leavingScale = remember { Animatable(1f) }
    val leavingAlpha = remember { Animatable(1f) }

    LaunchedEffect(Unit) {
        launch {
            delay(280)
            titleAlpha.animateTo(1f, tween(durationMillis = 480, easing = DarajaSpatialEasing))
        }
        launch {
            delay(460)
            ringProgress.animateTo(1f, tween(durationMillis = 1000, easing = DarajaSpatialEasing))
        }
        delay(1750)
        launch {
            leavingScale.animateTo(0.95f, tween(durationMillis = 320, easing = DarajaSpatialEasing))
        }
        leavingAlpha.animateTo(0f, tween(durationMillis = 320, easing = DarajaSpatialEasing))
        onFinished()
    }

    val tagline = when (lang) {
        AppLanguage.ARABIC -> "بوابة الطالب الجامعي الذكية"
        AppLanguage.FRENCH -> "Portail étudiant universitaire intelligent"
        AppLanguage.ENGLISH -> "Smart University Student Portal"
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .fillMaxSize()
            .alpha(leavingAlpha.value)
            .background(palette.bgBrush)
            .testTag("daraja_splash_screen")
    ) {
        // Ambient Pearl-Mint / Obsidian-Emerald gradient blur orbs
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .offset(x = 60.dp, y = (-40).dp)
                .size(260.dp)
                .blur(62.dp)
                .clip(CircleShape)
                .background(
                    if (palette.isDark) Color(0xFF34D399).copy(alpha = 0.20f)
                    else Color(0xFF10B981).copy(alpha = 0.24f)
                )
        )
        Box(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset(x = (-90).dp, y = 10.dp)
                .size(230.dp)
                .blur(68.dp)
                .clip(CircleShape)
                .background(Color(0xFF0EA5E9).copy(alpha = if (palette.isDark) 0.11f else 0.14f))
        )
        Box(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .offset(x = 60.dp, y = 60.dp)
                .size(240.dp)
                .blur(64.dp)
                .clip(CircleShape)
                .background(Color(0xFF0D5C3D).copy(alpha = if (palette.isDark) 0.22f else 0.12f))
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier
                .scale(leavingScale.value)
                .padding(24.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                // Expanding emerald glow ring
                if (!reducedMotion && ringProgress.value > 0.01f && ringProgress.value < 0.99f) {
                    val rp = ringProgress.value
                    Canvas(modifier = Modifier.size(220.dp)) {
                        drawCircle(
                            color = Color(0xFF10B981).copy(alpha = (1f - rp) * 0.45f),
                            radius = size.minDimension * (0.24f + 0.30f * rp),
                            style = Stroke(width = (10.dp.toPx() * (1f - rp * 0.7f)).coerceAtLeast(2f))
                        )
                    }
                }
                DarajaLogoMark(
                    size = 112.dp,
                    animated = true,
                    showHalo = true,
                    showSheen = true
                )
            }
            Spacer(modifier = Modifier.height(22.dp))
            DarajaWordmark(
                fontSize = 30.sp,
                modifier = Modifier.alpha(titleAlpha.value)
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = tagline,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                color = palette.muted,
                textAlign = TextAlign.Center,
                modifier = Modifier.alpha(titleAlpha.value)
            )
        }
    }
}

/**
 * Compact 3-bar ascending stairs wave indicator (for Login submit button & Settings preview).
 */
@Composable
fun MiniStairsWave(
    color: Color = Color.White,
    modifier: Modifier = Modifier
) {
    val reducedMotion = rememberReducedMotion()
    val infinite = rememberInfiniteTransition(label = "mini_stairs_wave")
    val p1 by infinite.animateFloat(
        initialValue = 0.45f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 520, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mini_b1"
    )
    val p2 by infinite.animateFloat(
        initialValue = 0.45f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 520, delayMillis = 120, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mini_b2"
    )
    val p3 by infinite.animateFloat(
        initialValue = 0.45f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 520, delayMillis = 240, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mini_b3"
    )

    val s1 = if (reducedMotion) 1f else p1
    val s2 = if (reducedMotion) 1f else p2
    val s3 = if (reducedMotion) 1f else p3

    Row(
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        modifier = modifier.height(16.dp)
    ) {
        Box(
            modifier = Modifier
                .width(4.dp)
                .height((7f * s1 + 2f).dp)
                .clip(RoundedCornerShape(2.dp))
                .background(color.copy(alpha = 0.72f))
        )
        Box(
            modifier = Modifier
                .width(4.dp)
                .height((11f * s2 + 2f).dp)
                .clip(RoundedCornerShape(2.dp))
                .background(color.copy(alpha = 0.86f))
        )
        Box(
            modifier = Modifier
                .width(4.dp)
                .height((15f * s3 + 1f).dp)
                .clip(RoundedCornerShape(2.dp))
                .background(color)
        )
    }
}

/**
 * Branded Automatic Slow-Network / Offline Wave Loader ("موجة الدرجات"):
 * - Shown automatically ONLY when the device is offline during a request
 *   or when a live API request takes longer than 1500ms.
 */
@Composable
fun DarajaSlowNetworkLoader(
    visible: Boolean,
    isOffline: Boolean = false,
    statusText: String? = null,
    subText: String? = null,
    onDismiss: () -> Unit
) {
    if (!visible) return
    val palette = LocalDarajaPalette.current
    val lang = LocalAppLanguage.current
    val reducedMotion = rememberReducedMotion()

    val resolvedStatus = statusText ?: if (isOffline) {
        when (lang) {
            AppLanguage.ARABIC -> "لا يوجد اتصال بالإنترنت"
            AppLanguage.FRENCH -> "Aucune connexion internet"
            AppLanguage.ENGLISH -> "No internet connection"
        }
    } else {
        when (lang) {
            AppLanguage.ARABIC -> ""
            AppLanguage.FRENCH -> "Chargement en cours"
            AppLanguage.ENGLISH -> "Loading data"
        }
    }
    val resolvedSub = subText ?: if (isOffline) {
        when (lang) {
            AppLanguage.ARABIC -> "جارٍ التحقق من الشبكة وعرض البيانات المحفوظة..."
            AppLanguage.FRENCH -> "Vérification du réseau et données en cache..."
            AppLanguage.ENGLISH -> "Checking connection & loading cached data..."
        }
    } else {
        when (lang) {
            AppLanguage.ARABIC -> "الاتصال بطيء — جارٍ جلب البيانات من خوادم الجامعة..."
            AppLanguage.FRENCH -> "Connexion lente — récupération en cours..."
            AppLanguage.ENGLISH -> "Slow connection — fetching from servers..."
        }
    }

    val infinite = rememberInfiniteTransition(label = "wave_loader")
    val b1 by infinite.animateFloat(
        initialValue = 0.42f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 680, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "wave_b1"
    )
    val b2 by infinite.animateFloat(
        initialValue = 0.42f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 680, delayMillis = 150, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "wave_b2"
    )
    val b3 by infinite.animateFloat(
        initialValue = 0.42f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 680, delayMillis = 300, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "wave_b3"
    )
    val shadowScale by infinite.animateFloat(
        initialValue = 0.78f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "wave_shadow"
    )

    val waveBrush = Brush.verticalGradient(
        colors = listOf(Color(0xFF6FD49B), Color(0xFF1B6B4A))
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = palette.surface.copy(alpha = if (palette.isDark) 0.94f else 0.95f),
            shape = RoundedCornerShape(30.dp),
            border = BorderStroke(1.dp, palette.border),
            shadowElevation = 18.dp,
            modifier = Modifier
                .widthIn(max = 268.dp)
                .fillMaxWidth(0.84f)
                .testTag("slow_network_wave_loader")
        ) {
            Box(modifier = Modifier.fillMaxWidth()) {
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close",
                        tint = palette.muted,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 28.dp)
                ) {
                    // 3 rising gradient wave bars (14.dp wide, 20 / 34 / 48.dp)
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.height(52.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(14.dp)
                                    .height((20f * (if (reducedMotion) 1f else b1)).coerceAtLeast(10f).dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(waveBrush)
                            )
                            Box(
                                modifier = Modifier
                                    .width(14.dp)
                                    .height((34f * (if (reducedMotion) 1f else b2)).coerceAtLeast(14f).dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(waveBrush)
                            )
                            Box(
                                modifier = Modifier
                                    .width(14.dp)
                                    .height((48f * (if (reducedMotion) 1f else b3)).coerceAtLeast(18f).dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(waveBrush)
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        // Breathing ground shadow
                        Box(
                            modifier = Modifier
                                .width(66.dp * (if (reducedMotion) 1f else shadowScale))
                                .height(6.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(Color(0xFF1B6B4A).copy(alpha = if (palette.isDark) 0.36f else 0.18f))
                        )
                    }

                    if (resolvedStatus.isNotBlank()) {
                        Text(
                            text = resolvedStatus,
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = palette.ink,
                            textAlign = TextAlign.Center
                        )
                    }
                    Text(
                        text = resolvedSub,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.muted,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

/**
 * Centered compact frosted-glass overlay displayed briefly when switching app language (AR / FR / EN).
 * Renders the full 3-bar stepped-stairs Daraja logo tile + mint diamond with a fast crisp staggered
 * entrance and smooth `graphicsLayer` scale (0.90f -> 1f) + alpha (0f -> 1f) transition.
 */
@Composable
fun DarajaLanguageTransitionOverlay(
    visible: Boolean,
    targetLanguage: AppLanguage,
    modifier: Modifier = Modifier
) {
    val palette = LocalDarajaPalette.current
    val reducedMotion = rememberReducedMotion()
    val pillLabel = when (targetLanguage) {
        AppLanguage.ARABIC -> "العربية"
        AppLanguage.FRENCH -> "Français"
        AppLanguage.ENGLISH -> "English"
    }

    val overlayEasing = remember { CubicBezierEasing(0.22f, 1f, 0.36f, 1f) }
    val progress = remember { Animatable(0f) }
    val bar1 = remember(targetLanguage) { Animatable(1f) }
    val bar2 = remember(targetLanguage) { Animatable(1f) }
    val bar3 = remember(targetLanguage) { Animatable(1f) }
    val diamond = remember(targetLanguage) { Animatable(1f) }
    val logoPulse = remember(targetLanguage) { Animatable(1f) }

    LaunchedEffect(visible, targetLanguage) {
        if (visible) {
            if (reducedMotion) {
                progress.snapTo(1f)
                bar1.snapTo(1f)
                bar2.snapTo(1f)
                bar3.snapTo(1f)
                diamond.snapTo(1f)
                logoPulse.snapTo(1f)
            } else {
                bar1.snapTo(0.25f)
                bar2.snapTo(0.20f)
                bar3.snapTo(0.15f)
                diamond.snapTo(0f)
                logoPulse.snapTo(0.92f)
                launch {
                    progress.animateTo(1f, tween(240, easing = overlayEasing))
                }
                launch {
                    bar1.animateTo(1f, spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMedium))
                }
                launch {
                    delay(55)
                    bar2.animateTo(1f, spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMedium))
                }
                launch {
                    delay(110)
                    bar3.animateTo(1f, spring(dampingRatio = 0.60f, stiffness = Spring.StiffnessMedium))
                }
                launch {
                    delay(165)
                    diamond.animateTo(1f, spring(dampingRatio = 0.52f, stiffness = Spring.StiffnessMedium))
                }
                launch {
                    delay(120)
                    logoPulse.animateTo(1.06f, tween(180, easing = overlayEasing))
                    logoPulse.animateTo(1f, spring(dampingRatio = 0.58f, stiffness = Spring.StiffnessMedium))
                }
            }
        } else {
            if (reducedMotion) {
                progress.snapTo(0f)
            } else {
                progress.animateTo(0f, tween(200, easing = overlayEasing))
            }
        }
    }

    if (visible || progress.value > 0.01f) {
        val p = progress.value.coerceIn(0f, 1f)
        val cardScale = 0.90f + 0.10f * p
        val cardShape = RoundedCornerShape(28.dp)
        val cardBorderBrush = if (palette.isDark) {
            Brush.linearGradient(
                colors = listOf(
                    Color(0xFF34D399).copy(alpha = 0.34f),
                    Color(0xFF34D399).copy(alpha = 0.14f),
                    Color.White.copy(alpha = 0.06f)
                )
            )
        } else {
            Brush.linearGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.98f),
                    Color(0xFFD1FAE5).copy(alpha = 0.72f),
                    Color(0xFF0D5C3D).copy(alpha = 0.10f)
                )
            )
        }

        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier
                .fillMaxSize()
                .graphicsLayer { alpha = p }
                .background(
                    if (palette.isDark) Color(0xFF05130D).copy(alpha = 0.68f)
                    else Color(0xFFEAF7F1).copy(alpha = 0.72f)
                )
                .clickable(enabled = true) {}
                .testTag("language_transition_overlay")
        ) {
            // Soft centered emerald ambient halo behind the compact card
            Box(
                modifier = Modifier
                    .size(200.dp)
                    .blur(46.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF10B981).copy(alpha = if (palette.isDark) 0.28f else 0.22f))
            )

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .wrapContentSize()
                    .graphicsLayer {
                        alpha = p
                        scaleX = cardScale
                        scaleY = cardScale
                    }
                    .shadow(
                        elevation = 20.dp,
                        shape = cardShape,
                        ambientColor = Color(0xFF10B981).copy(alpha = 0.28f),
                        spotColor = Color(0xFF0B5239).copy(alpha = if (palette.isDark) 0.45f else 0.18f)
                    )
                    .clip(cardShape)
                    .background(palette.glassCardStrong)
                    .border(BorderStroke(1.dp, cardBorderBrush), cardShape)
                    .padding(28.dp)
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.wrapContentSize()
                ) {
                    // Full 3-bar stepped-stairs Daraja logo tile + mint diamond
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(84.dp)
                            .graphicsLayer {
                                scaleX = logoPulse.value
                                scaleY = logoPulse.value
                            }
                            .shadow(
                                elevation = 14.dp,
                                shape = RoundedCornerShape(24.dp),
                                ambientColor = Color(0xFF10B981).copy(alpha = 0.40f),
                                spotColor = Color(0xFF0B5239).copy(alpha = 0.36f)
                            )
                            .clip(RoundedCornerShape(24.dp))
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val u = size.minDimension / 24f
                            // 3-stop diagonal emerald gradient
                            drawRoundRect(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color(0xFF2BC48A),
                                        Color(0xFF0F6A4A),
                                        Color(0xFF0B5239)
                                    ),
                                    start = Offset.Zero,
                                    end = Offset(size.width, size.height)
                                ),
                                cornerRadius = CornerRadius(24.dp.toPx(), 24.dp.toPx())
                            )
                            // Crisp inner top highlight border
                            drawRoundRect(
                                color = Color.White.copy(alpha = 0.26f),
                                cornerRadius = CornerRadius(24.dp.toPx(), 24.dp.toPx()),
                                style = Stroke(width = 1.2.dp.toPx())
                            )
                            // Bar s1: x=3, y=14, w=4.4, h=6.2, rx=1.6, alpha 0.52
                            val h1 = (6.2f * bar1.value.coerceIn(0f, 1.12f)) * u
                            drawRoundRect(
                                color = Color.White.copy(alpha = 0.52f * bar1.value.coerceIn(0f, 1f)),
                                topLeft = Offset(3f * u, (20.2f * u) - h1),
                                size = Size(4.4f * u, h1),
                                cornerRadius = CornerRadius(1.6f * u, 1.6f * u)
                            )
                            // Bar s2: x=9.6, y=10, w=4.4, h=10.2, rx=1.6, alpha 0.82
                            val h2 = (10.2f * bar2.value.coerceIn(0f, 1.12f)) * u
                            drawRoundRect(
                                color = Color.White.copy(alpha = 0.82f * bar2.value.coerceIn(0f, 1f)),
                                topLeft = Offset(9.6f * u, (20.2f * u) - h2),
                                size = Size(4.4f * u, h2),
                                cornerRadius = CornerRadius(1.6f * u, 1.6f * u)
                            )
                            // Bar s3: x=16.2, y=4.8, w=4.8, h=15.4, rx=1.8, alpha 1.0
                            val h3 = (15.4f * bar3.value.coerceIn(0f, 1.12f)) * u
                            drawRoundRect(
                                color = Color.White.copy(alpha = bar3.value.coerceIn(0f, 1f)),
                                topLeft = Offset(16.2f * u, (20.2f * u) - h3),
                                size = Size(4.8f * u, h3),
                                cornerRadius = CornerRadius(1.8f * u, 1.8f * u)
                            )
                            // Mint diamond cap: M7.5 3.6 L9.1 5.4 L7.5 7.2 L5.9 5.4 Z
                            val dAlpha = diamond.value.coerceIn(0f, 1f)
                            if (dAlpha > 0.01f) {
                                val dpPath = Path().apply {
                                    moveTo(7.5f * u, 3.6f * u)
                                    lineTo(9.1f * u, 5.4f * u)
                                    lineTo(7.5f * u, 7.2f * u)
                                    lineTo(5.9f * u, 5.4f * u)
                                    close()
                                }
                                drawPath(
                                    path = dpPath,
                                    color = Color(0xFFA7F3D0).copy(alpha = dAlpha)
                                )
                            }
                        }
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(palette.greenSoft)
                            .border(
                                BorderStroke(1.dp, palette.green.copy(alpha = 0.28f)),
                                RoundedCornerShape(999.dp)
                            )
                            .padding(horizontal = 22.dp, vertical = 7.dp)
                    ) {
                        Text(
                            text = pillLabel,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.ExtraBold
                            ),
                            color = palette.green,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}
