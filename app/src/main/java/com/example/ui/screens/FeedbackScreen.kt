package com.example.ui.screens

import android.content.ActivityNotFoundException
import android.content.ClipData
import android.widget.Toast
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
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

const val DEVELOPER_EMAIL = "lyes.ghiti.2221@gmail.com"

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
        val subject = "[$category] Daraja v${BuildConfig.VERSION_NAME}"
        val body = if (includeBody) {
            buildString {
                append(message)
                if (message.isNotEmpty()) {
                    append("\n\n")
                }
                append("---\n")
                append("Daraja v${BuildConfig.VERSION_NAME}\n")
                append("Category: $category")
            }
        } else {
            ""
        }
        val launched = launchDarajaEmailIntent(
            context = context,
            lang = lang,
            subject = subject,
            body = body
        )
        if (!launched) {
            statusMessage = when (lang) {
                AppLanguage.ARABIC -> "لا يوجد تطبيق بريد — يمكنك نسخ البريد الإلكتروني أدناه"
                AppLanguage.FRENCH -> "Aucune application e-mail trouvée — copiez l'adresse ci-dessous"
                AppLanguage.ENGLISH -> "No email app found — copy the email below"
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
 * Opens an email composer targeting [DEVELOPER_EMAIL] while preserving exact UTF-8 text
 * (Arabic characters, spaces, and line breaks) via Intent extras instead of raw query concatenation.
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
    val mailtoIntent = Intent(Intent.ACTION_SENDTO).apply {
        data = Uri.parse("mailto:")
        putExtra(Intent.EXTRA_EMAIL, arrayOf(DEVELOPER_EMAIL))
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
