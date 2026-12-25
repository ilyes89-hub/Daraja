package com.example.pdf

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.TextPaint
import android.text.TextUtils
import androidx.core.content.FileProvider
import com.example.api.Enrollment
import com.example.api.StudentBasicInfo
import com.example.api.StudentDetailedInfo
import com.example.network.StudentMediaCache
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Generates a crisp A4 School / Enrollment Certificate PDF (`شهادة التسجيل / شهادة مدرسية`)
 * strictly from live official PROGRES/WebEtu account records using built-in Android `PdfDocument`.
 * Zero external PDF libraries. Never fabricates missing fields or official stamps.
 */
object EnrollmentCertificatePdfExporter {
    private const val PAGE_WIDTH = 595 // A4 @ 72 DPI
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 36f
    private const val CONTENT_WIDTH = PAGE_WIDTH - MARGIN * 2

    fun export(
        context: Context,
        enrollment: Enrollment,
        basicInfo: StudentBasicInfo?,
        detailedInfo: StudentDetailedInfo?,
        studentPhotoBase64: String?,
        institutionLogoBase64: String?
    ): ExportedPdfResult {
        val doc = PdfDocument()
        val accentColor = Color.parseColor("#1B6B4A")
        val accentLight = Color.parseColor("#E6F4EC")
        val borderColor = Color.parseColor("#C7DBD0")
        val inkColor = Color.parseColor("#14221A")
        val mutedColor = Color.parseColor("#4E6659")

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = borderColor
            strokeWidth = 1f
        }
        val titleCenterPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 18f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val subCenterPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#D8F3E5")
            textSize = 10f
            textAlign = Paint.Align.CENTER
        }
        val sectionTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            textSize = 11.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        val labelPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mutedColor
            textSize = 9.5f
            textAlign = Paint.Align.RIGHT
        }
        val valuePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor
            textSize = 10.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        val valueLeftPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.LEFT
        }
        val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mutedColor
            textSize = 8f
            textAlign = Paint.Align.CENTER
        }

        val page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create())
        val canvas = page.canvas

        // Outer subtle document frame
        val frameRect = RectF(20f, 20f, PAGE_WIDTH - 20f, PAGE_HEIGHT - 20f)
        strokePaint.color = borderColor
        strokePaint.strokeWidth = 1.2f
        canvas.drawRoundRect(frameRect, 12f, 12f, strokePaint)

        var y = MARGIN

        // Header banner
        val bannerRect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 106f)
        fillPaint.color = accentColor
        canvas.drawRoundRect(bannerRect, 12f, 12f, fillPaint)

        val univAr = enrollment.llEtablissementArabe?.takeIf { it.isNotBlank() }
        val univFr = enrollment.llEtablissementLatin?.takeIf { it.isNotBlank() }

        // Logo inside left side of banner
        val logoBitmap: Bitmap? = StudentMediaCache.decodeBitmap(institutionLogoBase64)
        if (logoBitmap != null) {
            val logoBox = RectF(MARGIN + 14f, y + 21f, MARGIN + 78f, y + 85f)
            fillPaint.color = Color.WHITE
            canvas.drawRoundRect(logoBox, 10f, 10f, fillPaint)
            val dst = Rect(
                (logoBox.left + 5f).toInt(),
                (logoBox.top + 5f).toInt(),
                (logoBox.right - 5f).toInt(),
                (logoBox.bottom - 5f).toInt()
            )
            canvas.drawBitmap(logoBitmap, null, dst, Paint(Paint.FILTER_BITMAP_FLAG))
        }

        // Student photo inside right side of banner
        val photoBitmap: Bitmap? = StudentMediaCache.decodeBitmap(studentPhotoBase64)
        if (photoBitmap != null) {
            val photoBox = RectF(PAGE_WIDTH - MARGIN - 74f, y + 18f, PAGE_WIDTH - MARGIN - 14f, y + 88f)
            fillPaint.color = Color.WHITE
            canvas.drawRoundRect(photoBox, 10f, 10f, fillPaint)
            val dst = Rect(
                (photoBox.left + 3f).toInt(),
                (photoBox.top + 3f).toInt(),
                (photoBox.right - 3f).toInt(),
                (photoBox.bottom - 3f).toInt()
            )
            canvas.drawBitmap(photoBitmap, null, dst, Paint(Paint.FILTER_BITMAP_FLAG))
        }

        val centerX = PAGE_WIDTH / 2f
        val centerMaxWidth = CONTENT_WIDTH - 170f
        canvas.drawText("شهادة التسجيل الجامعي", centerX, y + 36f, titleCenterPaint)
        subCenterPaint.textSize = 10.5f
        canvas.drawText("CERTIFICAT DE SCOLARITÉ • ENROLLMENT SUMMARY", centerX, y + 54f, subCenterPaint)
        if (univAr != null) {
            subCenterPaint.textSize = 9.5f
            canvas.drawText(ellipsize(univAr, subCenterPaint, centerMaxWidth), centerX, y + 73f, subCenterPaint)
        }
        if (univFr != null && univFr != univAr) {
            subCenterPaint.textSize = 8.2f
            canvas.drawText(ellipsize(univFr, subCenterPaint, centerMaxWidth), centerX, y + 88f, subCenterPaint)
        }

        y += 126f

        // Academic Year Pill
        val yearCode = enrollment.anneeAcademiqueCode.ifBlank { "—" }
        val pillRect = RectF(centerX - 105f, y, centerX + 105f, y + 32f)
        fillPaint.color = accentLight
        canvas.drawRoundRect(pillRect, 16f, 16f, fillPaint)
        strokePaint.color = accentColor
        strokePaint.strokeWidth = 1f
        canvas.drawRoundRect(pillRect, 16f, 16f, strokePaint)
        val pillTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            textSize = 11f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("السنة الجامعية: $yearCode", centerX, y + 20f, pillTextPaint)

        y += 50f

        // Resolve strictly live official fields (never fabricate missing values)
        val fullNameAr = listOfNotNull(
            basicInfo?.prenomArabe?.takeIf { it.isNotBlank() } ?: detailedInfo?.individuPrenomArabe?.takeIf { it.isNotBlank() },
            basicInfo?.nomArabe?.takeIf { it.isNotBlank() } ?: detailedInfo?.individuNomArabe?.takeIf { it.isNotBlank() }
        ).joinToString(" ").trim()
        val fullNameFr = listOfNotNull(
            basicInfo?.prenomLatin?.takeIf { it.isNotBlank() } ?: detailedInfo?.individuPrenomLatin?.takeIf { it.isNotBlank() },
            basicInfo?.nomLatin?.takeIf { it.isNotBlank() } ?: detailedInfo?.individuNomLatin?.takeIf { it.isNotBlank() }
        ).joinToString(" ").trim()
        val regNumber = enrollment.numeroInscription?.takeIf { it.isNotBlank() }
            ?: detailedInfo?.numeroInscription?.takeIf { it.isNotBlank() }
        val birthDate = basicInfo?.dateNaissance?.takeIf { it.isNotBlank() }?.take(10)
        val birthPlaceAr = basicInfo?.lieuNaissanceArabe?.takeIf { it.isNotBlank() }
        val birthPlaceFr = basicInfo?.lieuNaissance?.takeIf { it.isNotBlank() }

        // Section 1: Student Identity
        y = drawSectionBox(
            canvas = canvas,
            y = y,
            title = "المعلومات الشخصية للطالب (Identité de l'étudiant)",
            rows = listOfNotNull(
                fullNameAr.takeIf { it.isNotBlank() }?.let { Triple("الاسم واللقب (AR)", it, null) },
                fullNameFr.takeIf { it.isNotBlank() }?.let { Triple("Nom & Prénom (FR)", null, it) },
                regNumber?.let { Triple("رقم التسجيل / Matricule", it, null) },
                birthDate?.let { Triple("تاريخ الميلاد / Date de naissance", it, null) },
                (birthPlaceAr ?: birthPlaceFr)?.let {
                    Triple("مكان الميلاد / Lieu de naissance", it, if (birthPlaceAr != null && birthPlaceFr != null && birthPlaceFr != birthPlaceAr) birthPlaceFr else null)
                }
            ),
            accentColor = accentColor,
            accentLight = accentLight,
            borderColor = borderColor,
            sectionTitlePaint = sectionTitlePaint,
            labelPaint = labelPaint,
            valuePaint = valuePaint,
            valueLeftPaint = valueLeftPaint,
            fillPaint = fillPaint,
            strokePaint = strokePaint
        )

        y += 20f

        // Section 2: Academic Registration Details
        val levelAr = enrollment.niveauLibelleLongAr?.takeIf { it.isNotBlank() }
        val levelFr = enrollment.niveauLibelleLongLt?.takeIf { it.isNotBlank() }
        val cycleAr = enrollment.refLibelleCycleAr?.takeIf { it.isNotBlank() }
        val cycleFr = enrollment.refLibelleCycle?.takeIf { it.isNotBlank() }
        val domainAr = enrollment.ofLlDomaineArabe?.takeIf { it.isNotBlank() }
        val domainFr = enrollment.ofLlDomaine?.takeIf { it.isNotBlank() }
        val filiereAr = enrollment.ofLlFiliereArabe?.takeIf { it.isNotBlank() }
        val filiereFr = enrollment.ofLlFiliere?.takeIf { it.isNotBlank() }
        val specAr = enrollment.ofLlSpecialiteArabe?.takeIf { it.isNotBlank() }
        val specFr = enrollment.ofLlSpecialite?.takeIf { it.isNotBlank() }

        y = drawSectionBox(
            canvas = canvas,
            y = y,
            title = "تفاصيل التسجيل البيداغوجي (Inscription pédagogique)",
            rows = listOfNotNull(
                (univAr ?: univFr)?.let { Triple("المؤسسة الجامعية / Établissement", it, if (univAr != null && univFr != null && univFr != univAr) univFr else null) },
                (cycleAr ?: cycleFr)?.let { Triple("الطور / Cycle", it, if (cycleAr != null && cycleFr != null && cycleFr != cycleAr) cycleFr else null) },
                (levelAr ?: levelFr)?.let { Triple("المستوى / Niveau", it, if (levelAr != null && levelFr != null && levelFr != levelAr) levelFr else null) },
                (domainAr ?: domainFr)?.let { Triple("الميدان / Domaine", it, if (domainAr != null && domainFr != null && domainFr != domainAr) domainFr else null) },
                (filiereAr ?: filiereFr)?.let { Triple("الشعبة / Filière", it, if (filiereAr != null && filiereFr != null && filiereFr != filiereAr) filiereFr else null) },
                (specAr ?: specFr)?.let { Triple("التخصص / Spécialité", it, if (specAr != null && specFr != null && specFr != specAr) specFr else null) },
                Triple("السنة الجامعية / Année académique", yearCode, null)
            ),
            accentColor = accentColor,
            accentLight = accentLight,
            borderColor = borderColor,
            sectionTitlePaint = sectionTitlePaint,
            labelPaint = labelPaint,
            valuePaint = valuePaint,
            valueLeftPaint = valueLeftPaint,
            fillPaint = fillPaint,
            strokePaint = strokePaint
        )

        y += 28f

        // Metadata line (generation timestamp)
        val generatedDate = SimpleDateFormat("yyyy-MM-dd • HH:mm", Locale.US).format(Date())
        val metaRect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + 48f)
        fillPaint.color = accentLight
        canvas.drawRoundRect(metaRect, 10f, 10f, fillPaint)
        strokePaint.color = borderColor
        strokePaint.strokeWidth = 0.8f
        canvas.drawRoundRect(metaRect, 10f, 10f, strokePaint)
        val metaTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkColor
            textSize = 9.5f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            "تاريخ استخراج الوثيقة: $generatedDate",
            centerX,
            y + 21f,
            metaTextPaint
        )
        val metaSubPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = mutedColor
            textSize = 8.2f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            "وثيقة معلوماتية مستخرجة مباشرة من سجلات حساب الطالب الحية على PROGRES",
            centerX,
            y + 37f,
            metaSubPaint
        )

        // Discreet Footer
        val dividerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = borderColor
            strokeWidth = 0.8f
        }
        canvas.drawLine(MARGIN, PAGE_HEIGHT - 54f, PAGE_WIDTH - MARGIN, PAGE_HEIGHT - 54f, dividerPaint)
        canvas.drawText(
            "درجة | Daraja — نسخة رقمية للعرض والمراجعة مستندة إلى بيانات حساب PROGRES الرسمية.",
            centerX,
            PAGE_HEIGHT - 40f,
            footerPaint
        )
        canvas.drawText(
            "هذه الوثيقة لا تُغني عن النسخة المختومة الصادرة عن مصالح الجامعة عند الطلب الإداري.",
            centerX,
            PAGE_HEIGHT - 28f,
            footerPaint
        )

        doc.finishPage(page)

        val safeYear = yearCode.replace(Regex("[^A-Za-z0-9_-]"), "_")
        val fileName = "Daraja_Certificate_$safeYear.pdf"
        val shareFile = File(File(context.cacheDir, "exports").apply { mkdirs() }, fileName)
        FileOutputStream(shareFile).use { out ->
            doc.writeTo(out)
        }
        doc.close()

        var displayPath = "Cache/${shareFile.name}"
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching {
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
                        shareFile.inputStream().use { inp -> inp.copyTo(out) }
                    }
                    values.clear()
                    values.put(MediaStore.Downloads.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                    displayPath = "Downloads/Daraja/$fileName"
                }
            }
        } else {
            runCatching {
                val downloadsDir = File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), "Daraja")
                downloadsDir.mkdirs()
                val outFile = File(downloadsDir, fileName)
                shareFile.copyTo(outFile, overwrite = true)
                displayPath = outFile.absolutePath
            }
        }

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

    private fun drawSectionBox(
        canvas: Canvas,
        y: Float,
        title: String,
        rows: List<Triple<String, String?, String?>>,
        accentColor: Int,
        accentLight: Int,
        borderColor: Int,
        sectionTitlePaint: TextPaint,
        labelPaint: TextPaint,
        valuePaint: TextPaint,
        valueLeftPaint: TextPaint,
        fillPaint: Paint,
        strokePaint: Paint
    ): Float {
        val headerHeight = 28f
        val rowHeight = 28f
        val safeRows = if (rows.isEmpty()) listOf(Triple("الحالة", "لا توجد بيانات إضافية مسجلة", null)) else rows
        val totalHeight = headerHeight + safeRows.size * rowHeight + 8f

        val boxRect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + totalHeight)
        fillPaint.color = Color.WHITE
        canvas.drawRoundRect(boxRect, 10f, 10f, fillPaint)
        strokePaint.color = borderColor
        strokePaint.strokeWidth = 0.9f
        canvas.drawRoundRect(boxRect, 10f, 10f, strokePaint)

        // Header strip
        val hdrRect = RectF(MARGIN, y, PAGE_WIDTH - MARGIN, y + headerHeight)
        fillPaint.color = accentLight
        canvas.drawRoundRect(hdrRect, 10f, 10f, fillPaint)
        canvas.drawText(title, PAGE_WIDTH - MARGIN - 14f, y + 18f, sectionTitlePaint)

        val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E5EFE9")
            strokeWidth = 0.7f
        }

        var rowY = y + headerHeight + 4f
        safeRows.forEachIndexed { idx, (label, valAr, valFr) ->
            if (idx > 0) {
                canvas.drawLine(MARGIN + 12f, rowY - 2f, PAGE_WIDTH - MARGIN - 12f, rowY - 2f, linePaint)
            }
            val rightX = PAGE_WIDTH - MARGIN - 14f
            canvas.drawText(ellipsize(label, labelPaint, 165f), rightX, rowY + 15f, labelPaint)
            if (valAr != null) {
                canvas.drawText(ellipsize(valAr, valuePaint, CONTENT_WIDTH - 195f), rightX - 170f, rowY + 15f, valuePaint)
            }
            if (valFr != null) {
                canvas.drawText(ellipsize(valFr, valueLeftPaint, 175f), MARGIN + 14f, rowY + 15f, valueLeftPaint)
            }
            rowY += rowHeight
        }

        // Accent left vertical bar inside header
        fillPaint.color = accentColor
        canvas.drawRoundRect(RectF(PAGE_WIDTH - MARGIN - 5f, y + 6f, PAGE_WIDTH - MARGIN - 2f, y + headerHeight - 6f), 2f, 2f, fillPaint)

        return y + totalHeight
    }

    private fun ellipsize(text: String, paint: TextPaint, maxWidth: Float): String {
        if (text.isBlank()) return ""
        return TextUtils.ellipsize(text, paint, maxWidth, TextUtils.TruncateAt.END).toString()
    }
}
