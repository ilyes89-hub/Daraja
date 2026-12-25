package com.example.pdf

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.text.TextPaint
import android.text.TextUtils
import androidx.core.content.FileProvider
import com.example.R
import com.example.api.AccommodationInfo
import com.example.api.ProgresEndpoints
import com.example.api.TransportStatus
import com.example.i18n.AppLanguage
import com.example.network.StudentMediaCache
import com.example.ui.components.QrCodeGenerator
import com.example.ui.screens.cardStringsFor
import com.example.viewmodel.DarajaUiState
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Built-in Android [PdfDocument] exporter for the student's live official cards
 * (Student, Residence if accepted, and Transport). Zero external PDF dependencies.
 */
object CardPdfExporter {
    private const val PAGE_WIDTH = 595 // A4 @ 72 DPI
    private const val PAGE_HEIGHT = 842

    private const val CARD_W = 420f
    private const val CARD_H = CARD_W / 1.586f // Exact ID-1 aspect ratio

    fun exportCards(
        context: Context,
        uiState: DarajaUiState,
        lang: AppLanguage,
        acceptedResidence: AccommodationInfo?,
        activeTransport: TransportStatus?,
        hasTransportCard: Boolean
    ): ExportedPdfResult {
        val doc = PdfDocument()
        val page = doc.startPage(PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create())
        val canvas = page.canvas

        // Clean paper background
        canvas.drawColor(Color.WHITE)

        val cs = cardStringsFor(lang)
        val isRtl = lang == AppLanguage.ARABIC

        val basic = uiState.basicInfo
        val detailed = uiState.detailedInfo
        val enroll = uiState.selectedEnrollment
        val uuid = uiState.studentUuid.orEmpty()

        val regNum = detailed?.numeroInscription ?: enroll?.numeroInscription ?: "—"
        val academicYear = enroll?.anneeAcademiqueCode
            ?: acceptedResidence?.anneeAcademiqueCode
            ?: activeTransport?.anneeAcademiqueCode
            ?: uiState.currentAcademicYear?.code
            ?: "—"

        val lastNameAr = basic?.nomArabe ?: detailed?.individuNomArabe ?: "—"
        val firstNameAr = basic?.prenomArabe ?: detailed?.individuPrenomArabe ?: "—"
        val lastNameLt = basic?.nomLatin ?: detailed?.individuNomLatin ?: ""
        val firstNameLt = basic?.prenomLatin ?: detailed?.individuPrenomLatin ?: ""
        val latinFullName = listOf(lastNameLt, firstNameLt).filter { it.isNotBlank() }.joinToString(" ").ifBlank { "—" }

        val birthDate = basic?.dateNaissance.orEmpty()
        val birthPlace = if (isRtl) {
            basic?.lieuNaissanceArabe ?: basic?.lieuNaissance
        } else {
            basic?.lieuNaissance ?: basic?.lieuNaissanceArabe
        }.orEmpty()
        val dobPlace = listOf(birthDate, birthPlace).filter { it.isNotBlank() }.joinToString(" ").ifBlank { "—" }

        val univName = if (isRtl) {
            enroll?.llEtablissementArabe ?: enroll?.llEtablissementLatin
        } else {
            enroll?.llEtablissementLatin ?: enroll?.llEtablissementArabe
        } ?: "—"

        val fieldName = if (isRtl) {
            enroll?.ofLlDomaineArabe ?: enroll?.ofLlDomaine
        } else {
            enroll?.ofLlDomaine ?: enroll?.ofLlDomaineArabe
        } ?: "—"

        val branchName = if (isRtl) {
            enroll?.ofLlFiliereArabe ?: enroll?.ofLlFiliere
        } else {
            enroll?.ofLlFiliere ?: enroll?.ofLlFiliereArabe
        } ?: "—"

        val levelName = if (isRtl) {
            detailed?.niveauLibelleLongAr ?: enroll?.niveauLibelleLongAr
        } else {
            detailed?.niveauLibelleLongLt ?: enroll?.niveauLibelleLongLt
        } ?: "—"

        val photoBitmap = StudentMediaCache.decodeBitmap(uiState.profileImageBase64)
        val uniLogoBitmap = StudentMediaCache.decodeBitmap(uiState.institutionLogoBase64)
        val onouBitmap = runCatching {
            BitmapFactory.decodeResource(context.resources, R.drawable.logo_onou)
        }.getOrNull()

        // Page title header
        val headerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 14f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#047857")
            textSize = 9.5f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(cs.appTitle, PAGE_WIDTH / 2f, 34f, headerPaint)
        canvas.drawText("${cs.academicYearPrefix} $academicYear", PAGE_WIDTH / 2f, 49f, subPaint)

        val cards = mutableListOf<Triple<String, String, List<Pair<String, String>>>>()
        val isStudentYearValid = if (enroll == null || uiState.currentAcademicYear == null) true
        else enroll.anneeAcademiqueId == uiState.currentAcademicYear.id ||
            enroll.anneeAcademiqueCode == uiState.currentAcademicYear.code

        // 1. Student card
        cards.add(
            Triple(
                "STUDENT",
                if (uuid.isNotBlank()) ProgresEndpoints.inscriptionQrUrl(uuid) else "",
                listOf(
                    cs.lblLast to (if (isRtl) lastNameAr else lastNameLt.ifBlank { lastNameAr }),
                    cs.lblFirst to (if (isRtl) firstNameAr else firstNameLt.ifBlank { firstNameAr }),
                    cs.lblDob to dobPlace,
                    cs.lblField to fieldName,
                    cs.lblBranch to branchName,
                    cs.lblLevel to levelName
                )
            )
        )

        // 2. Residence card (if accepted)
        if (acceptedResidence != null) {
            val resName = if (isRtl) {
                acceptedResidence.residenceLabelAr ?: acceptedResidence.residenceLabelFr
            } else {
                acceptedResidence.residenceLabelFr ?: acceptedResidence.residenceLabelAr
            } ?: acceptedResidence.residenceCode ?: "—"
            val pavRoom = listOfNotNull(acceptedResidence.pavillon, acceptedResidence.chambre)
                .filter { it.isNotBlank() }
                .joinToString(" / ")
                .ifBlank { "—" }
            cards.add(
                Triple(
                    "RESIDENCE",
                    if (uuid.isNotBlank()) ProgresEndpoints.hebergementQrUrl(uuid) else "",
                    listOf(
                        cs.lblLast to (if (isRtl) lastNameAr else lastNameLt.ifBlank { lastNameAr }),
                        cs.lblFirst to (if (isRtl) firstNameAr else firstNameLt.ifBlank { firstNameAr }),
                        cs.lblDob to dobPlace,
                        cs.lblResidence to resName,
                        cs.lblRoom to pavRoom
                    )
                )
            )
        }

        // 3. Transport card (when available / shown)
        if (hasTransportCard) {
            val isPaid = detailed?.transportPaye == true || activeTransport?.paid == true || activeTransport?.accepted == true
            val wilaya = if (isRtl) {
                activeTransport?.wilayaLabelAr ?: activeTransport?.wilayaLabelFr
            } else {
                activeTransport?.wilayaLabelFr ?: activeTransport?.wilayaLabelAr
            }
            val transportRows = buildList {
                add(cs.lblLast to (if (isRtl) lastNameAr else lastNameLt.ifBlank { lastNameAr }))
                add(cs.lblFirst to (if (isRtl) firstNameAr else firstNameLt.ifBlank { firstNameAr }))
                add(cs.lblDob to dobPlace)
                if (!wilaya.isNullOrBlank()) {
                    add(cs.lblWilaya to wilaya)
                }
                add(
                    cs.lblStatus to if (isPaid) "${cs.transportActive} $academicYear" else cs.transportInactive
                )
            }
            cards.add(
                Triple(
                    "TRANSPORT",
                    if (uuid.isNotBlank()) ProgresEndpoints.transportQrUrl(uuid) else "",
                    transportRows
                )
            )
        }

        val availableHeight = PAGE_HEIGHT - 108f
        val gap = if (cards.size >= 3) 14f else 22f
        val scale = if (cards.size >= 3) {
            ((availableHeight - gap * (cards.size - 1)) / (CARD_H * cards.size)).coerceAtMost(1f)
        } else {
            1f
        }
        val drawnW = CARD_W * scale
        val drawnH = CARD_H * scale
        var y = 66f

        cards.forEach { (kind, qrUrl, rows) ->
            val cardLeft = (PAGE_WIDTH - drawnW) / 2f
            canvas.save()
            canvas.translate(cardLeft, y)
            canvas.scale(scale, scale)
            drawOfficialCard(
                canvas = canvas,
                kind = kind,
                isRtl = isRtl,
                republic = cs.republic,
                ministry = cs.ministry,
                orgLine = if (kind == "STUDENT") univName else cs.douName,
                title = when (kind) {
                    "RESIDENCE" -> cs.residenceCardTitle
                    "TRANSPORT" -> cs.transportCardTitle
                    else -> cs.studentCardTitle
                },
                academicYearVert = "${cs.academicYearPrefix} $academicYear",
                regNum = regNum,
                latinName = latinFullName,
                rows = rows,
                photo = photoBitmap,
                emblem = if (kind == "STUDENT") uniLogoBitmap else onouBitmap,
                qrUrl = qrUrl,
                qrColor = if (isStudentYearValid) Color.parseColor("#0F1F18") else Color.parseColor("#DC2626")
            )
            canvas.restore()
            y += drawnH + gap
        }

        val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())
        val footerPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 7.5f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("Daraja • $stamp • $regNum", PAGE_WIDTH / 2f, PAGE_HEIGHT - 18f, footerPaint)

        doc.finishPage(page)

        val safeReg = regNum.replace(Regex("[^a-zA-Z0-9_-]"), "_").ifBlank { "student" }
        val fileName = "Daraja_Cards_$safeReg.pdf"

        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val shareFile = File(exportDir, fileName)
        FileOutputStream(shareFile).use { fos -> doc.writeTo(fos) }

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

    private fun drawOfficialCard(
        canvas: Canvas,
        kind: String,
        isRtl: Boolean,
        republic: String,
        ministry: String,
        orgLine: String,
        title: String,
        academicYearVert: String,
        regNum: String,
        latinName: String,
        rows: List<Pair<String, String>>,
        photo: Bitmap?,
        emblem: Bitmap?,
        qrUrl: String,
        qrColor: Int
    ) {
        val rect = RectF(0f, 0f, CARD_W, CARD_H)
        val radius = 18f
        val clipPath = Path().apply { addRoundRect(rect, radius, radius, Path.Direction.CW) }

        canvas.save()
        canvas.clipPath(clipPath)

        // Base paper color
        canvas.drawColor(Color.parseColor("#FBFCFD"))

        // Subtle guilloché concentric arcs
        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = Color.argb(10, 5, 150, 105)
            strokeWidth = 0.8f
        }
        var r = 12f
        while (r < CARD_W) {
            canvas.drawCircle(CARD_W * 0.30f, CARD_H * 0.50f, r, ringPaint)
            r += 10f
        }

        // Security diagonal lines
        val hatchPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(7, 16, 185, 129)
            strokeWidth = 0.8f
        }
        var d = -CARD_H
        while (d < CARD_W + CARD_H) {
            canvas.drawLine(d, 0f, d + CARD_H, CARD_H, hatchPaint)
            d += 8f
        }

        // Leading green wavy ribbon
        val ribbonW = 34f
        val ribbonLeft = if (isRtl) CARD_W - ribbonW else 0f
        val ribbonPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                ribbonLeft, 0f, ribbonLeft, CARD_H,
                intArrayOf(Color.parseColor("#ECFDF5"), Color.parseColor("#F0FDFA"), Color.parseColor("#ECFDF5")),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(ribbonLeft, 0f, ribbonLeft + ribbonW, CARD_H, ribbonPaint)

        // Double wavy emerald Bezier lines inside ribbon
        val waveX = if (isRtl) ribbonLeft + 6f else ribbonLeft + ribbonW - 11f
        val waveSolid = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = Color.parseColor("#059669")
            strokeWidth = 1.1f
        }
        val waveDash = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = Color.parseColor("#047857")
            strokeWidth = 0.9f
            pathEffect = DashPathEffect(floatArrayOf(2.5f, 1.5f), 0f)
        }
        val p1 = Path()
        val p2 = Path()
        var wy = 0f
        p1.moveTo(waveX + 2f, 0f)
        p2.moveTo(waveX + 6f, 0f)
        while (wy < CARD_H) {
            p1.cubicTo(waveX - 1f, wy + 6f, waveX + 5f, wy + 6f, waveX + 2f, wy + 12f)
            p2.cubicTo(waveX + 3f, wy + 6f, waveX + 9f, wy + 6f, waveX + 6f, wy + 12f)
            wy += 12f
        }
        canvas.drawPath(p1, waveSolid)
        canvas.drawPath(p2, waveDash)

        // Vertical text inside ribbon
        val vertYearPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#022C22")
            textSize = 6.8f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val vertIdPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#334155")
            textSize = 6f
            typeface = Typeface.MONOSPACE
            textAlign = Paint.Align.CENTER
        }
        val textCenterX = if (isRtl) ribbonLeft + ribbonW * 0.68f else ribbonLeft + ribbonW * 0.34f
        canvas.save()
        canvas.translate(textCenterX, CARD_H * 0.28f)
        canvas.rotate(-90f)
        canvas.drawText(ellipsize(academicYearVert, vertYearPaint, 108f), 0f, 2f, vertYearPaint)
        canvas.restore()

        canvas.save()
        canvas.translate(textCenterX, CARD_H * 0.72f)
        canvas.rotate(-90f)
        canvas.drawText(ellipsize(regNum, vertIdPaint, 108f), 0f, 2f, vertIdPaint)
        canvas.restore()

        // Inner card area bounds
        val innerLeft = if (isRtl) 16f else ribbonW + 14f
        val innerRight = if (isRtl) CARD_W - ribbonW - 14f else CARD_W - 16f
        val innerWidth = innerRight - innerLeft
        val textAlign = if (isRtl) Paint.Align.RIGHT else Paint.Align.LEFT
        val textAnchor = if (isRtl) innerRight else innerLeft

        // Emblem on trailing edge
        val emblemSize = 40f
        val emblemLeft = if (isRtl) innerLeft else innerRight - emblemSize
        val emblemRect = RectF(emblemLeft, 12f, emblemLeft + emblemSize, 12f + emblemSize)
        val emblemBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        canvas.drawOval(emblemRect, emblemBg)
        val emblemBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = Color.argb(55, if (kind == "STUDENT") 30 else 5, if (kind == "STUDENT") 58 else 150, if (kind == "STUDENT") 138 else 105)
            strokeWidth = 1f
        }
        canvas.drawOval(emblemRect, emblemBorder)
        if (emblem != null) {
            val inset = 4f
            val dst = RectF(emblemRect.left + inset, emblemRect.top + inset, emblemRect.right - inset, emblemRect.bottom - inset)
            canvas.drawBitmap(emblem, null, dst, Paint(Paint.FILTER_BITMAP_FLAG))
        }

        // Header text
        val microPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 6.8f
            this.textAlign = textAlign
        }
        val orgPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor(if (kind == "STUDENT") "#1E3A8A" else "#064E3B")
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            this.textAlign = textAlign
        }
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 16.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            this.textAlign = textAlign
        }
        val headerTextMaxW = innerWidth - emblemSize - 10f
        canvas.drawText(ellipsize(republic, microPaint, headerTextMaxW), textAnchor, 20f, microPaint)
        canvas.drawText(ellipsize(ministry, microPaint, headerTextMaxW), textAnchor, 30f, microPaint)
        canvas.drawText(ellipsize(orgLine, orgPaint, headerTextMaxW), textAnchor, 43f, orgPaint)
        canvas.drawText(ellipsize(title, titlePaint, headerTextMaxW), textAnchor, 62f, titlePaint)

        // Header divider
        val divPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(40, 4, 120, 87)
            strokeWidth = 0.8f
        }
        canvas.drawLine(innerLeft, 69f, innerRight, 69f, divPaint)

        // Student photo frame
        val photoW = 70f
        val photoH = 88f
        val photoTop = 86f
        val photoLeft = if (isRtl) innerRight - photoW else innerLeft
        val photoRect = RectF(photoLeft, photoTop, photoLeft + photoW, photoTop + photoH)
        val photoBg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#E2E8F0") }
        canvas.drawRoundRect(photoRect, 10f, 10f, photoBg)
        if (photo != null) {
            val photoClip = Path().apply { addRoundRect(photoRect, 10f, 10f, Path.Direction.CW) }
            canvas.save()
            canvas.clipPath(photoClip)
            val srcRatio = photo.width.toFloat() / photo.height.toFloat().coerceAtLeast(1f)
            val dstRatio = photoW / photoH
            val dst = if (srcRatio > dstRatio) {
                val scaledW = photoH * srcRatio
                val dx = (scaledW - photoW) / 2f
                RectF(photoLeft - dx, photoTop, photoLeft + scaledW - dx, photoTop + photoH)
            } else {
                val scaledH = photoW / srcRatio
                val dy = (scaledH - photoH) / 2f
                RectF(photoLeft, photoTop - dy, photoLeft + photoW, photoTop + scaledH - dy)
            }
            canvas.drawBitmap(photo, null, dst, Paint(Paint.FILTER_BITMAP_FLAG))
            canvas.restore()
        }
        val photoStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = Color.WHITE
            strokeWidth = 2f
        }
        canvas.drawRoundRect(photoRect, 10f, 10f, photoStroke)

        // Metadata rows
        val lblPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 8f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            this.textAlign = textAlign
        }
        val valPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 8.8f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            this.textAlign = textAlign
        }
        val metaAnchor = if (isRtl) photoLeft - 12f else photoLeft + photoW + 12f
        val metaMaxW = innerWidth - photoW - 14f
        var my = 97f
        val rowStep = if (rows.size >= 6) 17.5f else 20f
        rows.forEach { (label, value) ->
            val combined = "$label $value"
            val labelW = lblPaint.measureText("$label ")
            canvas.drawText(ellipsize(label, lblPaint, metaMaxW * 0.45f), metaAnchor, my, lblPaint)
            val valX = if (isRtl) metaAnchor - labelW.coerceAtMost(metaMaxW * 0.45f) else metaAnchor + labelW.coerceAtMost(metaMaxW * 0.45f)
            canvas.drawText(ellipsize(value, valPaint, (metaMaxW - labelW).coerceAtLeast(40f)), valX, my, valPaint)
            if (combined.isNotEmpty()) my += rowStep
        }

        // Footer divider
        val footerTop = CARD_H - 58f
        canvas.drawLine(innerLeft, footerTop, innerRight, footerTop, divPaint)

        // Latin name & monospace ID
        val latinPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#0F172A")
            textSize = 11f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            this.textAlign = textAlign
        }
        val idPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#047857")
            textSize = 7.6f
            typeface = Typeface.MONOSPACE
            this.textAlign = textAlign
        }
        val qrSize = 44f
        val qrLeft = if (isRtl) innerLeft else innerRight - qrSize
        val qrTop = CARD_H - qrSize - 8f
        canvas.drawText(ellipsize(latinName, latinPaint, innerWidth - qrSize - 12f), textAnchor, CARD_H - 30f, latinPaint)
        canvas.drawText(ellipsize(regNum, idPaint, innerWidth - qrSize - 12f), textAnchor, CARD_H - 16f, idPaint)

        // QR code
        val qrBox = RectF(qrLeft, qrTop, qrLeft + qrSize, qrTop + qrSize)
        canvas.drawRoundRect(qrBox, 7f, 7f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
        canvas.drawRoundRect(qrBox, 7f, 7f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = Color.parseColor("#CBD5E1")
            strokeWidth = 0.8f
        })
        if (qrUrl.isNotBlank()) {
            val matrix = runCatching { QrCodeGenerator.encode(qrUrl) }.getOrNull()
            if (matrix != null && matrix.isNotEmpty()) {
                val n = matrix.size
                val pad = 4f
                val moduleSize = (qrSize - pad * 2f) / n
                val darkPaint = Paint().apply { color = qrColor; style = Paint.Style.FILL }
                for (rIdx in 0 until n) {
                    for (cIdx in 0 until n) {
                        if (matrix[rIdx][cIdx]) {
                            val mx = qrLeft + pad + cIdx * moduleSize
                            val myPx = qrTop + pad + rIdx * moduleSize
                            canvas.drawRect(mx, myPx, mx + moduleSize + 0.2f, myPx + moduleSize + 0.2f, darkPaint)
                        }
                    }
                }
            }
        }

        canvas.restore()

        // Outer hairline border
        canvas.drawRoundRect(rect, radius, radius, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = Color.argb(60, 4, 120, 87)
            strokeWidth = 1f
        })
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
}
