package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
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
    GRADES("nav_tab_grades", Icons.Rounded.BarChart, Icons.Rounded.BarChart),
    EXAMS("nav_tab_exams", Icons.Rounded.Assignment, Icons.Rounded.Assignment),
    TIMETABLE("nav_tab_timetable", Icons.Rounded.CalendarMonth, Icons.Rounded.CalendarMonth),
    SETTINGS("nav_tab_settings", Icons.Rounded.Settings, Icons.Rounded.Settings)
}

/**
 * Frosted Liquid-Glass Bottom Navigation (ColorOS 17 Style):
 * - Strictly fixed physical LTR order (NEVER mirrored in Arabic RTL):
 *   Home (الرئيسية) | Results (النتائج) | Exams (الامتحانات) | Timetable (الجدول) | Settings (الإعدادات)
 * - Outer pill: 32.dp radius, 14.dp horizontal margin, 16.dp bottom margin (+ nav bar insets), 6.dp inner padding
 * - Luminous top sheen highlight + inner ring border
 * - Sliding liquid-glass active indicator pill (26.dp radius) with horizontal stretch morph on tab change
 * - ColorOS press/hold expansion: pressed item scales smoothly to 1.18f with spring physics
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
    val haptics = LocalHapticFeedback.current
    val reducedMotion = rememberReducedMotion()
    val tabs = DarajaTab.entries

    val verticalOffset by animateDpAsState(
        targetValue = if (isScrollingDown) 6.dp else 0.dp,
        animationSpec = spring(stiffness = 380f, dampingRatio = 0.85f),
        label = "daraja_nav_offset"
    )

    // Liquid morph stretch on tab change (scaleX 1.16, scaleY 0.88 -> settle)
    val morphX = remember { Animatable(1f) }
    val morphY = remember { Animatable(1f) }
    LaunchedEffect(selectedTab) {
        if (reducedMotion) return@LaunchedEffect
        launch {
            morphX.animateTo(1.16f, tween(130, easing = FastOutSlowInEasing))
            morphX.animateTo(0.96f, tween(120, easing = FastOutSlowInEasing))
            morphX.animateTo(1f, spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium))
        }
        launch {
            morphY.animateTo(0.88f, tween(130, easing = FastOutSlowInEasing))
            morphY.animateTo(1.05f, tween(120, easing = FastOutSlowInEasing))
            morphY.animateTo(1f, spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium))
        }
    }

    val barShape = RoundedCornerShape(32.dp)
    val pillShape = RoundedCornerShape(26.dp)

    // Force strictly physical LTR ordering even when the rest of the app is RTL Arabic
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
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp)
                    .height(68.dp)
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
                        // Top luminous sheen across the frosted nav bar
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
                val tabWidth = maxWidth / tabs.size
                val selectedIndex = tabs.indexOf(selectedTab).coerceAtLeast(0)

                val pillOffset by animateDpAsState(
                    targetValue = tabWidth * selectedIndex,
                    animationSpec = spring(
                        stiffness = Spring.StiffnessMediumLow,
                        dampingRatio = 0.78f
                    ),
                    label = "daraja_nav_liquid_pill"
                )

                // Sliding liquid-glass active indicator pill (26.dp radius)
                Box(
                    modifier = Modifier
                        .offset(x = pillOffset)
                        .width(tabWidth)
                        .fillMaxHeight()
                        .graphicsLayer {
                            scaleX = morphX.value
                            scaleY = morphY.value
                        }
                        .clip(pillShape)
                        .background(palette.liquidPillBrush)
                        .border(BorderStroke(1.dp, palette.pillBorder), shape = pillShape)
                        .drawBehind {
                            // Inner radial emerald glow inside liquid droplet
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(
                                        Color(0xFF6FD49B).copy(alpha = if (palette.isDark) 0.34f else 0.28f),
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

                Row(
                    modifier = Modifier.fillMaxSize(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    tabs.forEach { tab ->
                        val isSelected = tab == selectedTab
                        val interactionSource = remember { MutableInteractionSource() }
                        val isPressed by interactionSource.collectIsPressedAsState()

                        val pressScale by animateFloatAsState(
                            targetValue = if (isPressed) 1.18f else 1f,
                            animationSpec = spring(
                                dampingRatio = Spring.DampingRatioMediumBouncy,
                                stiffness = Spring.StiffnessMedium
                            ),
                            label = "coloros_tab_scale"
                        )
                        val glowAlpha by animateFloatAsState(
                            targetValue = if (isPressed) 0.28f else 0f,
                            animationSpec = tween(durationMillis = if (isPressed) 90 else 220),
                            label = "coloros_tab_glow"
                        )
                        val tint by animateColorAsState(
                            targetValue = when {
                                isPressed -> palette.pillPressedTint
                                isSelected -> palette.pillActiveTint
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
                            DarajaTab.GRADES -> when (lang) {
                                AppLanguage.ARABIC -> "النتائج"
                                AppLanguage.FRENCH -> "Résultats"
                                AppLanguage.ENGLISH -> "Results"
                            }
                            DarajaTab.EXAMS -> when (lang) {
                                AppLanguage.ARABIC -> "الامتحانات"
                                AppLanguage.FRENCH -> "Examens"
                                AppLanguage.ENGLISH -> "Exams"
                            }
                            DarajaTab.TIMETABLE -> when (lang) {
                                AppLanguage.ARABIC -> "الجدول"
                                AppLanguage.FRENCH -> "Emploi"
                                AppLanguage.ENGLISH -> "Schedule"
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
                                .drawBehind {
                                    if (glowAlpha > 0.01f) {
                                        drawCircle(
                                            brush = Brush.radialGradient(
                                                colors = listOf(
                                                    Color(0xFF6FD49B).copy(alpha = glowAlpha),
                                                    Color.Transparent
                                                ),
                                                center = center,
                                                radius = size.maxDimension * 0.65f
                                            ),
                                            radius = size.maxDimension * 0.65f,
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
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectTab(tab)
                                }
                                .testTag(tab.testTagId)
                        ) {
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
                                        fontSize = 10.sp,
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
