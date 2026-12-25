package vn.personal.coithi.reminder

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import vn.personal.coithi.MainActivity
import vn.personal.coithi.R
import vn.personal.coithi.data.PeriodTimeSlot
import vn.personal.coithi.data.ReminderSettings
import vn.personal.coithi.data.ScheduleCalculator
import vn.personal.coithi.data.ScheduleItem
import java.util.Calendar

enum class NotificationTestResult {
    SENT,
    PERMISSION_REQUIRED,
    SYSTEM_DISABLED
}

object ExamReminderScheduler {

    const val CHANNEL_ID = "coithi_exam_reminders"
    const val EXTRA_SUBJECT = "extra_subject"
    const val EXTRA_TIME_TEXT = "extra_time_text"
    const val EXTRA_NOTE = "extra_note"
    const val EXTRA_SCHEDULE_ID = "extra_schedule_id"
    private const val ACTION_PREFIX = "vn.personal.coithi.ALARM_"
    private const val TEST_NOTIFICATION_ID = 909_125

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

    fun hasNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return false
        }
        return true
    }

    fun areNotificationsReady(context: Context): Boolean {
        return hasNotificationPermission(context) &&
            NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    fun canScheduleExactAlarms(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return false
        return alarmManager.canScheduleExactAlarms()
    }

    fun sendTestNotification(
        context: Context,
        nextSchedule: ScheduleItem?,
        timeMap: Map<Int, PeriodTimeSlot>
    ): NotificationTestResult {
        ensureChannel(context)
        if (!hasNotificationPermission(context)) {
            return NotificationTestResult.PERMISSION_REQUIRED
        }
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) {
            return NotificationTestResult.SYSTEM_DISABLED
        }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPi = PendingIntent.getActivity(
            context,
            TEST_NOTIFICATION_ID,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title: String
        val body: String
        if (nextSchedule != null) {
            val dateStr = ScheduleCalculator.formatShortDate(nextSchedule.examDateMillis)
            val timeLine = ScheduleCalculator.formatScheduleTimeLine(nextSchedule, timeMap)
            val roomPart = nextSchedule.note.takeIf { it.isNotBlank() }?.let { " • $it" }.orEmpty()
            title = "Thông báo thử • ${nextSchedule.subject}"
            body = "$dateStr ($timeLine$roomPart)\nThông báo nhắc lịch đang hoạt động bình thường."
        } else {
            title = "Thông báo thử • Coi Thi"
            body = "Ca mẫu: Tiết 1 - 2 (06:30 - 08:10) • Phòng X11.04\nThông báo nhắc lịch đang hoạt động bình thường."
        }

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_coithi)
            .setColor(0xFF0B63D6.toInt())
            .setContentTitle(title)
            .setContentText(body.lineSequence().firstOrNull().orEmpty())
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentPi)
            .build()

        @SuppressLint("MissingPermission")
        NotificationManagerCompat.from(context).notify(TEST_NOTIFICATION_ID, notification)
        return NotificationTestResult.SENT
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

        schedules.forEach { s ->
            val pi = createPendingIntent(context, s, timeMap, PendingIntent.FLAG_NO_CREATE)
            if (pi != null) {
                alarmManager.cancel(pi)
                pi.cancel()
            }
        }

        if (!settings.enabled) return

        val upcoming = ScheduleCalculator.upcomingSchedules(schedules, nowMillis, timeMap).take(25)
        val canExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
        for (s in upcoming) {
            val triggerAt = computeTriggerMillis(s, timeMap, settings.minutesBefore)
            if (triggerAt <= nowMillis + 5_000L) continue
            val pi = createPendingIntent(context, s, timeMap, PendingIntent.FLAG_UPDATE_CURRENT) ?: continue
            if (canExact) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pi)
            }
        }
    }

    internal fun computeTriggerMillis(
        schedule: ScheduleItem,
        timeMap: Map<Int, PeriodTimeSlot>,
        minutesBefore: Int
    ): Long {
        if (minutesBefore < 0) {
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
            action = "$ACTION_PREFIX${schedule.id}"
            setPackage(context.packageName)
            putExtra(EXTRA_SCHEDULE_ID, schedule.id)
            putExtra(EXTRA_SUBJECT, schedule.subject)
            putExtra(EXTRA_TIME_TEXT, ScheduleCalculator.formatScheduleTimeLine(schedule, timeMap))
            putExtra(EXTRA_NOTE, schedule.note)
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
