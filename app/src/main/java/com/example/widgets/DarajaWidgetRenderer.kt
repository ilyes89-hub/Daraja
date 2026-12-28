package com.example.widgets

import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.view.View
import android.widget.RemoteViews
import com.example.R
import com.example.i18n.AppLanguage
import com.example.i18n.BidiText

/**
 * Exact high-contrast color specification shared between the home-screen `RemoteViews`
 * bitmap renderer and the in-app Settings live preview card.
 */
data class WidgetThemeSpec(
    val isLight: Boolean,
    val bgTop: Int,
    val bgBottom: Int,
    val borderTop: Int,
    val borderBottom: Int,
    val surfaceFill: Int,
    val surfaceBorder: Int,
    val primary: Int,
    val accent: Int,
    val text: Int,
    val muted: Int,
    val bookedBg: Int,
    val bookedFg: Int,
    val warnBg: Int,
    val warnFg: Int,
    val neutralBg: Int,
    val neutralFg: Int,
    val logoBgTop: Int,
    val logoBgBottom: Int,
    val logoDiamond: Int
)

/**
 * Shared RemoteViews rendering utilities for all 5 Daraja home-screen widgets.
 * Generates lightweight rounded gradient + highlight-border Bitmaps matching the
 * user's chosen theme, corner shape, and opacity, and renders the iconic Daraja
 * 3-bar + glowing diamond emblem prominently in every widget header.
 */
object DarajaWidgetRenderer {

    fun resolveThemeSpec(context: Context, theme: WidgetTheme): WidgetThemeSpec {
        val effectiveTheme = if (theme == WidgetTheme.FOLLOW_APP) {
            val nightMode = context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK
            if (nightMode == Configuration.UI_MODE_NIGHT_YES) WidgetTheme.OBSIDIAN else WidgetTheme.PEARL
        } else {
            theme
        }
        return when (effectiveTheme) {
            WidgetTheme.PEARL, WidgetTheme.FOLLOW_APP -> WidgetThemeSpec(
                isLight = true,
                bgTop = 0xFFFCFFFD.toInt(),
                bgBottom = 0xFFEEF6F2.toInt(),
                borderTop = 0xFFFFFFFF.toInt(),
                borderBottom = 0xFFC2D8CE.toInt(),
                surfaceFill = 0xFFE2EFE9.toInt(),
                surfaceBorder = 0xFFD0E3D9.toInt(),
                primary = 0xFF0D5C3D.toInt(),
                accent = 0xFF10B981.toInt(),
                text = 0xFF0C241A.toInt(),
                muted = 0xFF4B6A5D.toInt(),
                bookedBg = 0xFFD3F1E2.toInt(),
                bookedFg = 0xFF0A5A3A.toInt(),
                warnBg = 0xFFFCECCF.toInt(),
                warnFg = 0xFF8A4F00.toInt(),
                neutralBg = 0xFFE2ECE7.toInt(),
                neutralFg = 0xFF4B6A5D.toInt(),
                logoBgTop = 0xFF19875D.toInt(),
                logoBgBottom = 0xFF0A4A31.toInt(),
                logoDiamond = 0xFFA7F3D0.toInt()
            )
            WidgetTheme.EMERALD -> WidgetThemeSpec(
                isLight = false,
                bgTop = 0xFF116143.toInt(),
                bgBottom = 0xFF082E20.toInt(),
                borderTop = 0x666EE7B7.toInt(),
                borderBottom = 0x2610B981.toInt(),
                surfaceFill = 0x38051A12.toInt(),
                surfaceBorder = 0x386EE7B7.toInt(),
                primary = 0xFF6EE7B7.toInt(),
                accent = 0xFF34D399.toInt(),
                text = 0xFFECFDF5.toInt(),
                muted = 0xFFB8E2D0.toInt(),
                bookedBg = 0x4D34D399.toInt(),
                bookedFg = 0xFFA7F3D0.toInt(),
                warnBg = 0x4DF59E0B.toInt(),
                warnFg = 0xFFFDE68A.toInt(),
                neutralBg = 0x33FFFFFF.toInt(),
                neutralFg = 0xFFD1FAE5.toInt(),
                logoBgTop = 0xFF209B6C.toInt(),
                logoBgBottom = 0xFF0C4C34.toInt(),
                logoDiamond = 0xFFA7F3D0.toInt()
            )
            WidgetTheme.OBSIDIAN -> WidgetThemeSpec(
                isLight = false,
                bgTop = 0xFF11231B.toInt(),
                bgBottom = 0xFF07110D.toInt(),
                borderTop = 0x5534D399.toInt(),
                borderBottom = 0x261F3D31.toInt(),
                surfaceFill = 0xFF10251C.toInt(),
                surfaceBorder = 0xFF1E3E31.toInt(),
                primary = 0xFF34D399.toInt(),
                accent = 0xFF10B981.toInt(),
                text = 0xFFECFDF5.toInt(),
                muted = 0xFF98B8AA.toInt(),
                bookedBg = 0xFF123A2A.toInt(),
                bookedFg = 0xFF6EE7B7.toInt(),
                warnBg = 0xFF3B2A10.toInt(),
                warnFg = 0xFFFCD34D.toInt(),
                neutralBg = 0xFF162F25.toInt(),
                neutralFg = 0xFF98B8AA.toInt(),
                logoBgTop = 0xFF1D7A56.toInt(),
                logoBgBottom = 0xFF0C3B29.toInt(),
                logoDiamond = 0xFF6EE7B7.toInt()
            )
            WidgetTheme.OCEAN -> WidgetThemeSpec(
                isLight = false,
                bgTop = 0xFF112A46.toInt(),
                bgBottom = 0xFF071525.toInt(),
                borderTop = 0x5538BDF8.toInt(),
                borderBottom = 0x260EA5E9.toInt(),
                surfaceFill = 0xFF12304D.toInt(),
                surfaceBorder = 0xFF1F4B73.toInt(),
                primary = 0xFF38BDF8.toInt(),
                accent = 0xFF22D3EE.toInt(),
                text = 0xFFF0F9FF.toInt(),
                muted = 0xFF9FC3DC.toInt(),
                bookedBg = 0xFF0E3D4E.toInt(),
                bookedFg = 0xFF67E8F9.toInt(),
                warnBg = 0xFF3D2E11.toInt(),
                warnFg = 0xFFFCD34D.toInt(),
                neutralBg = 0xFF173654.toInt(),
                neutralFg = 0xFF9FC3DC.toInt(),
                logoBgTop = 0xFF0284C7.toInt(),
                logoBgBottom = 0xFF0C4A6E.toInt(),
                logoDiamond = 0xFF67E8F9.toInt()
            )
            WidgetTheme.VIOLET -> WidgetThemeSpec(
                isLight = false,
                bgTop = 0xFF281845.toInt(),
                bgBottom = 0xFF120B23.toInt(),
                borderTop = 0x55C4B5FD.toInt(),
                borderBottom = 0x268B5CF6.toInt(),
                surfaceFill = 0xFF2E1D4E.toInt(),
                surfaceBorder = 0xFF472F75.toInt(),
                primary = 0xFFC4B5FD.toInt(),
                accent = 0xFFA78BFA.toInt(),
                text = 0xFFF5F3FF.toInt(),
                muted = 0xFFB8AAD9.toInt(),
                bookedBg = 0xFF2E215E.toInt(),
                bookedFg = 0xFFDDD6FE.toInt(),
                warnBg = 0xFF422719.toInt(),
                warnFg = 0xFFFCD34D.toInt(),
                neutralBg = 0xFF352459.toInt(),
                neutralFg = 0xFFB8AAD9.toInt(),
                logoBgTop = 0xFF7C3AED.toInt(),
                logoBgBottom = 0xFF4C1D95.toInt(),
                logoDiamond = 0xFFDDD6FE.toInt()
            )
            WidgetTheme.AMBER -> WidgetThemeSpec(
                isLight = false,
                bgTop = 0xFF282420.toInt(),
                bgBottom = 0xFF14110E.toInt(),
                borderTop = 0x55FBBF24.toInt(),
                borderBottom = 0x26D97706.toInt(),
                surfaceFill = 0xFF302A23.toInt(),
                surfaceBorder = 0xFF4A4035.toInt(),
                primary = 0xFFFBBF24.toInt(),
                accent = 0xFFF59E0B.toInt(),
                text = 0xFFFFFBEB.toInt(),
                muted = 0xFFC7BAA8.toInt(),
                bookedBg = 0xFF1A3A2C.toInt(),
                bookedFg = 0xFF6EE7B7.toInt(),
                warnBg = 0xFF473110.toInt(),
                warnFg = 0xFFFDE68A.toInt(),
                neutralBg = 0xFF3A332B.toInt(),
                neutralFg = 0xFFC7BAA8.toInt(),
                logoBgTop = 0xFFD97706.toInt(),
                logoBgBottom = 0xFF78350F.toInt(),
                logoDiamond = 0xFFFDE68A.toInt()
            )
        }
    }

    private fun applyAlpha(color: Int, factor: Float): Int {
        val baseAlpha = Color.alpha(color)
        val outAlpha = (baseAlpha * factor).toInt().coerceIn(0, 255)
        return Color.argb(outAlpha, Color.red(color), Color.green(color), Color.blue(color))
    }

    private fun emeraldPillRes(spec: WidgetThemeSpec): Int =
        if (spec.isLight) R.drawable.widget_pill_emerald_light else R.drawable.widget_pill_emerald_dark

    private fun amberPillRes(spec: WidgetThemeSpec): Int =
        if (spec.isLight) R.drawable.widget_pill_amber_light else R.drawable.widget_pill_amber_dark

    private fun mutedPillRes(spec: WidgetThemeSpec): Int =
        if (spec.isLight) R.drawable.widget_pill_muted_light else R.drawable.widget_pill_muted_dark

    private fun renderCardBackgroundBitmap(
        context: Context,
        spec: WidgetThemeSpec,
        shape: WidgetShape,
        opacity: WidgetOpacity,
        widthDp: Float,
        heightDp: Float
    ): Bitmap? = try {
        val scale = context.resources.displayMetrics.density.coerceIn(1.0f, 2.0f)
        val w = (widthDp * scale).toInt().coerceIn(160, 720)
        val h = (heightDp * scale).toInt().coerceIn(100, 420)
        val radius = (shape.cornerRadiusDp * scale).coerceAtMost(minOf(w, h) * 0.44f)
        val strokePx = (1.25f * scale).coerceAtLeast(1.5f)
        val inset = strokePx / 2f

        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val rect = RectF(inset, inset, w - inset, h - inset)

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, w.toFloat() * 0.85f, h.toFloat(),
                applyAlpha(spec.bgTop, opacity.alphaFactor),
                applyAlpha(spec.bgBottom, opacity.alphaFactor),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(rect, radius, radius, fillPaint)

        // Subtle top luminous ambient wash for frosted depth
        val sheenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, h * 0.48f,
                Color.argb(if (spec.isLight) 42 else 22, 255, 255, 255),
                Color.TRANSPARENT,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(rect, radius, radius, sheenPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = strokePx
            shader = LinearGradient(
                0f, 0f, w.toFloat(), h.toFloat(),
                spec.borderTop,
                spec.borderBottom,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(rect, radius, radius, borderPaint)
        bmp
    } catch (_: OutOfMemoryError) {
        null
    } catch (_: Exception) {
        null
    }

    private fun renderSurfaceBitmap(
        context: Context,
        fillColor: Int,
        borderColor: Int,
        cornerDp: Float,
        opacityFactor: Float,
        widthDp: Float = 260f,
        heightDp: Float = 76f
    ): Bitmap? = try {
        val scale = context.resources.displayMetrics.density.coerceIn(1.0f, 1.75f)
        val w = (widthDp * scale).toInt().coerceIn(120, 560)
        val h = (heightDp * scale).toInt().coerceIn(56, 220)
        val radius = (cornerDp * scale).coerceAtMost(minOf(w, h) * 0.36f)
        val strokePx = (1.0f * scale).coerceAtLeast(1f)
        val inset = strokePx / 2f

        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val rect = RectF(inset, inset, w - inset, h - inset)

        val fillAlpha = if (opacityFactor < 0.85f) (opacityFactor + 0.10f).coerceAtMost(1f) else 1f
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = applyAlpha(fillColor, fillAlpha)
        }
        canvas.drawRoundRect(rect, radius, radius, fillPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = strokePx
            color = borderColor
        }
        canvas.drawRoundRect(rect, radius, radius, borderPaint)
        bmp
    } catch (_: OutOfMemoryError) {
        null
    } catch (_: Exception) {
        null
    }

    private fun renderBrandEmblemBitmap(
        context: Context,
        spec: WidgetThemeSpec,
        sizeDp: Float = 28f
    ): Bitmap? = try {
        val scale = context.resources.displayMetrics.density.coerceIn(1.5f, 3.0f)
        val size = (sizeDp * scale).toInt().coerceIn(48, 112)
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val s = size.toFloat()

        // Rounded squircle tile
        val bgRect = RectF(s * 0.03f, s * 0.03f, s * 0.97f, s * 0.97f)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, s, s,
                spec.logoBgTop,
                spec.logoBgBottom,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(bgRect, s * 0.28f, s * 0.28f, bgPaint)

        // Subtle glass rim highlight
        val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = (s * 0.035f).coerceAtLeast(1.2f)
            color = Color.argb(95, 255, 255, 255)
        }
        canvas.drawRoundRect(bgRect, s * 0.28f, s * 0.28f, rimPaint)

        // Soft glowing diamond accent above Step 1
        val dx = s * 0.29f
        val dy = s * 0.30f
        val dr = s * 0.095f
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = applyAlpha(spec.logoDiamond, 0.32f)
        }
        canvas.drawCircle(dx, dy, dr * 1.45f, glowPaint)

        val diamond = Path().apply {
            moveTo(dx, dy - dr)
            lineTo(dx + dr, dy)
            lineTo(dx, dy + dr)
            lineTo(dx - dr, dy)
            close()
        }
        val diamondPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = spec.logoDiamond }
        canvas.drawPath(diamond, diamondPaint)

        // 3 ascending stepped bars
        val barRx = s * 0.055f
        val bottom = s * 0.78f
        val bar1 = RectF(s * 0.20f, s * 0.60f, s * 0.37f, bottom)
        val bar2 = RectF(s * 0.415f, s * 0.45f, s * 0.585f, bottom)
        val bar3 = RectF(s * 0.63f, s * 0.26f, s * 0.80f, bottom)

        canvas.drawRoundRect(bar1, barRx, barRx, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(185, 236, 253, 245)
        })
        canvas.drawRoundRect(bar2, barRx, barRx, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(225, 236, 253, 245)
        })
        canvas.drawRoundRect(bar3, barRx, barRx, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
        })
        bmp
    } catch (_: OutOfMemoryError) {
        null
    } catch (_: Exception) {
        null
    }

    private fun applyBaseTheme(
        context: Context,
        views: RemoteViews,
        spec: WidgetThemeSpec,
        appearance: WidgetAppearance,
        widthDp: Float,
        heightDp: Float,
        surfaceIds: List<Int> = emptyList(),
        surfaceBorderOverride: Int? = null
    ) {
        renderCardBackgroundBitmap(
            context = context,
            spec = spec,
            shape = appearance.shape,
            opacity = appearance.opacity,
            widthDp = widthDp,
            heightDp = heightDp
        )?.let { views.setImageViewBitmap(R.id.widget_bg_image, it) }

        renderBrandEmblemBitmap(context, spec)?.let {
            views.setImageViewBitmap(R.id.widget_brand_logo, it)
        }

        if (surfaceIds.isNotEmpty()) {
            val innerCorner = (appearance.shape.cornerRadiusDp * 0.65f).coerceIn(6f, 20f)
            val surfBmp = renderSurfaceBitmap(
                context = context,
                fillColor = spec.surfaceFill,
                borderColor = surfaceBorderOverride ?: spec.surfaceBorder,
                cornerDp = innerCorner,
                opacityFactor = appearance.opacity.alphaFactor
            )
            if (surfBmp != null) {
                surfaceIds.forEach { id -> views.setImageViewBitmap(id, surfBmp) }
            }
        }
    }

    private fun syncPrompt(lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> "افتح درجة للمزامنة"
        AppLanguage.FRENCH -> "Ouvrez Daraja pour synchroniser"
        AppLanguage.ENGLISH -> "Open Daraja to sync"
    }

    private fun dayLabel(dayId: Int, lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> when (dayId) {
            1 -> "الأحد"
            2 -> "الإثنين"
            3 -> "الثلاثاء"
            4 -> "الأربعاء"
            5 -> "الخميس"
            6 -> "الجمعة"
            7 -> "السبت"
            else -> ""
        }
        AppLanguage.FRENCH -> when (dayId) {
            1 -> "Dimanche"
            2 -> "Lundi"
            3 -> "Mardi"
            4 -> "Mercredi"
            5 -> "Jeudi"
            6 -> "Vendredi"
            7 -> "Samedi"
            else -> ""
        }
        AppLanguage.ENGLISH -> when (dayId) {
            1 -> "Sunday"
            2 -> "Monday"
            3 -> "Tuesday"
            4 -> "Wednesday"
            5 -> "Thursday"
            6 -> "Friday"
            7 -> "Saturday"
            else -> ""
        }
    }

    private fun mealTypeLabel(menuType: Int, lang: AppLanguage): String = when (lang) {
        AppLanguage.ARABIC -> when (menuType) {
            1 -> "فطور الصباح"
            2 -> "الغداء"
            3 -> "العشاء"
            else -> "وجبة"
        }
        AppLanguage.FRENCH -> when (menuType) {
            1 -> "Petit-déjeuner"
            2 -> "Déjeuner"
            3 -> "Dîner"
            else -> "Repas"
        }
        AppLanguage.ENGLISH -> when (menuType) {
            1 -> "Breakfast"
            2 -> "Lunch"
            3 -> "Dinner"
            else -> "Meal"
        }
    }

    fun renderNextExam(context: Context): RemoteViews {
        val lang = DarajaWidgetSnapshotStore.getLanguage(context)
        val loggedIn = DarajaWidgetSnapshotStore.isLoggedIn(context)
        val appearance = DarajaWidgetSnapshotStore.getWidgetAppearance(context)
        val spec = resolveThemeSpec(context, appearance.theme)
        val resolved = DarajaWidgetSnapshotStore.resolveNextExam(context)
        val views = RemoteViews(context.packageName, R.layout.widget_next_exam)

        applyBaseTheme(
            context = context,
            views = views,
            spec = spec,
            appearance = appearance,
            widthDp = 300f,
            heightDp = 140f,
            surfaceIds = listOf(R.id.widget_surface_bg_image, R.id.widget_empty_bg_image)
        )

        views.setTextColor(R.id.widget_exam_header, spec.muted)
        views.setTextColor(R.id.widget_exam_title, spec.text)
        views.setTextColor(R.id.widget_exam_datetime, spec.primary)
        views.setTextColor(R.id.widget_exam_room, spec.muted)
        views.setTextColor(R.id.widget_exam_empty, spec.muted)
        views.setTextColor(R.id.widget_exam_badge, spec.bookedFg)
        views.setInt(R.id.widget_exam_badge, "setBackgroundResource", emeraldPillRes(spec))

        views.setTextViewText(
            R.id.widget_exam_header,
            when (lang) {
                AppLanguage.ARABIC -> "الامتحان القادم"
                AppLanguage.FRENCH -> "Prochain examen"
                AppLanguage.ENGLISH -> "Next Exam"
            }
        )
        views.setTextViewText(
            R.id.widget_exam_badge,
            when (lang) {
                AppLanguage.ARABIC -> "درجة"
                AppLanguage.FRENCH, AppLanguage.ENGLISH -> "PROGRES"
            }
        )

        if (resolved == null) {
            views.setViewVisibility(R.id.widget_exam_content, View.GONE)
            views.setViewVisibility(R.id.widget_exam_empty_wrap, View.VISIBLE)
            views.setTextViewText(
                R.id.widget_exam_empty,
                if (!loggedIn) {
                    syncPrompt(lang)
                } else {
                    when (lang) {
                        AppLanguage.ARABIC -> "لا توجد امتحانات قادمة حالياً"
                        AppLanguage.FRENCH -> "Aucun examen à venir"
                        AppLanguage.ENGLISH -> "No upcoming exams"
                    }
                }
            )
        } else {
            val exam = resolved.exam
            views.setViewVisibility(R.id.widget_exam_content, View.VISIBLE)
            views.setViewVisibility(R.id.widget_exam_empty_wrap, View.GONE)
            views.setTextViewText(R.id.widget_exam_title, exam.localizedTitle(lang))

            val timePart = listOf(exam.startTime.take(5), exam.endTime.take(5))
                .filter { it.isNotBlank() }
                .joinToString(" – ")
            val dateAndTime = if (timePart.isNotBlank()) {
                "${BidiText.ltr(exam.dateIso)}  •  ${BidiText.ltr(timePart)}"
            } else {
                BidiText.ltr(exam.dateIso)
            }
            views.setTextViewText(R.id.widget_exam_datetime, dateAndTime)

            if (exam.room.isNotBlank()) {
                views.setViewVisibility(R.id.widget_exam_room, View.VISIBLE)
                val roomPrefix = when (lang) {
                    AppLanguage.ARABIC -> "القاعة / المدرج: "
                    AppLanguage.FRENCH -> "Salle : "
                    AppLanguage.ENGLISH -> "Room: "
                }
                views.setTextViewText(R.id.widget_exam_room, "$roomPrefix${exam.room}")
            } else {
                views.setViewVisibility(R.id.widget_exam_room, View.GONE)
            }

            val countdownChip = if (resolved.isLessThan24h) {
                when (lang) {
                    AppLanguage.ARABIC -> if (resolved.hoursRemaining <= 0L) "الآن" else "بعد ${BidiText.ltr("${resolved.hoursRemaining}h")}"
                    AppLanguage.FRENCH -> if (resolved.hoursRemaining <= 0L) "Maintenant" else "Dans ${resolved.hoursRemaining}h"
                    AppLanguage.ENGLISH -> if (resolved.hoursRemaining <= 0L) "Now" else "In ${resolved.hoursRemaining}h"
                }
            } else {
                when (lang) {
                    AppLanguage.ARABIC -> "باقي ${BidiText.ltr("${resolved.daysRemaining}")} يوم"
                    AppLanguage.FRENCH -> "J-${resolved.daysRemaining}"
                    AppLanguage.ENGLISH -> "${resolved.daysRemaining}d left"
                }
            }
            views.setTextViewText(R.id.widget_exam_badge, countdownChip)
        }

        views.setOnClickPendingIntent(
            R.id.widget_root,
            DarajaWidgetSnapshotStore.buildOpenAppPendingIntent(
                context,
                DarajaWidgetSnapshotStore.DEST_EXAMS,
                1001
            )
        )
        return views
    }

    fun renderTimetable(context: Context): RemoteViews {
        val lang = DarajaWidgetSnapshotStore.getLanguage(context)
        val loggedIn = DarajaWidgetSnapshotStore.isLoggedIn(context)
        val appearance = DarajaWidgetSnapshotStore.getWidgetAppearance(context)
        val spec = resolveThemeSpec(context, appearance.theme)
        val resolved = DarajaWidgetSnapshotStore.resolveTodayTimetable(context)
        val views = RemoteViews(context.packageName, R.layout.widget_timetable)

        applyBaseTheme(
            context = context,
            views = views,
            spec = spec,
            appearance = appearance,
            widthDp = 300f,
            heightDp = 140f,
            surfaceIds = listOf(R.id.widget_surface_bg_image, R.id.widget_empty_bg_image)
        )

        views.setTextColor(R.id.widget_timetable_header, spec.muted)
        views.setTextColor(R.id.widget_timetable_title, spec.text)
        views.setTextColor(R.id.widget_timetable_meta, spec.primary)
        views.setTextColor(R.id.widget_timetable_next1, spec.muted)
        views.setTextColor(R.id.widget_timetable_next2, spec.muted)
        views.setTextColor(R.id.widget_timetable_empty, spec.muted)
        views.setTextColor(R.id.widget_timetable_day_pill, spec.bookedFg)
        views.setInt(R.id.widget_timetable_day_pill, "setBackgroundResource", emeraldPillRes(spec))
        views.setInt(R.id.widget_timetable_accent_bar, "setBackgroundColor", spec.accent)

        views.setTextViewText(
            R.id.widget_timetable_header,
            if (resolved?.isToday == true || resolved == null) {
                when (lang) {
                    AppLanguage.ARABIC -> "الحصة القادمة"
                    AppLanguage.FRENCH -> "Prochain cours"
                    AppLanguage.ENGLISH -> "Next Class"
                }
            } else {
                val dName = dayLabel(resolved.targetDayId, lang)
                when (lang) {
                    AppLanguage.ARABIC -> "جدول $dName"
                    AppLanguage.FRENCH -> "Cours • $dName"
                    AppLanguage.ENGLISH -> "$dName Schedule"
                }
            }
        )

        val primary = resolved?.primaryClass
        if (resolved == null || primary == null) {
            views.setViewVisibility(R.id.widget_timetable_content, View.GONE)
            views.setViewVisibility(R.id.widget_timetable_empty_wrap, View.VISIBLE)
            views.setTextViewText(
                R.id.widget_timetable_empty,
                if (!loggedIn) {
                    syncPrompt(lang)
                } else {
                    when (lang) {
                        AppLanguage.ARABIC -> "لا توجد حصص مسجّلة حالياً"
                        AppLanguage.FRENCH -> "Aucun cours programmé"
                        AppLanguage.ENGLISH -> "No classes scheduled"
                    }
                }
            )
            views.setTextViewText(R.id.widget_timetable_day_pill, "—")
        } else {
            views.setViewVisibility(R.id.widget_timetable_content, View.VISIBLE)
            views.setViewVisibility(R.id.widget_timetable_empty_wrap, View.GONE)
            views.setTextViewText(
                R.id.widget_timetable_day_pill,
                dayLabel(resolved.targetDayId, lang).ifBlank { "—" }
            )
            views.setTextViewText(R.id.widget_timetable_title, primary.localizedTitle(lang))

            val timeText = listOf(primary.startTime.take(5), primary.endTime.take(5))
                .filter { it.isNotBlank() }
                .joinToString(" – ")
            val typeTag = primary.type.ifBlank { "Cours" }
            val metaParts = mutableListOf<String>()
            if (timeText.isNotBlank()) metaParts.add(BidiText.ltr(timeText))
            metaParts.add(typeTag)
            if (primary.room.isNotBlank()) metaParts.add(primary.room)
            views.setTextViewText(R.id.widget_timetable_meta, metaParts.joinToString("  •  "))

            val next1 = resolved.secondaryClasses.getOrNull(0)
            if (next1 != null) {
                views.setViewVisibility(R.id.widget_timetable_next1, View.VISIBLE)
                val t1 = BidiText.ltr(next1.startTime.take(5))
                val r1 = if (next1.room.isNotBlank()) " • ${next1.room}" else ""
                views.setTextViewText(R.id.widget_timetable_next1, "$t1  ${next1.localizedTitle(lang)}$r1")
            } else {
                views.setViewVisibility(R.id.widget_timetable_next1, View.GONE)
            }

            val next2 = resolved.secondaryClasses.getOrNull(1)
            if (next2 != null) {
                views.setViewVisibility(R.id.widget_timetable_next2, View.VISIBLE)
                val t2 = BidiText.ltr(next2.startTime.take(5))
                val r2 = if (next2.room.isNotBlank()) " • ${next2.room}" else ""
                views.setTextViewText(R.id.widget_timetable_next2, "$t2  ${next2.localizedTitle(lang)}$r2")
            } else {
                views.setViewVisibility(R.id.widget_timetable_next2, View.GONE)
            }
        }

        views.setOnClickPendingIntent(
            R.id.widget_root,
            DarajaWidgetSnapshotStore.buildOpenAppPendingIntent(
                context,
                DarajaWidgetSnapshotStore.DEST_TIMETABLE,
                1002
            )
        )
        return views
    }

    fun renderMealStatus(context: Context): RemoteViews {
        val lang = DarajaWidgetSnapshotStore.getLanguage(context)
        val appearance = DarajaWidgetSnapshotStore.getWidgetAppearance(context)
        val spec = resolveThemeSpec(context, appearance.theme)
        val status = DarajaWidgetSnapshotStore.resolveTodayMealStatus(context)
        val views = RemoteViews(context.packageName, R.layout.widget_meal_status)

        applyBaseTheme(
            context = context,
            views = views,
            spec = spec,
            appearance = appearance,
            widthDp = 240f,
            heightDp = 140f,
            surfaceIds = listOf(R.id.widget_surface_bg_image)
        )

        views.setTextColor(R.id.widget_meal_header, spec.muted)
        views.setTextColor(R.id.widget_meal_date, spec.muted)
        views.setTextColor(R.id.widget_meal_periods, spec.text)
        views.setTextColor(R.id.widget_meal_sub, spec.muted)
        views.setInt(R.id.widget_meal_icon, "setColorFilter", spec.primary)

        views.setTextViewText(
            R.id.widget_meal_header,
            when (lang) {
                AppLanguage.ARABIC -> "إطعام اليوم"
                AppLanguage.FRENCH -> "Repas du jour"
                AppLanguage.ENGLISH -> "Today's Meal"
            }
        )
        views.setTextViewText(R.id.widget_meal_date, BidiText.ltr(status.todayIso))

        when (status.state) {
            WidgetMealState.BOOKED -> {
                views.setInt(R.id.widget_meal_pill, "setBackgroundResource", emeraldPillRes(spec))
                views.setTextColor(R.id.widget_meal_pill, spec.bookedFg)
                views.setTextViewText(
                    R.id.widget_meal_pill,
                    when (lang) {
                        AppLanguage.ARABIC -> "محجوز ✓"
                        AppLanguage.FRENCH -> "Réservé ✓"
                        AppLanguage.ENGLISH -> "Booked ✓"
                    }
                )
                val periods = status.bookedItems
                    .map { mealTypeLabel(it.menuType, lang) }
                    .distinct()
                    .joinToString(" • ")
                views.setTextViewText(R.id.widget_meal_periods, periods)
                val depot = status.bookedItems.firstOrNull { it.depotName.isNotBlank() }?.depotName.orEmpty()
                if (depot.isNotBlank()) {
                    views.setViewVisibility(R.id.widget_meal_sub, View.VISIBLE)
                    views.setTextViewText(R.id.widget_meal_sub, depot)
                } else {
                    views.setViewVisibility(R.id.widget_meal_sub, View.GONE)
                }
            }
            WidgetMealState.NOT_BOOKED -> {
                views.setInt(R.id.widget_meal_pill, "setBackgroundResource", amberPillRes(spec))
                views.setTextColor(R.id.widget_meal_pill, spec.warnFg)
                views.setTextViewText(
                    R.id.widget_meal_pill,
                    when (lang) {
                        AppLanguage.ARABIC -> "غير محجوز"
                        AppLanguage.FRENCH -> "Non réservé"
                        AppLanguage.ENGLISH -> "Not Booked"
                    }
                )
                views.setTextViewText(
                    R.id.widget_meal_periods,
                    when (lang) {
                        AppLanguage.ARABIC -> "لا يوجد حجز مسجّل لليوم"
                        AppLanguage.FRENCH -> "Aucune réservation aujourd'hui"
                        AppLanguage.ENGLISH -> "No ONOU booking for today"
                    }
                )
                views.setViewVisibility(R.id.widget_meal_sub, View.VISIBLE)
                views.setTextViewText(
                    R.id.widget_meal_sub,
                    when (lang) {
                        AppLanguage.ARABIC -> "الحجز الرسمي: +1 إلى +3 أيام"
                        AppLanguage.FRENCH -> "Fenêtre ONOU : J+1 à J+3"
                        AppLanguage.ENGLISH -> "ONOU window: today+1..3"
                    }
                )
            }
            WidgetMealState.UNAVAILABLE, WidgetMealState.LOGGED_OUT -> {
                views.setInt(R.id.widget_meal_pill, "setBackgroundResource", mutedPillRes(spec))
                views.setTextColor(R.id.widget_meal_pill, spec.neutralFg)
                views.setTextViewText(
                    R.id.widget_meal_pill,
                    when (lang) {
                        AppLanguage.ARABIC -> "غير متاح"
                        AppLanguage.FRENCH -> "Indisponible"
                        AppLanguage.ENGLISH -> "Unavailable"
                    }
                )
                views.setTextViewText(R.id.widget_meal_periods, syncPrompt(lang))
                views.setViewVisibility(R.id.widget_meal_sub, View.GONE)
            }
        }

        views.setOnClickPendingIntent(
            R.id.widget_root,
            DarajaWidgetSnapshotStore.buildOpenAppPendingIntent(
                context,
                DarajaWidgetSnapshotStore.DEST_MEALS,
                1003
            )
        )
        return views
    }

    fun renderCountdown(context: Context): RemoteViews {
        val lang = DarajaWidgetSnapshotStore.getLanguage(context)
        val loggedIn = DarajaWidgetSnapshotStore.isLoggedIn(context)
        val appearance = DarajaWidgetSnapshotStore.getWidgetAppearance(context)
        val spec = resolveThemeSpec(context, appearance.theme)
        val resolved = DarajaWidgetSnapshotStore.resolveNextExam(context)
        val views = RemoteViews(context.packageName, R.layout.widget_exam_countdown)

        applyBaseTheme(
            context = context,
            views = views,
            spec = spec,
            appearance = appearance,
            widthDp = 160f,
            heightDp = 160f,
            surfaceIds = listOf(R.id.widget_surface_bg_image),
            surfaceBorderOverride = spec.accent
        )

        views.setTextColor(R.id.widget_countdown_header, spec.muted)
        views.setTextColor(R.id.widget_countdown_number, spec.primary)
        views.setTextColor(R.id.widget_countdown_unit, spec.muted)
        views.setTextColor(R.id.widget_countdown_module, spec.text)

        views.setTextViewText(
            R.id.widget_countdown_header,
            when (lang) {
                AppLanguage.ARABIC -> "العد التنازلي"
                AppLanguage.FRENCH -> "Compte à rebours"
                AppLanguage.ENGLISH -> "Exam Countdown"
            }
        )

        if (resolved == null) {
            views.setTextViewText(R.id.widget_countdown_number, "—")
            views.setTextViewText(
                R.id.widget_countdown_unit,
                when (lang) {
                    AppLanguage.ARABIC -> "يوم"
                    AppLanguage.FRENCH -> "jours"
                    AppLanguage.ENGLISH -> "days"
                }
            )
            views.setTextViewText(
                R.id.widget_countdown_module,
                if (!loggedIn) {
                    syncPrompt(lang)
                } else {
                    when (lang) {
                        AppLanguage.ARABIC -> "لا توجد امتحانات"
                        AppLanguage.FRENCH -> "Aucun examen"
                        AppLanguage.ENGLISH -> "No upcoming exam"
                    }
                }
            )
        } else {
            if (resolved.isLessThan24h) {
                val h = resolved.hoursRemaining.coerceAtLeast(0L)
                views.setTextViewText(R.id.widget_countdown_number, if (h == 0L) "!" else h.toString())
                views.setTextViewText(
                    R.id.widget_countdown_unit,
                    when (lang) {
                        AppLanguage.ARABIC -> if (h == 0L) "الآن" else "ساعة"
                        AppLanguage.FRENCH -> if (h == 0L) "Maint." else "heures"
                        AppLanguage.ENGLISH -> if (h == 0L) "Now" else "hours"
                    }
                )
            } else {
                views.setTextViewText(R.id.widget_countdown_number, resolved.daysRemaining.toString())
                views.setTextViewText(
                    R.id.widget_countdown_unit,
                    when (lang) {
                        AppLanguage.ARABIC -> "يوم"
                        AppLanguage.FRENCH -> if (resolved.daysRemaining == 1L) "jour" else "jours"
                        AppLanguage.ENGLISH -> if (resolved.daysRemaining == 1L) "day" else "days"
                    }
                )
            }
            views.setTextViewText(R.id.widget_countdown_module, resolved.exam.localizedTitle(lang))
        }

        views.setOnClickPendingIntent(
            R.id.widget_root,
            DarajaWidgetSnapshotStore.buildOpenAppPendingIntent(
                context,
                DarajaWidgetSnapshotStore.DEST_EXAMS,
                1004
            )
        )
        return views
    }

    fun renderLatestGrade(context: Context): RemoteViews {
        val lang = DarajaWidgetSnapshotStore.getLanguage(context)
        val loggedIn = DarajaWidgetSnapshotStore.isLoggedIn(context)
        val appearance = DarajaWidgetSnapshotStore.getWidgetAppearance(context)
        val spec = resolveThemeSpec(context, appearance.theme)
        val grade = DarajaWidgetSnapshotStore.resolveLatestGrade(context)
        val views = RemoteViews(context.packageName, R.layout.widget_latest_grade)

        applyBaseTheme(
            context = context,
            views = views,
            spec = spec,
            appearance = appearance,
            widthDp = 240f,
            heightDp = 140f,
            surfaceIds = listOf(R.id.widget_surface_bg_image, R.id.widget_empty_bg_image)
        )

        views.setTextColor(R.id.widget_grade_header, spec.muted)
        views.setTextColor(R.id.widget_grade_module, spec.text)
        views.setTextColor(R.id.widget_grade_denom, spec.muted)
        views.setTextColor(R.id.widget_grade_empty, spec.muted)

        views.setTextViewText(
            R.id.widget_grade_header,
            when (lang) {
                AppLanguage.ARABIC -> "آخر نقطة منشورة"
                AppLanguage.FRENCH -> "Dernière note"
                AppLanguage.ENGLISH -> "Latest Grade"
            }
        )

        if (grade == null) {
            views.setViewVisibility(R.id.widget_grade_content, View.GONE)
            views.setViewVisibility(R.id.widget_grade_empty_wrap, View.VISIBLE)
            views.setTextViewText(
                R.id.widget_grade_empty,
                if (!loggedIn) {
                    syncPrompt(lang)
                } else {
                    when (lang) {
                        AppLanguage.ARABIC -> "لم تُنشر أي نقاط بعد"
                        AppLanguage.FRENCH -> "Aucune note publiée"
                        AppLanguage.ENGLISH -> "No grades published yet"
                    }
                }
            )
            views.setViewVisibility(R.id.widget_grade_status_pill, View.GONE)
        } else {
            views.setViewVisibility(R.id.widget_grade_content, View.VISIBLE)
            views.setViewVisibility(R.id.widget_grade_empty_wrap, View.GONE)
            views.setViewVisibility(R.id.widget_grade_status_pill, View.VISIBLE)

            views.setTextViewText(R.id.widget_grade_score, BidiText.ltr(grade.scoreRaw))
            views.setTextViewText(R.id.widget_grade_module, grade.localizedTitle(lang))

            val passed = grade.scoreNumeric >= 10.0
            if (passed) {
                views.setInt(R.id.widget_grade_status_pill, "setBackgroundResource", emeraldPillRes(spec))
                views.setTextColor(R.id.widget_grade_status_pill, spec.bookedFg)
                views.setTextColor(R.id.widget_grade_score, spec.primary)
            } else {
                views.setInt(R.id.widget_grade_status_pill, "setBackgroundResource", amberPillRes(spec))
                views.setTextColor(R.id.widget_grade_status_pill, spec.warnFg)
                views.setTextColor(R.id.widget_grade_score, spec.warnFg)
            }

            val badgeText = grade.sessionLabel.ifBlank {
                if (passed) {
                    when (lang) {
                        AppLanguage.ARABIC -> "مكتسبة"
                        AppLanguage.FRENCH -> "Validé"
                        AppLanguage.ENGLISH -> "Passed"
                    }
                } else {
                    when (lang) {
                        AppLanguage.ARABIC -> "تحتاج استدراك"
                        AppLanguage.FRENCH -> "Rattrapage"
                        AppLanguage.ENGLISH -> "Retake"
                    }
                }
            }
            views.setTextViewText(R.id.widget_grade_status_pill, badgeText)
        }

        views.setOnClickPendingIntent(
            R.id.widget_root,
            DarajaWidgetSnapshotStore.buildOpenAppPendingIntent(
                context,
                DarajaWidgetSnapshotStore.DEST_GRADES,
                1005
            )
        )
        return views
    }
}
