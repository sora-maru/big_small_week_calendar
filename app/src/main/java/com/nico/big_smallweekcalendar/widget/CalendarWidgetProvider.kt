package com.nico.big_smallweekcalendar.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.BroadcastReceiver.PendingResult
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.util.Log
import android.view.View
import android.widget.RemoteViews
import com.nico.big_smallweekcalendar.MainActivity
import com.nico.big_smallweekcalendar.R
import com.nico.big_smallweekcalendar.calendar.ChineseCalendar
import com.nico.big_smallweekcalendar.calendar.WeekType
import com.nico.big_smallweekcalendar.calendar.isRestDay
import com.nico.big_smallweekcalendar.calendar.nextOfficialHolidayCountdown
import com.nico.big_smallweekcalendar.calendar.nextRestDayCountdown
import com.nico.big_smallweekcalendar.data.HolidayRepository
import com.nico.big_smallweekcalendar.data.UserPreferences
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.concurrent.Executors

class CalendarWidgetProvider : AppWidgetProvider() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val appContext = context.applicationContext
        enqueueRefresh(goAsync()) {
            appWidgetManager.updateAppWidget(appWidgetIds, createViews(appContext))
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_DATE_CHANGED, Intent.ACTION_TIMEZONE_CHANGED, Intent.ACTION_TIME_CHANGED -> {
                val appContext = context.applicationContext
                enqueueRefresh(goAsync()) { updateAll(appContext) }
            }
            else -> super.onReceive(context, intent)
        }
    }

    companion object {
        private val refreshExecutor = Executors.newSingleThreadExecutor()

        fun refreshAll(context: Context) {
            val appContext = context.applicationContext
            enqueueRefresh { updateAll(appContext) }
        }

        private fun enqueueRefresh(pendingResult: PendingResult? = null, refresh: () -> Unit) {
            refreshExecutor.execute {
                try {
                    refresh()
                } catch (error: RuntimeException) {
                    Log.w("CalendarWidgetProvider", "Widget refresh failed", error)
                } finally {
                    pendingResult?.finish()
                }
            }
        }

        private fun updateAll(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val provider = ComponentName(context, CalendarWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(provider)
            if (ids.isNotEmpty()) manager.updateAppWidget(ids, createViews(context))
        }

        private fun createViews(context: Context): RemoteViews {
            val today = LocalDate.now()
            val preferences = UserPreferences(context)
            val pattern = preferences.loadWeekPattern()
            val overrides = preferences.loadDayOverrides()
            val holidays = HolidayRepository(context).load(setOf(today.year, today.year + 1))
            val lunar = ChineseCalendar.fromSolar(today)
            val week = pattern?.typeFor(today)
            val off = isRestDay(today, holidays, pattern, overrides)
            val rest = nextRestDayCountdown(today, holidays, pattern, overrides = overrides)
            val holiday = nextOfficialHolidayCountdown(today, holidays, overrides)
            val countdown = buildList {
                when {
                    off -> add("今日休息")
                    rest != null -> add("距下次休息 ${rest.daysUntil} 天")
                    else -> add("暂无休息安排")
                }
                if (holiday != null && holiday.daysUntil > 0) {
                    add("距 ${holiday.name} 放假 ${holiday.daysUntil} 天")
                } else if (holiday != null) {
                    add("法定假期 · ${holiday.name}")
                }
            }.joinToString(" · ")
            val openCalendar = PendingIntent.getActivity(
                context, 0,
                Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                },
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
            return RemoteViews(context.packageName, R.layout.widget_calendar).apply {
                setOnClickPendingIntent(R.id.widget_root, openCalendar)
                setTextViewText(R.id.widget_date, today.format(DateTimeFormatter.ofPattern("M月d日 EEEE", Locale.CHINA)))
                setTextViewText(R.id.widget_lunar, lunar?.let { "农历 ${it.monthName}${it.dayName}" }.orEmpty())
                setViewVisibility(R.id.widget_week, if (week == null) View.GONE else View.VISIBLE)
                if (week != null) {
                    val big = week == WeekType.BIG
                    val background = if (big) R.drawable.widget_pill_big else R.drawable.widget_pill_small
                    val foreground = if (big) R.color.widget_big_text else R.color.widget_small_text
                    setTextViewText(R.id.widget_week, week.displayName)
                    setInt(R.id.widget_week, "setBackgroundResource", background)
                    setTextColor(R.id.widget_week, context.getColor(foreground))
                }
                setTextViewText(R.id.widget_status, if (off) "休" else "班")
                setTextColor(R.id.widget_status, context.getColor(if (off) R.color.widget_rest else R.color.widget_work))
                setTextViewText(R.id.widget_countdown, countdown)
            }
        }
    }
}
