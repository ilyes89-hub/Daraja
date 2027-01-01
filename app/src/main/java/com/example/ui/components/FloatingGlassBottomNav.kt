package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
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
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import kotlinx.coroutines.launch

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
 * Frosted Liquid-Glass Bottom Navigation in strict RTL visual order:
 * - Physical order from RIGHT to LEFT:
 *   1. Rightmost: الرئيسية (Home)
 *   2. Right of center: خزنة الملفات (Student Document Wallet)
 *   3. Center (visually highlighted hero slot with DarajaAiLogo): Daraja AI
 *   4. Left of center: خدمات أخرى (Other Services)
 *   5. Leftmost: الإعدادات (Settings)
 * - Active pill indicator tracks each item's real measured bounds via `onGloballyPositioned`
 *   (no hardcoded index/LTR offsets).
 */
@Composable
fun FloatingGlassBottomNav(
    selectedTab: DarajaTab,
    onSelectTab: (DarajaTab) -> Unit,
    isScrollingDown: Boolean,
    modifier: Modifier = Modifier
) {
    val palette = LocalDarajaPalette.current
    val lang = LocalAppLanguage.current
    val tactile = rememberDarajaTactileController()
    val density = LocalDensity.current
    val reducedMotion = rememberReducedMotion()

    // Rendered left-to-right inside an explicit LTR container so Home is ALWAYS on the FAR RIGHT,
    // Daraja AI is ALWAYS in the CENTER hero slot, and Settings is ALWAYS on the FAR LEFT.
    val visualTabs = remember {
        listOf(
            DarajaTab.SETTINGS,
            DarajaTab.SERVICES,
            DarajaTab.AI,
            DarajaTab.WALLET,
            DarajaTab.HOME
        )
    }

    // Measured bounds in pixels: tab -> (leftX, width) relative to the Row container
    val tabBounds = remember { mutableStateMapOf<DarajaTab, Pair<Float, Float>>() }

    val verticalOffset by animateDpAsState(
        targetValue = if (isScrollingDown) 6.dp else 0.dp,
        animationSpec = spring(stiffness = 380f, dampingRatio = 0.85f),
        label = "daraja_nav_offset"
    )

    // Liquid morph stretch on tab change
    val morphX = remember { Animatable(1f) }
    val morphY = remember { Animatable(1f) }
    LaunchedEffect(selectedTab) {
        if (reducedMotion || selectedTab == DarajaTab.AI) return@LaunchedEffect
        launch {
            morphX.animateTo(1.12f, tween(240, easing = DarajaSpatialEasing))
            morphX.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium))
        }
        launch {
            morphY.animateTo(0.92f, tween(240, easing = DarajaSpatialEasing))
            morphY.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium))
        }
    }

    val barShape = RoundedCornerShape(28.dp)
    val pillShape = RoundedCornerShape(22.dp)

    val pillTab = if (selectedTab == DarajaTab.AI || selectedTab == DarajaTab.WALLET) null else selectedTab
    val activeBounds = pillTab?.let { tabBounds[it] }
    val targetOffsetDp = with(density) { (activeBounds?.first ?: 0f).toDp() }
    val targetWidthDp = with(density) { (activeBounds?.second ?: 0f).toDp() }

    val pillOffset by animateDpAsState(
        targetValue = targetOffsetDp,
        animationSpec = tween(durationMillis = 480, easing = DarajaSpatialEasing),
        label = "daraja_nav_liquid_pill_x"
    )
    val pillWidth by animateDpAsState(
        targetValue = targetWidthDp,
        animationSpec = tween(durationMillis = 480, easing = DarajaSpatialEasing),
        label = "daraja_nav_liquid_pill_w"
    )

    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(horizontal = 14.dp)
                .padding(bottom = 16.dp)
                .offset(y = verticalOffset)
                .testTag("floating_glass_bottom_nav")
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 432.dp)
                    .height(70.dp)
                    .shadow(
                        elevation = 18.dp,
                        shape = barShape,
                        ambientColor = palette.greenGlow,
                        spotColor = Color.Black.copy(alpha = if (palette.isDark) 0.62f else 0.16f)
                    )
                    .clip(barShape)
                    .background(palette.navBg)
                    .border(BorderStroke(1.dp, palette.navBorder), shape = barShape)
                    .drawBehind {
                        drawRect(
                            brush = Brush.verticalGradient(
                                colors = listOf(palette.navSheenStart, Color.Transparent),
                                startY = 0f,
                                endY = size.height * 0.50f
                            )
                        )
                    }
                    .padding(1.dp)
                    .border(BorderStroke(1.dp, palette.navInnerRing), shape = barShape)
                    .padding(5.dp)
            ) {
                // Sliding liquid-glass active indicator pill tracking real measured bounds
                if (activeBounds != null && pillWidth > 0.dp) {
                    Box(
                        modifier = Modifier
                            .offset(x = pillOffset)
                            .width(pillWidth)
                            .fillMaxHeight()
                            .graphicsLayer {
                                scaleX = morphX.value
                                scaleY = morphY.value
                            }
                            .clip(pillShape)
                            .background(palette.liquidPillBrush)
                            .border(BorderStroke(1.dp, palette.pillBorder), shape = pillShape)
                            .drawBehind {
                                drawCircle(
                                    brush = Brush.radialGradient(
                                        colors = listOf(
                                            palette.greenLight.copy(alpha = if (palette.isDark) 0.34f else 0.24f),
                                            Color.Transparent
                                        ),
                                        center = Offset(size.width * 0.5f, size.height * 0.25f),
                                        radius = size.maxDimension * 0.85f
                                    ),
                                    radius = size.maxDimension * 0.85f,
                                    center = Offset(size.width * 0.5f, size.height * 0.25f)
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
                        val isHeroAi = tab == DarajaTab.AI
                        val interactionSource = remember { MutableInteractionSource() }
                        val isPressed by interactionSource.collectIsPressedAsState()

                        val pressScale by animateFloatAsState(
                            targetValue = if (isPressed) 1.14f else 1f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMedium
                            ),
                            label = "coloros_tab_scale"
                        )
                        val glowAlpha by animateFloatAsState(
                            targetValue = if (isPressed) 0.30f else if (isHeroAi) 0.16f else 0f,
                            animationSpec = tween(durationMillis = if (isPressed) 90 else 240),
                            label = "coloros_tab_glow"
                        )
                        val tint by animateColorAsState(
                            targetValue = when {
                                isPressed -> palette.pillPressedTint
                                isSelected -> palette.pillActiveTint
                                isHeroAi -> palette.green
                                else -> palette.muted
                            },
                            animationSpec = tween(durationMillis = 160),
                            label = "coloros_tab_tint"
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
                                .weight(if (isHeroAi) 1.12f else 1f)
                                .fillMaxHeight()
                                .onGloballyPositioned { coords ->
                                    val x = coords.positionInParent().x
                                    val w = coords.size.width.toFloat()
                                    val existing = tabBounds[tab]
                                    if (existing == null || existing.first != x || existing.second != w) {
                                        tabBounds[tab] = x to w
                                    }
                                }
                                .drawBehind {
                                    if (glowAlpha > 0.01f) {
                                        drawCircle(
                                            brush = Brush.radialGradient(
                                                colors = listOf(
                                                    Color(0xFF34D399).copy(alpha = glowAlpha),
                                                    Color.Transparent
                                                ),
                                                center = center,
                                                radius = size.maxDimension * 0.72f
                                            ),
                                            radius = size.maxDimension * 0.72f,
                                            center = center
                                        )
                                    }
                                }
                                .scale(pressScale)
                                .clip(pillShape)
                                .clickable(
                                    interactionSource = interactionSource,
                                    indication = null
                                ) {
                                    tactile.tap()
                                    onSelectTab(tab)
                                }
                                .testTag(tab.testTagId)
                        ) {
                            if (isHeroAi) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                    modifier = Modifier.padding(horizontal = 2.dp)
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(CircleShape)
                                            .background(
                                                Brush.radialGradient(
                                                    colors = listOf(
                                                        Color(0xFF34D399).copy(alpha = if (palette.isDark) 0.28f else 0.18f),
                                                        Color.Transparent
                                                    )
                                                )
                                            )
                                    ) {
                                        DarajaAiLogo(
                                            size = 32.dp,
                                            animate = !reducedMotion
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(1.dp))
                                    Text(
                                        text = tabLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        ),
                                        color = tint,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            } else {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                    modifier = Modifier.padding(horizontal = 2.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isSelected) tab.activeIcon else tab.inactiveIcon,
                                        contentDescription = tabLabel,
                                        tint = tint,
                                        modifier = Modifier.size(21.dp)
                                    )
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text(
                                        text = tabLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 9.5.sp,
                                            fontWeight = if (isSelected || isPressed) FontWeight.Bold else FontWeight.SemiBold
                                        ),
                                        color = tint,
                                        maxLines = 1,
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
}
