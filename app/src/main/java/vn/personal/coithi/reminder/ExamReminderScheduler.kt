package vn.personal.coithi.reminder

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import vn.personal.coithi.data.PeriodTimeSlot
import vn.personal.coithi.data.ReminderSettings
import vn.personal.coithi.data.ScheduleCalculator
import vn.personal.coithi.data.ScheduleItem
import java.util.Calendar

object ExamReminderScheduler {

    const val CHANNEL_ID = "coithi_exam_reminders"
    const val EXTRA_SUBJECT = "extra_subject"
    const val EXTRA_TIME_TEXT = "extra_time_text"
    const val EXTRA_SCHEDULE_ID = "extra_schedule_id"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Nhắc lịch coi thi",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Thông báo nhắc trước giờ coi thi"
                enableVibration(true)
            }
            nm.createNotificationChannel(channel)
        }
    }

    fun rescheduleAll(
        context: Context,
        schedules: List<ScheduleItem>,
        timeMap: Map<Int, PeriodTimeSlot>,
        settings: ReminderSettings,
        nowMillis: Long = System.currentTimeMillis()
    ) {
        ensureChannel(context)
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return

        // Cancel existing pending intents for known schedules
        schedules.forEach { s ->
            val pi = createPendingIntent(context, s, timeMap, PendingIntent.FLAG_NO_CREATE)
            if (pi != null) {
                alarmManager.cancel(pi)
                pi.cancel()
            }
        }

        if (!settings.enabled) return

        val upcoming = ScheduleCalculator.upcomingSchedules(schedules, nowMillis, timeMap).take(25)
        for (s in upcoming) {
            val triggerAt = computeTriggerMillis(s, timeMap, settings.minutesBefore)
            if (triggerAt <= nowMillis + 5_000L) continue
            val pi = createPendingIntent(context, s, timeMap, PendingIntent.FLAG_UPDATE_CURRENT) ?: continue
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
        }
    }

    internal fun computeTriggerMillis(
        schedule: ScheduleItem,
        timeMap: Map<Int, PeriodTimeSlot>,
        minutesBefore: Int
    ): Long {
        if (minutesBefore < 0) {
            // Evening before at 20:00
            return Calendar.getInstance().apply {
                timeInMillis = schedule.examDateMillis
                add(Calendar.DAY_OF_MONTH, -1)
                set(Calendar.HOUR_OF_DAY, 20)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
        }
        val startMs = ScheduleCalculator.startDateTimeMillis(schedule, timeMap)
        return startMs - minutesBefore * 60_000L
    }

    private fun createPendingIntent(
        context: Context,
        schedule: ScheduleItem,
        timeMap: Map<Int, PeriodTimeSlot>,
        extraFlags: Int
    ): PendingIntent? {
        val intent = Intent(context, ExamReminderReceiver::class.java).apply {
            putExtra(EXTRA_SCHEDULE_ID, schedule.id)
            putExtra(EXTRA_SUBJECT, schedule.subject)
            putExtra(EXTRA_TIME_TEXT, ScheduleCalculator.formatScheduleTimeLine(schedule, timeMap))
        }
        val requestCode = schedule.id.hashCode()
        return PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            extraFlags or PendingIntent.FLAG_IMMUTABLE
        )
    }
}
