package com.example.ui.components

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.BuildConfig
import com.example.i18n.BidiText
import com.example.ui.theme.LocalDarajaPalette
import com.example.updates.AppVersionInfo
import com.example.updates.GitHubUpdateChecker
import com.example.updates.UpdateCheckResult
import kotlinx.coroutines.launch

object DarajaPermissionHelper {
    private const val PREFS = "daraja_permission_onboarding"
    private const val KEY_DISMISSED = "bg_notif_prompt_dismissed_v1"

    fun getAppVersionName(context: Context): String =
        AppVersionInfo.get(context).versionName

    fun isNotificationGranted(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun isBatteryUnrestricted(context: Context): Boolean {
        return runCatching {
            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            pm?.isIgnoringBatteryOptimizations(context.packageName) ?: true
        }.getOrDefault(true)
    }

    fun isOnboardingDismissed(context: Context): Boolean =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getBoolean(KEY_DISMISSED, false)

    fun setOnboardingDismissed(context: Context, dismissed: Boolean = true) {
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_DISMISSED, dismissed)
            .apply()
    }

    fun openBatteryOptimizationSettings(context: Context) {
        runCatching {
            val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                data = Uri.parse("package:${context.packageName}")
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }.onFailure {
            runCatching {
                context.startActivity(
                    Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS).apply {
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                )
            }.onFailure {
                openAppDetailsSettings(context)
            }
        }
    }

    fun openNotificationOrBatterySettings(context: Context) {
        if (!isNotificationGranted(context)) {
            runCatching {
                val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                    putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(intent)
            }.onFailure {
                openAppDetailsSettings(context)
            }
        } else {
            openBatteryOptimizationSettings(context)
        }
    }

    private fun openAppDetailsSettings(context: Context) {
        runCatching {
            context.startActivity(
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.parse("package:${context.packageName}")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            )
        }
    }
}

/**
 * Reusable tactile, soft-3D layered colorful icon badge built purely in Compose
 * (rich vertical gradient fill + soft tinted drop shadow + 1dp bright top-edge inner highlight
 * + crisp white rounded vector icon inside).
 */
@Composable
fun Daraja3DIconBadge(
    icon: ImageVector,
    topColor: Color,
    bottomColor: Color,
    modifier: Modifier = Modifier,
    size: androidx.compose.ui.unit.Dp = 48.dp,
    cornerRadius: androidx.compose.ui.unit.Dp = 16.dp,
    iconSize: androidx.compose.ui.unit.Dp = 25.dp,
    elevation: androidx.compose.ui.unit.Dp = 8.dp
) {
    val shape = RoundedCornerShape(cornerRadius)
    Box(
        modifier = modifier
            .size(size)
            .shadow(
                elevation = elevation,
                shape = shape,
                ambientColor = bottomColor.copy(alpha = 0.44f),
                spotColor = bottomColor.copy(alpha = 0.52f)
            )
            .clip(shape)
            .background(
                brush = Brush.verticalGradient(
                    colors = listOf(topColor, bottomColor)
                )
            )
            .border(
                border = BorderStroke(
                    width = 1.dp,
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.68f),
                            Color.White.copy(alpha = 0.14f),
                            Color.Transparent
                        )
                    )
                ),
                shape = shape
            ),
        contentAlignment = Alignment.Center
    ) {
        // Subtle inner top-edge sheen for tactile 3D glass depth
        Box(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth()
                .height(size * 0.44f)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color.White.copy(alpha = 0.24f),
                            Color.Transparent
                        )
                    )
                )
        )
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(iconSize)
        )
    }
}

/**
 * Compatibility alias delegating to [Daraja3DIconBadge].
 */
@Composable
fun Soft3DIconBadge(
    icon: ImageVector,
    topColor: Color,
    bottomColor: Color,
    modifier: Modifier = Modifier
) {
    Daraja3DIconBadge(
        icon = icon,
        topColor = topColor,
        bottomColor = bottomColor,
        modifier = modifier
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PermissionOnboardingBottomSheet(
    notificationsGranted: Boolean,
    batteryUnrestricted: Boolean,
    onGrantNow: () -> Unit,
    onLater: () -> Unit
) {
    val palette = LocalDarajaPalette.current

    ModalBottomSheet(
        onDismissRequest = onLater,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp)
                .padding(bottom = 30.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Soft3DIconBadge(
                icon = Icons.Rounded.NotificationsActive,
                topColor = Color(0xFF45B375),
                bottomColor = Color(0xFF1B6B4A)
            )

            Text(
                text = "فعّل الإشعارات والعمل في الخلفية",
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                color = palette.ink
            )

            Text(
                text = "لتصلك تنبيهات النقاط الجديدة، تذكيرات الحصص، ونتائج الحجز التلقائي في وقتها حتى عند إغلاق التطبيق.",
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                color = palette.muted
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(palette.surface2)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                PermissionStatusCheckRow(
                    label = "صلاحية الإشعارات",
                    granted = notificationsGranted
                )
                PermissionStatusCheckRow(
                    label = "العمل في الخلفية (بدون قيود البطارية)",
                    granted = batteryUnrestricted
                )
            }

            Button(
                onClick = onGrantNow,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("onboarding_grant_permissions"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.green,
                    contentColor = Color.White
                )
            ) {
                Text(
                    text = "منح الصلاحية الآن",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                )
            }

            TextButton(
                onClick = onLater,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("onboarding_permissions_later")
            ) {
                Text(
                    text = "لاحقاً",
                    color = palette.muted,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}

@Composable
private fun PermissionStatusCheckRow(
    label: String,
    granted: Boolean
) {
    val palette = LocalDarajaPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(
            imageVector = if (granted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (granted) palette.validatedFg else palette.pendingFg,
            modifier = Modifier.size(22.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
            color = palette.ink,
            modifier = Modifier.weight(1f)
        )
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = if (granted) palette.validatedBg else palette.pendingBg
        ) {
            Text(
                text = if (granted) "مفعّل" else "غير مفعّل",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = if (granted) palette.validatedFg else palette.pendingFg,
                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
            )
        }
    }
}

private data class WhatsNewHighlight(
    val title: String,
    val description: String,
    val icon: ImageVector,
    val topColor: Color,
    val bottomColor: Color
)

private val DARAJA_HIGHLIGHTS = listOf(
    WhatsNewHighlight(
        title = "مساعد المنحة الجامعية PDF",
        description = "تجهيز كل ملفات المنحة حسب حالتك وتحويلها إلى PDF جاهز + بوابة منحتي المدمجة.",
        icon = Icons.Rounded.School,
        topColor = Color(0xFF34C77B),
        bottomColor = Color(0xFF157A4B)
    ),
    WhatsNewHighlight(
        title = "الحجز التلقائي للإطعام",
        description = "حجز تلقائي قبل 24 ساعة بأيام أسبوعية تختارها ودعم كامل للطلبة غير المقيمين.",
        icon = Icons.Rounded.Restaurant,
        topColor = Color(0xFFFFA94D),
        bottomColor = Color(0xFFD96B16)
    ),
    WhatsNewHighlight(
        title = "النقاط وكشف PDF الرسمي",
        description = "عرض جميع سنوات التسجيل وتصدير كشف نقاط A4 منظم.",
        icon = Icons.Rounded.Description,
        topColor = Color(0xFF3FA9F5),
        bottomColor = Color(0xFF1865B5)
    ),
    WhatsNewHighlight(
        title = "الجدول المخصص والتذكيرات",
        description = "بناء توقيتك الأسبوعي وتذكيرات الحصص بنغمات درجة المميزة.",
        icon = Icons.Rounded.CalendarMonth,
        topColor = Color(0xFFA77BFF),
        bottomColor = Color(0xFF6B3FD1)
    ),
    WhatsNewHighlight(
        title = "الأمان بالبصمة والوجه",
        description = "حماية التطبيق عبر BiometricPrompt عند كل فتح.",
        icon = Icons.Rounded.Fingerprint,
        topColor = Color(0xFF2DD4BF),
        bottomColor = Color(0xFF0F766E)
    ),
    WhatsNewHighlight(
        title = "تصميم عصري بـ 8 ألوان",
        description = "وضع داكن وفاتح + ألوان رئيسية متعددة وشريط تنقل زجاجي سائل.",
        icon = Icons.Rounded.Palette,
        topColor = Color(0xFFFB7185),
        bottomColor = Color(0xFFBE2F4A)
    )
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WhatsNewBottomSheet(
    versionName: String,
    versionCode: Long = BuildConfig.VERSION_CODE.toLong(),
    onDismiss: () -> Unit
) {
    val palette = LocalDarajaPalette.current
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    var updateState by remember { mutableStateOf<UpdateCheckResult>(UpdateCheckResult.Idle) }

    val triggerUpdateCheck: () -> Unit = {
        if (updateState !is UpdateCheckResult.Checking) {
            updateState = UpdateCheckResult.Checking
            coroutineScope.launch {
                updateState = GitHubUpdateChecker.checkForUpdates(versionName)
            }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .padding(bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header with Daraja stepped-stairs logo badge + live semantic version & build pill
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(50.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            Brush.verticalGradient(
                                listOf(palette.greenLight, palette.greenDark)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    DarajaLogoMark(size = 36.dp, animated = false)
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "أبرز التحسينات",
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
                        color = palette.ink
                    )
                    Text(
                        text = "سجل التحديثات ومميزات تطبيق درجة",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Medium),
                        color = palette.muted
                    )
                }
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = palette.greenSoft,
                    border = BorderStroke(1.dp, palette.green.copy(alpha = 0.28f))
                ) {
                    Text(
                        text = BidiText.ltr("v$versionName (#$versionCode)"),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = palette.green,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        maxLines = 1
                    )
                }
            }

            // Live GitHub Updates Checker Card (ilyes89-hub/Daraja)
            GitHubUpdateStatusCard(
                versionName = versionName,
                versionCode = versionCode,
                state = updateState,
                onCheckNow = triggerUpdateCheck,
                onOpenUrl = { url -> GitHubUpdateChecker.openExternalUrl(context, url) }
            )

            // Highlight Cards with Soft-3D Layered Colorful Icon Badges
            DARAJA_HIGHLIGHTS.forEach { item ->
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = palette.surface2,
                    border = BorderStroke(1.dp, palette.border.copy(alpha = 0.3f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Daraja3DIconBadge(
                            icon = item.icon,
                            topColor = item.topColor,
                            bottomColor = item.bottomColor
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = palette.ink
                            )
                            Text(
                                text = item.description,
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = palette.muted
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(4.dp))

            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("whats_new_close_button"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = palette.green,
                    contentColor = Color.White
                )
            ) {
                Text(
                    text = "رائع، متابعة",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold)
                )
            }
        }
    }
}

@Composable
private fun GitHubUpdateStatusCard(
    versionName: String,
    versionCode: Long,
    state: UpdateCheckResult,
    onCheckNow: () -> Unit,
    onOpenUrl: (String) -> Unit
) {
    val palette = LocalDarajaPalette.current

    when (state) {
        UpdateCheckResult.Idle -> {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("github_update_card_idle"),
                shape = RoundedCornerShape(20.dp),
                color = palette.surface2,
                border = BorderStroke(1.dp, palette.green.copy(alpha = 0.28f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Daraja3DIconBadge(
                            icon = Icons.Rounded.SystemUpdate,
                            topColor = Color(0xFF3FA9F5),
                            bottomColor = Color(0xFF1865B5),
                            size = 42.dp,
                            cornerRadius = 14.dp,
                            iconSize = 21.dp,
                            elevation = 5.dp
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "الإصدار الحالي: ${BidiText.ltr("v$versionName")}",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = palette.ink
                            )
                            Text(
                                text = "البناء #${BidiText.ltr(versionCode.toString())} · تحديثات GitHub الرسمية",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                color = palette.muted
                            )
                        }
                    }
                    Button(
                        onClick = onCheckNow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("check_updates_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.green,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "البحث عن تحديثات",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }

        UpdateCheckResult.Checking -> {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("github_update_card_checking"),
                shape = RoundedCornerShape(20.dp),
                color = palette.greenSoft,
                border = BorderStroke(1.dp, palette.green.copy(alpha = 0.28f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CircularProgressIndicator(
                        color = palette.green,
                        strokeWidth = 2.6.dp,
                        modifier = Modifier.size(22.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "جارٍ البحث عن تحديثات...",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.ink
                        )
                        Text(
                            text = BidiText.ltr("ilyes89-hub/Daraja"),
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                            color = palette.muted
                        )
                    }
                }
            }
        }

        is UpdateCheckResult.UpdateAvailable -> {
            val rel = state.release
            val sizeLabel = GitHubUpdateChecker.formatFileSize(rel.apkSizeBytes)
            val targetUrl = rel.apkDownloadUrl ?: rel.htmlUrl
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("github_update_card_available"),
                shape = RoundedCornerShape(20.dp),
                color = palette.greenSoft,
                border = BorderStroke(1.5.dp, palette.green)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Daraja3DIconBadge(
                            icon = Icons.Rounded.Download,
                            topColor = Color(0xFF34D399),
                            bottomColor = Color(0xFF047857),
                            size = 44.dp,
                            cornerRadius = 14.dp,
                            iconSize = 22.dp,
                            elevation = 6.dp
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "تحديث جديد متوفر: ${BidiText.ltr("v${rel.cleanVersion}")}",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                color = palette.ink
                            )
                            val metaLine = buildString {
                                if (rel.title.isNotBlank() && !rel.title.equals("v${rel.cleanVersion}", ignoreCase = true)) {
                                    append(rel.title)
                                } else {
                                    append("الإصدار الحالي v${state.localVersion}")
                                }
                                if (sizeLabel != null) append(" · $sizeLabel")
                            }
                            Text(
                                text = BidiText.auto(metaLine),
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                color = palette.green,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (rel.notes.isNotBlank()) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = palette.surface.copy(alpha = 0.85f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = BidiText.auto(rel.notes),
                                style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                                color = palette.ink,
                                maxLines = 8,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    Button(
                        onClick = { onOpenUrl(targetUrl) },
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("download_update_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.green,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Download,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (sizeLabel != null) "تحميل التحديث الآن ($sizeLabel)" else "تحميل التحديث الآن",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold)
                        )
                    }

                    if (rel.apkDownloadUrl != null) {
                        TextButton(
                            onClick = { onOpenUrl(rel.htmlUrl) },
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.OpenInNew,
                                contentDescription = null,
                                tint = palette.green,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "عرض صفحة الإصدار على GitHub",
                                color = palette.green,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }
        }

        is UpdateCheckResult.UpToDate -> {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("github_update_card_uptodate"),
                shape = RoundedCornerShape(20.dp),
                color = palette.validatedBg,
                border = BorderStroke(1.dp, palette.validatedFg.copy(alpha = 0.28f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Daraja3DIconBadge(
                        icon = Icons.Rounded.VerifiedUser,
                        topColor = Color(0xFF34D399),
                        bottomColor = Color(0xFF047857),
                        size = 42.dp,
                        cornerRadius = 14.dp,
                        iconSize = 21.dp,
                        elevation = 5.dp
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "أنت تستخدم أحدث إصدار ✓",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = palette.validatedFg
                        )
                        Text(
                            text = "الإصدار الحالي: ${BidiText.ltr("v${state.localVersion}")}",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.muted
                        )
                    }
                    OutlinedButton(
                        onClick = onCheckNow,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, palette.validatedFg.copy(alpha = 0.35f)),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(
                            text = "تحديث",
                            color = palette.validatedFg,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }

        is UpdateCheckResult.NoReleasePublished -> {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("github_update_card_no_release"),
                shape = RoundedCornerShape(20.dp),
                color = palette.surface2,
                border = BorderStroke(1.dp, palette.border)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = palette.green,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = "لا توجد إصدارات منشورة بعد على GitHub",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.ink
                        )
                    }
                    TextButton(
                        onClick = { onOpenUrl(state.releasesUrl) },
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.OpenInNew,
                            contentDescription = null,
                            tint = palette.green,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "فتح صفحة الإصدارات (${BidiText.ltr("ilyes89-hub/Daraja")})",
                            color = palette.green,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }

        is UpdateCheckResult.Error -> {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("github_update_card_error"),
                shape = RoundedCornerShape(20.dp),
                color = palette.pendingBg,
                border = BorderStroke(1.dp, palette.pendingFg.copy(alpha = 0.28f))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CloudOff,
                            contentDescription = null,
                            tint = palette.pendingFg,
                            modifier = Modifier.size(22.dp)
                        )
                        Text(
                            text = state.messageAr,
                            style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.ink,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Button(
                        onClick = onCheckNow,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .testTag("retry_updates_button"),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = palette.pendingFg,
                            contentColor = Color.White
                        )
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "إعادة المحاولة",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }
    }
}

