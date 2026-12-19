package com.example.reminders

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import java.util.Calendar

private const val TAG = "StudyReminder"
private const val CHANNEL_ID = "bondhu_study_reminders"
private const val EXTRA_TITLE = "extra_reminder_title"
private const val EXTRA_SUBJECT = "extra_reminder_subject"
private const val EXTRA_REQUEST_CODE = "extra_request_code"

class StudyReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val title = intent.getStringExtra(EXTRA_TITLE) ?: "Time to study!"
        val subject = intent.getStringExtra(EXTRA_SUBJECT) ?: "Class 9"
        val notificationId = intent.getIntExtra(EXTRA_REQUEST_CODE, 1001)
        showReminderNotification(context, title, subject, notificationId)
    }
}

fun ensureNotificationChannel(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Study Reminders",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Scheduled Bondhu AI Class 9 study reminders and Pomodoro check-ins"
        }
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.createNotificationChannel(channel)
    }
}

fun showReminderNotification(
    context: Context,
    title: String,
    subject: String,
    notificationId: Int = 1001
) {
    try {
        ensureNotificationChannel(context)
        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingOpen = PendingIntent.getActivity(
            context,
            notificationId,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("Bondhu AI · $subject")
            .setContentText("$title — let's do 20 focused minutes!")
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingOpen)
            .build()

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(notificationId, notification)
    } catch (e: SecurityException) {
        Log.w(TAG, "Notification permission not granted: ${e.message}")
    } catch (e: Exception) {
        Log.e(TAG, "Failed to display study reminder notification", e)
    }
}

fun scheduleDailyStudyReminder(
    context: Context,
    reminderKey: String,
    title: String,
    subject: String,
    dueTimeHhMm: String
) {
    val parts = dueTimeHhMm.split(":")
    if (parts.size != 2) return
    val hour = parts[0].toIntOrNull()?.coerceIn(0, 23) ?: return
    val minute = parts[1].toIntOrNull()?.coerceIn(0, 59) ?: return

    ensureNotificationChannel(context)
    val requestCode = reminderKey.hashCode() and 0x7FFFFFFF

    val cal = Calendar.getInstance().apply {
        set(Calendar.HOUR_OF_DAY, hour)
        set(Calendar.MINUTE, minute)
        set(Calendar.SECOND, 0)
        set(Calendar.MILLISECOND, 0)
        if (timeInMillis <= System.currentTimeMillis()) {
            add(Calendar.DAY_OF_YEAR, 1)
        }
    }

    val intent = Intent(context, StudyReminderReceiver::class.java).apply {
        putExtra(EXTRA_TITLE, title)
        putExtra(EXTRA_SUBJECT, subject)
        putExtra(EXTRA_REQUEST_CODE, requestCode)
    }
    val pendingIntent = PendingIntent.getBroadcast(
        context,
        requestCode,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    // Inexact repeating avoids SCHEDULE_EXACT_ALARM special permission while working reliably when closed.
    alarmManager.setInexactRepeating(
        AlarmManager.RTC_WAKEUP,
        cal.timeInMillis,
        AlarmManager.INTERVAL_DAY,
        pendingIntent
    )
    Log.d(TAG, "Scheduled daily study reminder '$title' at $dueTimeHhMm")
}

fun cancelStudyReminder(context: Context, reminderKey: String) {
    val requestCode = reminderKey.hashCode() and 0x7FFFFFFF
    val intent = Intent(context, StudyReminderReceiver::class.java)
    val pendingIntent = PendingIntent.getBroadcast(
        context,
        requestCode,
        intent,
        PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
    ) ?: return
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    alarmManager.cancel(pendingIntent)
}
