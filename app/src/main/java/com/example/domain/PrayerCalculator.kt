package com.example.domain

import java.util.Calendar
import java.util.TimeZone
import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.asin
import kotlin.math.atan
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin
import kotlin.math.tan

/**
 * Astronomical solar prayer time calculator based on Jean Meeus / PrayTimes equations.
 * Works 100% offline with zero invented values.
 */
object PrayerCalculator {

  private const val DEG_TO_RAD = Math.PI / 180.0
  private const val RAD_TO_DEG = 180.0 / Math.PI
  private const val MS_PER_HOUR = 3_600_000.0
  private const val MS_PER_MINUTE = 60_000L

  fun calculateForDate(
    year: Int,
    month: Int, // 1..12
    day: Int,
    latitude: Double,
    longitude: Double,
    timeZoneId: String,
    method: CalculationMethod,
    asrMethod: AsrMethod,
    adjustments: PrayerAdjustments = PrayerAdjustments(),
    isRamadan: Boolean = false,
  ): DailyPrayerTimes {
    val tz = TimeZone.getTimeZone(timeZoneId)
    val dayStartCal = Calendar.getInstance(tz).apply {
      set(Calendar.YEAR, year)
      set(Calendar.MONTH, month - 1)
      set(Calendar.DAY_OF_MONTH, day)
      set(Calendar.HOUR_OF_DAY, 0)
      set(Calendar.MINUTE, 0)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
    }
    val noonCal = Calendar.getInstance(tz).apply {
      timeInMillis = dayStartCal.timeInMillis
      set(Calendar.HOUR_OF_DAY, 12)
    }
    val tzOffsetHours = tz.getOffset(noonCal.timeInMillis) / MS_PER_HOUR
    val jd = julianDate(year, month, day) - longitude / (15.0 * 24.0)

    val (declinationDeg, eqtHours) = sunPosition(jd)

    val dhuhrHours = 12.0 + tzOffsetHours - (longitude / 15.0) - eqtHours
    val sunriseAngle = 0.8333
    val sunriseDelta = sunHourAngleHours(latitude, declinationDeg, sunriseAngle)
    val sunriseHours = dhuhrHours - (sunriseDelta ?: 6.0)
    val sunsetHours = dhuhrHours + (sunriseDelta ?: 6.0)

    val fajrDelta = sunHourAngleHours(latitude, declinationDeg, method.fajrAngle)
    val fajrHours = if (fajrDelta != null) {
      dhuhrHours - fajrDelta
    } else {
      // High-latitude 1/7th night safeguard
      val nightDuration = 24.0 - (sunsetHours - sunriseHours)
      sunriseHours - nightDuration / 7.0
    }

    val asrHours = computeAsrHours(
      dhuhrHours = dhuhrHours,
      latitude = latitude,
      declinationDeg = declinationDeg,
      shadowFactor = asrMethod.shadowFactor,
    )

    val maghribHours = if (method.maghribAngle != null) {
      val maghribDelta = sunHourAngleHours(latitude, declinationDeg, method.maghribAngle)
      if (maghribDelta != null) dhuhrHours + maghribDelta else sunsetHours
    } else {
      sunsetHours
    }

    val ishaHours = when {
      method.ishaMinutesAfterMaghrib != null -> {
        val extraMinutes = if (method == CalculationMethod.MAKKAH && isRamadan) {
          120.0
        } else {
          method.ishaMinutesAfterMaghrib.toDouble()
        }
        maghribHours + extraMinutes / 60.0
      }
      method.ishaAngle != null -> {
        val ishaDelta = sunHourAngleHours(latitude, declinationDeg, method.ishaAngle)
        if (ishaDelta != null) {
          dhuhrHours + ishaDelta
        } else {
          val nightDuration = 24.0 - (sunsetHours - sunriseHours)
          sunsetHours + nightDuration / 7.0
        }
      }
      else -> maghribHours + 1.5
    }

    val baseMillis = dayStartCal.timeInMillis
    val fajrMs = hoursToMillis(baseMillis, fajrHours) + adjustments.fajrMin * MS_PER_MINUTE
    val sunriseMs = hoursToMillis(baseMillis, sunriseHours) + adjustments.sunriseMin * MS_PER_MINUTE
    val dhuhrMs = hoursToMillis(baseMillis, dhuhrHours) + adjustments.dhuhrMin * MS_PER_MINUTE
    val asrMs = hoursToMillis(baseMillis, asrHours) + adjustments.asrMin * MS_PER_MINUTE
    val maghribMs = hoursToMillis(baseMillis, maghribHours) + adjustments.maghribMin * MS_PER_MINUTE
    val ishaMs = hoursToMillis(baseMillis, ishaHours) + adjustments.ishaMin * MS_PER_MINUTE

    // Sehri (Imsak) ends 10 minutes before Fajr per standard Pakistan & South Asian precaution
    val sehriMs = fajrMs - 10L * MS_PER_MINUTE

    return DailyPrayerTimes(
      year = year,
      month = month,
      day = day,
      fajrMillis = fajrMs,
      sunriseMillis = sunriseMs,
      dhuhrMillis = dhuhrMs,
      asrMillis = asrMs,
      maghribMillis = maghribMs,
      ishaMillis = ishaMs,
      sehriEndMillis = sehriMs,
      iftarMillis = maghribMs,
      calculationMethod = method,
      asrMethod = asrMethod,
    )
  }

  fun calculateForToday(
    nowMillis: Long,
    location: CityLocation,
    method: CalculationMethod,
    asrMethod: AsrMethod,
    adjustments: PrayerAdjustments,
    isRamadan: Boolean = false,
  ): DailyPrayerTimes {
    val tz = TimeZone.getTimeZone(location.timeZoneId)
    val cal = Calendar.getInstance(tz).apply { timeInMillis = nowMillis }
    return calculateForDate(
      year = cal.get(Calendar.YEAR),
      month = cal.get(Calendar.MONTH) + 1,
      day = cal.get(Calendar.DAY_OF_MONTH),
      latitude = location.latitude,
      longitude = location.longitude,
      timeZoneId = location.timeZoneId,
      method = method,
      asrMethod = asrMethod,
      adjustments = adjustments,
      isRamadan = isRamadan,
    )
  }

  fun findNextPrayer(
    nowMillis: Long,
    today: DailyPrayerTimes,
    tomorrow: DailyPrayerTimes,
  ): NextPrayerInfo {
    val ordered = listOf(
      PrayerType.FAJR to today.fajrMillis,
      PrayerType.SUNRISE to today.sunriseMillis,
      PrayerType.DHUHR to today.dhuhrMillis,
      PrayerType.ASR to today.asrMillis,
      PrayerType.MAGHRIB to today.maghribMillis,
      PrayerType.ISHA to today.ishaMillis,
    )

    // Only consider Fard prayers for the "Next Prayer" countdown unless Sunrise is useful?
    // Standard Islamic apps count down to the 5 daily prayers (or Sunrise if between Fajr and Sunrise).
    // Let's count down to the next Fard prayer, while also highlighting Sunrise in the timeline!
    val fardOnly = ordered.filter { it.first.isFard }
    for (index in fardOnly.indices) {
      val (prayer, triggerMs) = fardOnly[index]
      if (triggerMs > nowMillis) {
        val prevMs = if (index == 0) {
          today.fajrMillis - 8 * 3_600_000L
        } else {
          fardOnly[index - 1].second
        }
        val totalWindow = (triggerMs - prevMs).coerceAtLeast(1L)
        val elapsed = (nowMillis - prevMs).coerceIn(0L, totalWindow)
        return NextPrayerInfo(
          prayer = prayer,
          triggerTimeMillis = triggerMs,
          remainingSeconds = ((triggerMs - nowMillis) / 1000L).coerceAtLeast(0L),
          progressFraction = (elapsed.toFloat() / totalWindow.toFloat()).coerceIn(0f, 1f),
        )
      }
    }

    // Past Isha: next prayer is tomorrow's Fajr
    val nextFajr = tomorrow.fajrMillis
    val totalWindow = (nextFajr - today.ishaMillis).coerceAtLeast(1L)
    val elapsed = (nowMillis - today.ishaMillis).coerceIn(0L, totalWindow)
    return NextPrayerInfo(
      prayer = PrayerType.FAJR,
      triggerTimeMillis = nextFajr,
      remainingSeconds = ((nextFajr - nowMillis) / 1000L).coerceAtLeast(0L),
      progressFraction = (elapsed.toFloat() / totalWindow.toFloat()).coerceIn(0f, 1f),
    )
  }

  fun getPrayerWindowInfo(
    prayer: PrayerType,
    nowMillis: Long,
    dayPrayers: DailyPrayerTimes,
    tomorrowPrayers: DailyPrayerTimes? = null,
  ): PrayerWindowInfo? {
    if (!prayer.isFard) return null
    val start = dayPrayers.timeFor(prayer)
    val end = dayPrayers.endTimeFor(prayer, tomorrowPrayers) ?: return null
    val totalMinutes = ((end - start) / MS_PER_MINUTE).toInt().coerceAtLeast(1)
    return when {
      nowMillis < start -> PrayerWindowInfo(
        startMillis = start,
        endMillis = end,
        status = PrayerWindowStatus.UPCOMING,
        minutesRemainingToPray = totalMinutes,
        minutesUntilStart = ((start - nowMillis) / MS_PER_MINUTE).toInt().coerceAtLeast(1),
        totalWindowMinutes = totalMinutes,
      )
      nowMillis < end -> PrayerWindowInfo(
        startMillis = start,
        endMillis = end,
        status = PrayerWindowStatus.ACTIVE,
        minutesRemainingToPray = ((end - nowMillis) / MS_PER_MINUTE).toInt().coerceAtLeast(1),
        minutesUntilStart = 0,
        totalWindowMinutes = totalMinutes,
      )
      else -> PrayerWindowInfo(
        startMillis = start,
        endMillis = end,
        status = PrayerWindowStatus.ENDED,
        minutesRemainingToPray = 0,
        minutesUntilStart = 0,
        totalWindowMinutes = totalMinutes,
      )
    }
  }

  private fun julianDate(year: Int, month: Int, day: Int): Double {
    var y = year
    var m = month
    if (m <= 2) {
      y -= 1
      m += 12
    }
    val a = floor(y / 100.0)
    val b = 2.0 - a + floor(a / 4.0)
    return floor(365.25 * (y + 4716)) + floor(30.6001 * (m + 1)) + day + b - 1524.5
  }

  private fun sunPosition(jd: Double): Pair<Double, Double> {
    val d = jd - 2451545.0
    val g = fixAngle(357.529 + 0.98560028 * d)
    val q = fixAngle(280.459 + 0.98564736 * d)
    val l = fixAngle(q + 1.915 * sinDeg(g) + 0.020 * sinDeg(2.0 * g))
    val e = 23.439 - 0.00000036 * d

    val ra = atan2Deg(cosDeg(e) * sinDeg(l), cosDeg(l)) / 15.0
    val decl = asinDeg(sinDeg(e) * sinDeg(l))
    val eqt = q / 15.0 - fixHour(ra)
    return decl to eqt
  }

  private fun sunHourAngleHours(
    latitude: Double,
    declinationDeg: Double,
    angleBelowHorizonDeg: Double,
  ): Double? {
    val numerator = -sinDeg(angleBelowHorizonDeg) - sinDeg(latitude) * sinDeg(declinationDeg)
    val denominator = cosDeg(latitude) * cosDeg(declinationDeg)
    if (abs(denominator) < 1e-9) return null
    val cosOmega = numerator / denominator
    if (cosOmega < -1.0 || cosOmega > 1.0) return null
    return acosDeg(cosOmega) / 15.0
  }

  private fun computeAsrHours(
    dhuhrHours: Double,
    latitude: Double,
    declinationDeg: Double,
    shadowFactor: Double,
  ): Double {
    val angleRad = atan(1.0 / (shadowFactor + tan(abs(latitude - declinationDeg) * DEG_TO_RAD)))
    val asrAltitudeDeg = angleRad * RAD_TO_DEG
    val numerator = sinDeg(asrAltitudeDeg) - sinDeg(latitude) * sinDeg(declinationDeg)
    val denominator = cosDeg(latitude) * cosDeg(declinationDeg)
    val cosOmega = (numerator / denominator).coerceIn(-1.0, 1.0)
    return dhuhrHours + acosDeg(cosOmega) / 15.0
  }

  private fun hoursToMillis(dayStartMillis: Long, hours: Double): Long {
    // Round to nearest minute for clean prayer schedules
    val roundedMinutes = kotlin.math.round(hours * 60.0).toLong()
    return dayStartMillis + roundedMinutes * MS_PER_MINUTE
  }

  private fun sinDeg(d: Double): Double = sin(d * DEG_TO_RAD)
  private fun cosDeg(d: Double): Double = cos(d * DEG_TO_RAD)
  private fun tanDeg(d: Double): Double = tan(d * DEG_TO_RAD)
  private fun asinDeg(x: Double): Double = asin(x.coerceIn(-1.0, 1.0)) * RAD_TO_DEG
  private fun acosDeg(x: Double): Double = acos(x.coerceIn(-1.0, 1.0)) * RAD_TO_DEG
  private fun atan2Deg(y: Double, x: Double): Double = atan2(y, x) * RAD_TO_DEG

  private fun fixAngle(a: Double): Double {
    var v = a % 360.0
    if (v < 0) v += 360.0
    return v
  }

  private fun fixHour(a: Double): Double {
    var v = a % 24.0
    if (v < 0) v += 24.0
    return v
  }
}
