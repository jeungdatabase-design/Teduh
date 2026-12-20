package com.example.reminder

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
import com.example.MainActivity
import com.example.R
import com.example.data.local.PrefsStore

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED -> {
                val prefs = PrefsStore(context)
                val now = System.currentTimeMillis()
                val active = prefs.loadReminders().values.filter { it.triggerAtMs > now }
                active.forEach { ReminderScheduler.schedule(context, it) }
            }

            ReminderScheduler.ACTION_TRIGGER -> {
                val noteId = intent.getStringExtra(ReminderScheduler.EXTRA_NOTE_ID) ?: return
                val rawTitle = intent.getStringExtra(ReminderScheduler.EXTRA_NOTE_TITLE).orEmpty()
                val title = rawTitle.ifBlank { "Catatan Teduh" }

                PrefsStore(context).removeReminder(noteId)
                ReminderScheduler.ensureChannel(context)

                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val granted = ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) == PackageManager.PERMISSION_GRANTED
                    if (!granted) return
                }

                val openIntent = Intent(context, MainActivity::class.java).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    putExtra(MainActivity.EXTRA_OPEN_NOTE_ID, noteId)
                }
                val contentPi = PendingIntent.getActivity(
                    context,
                    noteId.hashCode(),
                    openIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )

                val notification = NotificationCompat.Builder(context, ReminderScheduler.CHANNEL_ID)
                    .setSmallIcon(R.drawable.ic_launcher_foreground)
                    .setContentTitle("Pengingat Teduh")
                    .setContentText(title)
                    .setAutoCancel(true)
                    .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                    .setContentIntent(contentPi)
                    .build()

                runCatching {
                    NotificationManagerCompat.from(context).notify(noteId.hashCode(), notification)
                }
            }
        }
    }
}
