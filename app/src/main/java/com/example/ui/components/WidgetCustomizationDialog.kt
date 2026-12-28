package com.example.ui.components

import android.widget.Toast
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.i18n.AppLanguage
import com.example.i18n.BidiText
import com.example.ui.theme.LocalDarajaPalette
import com.example.widgets.DarajaWidgetRenderer
import com.example.widgets.DarajaWidgetSnapshotStore
import com.example.widgets.WidgetOpacity
import com.example.widgets.WidgetShape
import com.example.widgets.WidgetTheme
import com.example.widgets.WidgetThemeSpec

/**
 * In-app home-screen widget appearance customizer with live preview card,
 * 7 color themes, 3 corner shapes, and 3 opacity levels. Saves directly to
 * `daraja_widget_cache` and broadcasts an immediate refresh to all 5 widgets.
 */
@Composable
fun WidgetCustomizationDialog(
    lang: AppLanguage,
    onDismiss: () -> Unit,
    onApplied: () -> Unit = {}
) {
    val context = LocalContext.current
    val palette = LocalDarajaPalette.current
    val tactile = rememberDarajaTactileController()
    val initial = remember(context) { DarajaWidgetSnapshotStore.getWidgetAppearance(context) }

    var selectedTheme by remember { mutableStateOf(initial.theme) }
    var selectedShape by remember { mutableStateOf(initial.shape) }
    var selectedOpacity by remember { mutableStateOf(initial.opacity) }

    val previewSpec = remember(selectedTheme, palette.isDark) {
        DarajaWidgetRenderer.resolveThemeSpec(context, selectedTheme)
    }
    val previewCorner by animateDpAsState(
        targetValue = selectedShape.cornerRadiusDp.dp,
        animationSpec = tween(220),
        label = "widget_preview_corner"
    )
    val previewAlpha by animateFloatAsState(
        targetValue = selectedOpacity.alphaFactor,
        animationSpec = tween(220),
        label = "widget_preview_alpha"
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = palette.surface.copy(alpha = if (palette.isDark) 0.96f else 0.99f),
            border = BorderStroke(1.dp, palette.border),
            tonalElevation = 0.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp)
                .widthIn(max = 460.dp)
                .testTag("widget_customization_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(palette.greenSoft)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Widgets,
                                contentDescription = null,
                                tint = palette.green,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column {
                            Text(
                                text = when (lang) {
                                    AppLanguage.ARABIC -> "تخصيص الـ Widgets"
                                    AppLanguage.FRENCH -> "Personnaliser les widgets"
                                    AppLanguage.ENGLISH -> "Customize Widgets"
                                },
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = palette.ink
                            )
                            Text(
                                text = when (lang) {
                                    AppLanguage.ARABIC -> "يتطبق على جميع الويدجت الـ 5 فوراً"
                                    AppLanguage.FRENCH -> "S'applique aux 5 widgets instantanément"
                                    AppLanguage.ENGLISH -> "Applies to all 5 widgets instantly"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.muted
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(palette.surface2)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close",
                            tint = palette.muted,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                // Live Preview Stage (shows subtle wallpaper-like backdrop so Glass opacity is visible)
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(22.dp))
                        .background(
                            Brush.linearGradient(
                                colors = if (palette.isDark) {
                                    listOf(Color(0xFF0E2920), Color(0xFF153749), Color(0xFF1F1D36))
                                } else {
                                    listOf(Color(0xFFD5EDE1), Color(0xFFCEE3EF), Color(0xFFE3DCF2))
                                }
                            )
                        )
                        .padding(horizontal = 16.dp, vertical = 18.dp)
                ) {
                    LiveWidgetPreviewCard(
                        lang = lang,
                        spec = previewSpec,
                        cornerRadius = previewCorner,
                        opacityFactor = previewAlpha
                    )
                }

                // 1. Color Theme Swatch Selector
                Text(
                    text = when (lang) {
                        AppLanguage.ARABIC -> "لون التصميم"
                        AppLanguage.FRENCH -> "Thème de couleur"
                        AppLanguage.ENGLISH -> "Color Theme"
                    },
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = palette.ink
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    WidgetTheme.entries.forEach { themeOption ->
                        val spec = remember(themeOption, palette.isDark) {
                            DarajaWidgetRenderer.resolveThemeSpec(context, themeOption)
                        }
                        val active = selectedTheme == themeOption
                        val ringColor by animateColorAsState(
                            targetValue = if (active) palette.green else Color.Transparent,
                            animationSpec = tween(180),
                            label = "swatch_ring"
                        )
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier
                                .width(64.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    tactile.tap()
                                    selectedTheme = themeOption
                                }
                                .padding(vertical = 4.dp)
                                .testTag("widget_theme_${themeOption.code}")
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .border(2.2.dp, ringColor, CircleShape)
                                    .padding(3.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(
                                            listOf(Color(spec.bgTop), Color(spec.bgBottom))
                                        )
                                    )
                                    .border(1.dp, Color(spec.accent).copy(alpha = 0.55f), CircleShape)
                            ) {
                                if (active) {
                                    Icon(
                                        imageVector = Icons.Rounded.Check,
                                        contentDescription = null,
                                        tint = Color(spec.primary),
                                        modifier = Modifier.size(18.dp)
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(12.dp)
                                            .clip(CircleShape)
                                            .background(Color(spec.accent))
                                    )
                                }
                            }
                            Text(
                                text = themeOption.label(lang),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (active) palette.ink else palette.muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // 2. Corner Shape Selector
                Text(
                    text = when (lang) {
                        AppLanguage.ARABIC -> "شكل الحواف"
                        AppLanguage.FRENCH -> "Forme des coins"
                        AppLanguage.ENGLISH -> "Corner Shape"
                    },
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = palette.ink
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.surface2)
                        .border(1.dp, palette.border, RoundedCornerShape(14.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    WidgetShape.entries.forEach { shapeOption ->
                        val active = selectedShape == shapeOption
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(if (active) palette.green else Color.Transparent)
                                .clickable {
                                    tactile.tap()
                                    selectedShape = shapeOption
                                }
                                .padding(horizontal = 4.dp)
                                .testTag("widget_shape_${shapeOption.code}")
                        ) {
                            Text(
                                text = shapeOption.label(lang),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (active) {
                                    if (palette.isDark) Color(0xFF061610) else Color.White
                                } else {
                                    palette.muted
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // 3. Opacity Selector
                Text(
                    text = when (lang) {
                        AppLanguage.ARABIC -> "الشفافية"
                        AppLanguage.FRENCH -> "Opacité"
                        AppLanguage.ENGLISH -> "Opacity"
                    },
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = palette.ink
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.surface2)
                        .border(1.dp, palette.border, RoundedCornerShape(14.dp))
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    WidgetOpacity.entries.forEach { opacityOption ->
                        val active = selectedOpacity == opacityOption
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(if (active) palette.green else Color.Transparent)
                                .clickable {
                                    tactile.tap()
                                    selectedOpacity = opacityOption
                                }
                                .padding(horizontal = 4.dp)
                                .testTag("widget_opacity_${opacityOption.code}")
                        ) {
                            Text(
                                text = opacityOption.label(lang),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (active) {
                                    if (palette.isDark) Color(0xFF061610) else Color.White
                                } else {
                                    palette.muted
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Apply Button
                Button(
                    onClick = {
                        tactile.tap()
                        DarajaWidgetSnapshotStore.updateWidgetAppearance(
                            context = context,
                            theme = selectedTheme,
                            shape = selectedShape,
                            opacity = selectedOpacity
                        )
                        val msg = when (lang) {
                            AppLanguage.ARABIC -> "تم تحديث تصميم جميع الـ Widgets بنجاح"
                            AppLanguage.FRENCH -> "Apparence des widgets mise à jour"
                            AppLanguage.ENGLISH -> "Widget style applied to all widgets"
                        }
                        runCatching {
                            Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                        }
                        onApplied()
                        onDismiss()
                    },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.green,
                        contentColor = if (palette.isDark) Color(0xFF061610) else Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("widget_customization_apply_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = when (lang) {
                            AppLanguage.ARABIC -> "تطبيق على جميع الـ Widgets"
                            AppLanguage.FRENCH -> "Appliquer aux widgets"
                            AppLanguage.ENGLISH -> "Apply to All Widgets"
                        },
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold)
                    )
                }
            }
        }
    }
}

@Composable
private fun LiveWidgetPreviewCard(
    lang: AppLanguage,
    spec: WidgetThemeSpec,
    cornerRadius: androidx.compose.ui.unit.Dp,
    opacityFactor: Float
) {
    val shape = RoundedCornerShape(cornerRadius)
    val innerCorner = (cornerRadius * 0.65f).coerceIn(6.dp, 20.dp)
    val bgBrush = Brush.linearGradient(
        listOf(
            Color(spec.bgTop).copy(alpha = opacityFactor),
            Color(spec.bgBottom).copy(alpha = opacityFactor)
        )
    )
    val borderBrush = Brush.linearGradient(
        listOf(Color(spec.borderTop), Color(spec.borderBottom))
    )
    val pillBg = if (spec.isLight) Color(0xFFD3F1E2) else Color(0x3334D399)
    val surfaceAlpha = if (opacityFactor < 0.85f) (opacityFactor + 0.10f).coerceAtMost(1f) else 1f

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(bgBrush)
            .border(BorderStroke(1.25.dp, borderBrush), shape)
            .padding(horizontal = 15.dp, vertical = 13.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                DarajaWidgetEmblemPreview(spec = spec)
                Text(
                    text = when (lang) {
                        AppLanguage.ARABIC -> "الامتحان القادم"
                        AppLanguage.FRENCH -> "Prochain examen"
                        AppLanguage.ENGLISH -> "Next Exam"
                    },
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color(spec.muted),
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(pillBg)
                        .border(
                            width = if (spec.isLight) 0.dp else 0.75.dp,
                            color = if (spec.isLight) Color.Transparent else Color(0x556EE7B7),
                            shape = RoundedCornerShape(999.dp)
                        )
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    Text(
                        text = when (lang) {
                            AppLanguage.ARABIC -> "باقي ${BidiText.ltr("3")} يوم"
                            AppLanguage.FRENCH -> "J-3"
                            AppLanguage.ENGLISH -> "3d left"
                        },
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = Color(spec.bookedFg),
                        maxLines = 1
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(innerCorner))
                    .background(Color(spec.surfaceFill).copy(alpha = surfaceAlpha))
                    .border(1.dp, Color(spec.surfaceBorder), RoundedCornerShape(innerCorner))
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = when (lang) {
                        AppLanguage.ARABIC -> "تحليل رياضي 1"
                        AppLanguage.FRENCH -> "Analyse Mathématique 1"
                        AppLanguage.ENGLISH -> "Mathematical Analysis 1"
                    },
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.ExtraBold),
                    color = Color(spec.text),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${BidiText.ltr("2027-01-12")}  •  ${BidiText.ltr("08:30 – 10:00")}",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = Color(spec.primary),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun DarajaWidgetEmblemPreview(spec: WidgetThemeSpec) {
    Canvas(modifier = Modifier.size(28.dp)) {
        val s = size.minDimension
        drawRoundRect(
            brush = Brush.linearGradient(
                listOf(Color(spec.logoBgTop), Color(spec.logoBgBottom))
            ),
            topLeft = Offset(s * 0.03f, s * 0.03f),
            size = Size(s * 0.94f, s * 0.94f),
            cornerRadius = CornerRadius(s * 0.28f, s * 0.28f)
        )
        val dx = s * 0.29f
        val dy = s * 0.30f
        val dr = s * 0.095f
        drawCircle(
            color = Color(spec.logoDiamond).copy(alpha = 0.32f),
            radius = dr * 1.45f,
            center = Offset(dx, dy)
        )
        val diamond = Path().apply {
            moveTo(dx, dy - dr)
            lineTo(dx + dr, dy)
            lineTo(dx, dy + dr)
            lineTo(dx - dr, dy)
            close()
        }
        drawPath(diamond, color = Color(spec.logoDiamond))

        val rx = CornerRadius(s * 0.055f, s * 0.055f)
        val bottom = s * 0.78f
        drawRoundRect(
            color = Color(0xB9ECFDF5),
            topLeft = Offset(s * 0.20f, s * 0.60f),
            size = Size(s * 0.17f, bottom - s * 0.60f),
            cornerRadius = rx
        )
        drawRoundRect(
            color = Color(0xE1ECFDF5),
            topLeft = Offset(s * 0.415f, s * 0.45f),
            size = Size(s * 0.17f, bottom - s * 0.45f),
            cornerRadius = rx
        )
        drawRoundRect(
            color = Color.White,
            topLeft = Offset(s * 0.63f, s * 0.26f),
            size = Size(s * 0.17f, bottom - s * 0.26f),
            cornerRadius = rx
        )
    }
}
