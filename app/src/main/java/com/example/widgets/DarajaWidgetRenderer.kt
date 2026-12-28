package com.example.widgets

import android.content.Context
import android.view.View
import android.widget.RemoteViews
import com.example.R
import com.example.i18n.AppLanguage
import com.example.i18n.BidiText

/**
 * Shared RemoteViews rendering utilities for all 5 Daraja home-screen widgets.
 * Localizes strings strictly from the saved app language (AR / FR / EN) and safely
 * handles empty, offline, and logged-out states without throwing or leaving blank views.
 */
object DarajaWidgetRenderer {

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
        val resolved = DarajaWidgetSnapshotStore.resolveNextExam(context)
        val views = RemoteViews(context.packageName, R.layout.widget_next_exam)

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
            views.setViewVisibility(R.id.widget_exam_empty, View.VISIBLE)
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
            views.setViewVisibility(R.id.widget_exam_empty, View.GONE)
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
        val resolved = DarajaWidgetSnapshotStore.resolveTodayTimetable(context)
        val views = RemoteViews(context.packageName, R.layout.widget_timetable)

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
            views.setViewVisibility(R.id.widget_timetable_empty, View.VISIBLE)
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
            views.setViewVisibility(R.id.widget_timetable_empty, View.GONE)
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
        val status = DarajaWidgetSnapshotStore.resolveTodayMealStatus(context)
        val views = RemoteViews(context.packageName, R.layout.widget_meal_status)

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
                views.setInt(R.id.widget_meal_pill, "setBackgroundResource", R.drawable.widget_pill_emerald)
                views.setTextColor(R.id.widget_meal_pill, context.getColor(R.color.daraja_widget_status_booked_fg))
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
                views.setInt(R.id.widget_meal_pill, "setBackgroundResource", R.drawable.widget_pill_amber)
                views.setTextColor(R.id.widget_meal_pill, context.getColor(R.color.daraja_widget_status_warn_fg))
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
                views.setInt(R.id.widget_meal_pill, "setBackgroundResource", R.drawable.widget_pill_muted)
                views.setTextColor(R.id.widget_meal_pill, context.getColor(R.color.daraja_widget_muted))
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
        val resolved = DarajaWidgetSnapshotStore.resolveNextExam(context)
        val views = RemoteViews(context.packageName, R.layout.widget_exam_countdown)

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
        val grade = DarajaWidgetSnapshotStore.resolveLatestGrade(context)
        val views = RemoteViews(context.packageName, R.layout.widget_latest_grade)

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
            views.setViewVisibility(R.id.widget_grade_empty, View.VISIBLE)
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
            views.setViewVisibility(R.id.widget_grade_empty, View.GONE)
            views.setViewVisibility(R.id.widget_grade_status_pill, View.VISIBLE)

            views.setTextViewText(R.id.widget_grade_score, BidiText.ltr(grade.scoreRaw))
            views.setTextViewText(R.id.widget_grade_module, grade.localizedTitle(lang))

            val passed = grade.scoreNumeric >= 10.0
            if (passed) {
                views.setInt(R.id.widget_grade_status_pill, "setBackgroundResource", R.drawable.widget_pill_emerald)
                views.setTextColor(R.id.widget_grade_status_pill, context.getColor(R.color.daraja_widget_status_booked_fg))
                views.setTextColor(R.id.widget_grade_score, context.getColor(R.color.daraja_widget_primary))
            } else {
                views.setInt(R.id.widget_grade_status_pill, "setBackgroundResource", R.drawable.widget_pill_amber)
                views.setTextColor(R.id.widget_grade_status_pill, context.getColor(R.color.daraja_widget_status_warn_fg))
                views.setTextColor(R.id.widget_grade_score, context.getColor(R.color.daraja_widget_status_warn_fg))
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
