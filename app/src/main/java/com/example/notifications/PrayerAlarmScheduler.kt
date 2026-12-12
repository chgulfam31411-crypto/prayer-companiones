package com.example.notifications

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.data.UserPreferences
import com.example.domain.AppLanguage
import com.example.domain.HijriCalendarEngine
import com.example.domain.PrayerCalculator
import com.example.domain.PrayerType
import com.example.i18n.stringsFor
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object PrayerAlarmScheduler {

  private const val REQ_CODE_BASE = 4100

  fun canScheduleExactAlarms(context: Context): Boolean {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      alarmManager.canScheduleExactAlarms()
    } else {
      true
    }
  }

  fun scheduleUpcomingPrayers(context: Context, prefs: UserPreferences) {
    val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    val now = System.currentTimeMillis()
    val tz = TimeZone.getTimeZone(prefs.location.timeZoneId)
    val strings = stringsFor(prefs.language)
    val timeFormatter = SimpleDateFormat("h:mm a", Locale.ENGLISH).apply { timeZone = tz }

    val todayCal = Calendar.getInstance(tz).apply { timeInMillis = now }
    val tomorrowCal = Calendar.getInstance(tz).apply {
      timeInMillis = now
      add(Calendar.DAY_OF_MONTH, 1)
    }

    val todayHijri = HijriCalendarEngine.gregorianToHijri(
      todayCal.get(Calendar.YEAR),
      todayCal.get(Calendar.MONTH) + 1,
      todayCal.get(Calendar.DAY_OF_MONTH),
      prefs.hijriAdjustmentDays,
    )
    val tomorrowHijri = HijriCalendarEngine.gregorianToHijri(
      tomorrowCal.get(Calendar.YEAR),
      tomorrowCal.get(Calendar.MONTH) + 1,
      tomorrowCal.get(Calendar.DAY_OF_MONTH),
      prefs.hijriAdjustmentDays,
    )

    val todayTimes = PrayerCalculator.calculateForDate(
      year = todayCal.get(Calendar.YEAR),
      month = todayCal.get(Calendar.MONTH) + 1,
      day = todayCal.get(Calendar.DAY_OF_MONTH),
      latitude = prefs.location.latitude,
      longitude = prefs.location.longitude,
      timeZoneId = prefs.location.timeZoneId,
      method = prefs.calculationMethod,
      asrMethod = prefs.asrMethod,
      adjustments = prefs.adjustments,
      isRamadan = todayHijri.month == 9,
    )
    val tomorrowTimes = PrayerCalculator.calculateForDate(
      year = tomorrowCal.get(Calendar.YEAR),
      month = tomorrowCal.get(Calendar.MONTH) + 1,
      day = tomorrowCal.get(Calendar.DAY_OF_MONTH),
      latitude = prefs.location.latitude,
      longitude = prefs.location.longitude,
      timeZoneId = prefs.location.timeZoneId,
      method = prefs.calculationMethod,
      asrMethod = prefs.asrMethod,
      adjustments = prefs.adjustments,
      isRamadan = tomorrowHijri.month == 9,
    )

    val reminderOffsetMs = prefs.reminderMinutesBefore * 60_000L
    val isUrdu = prefs.language == AppLanguage.URDU
    val cityName = if (isUrdu) prefs.location.nameUr else prefs.location.nameEn

    PrayerType.entries.forEachIndexed { index, prayer ->
      val reqCodeToday = REQ_CODE_BASE + index * 2
      val reqCodeTomorrow = REQ_CODE_BASE + index * 2 + 1
      cancelAlarm(context, alarmManager, reqCodeToday)
      cancelAlarm(context, alarmManager, reqCodeTomorrow)

      val enabled = prefs.enabledPrayers[prayer] == true
      if (!enabled) return@forEachIndexed

      val candidates = listOf(
        reqCodeToday to todayTimes.timeFor(prayer),
        reqCodeTomorrow to tomorrowTimes.timeFor(prayer),
      )

      candidates.forEach { (reqCode, prayerMs) ->
        val triggerMs = prayerMs - reminderOffsetMs
        if (triggerMs > now + 5_000L) {
          val pName = strings.prayerName(prayer)
          val formattedTime = timeFormatter.format(Date(prayerMs))
          val title = if (prefs.reminderMinutesBefore > 0) {
            if (isUrdu) {
              "$pName کی یاددہانی (${prefs.reminderMinutesBefore} منٹ قبل)"
            } else {
              "$pName Reminder (${prefs.reminderMinutesBefore}m before)"
            }
          } else {
            if (isUrdu) "$pName کا وقت ہو گیا ہے" else "Time for $pName"
          }
          val body = if (isUrdu) {
            "$cityName • $pName: $formattedTime"
          } else {
            "$cityName • $pName at $formattedTime"
          }
          scheduleSingleAlarm(
            context = context,
            alarmManager = alarmManager,
            requestCode = reqCode,
            triggerAtMillis = triggerMs,
            title = title,
            body = body,
            modeId = prefs.notificationMode.id,
            isRamadanAlert = false,
          )
        }
      }
    }

    // Ramadan Sehri & Iftar alerts when enabled and in Ramadan
    val sehriReq = REQ_CODE_BASE + 50
    val iftarReq = REQ_CODE_BASE + 51
    cancelAlarm(context, alarmManager, sehriReq)
    cancelAlarm(context, alarmManager, iftarReq)

    if (prefs.ramadanNotificationsEnabled) {
      val nextSehriMs = if (todayTimes.sehriEndMillis > now + 5_000L) {
        todayTimes.sehriEndMillis
      } else {
        tomorrowTimes.sehriEndMillis
      }
      val nextIftarMs = if (todayTimes.iftarMillis > now + 5_000L) {
        todayTimes.iftarMillis
      } else {
        tomorrowTimes.iftarMillis
      }

      if (todayHijri.month == 9 || tomorrowHijri.month == 9) {
        scheduleSingleAlarm(
          context = context,
          alarmManager = alarmManager,
          requestCode = sehriReq,
          triggerAtMillis = nextSehriMs,
          title = if (isUrdu) "سحری کا وقت ختم ہونے والا ہے" else "Sehri Time Ending",
          body = "$cityName • ${timeFormatter.format(Date(nextSehriMs))}",
          modeId = prefs.notificationMode.id,
          isRamadanAlert = true,
        )
        scheduleSingleAlarm(
          context = context,
          alarmManager = alarmManager,
          requestCode = iftarReq,
          triggerAtMillis = nextIftarMs,
          title = if (isUrdu) "افطار کا وقت ہو گیا ہے" else "Time for Iftar",
          body = "$cityName • ${timeFormatter.format(Date(nextIftarMs))}",
          modeId = prefs.notificationMode.id,
          isRamadanAlert = true,
        )
      }
    }
  }

  private fun scheduleSingleAlarm(
    context: Context,
    alarmManager: AlarmManager,
    requestCode: Int,
    triggerAtMillis: Long,
    title: String,
    body: String,
    modeId: String,
    isRamadanAlert: Boolean,
  ) {
    val intent = Intent(context, PrayerAlarmReceiver::class.java).apply {
      putExtra(PrayerAlarmReceiver.EXTRA_NOTIFICATION_ID, requestCode)
      putExtra(PrayerAlarmReceiver.EXTRA_TITLE, title)
      putExtra(PrayerAlarmReceiver.EXTRA_BODY, body)
      putExtra(PrayerAlarmReceiver.EXTRA_MODE_ID, modeId)
      putExtra(PrayerAlarmReceiver.EXTRA_IS_RAMADAN, isRamadanAlert)
    }
    val pi = PendingIntent.getBroadcast(
      context,
      requestCode,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
    try {
      if (canScheduleExactAlarms(context)) {
        alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
      } else {
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
      }
    } catch (_: SecurityException) {
      alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pi)
    }
  }

  private fun cancelAlarm(context: Context, alarmManager: AlarmManager, requestCode: Int) {
    val intent = Intent(context, PrayerAlarmReceiver::class.java)
    val pi = PendingIntent.getBroadcast(
      context,
      requestCode,
      intent,
      PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
    )
    if (pi != null) {
      alarmManager.cancel(pi)
      pi.cancel()
    }
  }
}
