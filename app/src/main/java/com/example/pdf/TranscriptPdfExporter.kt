package com.example.pdf

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.TextPaint
import android.text.TextUtils
import androidx.core.content.FileProvider
import com.example.api.AcademicTranscript
import com.example.api.AcademicYearDebt
import com.example.api.AnnualTranscriptSummary
import com.example.api.ContinuousAssessment
import com.example.api.Enrollment
import com.example.api.ExamResult
import com.example.network.StudentMediaCache
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ExportedPdfResult(
    val fileName: String,
    val shareUri: Uri,
    val displayPath: String
)

/**
 * Built-in Android `PdfDocument` A4 RTL Arabic / bilingual official transcript exporter.
 * Zero external PDF libraries. Saves to `Downloads/Daraja/` via MediaStore (API 29+)
 * or app external Downloads (API 24–28), and mirrors a FileProvider copy for instant Open/Share.
 */
object TranscriptPdfExporter {
    private const val PAGE_WIDTH = 595 // A4 @ 72 DPI
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 32f
    private const val CONTENT_WIDTH = PAGE_WIDTH - MARGIN * 2

    fun export(
        context: Context,
        enrollment: Enrollment,
        studentNameAr: String,
        studentNameFr: String,
        registrationNumber: String,
        transcripts: List<AcademicTranscript>,
        annualSummary: AnnualTranscriptSummary?,
        examResults: List<ExamResult>,
        continuousAssessments: List<ContinuousAssessment>,
        debtsForYear: AcademicYearDebt?,
        institutionLogoBase64: String?
    ): ExportedPdfResult {
        val doc = PdfDocument()
        val accentColor = Color.parseColor("#1B6B4A")
        val softBgColor = Color.parseColor("#EEF6F1")
        val borderColor = Color.parseColor("#CFE0D6")
        val inkColor = Color.parseColor("#14221A")
        val mutedColor = Color.parseColor("#4E6659")
        val warnColor = Color.parseColor("#B45309")
        val warnBg = Color.parseColor("#FEF3C7")
        val dangerColor = Color.parseColor("#BE123C")
        val dangerBg = Color.parseColor("#FFE4E6")

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor
            textSize = 15f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        val subtitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mutedColor
            textSize = 9.5f
            textAlign = Paint.Align.RIGHT
        }
        val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mutedColor
            textSize = 8.5f
            textAlign = Paint.Align.RIGHT
        }
        val valuePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        val headerWhitePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 9f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val cellPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor
            textSize = 8f
            textAlign = Paint.Align.CENTER
        }
        val cellRightPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor
            textSize = 8f
            textAlign = Paint.Align.RIGHT
        }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = borderColor
            strokeWidth = 0.8f
        }

        val logoBitmap: Bitmap? = StudentMediaCache.decodeBitmap(institutionLogoBase64)
        val generatedAt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())

        var pageNumber = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
        var canvas = page.canvas
        var y = MARGIN

        fun finishPageAndStartNext() {
            drawFooter(canvas, pageNumber, generatedAt, mutedColor, borderColor)
            doc.finishPage(page)
            pageNumber++
            page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, pageNumber).create())
            canvas = page.canvas
            y = MARGIN
        }

        fun ensureSpace(heightNeeded: Float) {
            if (y + heightNeeded > PAGE_HEIGHT - 44f) {
                finishPageAndStartNext()
            }
        }

        // --- Header Banner ---
        val headerRect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 72f)
        fillPaint.color = accentColor
        canvas.drawRoundRect(headerRect, 10f, 10f, fillPaint)

        // University logo on left inside banner
        if (logoBitmap != null) {
            val logoBox = RectF(MARGIN + 12f, y + 12f, MARGIN + 60f, y + 60f)
            fillPaint.color = Color.WHITE
            canvas.drawRoundRect(logoBox, 8f, 8f, fillPaint)
            val dst = Rect(
                (logoBox.left + 4f).toInt(),
                (logoBox.top + 4f).toInt(),
                (logoBox.right - 4f).toInt(),
                (logoBox.bottom - 4f).toInt()
            )
            canvas.drawBitmap(logoBitmap, null, dst, Paint(Paint.FILTER_BITMAP_FLAG))
        }

        val rightTextX = PAGE_WIDTH - MARGIN - 16f
        val univAr = enrollment.llEtablissementArabe ?: enrollment.llEtablissementLatin ?: "الجامعة"
        val univFr = enrollment.llEtablissementLatin.orEmpty()
        titlePaint.color = Color.WHITE
        titlePaint.textSize = 14f
        canvas.drawText("كشف النقاط الأكاديمي  •  Relevé de notes", rightTextX, y + 26f, titlePaint)
        subtitlePaint.color = Color.parseColor("#D9F2E4")
        subtitlePaint.textSize = 9.5f
        canvas.drawText(ellipsize(univAr, subtitlePaint, CONTENT_WIDTH - 90f), rightTextX, y + 44f, subtitlePaint)
        if (univFr.isNotBlank() && univFr != univAr) {
            subtitlePaint.textSize = 8f
            canvas.drawText(ellipsize(univFr, subtitlePaint, CONTENT_WIDTH - 90f), rightTextX, y + 59f, subtitlePaint)
        }
        titlePaint.color = inkColor
        subtitlePaint.color = mutedColor
        y += 86f

        // --- Student Metadata Box ---
        val metaRect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 76f)
        fillPaint.color = softBgColor
        canvas.drawRoundRect(metaRect, 8f, 8f, fillPaint)
        canvas.drawRoundRect(metaRect, 8f, 8f, strokePaint)

        val displayName = listOf(studentNameAr, studentNameFr).filter { it.isNotBlank() }.distinct().joinToString("  |  ")
            .ifBlank { "—" }
        val levelText = enrollment.niveauLibelleLongAr ?: enrollment.niveauLibelleLongLt ?: "—"
        val specialtyText = listOfNotNull(
            enrollment.ofLlSpecialiteArabe?.takeIf { it.isNotBlank() } ?: enrollment.ofLlFiliereArabe?.takeIf { it.isNotBlank() },
            enrollment.ofLlDomaineArabe?.takeIf { it.isNotBlank() } ?: enrollment.ofLlDomaine?.takeIf { it.isNotBlank() }
        ).distinct().joinToString(" — ").ifBlank { enrollment.ofLlSpecialite ?: enrollment.ofLlFiliere ?: "—" }

        val colRight = PAGE_WIDTH - MARGIN - 14f
        val colMid = PAGE_WIDTH / 2f - 10f
        canvas.drawText("الاسم الكامل / Étudiant :", colRight, y + 20f, labelPaint)
        canvas.drawText(ellipsize(displayName, valuePaint, 250f), colRight, y + 34f, valuePaint)

        canvas.drawText("رقم التسجيل / Matricule :", colMid, y + 20f, labelPaint)
        canvas.drawText(registrationNumber.ifBlank { "—" }, colMid, y + 34f, valuePaint)

        canvas.drawText("السنة الجامعية / Année : ${enrollment.anneeAcademiqueCode}", colRight, y + 52f, valuePaint)
        canvas.drawText("المستوى / Niveau : ${ellipsize(levelText, valuePaint, 180f)}", colMid, y + 52f, valuePaint)

        canvas.drawText("التخصص / Spécialité : ${ellipsize(specialtyText, subtitlePaint, CONTENT_WIDTH - 36f)}", colRight, y + 67f, subtitlePaint)
        y += 90f

        // --- Column Layout (RTL order from right to left) ---
        // Module (right, wide) | Coef | Credits | TD/TP | Exam | Avg | Status (left)
        val colWidths = floatArrayOf(175f, 44f, 48f, 54f, 54f, 58f, 98f)
        val totalW = colWidths.sum()
        val scale = CONTENT_WIDTH / totalW
        val scaled = colWidths.map { it * scale }
        val headers = listOf("المادة / Module", "المعامل", "الرصيد", "TD/TP", "الامتحان", "المعدل", "الحالة / Statut")

        fun drawTableHeader() {
            ensureSpace(26f)
            val rowTop = y
            fillPaint.color = accentColor
            canvas.drawRect(MARGIN, rowTop, PAGE_WIDTH - MARGIN, rowTop + 22f, fillPaint)
            var rx = PAGE_WIDTH - MARGIN
            headers.forEachIndexed { idx, h ->
                val w = scaled[idx]
                val cx = rx - w / 2f
                canvas.drawText(h, cx, rowTop + 14.5f, headerWhitePaint)
                rx -= w
            }
            y += 22f
        }

        // Lookup helpers for Exam & TD/TP from official lists
        fun findExam(moduleAr: String, moduleFr: String): String {
            val match = examResults.firstOrNull {
                (moduleAr.isNotBlank() && it.mcLibelleAr.equals(moduleAr, ignoreCase = true)) ||
                    (moduleFr.isNotBlank() && it.mcLibelleFr.equals(moduleFr, ignoreCase = true))
            }
            return match?.noteExamen?.rawText ?: "—"
        }

        fun findCc(moduleAr: String, moduleFr: String): String {
            val match = continuousAssessments.firstOrNull {
                (moduleAr.isNotBlank() && it.rattachementMcMcLibelleAr.equals(moduleAr, ignoreCase = true)) ||
                    (moduleFr.isNotBlank() && it.rattachementMcMcLibelleFr.equals(moduleFr, ignoreCase = true))
            }
            return if (match?.absent == true) "غائب" else match?.note?.rawText ?: "—"
        }

        if (transcripts.isEmpty()) {
            ensureSpace(40f)
            val emptyRect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 36f)
            fillPaint.color = softBgColor
            canvas.drawRoundRect(emptyRect, 6f, 6f, fillPaint)
            canvas.drawRoundRect(emptyRect, 6f, 6f, strokePaint)
            cellPaint.textSize = 9.5f
            cellPaint.color = mutedColor
            canvas.drawText("لا توجد كشوف نقاط منشورة رسمياً لهذه السنة الجامعية بعد.", PAGE_WIDTH / 2f, y + 22f, cellPaint)
            cellPaint.color = inkColor
            cellPaint.textSize = 8f
            y += 46f
        } else {
            transcripts.forEach { sem ->
                ensureSpace(58f)
                val semName = sem.periodeLibelleAr.ifBlank { sem.periodeLibelleFr }
                val semAvg = sem.moyenneSemestre?.rawText ?: sem.moyenne?.rawText ?: "—"
                val semCredits = sem.creditAcquis?.rawText ?: "—"

                val semBar = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 22f)
                fillPaint.color = Color.parseColor("#DCECE2")
                canvas.drawRect(semBar, fillPaint)
                canvas.drawRect(semBar, strokePaint)
                valuePaint.color = accentColor
                canvas.drawText(ellipsize(semName, valuePaint, 260f), PAGE_WIDTH - MARGIN - 10f, y + 14.5f, valuePaint)
                cellPaint.color = inkColor
                cellPaint.textAlign = Paint.Align.LEFT
                canvas.drawText("معدل السداسي: $semAvg  |  الرصيد: $semCredits", MARGIN + 10f, y + 14.5f, cellPaint)
                cellPaint.textAlign = Paint.Align.CENTER
                valuePaint.color = inkColor
                y += 22f

                drawTableHeader()

                var rowIndex = 0
                sem.bilanUes.forEach { ue ->
                    // Subtle UE divider row
                    ensureSpace(20f)
                    fillPaint.color = Color.parseColor("#F4F8F5")
                    canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 17f, fillPaint)
                    canvas.drawRect(MARGIN, y, PAGE_WIDTH - MARGIN, y + 17f, strokePaint)
                    val ueName = "${ue.ueLibelleAr.ifBlank { ue.ueLibelleFr }} (${ue.moyenne?.rawText ?: "—"} • ${ue.creditAcquis?.rawText ?: "—"}/${ue.credit?.rawText ?: "—"})"
                    labelPaint.textSize = 7.8f
                    labelPaint.color = accentColor
                    canvas.drawText(ellipsize(ueName, labelPaint, CONTENT_WIDTH - 20f), PAGE_WIDTH - MARGIN - 8f, y + 11.5f, labelPaint)
                    labelPaint.color = mutedColor
                    labelPaint.textSize = 8.5f
                    y += 17f

                    ue.bilanMcs.forEach { mc ->
                        ensureSpace(21f)
                        val rowTop = y
                        fillPaint.color = if (rowIndex % 2 == 0) Color.WHITE else Color.parseColor("#FAFCFB")
                        canvas.drawRect(MARGIN, rowTop, PAGE_WIDTH - MARGIN, rowTop + 19f, fillPaint)
                        canvas.drawRect(MARGIN, rowTop, PAGE_WIDTH - MARGIN, rowTop + 19f, strokePaint)

                        val avgNum = mc.moyenneGenerale?.numericValue
                        val statusText = when {
                            avgNum == null -> "—"
                            avgNum >= 10.0 -> "ناجح / Admis"
                            else -> "مؤجل / Ajourné"
                        }
                        val statusColor = when {
                            avgNum == null -> mutedColor
                            avgNum >= 10.0 -> accentColor
                            else -> warnColor
                        }
                        val modTitle = mc.mcLibelleAr.ifBlank { mc.mcLibelleFr }
                        val values = listOf(
                            modTitle,
                            mc.coefficient?.rawText ?: "—",
                            mc.creditObtenu?.rawText ?: "—",
                            findCc(mc.mcLibelleAr, mc.mcLibelleFr),
                            findExam(mc.mcLibelleAr, mc.mcLibelleFr),
                            mc.moyenneGenerale?.rawText ?: "—",
                            statusText
                        )

                        var rx = PAGE_WIDTH - MARGIN
                        values.forEachIndexed { idx, txt ->
                            val w = scaled[idx]
                            if (idx == 0) {
                                cellRightPaint.color = inkColor
                                canvas.drawText(ellipsize(txt, cellRightPaint, w - 10f), rx - 6f, rowTop + 12.5f, cellRightPaint)
                            } else {
                                cellPaint.color = if (idx == 6) statusColor else inkColor
                                cellPaint.typeface = if (idx == 5 || idx == 6) {
                                    Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                                } else {
                                    Typeface.DEFAULT
                                }
                                canvas.drawText(ellipsize(txt, cellPaint, w - 4f), rx - w / 2f, rowTop + 12.5f, cellPaint)
                            }
                            rx -= w
                        }
                        cellPaint.typeface = Typeface.DEFAULT
                        cellPaint.color = inkColor
                        y += 19f
                        rowIndex++
                    }
                }
                y += 12f
            }
        }

        // --- Annual Summary Box ---
        if (annualSummary != null) {
            ensureSpace(54f)
            val sumRect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 44f)
            fillPaint.color = softBgColor
            canvas.drawRoundRect(sumRect, 8f, 8f, fillPaint)
            canvas.drawRoundRect(sumRect, 8f, 8f, strokePaint)
            val decision = annualSummary.typeDecisionLibelleAr?.takeIf { it.isNotBlank() }
                ?: annualSummary.typeDecisionLibelleFr?.takeIf { it.isNotBlank() }
                ?: "—"
            valuePaint.color = accentColor
            canvas.drawText(
                "المعدل السنوي / Moyenne annuelle: ${annualSummary.moyenne?.rawText ?: "—"}   •   الرصيد المكتسب / Crédits: ${annualSummary.creditAcquis?.rawText ?: "—"}",
                PAGE_WIDTH - MARGIN - 14f,
                y + 18f,
                valuePaint
            )
            valuePaint.color = inkColor
            canvas.drawText(
                "القرار / Décision: ${ellipsize(decision, valuePaint, CONTENT_WIDTH - 36f)}",
                PAGE_WIDTH - MARGIN - 14f,
                y + 34f,
                valuePaint
            )
            y += 56f
        }

        // --- Debts / Retakes Summary ---
        val yearDebts = debtsForYear?.dette.orEmpty()
        if (yearDebts.isNotEmpty()) {
            ensureSpace(44f)
            val boxH = 26f + yearDebts.size.coerceAtMost(8) * 14f
            val debtRect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + boxH)
            fillPaint.color = dangerBg
            canvas.drawRoundRect(debtRect, 8f, 8f, fillPaint)
            strokePaint.color = Color.parseColor("#F5B8C4")
            canvas.drawRoundRect(debtRect, 8f, 8f, strokePaint)
            strokePaint.color = borderColor

            valuePaint.color = dangerColor
            canvas.drawText("الديون والاستدراكات (Dettes / Rattrapage): ${yearDebts.size}", PAGE_WIDTH - MARGIN - 12f, y + 17f, valuePaint)
            valuePaint.color = inkColor
            var dy = y + 31f
            yearDebts.take(8).forEach { d ->
                val name = d.mcAr.ifBlank { d.mcFr }
                val info = "$name — معدل: ${d.m?.rawText ?: "—"} • استدراك: ${d.md?.rawText ?: "—"}"
                subtitlePaint.color = dangerColor
                canvas.drawText(ellipsize(info, subtitlePaint, CONTENT_WIDTH - 24f), PAGE_WIDTH - MARGIN - 12f, dy, subtitlePaint)
                dy += 14f
            }
            subtitlePaint.color = mutedColor
            y += boxH + 10f
        }

        // Unofficial disclaimer line at end
        ensureSpace(22f)
        subtitlePaint.textSize = 7.5f
        subtitlePaint.color = mutedColor
        canvas.drawText(
            "مستند مستخرج عبر تطبيق درجة (Daraja) غير الرسمي اعتماداً على بيانات PROGRES — المرجع المعتمد يبقى المنصة الرسمية.",
            PAGE_WIDTH - MARGIN,
            y + 10f,
            subtitlePaint
        )

        drawFooter(canvas, pageNumber, generatedAt, mutedColor, borderColor)
        doc.finishPage(page)

        val safeYear = enrollment.anneeAcademiqueCode.replace(Regex("[^a-zA-Z0-9_-]"), "_")
        val fileName = "Daraja_Transcript_$safeYear.pdf"

        // Always write a clean FileProvider copy for instant Open/Share
        val shareDir = File(context.filesDir, "pdfs").apply { mkdirs() }
        val shareFile = File(shareDir, fileName)
        FileOutputStream(shareFile).use { fos ->
            doc.writeTo(fos)
        }

        // Also save to Downloads/Daraja/
        val displayPath = saveCopyToDownloads(context, shareFile, fileName)
        doc.close()

        val shareUri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            shareFile
        )

        return ExportedPdfResult(
            fileName = fileName,
            shareUri = shareUri,
            displayPath = displayPath
        )
    }

    private fun drawFooter(
        canvas: Canvas,
        pageNumber: Int,
        generatedAt: String,
        mutedColor: Int,
        borderColor: Int
    ) {
        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColor
            strokeWidth = 0.7f
        }
        val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mutedColor
            textSize = 7.5f
        }
        val fy = PAGE_HEIGHT - 26f
        canvas.drawLine(MARGIN, fy - 10f, PAGE_WIDTH - MARGIN, fy - 10f, linePaint)
        footerPaint.textAlign = Paint.Align.LEFT
        canvas.drawText("Daraja • $generatedAt", MARGIN, fy, footerPaint)
        footerPaint.textAlign = Paint.Align.RIGHT
        canvas.drawText("صفحة $pageNumber", PAGE_WIDTH - MARGIN, fy, footerPaint)
    }

    private fun ellipsize(text: String, paint: TextPaint, maxWidth: Float): String {
        if (maxWidth <= 0f) return ""
        return TextUtils.ellipsize(text, paint, maxWidth, TextUtils.TruncateAt.END).toString()
    }

    private fun saveCopyToDownloads(context: Context, sourceFile: File, fileName: String): String {
        return try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, fileName)
                    put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
                    put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/Daraja")
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                if (uri != null) {
                    resolver.openOutputStream(uri)?.use { out ->
                        sourceFile.inputStream().use { inp -> inp.copyTo(out) }
                    }
                    values.clear()
                    values.put(MediaStore.Downloads.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                }
                "Downloads/Daraja/$fileName"
            } else {
                val extDir = File(
                    context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS),
                    "Daraja"
                ).apply { mkdirs() }
                val dest = File(extDir, fileName)
                sourceFile.copyTo(dest, overwrite = true)
                dest.absolutePath
            }
        } catch (_: Exception) {
            sourceFile.name
        }
    }

    fun openPdfIntent(context: Context, uri: Uri) {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/pdf")
            clipData = android.content.ClipData.newRawUri("PDF", uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(intent, "فتح ملف PDF").apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(chooser) }
    }

    fun sharePdfIntent(context: Context, uri: Uri, fileName: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, fileName)
            clipData = android.content.ClipData.newRawUri(fileName, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(intent, "مشاركة ملف PDF").apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(chooser) }
    }
}
