package com.example.notifications

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.data.PreferencesRepository
import com.example.domain.NotificationMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class PrayerAlarmReceiver : BroadcastReceiver() {

  override fun onReceive(context: Context, intent: Intent) {
    val notifId = intent.getIntExtra(EXTRA_NOTIFICATION_ID, 4100)
    val title = intent.getStringExtra(EXTRA_TITLE) ?: "Prayer Reminder"
    val body = intent.getStringExtra(EXTRA_BODY) ?: "It is time for prayer."
    val mode = NotificationMode.fromId(intent.getStringExtra(EXTRA_MODE_ID))
    val isRamadan = intent.getBooleanExtra(EXTRA_IS_RAMADAN, false)

    NotificationHelper.showPrayerNotification(
      context = context,
      notificationId = notifId,
      title = title,
      body = body,
      mode = mode,
      isRamadanAlert = isRamadan,
    )

    // Reschedule upcoming prayers so the cycle continues reliably day after day
    val pendingResult = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
      try {
        val prefs = PreferencesRepository(context).preferencesFlow.first()
        PrayerAlarmScheduler.scheduleUpcomingPrayers(context, prefs)
      } finally {
        pendingResult.finish()
      }
    }
  }

  companion object {
    const val EXTRA_NOTIFICATION_ID = "extra_notif_id"
    const val EXTRA_TITLE = "extra_title"
    const val EXTRA_BODY = "extra_body"
    const val EXTRA_MODE_ID = "extra_mode_id"
    const val EXTRA_IS_RAMADAN = "extra_is_ramadan"
  }
}
