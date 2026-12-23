package com.example.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Grade
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalDarajaStrings
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.MatteCardBorder
import com.example.ui.theme.MatteCardSurface
import com.example.ui.theme.MatteDarkBorder
import com.example.ui.theme.MatteDarkSurface
import com.example.ui.theme.MatteDarkTextMuted
import com.example.ui.theme.MatteHeroSurface
import com.example.ui.theme.MatteTextMuted

enum class DarajaTab(
    val testTagId: String,
    val activeIcon: ImageVector,
    val inactiveIcon: ImageVector
) {
    HOME("nav_tab_home", Icons.Rounded.Home, Icons.Rounded.Home),
    GRADES("nav_tab_grades", Icons.Rounded.Grade, Icons.Rounded.Grade),
    EXAMS("nav_tab_exams", Icons.Rounded.CalendarMonth, Icons.Rounded.CalendarMonth),
    TRANSCRIPTS("nav_tab_transcripts", Icons.Rounded.Description, Icons.Rounded.Description),
    SETTINGS("nav_tab_settings", Icons.Rounded.Settings, Icons.Rounded.Settings)
}

/**
 * Matte Floating Bottom Navigation Bar:
 * - Solid matte white #FFFFFF bar, 1.dp #DCE1DA border, 22.dp radius, zero blur or transparency
 * - Active tab: solid matte pine #1B4D3E pill with crisp #FFFFFF icon and bold #FFFFFF label
 * - Inactive tabs: clear matte slate #596B63 Rounded icons (24.dp) + clean readable labels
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
        targetValue = if (isScrollingDown) 12.dp else 0.dp,
        animationSpec = spring(stiffness = 380f, dampingRatio = 0.85f),
        label = "matte_nav_offset"
    )

    val barShape = RoundedCornerShape(22.dp)
    val pillShape = RoundedCornerShape(16.dp)

    val barSurface = if (isDark) MatteDarkSurface else MatteCardSurface
    val barBorder = if (isDark) MatteDarkBorder else MatteCardBorder
    val activePillBg = MatteHeroSurface
    val inactiveTint = if (isDark) MatteDarkTextMuted else MatteTextMuted

    Box(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 12.dp)
            .padding(bottom = 10.dp)
            .offset(y = verticalOffset)
            .testTag("floating_glass_bottom_nav")
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp)
                .clip(barShape)
                .background(barSurface)
                .border(BorderStroke(1.dp, barBorder), shape = barShape)
                .padding(horizontal = 6.dp, vertical = 6.dp)
        ) {
            val tabWidth = maxWidth / tabs.size
            val selectedIndex = tabs.indexOf(selectedTab).coerceAtLeast(0)

            val pillOffset by animateDpAsState(
                targetValue = tabWidth * selectedIndex,
                animationSpec = spring(stiffness = 420f, dampingRatio = 0.84f),
                label = "matte_nav_active_pill"
            )

            Box(
                modifier = Modifier
                    .offset(x = pillOffset)
                    .width(tabWidth)
                    .fillMaxHeight()
                    .clip(pillShape)
                    .background(activePillBg)
            )

            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                tabs.forEach { tab ->
                    val isSelected = tab == selectedTab
                    val tabLabel = when (tab) {
                        DarajaTab.HOME -> strings.tabHome
                        DarajaTab.GRADES -> strings.tabGrades
                        DarajaTab.EXAMS -> strings.tabExams
                        DarajaTab.TRANSCRIPTS -> strings.tabTranscripts
                        DarajaTab.SETTINGS -> strings.tabSettings
                    }
                    val tint = if (isSelected) Color.White else inactiveTint

                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(pillShape)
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
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 2.dp)
                        ) {
                            Icon(
                                imageVector = if (isSelected) tab.activeIcon else tab.inactiveIcon,
                                contentDescription = tabLabel,
                                tint = tint,
                                modifier = Modifier.size(24.dp)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = tabLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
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
