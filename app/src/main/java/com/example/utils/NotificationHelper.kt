package com.example.utils

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.R
import com.example.core.Constants

object NotificationHelper {

    private const val SILENT_CHANNEL_ID = "${Constants.NOTIFICATION_CHANNEL_ID}_silent"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val defaultSound = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val audioAttrs = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()

            val soundChannel = NotificationChannel(
                Constants.NOTIFICATION_CHANNEL_ID,
                Constants.OFFICIAL_APP_NAME,
                NotificationManager.IMPORTANCE_HIGH,
            ).apply {
                description = "Shop alerts for dues, stock, expiry, sales, and cashbook reminders"
                enableVibration(true)
                if (defaultSound != null) {
                    setSound(defaultSound, audioAttrs)
                }
            }
            manager.createNotificationChannel(soundChannel)

            val silentChannel = NotificationChannel(
                SILENT_CHANNEL_ID,
                "${Constants.OFFICIAL_APP_NAME} (Silent)",
                NotificationManager.IMPORTANCE_DEFAULT,
            ).apply {
                description = "Silent shop alerts without notification sound"
                enableVibration(false)
                setSound(null, null)
            }
            manager.createNotificationChannel(silentChannel)
        }
    }

    /**
     * Posts a local notification. Returns true if the notification was successfully dispatched
     * to the OS notification tray (so callers avoid double-playing sound in the foreground).
     */
    fun showOfflineAlert(context: Context, title: String, message: String, playSound: Boolean): Boolean {
        ensureChannel(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return false
        }
        val channelId = if (playSound) Constants.NOTIFICATION_CHANNEL_ID else SILENT_CHANNEL_ID
        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher_round)
            .setContentTitle(title)
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(if (playSound) NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
        if (!playSound) {
            builder.setSilent(true)
        } else {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            if (uri != null) builder.setSound(uri)
        }
        return try {
            NotificationManagerCompat.from(context)
                .notify((System.currentTimeMillis() % 100000).toInt(), builder.build())
            true
        } catch (_: SecurityException) {
            false
        }
    }

    fun playAlertTone(context: Context, enabled: Boolean = true, forcePreview: Boolean = false) {
        SoundEffectHelper.playAlertTone(context, enabled = enabled, forcePreview = forcePreview)
    }
}
