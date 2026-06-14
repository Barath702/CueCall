package com.example

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import android.util.Log

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val callId = intent.getIntExtra("CALL_ID", -1)
        if (callId == -1) return

        Log.d("AlarmReceiver", "Executing alarm for call $callId")

        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val sharedPrefs = context.getSharedPreferences("CueCallPrefs", Context.MODE_PRIVATE)
        val defaultRingtoneStr = sharedPrefs.getString("default_ringtone", null)
        val ringtoneUri = if (defaultRingtoneStr.isNullOrEmpty()) {
            android.provider.Settings.System.DEFAULT_ALARM_ALERT_URI
        } else {
            android.net.Uri.parse(defaultRingtoneStr)
        }
        
        val channelId = "calls_channel_${ringtoneUri.hashCode()}"

        // Create channel
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(channelId, "Scheduled Calls", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Notifications for scheduled calls"
                val audioAttributes = android.media.AudioAttributes.Builder()
                    .setContentType(android.media.AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .setUsage(android.media.AudioAttributes.USAGE_ALARM)
                    .build()
                setSound(ringtoneUri, audioAttributes)
            }
            notificationManager.createNotificationChannel(channel)
        }

        val fullScreenIntent = Intent(context, CallActivity::class.java).apply {
            putExtra("CALL_ID", callId)
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val fullScreenPendingIntent = PendingIntent.getActivity(
            context,
            callId,
            fullScreenIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        
        val notificationBuilder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_menu_call)
            .setContentTitle("Scheduled Call")
            .setContentText("CueCall is starting your scheduled call")
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVibrate(longArrayOf(1000, 1000, 1000, 1000, 1000))
            .setFullScreenIntent(fullScreenPendingIntent, true)
            .setOngoing(true)
            .setAutoCancel(false)

        val notification = notificationBuilder.build().apply {
            flags = flags or android.app.Notification.FLAG_INSISTENT
        }
        notificationManager.notify(callId, notification)
    }
}
