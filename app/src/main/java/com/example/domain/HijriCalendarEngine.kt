package com.example.domain

import java.util.Calendar
import java.util.TimeZone
import kotlin.math.floor

/**
 * Pure Kotlin Kuwaiti / Tabular Islamic Hijri Calendar converter with regional
 * moon-sighting offset support (-2 to +2 days). Compatible with minSdk 24+.
 */
object HijriCalendarEngine {

  private val monthsEn = listOf(
    "Muharram",
    "Safar",
    "Rabi' al-Awwal",
    "Rabi' al-Thani",
    "Jumada al-Ula",
    "Jumada al-Akhirah",
    "Rajab",
    "Sha'ban",
    "Ramadan",
    "Shawwal",
    "Dhul-Qa'dah",
    "Dhul-Hijjah",
  )

  private val monthsUr = listOf(
    "محرم الحرام",
    "صفر المظفر",
    "ربیع الاول",
    "ربیع الثانی",
    "جمادی الاول",
    "جمادی الثانی",
    "رجب المرجب",
    "شعبان المعظم",
    "رمضان المبارک",
    "شوال المکرم",
    "ذوالقعدہ",
    "ذوالحجہ",
  )

  val importantEvents: List<IslamicEvent> = listOf(
    IslamicEvent(1, 1, "Islamic New Year", "نیا اسلامی سال", "1st of Muharram", "محرم کی پہلی تاریخ"),
    IslamicEvent(1, 10, "Day of Ashura", "یومِ عاشورہ", "10th of Muharram", "10 محرم الحرام"),
    IslamicEvent(3, 12, "Eid Milad-un-Nabi (PBUH)", "عید میلاد النبی ﷺ", "12th of Rabi' al-Awwal", "12 ربیع الاول"),
    IslamicEvent(7, 27, "Shab-e-Miraj", "شبِ معراج", "27th night of Rajab", "27 رجب کی شب"),
    IslamicEvent(8, 15, "Shab-e-Barat", "شبِ برات", "15th night of Sha'ban", "15 شعبان کی شب"),
    IslamicEvent(9, 1, "Start of Ramadan", "آغازِ رمضان", "1st day of fasting", "ماہِ صیام کا پہلا دن"),
    IslamicEvent(9, 27, "Laylat al-Qadr (Observed)", "شبِ قدر", "27th night of Ramadan", "27 رمضان المبارک"),
    IslamicEvent(10, 1, "Eid ul-Fitr", "عید الفطر", "1st of Shawwal", "یکم شوال المکرم"),
    IslamicEvent(12, 9, "Day of Arafah", "یومِ عرفہ", "9th of Dhul-Hijjah", "9 ذوالحجہ"),
    IslamicEvent(12, 10, "Eid ul-Adha", "عید الاضحیٰ", "10th of Dhul-Hijjah", "10 ذوالحجہ"),
  )

  fun monthName(month: Int, isUrdu: Boolean): String {
    val idx = (month - 1).coerceIn(0, 11)
    return if (isUrdu) monthsUr[idx] else monthsEn[idx]
  }

  /**
   * Converts Gregorian date (year, month 1..12, day 1..31) to HijriDate
   * applying the user's regional moon-sighting adjustment (-2..+2 days).
   */
  fun gregorianToHijri(
    year: Int,
    month: Int,
    day: Int,
    adjustmentDays: Int = 0,
  ): HijriDate {
    val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
      set(Calendar.YEAR, year)
      set(Calendar.MONTH, month - 1)
      set(Calendar.DAY_OF_MONTH, day)
      set(Calendar.HOUR_OF_DAY, 12)
      set(Calendar.MINUTE, 0)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
      add(Calendar.DAY_OF_MONTH, adjustmentDays)
    }
    return kuwaitiFromGregorian(
      cal.get(Calendar.YEAR),
      cal.get(Calendar.MONTH) + 1,
      cal.get(Calendar.DAY_OF_MONTH),
    )
  }

  /**
   * Converts a HijriDate back to Gregorian Calendar (year, month 1..12, day 1..31),
   * factoring in the inverse of moon-sighting adjustment so calendar grids align.
   */
  fun hijriToGregorian(
    hijri: HijriDate,
    adjustmentDays: Int = 0,
  ): Triple<Int, Int, Int> {
    val jdn = hijriToJulianDay(hijri.year, hijri.month, hijri.day) - adjustmentDays
    return julianDayToGregorian(jdn)
  }

  fun isLeapHijriYear(hijriYear: Int): Boolean {
    return ((11 * hijriYear + 14) % 30) < 11
  }

  fun daysInHijriMonth(hijriYear: Int, hijriMonth: Int): Int {
    return if (hijriMonth % 2 == 1 || (hijriMonth == 12 && isLeapHijriYear(hijriYear))) {
      30
    } else {
      29
    }
  }

  fun eventsForMonth(hijriMonth: Int): List<IslamicEvent> =
    importantEvents.filter { it.hijriMonth == hijriMonth }

  fun eventForDate(hijri: HijriDate): IslamicEvent? =
    importantEvents.firstOrNull { it.hijriMonth == hijri.month && it.hijriDay == hijri.day }

  /**
   * Generates a 30-day Ramadan schedule for either the current Ramadan (if currently Ramadan)
   * or the upcoming Ramadan Hijri year.
   */
  fun generateRamadanSchedule(
    currentHijri: HijriDate,
    location: CityLocation,
    method: CalculationMethod,
    asrMethod: AsrMethod,
    adjustments: PrayerAdjustments,
    hijriAdjustmentDays: Int,
  ): Pair<Int, List<RamadanDaySchedule>> {
    val targetRamadanYear = if (currentHijri.month <= 9) {
      currentHijri.year
    } else {
      currentHijri.year + 1
    }
    val daysCount = daysInHijriMonth(targetRamadanYear, 9)
    val list = (1..daysCount).map { rDay ->
      val (gYear, gMonth, gDay) = hijriToGregorian(
        HijriDate(targetRamadanYear, 9, rDay),
        adjustmentDays = hijriAdjustmentDays,
      )
      val times = PrayerCalculator.calculateForDate(
        year = gYear,
        month = gMonth,
        day = gDay,
        latitude = location.latitude,
        longitude = location.longitude,
        timeZoneId = location.timeZoneId,
        method = method,
        asrMethod = asrMethod,
        adjustments = adjustments,
        isRamadan = true,
      )
      RamadanDaySchedule(
        ramadanDay = rDay,
        gregorianYear = gYear,
        gregorianMonth = gMonth,
        gregorianDay = gDay,
        sehriEndMillis = times.sehriEndMillis,
        fajrMillis = times.fajrMillis,
        iftarMillis = times.iftarMillis,
      )
    }
    return targetRamadanYear to list
  }

  private fun kuwaitiFromGregorian(year: Int, month: Int, day: Int): HijriDate {
    var m = month
    var y = year
    if (m < 3) {
      y -= 1
      m += 12
    }
    var a = floor(y / 100.0).toInt()
    var b = 2 - a + floor(a / 4.0).toInt()
    if (y < 1583) b = 0
    if (y == 1582) {
      if (m > 10) b = -10
      if (m == 10) {
        b = 0
        if (day > 4) b = -10
      }
    }

    val jd = floor(365.25 * (y + 4716)).toInt() +
      floor(30.6001 * (m + 1)).toInt() + day + b - 1524

    val iYear = 10631.0 / 30.0
    val epochAstro = 1948084.0
    val shift1 = 8.01 / 60.0

    var z = jd - epochAstro
    val cyc = floor(z / 10631.0).toInt()
    z -= 10631.0 * cyc
    val j = floor((z - shift1) / iYear).toInt()
    val iy = 30 * cyc + j
    z -= floor(j * iYear + shift1)
    var im = floor((z + 28.5001) / 29.5).toInt()
    if (im == 13) im = 12
    val id = (z - floor(29.5001 * im - 29.0)).toInt().coerceIn(1, 30)

    return HijriDate(year = iy, month = im, day = id)
  }

  private fun hijriToJulianDay(year: Int, month: Int, day: Int): Int {
    val iYear = 10631.0 / 30.0
    val epochAstro = 1948084
    val shift1 = 8.01 / 60.0
    val cyc = floor((year) / 30.0).toInt()
    val remYear = year - 30 * cyc
    val dayOfYear = floor(29.5001 * month - 29.0).toInt() + day
    return epochAstro + 10631 * cyc + floor(remYear * iYear + shift1).toInt() + dayOfYear
  }

  private fun julianDayToGregorian(jdn: Int): Triple<Int, Int, Int> {
    val f = jdn + 1401 + (((4 * jdn + 274277) / 146097) * 3) / 4 - 38
    val e = 4 * f + 3
    val g = (e % 1461) / 4
    val h = 5 * g + 2
    val day = (h % 153) / 5 + 1
    val month = ((h / 153) + 2) % 12 + 1
    val year = (e / 1461) - 4716 + (12 + 2 - month) / 12
    return Triple(year, month, day)
  }
}
