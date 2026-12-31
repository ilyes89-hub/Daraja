package com.example.ai

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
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
import com.example.ui.components.darajaTactile
import com.example.ui.theme.LocalDarajaPalette
import kotlinx.coroutines.launch

@Composable
internal fun DarajaAiQuizDialog(
    activeDoc: DarajaAiDocument?,
    academicContext: String,
    preferences: DarajaAiPreferences,
    byokApiKey: String?,
    savedQuizzes: List<DarajaQuizSession>,
    appLang: AppLanguage,
    onQuizzesChanged: (List<DarajaQuizSession>) -> Unit,
    onOpenCitation: (pageNumber: Int, sourceName: String?) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val palette = LocalDarajaPalette.current
    val scope = rememberCoroutineScope()

    var topicInput by remember(activeDoc?.id) {
        mutableStateOf(activeDoc?.title.orEmpty())
    }
    var selectedCount by remember { mutableIntStateOf(6) }
    var isGenerating by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    // Active quiz session state
    var activeSession by remember { mutableStateOf<DarajaQuizSession?>(null) }
    var activeQuestions by remember { mutableStateOf<List<DarajaQuizQuestion>>(emptyList()) }
    var questionIndex by remember { mutableIntStateOf(0) }
    var selectedOption by remember { mutableStateOf<Int?>(null) }
    var score by remember { mutableIntStateOf(0) }
    var finished by remember { mutableStateOf(false) }
    val wrongQuestions = remember { mutableStateListOf<DarajaQuizQuestion>() }

    fun startSession(session: DarajaQuizSession, subset: List<DarajaQuizQuestion> = session.questions) {
        activeSession = session
        activeQuestions = subset
        questionIndex = 0
        selectedOption = null
        score = 0
        finished = false
        wrongQuestions.clear()
        errorMsg = null
    }

    fun generateQuiz() {
        val cleanTopic = topicInput.trim().ifBlank { activeDoc?.title.orEmpty() }
        if (activeDoc == null && cleanTopic.isBlank()) {
            errorMsg = when (appLang) {
                AppLanguage.ARABIC -> "أدخل موضوع الكويز أو أرفق مستند PDF أولاً."
                AppLanguage.FRENCH -> "Entrez un sujet ou joignez un PDF d'abord."
                AppLanguage.ENGLISH -> "Enter a topic or attach a PDF first."
            }
            return
        }
        isGenerating = true
        errorMsg = null
        scope.launch {
            try {
                val prompt = buildQuizGenerationPrompt(
                    topic = cleanTopic.ifBlank { "General Study" },
                    questionCount = selectedCount,
                    doc = activeDoc,
                    language = preferences.language
                )
                val docBlock = if (activeDoc != null && !activeDoc.isScannedOrUnreadable) {
                    val chunks = DarajaAiRag.retrieveRelevantChunks(activeDoc, "quiz summary overview $cleanTopic")
                    if (chunks.isNotEmpty()) {
                        DarajaAiRag.buildGroundedDocumentBlock(activeDoc, chunks, preferences.language)
                    } else ""
                } else ""

                val result = DarajaAiTransport.collectCompletion(
                    context = context,
                    messages = listOf(DarajaAiMessage(role = DarajaAiRole.USER, content = prompt)),
                    academicContext = academicContext,
                    preferences = preferences,
                    byokApiKey = byokApiKey,
                    maxTokens = DarajaAiTransport.DEFAULT_MAX_TOKENS,
                    documentContext = docBlock
                )
                result.fold(
                    onSuccess = { raw ->
                        val parsed = parseQuizQuestionsFromAi(raw, activeDoc?.pageCount)
                        if (parsed.isEmpty()) {
                            errorMsg = when (appLang) {
                                AppLanguage.ARABIC -> "لم أتمكن من قراءة صيغة أسئلة الكويز من الرد. اضغط إعادة المحاولة."
                                AppLanguage.FRENCH -> "Format de quiz invalide reçu. Veuillez réessayer."
                                AppLanguage.ENGLISH -> "Could not parse valid quiz JSON from the response. Please retry."
                            }
                        } else {
                            val title = (activeDoc?.title ?: cleanTopic).take(60)
                            val session = DarajaQuizSession(
                                title = title,
                                sourceDocId = activeDoc?.id,
                                sourceDocTitle = activeDoc?.title,
                                questions = parsed
                            )
                            val nextData = DarajaAiStudyStore.upsertQuiz(context, session)
                            onQuizzesChanged(nextData.quizzes)
                            startSession(session)
                        }
                    },
                    onFailure = { ex ->
                        errorMsg = (ex as? DarajaAiTransportException)?.aiError?.localizedMessage(appLang)
                            ?: DarajaAiError.ServerError().localizedMessage(appLang)
                    }
                )
            } finally {
                isGenerating = false
            }
        }
    }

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
                .padding(horizontal = 18.dp)
                .widthIn(max = 520.dp)
                .testTag("ai_quiz_dialog")
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .heightIn(max = 640.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(palette.greenSoft)
                        ) {
                            Icon(Icons.Rounded.Quiz, contentDescription = null, tint = palette.green, modifier = Modifier.size(19.dp))
                        }
                        Text(
                            text = when (appLang) {
                                AppLanguage.ARABIC -> "كويز تفاعلي (QCM)"
                                AppLanguage.FRENCH -> "Quiz interactif (QCM)"
                                AppLanguage.ENGLISH -> "Interactive Quiz (MCQ)"
                            },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = palette.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = null, tint = palette.muted)
                    }
                }

                val session = activeSession
                when {
                    session == null -> {
                        // Generator + Saved Quizzes View
                        OutlinedTextField(
                            value = topicInput,
                            onValueChange = { topicInput = it.take(100) },
                            singleLine = true,
                            placeholder = {
                                Text(
                                    text = if (activeDoc != null) {
                                        activeDoc.title
                                    } else when (appLang) {
                                        AppLanguage.ARABIC -> "موضوع الكويز (مثال: المتتاليات أو الخوارزميات)"
                                        AppLanguage.FRENCH -> "Sujet du quiz (ex : Suites, Algorithmes)"
                                        AppLanguage.ENGLISH -> "Quiz topic (e.g., Limits, Algorithms)"
                                    },
                                    color = palette.muted
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = palette.green,
                                unfocusedBorderColor = palette.border,
                                focusedContainerColor = palette.surface2,
                                unfocusedContainerColor = palette.surface2,
                                focusedTextColor = palette.ink,
                                unfocusedTextColor = palette.ink
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            listOf(5, 6, 8).forEach { count ->
                                val selected = selectedCount == count
                                Surface(
                                    color = if (selected) palette.greenSoft else palette.surface2,
                                    shape = RoundedCornerShape(99.dp),
                                    border = BorderStroke(1.dp, if (selected) palette.green else palette.border),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(99.dp))
                                        .clickable { selectedCount = count }
                                ) {
                                    Text(
                                        text = when (appLang) {
                                            AppLanguage.ARABIC -> "$count أسئلة"
                                            AppLanguage.FRENCH -> "$count questions"
                                            AppLanguage.ENGLISH -> "$count Qs"
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (selected) palette.green else palette.ink,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }

                        if (errorMsg != null) {
                            Surface(
                                color = palette.dangerSoft,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = palette.danger, modifier = Modifier.size(18.dp))
                                    Text(
                                        text = errorMsg.orEmpty(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.danger,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = { generateQuiz() },
                            enabled = !isGenerating,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = palette.green, contentColor = Color.White),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                        ) {
                            if (isGenerating) {
                                CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = when (appLang) {
                                        AppLanguage.ARABIC -> "جاري توليد الأسئلة..."
                                        AppLanguage.FRENCH -> "Génération en cours..."
                                        AppLanguage.ENGLISH -> "Generating quiz..."
                                    },
                                    fontWeight = FontWeight.Bold
                                )
                            } else {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = when (appLang) {
                                        AppLanguage.ARABIC -> "إنشاء كويز جديد"
                                        AppLanguage.FRENCH -> "Générer un quiz"
                                        AppLanguage.ENGLISH -> "Generate Quiz"
                                    },
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        if (savedQuizzes.isNotEmpty()) {
                            HorizontalDivider(color = palette.border)
                            Text(
                                text = when (appLang) {
                                    AppLanguage.ARABIC -> "الاختبارات المحفوظة (تعمل بدون إنترنت)"
                                    AppLanguage.FRENCH -> "Quiz enregistrés (hors ligne)"
                                    AppLanguage.ENGLISH -> "Saved Quizzes (offline)"
                                },
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = palette.muted
                            )
                            savedQuizzes.forEach { q ->
                                Surface(
                                    color = palette.surface2,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, palette.border),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { startSession(q) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = palette.green, modifier = Modifier.size(20.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = q.title,
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                                color = palette.ink,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${q.questions.size} Q" + if (q.attemptCount > 0) " • Best ${q.bestScore}/${q.questions.size}" else "",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = palette.muted
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                val nextData = DarajaAiStudyStore.deleteQuiz(context, q.id)
                                                onQuizzesChanged(nextData.quizzes)
                                            },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = palette.danger, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    finished -> {
                        // Summary Screen
                        val total = activeQuestions.size.coerceAtLeast(1)
                        val pct = (score * 100) / total
                        Surface(
                            color = palette.greenSoft,
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "$score / $total ($pct%)",
                                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = palette.green
                                )
                                Text(
                                    text = when {
                                        pct >= 80 -> when (appLang) {
                                            AppLanguage.ARABIC -> "ممتاز! إتقان رائع للدرس."
                                            AppLanguage.FRENCH -> "Excellent travail !"
                                            AppLanguage.ENGLISH -> "Excellent mastery!"
                                        }
                                        pct >= 50 -> when (appLang) {
                                            AppLanguage.ARABIC -> "جيد جداً، راجع الأسئلة الخاطئة لتثبيت المعلومات."
                                            AppLanguage.FRENCH -> "Bon effort, revoyez vos erreurs."
                                            AppLanguage.ENGLISH -> "Good progress — review missed questions."
                                        }
                                        else -> when (appLang) {
                                            AppLanguage.ARABIC -> "استمر بالمراجعة وحاول مجدداً."
                                            AppLanguage.FRENCH -> "Continuez à réviser et réessayez."
                                            AppLanguage.ENGLISH -> "Keep revising and try again."
                                        }
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = palette.ink,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }

                        if (wrongQuestions.isNotEmpty()) {
                            Button(
                                onClick = {
                                    startSession(session, wrongQuestions.toList())
                                },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = palette.green, contentColor = Color.White),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = when (appLang) {
                                        AppLanguage.ARABIC -> "إعادة الأسئلة الخاطئة (${wrongQuestions.size})"
                                        AppLanguage.FRENCH -> "Refaire les erreurs (${wrongQuestions.size})"
                                        AppLanguage.ENGLISH -> "Retry Wrong Questions (${wrongQuestions.size})"
                                    },
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        OutlinedButton(
                            onClick = { activeSession = null },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, palette.border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = when (appLang) {
                                    AppLanguage.ARABIC -> "العودة لقائمة الكويز"
                                    AppLanguage.FRENCH -> "Retour aux quiz"
                                    AppLanguage.ENGLISH -> "Back to Quizzes"
                                },
                                color = palette.ink,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    else -> {
                        // Active Question View
                        val currentQ = activeQuestions[questionIndex]
                        val progress = (questionIndex + 1).toFloat() / activeQuestions.size.coerceAtLeast(1).toFloat()
                        val qIsRtl = isRtlText(currentQ.question, preferences.language)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${questionIndex + 1} / ${activeQuestions.size}",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = palette.green
                            )
                            Text(
                                text = when (appLang) {
                                    AppLanguage.ARABIC -> "النتيجة: $score"
                                    AppLanguage.FRENCH -> "Score : $score"
                                    AppLanguage.ENGLISH -> "Score: $score"
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = palette.muted
                            )
                        }

                        LinearProgressIndicator(
                            progress = { progress },
                            color = palette.green,
                            trackColor = palette.greenSoft,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(99.dp))
                        )

                        CompositionLocalProvider(LocalLayoutDirection provides layoutDirectionFor(qIsRtl)) {
                            Text(
                                text = currentQ.question,
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontSize = 16.sp,
                                    lineHeight = 25.sp,
                                    fontWeight = FontWeight.Bold,
                                    textDirection = textDirectionFor(qIsRtl),
                                    textAlign = TextAlign.Start
                                ),
                                color = palette.ink,
                                modifier = Modifier.fillMaxWidth()
                            )

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                currentQ.options.forEachIndexed { idx, optText ->
                                    val answered = selectedOption != null
                                    val isCorrect = idx == currentQ.correctIndex
                                    val isChosen = idx == selectedOption

                                    val bgColor = when {
                                        !answered -> palette.surface2
                                        isCorrect -> if (palette.isDark) Color(0xFF0E3E2E) else Color(0xFFD5F5E6)
                                        isChosen && !isCorrect -> palette.dangerSoft
                                        else -> palette.surface2
                                    }
                                    val borderColor = when {
                                        !answered -> palette.border
                                        isCorrect -> palette.green
                                        isChosen && !isCorrect -> palette.danger
                                        else -> palette.border
                                    }
                                    val optRtl = isRtlText(optText, preferences.language)

                                    Surface(
                                        color = bgColor,
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(if (answered && (isCorrect || isChosen)) 1.5.dp else 1.dp, borderColor),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable(enabled = !answered) {
                                                selectedOption = idx
                                                if (idx == currentQ.correctIndex) {
                                                    score++
                                                } else {
                                                    wrongQuestions.add(currentQ)
                                                }
                                            }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .size(26.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        when {
                                                            answered && isCorrect -> palette.green
                                                            answered && isChosen -> palette.danger
                                                            else -> palette.surface
                                                        }
                                                    )
                                            ) {
                                                Text(
                                                    text = ('A' + idx).toString(),
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = if (answered && (isCorrect || isChosen)) Color.White else palette.ink
                                                )
                                            }
                                            Text(
                                                text = optText,
                                                style = MaterialTheme.typography.bodyMedium.copy(
                                                    fontSize = 15.sp,
                                                    lineHeight = 22.sp,
                                                    textDirection = textDirectionFor(optRtl),
                                                    textAlign = TextAlign.Start
                                                ),
                                                color = palette.ink,
                                                modifier = Modifier.weight(1f)
                                            )
                                            if (answered && isCorrect) {
                                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = palette.green, modifier = Modifier.size(18.dp))
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        if (selectedOption != null) {
                            if (currentQ.explanation.isNotBlank() || currentQ.pageNumber != null) {
                                Surface(
                                    color = palette.greenSoft.copy(alpha = 0.65f),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(12.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        if (currentQ.explanation.isNotBlank()) {
                                            val expRtl = isRtlText(currentQ.explanation, preferences.language)
                                            Text(
                                                text = currentQ.explanation,
                                                style = MaterialTheme.typography.bodySmall.copy(
                                                    fontSize = 14.sp,
                                                    lineHeight = 21.sp,
                                                    textDirection = textDirectionFor(expRtl),
                                                    textAlign = TextAlign.Start
                                                ),
                                                color = palette.ink
                                            )
                                        }
                                        if (currentQ.pageNumber != null) {
                                            Surface(
                                                color = palette.surface,
                                                shape = RoundedCornerShape(99.dp),
                                                border = BorderStroke(1.dp, palette.green.copy(alpha = 0.35f)),
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(99.dp))
                                                    .clickable {
                                                        onOpenCitation(currentQ.pageNumber, session.sourceDocTitle)
                                                    }
                                            ) {
                                                Text(
                                                    text = if (appLang == AppLanguage.ARABIC) {
                                                        "ص. ${currentQ.pageNumber}"
                                                    } else {
                                                        "p. ${currentQ.pageNumber}"
                                                    },
                                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = palette.green,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            Button(
                                onClick = {
                                    if (questionIndex + 1 < activeQuestions.size) {
                                        questionIndex++
                                        selectedOption = null
                                    } else {
                                        if (activeQuestions.size == session.questions.size) {
                                            val updated = session.copy(
                                                lastScore = score,
                                                bestScore = maxOf(session.bestScore, score),
                                                attemptCount = session.attemptCount + 1
                                            )
                                            val nextData = DarajaAiStudyStore.upsertQuiz(context, updated)
                                            onQuizzesChanged(nextData.quizzes)
                                            activeSession = updated
                                        }
                                        finished = true
                                    }
                                },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = palette.green, contentColor = Color.White),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = if (questionIndex + 1 < activeQuestions.size) {
                                        when (appLang) {
                                            AppLanguage.ARABIC -> "السؤال التالي"
                                            AppLanguage.FRENCH -> "Question suivante"
                                            AppLanguage.ENGLISH -> "Next Question"
                                        }
                                    } else {
                                        when (appLang) {
                                            AppLanguage.ARABIC -> "عرض النتيجة"
                                            AppLanguage.FRENCH -> "Voir le score"
                                            AppLanguage.ENGLISH -> "View Results"
                                        }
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
}

@Composable
internal fun DarajaAiFlashcardsDialog(
    activeDoc: DarajaAiDocument?,
    academicContext: String,
    preferences: DarajaAiPreferences,
    byokApiKey: String?,
    savedDecks: List<DarajaFlashcardDeck>,
    appLang: AppLanguage,
    onDecksChanged: (List<DarajaFlashcardDeck>) -> Unit,
    onOpenCitation: (pageNumber: Int, sourceName: String?) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val palette = LocalDarajaPalette.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current.density

    var topicInput by remember(activeDoc?.id) {
        mutableStateOf(activeDoc?.title.orEmpty())
    }
    var selectedCount by remember { mutableIntStateOf(8) }
    var isGenerating by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    // Active deck study state
    var studyingDeck by remember { mutableStateOf<DarajaFlashcardDeck?>(null) }
    var studyQueue by remember { mutableStateOf<List<DarajaFlashcard>>(emptyList()) }
    var cardIndex by remember { mutableIntStateOf(0) }
    var isFlipped by remember { mutableStateOf(false) }

    val flipRotation by animateFloatAsState(
        targetValue = if (isFlipped) 180f else 0f,
        animationSpec = tween(durationMillis = 360),
        label = "flashcard_flip"
    )

    fun startDeck(deck: DarajaFlashcardDeck) {
        val now = System.currentTimeMillis()
        val due = deck.cards.filter { it.isDue(now) }
        studyingDeck = deck
        studyQueue = if (due.isNotEmpty()) due else deck.cards
        cardIndex = 0
        isFlipped = false
        errorMsg = null
    }

    fun generateDeck() {
        val cleanTopic = topicInput.trim().ifBlank { activeDoc?.title.orEmpty() }
        if (activeDoc == null && cleanTopic.isBlank()) {
            errorMsg = when (appLang) {
                AppLanguage.ARABIC -> "أدخل موضوع البطاقات أو أرفق مستند PDF أولاً."
                AppLanguage.FRENCH -> "Entrez un sujet ou joignez un PDF d'abord."
                AppLanguage.ENGLISH -> "Enter a topic or attach a PDF first."
            }
            return
        }
        isGenerating = true
        errorMsg = null
        scope.launch {
            try {
                val prompt = buildFlashcardsGenerationPrompt(
                    topic = cleanTopic.ifBlank { "General Study" },
                    cardCount = selectedCount,
                    doc = activeDoc,
                    language = preferences.language
                )
                val docBlock = if (activeDoc != null && !activeDoc.isScannedOrUnreadable) {
                    val chunks = DarajaAiRag.retrieveRelevantChunks(activeDoc, "flashcards summary definitions formulas $cleanTopic")
                    if (chunks.isNotEmpty()) {
                        DarajaAiRag.buildGroundedDocumentBlock(activeDoc, chunks, preferences.language)
                    } else ""
                } else ""

                val result = DarajaAiTransport.collectCompletion(
                    context = context,
                    messages = listOf(DarajaAiMessage(role = DarajaAiRole.USER, content = prompt)),
                    academicContext = academicContext,
                    preferences = preferences,
                    byokApiKey = byokApiKey,
                    maxTokens = DarajaAiTransport.DEFAULT_MAX_TOKENS,
                    documentContext = docBlock
                )
                result.fold(
                    onSuccess = { raw ->
                        val parsed = parseFlashcardsFromAi(raw, activeDoc?.pageCount)
                        if (parsed.isEmpty()) {
                            errorMsg = when (appLang) {
                                AppLanguage.ARABIC -> "لم أتمكن من قراءة صيغة البطاقات من الرد. اضغط إعادة المحاولة."
                                AppLanguage.FRENCH -> "Format de cartes invalide reçu. Veuillez réessayer."
                                AppLanguage.ENGLISH -> "Could not parse valid flashcards JSON. Please retry."
                            }
                        } else {
                            val title = (activeDoc?.title ?: cleanTopic).take(60)
                            val deck = DarajaFlashcardDeck(
                                title = title,
                                sourceDocId = activeDoc?.id,
                                sourceDocTitle = activeDoc?.title,
                                cards = parsed
                            )
                            val nextData = DarajaAiStudyStore.upsertDeck(context, deck)
                            onDecksChanged(nextData.decks)
                            startDeck(deck)
                        }
                    },
                    onFailure = { ex ->
                        errorMsg = (ex as? DarajaAiTransportException)?.aiError?.localizedMessage(appLang)
                            ?: DarajaAiError.ServerError().localizedMessage(appLang)
                    }
                )
            } finally {
                isGenerating = false
            }
        }
    }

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
                .padding(horizontal = 18.dp)
                .widthIn(max = 520.dp)
                .testTag("ai_flashcards_dialog")
        ) {
            Column(
                modifier = Modifier
                    .padding(18.dp)
                    .heightIn(max = 640.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(palette.greenSoft)
                        ) {
                            Icon(Icons.Rounded.Style, contentDescription = null, tint = palette.green, modifier = Modifier.size(19.dp))
                        }
                        Text(
                            text = when (appLang) {
                                AppLanguage.ARABIC -> "البطاقات الذكية (SM-2)"
                                AppLanguage.FRENCH -> "Cartes SM-2"
                                AppLanguage.ENGLISH -> "SM-2 Flashcards"
                            },
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                            color = palette.ink,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = onDismiss, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Rounded.Close, contentDescription = null, tint = palette.muted)
                    }
                }

                val deck = studyingDeck
                when {
                    deck == null -> {
                        // Deck Generator & Offline Deck List
                        OutlinedTextField(
                            value = topicInput,
                            onValueChange = { topicInput = it.take(100) },
                            singleLine = true,
                            placeholder = {
                                Text(
                                    text = if (activeDoc != null) {
                                        activeDoc.title
                                    } else when (appLang) {
                                        AppLanguage.ARABIC -> "موضوع البطاقات (مثال: قوانين الاحتمالات)"
                                        AppLanguage.FRENCH -> "Sujet des cartes (ex : Probabilités)"
                                        AppLanguage.ENGLISH -> "Deck topic (e.g., Probability rules)"
                                    },
                                    color = palette.muted
                                )
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = palette.green,
                                unfocusedBorderColor = palette.border,
                                focusedContainerColor = palette.surface2,
                                unfocusedContainerColor = palette.surface2,
                                focusedTextColor = palette.ink,
                                unfocusedTextColor = palette.ink
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(6, 8, 12).forEach { count ->
                                val selected = selectedCount == count
                                Surface(
                                    color = if (selected) palette.greenSoft else palette.surface2,
                                    shape = RoundedCornerShape(99.dp),
                                    border = BorderStroke(1.dp, if (selected) palette.green else palette.border),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(99.dp))
                                        .clickable { selectedCount = count }
                                ) {
                                    Text(
                                        text = when (appLang) {
                                            AppLanguage.ARABIC -> "$count بطاقات"
                                            AppLanguage.FRENCH -> "$count cartes"
                                            AppLanguage.ENGLISH -> "$count cards"
                                        },
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = if (selected) palette.green else palette.ink,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }

                        if (errorMsg != null) {
                            Surface(
                                color = palette.dangerSoft,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Rounded.ErrorOutline, contentDescription = null, tint = palette.danger, modifier = Modifier.size(18.dp))
                                    Text(
                                        text = errorMsg.orEmpty(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.danger,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }

                        Button(
                            onClick = { generateDeck() },
                            enabled = !isGenerating,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = palette.green, contentColor = Color.White),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                        ) {
                            if (isGenerating) {
                                CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = when (appLang) {
                                        AppLanguage.ARABIC -> "جاري توليد البطاقات..."
                                        AppLanguage.FRENCH -> "Génération en cours..."
                                        AppLanguage.ENGLISH -> "Generating cards..."
                                    },
                                    fontWeight = FontWeight.Bold
                                )
                            } else {
                                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = when (appLang) {
                                        AppLanguage.ARABIC -> "إنشاء مجموعة بطاقات"
                                        AppLanguage.FRENCH -> "Créer un paquet"
                                        AppLanguage.ENGLISH -> "Generate Deck"
                                    },
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        if (savedDecks.isNotEmpty()) {
                            HorizontalDivider(color = palette.border)
                            Text(
                                text = when (appLang) {
                                    AppLanguage.ARABIC -> "مجموعاتك المحفوظة (تعمل بدون إنترنت)"
                                    AppLanguage.FRENCH -> "Paquets enregistrés (hors ligne)"
                                    AppLanguage.ENGLISH -> "Saved Decks (offline)"
                                },
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = palette.muted
                            )
                            savedDecks.forEach { d ->
                                val due = d.dueCount()
                                Surface(
                                    color = palette.surface2,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, if (due > 0) palette.green.copy(alpha = 0.4f) else palette.border),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .clickable { startDeck(d) }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = d.title,
                                                style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                                color = palette.ink,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${d.cards.size} " + when (appLang) {
                                                    AppLanguage.ARABIC -> "بطاقة"
                                                    AppLanguage.FRENCH -> "cartes"
                                                    AppLanguage.ENGLISH -> "cards"
                                                } + if (due > 0) {
                                                    " • " + when (appLang) {
                                                        AppLanguage.ARABIC -> "$due للمراجعة"
                                                        AppLanguage.FRENCH -> "$due à revoir"
                                                        AppLanguage.ENGLISH -> "$due due"
                                                    }
                                                } else "",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (due > 0) palette.green else palette.muted
                                            )
                                        }
                                        IconButton(
                                            onClick = {
                                                val nextData = DarajaAiStudyStore.deleteDeck(context, d.id)
                                                onDecksChanged(nextData.decks)
                                            },
                                            modifier = Modifier.size(32.dp)
                                        ) {
                                            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = palette.danger, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }

                    cardIndex >= studyQueue.size -> {
                        // Deck Session Complete
                        Surface(
                            color = palette.greenSoft,
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = palette.green, modifier = Modifier.size(36.dp))
                                Text(
                                    text = when (appLang) {
                                        AppLanguage.ARABIC -> "أحسنت! أنهيت مراجعة المجموعة."
                                        AppLanguage.FRENCH -> "Bravo ! Session terminée."
                                        AppLanguage.ENGLISH -> "Well done! Review session complete."
                                    },
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = palette.ink,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = { studyingDeck = null },
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(1.dp, palette.border),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = when (appLang) {
                                    AppLanguage.ARABIC -> "العودة للمجموعات"
                                    AppLanguage.FRENCH -> "Retour aux paquets"
                                    AppLanguage.ENGLISH -> "Back to Decks"
                                },
                                color = palette.ink,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    else -> {
                        // Interactive Flip Card + SM-2 Rating
                        val currentCard = studyQueue[cardIndex]
                        val showBackFace = flipRotation > 90f
                        val displayText = if (showBackFace) currentCard.back else currentCard.front
                        val isRtl = isRtlText(displayText, preferences.language)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${cardIndex + 1} / ${studyQueue.size}",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = palette.green
                            )
                            Text(
                                text = deck.title,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.muted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(start = 12.dp)
                            )
                        }

                        LinearProgressIndicator(
                            progress = { (cardIndex + 1).toFloat() / studyQueue.size.coerceAtLeast(1).toFloat() },
                            color = palette.green,
                            trackColor = palette.greenSoft,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(99.dp))
                        )

                        // Flip Card
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 210.dp)
                                .graphicsLayer {
                                    rotationY = flipRotation
                                    cameraDistance = 12f * density
                                }
                                .clip(RoundedCornerShape(22.dp))
                                .background(if (showBackFace) palette.greenSoft else palette.surface2)
                                .border(
                                    1.5.dp,
                                    if (showBackFace) palette.green else palette.border,
                                    RoundedCornerShape(22.dp)
                                )
                                .clickable { isFlipped = !isFlipped }
                                .padding(20.dp)
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .graphicsLayer {
                                        if (showBackFace) rotationY = 180f
                                    }
                            ) {
                                Text(
                                    text = if (showBackFace) {
                                        when (appLang) {
                                            AppLanguage.ARABIC -> "الإجابة"
                                            AppLanguage.FRENCH -> "Réponse"
                                            AppLanguage.ENGLISH -> "Answer"
                                        }
                                    } else {
                                        when (appLang) {
                                            AppLanguage.ARABIC -> "السؤال • اضغط للقلب"
                                            AppLanguage.FRENCH -> "Question • toucher pour retourner"
                                            AppLanguage.ENGLISH -> "Question • tap to flip"
                                        }
                                    },
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (showBackFace) palette.green else palette.muted
                                )

                                CompositionLocalProvider(LocalLayoutDirection provides layoutDirectionFor(isRtl)) {
                                    Text(
                                        text = displayText,
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            fontSize = 17.sp,
                                            lineHeight = 26.sp,
                                            fontWeight = if (showBackFace) FontWeight.Medium else FontWeight.ExtraBold,
                                            textDirection = textDirectionFor(isRtl),
                                            textAlign = TextAlign.Center
                                        ),
                                        color = palette.ink,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }

                                if (currentCard.pageNumber != null && showBackFace) {
                                    Surface(
                                        color = palette.surface,
                                        shape = RoundedCornerShape(99.dp),
                                        border = BorderStroke(1.dp, palette.green.copy(alpha = 0.35f)),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(99.dp))
                                            .clickable {
                                                onOpenCitation(currentCard.pageNumber, deck.sourceDocTitle)
                                            }
                                    ) {
                                        Text(
                                            text = if (appLang == AppLanguage.ARABIC) "ص. ${currentCard.pageNumber}" else "p. ${currentCard.pageNumber}",
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                            color = palette.green,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }

                        if (!isFlipped) {
                            Button(
                                onClick = { isFlipped = true },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = palette.green, contentColor = Color.White),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = when (appLang) {
                                        AppLanguage.ARABIC -> "إظهار الإجابة"
                                        AppLanguage.FRENCH -> "Afficher la réponse"
                                        AppLanguage.ENGLISH -> "Show Answer"
                                    },
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                val ratingColors = mapOf(
                                    Sm2Rating.AGAIN to palette.danger,
                                    Sm2Rating.HARD to Color(0xFFD97706),
                                    Sm2Rating.GOOD to palette.green,
                                    Sm2Rating.EASY to Color(0xFF0284C7)
                                )
                                Sm2Rating.entries.forEach { rating ->
                                    val tint = ratingColors[rating] ?: palette.green
                                    val nextLabel = previewSm2IntervalLabel(currentCard, rating, appLang)
                                    Surface(
                                        color = tint.copy(alpha = if (palette.isDark) 0.2f else 0.12f),
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.dp, tint.copy(alpha = 0.5f)),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .darajaTactile(onClick = {
                                                val updatedCard = applySm2Rating(currentCard, rating)
                                                val updatedDeck = deck.copy(
                                                    cards = deck.cards.map { if (it.id == updatedCard.id) updatedCard else it }
                                                )
                                                val nextData = DarajaAiStudyStore.upsertDeck(context, updatedDeck)
                                                onDecksChanged(nextData.decks)
                                                studyingDeck = updatedDeck
                                                isFlipped = false
                                                cardIndex++
                                            })
                                    ) {
                                        Column(
                                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = rating.label(appLang),
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.ExtraBold),
                                                color = tint,
                                                maxLines = 1
                                            )
                                            Text(
                                                text = nextLabel,
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                                color = palette.muted,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
