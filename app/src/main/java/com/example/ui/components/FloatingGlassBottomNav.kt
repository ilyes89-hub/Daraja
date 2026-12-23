package com.example.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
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
import com.example.ui.theme.EmeraldDeep
import com.example.ui.theme.LocalDarajaStrings
import com.example.ui.theme.LocalIsDarkTheme
import com.example.ui.theme.MintAccent
import com.example.ui.theme.MintNavActiveBorder
import com.example.ui.theme.MintNavActiveStart
import com.example.ui.theme.MintNavInactive
import com.example.ui.theme.MintNavShadow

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
 * Light Glass / Mint Edition Floating Bottom Nav:
 * - Detached capsule: 12.dp horizontal margin, navigationBars + 10.dp bottom margin, 26.dp radius
 * - Surface: White 72%, 1.dp white border, soft shadow #266943 at 15%
 * - Active tab pill: gradient #E0F9E9 -> #FFFFFF with 1.dp border #7DCC97 (42%) and #299864 icon/text
 * - Inactive tabs: #6B8275
 * - RTL-aware with clean single-line labels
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
        targetValue = if (isScrollingDown) 14.dp else 0.dp,
        animationSpec = spring(stiffness = 380f, dampingRatio = 0.82f),
        label = "nav_scroll_offset"
    )
    val navAlpha by animateFloatAsState(
        targetValue = if (isScrollingDown) 0.88f else 1f,
        animationSpec = spring(stiffness = 380f, dampingRatio = 0.82f),
        label = "nav_scroll_alpha"
    )

    val capsuleShape = RoundedCornerShape(26.dp)
    val pillShape = RoundedCornerShape(20.dp)

    val containerShadow = if (isDark) {
        Color.Black.copy(alpha = 0.45f)
    } else {
        MintNavShadow.copy(alpha = 0.15f)
    }

    val containerBg = if (isDark) {
        Color(0xFF13221C).copy(alpha = 0.88f * navAlpha)
    } else {
        Color.White.copy(alpha = 0.72f * navAlpha)
    }

    val containerBorder = if (isDark) {
        Color.White.copy(alpha = 0.14f)
    } else {
        Color.White.copy(alpha = 0.96f)
    }

    val activeBrush = if (isDark) {
        Brush.verticalGradient(
            colors = listOf(
                MintAccent.copy(alpha = 0.24f),
                MintAccent.copy(alpha = 0.12f)
            )
        )
    } else {
        Brush.verticalGradient(
            colors = listOf(MintNavActiveStart, Color.White)
        )
    }

    val activeBorder = if (isDark) {
        MintAccent.copy(alpha = 0.35f)
    } else {
        MintNavActiveBorder.copy(alpha = 0.42f)
    }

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
                .height(66.dp)
                .shadow(
                    elevation = 16.dp,
                    shape = capsuleShape,
                    ambientColor = containerShadow,
                    spotColor = containerShadow
                )
                .clip(capsuleShape)
                .background(containerBg)
                .border(BorderStroke(1.dp, containerBorder), shape = capsuleShape)
                .padding(horizontal = 6.dp, vertical = 6.dp)
        ) {
            val tabWidth = maxWidth / tabs.size
            val selectedIndex = tabs.indexOf(selectedTab).coerceAtLeast(0)

            val lensOffset by animateDpAsState(
                targetValue = tabWidth * selectedIndex,
                animationSpec = spring(stiffness = 380f, dampingRatio = 0.80f),
                label = "sliding_mint_pill"
            )

            Box(
                modifier = Modifier
                    .offset(x = lensOffset)
                    .width(tabWidth)
                    .fillMaxHeight()
                    .clip(pillShape)
                    .background(activeBrush)
                    .border(BorderStroke(1.dp, activeBorder), shape = pillShape)
            )

            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                tabs.forEach { tab ->
                    val isSelected = tab == selectedTab
                    val iconScale by animateFloatAsState(
                        targetValue = if (isSelected) 1.06f else 1.0f,
                        animationSpec = spring(stiffness = 380f, dampingRatio = 0.78f),
                        label = "tab_icon_scale"
                    )

                    val tabLabel = when (tab) {
                        DarajaTab.HOME -> strings.tabHome
                        DarajaTab.GRADES -> strings.tabGrades
                        DarajaTab.EXAMS -> strings.tabExams
                        DarajaTab.TRANSCRIPTS -> strings.tabTranscripts
                        DarajaTab.SETTINGS -> strings.tabSettings
                    }

                    val tint = when {
                        isSelected && isDark -> MintAccent
                        isSelected -> EmeraldDeep
                        isDark -> Color(0xFF9BB4A6)
                        else -> MintNavInactive
                    }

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
                                modifier = Modifier
                                    .size(21.dp)
                                    .scale(iconScale)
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
