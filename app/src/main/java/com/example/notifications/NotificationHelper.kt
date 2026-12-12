package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.ContentResolver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.domain.NotificationMode

object NotificationHelper {

  const val CHANNEL_AZAN = "prayer_azan_channel"
  const val CHANNEL_SIMPLE = "prayer_simple_channel"
  const val CHANNEL_RAMADAN = "ramadan_channel"

  fun ensureChannels(context: Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
    val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    val azanSoundUri = Uri.parse(
      "${ContentResolver.SCHEME_ANDROID_RESOURCE}://${context.packageName}/${R.raw.azan_chime}",
    )
    val audioAttrs = AudioAttributes.Builder()
      .setUsage(AudioAttributes.USAGE_NOTIFICATION)
      .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
      .build()

    val azanChannel = NotificationChannel(
      CHANNEL_AZAN,
      context.getString(R.string.channel_azan_name),
      NotificationManager.IMPORTANCE_HIGH,
    ).apply {
      description = context.getString(R.string.channel_azan_desc)
      setSound(azanSoundUri, audioAttrs)
      enableVibration(true)
    }

    val simpleChannel = NotificationChannel(
      CHANNEL_SIMPLE,
      context.getString(R.string.channel_simple_name),
      NotificationManager.IMPORTANCE_DEFAULT,
    ).apply {
      description = context.getString(R.string.channel_simple_desc)
      enableVibration(true)
    }

    val ramadanChannel = NotificationChannel(
      CHANNEL_RAMADAN,
      context.getString(R.string.channel_ramadan_name),
      NotificationManager.IMPORTANCE_HIGH,
    ).apply {
      description = context.getString(R.string.channel_ramadan_desc)
      setSound(azanSoundUri, audioAttrs)
      enableVibration(true)
    }

    manager.createNotificationChannel(azanChannel)
    manager.createNotificationChannel(simpleChannel)
    manager.createNotificationChannel(ramadanChannel)
  }

  fun hasNotificationPermission(context: Context): Boolean {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.POST_NOTIFICATIONS,
      ) == PackageManager.PERMISSION_GRANTED
    } else {
      true
    }
  }

  fun showPrayerNotification(
    context: Context,
    notificationId: Int,
    title: String,
    body: String,
    mode: NotificationMode,
    isRamadanAlert: Boolean = false,
  ) {
    ensureChannels(context)
    if (!hasNotificationPermission(context)) return

    val channelId = when {
      mode == NotificationMode.SILENT -> CHANNEL_SIMPLE
      isRamadanAlert -> CHANNEL_RAMADAN
      mode == NotificationMode.FULL_AZAN -> CHANNEL_AZAN
      else -> CHANNEL_SIMPLE
    }

    val openIntent = Intent(context, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
    val pendingIntent = PendingIntent.getActivity(
      context,
      notificationId,
      openIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    val builder = NotificationCompat.Builder(context, channelId)
      .setSmallIcon(R.drawable.ic_launcher_foreground)
      .setContentTitle(title)
      .setContentText(body)
      .setStyle(NotificationCompat.BigTextStyle().bigText(body))
      .setContentIntent(pendingIntent)
      .setAutoCancel(true)
      .setPriority(
        if (mode == NotificationMode.SILENT) {
          NotificationCompat.PRIORITY_LOW
        } else {
          NotificationCompat.PRIORITY_HIGH
        },
      )

    if (mode == NotificationMode.SILENT) {
      builder.setSilent(true)
    }

    try {
      NotificationManagerCompat.from(context).notify(notificationId, builder.build())
    } catch (_: SecurityException) {
      // User revoked POST_NOTIFICATIONS runtime permission
    }
  }
}
