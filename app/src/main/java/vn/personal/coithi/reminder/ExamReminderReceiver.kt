package vn.personal.coithi.reminder

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import vn.personal.coithi.MainActivity
import vn.personal.coithi.R
import vn.personal.coithi.data.LocalScheduleStore
import vn.personal.coithi.data.ScheduleCalculator

class ExamReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            val store = LocalScheduleStore(context)
            val schedules = store.loadSchedules()
            val timeMap = ScheduleCalculator.activeTimeMap(store.loadSchoolSettings())
            val reminderSettings = store.loadReminderSettings()
            ExamReminderScheduler.rescheduleAll(context, schedules, timeMap, reminderSettings)
            return
        }

        val subject = intent.getStringExtra(ExamReminderScheduler.EXTRA_SUBJECT).orEmpty()
        if (subject.isBlank()) return
        val timeText = intent.getStringExtra(ExamReminderScheduler.EXTRA_TIME_TEXT).orEmpty()
        val note = intent.getStringExtra(ExamReminderScheduler.EXTRA_NOTE).orEmpty()
        val id = intent.getStringExtra(ExamReminderScheduler.EXTRA_SCHEDULE_ID).orEmpty()

        ExamReminderScheduler.ensureChannel(context)
        if (!ExamReminderScheduler.hasNotificationPermission(context)) return

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPi = PendingIntent.getActivity(
            context,
            id.hashCode(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val detailLine = buildString {
            append(timeText.ifBlank { "Sắp đến giờ coi thi" })
            if (note.isNotBlank()) append(" • $note")
        }
        val bigText = "$detailLine\nKiểm tra lại phòng thi trên OneUni trước khi vào phòng."

        val notification = NotificationCompat.Builder(context, ExamReminderScheduler.CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification_coithi)
            .setColor(0xFF0B63D6.toInt())
            .setContentTitle("Sắp đến giờ coi thi: $subject")
            .setContentText(detailLine)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bigText))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentPi)
            .build()

        @SuppressLint("MissingPermission")
        NotificationManagerCompat.from(context).notify(id.hashCode(), notification)
    }
}
