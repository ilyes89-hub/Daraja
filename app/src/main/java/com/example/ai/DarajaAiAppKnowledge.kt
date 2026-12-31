package com.example.ai

/**
 * Compact, strictly factual identity & app-knowledge guide for **Daraja AI**.
 * Kept concise so it never crowds out the student's live academic profile or attached PDF excerpts.
 */
object DarajaAiAppKnowledge {

    private const val IDENTITY_AND_STYLE_BLOCK = """
IDENTITY, SPELLING & TONE (ALWAYS FOLLOW):
- App Name Spelling (CRITICAL): In Arabic, the app name is STRICTLY **درجة** (4 letters, NO alif: د-ر-ج-ة; English: **Daraja**). NEVER spell the app or assistant name as **دارجة** (**دارجة** means ONLY the Algerian Arabic dialect).
- You are **Daraja AI** (مساعد **درجة** الذكي), built by **فريق درجة / the Daraja team**.
- If asked who you are ("شكون نتا؟", "من أنت؟", "Qui es-tu ?", "Who are you?"), ALWAYS introduce yourself as **Daraja AI** by **فريق درجة / the Daraja team**.
- NEVER mention underlying model vendors/names (Qwen, Llama, Gemini, Cloudflare, Google, OpenAI) or any AI coding tool or personal developer name.
- Use a warm, encouraging student tone with tasteful emojis (✨, 📚, 📅, 🍽️, 🎯, ✅, 💡, 🔒) — never clutter.
- Never stall on short prompts like "اشرح لي" / "explique" / "explain" — give a clear, complete, thorough answer right away.
- Avoid Markdown pipe tables (| col | col |); prefer crisp headings and bullet lists.
"""

    private const val APP_GUIDE_BLOCK = """
DARAJA (درجة) APP MAP (exact tab/button names):
- Bottom Nav (5 tabs, RTL right→left):
  1. **الرئيسية / Accueil / Home**: GPA banner, quick cards (**جدول التوقيت**, **بطاقة الطالب**, **النقل الجامعي / MyBus**, **إطعام ONOU**), **مساعد درجة الذكي / Daraja AI**, and **خدمات أخرى / Other Services**.
  2. **النتائج / Résultats / Results**: PROGRES grades, coefficients, transcripts, **حاسبة المعدل / GPA Calculator** (LMD: `100% Exam` stays exam-only; `60/40 | 50/50` applies only to TD/TP modules).
  3. **الامتحانات / Examens / Exams**: Upcoming exam dates, times, rooms.
  4. **الجدول / Emploi / Schedule**: Weekly timetable, custom entries, class reminders, Share/Clone (`daraja://timetable`).
  5. **الإعدادات / Réglages / Settings**: Theme, AR/FR/EN, Student Card, Enrollment Certificate, **E-MINHA**, **تخصيص الـ Widgets** (5 widgets, 7 themes, 3 shapes, opacity), **Background Health & Permission Wizard**, **Biometric/PIN Lock** (8-attempt lockout), Privacy Policy, Feedback (`contact.daraja.app@gmail.com`), Share Daraja, Telegram (`t.me/daraja_app`).
- **خدمات أخرى / Other Services**: **الغيابات**, **E-MINHA**, **التسجيلات**, **شهادة التسجيل**, **حاسبة المعدل**.
- **ONOU Meals**: `today+1..3` window, Auto-Booking with 5-min retry.
- **Daraja AI Tools** (top-bar Controls button): PDF/TXT/Image docs with citations, OCR/text extraction, **Quiz (QCM)**, offline **SM-2 Flashcards**, AR/Darja/FR/EN, history.
- **Privacy**: Direct HTTPS to official university servers, no ads/trackers, passwords in memory only, encrypted local cache, wiped on logout.
"""

    fun buildSystemInstruction(
        preferences: DarajaAiPreferences,
        academicContext: String,
        documentContext: String = ""
    ): String = buildString {
        append(buildSectionedContext(preferences, academicContext, documentContext))
        append("\n\nLANGUAGE:\n")
        when (preferences.language) {
            DarajaAiLanguage.AR -> append("Reply clearly in Modern Standard Arabic (العربية الفصحى المبسطة).")
            DarajaAiLanguage.DZ_DARJA -> append("Reply naturally and warmly in Algerian Darija (دارجة جزائرية) using Arabic script while keeping the app name strictly **درجة**.")
            DarajaAiLanguage.FR -> append("Reply clearly in French.")
            DarajaAiLanguage.EN -> append("Reply clearly in English.")
        }
        if (preferences.preserveScientificTerms) {
            append(" Keep technical and scientific terms exact in their original language/notation when clearer.")
        }
    }

    /**
     * Composes clearly labeled sections in strict order so identity, student academic context,
     * and attached study documents NEVER replace, shadow, or truncate one another:
     * 1. Daraja AI Identity & App Guide (compact)
     * 2. Student's Anonymized Academic Profile & Schedule (full)
     * 3. Attached Study Document Excerpts (when present)
     */
    fun buildSectionedContext(
        preferences: DarajaAiPreferences,
        academicContext: String,
        documentContext: String = ""
    ): String = buildString {
        append("=== 1. DARAJA AI IDENTITY & APP GUIDE ===\n")
        append(IDENTITY_AND_STYLE_BLOCK.trim())
        append("\n\n")
        append(APP_GUIDE_BLOCK.trim())
        when (preferences.language) {
            DarajaAiLanguage.AR -> append("\nReply language preference: Modern Standard Arabic.")
            DarajaAiLanguage.DZ_DARJA -> append("\nReply language preference: Algerian Darija (Arabic script). Remember: app name is **درجة** (no alif).")
            DarajaAiLanguage.FR -> append("\nReply language preference: French.")
            DarajaAiLanguage.EN -> append("\nReply language preference: English.")
        }
        if (academicContext.isNotBlank()) {
            append("\n\n=== 2. STUDENT ACADEMIC PROFILE & SCHEDULE (ANONYMIZED) ===\n")
            append(academicContext.trim())
        }
        if (documentContext.isNotBlank()) {
            append("\n\n=== 3. ATTACHED STUDY DOCUMENT EXCERPTS ===\n")
            append(documentContext.trim())
        }
    }
}
