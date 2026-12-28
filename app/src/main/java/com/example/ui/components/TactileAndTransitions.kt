package com.example.ui.components

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.SoundEffectConstants
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.i18n.AppLanguage
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalDarajaPalette
import kotlin.math.hypot
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Shared silky easing matching the Pearl-Mint / Obsidian-Emerald design system.
 */
val DarajaSpatialEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

/**
 * Lightweight UI preference store for tactile sound & haptic feedback.
 */
object TactilePreferences {
    private const val PREFS_NAME = "daraja_ui_prefs"
    private const val KEY_TACTILE_ENABLED = "pref_tactile_feedback_enabled"

    fun isEnabled(context: Context): Boolean = runCatching {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_TACTILE_ENABLED, true)
    }.getOrDefault(true)

    fun setEnabled(context: Context, enabled: Boolean) {
        runCatching {
            context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_TACTILE_ENABLED, enabled)
                .apply()
        }
    }
}

val LocalTactileFeedbackEnabled = staticCompositionLocalOf { true }

/**
 * Controller that delivers subtle micro-haptics and soft system click sounds
 * when tactile feedback is enabled by the student.
 */
class DarajaTactileController(
    private val enabled: Boolean,
    private val performHaptic: () -> Unit,
    private val performClickSound: () -> Unit
) {
    fun tap() {
        if (!enabled) return
        performHaptic()
        performClickSound()
    }

    fun lightTick() {
        if (!enabled) return
        performHaptic()
    }
}

@Composable
fun rememberDarajaTactileController(): DarajaTactileController {
    val enabled = LocalTactileFeedbackEnabled.current
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val view = LocalView.current

    return remember(enabled, context, haptics, view) {
        DarajaTactileController(
            enabled = enabled,
            performHaptic = {
                runCatching {
                    val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        context.getSystemService(VibratorManager::class.java)?.defaultVibrator
                    } else {
                        @Suppress("DEPRECATION")
                        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
                    }
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && vibrator?.hasVibrator() == true) {
                        vibrator.vibrate(
                            VibrationEffect.createOneShot(8L, VibrationEffect.DEFAULT_AMPLITUDE)
                        )
                    } else {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                }.onFailure {
                    runCatching {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                }
            },
            performClickSound = {
                runCatching {
                    view.playSoundEffect(SoundEffectConstants.CLICK)
                }
            }
        )
    }
}

/**
 * Real-feel tactile press visual modifier:
 * - Fast 70ms ease-out depression to `0.945f` with subtle `+2.dp` vertical press sink
 * - Soft luminous specular sheen wash across the top surface on press (GPU `drawWithContent`)
 * - Snappy physical spring rebound (`MediumBouncy`, `stiffness = 520f`) on release
 * - Respects `rememberReducedMotion()`
 */
fun Modifier.darajaTactileScale(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.945f,
    pressedOffsetY: Dp = 2.dp
): Modifier = composed {
    val isPressed by interactionSource.collectIsPressedAsState()
    val reducedMotion = rememberReducedMotion()
    val scale by animateFloatAsState(
        targetValue = when {
            reducedMotion -> 1f
            isPressed -> pressedScale
            else -> 1f
        },
        animationSpec = if (isPressed) {
            tween(durationMillis = 70, easing = FastOutSlowInEasing)
        } else {
            spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = 520f
            )
        },
        label = "daraja_tactile_scale"
    )
    val dip by animateFloatAsState(
        targetValue = when {
            reducedMotion -> 0f
            isPressed -> 1f
            else -> 0f
        },
        animationSpec = if (isPressed) {
            tween(durationMillis = 70, easing = FastOutSlowInEasing)
        } else {
            spring(
                dampingRatio = Spring.DampingRatioMediumBouncy,
                stiffness = 520f
            )
        },
        label = "daraja_tactile_dip"
    )
    val sheenAlpha by animateFloatAsState(
        targetValue = if (isPressed) 1f else 0f,
        animationSpec = tween(
            durationMillis = if (isPressed) 70 else 180,
            easing = FastOutSlowInEasing
        ),
        label = "daraja_tactile_sheen"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
            translationY = (pressedOffsetY * dip).toPx()
        }
        .drawWithContent {
            drawContent()
            if (sheenAlpha > 0.005f) {
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.22f * sheenAlpha),
                            Color.White.copy(alpha = 0.06f * sheenAlpha),
                            Color.Transparent
                        ),
                        startY = 0f,
                        endY = size.height * 0.62f
                    )
                )
            }
        }
}

/**
 * Complete real-feel tactile click modifier:
 * - Fast 70ms ease-out press sink (`scale = 0.945f`, `translationY = 2.dp`) + specular sheen wash
 * - Snappy physical spring rebound (`MediumBouncy`, `stiffness = 520f`) on release
 * - Real Android haptic feedback (`HapticFeedbackType.TextHandleMove`) + soft click sound (`SoundEffectConstants.CLICK`)
 * - Automatically gated by `LocalTactileFeedbackEnabled` ("الصوت والاهتزاز اللمسي" in Settings)
 */
fun Modifier.darajaTactile(
    enabled: Boolean = true,
    pressedScale: Float = 0.945f,
    pressedOffsetY: Dp = 2.dp,
    playSound: Boolean = true,
    rippleColor: Color = Color.Unspecified,
    onClick: (() -> Unit)? = null
): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val palette = LocalDarajaPalette.current
    val tactileEnabled = LocalTactileFeedbackEnabled.current
    val haptics = LocalHapticFeedback.current
    val view = LocalView.current
    val resolvedRipple = if (rippleColor != Color.Unspecified) rippleColor else palette.green.copy(alpha = 0.14f)

    this
        .darajaTactileScale(
            interactionSource = interactionSource,
            pressedScale = pressedScale,
            pressedOffsetY = pressedOffsetY
        )
        .let { base ->
            if (onClick != null) {
                base.clickable(
                    enabled = enabled,
                    interactionSource = interactionSource,
                    indication = androidx.compose.material3.ripple(color = resolvedRipple)
                ) {
                    if (tactileEnabled) {
                        runCatching {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        if (playSound) {
                            runCatching {
                                view.playSoundEffect(SoundEffectConstants.CLICK)
                            }
                        }
                    }
                    onClick()
                }
            } else {
                base
            }
        }
}

/**
 * Circular theme reveal wave state triggered from the exact tap coordinates of the theme toggle.
 */
@Immutable
data class ThemeWaveEvent(
    val id: Long,
    val originInRoot: Offset,
    val switchingToDark: Boolean
)

val LocalThemeWaveTrigger = staticCompositionLocalOf<(origin: Offset, switchingToDark: Boolean) -> Unit> {
    { _, _ -> }
}

/**
 * Renders the silky 950ms circular reveal wave + glowing emerald halo ring expanding from the tap point.
 */
@Composable
fun CircularThemeWave(
    event: ThemeWaveEvent?,
    onFinished: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    if (event == null) return

    val progress = remember(event.id) { Animatable(0f) }
    LaunchedEffect(event.id) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 950, easing = DarajaSpatialEasing)
        )
        onFinished(event.id)
    }

    val waveColor = if (event.switchingToDark) Color(0xFF0A1611) else Color(0xFFF4F9F6)
    val haloColor = if (event.switchingToDark) Color(0xFF34D399) else Color(0xFF10B981)

    Canvas(modifier = modifier.fillMaxSize()) {
        val p = progress.value
        val maxRadius = hypot(
            maxOf(event.originInRoot.x, size.width - event.originInRoot.x),
            maxOf(event.originInRoot.y, size.height - event.originInRoot.y)
        ) * 1.18f
        val radius = maxRadius * p
        val fadeOutAlpha = (1f - ((p - 0.50f) / 0.50f).coerceIn(0f, 1f))

        // Translucent expanding reveal wash
        drawCircle(
            color = waveColor.copy(alpha = 0.34f * fadeOutAlpha),
            radius = radius,
            center = event.originInRoot
        )

        // Glowing leading emerald/white halo ring
        val ringAlpha = (1f - p).coerceIn(0f, 1f) * 0.85f
        if (ringAlpha > 0.01f) {
            drawCircle(
                color = haloColor.copy(alpha = ringAlpha * 0.85f),
                radius = radius,
                center = event.originInRoot,
                style = Stroke(width = (36.dp.toPx() * (1f - p * 0.68f)).coerceAtLeast(4f))
            )
            drawCircle(
                color = Color.White.copy(alpha = ringAlpha * 0.65f),
                radius = (radius - 5.dp.toPx()).coerceAtLeast(1f),
                center = event.originInRoot,
                style = Stroke(width = 2.5.dp.toPx())
            )
        }
    }
}

@Composable
fun ThemeWaveOverlay(
    event: ThemeWaveEvent?,
    onFinished: (Long) -> Unit,
    modifier: Modifier = Modifier
) = CircularThemeWave(event = event, onFinished = onFinished, modifier = modifier)

/**
 * Animated circular theme toggle button with 550ms spring overshoot pop-spin
 * that reports its root center coordinates so the circular theme wave starts right under the finger.
 */
@Composable
fun ThemeToggleSpinButton(
    isDark: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "theme_toggle_spin_button"
) {
    val palette = LocalDarajaPalette.current
    val tactile = rememberDarajaTactileController()
    val themeWaveTrigger = LocalThemeWaveTrigger.current
    val interactionSource = remember { MutableInteractionSource() }
    var buttonCenterInRoot by remember { mutableStateOf(Offset.Zero) }
    var spinCount by remember { mutableStateOf(0) }

    val rotation by animateFloatAsState(
        targetValue = spinCount * 360f,
        animationSpec = tween(
            durationMillis = 550,
            easing = CubicBezierEasing(0.34f, 1.56f, 0.64f, 1f)
        ),
        label = "theme_icon_spin"
    )
    val popScale by animateFloatAsState(
        targetValue = if (isDark) 1.04f else 1f,
        animationSpec = spring(
            dampingRatio = 0.48f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "theme_icon_pop"
    )

    val shape = RoundedCornerShape(14.dp)
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .minimumInteractiveComponentSize()
            .onGloballyPositioned { coords ->
                val pos = coords.positionInRoot()
                buttonCenterInRoot = Offset(
                    pos.x + coords.size.width / 2f,
                    pos.y + coords.size.height / 2f
                )
            }
            .darajaTactileScale(interactionSource, pressedScale = 0.90f, pressedOffsetY = 1.dp)
            .size(40.dp)
            .clip(shape)
            .background(palette.surface2)
            .border(BorderStroke(1.dp, palette.border), shape)
            .clickable(
                interactionSource = interactionSource,
                indication = androidx.compose.material3.ripple(color = palette.green.copy(alpha = 0.16f))
            ) {
                spinCount += 1
                tactile.tap()
                themeWaveTrigger(buttonCenterInRoot, !isDark)
                onToggle()
            }
            .testTag(testTag)
    ) {
        Icon(
            imageVector = if (isDark) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
            contentDescription = if (isDark) "Light mode" else "Dark mode",
            tint = palette.green,
            modifier = Modifier
                .size(20.dp)
                .scale(popScale)
                .rotate(rotation)
        )
    }
}

/**
 * Frosted glass language selector dropdown (`AR / FR / EN`) with rotating chevron,
 * active pill highlight, and bouncing checkmark.
 */
@Composable
fun GlassLanguageDropdownButton(
    selectedLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    testTag: String = "glass_language_dropdown"
) {
    val palette = LocalDarajaPalette.current
    val tactile = rememberDarajaTactileController()
    var expanded by remember { mutableStateOf(false) }
    val interactionSource = remember { MutableInteractionSource() }

    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "lang_dropdown_chevron"
    )

    val triggerShape = RoundedCornerShape(14.dp)
    val shortCode = when (selectedLanguage) {
        AppLanguage.ARABIC -> "AR"
        AppLanguage.FRENCH -> "FR"
        AppLanguage.ENGLISH -> "EN"
    }
    val displayLabel = when (selectedLanguage) {
        AppLanguage.ARABIC -> "العربية"
        AppLanguage.FRENCH -> "Français"
        AppLanguage.ENGLISH -> "English"
    }

    Box(modifier = modifier) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .darajaTactileScale(interactionSource, pressedScale = 0.94f, pressedOffsetY = 1.dp)
                .clip(triggerShape)
                .background(palette.surface2)
                .border(
                    BorderStroke(1.dp, if (expanded) palette.green.copy(alpha = 0.45f) else palette.border),
                    triggerShape
                )
                .clickable(
                    interactionSource = interactionSource,
                    indication = androidx.compose.material3.ripple(color = palette.green.copy(alpha = 0.14f))
                ) {
                    tactile.lightTick()
                    expanded = !expanded
                }
                .padding(horizontal = if (compact) 10.dp else 12.dp, vertical = 8.dp)
                .testTag(testTag)
        ) {
            Icon(
                imageVector = Icons.Rounded.Language,
                contentDescription = null,
                tint = palette.green,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = if (compact) shortCode else displayLabel,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                ),
                color = palette.ink
            )
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = null,
                tint = palette.muted,
                modifier = Modifier
                    .size(16.dp)
                    .rotate(chevronRotation)
            )
        }

        DropdownMenu(
            expanded = expanded,
            onDismissRequest = { expanded = false },
            offset = DpOffset(0.dp, 6.dp),
            shape = RoundedCornerShape(18.dp),
            containerColor = if (palette.isDark) {
                Color(0xFF12261D).copy(alpha = 0.96f)
            } else {
                Color.White.copy(alpha = 0.96f)
            },
            tonalElevation = 0.dp,
            shadowElevation = 14.dp,
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier.width(176.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                AppLanguage.entries.forEach { langOption ->
                    val isSelected = langOption == selectedLanguage
                    val label = when (langOption) {
                        AppLanguage.ARABIC -> "العربية"
                        AppLanguage.FRENCH -> "Français"
                        AppLanguage.ENGLISH -> "English"
                    }
                    val badgeCode = when (langOption) {
                        AppLanguage.ARABIC -> "AR"
                        AppLanguage.FRENCH -> "FR"
                        AppLanguage.ENGLISH -> "EN"
                    }
                    val checkScale by animateFloatAsState(
                        targetValue = if (isSelected) 1f else 0.3f,
                        animationSpec = spring(
                            dampingRatio = 0.45f,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "lang_check_bounce"
                    )

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(
                                if (isSelected) palette.greenSoft else Color.Transparent
                            )
                            .clickable {
                                expanded = false
                                tactile.tap()
                                if (langOption != selectedLanguage) {
                                    onSelectLanguage(langOption)
                                }
                            }
                            .padding(horizontal = 10.dp, vertical = 9.dp)
                            .testTag("lang_menu_${langOption.code}")
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(26.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(
                                    if (isSelected) palette.green else palette.ink.copy(alpha = 0.06f)
                                )
                        ) {
                            Text(
                                text = badgeCode,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 10.sp
                                ),
                                color = if (isSelected) {
                                    if (palette.isDark) Color(0xFF061610) else Color.White
                                } else {
                                    palette.muted
                                }
                            )
                        }
                        Text(
                            text = label,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 13.5.sp
                            ),
                            color = if (isSelected) palette.green else palette.ink,
                            modifier = Modifier.weight(1f)
                        )
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = palette.green,
                                modifier = Modifier
                                    .size(16.dp)
                                    .scale(checkScale)
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Clean sequential exit -> silky enter page transition for tabs & sub-screens (zero ghost overlap):
 * - Outgoing screen vanishes crisply first (`100ms` fadeOut + slight scaleOut `0.985f`, `FastOutLinearInEasing`)
 * - Incoming screen enters right as exit clears (`80ms` delay, `220ms` fadeIn + subtle RTL-aware slide
 *   `±4.5%` + gentle `0.98f -> 1f` scaleIn using `DarajaSpatialEasing`)
 * - Uses `clipToBounds()` + `SizeTransform(clip = true)` so cards never bleed or overlap mid-transition
 * - Respects `rememberReducedMotion()`
 */
@Composable
fun <T> DarajaSpatialPageTransition(
    targetState: T,
    modifier: Modifier = Modifier,
    contentKey: (T) -> Any? = { it },
    content: @Composable (T) -> Unit
) {
    val reducedMotion = rememberReducedMotion()
    val isRtl = LocalLayoutDirection.current == LayoutDirection.Rtl

    AnimatedContent(
        targetState = targetState,
        modifier = modifier.clipToBounds(),
        contentKey = contentKey,
        transitionSpec = {
            if (reducedMotion) {
                fadeIn(animationSpec = tween(durationMillis = 120))
                    .togetherWith(fadeOut(animationSpec = tween(durationMillis = 80)))
                    .using(SizeTransform(clip = true))
            } else {
                val enter = fadeIn(
                    animationSpec = tween(
                        durationMillis = 220,
                        delayMillis = 80,
                        easing = DarajaSpatialEasing
                    )
                ) + slideInHorizontally(
                    animationSpec = tween(
                        durationMillis = 240,
                        delayMillis = 80,
                        easing = DarajaSpatialEasing
                    ),
                    initialOffsetX = { fullWidth ->
                        val dir = if (isRtl) -1 else 1
                        dir * (fullWidth * 0.045f).toInt()
                    }
                ) + scaleIn(
                    initialScale = 0.98f,
                    animationSpec = tween(
                        durationMillis = 240,
                        delayMillis = 80,
                        easing = DarajaSpatialEasing
                    )
                )
                val exit = fadeOut(
                    animationSpec = tween(
                        durationMillis = 100,
                        easing = FastOutLinearInEasing
                    )
                ) + scaleOut(
                    targetScale = 0.985f,
                    animationSpec = tween(
                        durationMillis = 100,
                        easing = FastOutLinearInEasing
                    )
                )
                enter.togetherWith(exit)
                    .using(SizeTransform(clip = true))
            }
        },
        label = "daraja_spatial_page_transition"
    ) { state ->
        content(state)
    }
}

@Composable
fun <T> SpatialScreenTransition(
    targetState: T,
    modifier: Modifier = Modifier,
    contentKey: (T) -> Any? = { it },
    content: @Composable (T) -> Unit
) = DarajaSpatialPageTransition(
    targetState = targetState,
    modifier = modifier,
    contentKey = contentKey,
    content = content
)

/**
 * Lightweight staggered section reveal modifier for cards inside opened sub-screens:
 * `translationY: 12.dp -> 0.dp`, `alpha: 0f -> 1f`, `320ms` (`DarajaSpatialEasing`), staggered `32ms` per index.
 * Respects `rememberReducedMotion()`.
 */
fun Modifier.darajaSectionReveal(
    index: Int,
    enabled: Boolean = true
): Modifier = composed {
    val reducedMotion = rememberReducedMotion()
    val shouldAnimate = enabled && !reducedMotion
    val progress = remember(index, shouldAnimate) { Animatable(if (shouldAnimate) 0f else 1f) }
    LaunchedEffect(shouldAnimate) {
        if (!shouldAnimate) {
            progress.snapTo(1f)
            return@LaunchedEffect
        }
        delay((index.coerceAtLeast(0) * 32L).coerceAtMost(320L))
        progress.animateTo(1f, tween(durationMillis = 320, easing = DarajaSpatialEasing))
    }
    this.graphicsLayer {
        val v = progress.value.coerceIn(0f, 1f)
        alpha = v
        translationY = (1f - v) * 12.dp.toPx()
    }
}

@Composable
fun DarajaSectionReveal(
    index: Int,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit
) {
    androidx.compose.foundation.layout.Box(
        modifier = modifier.darajaSectionReveal(index = index, enabled = enabled)
    ) {
        content()
    }
}
