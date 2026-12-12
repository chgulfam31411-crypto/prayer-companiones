package com.example

import com.example.domain.AsrMethod
import com.example.domain.CalculationMethod
import com.example.domain.CityCatalog
import com.example.domain.HijriCalendarEngine
import com.example.domain.PrayerAdjustments
import com.example.domain.PrayerCalculator
import com.example.domain.QiblaCalculator
import java.util.Calendar
import java.util.TimeZone
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PrayerEnginesTest {

  @Test
  fun islamabadPrayerSchedule_isChronologicalAndHanafiLaterThanShafii() {
    val islamabad = CityCatalog.defaultCity
    val hanafi = PrayerCalculator.calculateForDate(
      year = 2026,
      month = 12,
      day = 8,
      latitude = islamabad.latitude,
      longitude = islamabad.longitude,
      timeZoneId = islamabad.timeZoneId,
      method = CalculationMethod.KARACHI,
      asrMethod = AsrMethod.HANAFI,
    )
    val shafii = PrayerCalculator.calculateForDate(
      year = 2026,
      month = 12,
      day = 8,
      latitude = islamabad.latitude,
      longitude = islamabad.longitude,
      timeZoneId = islamabad.timeZoneId,
      method = CalculationMethod.KARACHI,
      asrMethod = AsrMethod.SHAFII,
    )

    assertTrue(hanafi.sehriEndMillis < hanafi.fajrMillis)
    assertTrue(hanafi.fajrMillis < hanafi.sunriseMillis)
    assertTrue(hanafi.sunriseMillis < hanafi.dhuhrMillis)
    assertTrue(hanafi.dhuhrMillis < hanafi.asrMillis)
    assertTrue(hanafi.asrMillis < hanafi.maghribMillis)
    assertTrue(hanafi.maghribMillis < hanafi.ishaMillis)
    assertEquals(hanafi.maghribMillis, hanafi.iftarMillis)
    assertTrue("Hanafi Asr must be later than Shafi'i Asr", hanafi.asrMillis > shafii.asrMillis)

    val cal = Calendar.getInstance(TimeZone.getTimeZone("Asia/Karachi")).apply {
      timeInMillis = hanafi.dhuhrMillis
    }
    val dhuhrMinutesOfDay = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
    assertTrue("Expected Islamabad Dhuhr near solar noon, got $dhuhrMinutesOfDay", dhuhrMinutesOfDay in (11 * 60 + 50)..(12 * 60 + 20))
  }

  @Test
  fun manualAdjustment_shiftsPrayerTimeExactMinutes() {
    val islamabad = CityCatalog.defaultCity
    val base = PrayerCalculator.calculateForDate(
      year = 2026,
      month = 12,
      day = 8,
      latitude = islamabad.latitude,
      longitude = islamabad.longitude,
      timeZoneId = islamabad.timeZoneId,
      method = CalculationMethod.KARACHI,
      asrMethod = AsrMethod.HANAFI,
    )
    val adjusted = PrayerCalculator.calculateForDate(
      year = 2026,
      month = 12,
      day = 8,
      latitude = islamabad.latitude,
      longitude = islamabad.longitude,
      timeZoneId = islamabad.timeZoneId,
      method = CalculationMethod.KARACHI,
      asrMethod = AsrMethod.HANAFI,
      adjustments = PrayerAdjustments(fajrMin = 5, maghribMin = -3),
    )

    assertEquals(base.fajrMillis + 5 * 60_000L, adjusted.fajrMillis)
    assertEquals(base.maghribMillis - 3 * 60_000L, adjusted.maghribMillis)
  }

  @Test
  fun qiblaBearingAndDistance_areAccurateForIslamabadAndLondon() {
    val islamabad = CityCatalog.defaultCity
    val bearingIsb = QiblaCalculator.calculateQiblaBearing(islamabad.latitude, islamabad.longitude)
    val distIsb = QiblaCalculator.calculateDistanceToKaabaKm(islamabad.latitude, islamabad.longitude)
    assertTrue("Expected Islamabad Qibla ~255.9 deg, got $bearingIsb", bearingIsb in 253.0..258.0)
    assertTrue("Expected Islamabad distance ~3520 km, got $distIsb", distIsb in 3400.0..3650.0)

    val bearingLondon = QiblaCalculator.calculateQiblaBearing(51.5072, -0.1276)
    assertTrue("Expected London Qibla ~119 deg, got $bearingLondon", bearingLondon in 117.0..121.0)
  }

  @Test
  fun hijriCalendarAndRamadanSchedule_workWithMoonSightingOffset() {
    val baseHijri = HijriCalendarEngine.gregorianToHijri(2026, 12, 8, adjustmentDays = 0)
    val shiftedPlus = HijriCalendarEngine.gregorianToHijri(2026, 12, 8, adjustmentDays = 1)
    assertEquals(1448, baseHijri.year)
    assertTrue(shiftedPlus.day != baseHijri.day || shiftedPlus.month != baseHijri.month)

    val (rYear, schedule) = HijriCalendarEngine.generateRamadanSchedule(
      currentHijri = baseHijri,
      location = CityCatalog.defaultCity,
      method = CalculationMethod.KARACHI,
      asrMethod = AsrMethod.HANAFI,
      adjustments = PrayerAdjustments(),
      hijriAdjustmentDays = 0,
    )
    assertEquals(1448, rYear)
    assertTrue(schedule.size in 29..30)
    assertTrue(schedule.first().sehriEndMillis < schedule.first().fajrMillis)
    assertTrue(schedule.first().fajrMillis < schedule.first().iftarMillis)
  }

  @Test
  fun tasbeehCatalog_containsAstaghfirullahAndAllahuAkbarWithUniqueIds() {
    val items = com.example.domain.TasbeehCatalog.defaultItems
    assertTrue(items.any { it.id == "astaghfirullah" && it.titleUr.isNotBlank() })
    assertTrue(items.any { it.id == "allahu_akbar" && it.titleUr.isNotBlank() })
    assertEquals(items.size, items.map { it.id }.distinct().size)
  }

  @Test
  fun azadKashmirCities_arePresentAndComputeValidSchedules() {
    val ajkIds = listOf("muzaffarabad_ajk", "mirpur_ajk", "kotli_ajk", "bhimber_ajk")
    ajkIds.forEach { id ->
      val city = CityCatalog.cities.firstOrNull { it.id == id }
      assertTrue("Missing city $id", city != null)
      val times = PrayerCalculator.calculateForDate(
        year = 2026,
        month = 12,
        day = 9,
        latitude = city!!.latitude,
        longitude = city.longitude,
        timeZoneId = city.timeZoneId,
        method = CalculationMethod.KARACHI,
        asrMethod = AsrMethod.HANAFI,
      )
      assertTrue(times.fajrMillis < times.dhuhrMillis && times.dhuhrMillis < times.maghribMillis)
    }
  }

  @Test
  fun duaKalimaCatalog_containsAllSixKalimasNamazAndDailyCategories() {
    val items = com.example.domain.DuaKalimaCatalog.items
    val kalimas = items.filter { it.category == com.example.domain.DuaCategory.SIX_KALIMAS }
    val namaz = items.filter { it.category == com.example.domain.DuaCategory.NAMAZ_DUAS }
    val roza = items.filter { it.category == com.example.domain.DuaCategory.ROZA_RAMADAN }
    assertEquals(6, kalimas.size)
    assertTrue(namaz.size >= 8)
    assertTrue(roza.size >= 6)
    com.example.domain.DuaCategory.entries.forEach { cat ->
      assertTrue("Category $cat must have items", items.any { it.category == cat })
    }
    assertEquals(items.size, items.map { it.id }.distinct().size)
  }

  @Test
  fun kashmirTimeZonesAndExpandedCities_areConfiguredAndComputeValidSchedules() {
    val tzOptions = com.example.domain.TimeZoneCatalog.options
    assertTrue(tzOptions.any { it.id == "Asia/Karachi" })
    assertTrue(tzOptions.any { it.id == "Asia/Kolkata" })
    assertTrue(tzOptions.size >= 5)

    val kashmirIds = listOf("bagh_ajk", "rawalakot_ajk", "srinagar_km", "jammu_km")
    kashmirIds.forEach { id ->
      val city = CityCatalog.cities.firstOrNull { it.id == id }
      assertTrue("Missing city $id", city != null)
      val times = PrayerCalculator.calculateForDate(
        year = 2026,
        month = 12,
        day = 9,
        latitude = city!!.latitude,
        longitude = city.longitude,
        timeZoneId = city.timeZoneId,
        method = CalculationMethod.KARACHI,
        asrMethod = AsrMethod.HANAFI,
      )
      assertTrue(times.sehriEndMillis < times.fajrMillis)
      assertTrue(times.fajrMillis < times.dhuhrMillis)
      assertTrue(times.dhuhrMillis < times.asrMillis)
      assertTrue(times.asrMillis < times.maghribMillis)
      assertTrue(times.maghribMillis < times.ishaMillis)
    }
  }

  @Test
  fun jamaatSchedule_computesCorrectOffsetsAfterAzanAndExcludesSunrise() {
    val islamabad = CityCatalog.defaultCity
    val times = PrayerCalculator.calculateForDate(
      year = 2026,
      month = 12,
      day = 9,
      latitude = islamabad.latitude,
      longitude = islamabad.longitude,
      timeZoneId = islamabad.timeZoneId,
      method = CalculationMethod.KARACHI,
      asrMethod = AsrMethod.HANAFI,
    )
    val delays = com.example.domain.JamaatDelays(fajrMin = 25, dhuhrMin = 15, asrMin = 15, maghribMin = 5, ishaMin = 15)
    assertEquals(times.fajrMillis + 25 * 60_000L, times.jamaatTimeFor(com.example.domain.PrayerType.FAJR, delays))
    assertEquals(null, times.jamaatTimeFor(com.example.domain.PrayerType.SUNRISE, delays))
    assertEquals(times.dhuhrMillis + 15 * 60_000L, times.jamaatTimeFor(com.example.domain.PrayerType.DHUHR, delays))
    assertEquals(times.asrMillis + 15 * 60_000L, times.jamaatTimeFor(com.example.domain.PrayerType.ASR, delays))
    assertEquals(times.maghribMillis + 5 * 60_000L, times.jamaatTimeFor(com.example.domain.PrayerType.MAGHRIB, delays))
    assertEquals(times.ishaMillis + 15 * 60_000L, times.jamaatTimeFor(com.example.domain.PrayerType.ISHA, delays))
  }

  @Test
  fun themeModes_supportAllFourBlueAndGreenOptions() {
    val entries = com.example.ui.theme.ThemeMode.entries
    assertEquals(4, entries.size)
    assertEquals(false, com.example.ui.theme.ThemeMode.WHITE_BLUE.isDark)
    assertEquals(true, com.example.ui.theme.ThemeMode.DARK_GREEN.isDark)
    assertEquals(true, com.example.ui.theme.ThemeMode.DARK_BLUE.isDark)
    assertEquals(false, com.example.ui.theme.ThemeMode.WHITE_GREEN.isDark)

    assertEquals(com.example.ui.theme.ThemeMode.WHITE_BLUE, com.example.ui.theme.ThemeMode.fromStored("WHITE_BLUE"))
    assertEquals(com.example.ui.theme.ThemeMode.DARK_GREEN, com.example.ui.theme.ThemeMode.fromStored("DARK_GREEN"))
    assertEquals(com.example.ui.theme.ThemeMode.DARK_BLUE, com.example.ui.theme.ThemeMode.fromStored("DARK_BLUE"))
    assertEquals(com.example.ui.theme.ThemeMode.WHITE_GREEN, com.example.ui.theme.ThemeMode.fromStored("WHITE_GREEN"))
    assertEquals(com.example.ui.theme.ThemeMode.WHITE_BLUE, com.example.ui.theme.ThemeMode.fromStored("UNKNOWN"))
  }

  @Test
  fun prayerWindowInfo_computesRemainingMinutesAndStatusesAccurately() {
    val islamabad = CityCatalog.defaultCity
    val today = PrayerCalculator.calculateForDate(
      year = 2026,
      month = 12,
      day = 9,
      latitude = islamabad.latitude,
      longitude = islamabad.longitude,
      timeZoneId = islamabad.timeZoneId,
      method = CalculationMethod.KARACHI,
      asrMethod = AsrMethod.HANAFI,
    )
    val tomorrow = PrayerCalculator.calculateForDate(
      year = 2026,
      month = 12,
      day = 10,
      latitude = islamabad.latitude,
      longitude = islamabad.longitude,
      timeZoneId = islamabad.timeZoneId,
      method = CalculationMethod.KARACHI,
      asrMethod = AsrMethod.HANAFI,
    )

    // 25 minutes before Sunrise during active Fajr window
    val nowDuringFajr = today.sunriseMillis - 25 * 60_000L
    val fajrActive = PrayerCalculator.getPrayerWindowInfo(
      com.example.domain.PrayerType.FAJR,
      nowDuringFajr,
      today,
      tomorrow,
    )!!
    assertEquals(com.example.domain.PrayerWindowStatus.ACTIVE, fajrActive.status)
    assertEquals(25, fajrActive.minutesRemainingToPray)
    assertEquals(today.sunriseMillis, fajrActive.endMillis)

    // Dhuhr is upcoming during Fajr, ends at Asr
    val dhuhrUpcoming = PrayerCalculator.getPrayerWindowInfo(
      com.example.domain.PrayerType.DHUHR,
      nowDuringFajr,
      today,
      tomorrow,
    )!!
    assertEquals(com.example.domain.PrayerWindowStatus.UPCOMING, dhuhrUpcoming.status)
    assertEquals(today.asrMillis, dhuhrUpcoming.endMillis)

    // Sunrise is non-Fard so window is null
    assertEquals(null, PrayerCalculator.getPrayerWindowInfo(com.example.domain.PrayerType.SUNRISE, nowDuringFajr, today, tomorrow))

    // Active Isha ends at tomorrow's Fajr
    val nowDuringIsha = today.ishaMillis + 30 * 60_000L
    val ishaActive = PrayerCalculator.getPrayerWindowInfo(
      com.example.domain.PrayerType.ISHA,
      nowDuringIsha,
      today,
      tomorrow,
    )!!
    assertEquals(com.example.domain.PrayerWindowStatus.ACTIVE, ishaActive.status)
    assertEquals(tomorrow.fajrMillis, ishaActive.endMillis)
  }
}
