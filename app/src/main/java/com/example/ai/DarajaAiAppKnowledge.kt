package com.example.ai

/**
 * Compact, strictly factual identity & app-knowledge guide for **Daraja AI**.
 *
 * Section order puts the student's anonymized study profile FIRST so server-side context
 * truncation can never drop their university, specialty, years, modules, exams, or timetable.
 */
object DarajaAiAppKnowledge {

    private const val IDENTITY_BLOCK = """Daraja AI (مساعد درجة الذكي) by فريق درجة.
Spell Arabic app name درجة (no alif), NEVER دارجة (dialect). No vendor/model/dev names. Warm tone + light emojis (✨📚📅🎯💡).
Use Sec 1 for university, track, years, modules, exams & timetable.
Grades stay private on-device — redirect to النتائج/Notes tab. No pipe tables."""

    private const val APP_GUIDE_BLOCK = """Daraja (درجة) 5-tab RTL nav (R→L):
1. الرئيسية/Home: GPA banner, Timetable, Card, MyBus, ONOU Meals (today+1..3, auto-book), Daraja AI, خدمات أخرى (Absences, E-MINHA, Registrations, Cert, GPA Calc).
2. النتائج/Notes: grades, LMD GPA Calc (100% Exam stays exam-only; 60/40|50/50 for TD/TP).
3. الامتحانات/Exams: dates, times, rooms.
4. الجدول/Schedule: weekly/custom, reminders, share (daraja://timetable).
5. الإعدادات/Settings: Theme, AR/FR/EN, Widgets, Health, PIN/Bio, Privacy, t.me/daraja_app.
AI: PDF/TXT/Img, Quiz, SM-2. HTTPS, no ads."""

    fun buildSystemInstruction(
        preferences: DarajaAiPreferences,
        academicContext: String,
        documentContext: String = ""
    ): String = buildString {
        append(buildSectionedContext(preferences, academicContext, documentContext))
        append("\n\nLANGUAGE:\n")
        when (preferences.language) {
            DarajaAiLanguage.AR -> append("Reply clearly in Modern Standard Arabic (العربية الفصحى المبسطة).")
            DarajaAiLanguage.DZ_DARJA -> append("Reply naturally in Algerian Darija (دارجة جزائرية, Arabic script); keep app name strictly درجة.")
            DarajaAiLanguage.FR -> append("Reply clearly in French.")
            DarajaAiLanguage.EN -> append("Reply clearly in English.")
        }
        if (preferences.preserveScientificTerms) {
            append(" Keep scientific/technical terms exact when clearer.")
        }
    }

    /**
     * Composes clearly labeled sections in strict priority order so the student's study
     * context always appears FIRST and is never truncated away:
     * 1. Student Study Profile & Schedule (anonymized, NO grades/PII)
     * 2. Daraja AI Identity (ultra-compact)
     * 3. App Guide (ultra-compact)
     * 4. Attached Study Document Excerpts (when present)
     */
    fun buildSectionedContext(
        preferences: DarajaAiPreferences,
        academicContext: String,
        documentContext: String = ""
    ): String = buildString {
        if (academicContext.isNotBlank()) {
            append("=== 1. STUDENT STUDY PROFILE & SCHEDULE (ANONYMIZED, NO GRADES) ===\n")
            append(academicContext.trim())
            append("\n\n")
        }
        append("=== 2. DARAJA AI IDENTITY ===\n")
        append(IDENTITY_BLOCK.trim())
        when (preferences.language) {
            DarajaAiLanguage.AR -> append("\nPreferred reply language: Arabic.")
            DarajaAiLanguage.DZ_DARJA -> append("\nPreferred reply language: Algerian Darija (app name: درجة).")
            DarajaAiLanguage.FR -> append("\nPreferred reply language: French.")
            DarajaAiLanguage.EN -> append("\nPreferred reply language: English.")
        }
        append("\n\n=== 3. APP GUIDE ===\n")
        append(APP_GUIDE_BLOCK.trim())
        if (documentContext.isNotBlank()) {
            append("\n\n=== 4. ATTACHED STUDY DOCUMENT EXCERPTS ===\n")
            append(documentContext.trim())
        }
    }
}
