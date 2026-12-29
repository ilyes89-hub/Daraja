package com.example.ui.screens

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.BuildConfig
import com.example.R
import com.example.i18n.AppLanguage
import com.example.i18n.BidiText
import com.example.ui.components.Daraja3DPngIcon
import com.example.ui.components.darajaTactile
import com.example.ui.components.rememberDarajaTactileController
import com.example.ui.components.rememberReducedMotion
import com.example.ui.theme.LocalDarajaPalette

const val PRIVACY_POLICY_GITHUB_URL =
    "https://github.com/ilyes89-hub/Daraja/blob/main/PRIVACY_POLICY.md"

/**
 * Persists first-time onboarding & privacy policy acceptance in a dedicated non-sensitive
 * SharedPreferences file (`daraja_app_prefs`), completely separate from `EncryptedAcademicCache`,
 * so acceptance survives logout and returning users are never prompted again.
 */
object DarajaPrivacyPreferences {
    private const val PREFS_NAME = "daraja_app_prefs"
    private const val KEY_ACCEPTED = "privacy_onboarding_accepted"
    private const val KEY_POLICY_VERSION = "privacy_policy_version"
    const val CURRENT_POLICY_VERSION = 1

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isAccepted(context: Context): Boolean {
        val store = prefs(context)
        return store.getBoolean(KEY_ACCEPTED, false) &&
            store.getInt(KEY_POLICY_VERSION, 0) >= CURRENT_POLICY_VERSION
    }

    fun markAccepted(context: Context) {
        prefs(context).edit()
            .putBoolean(KEY_ACCEPTED, true)
            .putInt(KEY_POLICY_VERSION, CURRENT_POLICY_VERSION)
            .apply()
    }
}

private val OnboardingEasing = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)

/**
 * 5-page sequential first-launch onboarding tour culminating in the Privacy Policy Agreement.
 * - Matches Pearl-Mint (Light) & Obsidian-Emerald (Dark) palettes.
 * - Skip button appears strictly on feature pages 1–4 and jumps directly to Page 5 (Privacy).
 * - Get Started button stays disabled until the user explicitly accepts the Privacy Policy.
 * - Respects `rememberReducedMotion()`.
 */
@Composable
fun DarajaOnboardingScreen(
    lang: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    onAccepted: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val palette = LocalDarajaPalette.current
    val reducedMotion = rememberReducedMotion()
    val tactile = rememberDarajaTactileController()
    val isRtl = lang == AppLanguage.ARABIC
    val layoutDir = if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    val totalPages = 5
    var currentPage by rememberSaveable { mutableIntStateOf(0) }
    var privacyAccepted by rememberSaveable { mutableStateOf(false) }
    var showFullPolicyDialog by remember { mutableStateOf(false) }

    BackHandler(enabled = currentPage > 0) {
        currentPage = (currentPage - 1).coerceAtLeast(0)
    }

    val bgBrush = if (palette.isDark) {
        Brush.verticalGradient(
            listOf(
                Color(0xFF06110D),
                Color(0xFF091A13),
                Color(0xFF050E0A)
            )
        )
    } else {
        Brush.verticalGradient(
            listOf(
                Color(0xFFF3FAF6),
                Color(0xFFE9F4EE),
                Color(0xFFF7FBF9)
            )
        )
    }

    CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(bgBrush)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .testTag("daraja_onboarding_screen")
        ) {
            // Subtle ambient corner glow
            val haloAlpha = if (palette.isDark) 0.22f else 0.14f
            Box(
                modifier = Modifier
                    .size(280.dp)
                    .align(Alignment.TopCenter)
                    .offset(y = (-60).dp)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(palette.green.copy(alpha = haloAlpha), Color.Transparent)
                        ),
                        shape = CircleShape
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 560.dp)
                    .align(Alignment.Center)
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top Bar: Compact Language Pills (fixed LTR) + Skip Button on pages 1–4 ONLY
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(44.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(999.dp))
                                .background(palette.surface.copy(alpha = if (palette.isDark) 0.85f else 0.92f))
                                .border(1.dp, palette.border, RoundedCornerShape(999.dp))
                                .padding(3.dp)
                        ) {
                            listOf(
                                AppLanguage.ARABIC to "ع",
                                AppLanguage.FRENCH to "FR",
                                AppLanguage.ENGLISH to "EN"
                            ).forEach { (option, shortLabel) ->
                                val active = lang == option
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(999.dp))
                                        .background(if (active) palette.green else Color.Transparent)
                                        .darajaTactile(onClick = { onSelectLanguage(option) })
                                        .padding(horizontal = 11.dp, vertical = 5.dp)
                                        .testTag("onboarding_lang_${option.code}")
                                ) {
                                    Text(
                                        text = shortLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (active) {
                                            if (palette.isDark) Color(0xFF061610) else Color.White
                                        } else {
                                            palette.muted
                                        }
                                    )
                                }
                            }
                        }

                        if (currentPage < totalPages - 1) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(palette.surface.copy(alpha = if (palette.isDark) 0.72f else 0.88f))
                                    .border(1.dp, palette.border, RoundedCornerShape(999.dp))
                                    .darajaTactile(onClick = { currentPage = totalPages - 1 })
                                    .padding(horizontal = 14.dp, vertical = 7.dp)
                                    .testTag("onboarding_skip_button")
                            ) {
                                Text(
                                    text = when (lang) {
                                        AppLanguage.ARABIC -> "تخطي"
                                        AppLanguage.FRENCH -> "Passer"
                                        AppLanguage.ENGLISH -> "Skip"
                                    },
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = palette.muted
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.width(64.dp))
                        }
                    }
                }

                // Smoothly Animated Page Content
                AnimatedContent(
                    targetState = currentPage,
                    transitionSpec = {
                        if (reducedMotion) {
                            fadeIn(tween(120)) togetherWith fadeOut(tween(100))
                        } else {
                            val forward = targetState > initialState
                            val dir = if (isRtl) {
                                if (forward) -1 else 1
                            } else {
                                if (forward) 1 else -1
                            }
                            (slideInHorizontally(
                                animationSpec = tween(360, easing = OnboardingEasing),
                                initialOffsetX = { (it * 0.16f * dir).toInt() }
                            ) + fadeIn(tween(300, easing = OnboardingEasing)) + scaleIn(
                                initialScale = 0.94f,
                                animationSpec = tween(360, easing = OnboardingEasing)
                            )) togetherWith (slideOutHorizontally(
                                animationSpec = tween(220, easing = FastOutSlowInEasing),
                                targetOffsetX = { (-it * 0.12f * dir).toInt() }
                            ) + fadeOut(tween(180)) + scaleOut(
                                targetScale = 0.96f,
                                animationSpec = tween(220)
                            ))
                        }
                    },
                    label = "onboarding_pages",
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) { page ->
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(vertical = 12.dp)
                    ) {
                        when (page) {
                            0 -> OnboardingWelcomePage(lang = lang, reducedMotion = reducedMotion)
                            1 -> OnboardingFeaturePage(
                                heroRes = R.drawable.ic_3d_auto_booking,
                                badgeRes = R.drawable.ic_3d_dining,
                                title = when (lang) {
                                    AppLanguage.ARABIC -> "الحجز التلقائي للوجبات"
                                    AppLanguage.FRENCH -> "Réservation auto des repas"
                                    AppLanguage.ENGLISH -> "Auto-Booking & Meal Alerts"
                                },
                                subtitle = when (lang) {
                                    AppLanguage.ARABIC -> "خطّط أسبوعك الغذائي مرة واحدة، واترك درجة يتولى الحجز الرسمي تلقائياً مع إعادة المحاولة عند انقطاع الشبكة."
                                    AppLanguage.FRENCH -> "Planifiez vos repas de la semaine une seule fois : Daraja réserve automatiquement avec nouvelle tentative hors ligne."
                                    AppLanguage.ENGLISH -> "Plan your weekly meals once and let Daraja handle official ONOU bookings with automatic offline retry."
                                },
                                bullets = when (lang) {
                                    AppLanguage.ARABIC -> listOf(
                                        "حجز تلقائي ذكي ضمن نافذة اليوم +1 إلى +3",
                                        "إعادة محاولة تلقائية كل 5 دقائق عند عودة الإنترنت",
                                        "إشعارات فورية بنتيجة كل حجز أو إلغاء"
                                    )
                                    AppLanguage.FRENCH -> listOf(
                                        "Réservation auto dans la fenêtre officielle J+1 à J+3",
                                        "Nouvelle tentative toutes les 5 min hors ligne",
                                        "Notifications instantanées à chaque résultat"
                                    )
                                    AppLanguage.ENGLISH -> listOf(
                                        "Smart auto-booking in the official today+1..3 window",
                                        "Automatic 5-minute retry when connectivity drops",
                                        "Instant alerts confirming every booking or failure"
                                    )
                                }
                            )
                            2 -> OnboardingFeaturePage(
                                heroRes = R.drawable.ic_3d_other_services,
                                badgeRes = R.drawable.ic_3d_timetable,
                                title = when (lang) {
                                    AppLanguage.ARABIC -> "أدوات الشاشة الرئيسية"
                                    AppLanguage.FRENCH -> "Widgets personnalisables"
                                    AppLanguage.ENGLISH -> "Customizable Widgets"
                                },
                                subtitle = when (lang) {
                                    AppLanguage.ARABIC -> "تابع امتحاناتك، حصتك القادمة، حالة وجبة اليوم وآخر نقطة مباشرة من شاشتك الرئيسية بأسلوبك الخاص."
                                    AppLanguage.FRENCH -> "Suivez vos examens, votre prochain cours, vos repas et votre dernière note directement depuis l'écran d'accueil."
                                    AppLanguage.ENGLISH -> "Glance at upcoming exams, your next class, meal status, and latest grade right from your home screen."
                                },
                                bullets = when (lang) {
                                    AppLanguage.ARABIC -> listOf(
                                        "5 ويدجت قابلة لتغيير الحجم مع شعار درجة",
                                        "7 أنماط ألوان، 3 أشكال حواف، وتحكم في الشفافية",
                                        "معاينة مباشرة فورية من داخل الإعدادات"
                                    )
                                    AppLanguage.FRENCH -> listOf(
                                        "5 widgets redimensionnables avec emblème Daraja",
                                        "7 thèmes, 3 formes de coins et réglage d'opacité",
                                        "Aperçu en direct depuis les paramètres"
                                    )
                                    AppLanguage.ENGLISH -> listOf(
                                        "5 resizable widgets featuring the Daraja emblem",
                                        "7 color themes, 3 corner shapes, and opacity control",
                                        "Real-time live preview directly inside Settings"
                                    )
                                }
                            )
                            3 -> OnboardingFeaturePage(
                                heroRes = R.drawable.ic_3d_notifications,
                                badgeRes = R.drawable.ic_3d_student_card,
                                title = when (lang) {
                                    AppLanguage.ARABIC -> "الإشعارات والجدول والبطاقات"
                                    AppLanguage.FRENCH -> "Alertes, emploi du temps & cartes"
                                    AppLanguage.ENGLISH -> "Alerts, Timetable & Cards"
                                },
                                subtitle = when (lang) {
                                    AppLanguage.ARABIC -> "كل أدواتك الجامعية الأساسية في مكان واحد: بطاقات ثلاثية الأبعاد، جدول مرن، خريطة حافلات مباشرة، وملفات PDF."
                                    AppLanguage.FRENCH -> "Tous vos outils étudiants réunis : cartes 3D officielles, emploi du temps flexible, carte MyBus et exports PDF."
                                    AppLanguage.ENGLISH -> "Everything you need in one place: 3D official cards, flexible timetable, live bus map, and crisp PDF exports."
                                },
                                bullets = when (lang) {
                                    AppLanguage.ARABIC -> listOf(
                                        "تنبيهات فورية عند نشر نقاط جديدة أو تذكير بالحصص",
                                        "بطاقات الطالب والإقامة والنقل ثلاثية الأبعاد + PDF",
                                        "خريطة النقل الجامعي MyBus وتتبّع المسارات مباشرة"
                                    )
                                    AppLanguage.FRENCH -> listOf(
                                        "Alertes dès la publication des notes et rappels de cours",
                                        "Cartes étudiant, résidence et transport 3D + PDF",
                                        "Carte interactive des lignes de bus universitaires"
                                    )
                                    AppLanguage.ENGLISH -> listOf(
                                        "Instant alerts for newly posted grades & class reminders",
                                        "3D Student, Residence & Transport cards with PDF export",
                                        "Interactive MyBus map with offline bundled tiles support"
                                    )
                                }
                            )
                            else -> OnboardingPrivacyPage(
                                lang = lang,
                                accepted = privacyAccepted,
                                onToggleAccepted = {
                                    tactile.tap()
                                    privacyAccepted = it
                                },
                                onOpenFullPolicy = { showFullPolicyDialog = true },
                                onOpenGitHubPolicy = { openExternalUrl(context, PRIVACY_POLICY_GITHUB_URL) }
                            )
                        }
                    }
                }

                // Bottom Bar: Animated Progress Pills + Back / Next / Get Started
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Animated Pill / Dot Progress Indicator
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        repeat(totalPages) { idx ->
                            val isActive = idx == currentPage
                            val pillWidth by animateDpAsState(
                                targetValue = if (isActive) 28.dp else 8.dp,
                                animationSpec = tween(if (reducedMotion) 0 else 280, easing = OnboardingEasing),
                                label = "onboarding_dot_$idx"
                            )
                            Box(
                                modifier = Modifier
                                    .width(pillWidth)
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(999.dp))
                                    .background(
                                        if (isActive) palette.green
                                        else palette.muted.copy(alpha = 0.28f)
                                    )
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (currentPage > 0) {
                            OutlinedButton(
                                onClick = {
                                    tactile.tap()
                                    currentPage = (currentPage - 1).coerceAtLeast(0)
                                },
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.dp, palette.border),
                                modifier = Modifier
                                    .height(52.dp)
                                    .testTag("onboarding_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                    contentDescription = null,
                                    tint = palette.ink,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = when (lang) {
                                        AppLanguage.ARABIC -> "رجوع"
                                        AppLanguage.FRENCH -> "Retour"
                                        AppLanguage.ENGLISH -> "Back"
                                    },
                                    color = palette.ink,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        val isLastPage = currentPage == totalPages - 1
                        val buttonEnabled = !isLastPage || privacyAccepted
                        Button(
                            onClick = {
                                tactile.tap()
                                if (isLastPage) {
                                    DarajaPrivacyPreferences.markAccepted(context)
                                    onAccepted()
                                } else {
                                    currentPage = (currentPage + 1).coerceAtMost(totalPages - 1)
                                }
                            },
                            enabled = buttonEnabled,
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.green,
                                contentColor = if (palette.isDark) Color(0xFF061610) else Color.White,
                                disabledContainerColor = palette.surface2,
                                disabledContentColor = palette.muted
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .height(52.dp)
                                .testTag(if (isLastPage) "onboarding_get_started_button" else "onboarding_next_button")
                        ) {
                            Text(
                                text = if (isLastPage) {
                                    when (lang) {
                                        AppLanguage.ARABIC -> "ابدأ الآن"
                                        AppLanguage.FRENCH -> "Commencer"
                                        AppLanguage.ENGLISH -> "Get Started"
                                    }
                                } else {
                                    when (lang) {
                                        AppLanguage.ARABIC -> "التالي"
                                        AppLanguage.FRENCH -> "Suivant"
                                        AppLanguage.ENGLISH -> "Next"
                                    }
                                },
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = if (isLastPage) Icons.Rounded.Check else Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }
        }
    }

    if (showFullPolicyDialog) {
        DarajaPrivacyPolicyDialog(
            lang = lang,
            onDismiss = { showFullPolicyDialog = false }
        )
    }
}

@Composable
private fun OnboardingWelcomePage(
    lang: AppLanguage,
    reducedMotion: Boolean
) {
    val palette = LocalDarajaPalette.current
    val pulse = if (reducedMotion) {
        1f
    } else {
        val inf = rememberInfiniteTransition(label = "onboarding_emblem_pulse")
        val v by inf.animateFloat(
            initialValue = 0.96f,
            targetValue = 1.04f,
            animationSpec = infiniteRepeatable(tween(1800, easing = FastOutSlowInEasing), RepeatMode.Reverse),
            label = "emblem_scale"
        )
        v
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(18.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(124.dp)
                .graphicsLayer {
                    scaleX = pulse
                    scaleY = pulse
                }
        ) {
            Box(
                modifier = Modifier
                    .size(124.dp)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(palette.green.copy(alpha = 0.28f), Color.Transparent)
                        ),
                        shape = CircleShape
                    )
            )
            OnboardingDarajaEmblem(sizeDp = 86.dp)
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = when (lang) {
                    AppLanguage.ARABIC -> "مرحباً بك في درجة"
                    AppLanguage.FRENCH -> "Bienvenue sur Daraja"
                    AppLanguage.ENGLISH -> "Welcome to Daraja"
                },
                style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                color = palette.ink,
                textAlign = TextAlign.Center
            )
            Text(
                text = when (lang) {
                    AppLanguage.ARABIC -> "تجربة جامعية حديثة وموحّدة تجمع نقاطك، امتحاناتك، جدولك، الإطعام، والنقل في تطبيق واحد سريع وآمن."
                    AppLanguage.FRENCH -> "Une expérience étudiante moderne et unifiée réunissant vos notes, examens, emploi du temps, repas et transport."
                    AppLanguage.ENGLISH -> "A modern, unified student companion bringing grades, exams, timetable, meals, and transport into one fast, secure app."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = palette.muted,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 8.dp)
            )
        }

        Surface(
            shape = RoundedCornerShape(24.dp),
            color = palette.surface.copy(alpha = if (palette.isDark) 0.88f else 0.94f),
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OnboardingBulletRow(
                    icon = Icons.Rounded.Lock,
                    text = when (lang) {
                        AppLanguage.ARABIC -> "اتصال مباشر ومشفّر HTTPS بالخوادم الرسمية"
                        AppLanguage.FRENCH -> "Connexion HTTPS directe aux serveurs officiels"
                        AppLanguage.ENGLISH -> "Direct encrypted HTTPS to official servers"
                    }
                )
                OnboardingBulletRow(
                    icon = Icons.Rounded.Block,
                    text = when (lang) {
                        AppLanguage.ARABIC -> "بدون خادم وسيط، بدون إعلانات، وبدون تتبّع"
                        AppLanguage.FRENCH -> "Sans serveur intermédiaire, sans pub ni traceur"
                        AppLanguage.ENGLISH -> "Zero proxy backend, zero ads, zero trackers"
                    }
                )
                OnboardingBulletRow(
                    icon = Icons.Rounded.Shield,
                    text = when (lang) {
                        AppLanguage.ARABIC -> "مبادرة طلابية مفتوحة المصدر ومستقلة"
                        AppLanguage.FRENCH -> "Initiative étudiante indépendante et open-source"
                        AppLanguage.ENGLISH -> "Independent, open-source student initiative"
                    }
                )
            }
        }
    }
}

@Composable
private fun OnboardingFeaturePage(
    heroRes: Int,
    badgeRes: Int,
    title: String,
    subtitle: String,
    bullets: List<String>
) {
    val palette = LocalDarajaPalette.current

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(144.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(144.dp)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(palette.green.copy(alpha = if (palette.isDark) 0.25f else 0.16f), Color.Transparent)
                        ),
                        shape = CircleShape
                    )
            )
            Surface(
                shape = RoundedCornerShape(30.dp),
                color = palette.surface.copy(alpha = if (palette.isDark) 0.88f else 0.96f),
                border = BorderStroke(1.dp, palette.border),
                modifier = Modifier.size(114.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Daraja3DPngIcon(resId = heroRes, size = 82.dp)
                }
            }
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = palette.surface,
                border = BorderStroke(1.dp, palette.border),
                modifier = Modifier
                    .size(46.dp)
                    .align(Alignment.BottomEnd)
                    .offset(x = (-4).dp, y = (-4).dp)
                    .shadow(8.dp, RoundedCornerShape(14.dp), ambientColor = palette.green.copy(alpha = 0.25f))
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Daraja3DPngIcon(resId = badgeRes, size = 32.dp)
                }
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = palette.ink,
                textAlign = TextAlign.Center
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = palette.muted,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = 8.dp)
            )
        }

        Surface(
            shape = RoundedCornerShape(24.dp),
            color = palette.surface.copy(alpha = if (palette.isDark) 0.88f else 0.94f),
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                bullets.forEach { line ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(palette.greenSoft)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = palette.green,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Text(
                            text = line,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.ink,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OnboardingPrivacyPage(
    lang: AppLanguage,
    accepted: Boolean,
    onToggleAccepted: (Boolean) -> Unit,
    onOpenFullPolicy: () -> Unit,
    onOpenGitHubPolicy: () -> Unit
) {
    val palette = LocalDarajaPalette.current

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Surface(
            shape = RoundedCornerShape(26.dp),
            color = palette.surface.copy(alpha = if (palette.isDark) 0.90f else 0.96f),
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier.size(86.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Daraja3DPngIcon(resId = R.drawable.ic_3d_security, size = 62.dp)
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = when (lang) {
                    AppLanguage.ARABIC -> "سياسة الخصوصية"
                    AppLanguage.FRENCH -> "Politique de confidentialité"
                    AppLanguage.ENGLISH -> "Privacy Policy"
                },
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                color = palette.ink,
                textAlign = TextAlign.Center
            )
            Text(
                text = when (lang) {
                    AppLanguage.ARABIC -> "بياناتك الجامعية ملك لك وحدك — راجع ملخص الخصوصية ووافق للمتابعة."
                    AppLanguage.FRENCH -> "Vos données universitaires vous appartiennent — acceptez pour continuer."
                    AppLanguage.ENGLISH -> "Your academic data stays yours — review and accept to continue."
                },
                style = MaterialTheme.typography.bodySmall,
                color = palette.muted,
                textAlign = TextAlign.Center
            )
        }

        Surface(
            shape = RoundedCornerShape(22.dp),
            color = palette.surface.copy(alpha = if (palette.isDark) 0.88f else 0.95f),
            border = BorderStroke(1.dp, palette.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OnboardingBulletRow(
                    icon = Icons.Rounded.Lock,
                    text = when (lang) {
                        AppLanguage.ARABIC -> "اتصال مباشر عبر HTTPS بالخوادم الرسمية"
                        AppLanguage.FRENCH -> "HTTPS direct vers les serveurs officiels"
                        AppLanguage.ENGLISH -> "Direct HTTPS to official servers"
                    }
                )
                OnboardingBulletRow(
                    icon = Icons.Rounded.Shield,
                    text = when (lang) {
                        AppLanguage.ARABIC -> "لا تُحفظ كلمات المرور أو رموز PIN كنص صريح"
                        AppLanguage.FRENCH -> "Aucun mot de passe ni code PIN enregistré"
                        AppLanguage.ENGLISH -> "No saved passwords or plain-text PINs"
                    }
                )
                OnboardingBulletRow(
                    icon = Icons.Rounded.Block,
                    text = when (lang) {
                        AppLanguage.ARABIC -> "لا إعلانات، لا أدوات تتبّع، ولا بيع للبيانات"
                        AppLanguage.FRENCH -> "Sans publicité, sans traceur, sans revente"
                        AppLanguage.ENGLISH -> "Zero ads, zero trackers, no data selling"
                    }
                )
                OnboardingBulletRow(
                    icon = Icons.Rounded.Widgets,
                    text = when (lang) {
                        AppLanguage.ARABIC -> "ملخصات الويدجت غير حساسة وتُمسح عند الخروج"
                        AppLanguage.FRENCH -> "Widgets non sensibles, effacés à la déconnexion"
                        AppLanguage.ENGLISH -> "Non-sensitive widgets, cleared on logout"
                    }
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onOpenFullPolicy,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, palette.green.copy(alpha = 0.55f)),
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .testTag("onboarding_read_policy_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Policy,
                    contentDescription = null,
                    tint = palette.green,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = when (lang) {
                        AppLanguage.ARABIC -> "قراءة السياسة"
                        AppLanguage.FRENCH -> "Lire la politique"
                        AppLanguage.ENGLISH -> "Read Policy"
                    },
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = palette.green,
                    maxLines = 1
                )
            }

            OutlinedButton(
                onClick = onOpenGitHubPolicy,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, palette.border),
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .testTag("onboarding_github_policy_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                    contentDescription = null,
                    tint = palette.muted,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = BidiText.ltr("GitHub"),
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                    color = palette.muted,
                    maxLines = 1
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = if (accepted) palette.greenSoft else palette.surface2,
            border = BorderStroke(
                width = 1.dp,
                color = if (accepted) palette.green else palette.border
            ),
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable { onToggleAccepted(!accepted) }
                .testTag("onboarding_privacy_checkbox_row")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Checkbox(
                    checked = accepted,
                    onCheckedChange = onToggleAccepted,
                    colors = CheckboxDefaults.colors(
                        checkedColor = palette.green,
                        uncheckedColor = palette.muted,
                        checkmarkColor = if (palette.isDark) Color(0xFF061610) else Color.White
                    ),
                    modifier = Modifier.testTag("onboarding_privacy_checkbox")
                )
                Text(
                    text = when (lang) {
                        AppLanguage.ARABIC -> "أوافق على سياسة الخصوصية وإخلاء المسؤولية"
                        AppLanguage.FRENCH -> "J'accepte la politique de confidentialité et l'avertissement"
                        AppLanguage.ENGLISH -> "I accept the Privacy Policy and disclaimer"
                    },
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = palette.ink,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun OnboardingBulletRow(
    icon: ImageVector,
    text: String
) {
    val palette = LocalDarajaPalette.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(30.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(palette.greenSoft)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = palette.green,
                modifier = Modifier.size(16.dp)
            )
        }
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
            color = palette.ink,
            modifier = Modifier.weight(1f)
        )
    }
}

@Composable
private fun OnboardingDarajaEmblem(sizeDp: androidx.compose.ui.unit.Dp) {
    Canvas(modifier = Modifier.size(sizeDp)) {
        val s = size.minDimension
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(Color(0xFF1F9A6B), Color(0xFF0B4E34))
            ),
            topLeft = Offset(s * 0.02f, s * 0.02f),
            size = Size(s * 0.96f, s * 0.96f),
            cornerRadius = CornerRadius(s * 0.28f, s * 0.28f)
        )
        val dx = s * 0.29f
        val dy = s * 0.30f
        val dr = s * 0.095f
        drawCircle(
            color = Color(0xFFA7F3D0).copy(alpha = 0.34f),
            radius = dr * 1.5f,
            center = Offset(dx, dy)
        )
        val diamond = Path().apply {
            moveTo(dx, dy - dr)
            lineTo(dx + dr, dy)
            lineTo(dx, dy + dr)
            lineTo(dx - dr, dy)
            close()
        }
        drawPath(diamond, color = Color(0xFFA7F3D0))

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

/**
 * Scrollable in-app Privacy Policy modal dialog used by both Page 5 of [DarajaOnboardingScreen]
 * and the Settings **Privacy Policy** row. Localized in AR / FR / EN with zero AI or personal
 * developer name mentions, plus GitHub online link and official contact row.
 */
@Composable
fun DarajaPrivacyPolicyDialog(
    lang: AppLanguage,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val palette = LocalDarajaPalette.current
    val isRtl = lang == AppLanguage.ARABIC
    val layoutDir = if (isRtl) LayoutDirection.Rtl else LayoutDirection.Ltr

    val sections = remember(lang) { privacyPolicySections(lang) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = palette.surface.copy(alpha = if (palette.isDark) 0.96f else 0.99f),
                border = BorderStroke(1.dp, palette.border),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 24.dp)
                    .widthIn(max = 500.dp)
                    .heightIn(max = 680.dp)
                    .testTag("daraja_privacy_policy_dialog")
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // Header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Daraja3DPngIcon(resId = R.drawable.ic_3d_security, size = 40.dp)
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = when (lang) {
                                    AppLanguage.ARABIC -> "سياسة الخصوصية"
                                    AppLanguage.FRENCH -> "Politique de confidentialité"
                                    AppLanguage.ENGLISH -> "Privacy Policy"
                                },
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                color = palette.ink
                            )
                            Text(
                                text = when (lang) {
                                    AppLanguage.ARABIC -> "الإصدار ${BidiText.ltr("v${DarajaPrivacyPreferences.CURRENT_POLICY_VERSION}")}"
                                    AppLanguage.FRENCH -> "Version ${DarajaPrivacyPreferences.CURRENT_POLICY_VERSION}"
                                    AppLanguage.ENGLISH -> "Policy Version ${DarajaPrivacyPreferences.CURRENT_POLICY_VERSION}"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.muted
                            )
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

                    // Scrollable Sections
                    Column(
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        sections.forEach { (heading, body) ->
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = palette.surface2,
                                border = BorderStroke(0.8.dp, palette.border),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(13.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = heading,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = palette.green
                                    )
                                    Text(
                                        text = body,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.ink
                                    )
                                }
                            }
                        }

                        // Official Contact Row
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = palette.greenSoft,
                            border = BorderStroke(1.dp, palette.green.copy(alpha = 0.35f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    val ticketId = generateFeedbackTicketId()
                                    val category = when (lang) {
                                        AppLanguage.ARABIC -> "استفسار حول الخصوصية"
                                        AppLanguage.FRENCH -> "Question confidentialité"
                                        AppLanguage.ENGLISH -> "Privacy Inquiry"
                                    }
                                    launchDarajaEmailIntent(
                                        context = context,
                                        lang = lang,
                                        subject = formatFeedbackEmailSubject(lang, BuildConfig.VERSION_NAME, ticketId, category),
                                        body = formatFeedbackEmailBody(lang, ticketId, category, BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE, "")
                                    )
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(13.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Email,
                                    contentDescription = null,
                                    tint = palette.green,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = when (lang) {
                                            AppLanguage.ARABIC -> "للتواصل حول الخصوصية"
                                            AppLanguage.FRENCH -> "Contact confidentialité"
                                            AppLanguage.ENGLISH -> "Privacy Contact"
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = palette.green
                                    )
                                    Text(
                                        text = BidiText.ltr(DEVELOPER_EMAIL),
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = palette.ink
                                    )
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(4.dp))
                    }

                    // Footer Actions
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 18.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { openExternalUrl(context, PRIVACY_POLICY_GITHUB_URL) },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, palette.border),
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                contentDescription = null,
                                tint = palette.green,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = when (lang) {
                                    AppLanguage.ARABIC -> "عرض عبر الإنترنت"
                                    AppLanguage.FRENCH -> "Voir en ligne"
                                    AppLanguage.ENGLISH -> "View Online"
                                },
                                color = palette.green,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                maxLines = 1
                            )
                        }
                        Button(
                            onClick = onDismiss,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = palette.green,
                                contentColor = if (palette.isDark) Color(0xFF061610) else Color.White
                            ),
                            modifier = Modifier
                                .height(46.dp)
                        ) {
                            Text(
                                text = when (lang) {
                                    AppLanguage.ARABIC -> "إغلاق"
                                    AppLanguage.FRENCH -> "Fermer"
                                    AppLanguage.ENGLISH -> "Close"
                                },
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun openExternalUrl(context: Context, url: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
    } catch (_: ActivityNotFoundException) {
        // No browser installed
    } catch (_: Exception) {
        // Ignore malformed or blocked intents safely
    }
}

private fun privacyPolicySections(lang: AppLanguage): List<Pair<String, String>> = when (lang) {
    AppLanguage.ARABIC -> listOf(
        "1. إخلاء المسؤولية" to "درجة مبادرة طلابية مستقلة ومفتوحة المصدر وغير رسمية، غير تابعة لوزارة التعليم العالي والبحث العلمي (MESRS) أو ONOU أو PROGRES / WebEtu أو MyBus.",
        "2. الاتصال المباشر والشفافية" to "يتصل التطبيق مباشرة من هاتفك بالخوادم الرسمية عبر HTTPS المشفّر. لا يوجد أي خادم وسيط، ولا إعلانات، ولا أدوات تتبّع، ولا بيع أو مشاركة للبيانات.",
        "3. كلمات المرور والتخزين المشفّر" to "تُستخدم كلمات المرور ورموز PIN في الذاكرة المؤقتة فقط ولا تُحفظ كنص صريح. يُحفظ التخزين الأكاديمي المؤقت محلياً داخل Android Keystore، ويعتمد القفل البيومتري على واجهة أندرويد الرسمية دون تخزين أي بصمة.",
        "4. أدوات الشاشة الرئيسية (Widgets)" to "يحفظ daraja_widget_cache ملخصات عرض غير حساسة فقط (الامتحان القادم، الحصة، حالة الوجبة، آخر نقطة، وتفضيلات الشكل). لا تُحفظ كلمات المرور أو التوكنات أو أرقام التسجيل، وتُمسح ملخصات الحساب عند تسجيل الخروج.",
        "5. البلاغات والاقتراحات" to "يفتح التطبيق بريدك بشكل طوعي موجّهاً إلى contact.daraja.app@gmail.com مع رسالتك حرفياً ورقم التذكرة وإصدار التطبيق والجهاز فقط — دون إرفاق أي كلمات مرور أو أرقام تسجيل.",
        "6. حذف البيانات" to "يمكنك مسح جميع بياناتك المحلية في أي وقت عبر زر تسجيل الخروج ومسح البيانات في الإعدادات أو بإلغاء تثبيت التطبيق."
    )
    AppLanguage.FRENCH -> listOf(
        "1. Avertissement" to "Daraja est une initiative étudiante indépendante, open-source et non officielle, sans affiliation avec le MESRS, l'ONOU, PROGRES / WebEtu ou MyBus.",
        "2. HTTPS direct — Aucun serveur intermédiaire" to "L'application se connecte directement aux serveurs officiels via HTTPS chiffré. Aucun backend Daraja, aucune publicité, aucun traceur, aucune revente de données.",
        "3. Mots de passe & cache chiffré" to "Les mots de passe et codes PIN restent uniquement en mémoire vive. Le cache académique est chiffré localement via Android Keystore et la biométrie passe par BiometricPrompt sans rien stocker.",
        "4. Widgets d'écran d'accueil" to "daraja_widget_cache ne stocke que des résumés non sensibles (prochain examen, cours, statut du repas, dernière note et style). Aucun mot de passe, jeton ou matricule ; effacement automatique à la déconnexion.",
        "5. Signalements par e-mail" to "L'envoi vers contact.daraja.app@gmail.com est volontaire via mailto: et inclut uniquement votre message exact, le ticket, la catégorie, la version de l'app/OS et le modèle d'appareil.",
        "6. Suppression des données" to "Supprimez toutes les données locales à tout moment via Déconnexion & Effacement dans les paramètres ou en désinstallant l'application."
    )
    AppLanguage.ENGLISH -> listOf(
        "1. Disclaimer" to "Daraja is an unofficial, independent, open-source student initiative and is not affiliated with MESRS, ONOU, PROGRES / WebEtu, or MyBus.",
        "2. Direct HTTPS — No Backend, No Ads" to "Daraja connects directly from your phone to official university servers over encrypted HTTPS. There is no Daraja proxy server, zero ads, zero trackers, and no data selling.",
        "3. Passwords & Encrypted Cache" to "Passwords and PINs are kept in volatile memory only (never saved in plain text). Academic cache is encrypted locally via Android Keystore, and optional biometric lock uses Android's official BiometricPrompt API.",
        "4. Home-Screen Widgets" to "daraja_widget_cache stores strictly non-sensitive display summaries only (upcoming exam, next class, meal status, latest grade, and widget style). No passwords, tokens, cookies, or student IDs — cleared on logout.",
        "5. Voluntary Feedback Drafts" to "Feedback opens your mail app voluntarily to contact.daraja.app@gmail.com with your verbatim message, ticket ID, category, app/OS version, and device model only — never sensitive credentials.",
        "6. Data Deletion" to "Delete all local data anytime via Logout & Wipe Data in Settings or by uninstalling the app."
    )
}
