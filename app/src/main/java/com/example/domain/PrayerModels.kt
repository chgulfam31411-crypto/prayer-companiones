package com.example.domain

enum class AppLanguage(val code: String, val displayName: String, val nativeName: String) {
  ENGLISH("en", "English", "English"),
  URDU("ur", "Urdu", "اردو"),
}

enum class CalculationMethod(
  val id: String,
  val fajrAngle: Double,
  val ishaAngle: Double?,
  val ishaMinutesAfterMaghrib: Int?,
  val maghribAngle: Double?,
  val nameEn: String,
  val nameUr: String,
  val sourceEn: String,
  val sourceUr: String,
) {
  KARACHI(
    id = "karachi",
    fajrAngle = 18.0,
    ishaAngle = 18.0,
    ishaMinutesAfterMaghrib = null,
    maghribAngle = null,
    nameEn = "Univ. of Islamic Sciences, Karachi",
    nameUr = "جامعہ علوم اسلامیہ، کراچی",
    sourceEn = "Fajr 18° / Isha 18° (Pakistan Standard)",
    sourceUr = "فجر 18° / عشاء 18° (پاکستان معیار)",
  ),
  MWL(
    id = "mwl",
    fajrAngle = 18.0,
    ishaAngle = 17.0,
    ishaMinutesAfterMaghrib = null,
    maghribAngle = null,
    nameEn = "Muslim World League (MWL)",
    nameUr = "مسلم ورلڈ لیگ",
    sourceEn = "Fajr 18° / Isha 17°",
    sourceUr = "فجر 18° / عشاء 17°",
  ),
  ISNA(
    id = "isna",
    fajrAngle = 15.0,
    ishaAngle = 15.0,
    ishaMinutesAfterMaghrib = null,
    maghribAngle = null,
    nameEn = "Islamic Society of North America",
    nameUr = "اسلامک سوسائٹی آف نارتھ امریکہ",
    sourceEn = "Fajr 15° / Isha 15°",
    sourceUr = "فجر 15° / عشاء 15°",
  ),
  MAKKAH(
    id = "makkah",
    fajrAngle = 18.5,
    ishaAngle = null,
    ishaMinutesAfterMaghrib = 90,
    maghribAngle = null,
    nameEn = "Umm al-Qura Univ., Makkah",
    nameUr = "ام القریٰ یونیورسٹی، مکہ",
    sourceEn = "Fajr 18.5° / Isha 90m after Maghrib",
    sourceUr = "فجر 18.5° / عشاء مغرب کے 90 منٹ بعد",
  ),
  EGYPTIAN(
    id = "egyptian",
    fajrAngle = 19.5,
    ishaAngle = 17.5,
    ishaMinutesAfterMaghrib = null,
    maghribAngle = null,
    nameEn = "Egyptian General Authority",
    nameUr = "مصری جنرل اتھارٹی",
    sourceEn = "Fajr 19.5° / Isha 17.5°",
    sourceUr = "فجر 19.5° / عشاء 17.5°",
  ),
  QUM(
    id = "qum",
    fajrAngle = 16.0,
    ishaAngle = 14.0,
    ishaMinutesAfterMaghrib = null,
    maghribAngle = 4.0,
    nameEn = "Shia Ithna-Ashari (Leva, Qum)",
    nameUr = "فقہ جعفریہ (لیوا انسٹی ٹیوٹ، قم)",
    sourceEn = "Fajr 16° / Maghrib 4° / Isha 14°",
    sourceUr = "فجر 16° / مغرب 4° / عشاء 14°",
  );

  companion object {
    fun fromId(id: String?): CalculationMethod =
      entries.firstOrNull { it.id == id } ?: KARACHI
  }
}

enum class AsrMethod(
  val id: String,
  val shadowFactor: Double,
  val nameEn: String,
  val nameUr: String,
) {
  HANAFI(
    id = "hanafi",
    shadowFactor = 2.0,
    nameEn = "Hanafi (Shadow 2x)",
    nameUr = "حنفی (دو مثل سایہ)",
  ),
  SHAFII(
    id = "shafii",
    shadowFactor = 1.0,
    nameEn = "Standard / Shafi'i (Shadow 1x)",
    nameUr = "شافعی / معیاری (ایک مثل سایہ)",
  );

  companion object {
    fun fromId(id: String?): AsrMethod =
      entries.firstOrNull { it.id == id } ?: HANAFI
  }
}

enum class PrayerType(val key: String, val isFard: Boolean) {
  FAJR("fajr", true),
  SUNRISE("sunrise", false),
  DHUHR("dhuhr", true),
  ASR("asr", true),
  MAGHRIB("maghrib", true),
  ISHA("isha", true),
}

enum class NotificationMode(val id: String) {
  FULL_AZAN("full_azan"),
  SIMPLE_CHIME("simple_chime"),
  SILENT("silent");

  companion object {
    fun fromId(id: String?): NotificationMode =
      entries.firstOrNull { it.id == id } ?: FULL_AZAN
  }
}

data class PrayerAdjustments(
  val fajrMin: Int = 0,
  val sunriseMin: Int = 0,
  val dhuhrMin: Int = 0,
  val asrMin: Int = 0,
  val maghribMin: Int = 0,
  val ishaMin: Int = 0,
) {
  fun offsetFor(prayer: PrayerType): Int = when (prayer) {
    PrayerType.FAJR -> fajrMin
    PrayerType.SUNRISE -> sunriseMin
    PrayerType.DHUHR -> dhuhrMin
    PrayerType.ASR -> asrMin
    PrayerType.MAGHRIB -> maghribMin
    PrayerType.ISHA -> ishaMin
  }
}

data class JamaatDelays(
  val fajrMin: Int = 25,
  val dhuhrMin: Int = 15,
  val asrMin: Int = 15,
  val maghribMin: Int = 5,
  val ishaMin: Int = 15,
) {
  fun delayFor(prayer: PrayerType): Int = when (prayer) {
    PrayerType.FAJR -> fajrMin
    PrayerType.SUNRISE -> 0
    PrayerType.DHUHR -> dhuhrMin
    PrayerType.ASR -> asrMin
    PrayerType.MAGHRIB -> maghribMin
    PrayerType.ISHA -> ishaMin
  }
}

data class DailyPrayerTimes(
  val year: Int,
  val month: Int, // 1-12
  val day: Int,
  val fajrMillis: Long,
  val sunriseMillis: Long,
  val dhuhrMillis: Long,
  val asrMillis: Long,
  val maghribMillis: Long,
  val ishaMillis: Long,
  val sehriEndMillis: Long,
  val iftarMillis: Long,
  val calculationMethod: CalculationMethod,
  val asrMethod: AsrMethod,
) {
  fun timeFor(prayer: PrayerType): Long = when (prayer) {
    PrayerType.FAJR -> fajrMillis
    PrayerType.SUNRISE -> sunriseMillis
    PrayerType.DHUHR -> dhuhrMillis
    PrayerType.ASR -> asrMillis
    PrayerType.MAGHRIB -> maghribMillis
    PrayerType.ISHA -> ishaMillis
  }

  fun jamaatTimeFor(prayer: PrayerType, delays: JamaatDelays): Long? {
    if (!prayer.isFard) return null
    return timeFor(prayer) + delays.delayFor(prayer) * 60_000L
  }

  fun endTimeFor(prayer: PrayerType, tomorrowPrayers: DailyPrayerTimes? = null): Long? = when (prayer) {
    PrayerType.FAJR -> sunriseMillis
    PrayerType.SUNRISE -> null
    PrayerType.DHUHR -> asrMillis
    PrayerType.ASR -> maghribMillis
    PrayerType.MAGHRIB -> ishaMillis
    PrayerType.ISHA -> tomorrowPrayers?.fajrMillis ?: (ishaMillis + 9L * 3_600_000L)
  }
}

enum class PrayerWindowStatus {
  ACTIVE,
  UPCOMING,
  ENDED,
}

data class PrayerWindowInfo(
  val startMillis: Long,
  val endMillis: Long,
  val status: PrayerWindowStatus,
  val minutesRemainingToPray: Int,
  val minutesUntilStart: Int,
  val totalWindowMinutes: Int,
)

data class NextPrayerInfo(
  val prayer: PrayerType,
  val triggerTimeMillis: Long,
  val remainingSeconds: Long,
  val progressFraction: Float,
)

data class CityLocation(
  val id: String,
  val nameEn: String,
  val nameUr: String,
  val countryEn: String,
  val countryUr: String,
  val latitude: Double,
  val longitude: Double,
  val timeZoneId: String,
  val isAutoDetected: Boolean = false,
)

data class HijriDate(
  val year: Int,
  val month: Int, // 1..12
  val day: Int,   // 1..30
)

data class IslamicEvent(
  val hijriMonth: Int,
  val hijriDay: Int,
  val titleEn: String,
  val titleUr: String,
  val descriptionEn: String,
  val descriptionUr: String,
)

data class RamadanDaySchedule(
  val ramadanDay: Int,
  val gregorianYear: Int,
  val gregorianMonth: Int,
  val gregorianDay: Int,
  val sehriEndMillis: Long,
  val fajrMillis: Long,
  val iftarMillis: Long,
)

data class TasbeehItem(
  val id: String,
  val arabicText: String,
  val titleEn: String,
  val titleUr: String,
  val meaningEn: String,
  val meaningUr: String,
  val isCustom: Boolean = false,
)

object TasbeehCatalog {
  val defaultItems: List<TasbeehItem> = listOf(
    TasbeehItem(
      id = "astaghfirullah",
      arabicText = "أَسْتَغْفِرُ اللّٰهَ",
      titleEn = "Astaghfirullah",
      titleUr = "استغفراللہ",
      meaningEn = "I seek forgiveness from Allah",
      meaningUr = "میں اللہ سے بخشش مانگتا ہوں",
    ),
    TasbeehItem(
      id = "allahu_akbar",
      arabicText = "اللّٰهُ أَكْبَرُ",
      titleEn = "Allahu Akbar",
      titleUr = "اللہ اکبر",
      meaningEn = "Allah is the Greatest",
      meaningUr = "اللہ سب سے بڑا ہے",
    ),
    TasbeehItem(
      id = "subhanallah",
      arabicText = "سُبْحَانَ اللّٰهِ",
      titleEn = "SubhanAllah",
      titleUr = "سبحان اللہ",
      meaningEn = "Glory be to Allah",
      meaningUr = "اللہ ہر عیب سے پاک ہے",
    ),
    TasbeehItem(
      id = "alhamdulillah",
      arabicText = "الْحَمْدُ لِلّٰهِ",
      titleEn = "Alhamdulillah",
      titleUr = "الحمدللہ",
      meaningEn = "All praise is due to Allah",
      meaningUr = "تمام تعریفیں اللہ کے لیے ہیں",
    ),
    TasbeehItem(
      id = "kalima_tayyibah",
      arabicText = "لَا إِلٰهَ إِلَّا اللّٰهُ",
      titleEn = "La ilaha illallah",
      titleUr = "لا الہ الا اللہ",
      meaningEn = "There is no god worthy of worship except Allah",
      meaningUr = "اللہ کے سوا کوئی معبود نہیں",
    ),
    TasbeehItem(
      id = "durood_sharif",
      arabicText = "اللّٰهُمَّ صَلِّ عَلٰى مُحَمَّدٍ",
      titleEn = "Durood Sharif",
      titleUr = "درود شریف",
      meaningEn = "O Allah, send blessings upon Muhammad ﷺ",
      meaningUr = "اے اللہ، محمد ﷺ پر رحمت نازل فرما",
    ),
  )
}

