package vn.personal.coithi.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import vn.personal.coithi.MainActivity
import vn.personal.coithi.R
import vn.personal.coithi.data.LocalScheduleStore
import vn.personal.coithi.data.ScheduleCalculator

class NextExamWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        updateWidgets(context, appWidgetManager, appWidgetIds)
    }

    companion object {
        fun refreshAll(context: Context) {
            val mgr = AppWidgetManager.getInstance(context)
            val ids = mgr.getAppWidgetIds(ComponentName(context, NextExamWidgetProvider::class.java))
            if (ids.isNotEmpty()) {
                updateWidgets(context, mgr, ids)
            }
        }

        private fun updateWidgets(
            context: Context,
            appWidgetManager: AppWidgetManager,
            appWidgetIds: IntArray
        ) {
            val store = LocalScheduleStore(context)
            val schedules = store.loadSchedules()
            val timeMap = ScheduleCalculator.activeTimeMap(store.loadSchoolSettings())
            val now = System.currentTimeMillis()
            val next = ScheduleCalculator.upcomingSchedules(schedules, now, timeMap).firstOrNull()
            val countdown = ScheduleCalculator.computeCountdown(next, now, timeMap)

            val launchIntent = Intent(context, MainActivity::class.java)
            val pi = PendingIntent.getActivity(
                context,
                0,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            for (appWidgetId in appWidgetIds) {
                val views = RemoteViews(context.packageName, R.layout.widget_next_exam)
                views.setOnClickPendingIntent(R.id.widget_root, pi)
                if (next != null) {
                    val dateStr = ScheduleCalculator.formatShortDate(next.examDateMillis)
                    val timeLine = ScheduleCalculator.formatScheduleTimeLine(next, timeMap)
                    val roomPart = next.note.trim().takeIf { it.isNotEmpty() }?.let { " • $it" }.orEmpty()
                    views.setTextViewText(R.id.widget_subject, next.subject)
                    views.setTextViewText(R.id.widget_time, "$dateStr • $timeLine$roomPart")
                    views.setTextViewText(R.id.widget_countdown, countdown.text)
                } else {
                    views.setTextViewText(R.id.widget_subject, "Không có lịch coi thi sắp tới")
                    views.setTextViewText(R.id.widget_time, "Nhấn để thêm hoặc nhập Excel")
                    views.setTextViewText(R.id.widget_countdown, "Trống")
                }
                appWidgetManager.updateAppWidget(appWidgetId, views)
            }
        }
    }
}
