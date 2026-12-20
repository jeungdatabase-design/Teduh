package com.example.reminder

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.R

data class NoteReminder(
    val noteId: String,
    val title: String,
    val triggerAtMs: Long
)

/**
 * Schedules Play-Policy compliant inexact note reminders using AlarmManager.setAndAllowWhileIdle
 * (zero SCHEDULE_EXACT_ALARM restricted permission required).
 */
object ReminderScheduler {
    const val CHANNEL_ID = "teduh_note_reminders"
    const val ACTION_TRIGGER = "com.example.teduh.ACTION_TRIGGER_REMINDER"
    const val EXTRA_NOTE_ID = "extra_note_id"
    const val EXTRA_NOTE_TITLE = "extra_note_title"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (nm.getNotificationChannel(CHANNEL_ID) == null) {
                val ch = NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.reminder_channel_name),
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = context.getString(R.string.reminder_channel_desc)
                }
                nm.createNotificationChannel(ch)
            }
        }
    }

    fun schedule(context: Context, reminder: NoteReminder) {
        ensureChannel(context)
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_TRIGGER
            putExtra(EXTRA_NOTE_ID, reminder.noteId)
            putExtra(EXTRA_NOTE_TITLE, reminder.title)
        }
        val pi = PendingIntent.getBroadcast(
            context,
            reminder.noteId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, reminder.triggerAtMs, pi)
    }

    fun cancel(context: Context, noteId: String) {
        val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_TRIGGER
        }
        val pi = PendingIntent.getBroadcast(
            context,
            noteId.hashCode(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pi != null) {
            am.cancel(pi)
            pi.cancel()
        }
    }
}
