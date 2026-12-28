package com.example.ui.screens

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.widget.Toast
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.i18n.AppLanguage
import com.example.i18n.BidiText
import com.example.ui.components.Daraja3DPngIcon
import com.example.ui.components.GlassCard
import com.example.ui.theme.LocalAppLanguage
import com.example.ui.theme.LocalDarajaPalette
import com.example.ui.theme.LocalDarajaStrings
import java.security.SecureRandom
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

const val DEVELOPER_EMAIL = "contact.daraja.app@gmail.com"

@Composable
fun FeedbackScreen(
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)

    val palette = LocalDarajaPalette.current
    val strings = LocalDarajaStrings.current
    val lang = LocalAppLanguage.current
    val isArabic = lang == AppLanguage.ARABIC
    val context = LocalContext.current

    val categories = when (lang) {
        AppLanguage.ARABIC -> listOf("إبلاغ عن مشكلة", "اقتراح ميزة", "ملاحظة")
        AppLanguage.FRENCH -> listOf("Signaler un bug", "Suggérer une idée", "Remarque")
        AppLanguage.ENGLISH -> listOf("Bug Report", "Feature Request", "Note")
    }
    var selectedCategoryIdx by remember { mutableIntStateOf(0) }
    var message by remember { mutableStateOf("") }
    var statusMessage by remember { mutableStateOf<String?>(null) }

    val sendEmail: (Boolean) -> Unit = { includeBody ->
        val category = categories.getOrElse(selectedCategoryIdx) { categories.first() }
        val ticketId = generateFeedbackTicketId()
        val subject = formatFeedbackEmailSubject(
            lang = lang,
            versionName = BuildConfig.VERSION_NAME,
            ticketId = ticketId,
            category = category
        )
        val body = formatFeedbackEmailBody(
            lang = lang,
            ticketId = ticketId,
            category = category,
            versionName = BuildConfig.VERSION_NAME,
            versionCode = BuildConfig.VERSION_CODE,
            userMessage = if (includeBody) message else ""
        )
        val launched = launchDarajaEmailIntent(
            context = context,
            lang = lang,
            subject = subject,
            body = body
        )
        statusMessage = if (launched) {
            when (lang) {
                AppLanguage.ARABIC -> "تم تجهيز الرسالة — رقم التذكرة ${BidiText.ltr("#$ticketId")}"
                AppLanguage.FRENCH -> "Message prêt — Ticket ${BidiText.ltr("#$ticketId")}"
                AppLanguage.ENGLISH -> "Report ready — Ticket ${BidiText.ltr("#$ticketId")}"
            }
        } else {
            when (lang) {
                AppLanguage.ARABIC -> "لا يوجد تطبيق بريد — انسخ البريد أدناه وأرفق ${BidiText.ltr("#$ticketId")}"
                AppLanguage.FRENCH -> "Aucune application e-mail trouvée — copiez l'adresse et indiquez ${BidiText.ltr("#$ticketId")}"
                AppLanguage.ENGLISH -> "No email app found — copy the email below and include ${BidiText.ltr("#$ticketId")}"
            }
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("feedback_back_button")
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(palette.surface)
                        .border(1.dp, palette.border, RoundedCornerShape(14.dp))
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = strings.backButtonLabel,
                        tint = palette.ink,
                        modifier = Modifier.size(21.dp)
                    )
                }
            }
            Daraja3DPngIcon(
                resId = R.drawable.ic_3d_support,
                size = 44.dp
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = when (lang) {
                        AppLanguage.ARABIC -> "الإبلاغات والاقتراحات"
                        AppLanguage.FRENCH -> "Signalements & Suggestions"
                        AppLanguage.ENGLISH -> "Reports & Suggestions"
                    },
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                    color = palette.ink
                )
                Text(
                    text = BidiText.ltr(DEVELOPER_EMAIL),
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.green
                )
            }
        }

        GlassCard(cornerRadius = 24.dp, contentPadding = 16.dp, modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(
                    text = when (lang) {
                        AppLanguage.ARABIC -> "اختر التصنيف"
                        AppLanguage.FRENCH -> "Catégorie"
                        AppLanguage.ENGLISH -> "Category"
                    },
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = palette.ink
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEachIndexed { idx, label ->
                        val active = selectedCategoryIdx == idx
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (active) palette.green else palette.surface2)
                                .border(
                                    1.dp,
                                    if (active) palette.green else palette.border,
                                    RoundedCornerShape(14.dp)
                                )
                                .clickable { selectedCategoryIdx = idx }
                                .padding(horizontal = 6.dp)
                                .testTag("feedback_category_$idx")
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (active) Color.White else palette.ink,
                                maxLines = 1
                            )
                        }
                    }
                }

                OutlinedTextField(
                    value = message,
                    onValueChange = { message = it },
                    label = {
                        Text(
                            when (lang) {
                                AppLanguage.ARABIC -> "اكتب رسالتك أو تفاصيل المشكلة..."
                                AppLanguage.FRENCH -> "Écrivez votre message..."
                                AppLanguage.ENGLISH -> "Write your message or bug details..."
                            }
                        )
                    },
                    minLines = 4,
                    maxLines = 8,
                    shape = RoundedCornerShape(16.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = palette.green,
                        unfocusedBorderColor = palette.border,
                        focusedContainerColor = palette.surface2,
                        unfocusedContainerColor = palette.surface2,
                        focusedTextColor = palette.ink,
                        unfocusedTextColor = palette.ink
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("feedback_message_input")
                )

                Button(
                    onClick = { sendEmail(true) },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = palette.green,
                        contentColor = Color.White
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("feedback_send_email_button")
                ) {
                    Icon(Icons.AutoMirrored.Rounded.Send, contentDescription = null, modifier = Modifier.size(19.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = when (lang) {
                            AppLanguage.ARABIC -> "إرسال عبر البريد الإلكتروني"
                            AppLanguage.FRENCH -> "Envoyer par e-mail"
                            AppLanguage.ENGLISH -> "Send via Email"
                        },
                        fontWeight = FontWeight.Bold
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = { sendEmail(false) },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, palette.border),
                        modifier = Modifier.weight(1f).height(48.dp)
                    ) {
                        Icon(Icons.Rounded.Email, contentDescription = null, tint = palette.green, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isArabic) "فتح البريد" else "Open Mail",
                            color = palette.green,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            cb?.setPrimaryClip(ClipData.newPlainText("Developer Email", DEVELOPER_EMAIL))
                            statusMessage = when (lang) {
                                AppLanguage.ARABIC -> "تم نسخ البريد الإلكتروني: $DEVELOPER_EMAIL"
                                AppLanguage.FRENCH -> "E-mail copié : $DEVELOPER_EMAIL"
                                AppLanguage.ENGLISH -> "Copied: $DEVELOPER_EMAIL"
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, palette.border),
                        modifier = Modifier.weight(1f).height(48.dp)
                            .testTag("feedback_copy_email_button")
                    ) {
                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, tint = palette.green, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isArabic) "نسخ البريد" else "Copy Email",
                            color = palette.green,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (statusMessage != null) {
                    Surface(
                        color = palette.greenSoft,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = statusMessage!!,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = palette.green,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Generates a unique local ticket ID per feedback submission (`DRJ-YYYYMMDD-XXXX`).
 * Uses `Locale.US` so date digits stay ASCII even under Arabic device locales.
 */
internal fun generateFeedbackTicketId(): String {
    val dateStr = SimpleDateFormat("yyyyMMdd", Locale.US).format(Date())
    val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    val random = SecureRandom()
    val suffix = buildString(4) {
        repeat(4) {
            append(alphabet[random.nextInt(alphabet.length)])
        }
    }
    return "DRJ-$dateStr-$suffix"
}

/**
 * Formats the feedback email subject matching the active app language:
 * `[درجة | ‎v{VERSION}‎] ‎#{TICKET_ID}‎ — {CATEGORY}` (AR, LRM-isolated) or
 * `[Daraja | v{VERSION}] #{TICKET_ID} — {CATEGORY}` (FR/EN).
 */
internal fun formatFeedbackEmailSubject(
    lang: AppLanguage,
    versionName: String,
    ticketId: String,
    category: String
): String {
    val lrm = '\u200E'
    return if (lang == AppLanguage.ARABIC) {
        "[درجة | ${lrm}v$versionName$lrm] $lrm#$ticketId$lrm — $category"
    } else {
        "[Daraja | v$versionName] #$ticketId — $category"
    }
}

/**
 * Builds the feedback email body with the exact verbatim user message FIRST at the top
 * (no trimming or truncation; preserving Arabic/French/English characters, emojis, and line breaks),
 * followed by a clean divider and localized bulleted non-sensitive diagnostics using LRM (`\u200E`)
 * isolation so Gmail renders Arabic/English without bidi flipping.
 * Never includes passwords, tokens, PINs, or student IDs.
 */
internal fun formatFeedbackEmailBody(
    lang: AppLanguage,
    ticketId: String,
    category: String,
    versionName: String = BuildConfig.VERSION_NAME,
    versionCode: Int = BuildConfig.VERSION_CODE,
    userMessage: String = ""
): String {
    val lrm = '\u200E'
    val divider = "────────────────────"
    val manufacturer = Build.MANUFACTURER?.trim().orEmpty()
    val model = Build.MODEL?.trim().orEmpty()
    val device = when {
        manufacturer.isEmpty() && model.isEmpty() -> "Unknown"
        manufacturer.isEmpty() -> model
        model.isEmpty() -> manufacturer
        model.startsWith(manufacturer, ignoreCase = true) -> model
        else -> "$manufacturer $model"
    }.replaceFirstChar { ch -> if (ch.isLowerCase()) ch.titlecase(Locale.US) else ch.toString() }
    val androidVersion = Build.VERSION.RELEASE?.trim().orEmpty().ifEmpty { "Unknown" }

    return buildString {
        append(userMessage)
        if (userMessage.isNotEmpty()) {
            append("\n\n")
        }
        append(divider).append('\n')
        when (lang) {
            AppLanguage.ARABIC -> {
                append("تفاصيل الرسالة والتطبيق:\n")
                append("• رقم التذكرة: ").append(lrm).append('#').append(ticketId).append(lrm).append('\n')
                append("• التصنيف: ").append(category).append('\n')
                append("• إصدار التطبيق: ").append(lrm).append('v').append(versionName).append(" (build ").append(versionCode).append(')').append(lrm).append('\n')
                append("• لغة التطبيق: العربية (AR)\n")
                append("• نظام أندرويد: ").append(lrm).append("Android ").append(androidVersion).append(lrm).append('\n')
                append("• الجهاز: ").append(lrm).append(device).append(lrm)
            }
            AppLanguage.FRENCH -> {
                append("Détails du message et de l'application :\n")
                append("• Numéro du ticket : ").append(lrm).append('#').append(ticketId).append(lrm).append('\n')
                append("• Catégorie : ").append(category).append('\n')
                append("• Version : ").append(lrm).append('v').append(versionName).append(" (build ").append(versionCode).append(')').append(lrm).append('\n')
                append("• Langue : Français (FR)\n")
                append("• Système Android : ").append(lrm).append("Android ").append(androidVersion).append(lrm).append('\n')
                append("• Appareil : ").append(lrm).append(device).append(lrm)
            }
            AppLanguage.ENGLISH -> {
                append("Message & App Details:\n")
                append("• Ticket ID: ").append(lrm).append('#').append(ticketId).append(lrm).append('\n')
                append("• Category: ").append(category).append('\n')
                append("• App Version: ").append(lrm).append('v').append(versionName).append(" (build ").append(versionCode).append(')').append(lrm).append('\n')
                append("• Language: English (EN)\n")
                append("• Android OS: ").append(lrm).append("Android ").append(androidVersion).append(lrm).append('\n')
                append("• Device: ").append(lrm).append(device).append(lrm)
            }
        }
    }
}

/**
 * Opens an email composer targeting [DEVELOPER_EMAIL] while preserving exact UTF-8 text
 * (Arabic/French/English characters, emojis, spaces, and line breaks).
 * Encodes `subject` and `body` into the `mailto:` query string via [Uri.encode] (using `%20`
 * for spaces, never `+`) because modern Android Gmail ignores `EXTRA_SUBJECT`/`EXTRA_TEXT`
 * on a bare `mailto:<email>` URI; extras are also kept for clients that read them directly.
 * Falls back safely to ACTION_SEND (`message/rfc822`) if no `mailto:` handler is available.
 */
internal fun launchDarajaEmailIntent(
    context: Context,
    lang: AppLanguage,
    subject: String,
    body: String
): Boolean {
    val chooserTitle = when (lang) {
        AppLanguage.ARABIC -> "إرسال البريد الإلكتروني"
        AppLanguage.FRENCH -> "Envoyer un e-mail"
        AppLanguage.ENGLISH -> "Send Email"
    }
    val recipient = DEVELOPER_EMAIL
    val encodedSubject = Uri.encode(subject)
    val encodedBody = Uri.encode(body)
    val mailtoUri = Uri.parse(
        "mailto:$recipient?subject=$encodedSubject&body=$encodedBody"
    )
    val mailtoIntent = Intent(Intent.ACTION_SENDTO).apply {
        data = mailtoUri
        putExtra(Intent.EXTRA_EMAIL, arrayOf(recipient))
        putExtra(Intent.EXTRA_SUBJECT, subject)
        if (body.isNotEmpty()) {
            putExtra(Intent.EXTRA_TEXT, body)
        }
    }
    val sentViaMailto = try {
        context.startActivity(Intent.createChooser(mailtoIntent, chooserTitle))
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: Exception) {
        false
    }
    if (sentViaMailto) return true

    val fallbackIntent = Intent(Intent.ACTION_SEND).apply {
        type = "message/rfc822"
        putExtra(Intent.EXTRA_EMAIL, arrayOf(DEVELOPER_EMAIL))
        putExtra(Intent.EXTRA_SUBJECT, subject)
        if (body.isNotEmpty()) {
            putExtra(Intent.EXTRA_TEXT, body)
        }
    }
    val sentViaFallback = try {
        context.startActivity(Intent.createChooser(fallbackIntent, chooserTitle))
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: Exception) {
        false
    }
    if (!sentViaFallback) {
        val noMailMsg = when (lang) {
            AppLanguage.ARABIC -> "لا يوجد تطبيق بريد إلكتروني مثبّت"
            AppLanguage.FRENCH -> "Aucune application e-mail installée"
            AppLanguage.ENGLISH -> "No email app installed"
        }
        runCatching {
            Toast.makeText(context, noMailMsg, Toast.LENGTH_SHORT).show()
        }
    }
    return sentViaFallback
}
