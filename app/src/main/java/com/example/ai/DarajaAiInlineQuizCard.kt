package com.example.ai

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.List
import androidx.compose.material.icons.rounded.AttachFile
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Cancel
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.i18n.AppLanguage
import com.example.ui.theme.LocalDarajaPalette
import kotlin.math.roundToInt

/**
 * Solid-opaque Quick Study Tools dialog triggered by the `+` button inside the composer bar.
 */
@Composable
internal fun DarajaAiComposerToolsDialog(
    appLang: AppLanguage,
    activeDocTitle: String?,
    dueFlashcardsCount: Int,
    onDismiss: () -> Unit,
    onLaunchInlineQuiz: (count: Int, difficulty: QuizDifficulty, mode: QuizPlayMode, label: String) -> Unit,
    onOpenFlashcards: () -> Unit,
    onOpenDocs: () -> Unit,
    onOpenPasteText: () -> Unit,
    onExtractScheduleFromImage: () -> Unit = {}
) {
    val palette = LocalDarajaPalette.current
    var selectedCount by remember { mutableIntStateOf(5) }
    var selectedDifficulty by remember { mutableStateOf(QuizDifficulty.MEDIUM) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            color = palette.surface.copy(alpha = 1f),
            shape = RoundedCornerShape(26.dp),
            border = BorderStroke(1.dp, palette.border),
            shadowElevation = 12.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .widthIn(max = 460.dp)
                .heightIn(max = 660.dp)
                .testTag("ai_composer_tools_dialog")
        ) {
            Column(
                modifier = Modifier
                    .verticalScroll(rememberScrollState())
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when (appLang) {
                                AppLanguage.ARABIC -> "أدوات الدراسة السريعة"
                                AppLanguage.FRENCH -> "Outils d'étude rapides"
                                AppLanguage.ENGLISH -> "Quick Study Tools"
                            },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = palette.ink
                        )
                        if (!activeDocTitle.isNullOrBlank()) {
                            Text(
                                text = activeDocTitle,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.green,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = null, tint = palette.muted)
                    }
                }

                // Compact count + difficulty selectors for inline quiz generation
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf(5, 10, 15).forEach { count ->
                        val active = selectedCount == count
                        Surface(
                            color = if (active) palette.green else palette.surface2,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (active) palette.green else palette.border),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { selectedCount = count }
                        ) {
                            Text(
                                text = "$count Q",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = if (active) Color.White else palette.ink,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    QuizDifficulty.entries.forEach { diff ->
                        val active = selectedDifficulty == diff
                        Surface(
                            color = if (active) palette.greenSoft else palette.surface2,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (active) palette.green else palette.border),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { selectedDifficulty = diff }
                        ) {
                            Text(
                                text = diff.label(appLang),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (active) palette.green else palette.ink,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        }
                    }
                }

                // 4 Primary Quiz Actions
                ToolOptionRow(
                    icon = Icons.Rounded.Quiz,
                    title = when (appLang) {
                        AppLanguage.ARABIC -> "إنشاء كويز"
                        AppLanguage.FRENCH -> "Générer un Quiz"
                        AppLanguage.ENGLISH -> "Generate Quiz"
                    },
                    subtitle = when (appLang) {
                        AppLanguage.ARABIC -> "$selectedCount أسئلة • ${selectedDifficulty.label(appLang)} • تأكيد الإجابة"
                        AppLanguage.FRENCH -> "$selectedCount questions • ${selectedDifficulty.label(appLang)} • Validation"
                        AppLanguage.ENGLISH -> "$selectedCount questions • ${selectedDifficulty.label(appLang)} • Confirm mode"
                    },
                    highlight = true,
                    onClick = {
                        onLaunchInlineQuiz(selectedCount, selectedDifficulty, QuizPlayMode.QUIZ, "Quiz")
                    },
                    testTag = "ai_tool_generate_quiz"
                )

                ToolOptionRow(
                    icon = Icons.AutoMirrored.Rounded.List,
                    title = when (appLang) {
                        AppLanguage.ARABIC -> "إنشاء QCM"
                        AppLanguage.FRENCH -> "Générer un QCM"
                        AppLanguage.ENGLISH -> "Generate QCM"
                    },
                    subtitle = when (appLang) {
                        AppLanguage.ARABIC -> "اختيار من متعدد بأسلوب الامتحان الجامعي"
                        AppLanguage.FRENCH -> "Questions à choix multiples style examen"
                        AppLanguage.ENGLISH -> "University exam-style multiple choice"
                    },
                    onClick = {
                        onLaunchInlineQuiz(selectedCount, selectedDifficulty, QuizPlayMode.QUIZ, "QCM")
                    },
                    testTag = "ai_tool_generate_qcm"
                )

                ToolOptionRow(
                    icon = Icons.Rounded.AutoAwesome,
                    title = when (appLang) {
                        AppLanguage.ARABIC -> "اختبرني"
                        AppLanguage.FRENCH -> "Teste-moi"
                        AppLanguage.ENGLISH -> "Test Me"
                    },
                    subtitle = when (appLang) {
                        AppLanguage.ARABIC -> "تحدٍ سريع لقياس فهمك فوراً"
                        AppLanguage.FRENCH -> "Défi rapide pour évaluer votre niveau"
                        AppLanguage.ENGLISH -> "Quick challenge to check understanding"
                    },
                    onClick = {
                        onLaunchInlineQuiz(selectedCount, QuizDifficulty.MEDIUM, QuizPlayMode.QUIZ, "Test")
                    },
                    testTag = "ai_tool_test_me"
                )

                ToolOptionRow(
                    icon = Icons.Rounded.PlayArrow,
                    title = when (appLang) {
                        AppLanguage.ARABIC -> "وضع التدريب"
                        AppLanguage.FRENCH -> "Mode entraînement"
                        AppLanguage.ENGLISH -> "Practice Mode"
                    },
                    subtitle = when (appLang) {
                        AppLanguage.ARABIC -> "تصحيح وشرح فوري بمجرد اختيار الإجابة"
                        AppLanguage.FRENCH -> "Correction et explication instantanées"
                        AppLanguage.ENGLISH -> "Instant feedback & explanation on tap"
                    },
                    onClick = {
                        onLaunchInlineQuiz(selectedCount, selectedDifficulty, QuizPlayMode.PRACTICE, "Practice")
                    },
                    testTag = "ai_tool_practice_mode"
                )

                HorizontalDivider(color = palette.border)

                // Study Docs & Flashcards shortcuts
                ToolOptionRow(
                    icon = Icons.Rounded.Style,
                    title = when (appLang) {
                        AppLanguage.ARABIC -> "بطاقات المراجعة (SM-2)"
                        AppLanguage.FRENCH -> "Cartes SM-2"
                        AppLanguage.ENGLISH -> "SM-2 Flashcards"
                    },
                    subtitle = if (dueFlashcardsCount > 0) {
                        when (appLang) {
                            AppLanguage.ARABIC -> "$dueFlashcardsCount بطاقة جاهزة للمراجعة"
                            AppLanguage.FRENCH -> "$dueFlashcardsCount carte(s) à réviser"
                            AppLanguage.ENGLISH -> "$dueFlashcardsCount card(s) due for review"
                        }
                    } else {
                        when (appLang) {
                            AppLanguage.ARABIC -> "أنشئ وراجع البطاقات بسهولة"
                            AppLanguage.FRENCH -> "Créer et réviser vos cartes"
                            AppLanguage.ENGLISH -> "Create and review flashcards"
                        }
                    },
                    onClick = onOpenFlashcards,
                    testTag = "ai_tool_flashcards"
                )

                ToolOptionRow(
                    icon = Icons.Rounded.CalendarMonth,
                    title = when (appLang) {
                        AppLanguage.ARABIC -> "استخراج جدول من صورة"
                        AppLanguage.FRENCH -> "Extraire emploi du temps"
                        AppLanguage.ENGLISH -> "Extract Schedule from Image"
                    },
                    subtitle = when (appLang) {
                        AppLanguage.ARABIC -> "حوّل صورة التوقيت لجدول قابل للتعديل والتذكير"
                        AppLanguage.FRENCH -> "Convertir une photo en planning avec rappels"
                        AppLanguage.ENGLISH -> "Turn a timetable photo into editable sessions"
                    },
                    onClick = onExtractScheduleFromImage,
                    testTag = "ai_tool_extract_schedule"
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onOpenDocs,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, palette.border),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.AttachFile, contentDescription = null, tint = palette.green, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = when (appLang) {
                                AppLanguage.ARABIC -> "PDF / صورة"
                                AppLanguage.FRENCH -> "PDF / Image"
                                AppLanguage.ENGLISH -> "PDF / Image"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.ink,
                            maxLines = 1
                        )
                    }
                    OutlinedButton(
                        onClick = onOpenPasteText,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, palette.border),
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Rounded.Description, contentDescription = null, tint = palette.green, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = when (appLang) {
                                AppLanguage.ARABIC -> "لصق نص"
                                AppLanguage.FRENCH -> "Coller texte"
                                AppLanguage.ENGLISH -> "Paste text"
                            },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = palette.ink,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ToolOptionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    highlight: Boolean = false,
    testTag: String
) {
    val palette = LocalDarajaPalette.current
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(if (highlight) palette.greenSoft else palette.surface2)
            .border(
                BorderStroke(1.dp, if (highlight) palette.green.copy(alpha = 0.35f) else palette.border),
                RoundedCornerShape(14.dp)
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .testTag(testTag)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(if (highlight) palette.green else palette.greenSoft)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (highlight) Color.White else palette.green,
                modifier = Modifier.size(19.dp)
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                color = palette.ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = palette.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Interactive native Jetpack Compose quiz/QCM card rendered inline inside the chat thread.
 * Supports Question-by-Question and All-Questions views, Practice instant feedback vs Quiz
 * confirm mode, clickable PDF page citations, final results summary, and Retry Wrong Questions.
 */
@Composable
internal fun DarajaAiInlineQuizCard(
    session: DarajaQuizSession,
    initialMode: QuizPlayMode,
    difficulty: QuizDifficulty,
    appLang: AppLanguage,
    fallbackLanguage: DarajaAiLanguage,
    onScoreRecorded: (updatedSession: DarajaQuizSession) -> Unit,
    onCitationClick: (pageNumber: Int, sourceName: String?) -> Unit
) {
    val palette = LocalDarajaPalette.current
    val bodyInk = if (palette.isDark) Color(0xFFF1F7F4) else Color(0xFF0E1F17)
    val codeBg = if (palette.isDark) Color(0xFF1A3A2E) else Color(0xFFE2EFE9)
    val codeFg = if (palette.isDark) Color(0xFF6EE7B7) else Color(0xFF0A4A31)
    val mathFg = if (palette.isDark) Color(0xFF99F6E4) else Color(0xFF0B5D41)
    val citationBg = if (palette.isDark) Color(0xFF0D4633) else Color(0xFFD5F3E6)
    val citationFg = if (palette.isDark) Color(0xFF6EE7B7) else Color(0xFF065F46)

    // Active question subset (all questions initially, or missed-only on "Retry Wrong Questions")
    var activeQuestionIds by remember(session.id) {
        mutableStateOf(session.questions.map { it.id })
    }
    val activeQuestions = remember(session.questions, activeQuestionIds) {
        val byId = session.questions.associateBy { it.id }
        activeQuestionIds.mapNotNull { byId[it] }
    }

    var isAllQuestionsView by remember(session.id) { mutableStateOf(false) }
    var currentIndex by remember(session.id) { mutableIntStateOf(0) }
    var showResults by remember(session.id) { mutableStateOf(false) }

    // Per-question draft selection & confirmed state
    val pendingChoices = remember(session.id) { mutableStateMapOf<String, Int>() }
    val confirmedChoices = remember(session.id) { mutableStateMapOf<String, Int>() }

    fun finishRound() {
        showResults = true
        if (activeQuestions.size == session.questions.size) {
            val score = activeQuestions.count { q -> confirmedChoices[q.id] == q.correctIndex }
            val updated = session.copy(
                bestScore = maxOf(session.bestScore, score),
                lastScore = score,
                attemptCount = session.attemptCount + 1
            )
            onScoreRecorded(updated)
        }
    }

    fun restartWith(questionIds: List<String>) {
        activeQuestionIds = questionIds
        currentIndex = 0
        showResults = false
        pendingChoices.clear()
        confirmedChoices.clear()
    }

    Surface(
        color = palette.surface.copy(alpha = 0.96f),
        shape = RoundedCornerShape(22.dp),
        border = BorderStroke(1.dp, palette.green.copy(alpha = 0.30f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ai_inline_quiz_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Card Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(palette.greenSoft)
                ) {
                    Icon(Icons.Rounded.Quiz, contentDescription = null, tint = palette.green, modifier = Modifier.size(20.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = session.title,
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = palette.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        QuizBadgePill(text = difficulty.label(appLang), fg = palette.green, bg = palette.greenSoft)
                        QuizBadgePill(text = "${activeQuestions.size} Q", fg = palette.ink, bg = palette.surface2)
                        QuizBadgePill(text = initialMode.label(appLang), fg = palette.muted, bg = palette.surface2)
                        if (session.attemptCount > 0) {
                            QuizBadgePill(
                                text = "★ ${session.bestScore}/${session.questions.size}",
                                fg = palette.validatedFg,
                                bg = palette.validatedBg
                            )
                        }
                    }
                }
            }

            // View Mode Toggle: Question by Question vs All Questions
            if (!showResults && activeQuestions.size > 1) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.surface2)
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val stepSelected = !isAllQuestionsView
                    Surface(
                        color = if (stepSelected) palette.green else Color.Transparent,
                        shape = RoundedCornerShape(9.dp),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(9.dp))
                            .clickable { isAllQuestionsView = false }
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(vertical = 7.dp)
                        ) {
                            Icon(
                                Icons.Rounded.ViewAgenda,
                                contentDescription = null,
                                tint = if (stepSelected) Color.White else palette.muted,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = when (appLang) {
                                    AppLanguage.ARABIC -> "سؤال بسؤال"
                                    AppLanguage.FRENCH -> "Question par question"
                                    AppLanguage.ENGLISH -> "Question by Question"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (stepSelected) Color.White else palette.muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Surface(
                        color = if (isAllQuestionsView) palette.green else Color.Transparent,
                        shape = RoundedCornerShape(9.dp),
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(9.dp))
                            .clickable { isAllQuestionsView = true }
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(vertical = 7.dp)
                        ) {
                            Icon(
                                Icons.AutoMirrored.Rounded.List,
                                contentDescription = null,
                                tint = if (isAllQuestionsView) Color.White else palette.muted,
                                modifier = Modifier.size(14.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = when (appLang) {
                                    AppLanguage.ARABIC -> "كل الأسئلة"
                                    AppLanguage.FRENCH -> "Toutes"
                                    AppLanguage.ENGLISH -> "All Questions"
                                },
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = if (isAllQuestionsView) Color.White else palette.muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            if (showResults) {
                val correctCount = activeQuestions.count { q -> confirmedChoices[q.id] == q.correctIndex }
                val totalCount = activeQuestions.size.coerceAtLeast(1)
                val pct = ((correctCount * 100f) / totalCount).roundToInt()
                val wrongQuestions = activeQuestions.filter { q -> confirmedChoices[q.id] != q.correctIndex }
                val scoreColor = when {
                    pct >= 75 -> palette.validatedFg
                    pct >= 50 -> palette.pendingFg
                    else -> palette.danger
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(palette.surface2)
                        .padding(14.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = null,
                        tint = scoreColor,
                        modifier = Modifier.size(34.dp)
                    )
                    Text(
                        text = "$correctCount / $totalCount  ($pct%)",
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
                        color = scoreColor
                    )
                    Text(
                        text = when {
                            pct >= 80 -> when (appLang) {
                                AppLanguage.ARABIC -> "ممتاز! فهمك رائع لهذا الموضوع."
                                AppLanguage.FRENCH -> "Excellent ! Vous maîtrisez bien ce sujet."
                                AppLanguage.ENGLISH -> "Excellent work! Strong mastery of this topic."
                            }
                            pct >= 50 -> when (appLang) {
                                AppLanguage.ARABIC -> "أداء جيد! راجع الأخطاء لتصل للعلامة الكاملة."
                                AppLanguage.FRENCH -> "Bon travail ! Révisez vos erreurs pour progresser."
                                AppLanguage.ENGLISH -> "Good progress! Review missed questions to sharpen up."
                            }
                            else -> when (appLang) {
                                AppLanguage.ARABIC -> "بداية مفيدة — أعد الأسئلة الخاطئة بعد قراءة الشرح."
                                AppLanguage.FRENCH -> "Bon début — réessayez les erreurs après lecture."
                                AppLanguage.ENGLISH -> "Good start — retry the missed questions after reviewing."
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.muted,
                        textAlign = TextAlign.Center
                    )

                    if (wrongQuestions.isNotEmpty()) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = when (appLang) {
                                    AppLanguage.ARABIC -> "أسئلة للمراجعة (${wrongQuestions.size}):"
                                    AppLanguage.FRENCH -> "À revoir (${wrongQuestions.size}) :"
                                    AppLanguage.ENGLISH -> "To review (${wrongQuestions.size}):"
                                },
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.ink
                            )
                            wrongQuestions.forEach { wq ->
                                val correctOpt = wq.options.getOrNull(wq.correctIndex).orEmpty()
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(palette.dangerSoft.copy(alpha = 0.65f))
                                        .padding(10.dp),
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = wq.question,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = palette.ink,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "✓ $correctOpt",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.validatedFg
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (wrongQuestions.isNotEmpty()) {
                            Button(
                                onClick = { restartWith(wrongQuestions.map { it.id }) },
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = palette.green, contentColor = Color.White),
                                modifier = Modifier.weight(1f).testTag("ai_quiz_retry_wrong_button")
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = when (appLang) {
                                        AppLanguage.ARABIC -> "إعادة الأخطاء"
                                        AppLanguage.FRENCH -> "Refaire erreurs"
                                        AppLanguage.ENGLISH -> "Retry Wrong"
                                    },
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                    maxLines = 1
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = { restartWith(session.questions.map { it.id }) },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, palette.border),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = when (appLang) {
                                    AppLanguage.ARABIC -> "إعادة الكل"
                                    AppLanguage.FRENCH -> "Tout refaire"
                                    AppLanguage.ENGLISH -> "Retake All"
                                },
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = palette.ink,
                                maxLines = 1
                            )
                        }
                    }
                }
            } else if (!isAllQuestionsView) {
                // Step-by-Step Mode
                val safeIdx = currentIndex.coerceIn(0, (activeQuestions.size - 1).coerceAtLeast(0))
                val question = activeQuestions.getOrNull(safeIdx)
                val progress = if (activeQuestions.isNotEmpty()) {
                    (confirmedChoices.count { it.key in activeQuestionIds }.toFloat() / activeQuestions.size.toFloat())
                } else 0f

                LinearProgressIndicator(
                    progress = { progress },
                    color = palette.green,
                    trackColor = palette.greenSoft,
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(99.dp))
                )

                Text(
                    text = when (appLang) {
                        AppLanguage.ARABIC -> "السؤال ${safeIdx + 1} من ${activeQuestions.size}"
                        AppLanguage.FRENCH -> "Question ${safeIdx + 1} / ${activeQuestions.size}"
                        AppLanguage.ENGLISH -> "Question ${safeIdx + 1} of ${activeQuestions.size}"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = palette.muted
                )

                if (question != null) {
                    InlineQuizQuestionBlock(
                        question = question,
                        selectedChoice = pendingChoices[question.id],
                        confirmedChoice = confirmedChoices[question.id],
                        instantMode = initialMode == QuizPlayMode.PRACTICE,
                        sourceDocTitle = session.sourceDocTitle,
                        appLang = appLang,
                        fallbackLanguage = fallbackLanguage,
                        bodyInk = bodyInk,
                        codeBg = codeBg,
                        codeFg = codeFg,
                        mathFg = mathFg,
                        citationBg = citationBg,
                        citationFg = citationFg,
                        onSelectOption = { optIdx ->
                            if (confirmedChoices.containsKey(question.id)) return@InlineQuizQuestionBlock
                            if (initialMode == QuizPlayMode.PRACTICE) {
                                pendingChoices[question.id] = optIdx
                                confirmedChoices[question.id] = optIdx
                            } else {
                                pendingChoices[question.id] = optIdx
                            }
                        },
                        onConfirm = {
                            val chosen = pendingChoices[question.id] ?: return@InlineQuizQuestionBlock
                            confirmedChoices[question.id] = chosen
                        },
                        onCitationClick = onCitationClick
                    )
                }

                // Prev / Next / Finish navigation
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { if (safeIdx > 0) currentIndex = safeIdx - 1 },
                        enabled = safeIdx > 0,
                        shape = RoundedCornerShape(11.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        border = BorderStroke(1.dp, palette.border)
                    ) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = when (appLang) {
                                AppLanguage.ARABIC -> "السابق"
                                AppLanguage.FRENCH -> "Préc."
                                AppLanguage.ENGLISH -> "Prev"
                            },
                            style = MaterialTheme.typography.labelMedium
                        )
                    }

                    val isLast = safeIdx >= activeQuestions.lastIndex
                    val allDone = activeQuestions.all { confirmedChoices.containsKey(it.id) }
                    Button(
                        onClick = {
                            if (isLast) finishRound() else currentIndex = safeIdx + 1
                        },
                        enabled = !isLast || allDone || confirmedChoices.containsKey(question?.id),
                        shape = RoundedCornerShape(11.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = palette.green, contentColor = Color.White)
                    ) {
                        Text(
                            text = if (isLast) {
                                when (appLang) {
                                    AppLanguage.ARABIC -> "عرض النتيجة"
                                    AppLanguage.FRENCH -> "Voir le score"
                                    AppLanguage.ENGLISH -> "See Score"
                                }
                            } else {
                                when (appLang) {
                                    AppLanguage.ARABIC -> "التالي"
                                    AppLanguage.FRENCH -> "Suiv."
                                    AppLanguage.ENGLISH -> "Next"
                                }
                            },
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                        )
                        if (!isLast) {
                            Spacer(Modifier.width(4.dp))
                            Icon(Icons.AutoMirrored.Rounded.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            } else {
                // All Questions Mode
                activeQuestions.forEachIndexed { idx, q ->
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "${idx + 1}.",
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = palette.green
                        )
                        InlineQuizQuestionBlock(
                            question = q,
                            selectedChoice = pendingChoices[q.id],
                            confirmedChoice = confirmedChoices[q.id],
                            instantMode = initialMode == QuizPlayMode.PRACTICE,
                            sourceDocTitle = session.sourceDocTitle,
                            appLang = appLang,
                            fallbackLanguage = fallbackLanguage,
                            bodyInk = bodyInk,
                            codeBg = codeBg,
                            codeFg = codeFg,
                            mathFg = mathFg,
                            citationBg = citationBg,
                            citationFg = citationFg,
                            onSelectOption = { optIdx ->
                                if (confirmedChoices.containsKey(q.id)) return@InlineQuizQuestionBlock
                                pendingChoices[q.id] = optIdx
                                if (initialMode == QuizPlayMode.PRACTICE) {
                                    confirmedChoices[q.id] = optIdx
                                }
                            },
                            onConfirm = {
                                val chosen = pendingChoices[q.id] ?: return@InlineQuizQuestionBlock
                                confirmedChoices[q.id] = chosen
                            },
                            onCitationClick = onCitationClick
                        )
                        if (idx < activeQuestions.lastIndex) {
                            HorizontalDivider(color = palette.border.copy(alpha = 0.6f))
                        }
                    }
                }

                val answeredAll = activeQuestions.isNotEmpty() && activeQuestions.all { confirmedChoices.containsKey(it.id) }
                Button(
                    onClick = { finishRound() },
                    enabled = answeredAll,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.green, contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = when (appLang) {
                            AppLanguage.ARABIC -> "عرض النتيجة النهائية"
                            AppLanguage.FRENCH -> "Afficher le résultat final"
                            AppLanguage.ENGLISH -> "View Final Score"
                        },
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun InlineQuizQuestionBlock(
    question: DarajaQuizQuestion,
    selectedChoice: Int?,
    confirmedChoice: Int?,
    instantMode: Boolean,
    sourceDocTitle: String?,
    appLang: AppLanguage,
    fallbackLanguage: DarajaAiLanguage,
    bodyInk: Color,
    codeBg: Color,
    codeFg: Color,
    mathFg: Color,
    citationBg: Color,
    citationFg: Color,
    onSelectOption: (Int) -> Unit,
    onConfirm: () -> Unit,
    onCitationClick: (pageNumber: Int, sourceName: String?) -> Unit
) {
    val palette = LocalDarajaPalette.current
    val qIsRtl = remember(question.question, fallbackLanguage) { isRtlText(question.question, fallbackLanguage) }
    val letters = listOf("A", "B", "C", "D")
    val isLocked = confirmedChoice != null

    CompositionLocalProvider(LocalLayoutDirection provides layoutDirectionFor(qIsRtl)) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            val formattedQ = remember(question.question, codeBg, codeFg, mathFg) {
                formatAiInlineMarkdown(
                    raw = question.question,
                    codeBg = codeBg,
                    codeFg = codeFg,
                    mathFg = mathFg,
                    citationBg = citationBg,
                    citationFg = citationFg
                )
            }
            Text(
                text = formattedQ,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 15.sp,
                    lineHeight = 23.sp,
                    fontWeight = FontWeight.Bold,
                    textDirection = textDirectionFor(qIsRtl),
                    textAlign = TextAlign.Start
                ),
                color = bodyInk
            )

            question.options.forEachIndexed { idx, opt ->
                val isSelected = selectedChoice == idx
                val isCorrectOpt = idx == question.correctIndex
                val bg = when {
                    isLocked && isCorrectOpt -> palette.validatedBg
                    isLocked && isSelected && !isCorrectOpt -> palette.dangerSoft
                    !isLocked && isSelected -> palette.greenSoft
                    else -> palette.surface2
                }
                val border = when {
                    isLocked && isCorrectOpt -> palette.validatedFg
                    isLocked && isSelected && !isCorrectOpt -> palette.danger
                    !isLocked && isSelected -> palette.green
                    else -> palette.border
                }
                val optRtl = isRtlText(opt, fallbackLanguage)
                val formattedOpt = remember(opt, codeBg, codeFg, mathFg) {
                    formatAiInlineMarkdown(
                        raw = opt,
                        codeBg = codeBg,
                        codeFg = codeFg,
                        mathFg = mathFg,
                        citationBg = citationBg,
                        citationFg = citationFg
                    )
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(bg)
                        .border(BorderStroke(if (isSelected || (isLocked && isCorrectOpt)) 1.5.dp else 1.dp, border), RoundedCornerShape(12.dp))
                        .clickable(enabled = !isLocked) { onSelectOption(idx) }
                        .padding(horizontal = 11.dp, vertical = 10.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .size(26.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    isLocked && isCorrectOpt -> palette.validatedFg
                                    isLocked && isSelected && !isCorrectOpt -> palette.danger
                                    isSelected -> palette.green
                                    else -> palette.surface
                                }
                            )
                    ) {
                        Text(
                            text = letters.getOrElse(idx) { "${idx + 1}" },
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                            color = if (isSelected || (isLocked && isCorrectOpt)) Color.White else palette.muted
                        )
                    }
                    Text(
                        text = formattedOpt,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                            fontWeight = if (isSelected || (isLocked && isCorrectOpt)) FontWeight.SemiBold else FontWeight.Normal,
                            textDirection = textDirectionFor(optRtl),
                            textAlign = TextAlign.Start
                        ),
                        color = bodyInk,
                        modifier = Modifier.weight(1f)
                    )
                    if (isLocked && isCorrectOpt) {
                        Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = palette.validatedFg, modifier = Modifier.size(18.dp))
                    } else if (isLocked && isSelected && !isCorrectOpt) {
                        Icon(Icons.Rounded.Cancel, contentDescription = null, tint = palette.danger, modifier = Modifier.size(18.dp))
                    }
                }
            }

            if (!instantMode && !isLocked && selectedChoice != null) {
                Button(
                    onClick = onConfirm,
                    shape = RoundedCornerShape(11.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = palette.green, contentColor = Color.White),
                    modifier = Modifier.fillMaxWidth().height(40.dp)
                ) {
                    Text(
                        text = when (appLang) {
                            AppLanguage.ARABIC -> "تأكيد الإجابة"
                            AppLanguage.FRENCH -> "Valider la réponse"
                            AppLanguage.ENGLISH -> "Confirm Answer"
                        },
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }

            AnimatedVisibility(visible = isLocked && (question.explanation.isNotBlank() || question.pageNumber != null), enter = fadeIn(), exit = fadeOut()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(palette.greenSoft.copy(alpha = 0.65f))
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (question.explanation.isNotBlank()) {
                        val expRtl = isRtlText(question.explanation, fallbackLanguage)
                        val formattedExp = remember(question.explanation, codeBg, codeFg, mathFg) {
                            formatAiInlineMarkdown(
                                raw = question.explanation,
                                codeBg = codeBg,
                                codeFg = codeFg,
                                mathFg = mathFg,
                                citationBg = citationBg,
                                citationFg = citationFg
                            )
                        }
                        Text(
                            text = formattedExp,
                            style = MaterialTheme.typography.bodySmall.copy(
                                fontSize = 13.5.sp,
                                lineHeight = 20.sp,
                                textDirection = textDirectionFor(expRtl),
                                textAlign = TextAlign.Start
                            ),
                            color = bodyInk
                        )
                    }
                    question.pageNumber?.let { page ->
                        val citLabel = if (appLang == AppLanguage.ARABIC) "ص. $page" else "p. $page"
                        Surface(
                            color = citationBg,
                            shape = RoundedCornerShape(99.dp),
                            modifier = Modifier
                                .clip(RoundedCornerShape(99.dp))
                                .clickable { onCitationClick(page, sourceDocTitle) }
                        ) {
                            Text(
                                text = citLabel,
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = citationFg,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuizBadgePill(
    text: String,
    fg: Color,
    bg: Color
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(99.dp))
            .background(bg)
            .padding(horizontal = 7.dp, vertical = 2.dp)
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
            color = fg,
            maxLines = 1
        )
    }
}
