package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.PreferencesRepository
import com.example.data.UserPreferences
import com.example.domain.AppLanguage
import com.example.domain.AsrMethod
import com.example.domain.CalculationMethod
import com.example.domain.CityLocation
import com.example.domain.DailyPrayerTimes
import com.example.domain.HijriCalendarEngine
import com.example.domain.HijriDate
import com.example.domain.NextPrayerInfo
import com.example.domain.NotificationMode
import com.example.domain.PrayerCalculator
import com.example.domain.PrayerType
import com.example.domain.QiblaCalculator
import com.example.domain.RamadanDaySchedule
import com.example.i18n.stringsFor
import com.example.notifications.NotificationHelper
import com.example.notifications.PrayerAlarmScheduler
import com.example.sensors.CompassReading
import com.example.sensors.CompassSensorManager
import com.example.sensors.LocationHelper
import com.example.ui.theme.ThemeMode
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class PrayerUiState(
  val prefs: UserPreferences = UserPreferences(),
  val nowMillis: Long = System.currentTimeMillis(),
  val todayPrayers: DailyPrayerTimes? = null,
  val tomorrowPrayers: DailyPrayerTimes? = null,
  val nextPrayer: NextPrayerInfo? = null,
  val todayHijri: HijriDate = HijriDate(1448, 6, 28),
  val ramadanYear: Int = 1448,
  val ramadanSchedule: List<RamadanDaySchedule> = emptyList(),
  val ramadanCountdownSeconds: Long = 0L,
  val isTargetingIftar: Boolean = true,
  val qiblaBearingDeg: Double = 0.0,
  val distanceToKaabaKm: Double = 0.0,
  val compass: CompassReading = CompassReading(),
  val isDetectingLocation: Boolean = false,
  val statusMessage: String? = null,
  val selectedDayOffset: Int = 0,
  val selectedDayPrayers: DailyPrayerTimes? = null,
  val selectedDayHijri: HijriDate = HijriDate(1448, 6, 28),
  val hasLocationPermission: Boolean = false,
  val isDeviceLocationEnabled: Boolean = false,
  val isLiveTrackingActive: Boolean = false,
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

  private val prefsRepo = PreferencesRepository(application)
  private val locationHelper = LocationHelper(application)
  private val compassManager = CompassSensorManager(application)

  private val nowTicker = MutableStateFlow(System.currentTimeMillis())
  private val isDetecting = MutableStateFlow(false)
  private val statusMessage = MutableStateFlow<String?>(null)
  private val selectedDayOffset = MutableStateFlow(0)
  private val locationStatusTick = MutableStateFlow(0)

  private var liveLocationJob: kotlinx.coroutines.Job? = null
  private var previousGpsReady = false

  val uiState: StateFlow<PrayerUiState> = combine(
    prefsRepo.preferencesFlow,
    nowTicker,
    compassManager.observeCompass(),
    isDetecting,
    statusMessage,
    selectedDayOffset,
    locationStatusTick,
  ) { values ->
    val prefs = values[0] as UserPreferences
    val now = values[1] as Long
    val compass = values[2] as CompassReading
    val detecting = values[3] as Boolean
    val message = values[4] as String?
    val dayOffset = values[5] as Int

    buildUiState(prefs, now, compass, detecting, message, dayOffset)
  }.stateIn(
    scope = viewModelScope,
    started = SharingStarted.WhileSubscribed(5_000),
    initialValue = PrayerUiState(),
  )

  init {
    NotificationHelper.ensureChannels(application)

    viewModelScope.launch {
      while (isActive) {
        nowTicker.value = System.currentTimeMillis()
        delay(1_000L)
      }
    }

    viewModelScope.launch {
      prefsRepo.preferencesFlow.collect { prefs ->
        val effective = applyEffectiveTimeZone(prefs)
        PrayerAlarmScheduler.scheduleUpcomingPrayers(getApplication(), effective)
      }
    }

    viewModelScope.launch {
      combine(
        prefsRepo.preferencesFlow,
        locationHelper.observeLocationServicesEnabled(),
        locationStatusTick,
      ) { prefs, gpsEnabled, _ ->
        Triple(prefs.liveLocationEnabled, locationHelper.hasLocationPermission(), gpsEnabled)
      }.collect { (liveEnabled, hasPerm, gpsEnabled) ->
        val ready = liveEnabled && hasPerm && gpsEnabled
        val justTurnedReady = ready && !previousGpsReady
        previousGpsReady = ready

        if (ready) {
          startLiveLocationUpdates(announceOnFix = justTurnedReady)
        } else {
          stopLiveLocationUpdates()
        }
      }
    }
  }

  fun refreshLocationStatus() {
    locationStatusTick.value += 1
  }

  private fun startLiveLocationUpdates(announceOnFix: Boolean) {
    if (liveLocationJob?.isActive == true) return
    var announced = !announceOnFix
    liveLocationJob = viewModelScope.launch {
      locationHelper.observeLiveLocation().collect { liveCity ->
        val current = uiState.value.prefs.location
        val movedKm = LocationHelper.distanceKm(
          current.latitude,
          current.longitude,
          liveCity.latitude,
          liveCity.longitude,
        )
        if (!current.isAutoDetected || movedKm >= 0.15 || current.nameEn != liveCity.nameEn) {
          prefsRepo.setLocation(liveCity)
          if (!announced) {
            announced = true
            val strings = stringsFor(uiState.value.prefs.language)
            val cityName = if (uiState.value.prefs.language == AppLanguage.URDU) liveCity.nameUr else liveCity.nameEn
            statusMessage.value = "${strings.locationUpdated}: $cityName"
          }
        }
      }
    }
  }

  private fun stopLiveLocationUpdates() {
    liveLocationJob?.cancel()
    liveLocationJob = null
  }

  private fun applyEffectiveTimeZone(prefs: UserPreferences): UserPreferences {
    val override = prefs.timeZoneOverrideId
    return if (override.isNullOrBlank()) {
      prefs
    } else {
      prefs.copy(location = prefs.location.copy(timeZoneId = override))
    }
  }

  private fun buildUiState(
    rawPrefs: UserPreferences,
    now: Long,
    compass: CompassReading,
    detecting: Boolean,
    message: String?,
    dayOffset: Int,
  ): PrayerUiState {
    val prefs = applyEffectiveTimeZone(rawPrefs)
    val tz = TimeZone.getTimeZone(prefs.location.timeZoneId)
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

    val selectedCal = Calendar.getInstance(tz).apply {
      timeInMillis = now
      add(Calendar.DAY_OF_MONTH, dayOffset)
    }
    val selectedHijri = HijriCalendarEngine.gregorianToHijri(
      selectedCal.get(Calendar.YEAR),
      selectedCal.get(Calendar.MONTH) + 1,
      selectedCal.get(Calendar.DAY_OF_MONTH),
      prefs.hijriAdjustmentDays,
    )
    val selectedTimes = if (dayOffset == 0) {
      todayTimes
    } else {
      PrayerCalculator.calculateForDate(
        year = selectedCal.get(Calendar.YEAR),
        month = selectedCal.get(Calendar.MONTH) + 1,
        day = selectedCal.get(Calendar.DAY_OF_MONTH),
        latitude = prefs.location.latitude,
        longitude = prefs.location.longitude,
        timeZoneId = prefs.location.timeZoneId,
        method = prefs.calculationMethod,
        asrMethod = prefs.asrMethod,
        adjustments = prefs.adjustments,
        isRamadan = selectedHijri.month == 9,
      )
    }

    val nextPrayer = PrayerCalculator.findNextPrayer(now, todayTimes, tomorrowTimes)
    val (ramadanYear, ramadanSchedule) = HijriCalendarEngine.generateRamadanSchedule(
      currentHijri = todayHijri,
      location = prefs.location,
      method = prefs.calculationMethod,
      asrMethod = prefs.asrMethod,
      adjustments = prefs.adjustments,
      hijriAdjustmentDays = prefs.hijriAdjustmentDays,
    )

    val (targetingIftar, ramadanCountdownSec) = when {
      now < todayTimes.sehriEndMillis -> false to ((todayTimes.sehriEndMillis - now) / 1000L).coerceAtLeast(0L)
      now < todayTimes.iftarMillis -> true to ((todayTimes.iftarMillis - now) / 1000L).coerceAtLeast(0L)
      else -> false to ((tomorrowTimes.sehriEndMillis - now) / 1000L).coerceAtLeast(0L)
    }

    val qiblaBearing = QiblaCalculator.calculateQiblaBearing(
      prefs.location.latitude,
      prefs.location.longitude,
    )
    val distanceKm = QiblaCalculator.calculateDistanceToKaabaKm(
      prefs.location.latitude,
      prefs.location.longitude,
    )

    val hasPerm = locationHelper.hasLocationPermission()
    val gpsOn = locationHelper.isLocationServicesEnabled()
    val liveActive = prefs.liveLocationEnabled && hasPerm && gpsOn

    return PrayerUiState(
      prefs = prefs,
      nowMillis = now,
      todayPrayers = todayTimes,
      tomorrowPrayers = tomorrowTimes,
      nextPrayer = nextPrayer,
      todayHijri = todayHijri,
      ramadanYear = ramadanYear,
      ramadanSchedule = ramadanSchedule,
      ramadanCountdownSeconds = ramadanCountdownSec,
      isTargetingIftar = targetingIftar,
      qiblaBearingDeg = qiblaBearing,
      distanceToKaabaKm = distanceKm,
      compass = compass,
      isDetectingLocation = detecting,
      statusMessage = message,
      selectedDayOffset = dayOffset,
      selectedDayPrayers = selectedTimes,
      selectedDayHijri = selectedHijri,
      hasLocationPermission = hasPerm,
      isDeviceLocationEnabled = gpsOn,
      isLiveTrackingActive = liveActive,
    )
  }

  fun toggleLanguage() {
    val next = if (uiState.value.prefs.language == AppLanguage.ENGLISH) {
      AppLanguage.URDU
    } else {
      AppLanguage.ENGLISH
    }
    setLanguage(next)
  }

  fun setLanguage(language: AppLanguage) {
    viewModelScope.launch { prefsRepo.setLanguage(language) }
  }

  fun setThemeMode(mode: ThemeMode) {
    viewModelScope.launch { prefsRepo.setThemeMode(mode) }
  }

  fun selectCity(city: CityLocation) {
    viewModelScope.launch {
      prefsRepo.setLiveLocationEnabled(false)
      prefsRepo.setLocation(city)
      val strings = stringsFor(uiState.value.prefs.language)
      val name = if (uiState.value.prefs.language == AppLanguage.URDU) city.nameUr else city.nameEn
      statusMessage.value = "${strings.locationUpdated}: $name"
    }
  }

  fun setLiveLocationEnabled(enabled: Boolean) {
    viewModelScope.launch {
      prefsRepo.setLiveLocationEnabled(enabled)
      locationStatusTick.value += 1
      if (enabled && locationHelper.hasLocationPermission() && locationHelper.isLocationServicesEnabled()) {
        detectCurrentLocation()
      }
    }
  }

  fun detectCurrentLocation() {
    if (isDetecting.value) return
    viewModelScope.launch {
      isDetecting.value = true
      locationStatusTick.value += 1
      val strings = stringsFor(uiState.value.prefs.language)
      val detected = locationHelper.detectCurrentLocation()
      if (detected != null) {
        prefsRepo.setLiveLocationEnabled(true)
        prefsRepo.setLocation(detected)
        val name = if (uiState.value.prefs.language == AppLanguage.URDU) detected.nameUr else detected.nameEn
        statusMessage.value = "${strings.locationUpdated}: $name"
      } else {
        statusMessage.value = if (!locationHelper.isLocationServicesEnabled()) {
          strings.liveLocationGpsOff
        } else {
          strings.locationFailedFallback
        }
      }
      isDetecting.value = false
    }
  }

  fun setCalculationMethod(method: CalculationMethod) {
    viewModelScope.launch { prefsRepo.setCalculationMethod(method) }
  }

  fun setAsrMethod(asrMethod: AsrMethod) {
    viewModelScope.launch { prefsRepo.setAsrMethod(asrMethod) }
  }

  fun setPrayerAdjustment(prayer: PrayerType, minutes: Int) {
    viewModelScope.launch { prefsRepo.setPrayerAdjustment(prayer, minutes) }
  }

  fun resetAdjustments() {
    viewModelScope.launch { prefsRepo.resetAdjustments() }
  }

  fun setJamaatDelay(prayer: PrayerType, minutes: Int) {
    viewModelScope.launch { prefsRepo.setJamaatDelay(prayer, minutes) }
  }

  fun resetJamaatDelays() {
    viewModelScope.launch { prefsRepo.resetJamaatDelays() }
  }

  fun setHijriAdjustment(days: Int) {
    viewModelScope.launch { prefsRepo.setHijriAdjustment(days) }
  }

  fun togglePrayerNotification(prayer: PrayerType) {
    val current = uiState.value.prefs.enabledPrayers[prayer] == true
    viewModelScope.launch { prefsRepo.setPrayerNotificationEnabled(prayer, !current) }
  }

  fun setNotificationMode(mode: NotificationMode) {
    viewModelScope.launch { prefsRepo.setNotificationMode(mode) }
  }

  fun setReminderMinutes(minutes: Int) {
    viewModelScope.launch { prefsRepo.setReminderMinutesBefore(minutes) }
  }

  fun setRamadanNotificationsEnabled(enabled: Boolean) {
    viewModelScope.launch { prefsRepo.setRamadanNotificationsEnabled(enabled) }
  }

  fun shiftSelectedDay(delta: Int) {
    selectedDayOffset.value = (selectedDayOffset.value + delta).coerceIn(-30, 30)
  }

  fun resetSelectedDay() {
    selectedDayOffset.value = 0
  }

  fun sendTestNotification() {
    val state = uiState.value
    val strings = stringsFor(state.prefs.language)
    val next = state.nextPrayer
    val tz = TimeZone.getTimeZone(state.prefs.location.timeZoneId)
    val fmt = SimpleDateFormat("h:mm a", Locale.ENGLISH).apply { timeZone = tz }
    val prayerName = next?.let { strings.prayerName(it.prayer) } ?: strings.fajr
    val timeStr = next?.let { fmt.format(Date(it.triggerTimeMillis)) } ?: "--:--"
    val cityName = if (state.prefs.language == AppLanguage.URDU) {
      state.prefs.location.nameUr
    } else {
      state.prefs.location.nameEn
    }

    NotificationHelper.showPrayerNotification(
      context = getApplication(),
      notificationId = 9901,
      title = "${strings.appTitle} • $prayerName",
      body = "$cityName • $prayerName: $timeStr",
      mode = state.prefs.notificationMode,
    )
    statusMessage.value = strings.testNotificationSent
  }

  fun clearStatusMessage() {
    statusMessage.value = null
  }

  fun selectTasbeeh(id: String) {
    viewModelScope.launch { prefsRepo.selectTasbeeh(id) }
  }

  fun incrementTasbeeh(id: String) {
    viewModelScope.launch { prefsRepo.incrementTasbeeh(id) }
  }

  fun decrementTasbeeh(id: String) {
    viewModelScope.launch { prefsRepo.decrementTasbeeh(id) }
  }

  fun resetCurrentTasbeeh(id: String) {
    viewModelScope.launch { prefsRepo.resetCurrentTasbeeh(id) }
  }

  fun clearTotalTasbeeh(id: String) {
    viewModelScope.launch { prefsRepo.clearTotalTasbeeh(id) }
  }

  fun setTasbeehTarget(target: Int) {
    viewModelScope.launch { prefsRepo.setTasbeehTarget(target) }
  }

  fun setTasbeehHaptic(enabled: Boolean) {
    viewModelScope.launch { prefsRepo.setTasbeehHaptic(enabled) }
  }

  fun addCustomTasbeeh(phrase: String) {
    viewModelScope.launch { prefsRepo.addCustomTasbeeh(phrase) }
  }

  fun setTimeZoneOverride(tzId: String?) {
    viewModelScope.launch { prefsRepo.setTimeZoneOverride(tzId) }
  }

  fun addCustomCity(
    name: String,
    region: String,
    latitude: Double,
    longitude: Double,
    timeZoneId: String,
  ) {
    val cleanName = name.trim()
    val cleanRegion = region.trim().ifEmpty { "Custom" }
    val city = CityLocation(
      id = "custom_city_${System.currentTimeMillis()}",
      nameEn = cleanName,
      nameUr = cleanName,
      countryEn = cleanRegion,
      countryUr = cleanRegion,
      latitude = latitude,
      longitude = longitude,
      timeZoneId = timeZoneId,
      isAutoDetected = false,
    )
    viewModelScope.launch {
      prefsRepo.addCustomCity(city)
      prefsRepo.setLocation(city)
      val strings = stringsFor(uiState.value.prefs.language)
      statusMessage.value = "${strings.locationUpdated}: $cleanName"
    }
  }

  fun deleteCustomCity(cityId: String) {
    viewModelScope.launch {
      prefsRepo.deleteCustomCity(cityId)
      if (uiState.value.prefs.location.id == cityId) {
        prefsRepo.setLocation(com.example.domain.CityCatalog.defaultCity)
      }
    }
  }
}

