package com.therealjidenna.robe

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import java.time.LocalTime

object WaterReminder {
    private const val CHANNEL_ID = "water_reminders"
    private const val NOTIFICATION_ID = 2001

    fun createChannel(c: Context) {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Water reminders",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Reminds you to drink water during the day"
        }
        c.getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
    }

    private fun alarmIntent(c: Context): PendingIntent =
        PendingIntent.getBroadcast(
            c,
            100,
            Intent(c, WaterAlarmReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

    fun schedule(c: Context) {
        val am = c.getSystemService(AlarmManager::class.java)
        val pi = alarmIntent(c)
        am.cancel(pi)
        if (!Store.remindersOn(c)) return
        val interval = AlarmManager.INTERVAL_HOUR * 2
        am.setInexactRepeating(
            AlarmManager.RTC_WAKEUP,
            System.currentTimeMillis() + interval,
            interval,
            pi
        )
    }

    fun remindIfNeeded(c: Context) {
        if (!Store.remindersOn(c)) return
        val hour = LocalTime.now().hour
        if (hour < 8 || hour >= 22) return

        val drunk = Store.waterOn(c, todayKey())
        val target = Store.waterTarget(c)
        if (drunk >= target) return

        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(c, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) return

        createChannel(c)

        val open = PendingIntent.getActivity(
            c,
            0,
            Intent(c, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val left = target - drunk
        val notification = NotificationCompat.Builder(c, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle("Time for some water")
            .setContentText("You've had $drunk ml today. $left ml to go.")
            .setColor(0xFFFFD60A.toInt())
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()

        NotificationManagerCompat.from(c).notify(NOTIFICATION_ID, notification)
    }
}

class WaterAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        WaterReminder.remindIfNeeded(context)
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            WaterReminder.schedule(context)
        }
    }
}
