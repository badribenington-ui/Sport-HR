package com.example.util

import android.Manifest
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
import com.example.MainActivity
import com.example.R

object GoalNotificationHelper {
    const val TRACKING_CHANNEL_ID = "sporttrack_tracking_channel"
    const val GOALS_CHANNEL_ID = "sporttrack_goals_channel"
    const val TRACKING_NOTIFICATION_ID = 1001
    private const val WEEKLY_GOAL_NOTIFICATION_ID = 2001
    private const val MONTHLY_GOAL_NOTIFICATION_ID = 2002

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val trackingChannel = NotificationChannel(
                TRACKING_CHANNEL_ID,
                context.getString(R.string.notification_channel_tracking_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Menampilkan durasi, jarak, dan detak jantung selama latihan berlangsung"
                setShowBadge(false)
            }

            val goalsChannel = NotificationChannel(
                GOALS_CHANNEL_ID,
                context.getString(R.string.notification_channel_goals_name),
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Memberitahu ketika target jarak mingguan atau bulanan tercapai"
            }

            manager.createNotificationChannel(trackingChannel)
            manager.createNotificationChannel(goalsChannel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun sendGoalAchievedNotification(
        context: Context,
        isWeekly: Boolean,
        achievedKm: Double,
        targetKm: Double
    ) {
        if (!hasNotificationPermission(context)) return
        ensureChannels(context)

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val pendingIntent = PendingIntent.getActivity(
            context,
            if (isWeekly) 11 else 12,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val title = if (isWeekly) {
            "Target Mingguan Tercapai!"
        } else {
            "Target Bulanan Tercapai!"
        }
        val periodLabel = if (isWeekly) "minggu ini" else "bulan ini"
        val body = "Luar biasa! Total jarak $periodLabel mencapai ${Formatters.formatKmValue(achievedKm)} km (target ${Formatters.formatKmValue(targetKm)} km)."

        val notification = NotificationCompat.Builder(context, GOALS_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_compass)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        try {
            NotificationManagerCompat.from(context).notify(
                if (isWeekly) WEEKLY_GOAL_NOTIFICATION_ID else MONTHLY_GOAL_NOTIFICATION_ID,
                notification
            )
        } catch (_: SecurityException) {
            // Permission revoked concurrently
        }
    }
}
