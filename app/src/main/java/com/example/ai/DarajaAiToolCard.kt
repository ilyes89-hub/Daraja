package com.example.ai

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.AlarmAdd
import androidx.compose.material.icons.rounded.AlarmOff
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.i18n.AppLanguage
import com.example.ui.theme.LocalDarajaPalette

/**
 * Native Compose inline action card for confirmation-gated and local-only Daraja AI tools.
 * Visually unified with [DarajaAiInlineQuizCard].
 */
@Composable
internal fun DarajaAiToolCard(
    action: DarajaAiToolAction,
    status: DarajaAiToolStatus,
    resultText: String?,
    appLang: AppLanguage,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    onRetry: () -> Unit
) {
    val palette = LocalDarajaPalette.current
    val isRtl = appLang == AppLanguage.ARABIC
    val icon = when (action) {
        is DarajaAiToolAction.NavigateToScreen -> Icons.AutoMirrored.Rounded.OpenInNew
        is DarajaAiToolAction.ComputeLocalGpa -> Icons.Rounded.Calculate
        is DarajaAiToolAction.ListTimetableEntries -> Icons.Rounded.CalendarMonth
        is DarajaAiToolAction.AddTimetableReminder -> Icons.Rounded.AlarmAdd
        is DarajaAiToolAction.CancelTimetableReminder -> Icons.Rounded.AlarmOff
        DarajaAiToolAction.CheckMealAutoBookStatus -> Icons.Rounded.Schedule
        is DarajaAiToolAction.SetMealAutoBookEnabled -> Icons.Rounded.Restaurant
    }

    val borderColor = when (status) {
        DarajaAiToolStatus.SUCCEEDED -> palette.validatedFg.copy(alpha = 0.45f)
        DarajaAiToolStatus.FAILED -> palette.danger.copy(alpha = 0.50f)
        DarajaAiToolStatus.CANCELLED -> palette.border
        else -> palette.green.copy(alpha = 0.35f)
    }

    CompositionLocalProvider(LocalLayoutDirection provides layoutDirectionFor(isRtl)) {
        Surface(
            color = palette.surface.copy(alpha = 0.98f),
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, borderColor),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("ai_tool_card_${action.type}")
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(
                                when (status) {
                                    DarajaAiToolStatus.SUCCEEDED -> palette.validatedBg
                                    DarajaAiToolStatus.FAILED -> palette.dangerSoft
                                    else -> palette.greenSoft
                                }
                            )
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            tint = when (status) {
                                DarajaAiToolStatus.SUCCEEDED -> palette.validatedFg
                                DarajaAiToolStatus.FAILED -> palette.danger
                                else -> palette.green
                            },
                            modifier = Modifier.size(19.dp)
                        )
                    }

                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = action.title(appLang),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = palette.ink
                        )
                        if (action.isLocalOnly) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = palette.green,
                                    modifier = Modifier.size(11.dp)
                                )
                                Text(
                                    text = when (appLang) {
                                        AppLanguage.ARABIC -> "محلي فقط • على الجهاز"
                                        AppLanguage.FRENCH -> "LOCAL UNIQUEMENT • Sur l'appareil"
                                        AppLanguage.ENGLISH -> "LOCAL ONLY • On-device"
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = palette.green
                                )
                            }
                        }
                    }

                    when (status) {
                        DarajaAiToolStatus.SUCCEEDED -> Icon(
                            Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = palette.validatedFg,
                            modifier = Modifier.size(20.dp)
                        )
                        DarajaAiToolStatus.FAILED -> Icon(
                            Icons.Rounded.Cancel,
                            contentDescription = null,
                            tint = palette.danger,
                            modifier = Modifier.size(20.dp)
                        )
                        DarajaAiToolStatus.EXECUTING -> CircularProgressIndicator(
                            color = palette.green,
                            strokeWidth = 2.dp,
                            modifier = Modifier.size(18.dp)
                        )
                        else -> Unit
                    }
                }

                // Preview description before confirmation
                if (status == DarajaAiToolStatus.PENDING_CONFIRMATION || status == DarajaAiToolStatus.EXECUTING) {
                    Text(
                        text = action.previewSummary(appLang),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 13.5.sp,
                            lineHeight = 20.sp,
                            textDirection = textDirectionFor(isRtl),
                            textAlign = TextAlign.Start
                        ),
                        color = palette.muted
                    )
                }

                // Honest real execution result summary
                if (!resultText.isNullOrBlank() &&
                    (status == DarajaAiToolStatus.SUCCEEDED || status == DarajaAiToolStatus.FAILED)
                ) {
                    Surface(
                        color = if (status == DarajaAiToolStatus.SUCCEEDED) palette.surface2 else palette.dangerSoft,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = resultText,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 13.5.sp,
                                lineHeight = 21.sp,
                                textDirection = textDirectionFor(isRtlText(resultText, DarajaAiLanguage.AR)),
                                textAlign = TextAlign.Start
                            ),
                            color = if (status == DarajaAiToolStatus.SUCCEEDED) palette.ink else palette.danger,
                            modifier = Modifier.padding(11.dp)
                        )
                    }
                }

                // Action buttons based on state
                when (status) {
                    DarajaAiToolStatus.PENDING_CONFIRMATION -> {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = onCancel,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, palette.border),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(40.dp)
                                    .testTag("ai_tool_cancel_button")
                            ) {
                                Text(
                                    text = when (appLang) {
                                        AppLanguage.ARABIC -> "إلغاء"
                                        AppLanguage.FRENCH -> "Annuler"
                                        AppLanguage.ENGLISH -> "Cancel"
                                    },
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    color = palette.muted
                                )
                            }
                            Button(
                                onClick = onConfirm,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = palette.green,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier
                                    .weight(1.2f)
                                    .height(40.dp)
                                    .testTag("ai_tool_confirm_button")
                            ) {
                                Text(
                                    text = when (appLang) {
                                        AppLanguage.ARABIC -> "تأكيد"
                                        AppLanguage.FRENCH -> "Confirmer"
                                        AppLanguage.ENGLISH -> "Confirm"
                                    },
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                        }
                    }
                    DarajaAiToolStatus.FAILED -> {
                        OutlinedButton(
                            onClick = onRetry,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, palette.danger.copy(alpha = 0.5f)),
                            modifier = Modifier.height(36.dp)
                        ) {
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = when (appLang) {
                                    AppLanguage.ARABIC -> "إعادة المحاولة"
                                    AppLanguage.FRENCH -> "Réessayer"
                                    AppLanguage.ENGLISH -> "Retry"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = palette.danger
                            )
                        }
                    }
                    DarajaAiToolStatus.CANCELLED -> {
                        Text(
                            text = when (appLang) {
                                AppLanguage.ARABIC -> "تم إلغاء الإجراء — لم يتم تغيير أي شيء."
                                AppLanguage.FRENCH -> "Action annulée — aucune modification effectuée."
                                AppLanguage.ENGLISH -> "Action cancelled — nothing was changed."
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.muted
                        )
                    }
                    else -> Unit
                }
            }
        }
    }
}
