package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Grade
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Grade
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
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
import com.example.ui.theme.AuroraCyan
import com.example.ui.theme.AuroraViolet
import com.example.ui.theme.LocalDarajaStrings
import com.example.ui.theme.LocalIsDarkTheme

enum class DarajaTab(
    val testTagId: String,
    val activeIcon: ImageVector,
    val inactiveIcon: ImageVector
) {
    HOME("nav_tab_home", Icons.Filled.Home, Icons.Outlined.Home),
    GRADES("nav_tab_grades", Icons.Filled.Grade, Icons.Outlined.Grade),
    EXAMS("nav_tab_exams", Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth),
    TRANSCRIPTS("nav_tab_transcripts", Icons.Filled.Description, Icons.Outlined.Description),
    SETTINGS("nav_tab_settings", Icons.Filled.Settings, Icons.Outlined.Settings)
}

/**
 * FLOATING GLASS BOTTOM NAV (5 tabs: Home, Grades, Exams, Transcripts, Settings):
 * - Detached from edges (16.dp side margin, bottom = safe-area navigationBars + 12.dp)
 * - Height 68.dp, radius 34.dp
 * - Background rgba(255,255,255,0.06), 1.dp rgba(255,255,255,0.14) border, top inner highlight, soft shadow
 * - Active tab is a glass "lens" pill that slides between tabs with a spring (stiffness 380, damping 30)
 * - Icon lifts 2.dp and scales 1.1f, label fades in, with a haptic tick
 * - Slightly hides on scroll down, returns on scroll up
 * - RTL-aware
 */
@Composable
fun FloatingGlassBottomNav(
    selectedTab: DarajaTab,
    onSelectTab: (DarajaTab) -> Unit,
    isScrollingDown: Boolean,
    modifier: Modifier = Modifier
) {
    val strings = LocalDarajaStrings.current
    val isDark = LocalIsDarkTheme.current
    val haptics = LocalHapticFeedback.current
    val tabs = DarajaTab.entries

    val verticalOffset by animateDpAsState(
        targetValue = if (isScrollingDown) 28.dp else 0.dp,
        animationSpec = spring(stiffness = 380f, dampingRatio = 0.8f),
        label = "nav_scroll_offset"
    )
    val navAlpha by animateFloatAsState(
        targetValue = if (isScrollingDown) 0.72f else 1f,
        animationSpec = spring(stiffness = 380f, dampingRatio = 0.8f),
        label = "nav_scroll_alpha"
    )

    val pillShape = RoundedCornerShape(34.dp)
    val lensShape = RoundedCornerShape(28.dp)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 16.dp)
            .padding(bottom = 12.dp)
            .offset(y = verticalOffset)
            .testTag("floating_glass_bottom_nav")
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp)
                .shadow(
                    elevation = 20.dp,
                    shape = pillShape,
                    ambientColor = AuroraViolet.copy(alpha = 0.28f),
                    spotColor = AuroraCyan.copy(alpha = 0.28f)
                )
                .clip(pillShape)
                .background(
                    brush = Brush.verticalGradient(
                        colors = if (isDark) {
                            listOf(
                                Color.White.copy(alpha = 0.11f * navAlpha),
                                Color.White.copy(alpha = 0.06f * navAlpha)
                            )
                        } else {
                            listOf(
                                Color.White.copy(alpha = 0.88f * navAlpha),
                                Color.White.copy(alpha = 0.76f * navAlpha)
                            )
                        }
                    )
                )
                .border(
                    BorderStroke(
                        width = 1.dp,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = if (isDark) 0.26f else 0.65f),
                                Color.White.copy(alpha = 0.14f)
                            )
                        )
                    ),
                    shape = pillShape
                )
                .padding(horizontal = 6.dp, vertical = 6.dp)
        ) {
            val tabWidth = maxWidth / tabs.size
            val selectedIndex = tabs.indexOf(selectedTab).coerceAtLeast(0)

            // Sliding Glass Lens Pill with spring (stiffness 380)
            val lensOffset by animateDpAsState(
                targetValue = tabWidth * selectedIndex,
                animationSpec = spring(
                    stiffness = 380f,
                    dampingRatio = 0.78f
                ),
                label = "sliding_glass_lens"
            )

            Box(
                modifier = Modifier
                    .offset(x = lensOffset)
                    .width(tabWidth)
                    .fillMaxHeight()
                    .clip(lensShape)
                    .background(
                        brush = Brush.linearGradient(
                            colors = listOf(
                                AuroraViolet.copy(alpha = if (isDark) 0.34f else 0.20f),
                                AuroraCyan.copy(alpha = if (isDark) 0.22f else 0.14f)
                            )
                        )
                    )
                    .border(
                        width = 1.dp,
                        color = Color.White.copy(alpha = if (isDark) 0.24f else 0.5f),
                        shape = lensShape
                    )
            )

            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                tabs.forEach { tab ->
                    val isSelected = tab == selectedTab
                    val iconScale by animateFloatAsState(
                        targetValue = if (isSelected) 1.1f else 1.0f,
                        animationSpec = spring(stiffness = 380f, dampingRatio = 0.75f),
                        label = "tab_icon_scale"
                    )
                    val iconLift by animateDpAsState(
                        targetValue = if (isSelected) (-2).dp else 0.dp,
                        animationSpec = spring(stiffness = 380f, dampingRatio = 0.75f),
                        label = "tab_icon_lift"
                    )

                    val tabLabel = when (tab) {
                        DarajaTab.HOME -> strings.tabHome
                        DarajaTab.GRADES -> strings.tabGrades
                        DarajaTab.EXAMS -> strings.tabExams
                        DarajaTab.TRANSCRIPTS -> strings.tabTranscripts
                        DarajaTab.SETTINGS -> strings.tabSettings
                    }

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(lensShape)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                if (tab != selectedTab) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectTab(tab)
                                }
                            }
                            .testTag(tab.testTagId)
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = if (isSelected) tab.activeIcon else tab.inactiveIcon,
                                contentDescription = tabLabel,
                                tint = if (isSelected) {
                                    if (isDark) Color.White else AuroraViolet
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f)
                                },
                                modifier = Modifier
                                    .size(22.dp)
                                    .offset(y = iconLift)
                                    .scale(iconScale)
                            )
                            AnimatedVisibility(
                                visible = isSelected,
                                enter = fadeIn(),
                                exit = fadeOut()
                            ) {
                                Text(
                                    text = tabLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = if (isDark) AuroraCyan else AuroraViolet,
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
