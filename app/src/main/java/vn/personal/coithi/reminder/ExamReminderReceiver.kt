package vn.personal.coithi.reminder

import android.Manifest
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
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
        val id = intent.getStringExtra(ExamReminderScheduler.EXTRA_SCHEDULE_ID).orEmpty()

        ExamReminderScheduler.ensureChannel(context)

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return
        }

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPi = PendingIntent.getActivity(
            context,
            id.hashCode(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, ExamReminderScheduler.CHANNEL_ID)
            .setSmallIcon(R.drawable.splash_logo_icon)
            .setContentTitle("Sắp đến giờ coi thi: $subject")
            .setContentText(timeText.ifBlank { "Kiểm tra lại phòng thi trên OneUni trước khi vào phòng." })
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("$timeText\nKiểm tra lại phòng thi trên OneUni trước khi vào phòng.")
            )
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(contentPi)
            .build()

        NotificationManagerCompat.from(context).notify(id.hashCode(), notification)
    }
}
