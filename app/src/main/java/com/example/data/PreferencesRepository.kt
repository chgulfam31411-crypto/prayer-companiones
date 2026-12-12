package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.domain.AppLanguage
import com.example.domain.AsrMethod
import com.example.domain.CalculationMethod
import com.example.domain.CityCatalog
import com.example.domain.CityLocation
import com.example.domain.JamaatDelays
import com.example.domain.NotificationMode
import com.example.domain.PrayerAdjustments
import com.example.domain.PrayerType
import com.example.domain.TasbeehCatalog
import com.example.domain.TasbeehItem
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import org.json.JSONArray
import org.json.JSONObject

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "prayer_companion_prefs")

data class UserPreferences(
  val language: AppLanguage = AppLanguage.ENGLISH,
  val themeMode: ThemeMode = ThemeMode.WHITE_BLUE,
  val location: CityLocation = CityCatalog.defaultCity,
  val calculationMethod: CalculationMethod = CalculationMethod.KARACHI,
  val asrMethod: AsrMethod = AsrMethod.HANAFI,
  val adjustments: PrayerAdjustments = PrayerAdjustments(),
  val hijriAdjustmentDays: Int = 0,
  val enabledPrayers: Map<PrayerType, Boolean> = mapOf(
    PrayerType.FAJR to true,
    PrayerType.SUNRISE to false,
    PrayerType.DHUHR to true,
    PrayerType.ASR to true,
    PrayerType.MAGHRIB to true,
    PrayerType.ISHA to true,
  ),
  val notificationMode: NotificationMode = NotificationMode.FULL_AZAN,
  val reminderMinutesBefore: Int = 0,
  val ramadanNotificationsEnabled: Boolean = true,
  val selectedTasbeehId: String = TasbeehCatalog.defaultItems.first().id,
  val tasbeehTarget: Int = 0, // 0 = Unlimited, 33, 99, 100
  val tasbeehHapticEnabled: Boolean = true,
  val tasbeehCurrentCounts: Map<String, Int> = emptyMap(),
  val tasbeehTotalCounts: Map<String, Int> = emptyMap(),
  val customTasbeehItems: List<TasbeehItem> = emptyList(),
  val customCities: List<CityLocation> = emptyList(),
  val timeZoneOverrideId: String? = null,
  val jamaatDelays: JamaatDelays = JamaatDelays(),
  val liveLocationEnabled: Boolean = true,
)

class PreferencesRepository(private val context: Context) {

  private object Keys {
    val LANGUAGE = stringPreferencesKey("language")
    val THEME_MODE = stringPreferencesKey("theme_mode")
    val CITY_ID = stringPreferencesKey("city_id")
    val CITY_NAME_EN = stringPreferencesKey("city_name_en")
    val CITY_NAME_UR = stringPreferencesKey("city_name_ur")
    val COUNTRY_EN = stringPreferencesKey("country_en")
    val COUNTRY_UR = stringPreferencesKey("country_ur")
    val LATITUDE = doublePreferencesKey("latitude")
    val LONGITUDE = doublePreferencesKey("longitude")
    val TIMEZONE_ID = stringPreferencesKey("timezone_id")
    val IS_AUTO_LOCATION = booleanPreferencesKey("is_auto_location")
    val CALCULATION_METHOD = stringPreferencesKey("calculation_method")
    val ASR_METHOD = stringPreferencesKey("asr_method")
    val ADJ_FAJR = intPreferencesKey("adj_fajr")
    val ADJ_SUNRISE = intPreferencesKey("adj_sunrise")
    val ADJ_DHUHR = intPreferencesKey("adj_dhuhr")
    val ADJ_ASR = intPreferencesKey("adj_asr")
    val ADJ_MAGHRIB = intPreferencesKey("adj_maghrib")
    val ADJ_ISHA = intPreferencesKey("adj_isha")
    val HIJRI_ADJUST = intPreferencesKey("hijri_adjust")
    val NOTIF_FAJR = booleanPreferencesKey("notif_fajr")
    val NOTIF_SUNRISE = booleanPreferencesKey("notif_sunrise")
    val NOTIF_DHUHR = booleanPreferencesKey("notif_dhuhr")
    val NOTIF_ASR = booleanPreferencesKey("notif_asr")
    val NOTIF_MAGHRIB = booleanPreferencesKey("notif_maghrib")
    val NOTIF_ISHA = booleanPreferencesKey("notif_isha")
    val NOTIF_MODE = stringPreferencesKey("notif_mode")
    val REMINDER_MINUTES = intPreferencesKey("reminder_minutes")
    val RAMADAN_NOTIF = booleanPreferencesKey("ramadan_notif")
    val TASBEEH_SELECTED_ID = stringPreferencesKey("tasbeeh_selected_id")
    val TASBEEH_TARGET = intPreferencesKey("tasbeeh_target")
    val TASBEEH_HAPTIC = booleanPreferencesKey("tasbeeh_haptic")
    val TASBEEH_CURRENT_JSON = stringPreferencesKey("tasbeeh_current_json")
    val TASBEEH_TOTAL_JSON = stringPreferencesKey("tasbeeh_total_json")
    val TASBEEH_CUSTOM_JSON = stringPreferencesKey("tasbeeh_custom_json")
    val CUSTOM_CITIES_JSON = stringPreferencesKey("custom_cities_json")
    val TIMEZONE_OVERRIDE = stringPreferencesKey("timezone_override")
    val JAMAAT_FAJR = intPreferencesKey("jamaat_fajr")
    val JAMAAT_DHUHR = intPreferencesKey("jamaat_dhuhr")
    val JAMAAT_ASR = intPreferencesKey("jamaat_asr")
    val JAMAAT_MAGHRIB = intPreferencesKey("jamaat_maghrib")
    val JAMAAT_ISHA = intPreferencesKey("jamaat_isha")
    val LIVE_LOCATION_ENABLED = booleanPreferencesKey("live_location_enabled")
  }

  val preferencesFlow: Flow<UserPreferences> = context.dataStore.data.map { prefs ->
    val default = CityCatalog.defaultCity
    val city = CityLocation(
      id = prefs[Keys.CITY_ID] ?: default.id,
      nameEn = prefs[Keys.CITY_NAME_EN] ?: default.nameEn,
      nameUr = prefs[Keys.CITY_NAME_UR] ?: default.nameUr,
      countryEn = prefs[Keys.COUNTRY_EN] ?: default.countryEn,
      countryUr = prefs[Keys.COUNTRY_UR] ?: default.countryUr,
      latitude = prefs[Keys.LATITUDE] ?: default.latitude,
      longitude = prefs[Keys.LONGITUDE] ?: default.longitude,
      timeZoneId = prefs[Keys.TIMEZONE_ID] ?: default.timeZoneId,
      isAutoDetected = prefs[Keys.IS_AUTO_LOCATION] ?: false,
    )
    UserPreferences(
      language = AppLanguage.entries.firstOrNull { it.code == prefs[Keys.LANGUAGE] } ?: AppLanguage.ENGLISH,
      themeMode = ThemeMode.fromStored(prefs[Keys.THEME_MODE]),
      location = city,
      calculationMethod = CalculationMethod.fromId(prefs[Keys.CALCULATION_METHOD]),
      asrMethod = AsrMethod.fromId(prefs[Keys.ASR_METHOD]),
      adjustments = PrayerAdjustments(
        fajrMin = prefs[Keys.ADJ_FAJR] ?: 0,
        sunriseMin = prefs[Keys.ADJ_SUNRISE] ?: 0,
        dhuhrMin = prefs[Keys.ADJ_DHUHR] ?: 0,
        asrMin = prefs[Keys.ADJ_ASR] ?: 0,
        maghribMin = prefs[Keys.ADJ_MAGHRIB] ?: 0,
        ishaMin = prefs[Keys.ADJ_ISHA] ?: 0,
      ),
      hijriAdjustmentDays = (prefs[Keys.HIJRI_ADJUST] ?: 0).coerceIn(-2, 2),
      enabledPrayers = mapOf(
        PrayerType.FAJR to (prefs[Keys.NOTIF_FAJR] ?: true),
        PrayerType.SUNRISE to (prefs[Keys.NOTIF_SUNRISE] ?: false),
        PrayerType.DHUHR to (prefs[Keys.NOTIF_DHUHR] ?: true),
        PrayerType.ASR to (prefs[Keys.NOTIF_ASR] ?: true),
        PrayerType.MAGHRIB to (prefs[Keys.NOTIF_MAGHRIB] ?: true),
        PrayerType.ISHA to (prefs[Keys.NOTIF_ISHA] ?: true),
      ),
      notificationMode = NotificationMode.fromId(prefs[Keys.NOTIF_MODE]),
      reminderMinutesBefore = prefs[Keys.REMINDER_MINUTES] ?: 0,
      ramadanNotificationsEnabled = prefs[Keys.RAMADAN_NOTIF] ?: true,
      selectedTasbeehId = prefs[Keys.TASBEEH_SELECTED_ID] ?: TasbeehCatalog.defaultItems.first().id,
      tasbeehTarget = prefs[Keys.TASBEEH_TARGET] ?: 0,
      tasbeehHapticEnabled = prefs[Keys.TASBEEH_HAPTIC] ?: true,
      tasbeehCurrentCounts = decodeIntMap(prefs[Keys.TASBEEH_CURRENT_JSON]),
      tasbeehTotalCounts = decodeIntMap(prefs[Keys.TASBEEH_TOTAL_JSON]),
      customTasbeehItems = decodeCustomTasbeehList(prefs[Keys.TASBEEH_CUSTOM_JSON]),
      customCities = decodeCustomCities(prefs[Keys.CUSTOM_CITIES_JSON]),
      timeZoneOverrideId = prefs[Keys.TIMEZONE_OVERRIDE]?.takeIf { it.isNotBlank() },
      jamaatDelays = JamaatDelays(
        fajrMin = (prefs[Keys.JAMAAT_FAJR] ?: 25).coerceIn(0, 90),
        dhuhrMin = (prefs[Keys.JAMAAT_DHUHR] ?: 15).coerceIn(0, 90),
        asrMin = (prefs[Keys.JAMAAT_ASR] ?: 15).coerceIn(0, 90),
        maghribMin = (prefs[Keys.JAMAAT_MAGHRIB] ?: 5).coerceIn(0, 90),
        ishaMin = (prefs[Keys.JAMAAT_ISHA] ?: 15).coerceIn(0, 90),
      ),
      liveLocationEnabled = prefs[Keys.LIVE_LOCATION_ENABLED] ?: true,
    )
  }

  suspend fun setLanguage(language: AppLanguage) {
    context.dataStore.edit { it[Keys.LANGUAGE] = language.code }
  }

  suspend fun setThemeMode(mode: ThemeMode) {
    context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
  }

  suspend fun setLocation(city: CityLocation) {
    context.dataStore.edit {
      it[Keys.CITY_ID] = city.id
      it[Keys.CITY_NAME_EN] = city.nameEn
      it[Keys.CITY_NAME_UR] = city.nameUr
      it[Keys.COUNTRY_EN] = city.countryEn
      it[Keys.COUNTRY_UR] = city.countryUr
      it[Keys.LATITUDE] = city.latitude
      it[Keys.LONGITUDE] = city.longitude
      it[Keys.TIMEZONE_ID] = city.timeZoneId
      it[Keys.IS_AUTO_LOCATION] = city.isAutoDetected
    }
  }

  suspend fun setLiveLocationEnabled(enabled: Boolean) {
    context.dataStore.edit { it[Keys.LIVE_LOCATION_ENABLED] = enabled }
  }

  suspend fun setCalculationMethod(method: CalculationMethod) {
    context.dataStore.edit { it[Keys.CALCULATION_METHOD] = method.id }
  }

  suspend fun setAsrMethod(asrMethod: AsrMethod) {
    context.dataStore.edit { it[Keys.ASR_METHOD] = asrMethod.id }
  }

  suspend fun setPrayerAdjustment(prayer: PrayerType, minutes: Int) {
    val clamped = minutes.coerceIn(-30, 30)
    context.dataStore.edit {
      when (prayer) {
        PrayerType.FAJR -> it[Keys.ADJ_FAJR] = clamped
        PrayerType.SUNRISE -> it[Keys.ADJ_SUNRISE] = clamped
        PrayerType.DHUHR -> it[Keys.ADJ_DHUHR] = clamped
        PrayerType.ASR -> it[Keys.ADJ_ASR] = clamped
        PrayerType.MAGHRIB -> it[Keys.ADJ_MAGHRIB] = clamped
        PrayerType.ISHA -> it[Keys.ADJ_ISHA] = clamped
      }
    }
  }

  suspend fun resetAdjustments() {
    context.dataStore.edit {
      it[Keys.ADJ_FAJR] = 0
      it[Keys.ADJ_SUNRISE] = 0
      it[Keys.ADJ_DHUHR] = 0
      it[Keys.ADJ_ASR] = 0
      it[Keys.ADJ_MAGHRIB] = 0
      it[Keys.ADJ_ISHA] = 0
    }
  }

  suspend fun setJamaatDelay(prayer: PrayerType, minutes: Int) {
    val clamped = minutes.coerceIn(0, 90)
    context.dataStore.edit {
      when (prayer) {
        PrayerType.FAJR -> it[Keys.JAMAAT_FAJR] = clamped
        PrayerType.SUNRISE -> Unit
        PrayerType.DHUHR -> it[Keys.JAMAAT_DHUHR] = clamped
        PrayerType.ASR -> it[Keys.JAMAAT_ASR] = clamped
        PrayerType.MAGHRIB -> it[Keys.JAMAAT_MAGHRIB] = clamped
        PrayerType.ISHA -> it[Keys.JAMAAT_ISHA] = clamped
      }
    }
  }

  suspend fun resetJamaatDelays() {
    context.dataStore.edit {
      it[Keys.JAMAAT_FAJR] = 25
      it[Keys.JAMAAT_DHUHR] = 15
      it[Keys.JAMAAT_ASR] = 15
      it[Keys.JAMAAT_MAGHRIB] = 5
      it[Keys.JAMAAT_ISHA] = 15
    }
  }

  suspend fun setHijriAdjustment(days: Int) {
    context.dataStore.edit { it[Keys.HIJRI_ADJUST] = days.coerceIn(-2, 2) }
  }

  suspend fun setPrayerNotificationEnabled(prayer: PrayerType, enabled: Boolean) {
    context.dataStore.edit {
      when (prayer) {
        PrayerType.FAJR -> it[Keys.NOTIF_FAJR] = enabled
        PrayerType.SUNRISE -> it[Keys.NOTIF_SUNRISE] = enabled
        PrayerType.DHUHR -> it[Keys.NOTIF_DHUHR] = enabled
        PrayerType.ASR -> it[Keys.NOTIF_ASR] = enabled
        PrayerType.MAGHRIB -> it[Keys.NOTIF_MAGHRIB] = enabled
        PrayerType.ISHA -> it[Keys.NOTIF_ISHA] = enabled
      }
    }
  }

  suspend fun setNotificationMode(mode: NotificationMode) {
    context.dataStore.edit { it[Keys.NOTIF_MODE] = mode.id }
  }

  suspend fun setReminderMinutesBefore(minutes: Int) {
    context.dataStore.edit { it[Keys.REMINDER_MINUTES] = minutes.coerceIn(0, 60) }
  }

  suspend fun setRamadanNotificationsEnabled(enabled: Boolean) {
    context.dataStore.edit { it[Keys.RAMADAN_NOTIF] = enabled }
  }

  suspend fun selectTasbeeh(id: String) {
    context.dataStore.edit { it[Keys.TASBEEH_SELECTED_ID] = id }
  }

  suspend fun setTasbeehTarget(target: Int) {
    context.dataStore.edit { it[Keys.TASBEEH_TARGET] = target.coerceAtLeast(0) }
  }

  suspend fun setTasbeehHaptic(enabled: Boolean) {
    context.dataStore.edit { it[Keys.TASBEEH_HAPTIC] = enabled }
  }

  suspend fun incrementTasbeeh(id: String) {
    context.dataStore.edit { prefs ->
      val currentMap = decodeIntMap(prefs[Keys.TASBEEH_CURRENT_JSON]).toMutableMap()
      val totalMap = decodeIntMap(prefs[Keys.TASBEEH_TOTAL_JSON]).toMutableMap()
      currentMap[id] = (currentMap[id] ?: 0) + 1
      totalMap[id] = (totalMap[id] ?: 0) + 1
      prefs[Keys.TASBEEH_CURRENT_JSON] = encodeIntMap(currentMap)
      prefs[Keys.TASBEEH_TOTAL_JSON] = encodeIntMap(totalMap)
    }
  }

  suspend fun decrementTasbeeh(id: String) {
    context.dataStore.edit { prefs ->
      val currentMap = decodeIntMap(prefs[Keys.TASBEEH_CURRENT_JSON]).toMutableMap()
      val totalMap = decodeIntMap(prefs[Keys.TASBEEH_TOTAL_JSON]).toMutableMap()
      val cur = currentMap[id] ?: 0
      val tot = totalMap[id] ?: 0
      if (cur > 0) currentMap[id] = cur - 1
      if (tot > 0 && cur > 0) totalMap[id] = tot - 1
      prefs[Keys.TASBEEH_CURRENT_JSON] = encodeIntMap(currentMap)
      prefs[Keys.TASBEEH_TOTAL_JSON] = encodeIntMap(totalMap)
    }
  }

  suspend fun resetCurrentTasbeeh(id: String) {
    context.dataStore.edit { prefs ->
      val currentMap = decodeIntMap(prefs[Keys.TASBEEH_CURRENT_JSON]).toMutableMap()
      currentMap[id] = 0
      prefs[Keys.TASBEEH_CURRENT_JSON] = encodeIntMap(currentMap)
    }
  }

  suspend fun clearTotalTasbeeh(id: String) {
    context.dataStore.edit { prefs ->
      val currentMap = decodeIntMap(prefs[Keys.TASBEEH_CURRENT_JSON]).toMutableMap()
      val totalMap = decodeIntMap(prefs[Keys.TASBEEH_TOTAL_JSON]).toMutableMap()
      currentMap[id] = 0
      totalMap[id] = 0
      prefs[Keys.TASBEEH_CURRENT_JSON] = encodeIntMap(currentMap)
      prefs[Keys.TASBEEH_TOTAL_JSON] = encodeIntMap(totalMap)
    }
  }

  suspend fun addCustomTasbeeh(phrase: String) {
    val clean = phrase.trim()
    if (clean.isEmpty()) return
    context.dataStore.edit { prefs ->
      val list = decodeCustomTasbeehList(prefs[Keys.TASBEEH_CUSTOM_JSON]).toMutableList()
      val newId = "custom_${System.currentTimeMillis()}"
      list.add(
        TasbeehItem(
          id = newId,
          arabicText = clean,
          titleEn = clean,
          titleUr = clean,
          meaningEn = "Custom Dhikr",
          meaningUr = "ذاتی ذکر",
          isCustom = true,
        ),
      )
      prefs[Keys.TASBEEH_CUSTOM_JSON] = encodeCustomTasbeehList(list)
      prefs[Keys.TASBEEH_SELECTED_ID] = newId
    }
  }

  suspend fun setTimeZoneOverride(tzId: String?) {
    context.dataStore.edit { prefs ->
      if (tzId.isNullOrBlank()) {
        prefs.remove(Keys.TIMEZONE_OVERRIDE)
      } else {
        prefs[Keys.TIMEZONE_OVERRIDE] = tzId
      }
    }
  }

  suspend fun addCustomCity(city: CityLocation) {
    context.dataStore.edit { prefs ->
      val list = decodeCustomCities(prefs[Keys.CUSTOM_CITIES_JSON]).toMutableList()
      list.removeAll { it.id == city.id }
      list.add(0, city)
      prefs[Keys.CUSTOM_CITIES_JSON] = encodeCustomCities(list)
    }
  }

  suspend fun deleteCustomCity(cityId: String) {
    context.dataStore.edit { prefs ->
      val list = decodeCustomCities(prefs[Keys.CUSTOM_CITIES_JSON]).toMutableList()
      list.removeAll { it.id == cityId }
      prefs[Keys.CUSTOM_CITIES_JSON] = encodeCustomCities(list)
    }
  }

  private fun decodeCustomCities(raw: String?): List<CityLocation> {
    if (raw.isNullOrBlank()) return emptyList()
    return try {
      val arr = JSONArray(raw)
      (0 until arr.length()).mapNotNull { idx ->
        val obj = arr.optJSONObject(idx) ?: return@mapNotNull null
        val id = obj.optString("id")
        val nameEn = obj.optString("nameEn")
        val nameUr = obj.optString("nameUr", nameEn)
        val countryEn = obj.optString("countryEn", "")
        val countryUr = obj.optString("countryUr", countryEn)
        val lat = obj.optDouble("lat", Double.NaN)
        val lon = obj.optDouble("lon", Double.NaN)
        val tz = obj.optString("tz", "Asia/Karachi")
        if (id.isBlank() || nameEn.isBlank() || lat.isNaN() || lon.isNaN()) return@mapNotNull null
        CityLocation(id, nameEn, nameUr, countryEn, countryUr, lat, lon, tz, false)
      }
    } catch (_: Exception) {
      emptyList()
    }
  }

  private fun encodeCustomCities(cities: List<CityLocation>): String {
    val arr = JSONArray()
    cities.forEach { c ->
      arr.put(
        JSONObject().apply {
          put("id", c.id)
          put("nameEn", c.nameEn)
          put("nameUr", c.nameUr)
          put("countryEn", c.countryEn)
          put("countryUr", c.countryUr)
          put("lat", c.latitude)
          put("lon", c.longitude)
          put("tz", c.timeZoneId)
        },
      )
    }
    return arr.toString()
  }

  private fun decodeIntMap(raw: String?): Map<String, Int> {
    if (raw.isNullOrBlank()) return emptyMap()
    return try {
      val obj = JSONObject(raw)
      val map = mutableMapOf<String, Int>()
      val keys = obj.keys()
      while (keys.hasNext()) {
        val k = keys.next()
        map[k] = obj.optInt(k, 0)
      }
      map
    } catch (_: Exception) {
      emptyMap()
    }
  }

  private fun encodeIntMap(map: Map<String, Int>): String {
    val obj = JSONObject()
    map.forEach { (k, v) -> obj.put(k, v) }
    return obj.toString()
  }

  private fun decodeCustomTasbeehList(raw: String?): List<TasbeehItem> {
    if (raw.isNullOrBlank()) return emptyList()
    return try {
      val arr = JSONArray(raw)
      (0 until arr.length()).mapNotNull { idx ->
        val obj = arr.optJSONObject(idx) ?: return@mapNotNull null
        val id = obj.optString("id")
        val text = obj.optString("text")
        if (id.isBlank() || text.isBlank()) return@mapNotNull null
        TasbeehItem(
          id = id,
          arabicText = text,
          titleEn = text,
          titleUr = text,
          meaningEn = "Custom Dhikr",
          meaningUr = "ذاتی ذکر",
          isCustom = true,
        )
      }
    } catch (_: Exception) {
      emptyList()
    }
  }

  private fun encodeCustomTasbeehList(items: List<TasbeehItem>): String {
    val arr = JSONArray()
    items.forEach { item ->
      arr.put(
        JSONObject().apply {
          put("id", item.id)
          put("text", item.arabicText)
        },
      )
    }
    return arr.toString()
  }
}
