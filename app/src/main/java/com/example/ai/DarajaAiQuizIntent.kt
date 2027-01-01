package com.example.ai

import com.example.i18n.AppLanguage

enum class QuizDifficulty(val code: String) {
    EASY("easy"),
    MEDIUM("medium"),
    HARD("hard");

    fun label(appLang: AppLanguage): String = when (this) {
        EASY -> when (appLang) {
            AppLanguage.ARABIC -> "سهل"
            AppLanguage.FRENCH -> "Facile"
            AppLanguage.ENGLISH -> "Easy"
        }
        MEDIUM -> when (appLang) {
            AppLanguage.ARABIC -> "متوسط"
            AppLanguage.FRENCH -> "Moyen"
            AppLanguage.ENGLISH -> "Medium"
        }
        HARD -> when (appLang) {
            AppLanguage.ARABIC -> "صعب"
            AppLanguage.FRENCH -> "Difficile"
            AppLanguage.ENGLISH -> "Hard"
        }
    }

    companion object {
        fun fromCode(code: String?): QuizDifficulty =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: MEDIUM
    }
}

enum class QuizPlayMode(val code: String) {
    QUIZ("quiz"),
    PRACTICE("practice");

    fun label(appLang: AppLanguage): String = when (this) {
        QUIZ -> when (appLang) {
            AppLanguage.ARABIC -> "كويز"
            AppLanguage.FRENCH -> "Quiz"
            AppLanguage.ENGLISH -> "Quiz"
        }
        PRACTICE -> when (appLang) {
            AppLanguage.ARABIC -> "تدريب"
            AppLanguage.FRENCH -> "Pratique"
            AppLanguage.ENGLISH -> "Practice"
        }
    }

    companion object {
        fun fromCode(code: String?): QuizPlayMode =
            entries.firstOrNull { it.code.equals(code, ignoreCase = true) } ?: QUIZ
    }
}

data class DarajaAiQuizIntent(
    val count: Int,
    val difficulty: QuizDifficulty,
    val topic: String,
    val mode: QuizPlayMode
)

private val QUIZ_TRIGGER_REGEX = Regex(
    """(?:\bqcm\b|\bmcq\b|\bquiz\b|multiple[\s-]*choice|test\s+me|teste[\s-]*moi|practice\s+mode|mode\s+pratique|entra[îi]n(?:e|ement)|كويز|كو?س?ي?\s*ام|اختبرني|امتحان\s*تجريبي|وضع\s*التدريب|تدرب|تمرين|ديرلي\s*(?:كويز|اختبار|أسئلة|اسئلة|qcm)|أنشئ(?:لي)?\s*(?:كويز|اختبار|أسئلة|اسئلة|qcm)|اعمل(?:لي)?\s*(?:كويز|اختبار|qcm)|سؤال(?:اً|ا)?|أسئلة|اسئلة)""",
    RegexOption.IGNORE_CASE
)

private val QUIZ_ACTION_VERBS_REGEX = Regex(
    """(make|create|generate|give|build|do|start|test|quiz|practice|fais|cr[ée]e|g[ée]n[èe]re|donne|teste|entra[îi]ne|أنشئ|انشئ|ديرلي|دير|اعمل|اصنع|عطيني|أعطني|اختبرني|ابدأ|ولد|كوّن|كون)""",
    RegexOption.IGNORE_CASE
)

private val DEFINITION_QUESTION_GUARD = Regex(
    """^(?:what\s+is|what\s+does|define|meaning\s+of|qu'est[- ]ce\s+qu|c'est\s+quoi|ما\s+(?:هو|هي|معنى)|شنو\s+هو|واش\s+هو)\b""",
    RegexOption.IGNORE_CASE
)

private val COUNT_REGEX = Regex(
    """([0-9\u0660-\u0669]{1,2})\s*(?:questions?|qs?|items?|سؤالاً|سؤالا|سؤال|أسئلة|اسئلة|كيستيون)""",
    RegexOption.IGNORE_CASE
)

private val EASY_REGEX = Regex(
    """(\beasy\b|\bbeginner\b|\bsimple\b|\bfacile\b|\bd[ée]butant\b|سهل|ساهل|بسيط|مبتدئ)""",
    RegexOption.IGNORE_CASE
)

private val HARD_REGEX = Regex(
    """(\bhard\b|\bdifficult\b|\badvanced\b|\bdifficile\b|\bavanc[ée]\b|\bexpert\b|صعب|صعيب|متقدم|قوي|معقد)""",
    RegexOption.IGNORE_CASE
)

private val PRACTICE_REGEX = Regex(
    """(practice|pratique|entra[îi]n|instant|تدريب|تدرب|تمرين|فوري)""",
    RegexOption.IGNORE_CASE
)

private val TOPIC_EXTRACT_REGEX = Regex(
    """(?:about|on|for|sur|concerning|حول|في|عن|على|من)\s+(.+)$""",
    RegexOption.IGNORE_CASE
)

private val BOILERPLATE_STRIP_REGEX = Regex(
    """(?:بمستوى\s*(?:سهل|متوسط|صعب|مبتدئ|متقدم)|يحتوي\s*على\s*[0-9\u0660-\u0669]+\s*(?:سؤالاً|سؤالا|سؤال|أسئلة|اسئلة)|من\s*[0-9\u0660-\u0669]+\s*(?:سؤالاً|سؤالا|سؤال|أسئلة|اسئلة)|de\s+[0-9]+\s+questions?|with\s+[0-9]+\s+questions?|of\s+[0-9]+\s+questions?|au\s+niveau\s+\w+|niveau\s+\w+|difficulty\s+\w+|هذا\s*الدرس|هاد\s*الدرس|هذا\s*الملف|ce\s+pdf|ce\s+cours|this\s+pdf|this\s+lesson)""",
    RegexOption.IGNORE_CASE
)

/**
 * Detects natural-language requests for an interactive quiz/QCM in Arabic, Algerian Darja,
 * French, or English, safely extracting count (3..20), difficulty, topic, and play mode.
 */
internal fun detectQuizIntent(
    rawPrompt: String,
    activeDocTitle: String?,
    fallbackLanguage: DarajaAiLanguage
): DarajaAiQuizIntent? {
    val trimmed = rawPrompt.trim()
    if (trimmed.length < 3 || trimmed.length > 280) return null
    if (DEFINITION_QUESTION_GUARD.containsMatchIn(trimmed)) return null
    if (!QUIZ_TRIGGER_REGEX.containsMatchIn(trimmed)) return null

    val hasExplicitKeyword = trimmed.contains("qcm", ignoreCase = true) ||
        trimmed.contains("mcq", ignoreCase = true) ||
        trimmed.contains("quiz", ignoreCase = true) ||
        trimmed.contains("كويز") ||
        trimmed.contains("اختبرني") ||
        trimmed.contains("test me", ignoreCase = true) ||
        trimmed.contains("teste-moi", ignoreCase = true) ||
        trimmed.contains("teste moi", ignoreCase = true) ||
        trimmed.contains("practice mode", ignoreCase = true) ||
        trimmed.contains("mode pratique", ignoreCase = true) ||
        trimmed.contains("وضع التدريب")

    if (!hasExplicitKeyword && !QUIZ_ACTION_VERBS_REGEX.containsMatchIn(trimmed)) {
        return null
    }

    val countMatch = COUNT_REGEX.find(trimmed)
    val parsedCount = countMatch?.groupValues?.getOrNull(1)
        ?.let { normalizeCitationDigits(it).toIntOrNull() }
    val safeCount = (parsedCount ?: 5).coerceIn(3, 20)

    val difficulty = when {
        HARD_REGEX.containsMatchIn(trimmed) -> QuizDifficulty.HARD
        EASY_REGEX.containsMatchIn(trimmed) -> QuizDifficulty.EASY
        else -> QuizDifficulty.MEDIUM
    }

    val mode = if (PRACTICE_REGEX.containsMatchIn(trimmed)) {
        QuizPlayMode.PRACTICE
    } else {
        QuizPlayMode.QUIZ
    }

    val extractedTopic = TOPIC_EXTRACT_REGEX.find(trimmed)?.groupValues?.getOrNull(1)
        ?.let { BOILERPLATE_STRIP_REGEX.replace(it, "") }
        ?.trim(' ', '.', '،', ',', ':', ';', '!', '؟', '?', '"', '\'')
        ?.take(80)
        .orEmpty()

    val referencesCurrentDoc = Regex(
        """(هذا\s*(?:الدرس|الملف|المستند|الـ?\s*pdf)|هاد\s*(?:الدرس|الملف|الموديل|كور)|ce\s+(?:pdf|cours|document)|this\s+(?:pdf|doc|document|lesson))""",
        RegexOption.IGNORE_CASE
    ).containsMatchIn(trimmed)

    val finalTopic = when {
        !referencesCurrentDoc && extractedTopic.length >= 3 -> extractedTopic
        !activeDocTitle.isNullOrBlank() -> activeDocTitle.trim()
        extractedTopic.length >= 3 -> extractedTopic
        else -> when (fallbackLanguage) {
            DarajaAiLanguage.AR, DarajaAiLanguage.DZ_DARJA -> "مراجعة دراسية"
            DarajaAiLanguage.FR -> "Révision"
            DarajaAiLanguage.EN -> "Study Quiz"
        }
    }

    return DarajaAiQuizIntent(
        count = safeCount,
        difficulty = difficulty,
        topic = finalTopic,
        mode = mode
    )
}

internal fun buildPhaseBQuizPrompt(
    intent: DarajaAiQuizIntent,
    doc: DarajaAiDocument?,
    language: DarajaAiLanguage
): String {
    val difficultyLine = when (intent.difficulty) {
        QuizDifficulty.EASY -> "Difficulty: EASY (core definitions, direct recognition, foundational concepts)."
        QuizDifficulty.MEDIUM -> "Difficulty: MEDIUM (conceptual understanding, light application, comparisons)."
        QuizDifficulty.HARD -> "Difficulty: HARD (deep reasoning, multi-step analysis, exam traps & edge cases)."
    }
    val base = buildQuizGenerationPrompt(
        topic = intent.topic,
        questionCount = intent.count,
        doc = doc,
        language = language
    )
    return buildString {
        append(base)
        append('\n')
        append(difficultyLine)
        if (intent.count >= 12) {
            append("\nImportant: generate ALL ${intent.count} complete questions without stopping early or abbreviating options/explanations.")
        }
    }
}
