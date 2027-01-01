package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.FolderShared
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ai.DarajaAiLogo
import com.example.i18n.AppLanguage
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalDarajaPalette

enum class DarajaTab(
    val testTagId: String,
    val activeIcon: ImageVector,
    val inactiveIcon: ImageVector
) {
    HOME("nav_tab_home", Icons.Rounded.Home, Icons.Rounded.Home),
    WALLET("nav_tab_wallet", Icons.Rounded.FolderShared, Icons.Rounded.FolderShared),
    AI("nav_tab_ai", Icons.Rounded.AutoAwesome, Icons.Rounded.AutoAwesome),
    SERVICES("nav_tab_services", Icons.Rounded.GridView, Icons.Rounded.GridView),
    SETTINGS("nav_tab_settings", Icons.Rounded.Settings, Icons.Rounded.Settings)
}

/**
 * **Dark Neon Lens** floating pill bottom navigation bar in strict RTL visual order:
 * - Physical order from RIGHT to LEFT:
 *   1. Rightmost: الرئيسية (`nav_tab_home`)
 *   2. Right of center: خزنة الملفات (`nav_tab_wallet`)
 *   3. Center: `Daraja AI` (`nav_tab_ai`, unclipped animated `DarajaAiLogo`)
 *   4. Left of center: خدمات أخرى (`nav_tab_services`)
 *   5. Leftmost: الإعدادات (`nav_tab_settings`)
 * - Smooth spring-physics sliding optical lens with luminous top & bottom rim arcs
 *   tracking real measured bounds across ALL 5 slots.
 * - Supports GPU-accelerated smooth auto-hide (`isHidden`) for immersive chat & wallet browsing.
 */
@Composable
fun FloatingGlassBottomNav(
    selectedTab: DarajaTab,
    onSelectTab: (DarajaTab) -> Unit,
    isScrollingDown: Boolean,
    isHidden: Boolean = false,
    modifier: Modifier = Modifier
) {
    val palette = LocalDarajaPalette.current
    val lang = LocalAppLanguage.current
    val tactile = rememberDarajaTactileController()
    val density = LocalDensity.current
    val reducedMotion = rememberReducedMotion()
    val isDark = palette.isDark
    val neonColor = if (isDark) {
        palette.greenLight
    } else {
        palette.green
    }
    val neonBright = if (isDark) {
        Color(0xFF6EE7B7)
    } else {
        palette.greenLight
    }

    // Explicit LTR row ensures strict RTL physical placement regardless of locale:
    // Settings (far left) | Services | Daraja AI (center) | Wallet | Home (far right)
    val visualTabs = remember {
        listOf(
            DarajaTab.SETTINGS,
            DarajaTab.SERVICES,
            DarajaTab.AI,
            DarajaTab.WALLET,
            DarajaTab.HOME
        )
    }

    // Measured bounds in px: tab -> (leftX, width) relative to the Row container
    val tabBounds = remember { mutableStateMapOf<DarajaTab, Pair<Float, Float>>() }

    val hideEasing = remember { CubicBezierEasing(0.22f, 1f, 0.36f, 1f) }
    val slideOffsetY by animateDpAsState(
        targetValue = when {
            isHidden -> 118.dp
            isScrollingDown -> 6.dp
            else -> 0.dp
        },
        animationSpec = if (reducedMotion) {
            tween(durationMillis = 1)
        } else if (isHidden) {
            tween(durationMillis = 310, easing = hideEasing)
        } else {
            spring(dampingRatio = 0.84f, stiffness = 360f)
        },
        label = "daraja_nav_slide_y"
    )
    val barAlpha by animateFloatAsState(
        targetValue = if (isHidden) 0f else 1f,
        animationSpec = tween(
            durationMillis = if (reducedMotion) 1 else if (isHidden) 260 else 300,
            easing = hideEasing
        ),
        label = "daraja_nav_alpha"
    )

    val barShape = RoundedCornerShape(percent = 50)
    val lensShape = RoundedCornerShape(percent = 50)

    val activeBounds = tabBounds[selectedTab]
    val targetOffsetDp = with(density) { (activeBounds?.first ?: 0f).toDp() }
    val targetWidthDp = with(density) { (activeBounds?.second ?: 0f).toDp() }

    val lensSpring = remember {
        spring<androidx.compose.ui.unit.Dp>(
            dampingRatio = 0.78f,
            stiffness = 360f
        )
    }
    val lensOffset by animateDpAsState(
        targetValue = targetOffsetDp,
        animationSpec = if (reducedMotion) tween(1) else lensSpring,
        label = "daraja_neon_lens_x"
    )
    val lensWidth by animateDpAsState(
        targetValue = targetWidthDp,
        animationSpec = if (reducedMotion) tween(1) else lensSpring,
        label = "daraja_neon_lens_w"
    )

    val outerBgBrush = remember(isDark, palette.surface) {
        if (isDark) {
            Brush.verticalGradient(
                colors = listOf(
                    Color(0xFF101C18).copy(alpha = 0.90f),
                    Color(0xFF070F0C).copy(alpha = 0.92f)
                )
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(
                    Color(0xFFFDFEFE).copy(alpha = 0.92f),
                    Color(0xFFEDF5F1).copy(alpha = 0.90f)
                )
            )
        }
    }
    val outerRimBrush = remember(isDark, palette.border) {
        if (isDark) {
            Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.20f),
                    neonColor.copy(alpha = 0.14f),
                    Color.White.copy(alpha = 0.05f)
                )
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.95f),
                    palette.border.copy(alpha = 0.85f),
                    palette.green.copy(alpha = 0.16f)
                )
            )
        }
    }

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 12.dp)
                .padding(bottom = 14.dp)
                .graphicsLayer {
                    translationY = slideOffsetY.toPx()
                    alpha = barAlpha
                }
                .testTag("floating_glass_bottom_nav")
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 440.dp)
                    .height(72.dp)
                    .shadow(
                        elevation = if (isDark) 22.dp else 14.dp,
                        shape = barShape,
                        ambientColor = neonColor.copy(alpha = if (isDark) 0.28f else 0.18f),
                        spotColor = Color.Black.copy(alpha = if (isDark) 0.65f else 0.18f)
                    )
                    .clip(barShape)
                    .background(outerBgBrush)
                    .border(BorderStroke(1.dp, outerRimBrush), shape = barShape)
                    .drawBehind {
                        // Subtle top glass sheen highlight inside the outer pill
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = if (isDark) 0.09f else 0.55f),
                                    Color.Transparent
                                ),
                                startY = 0f,
                                endY = size.height * 0.42f
                            )
                        )
                    }
                    .padding(horizontal = 6.dp, vertical = 5.dp)
            ) {
                // Sliding Optical Dark Neon Lens tracking exact slot bounds across all 5 tabs
                if (activeBounds != null && lensWidth > 0.dp) {
                    Box(
                        modifier = Modifier
                            .offset(x = lensOffset)
                            .width(lensWidth)
                            .fillMaxHeight()
                            .drawBehind {
                                // Soft ambient radial neon glow behind the active lens
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            neonBright.copy(alpha = if (isDark) 0.34f else 0.22f),
                                            neonColor.copy(alpha = if (isDark) 0.12f else 0.08f),
                                            Color.Transparent
                                        ),
                                        center = Offset(size.width * 0.5f, size.height * 0.5f),
                                        radius = size.maxDimension * 0.78f
                                    ),
                                    radius = size.maxDimension * 0.78f,
                                    center = Offset(size.width * 0.5f, size.height * 0.5f)
                                )
                            }
                            .clip(lensShape)
                            .background(
                                Brush.verticalGradient(
                                    colors = if (isDark) {
                                        listOf(
                                            neonColor.copy(alpha = 0.26f),
                                            Color(0xFF0A231B).copy(alpha = 0.78f),
                                            neonColor.copy(alpha = 0.18f)
                                        )
                                    } else {
                                        listOf(
                                            neonColor.copy(alpha = 0.18f),
                                            Color.White.copy(alpha = 0.78f),
                                            neonColor.copy(alpha = 0.14f)
                                        )
                                    }
                                )
                            )
                            .drawWithContent {
                                drawContent()
                                val inset = 1.dp.toPx()
                                val corner = CornerRadius(size.height / 2f, size.height / 2f)
                                // Subtle full glass border
                                drawRoundRect(
                                    color = neonBright.copy(alpha = if (isDark) 0.32f else 0.28f),
                                    topLeft = Offset(inset, inset),
                                    size = Size(size.width - inset * 2f, size.height - inset * 2f),
                                    cornerRadius = corner,
                                    style = Stroke(width = 1.dp.toPx())
                                )
                                // Luminous TOP neon crescent rim highlight
                                drawLine(
                                    brush = Brush.horizontalGradient(
                                        0.0f to Color.Transparent,
                                        0.20f to neonBright.copy(alpha = if (isDark) 0.35f else 0.25f),
                                        0.50f to if (isDark) Color(0xFFD1FAE5).copy(alpha = 0.92f) else neonColor.copy(alpha = 0.85f),
                                        0.80f to neonBright.copy(alpha = if (isDark) 0.35f else 0.25f),
                                        1.0f to Color.Transparent
                                    ),
                                    start = Offset(size.width * 0.14f, 1.3.dp.toPx()),
                                    end = Offset(size.width * 0.86f, 1.3.dp.toPx()),
                                    strokeWidth = 1.75.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                                // Luminous BOTTOM neon crescent rim highlight
                                drawLine(
                                    brush = Brush.horizontalGradient(
                                        0.0f to Color.Transparent,
                                        0.22f to neonColor.copy(alpha = if (isDark) 0.28f else 0.18f),
                                        0.50f to neonBright.copy(alpha = if (isDark) 0.78f else 0.62f),
                                        0.78f to neonColor.copy(alpha = if (isDark) 0.28f else 0.18f),
                                        1.0f to Color.Transparent
                                    ),
                                    start = Offset(size.width * 0.18f, size.height - 1.3.dp.toPx()),
                                    end = Offset(size.width * 0.82f, size.height - 1.3.dp.toPx()),
                                    strokeWidth = 1.5.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                            }
                    )
                }

                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    visualTabs.forEach { tab ->
                        val isSelected = tab == selectedTab
                        val isAiTab = tab == DarajaTab.AI
                        val interactionSource = remember { MutableInteractionSource() }
                        val isPressed by interactionSource.collectIsPressedAsState()

                        val activeScale by animateFloatAsState(
                            targetValue = when {
                                isPressed -> 1.12f
                                isSelected -> 1.07f
                                else -> 1.0f
                            },
                            animationSpec = if (reducedMotion) {
                                tween(1)
                            } else {
                                spring(dampingRatio = 0.72f, stiffness = 420f)
                            },
                            label = "neon_tab_scale"
                        )
                        val contentAlpha by animateFloatAsState(
                            targetValue = if (isSelected || isPressed) 1f else if (isAiTab) 0.88f else 0.62f,
                            animationSpec = tween(durationMillis = 180),
                            label = "neon_tab_alpha"
                        )
                        val tint by animateColorAsState(
                            targetValue = when {
                                isSelected || isPressed -> if (isDark) Color.White else palette.greenDark
                                isAiTab -> if (isDark) Color(0xFFD1FAE5) else palette.green
                                else -> if (isDark) Color(0xFFD4E7DF) else palette.ink
                            },
                            animationSpec = tween(durationMillis = 180),
                            label = "neon_tab_tint"
                        )

                        val tabLabel = when (tab) {
                            DarajaTab.HOME -> when (lang) {
                                AppLanguage.ARABIC -> "الرئيسية"
                                AppLanguage.FRENCH -> "Accueil"
                                AppLanguage.ENGLISH -> "Home"
                            }
                            DarajaTab.WALLET -> when (lang) {
                                AppLanguage.ARABIC -> "خزنة الملفات"
                                AppLanguage.FRENCH -> "Coffre"
                                AppLanguage.ENGLISH -> "Wallet"
                            }
                            DarajaTab.AI -> "Daraja AI"
                            DarajaTab.SERVICES -> when (lang) {
                                AppLanguage.ARABIC -> "خدمات أخرى"
                                AppLanguage.FRENCH -> "Services"
                                AppLanguage.ENGLISH -> "Services"
                            }
                            DarajaTab.SETTINGS -> when (lang) {
                                AppLanguage.ARABIC -> "الإعدادات"
                                AppLanguage.FRENCH -> "Réglages"
                                AppLanguage.ENGLISH -> "Settings"
                            }
                        }

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .onGloballyPositioned { coords ->
                                    val x = coords.positionInParent().x
                                    val w = coords.size.width.toFloat()
                                    val existing = tabBounds[tab]
                                    if (existing == null || existing.first != x || existing.second != w) {
                                        tabBounds[tab] = x to w
                                    }
                                }
                                .clip(lensShape)
                                .clickable(
                                    interactionSource = interactionSource,
                                    indication = null,
                                    enabled = !isHidden
                                ) {
                                    tactile.tap()
                                    onSelectTab(tab)
                                }
                                .testTag(tab.testTagId)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier
                                    .padding(horizontal = 4.dp, vertical = 4.dp)
                                    .graphicsLayer {
                                        scaleX = activeScale
                                        scaleY = activeScale
                                        alpha = contentAlpha
                                    }
                            ) {
                                if (isAiTab) {
                                    // Unclipped DarajaAiLogo with balanced size & breathing room
                                    // (no tight CircleShape clip slicing the squircle corners/shadow!)
                                    DarajaAiLogo(
                                        size = 30.dp,
                                        animate = !reducedMotion && !isHidden
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                } else {
                                    Icon(
                                        imageVector = if (isSelected) tab.activeIcon else tab.inactiveIcon,
                                        contentDescription = tabLabel,
                                        tint = tint,
                                        modifier = Modifier.size(21.dp)
                                    )
                                    Spacer(modifier = Modifier.height(3.dp))
                                }
                                Text(
                                    text = tabLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 9.5.sp,
                                        lineHeight = 11.sp,
                                        fontWeight = if (isSelected || isAiTab) FontWeight.ExtraBold else FontWeight.SemiBold
                                    ),
                                    color = tint,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
