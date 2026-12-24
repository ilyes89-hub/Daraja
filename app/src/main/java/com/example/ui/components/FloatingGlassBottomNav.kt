package com.example.ui.components

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Assignment
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.MoreHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.i18n.AppLanguage
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalDarajaPalette

enum class DarajaTab(
    val testTagId: String,
    val activeIcon: ImageVector,
    val inactiveIcon: ImageVector
) {
    HOME("nav_tab_home", Icons.Rounded.Home, Icons.Rounded.Home),
    GRADES("nav_tab_grades", Icons.Rounded.BarChart, Icons.Rounded.BarChart),
    EXAMS("nav_tab_exams", Icons.Rounded.Assignment, Icons.Rounded.Assignment),
    TIMETABLE("nav_tab_timetable", Icons.Rounded.CalendarMonth, Icons.Rounded.CalendarMonth),
    SETTINGS("nav_tab_settings", Icons.Rounded.MoreHoriz, Icons.Rounded.MoreHoriz)
}

/**
 * Floating Pill Bottom Navigation with ColorOS-style press scale & radial green highlight:
 * - 74.dp height, 38.dp radius, 18.dp horizontal padding, 22.dp bottom margin (+ nav bar insets)
 * - Background: White 82% (Light) / #12201A 85% (Dark), subtle emerald border and soft shadow
 * - 5 tabs: الرئيسية / النتائج / الامتحانات / الجدول / المزيد
 * - Spring-animated sliding pill indicator (56.dp height, 28.dp radius)
 * - Touch-down scales item smoothly to 1.18f with radial green glow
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
    val tabs = DarajaTab.entries

    val verticalOffset by animateDpAsState(
        targetValue = if (isScrollingDown) 8.dp else 0.dp,
        animationSpec = spring(stiffness = 380f, dampingRatio = 0.85f),
        label = "daraja_nav_offset"
    )

    val barShape = RoundedCornerShape(38.dp)
    val pillShape = RoundedCornerShape(28.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 18.dp)
            .padding(bottom = 22.dp)
            .offset(y = verticalOffset)
            .testTag("floating_glass_bottom_nav")
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(74.dp)
                .shadow(
                    elevation = 16.dp,
                    shape = barShape,
                    ambientColor = palette.greenGlow,
                    spotColor = Color.Black.copy(alpha = if (palette.isDark) 0.45f else 0.14f)
                )
                .clip(barShape)
                .background(palette.navBg)
                .border(BorderStroke(1.dp, palette.navBorder), shape = barShape)
                .padding(horizontal = 8.dp, vertical = 9.dp)
        ) {
            val tabWidth = maxWidth / tabs.size
            val selectedIndex = tabs.indexOf(selectedTab).coerceAtLeast(0)

            val pillOffset by animateDpAsState(
                targetValue = tabWidth * selectedIndex,
                animationSpec = spring(
                    stiffness = Spring.StiffnessMediumLow,
                    dampingRatio = 0.78f
                ),
                label = "daraja_nav_active_pill"
            )

            // Sliding pill active indicator (56.dp height, 28.dp radius)
            Box(
                modifier = Modifier
                    .offset(x = pillOffset)
                    .width(tabWidth)
                    .height(56.dp)
                    .clip(pillShape)
                    .background(palette.navIndicator)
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
                        targetValue = if (isPressed) 0.30f else 0f,
                        animationSpec = tween(durationMillis = if (isPressed) 90 else 220),
                        label = "coloros_tab_glow"
                    )
                    val tint by animateColorAsState(
                        targetValue = if (isSelected || isPressed) palette.green else palette.muted,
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
                            AppLanguage.ARABIC -> "المزيد"
                            AppLanguage.FRENCH -> "Plus"
                            AppLanguage.ENGLISH -> "More"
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
                                                palette.green.copy(alpha = glowAlpha),
                                                Color.Transparent
                                            ),
                                            center = center,
                                            radius = size.maxDimension * 0.62f
                                        ),
                                        radius = size.maxDimension * 0.62f,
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
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                text = tabLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = if (isSelected || isPressed) FontWeight.Bold else FontWeight.Medium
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
