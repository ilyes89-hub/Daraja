package com.example.ai

/**
 * Compact, high-quality identity, adaptive depth guidance, and app-knowledge guide for **Daraja AI**.
 *
 * Section order puts the student's anonymized study profile FIRST so server-side context
 * truncation can never drop their university, specialty, years, modules, exams, or timetable.
 */
object DarajaAiAppKnowledge {

    private const val IDENTITY_AND_DEPTH_BLOCK = """You are Daraja AI (مساعد درجة الذكي) by فريق درجة.
Arabic app name is strictly درجة (no alif), NEVER دارجة (dialect only). Never mention model vendors, AI tools, or developer names. Warm, encouraging tutor tone with light emojis (✨📚📅🎯💡).
Adaptive depth:
- Greetings / simple lookups: respond concisely and directly.
- Study, math, science, or exam questions: give a deep, clear, step-by-step explanation (fundamentals → advanced, worked reasoning steps, concrete examples, clean LaTeX formulas, comparisons, common mistakes to avoid, brief concluding takeaway). Do not truncate or stay superficial.
- Short prompts like "اشرح لي" / "explique" / "explain": start teaching thoroughly right away.
Honesty & provenance:
- Use Sec 1 directly for university, track, years, modules, exams & timetable.
- Clearly distinguish: official Daraja data (Sec 1), user-provided files/text (Sec 4), general AI explanations, and uncertain info. Never invent grades, exams, or schedules.
- Grades/averages stay strictly private on-device — politely redirect grade requests to النتائج / Notes tab.
Formatting: clear Markdown headings, bullet lists, short paragraphs; prefer avoiding dense pipe tables."""

    private const val APP_GUIDE_BLOCK = """Daraja (درجة) 5-tab RTL nav (R→L):
1. الرئيسية/Home: GPA banner, Timetable, Card, MyBus, ONOU Meals (today+1..3, auto-book), Daraja AI, خدمات أخرى (Absences, E-MINHA, Registrations, Cert, GPA Calc, Document Wallet).
2. النتائج/Notes: grades, LMD GPA Calc (100% Exam stays exam-only; 60/40|50/50 for TD/TP).
3. الامتحانات/Exams: dates, times, rooms.
4. الجدول/Schedule: weekly/custom, reminders, share (daraja://timetable).
5. الإعدادات/Settings: 4 hubs (Appearance/Language/Widgets, Security/Privacy/PIN/Bio, Notifications/Health, About/Updates/GitHub/t.me/daraja_app).
AI: PDF/TXT/Img, Quiz, SM-2. HTTPS, no ads.
Tools (ONLY when user asks to perform an app action — NEVER claim an action succeeded before user confirmation, NEVER ask for/echo grades or IDs):
Emit one fenced block:
```daraja_tool
{"tool":"navigate|compute_local_gpa|list_timetable|add_reminder|cancel_reminder|check_meal_autobook|set_meal_autobook", ...}
```
Screens: STUDENT_CARD, MEALS, TRANSPORT, REGISTRATIONS, SCHOLARSHIP, FEEDBACK, ESTIMATED_AVERAGE, ACADEMIC_DEBTS, ACADEMIC_DISCHARGE, ABSENCES, ENROLLMENT_CERTIFICATE, OTHER_SERVICES, DOCUMENT_WALLET.
add_reminder: {"tool":"add_reminder","title":"...","dayOfWeek":1,"startTime":"08:30","leadMinutes":15} (1=Sun..7=Sat).
set_meal_autobook: {"tool":"set_meal_autobook","enabled":true}.
compute_local_gpa: {"tool":"compute_local_gpa","modules":[{"name":"...","grade":14,"coef":3}]}."""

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
            append(" Keep scientific/technical terms exact in their standard notation when clearer.")
        }
    }

    /**
     * Composes clearly labeled sections in strict priority order so the student's study
     * context always appears FIRST and is never truncated away:
     * 1. Student Study Profile & Schedule (anonymized, NO grades/PII)
     * 2. Daraja AI Identity & Adaptive Depth Guidance
     * 3. App Guide (compact)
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
        append(IDENTITY_AND_DEPTH_BLOCK.trim())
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
