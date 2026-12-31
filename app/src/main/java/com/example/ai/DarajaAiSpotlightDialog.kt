package com.example.ai

import android.content.Context
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.i18n.AppLanguage
import com.example.ui.components.rememberReducedMotion
import com.example.ui.theme.LocalDarajaPalette

private val SpotlightEase = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

/**
 * Persists whether the student has already seen the one-time **Daraja AI** feature spotlight.
 * Uses the existing non-sensitive `daraja_app_prefs` SharedPreferences file.
 */
object DarajaAiSpotlightPreferences {
    private const val PREFS_NAME = "daraja_app_prefs"
    private const val KEY_SEEN_VERSION = "daraja_ai_spotlight_seen_version"
    private const val CURRENT_SPOTLIGHT_VERSION = 1

    fun hasSeenSpotlight(context: Context): Boolean {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getInt(KEY_SEEN_VERSION, 0) >= CURRENT_SPOTLIGHT_VERSION
    }

    fun markSpotlightSeen(context: Context) {
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_SEEN_VERSION, CURRENT_SPOTLIGHT_VERSION)
            .apply()
    }
}

/**
 * One-time localized (AR / FR / EN) **Daraja AI** Feature Spotlight dialog.
 * Never mentions underlying model vendors, AI coding tools, or any personal developer name.
 */
@Composable
fun DarajaAiSpotlightDialog(
    appLang: AppLanguage,
    onTryNow: () -> Unit,
    onLater: () -> Unit
) {
    val palette = LocalDarajaPalette.current
    val reducedMotion = rememberReducedMotion()
    val enterAlpha = remember { Animatable(if (reducedMotion) 1f else 0f) }
    val enterScale = remember { Animatable(if (reducedMotion) 1f else 0.90f) }
    val logoPop = remember { Animatable(if (reducedMotion) 1f else 0.72f) }

    LaunchedEffect(reducedMotion) {
        if (reducedMotion) return@LaunchedEffect
        enterAlpha.animateTo(1f, tween(320, easing = SpotlightEase))
    }
    LaunchedEffect(reducedMotion) {
        if (reducedMotion) return@LaunchedEffect
        enterScale.animateTo(1f, spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow))
    }
    LaunchedEffect(reducedMotion) {
        if (reducedMotion) return@LaunchedEffect
        logoPop.animateTo(1f, spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium))
    }

    val features = remember(appLang) {
        when (appLang) {
            AppLanguage.ARABIC -> listOf(
                SpotlightFeature(
                    icon = Icons.Rounded.Description,
                    text = "ادرس من ملفات PDF والملخصات مع مراجع صفحات قابلة للفتح"
                ),
                SpotlightFeature(
                    icon = Icons.Rounded.Image,
                    text = "اقرأ الصور واستخرج النص والتمارين بدقة"
                ),
                SpotlightFeature(
                    icon = Icons.Rounded.Quiz,
                    text = "أنشئ كويزات QCM وبطاقات مراجعة ذكية تعمل بدون إنترنت"
                ),
                SpotlightFeature(
                    icon = Icons.Rounded.Shield,
                    text = "يدعم العربية والدارجة والفرنسية والإنجليزية بخصوصية تامة"
                )
            )
            AppLanguage.FRENCH -> listOf(
                SpotlightFeature(
                    icon = Icons.Rounded.Description,
                    text = "Étudiez vos PDF et résumés avec citations de pages cliquables"
                ),
                SpotlightFeature(
                    icon = Icons.Rounded.Image,
                    text = "Analysez des images et extrayez le texte de vos cours"
                ),
                SpotlightFeature(
                    icon = Icons.Rounded.Quiz,
                    text = "Générez des Quiz QCM et cartes mémoire disponibles hors ligne"
                ),
                SpotlightFeature(
                    icon = Icons.Rounded.Shield,
                    text = "AR, Darija, FR et EN — vos identifiants restent 100 % privés"
                )
            )
            AppLanguage.ENGLISH -> listOf(
                SpotlightFeature(
                    icon = Icons.Rounded.Description,
                    text = "Study from PDFs & summaries with clickable page citations"
                ),
                SpotlightFeature(
                    icon = Icons.Rounded.Image,
                    text = "Read photos and extract lecture text cleanly"
                ),
                SpotlightFeature(
                    icon = Icons.Rounded.Quiz,
                    text = "Generate MCQ Quizzes and offline smart flashcards"
                ),
                SpotlightFeature(
                    icon = Icons.Rounded.Shield,
                    text = "Arabic, Darija, French & English with full privacy protection"
                )
            )
        }
    }

    Dialog(
        onDismissRequest = onLater,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = palette.surface.copy(alpha = 1f),
            shape = RoundedCornerShape(28.dp),
            border = BorderStroke(1.dp, palette.green.copy(alpha = 0.28f)),
            shadowElevation = 14.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp)
                .widthIn(max = 420.dp)
                .graphicsLayer {
                    alpha = enterAlpha.value
                    scaleX = enterScale.value
                    scaleY = enterScale.value
                }
                .testTag("daraja_ai_spotlight_dialog")
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                palette.green.copy(alpha = if (palette.isDark) 0.14f else 0.08f),
                                Color.Transparent
                            )
                        )
                    )
                    .padding(horizontal = 22.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier.graphicsLayer {
                        scaleX = logoPop.value
                        scaleY = logoPop.value
                    }
                ) {
                    DarajaAiLogo(size = 76.dp, animate = true)
                }

                DarajaAiWordmark(
                    textColor = palette.ink,
                    isDark = palette.isDark,
                    fontSize = 21.sp
                )

                Text(
                    text = when (appLang) {
                        AppLanguage.ARABIC -> "رفيقك الذكي للدراسة والجامعة"
                        AppLanguage.FRENCH -> "Votre assistant d'étude intelligent"
                        AppLanguage.ENGLISH -> "Your built-in smart study companion"
                    },
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 17.sp
                    ),
                    color = palette.ink,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = when (appLang) {
                        AppLanguage.ARABIC -> "ميزة جديدة من فريق درجة تساعدك على الفهم والمراجعة والاستعداد للامتحانات بسهولة."
                        AppLanguage.FRENCH -> "Une nouveauté signée l'équipe Daraja pour réviser plus efficacement au quotidien."
                        AppLanguage.ENGLISH -> "Built by the Daraja team to help you understand lectures and prepare for exams effortlessly."
                    },
                    style = MaterialTheme.typography.bodySmall.copy(
                        fontSize = 13.5.sp,
                        lineHeight = 20.sp
                    ),
                    color = palette.muted,
                    textAlign = TextAlign.Center
                )

                Spacer(modifier = Modifier.height(2.dp))

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    features.forEach { feat ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(palette.surface2.copy(alpha = 1f))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(palette.greenSoft)
                            ) {
                                Icon(
                                    imageVector = feat.icon,
                                    contentDescription = null,
                                    tint = palette.green,
                                    modifier = Modifier.size(17.dp)
                                )
                            }
                            Text(
                                text = feat.text,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    fontSize = 13.5.sp,
                                    lineHeight = 19.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = palette.ink,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Button(
                    onClick = onTryNow,
                    shape = RoundedCornerShape(15.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.green,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("daraja_ai_spotlight_try_now")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.size(6.dp))
                    Text(
                        text = when (appLang) {
                            AppLanguage.ARABIC -> "جرّب Daraja AI الآن"
                            AppLanguage.FRENCH -> "Essayer Daraja AI"
                            AppLanguage.ENGLISH -> "Try Daraja AI"
                        },
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp
                    )
                }

                TextButton(
                    onClick = onLater,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(38.dp)
                        .testTag("daraja_ai_spotlight_later")
                ) {
                    Text(
                        text = when (appLang) {
                            AppLanguage.ARABIC -> "لاحقاً"
                            AppLanguage.FRENCH -> "Plus tard"
                            AppLanguage.ENGLISH -> "Later"
                        },
                        color = palette.muted,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

private data class SpotlightFeature(
    val icon: ImageVector,
    val text: String
)
