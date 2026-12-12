package com.example.domain

data class TimeZoneOption(
  val id: String,
  val labelEn: String,
  val labelUr: String,
  val utcOffsetLabel: String,
)

object TimeZoneCatalog {
  val options: List<TimeZoneOption> = listOf(
    TimeZoneOption("Asia/Karachi", "Azad Kashmir & Pakistan (PKT)", "آزاد کشمیر اور پاکستان (PKT)", "UTC+05:00"),
    TimeZoneOption("Asia/Kolkata", "Kashmir — Srinagar / Jammu (IST)", "کشمیر — سری نگر / جموں", "UTC+05:30"),
    TimeZoneOption("Asia/Riyadh", "Makkah & Saudi Arabia (AST)", "مکہ اور سعودی عرب", "UTC+03:00"),
    TimeZoneOption("Asia/Dubai", "Dubai / UAE (GST)", "دبئی / امارات", "UTC+04:00"),
    TimeZoneOption("Europe/Istanbul", "Istanbul / Türkiye (TRT)", "استنبول / ترکیہ", "UTC+03:00"),
    TimeZoneOption("Europe/London", "London / UK (GMT/BST)", "لندن / برطانیہ", "UTC+00:00"),
    TimeZoneOption("America/Toronto", "Toronto / Eastern (EST/EDT)", "ٹورنٹو / کینیڈا", "UTC-05:00"),
    TimeZoneOption("America/New_York", "New York / Eastern (EST/EDT)", "نیویارک / امریکہ", "UTC-05:00"),
    TimeZoneOption("Asia/Kuala_Lumpur", "Kuala Lumpur / Malaysia (MYT)", "کوالالمپور / ملائیشیا", "UTC+08:00"),
  )

  fun findLabel(id: String, isUrdu: Boolean): String {
    val found = options.firstOrNull { it.id == id }
    return if (found != null) {
      val name = if (isUrdu) found.labelUr else found.labelEn
      "$name (${found.utcOffsetLabel})"
    } else {
      id
    }
  }
}

object CityCatalog {

  val defaultCity = CityLocation(
    id = "islamabad_pk",
    nameEn = "Islamabad",
    nameUr = "اسلام آباد",
    countryEn = "Pakistan",
    countryUr = "پاکستان",
    latitude = 33.6844,
    longitude = 73.0479,
    timeZoneId = "Asia/Karachi",
  )

  val cities: List<CityLocation> = listOf(
    defaultCity,
    CityLocation("karachi_pk", "Karachi", "کراچی", "Pakistan", "پاکستان", 24.8607, 67.0011, "Asia/Karachi"),
    CityLocation("lahore_pk", "Lahore", "لاہور", "Pakistan", "پاکستان", 31.5204, 74.3587, "Asia/Karachi"),
    CityLocation("rawalpindi_pk", "Rawalpindi", "راولپنڈی", "Pakistan", "پاکستان", 33.5651, 73.0169, "Asia/Karachi"),
    CityLocation("peshawar_pk", "Peshawar", "پشاور", "Pakistan", "پاکستان", 34.0151, 71.5249, "Asia/Karachi"),
    CityLocation("quetta_pk", "Quetta", "کوئٹہ", "Pakistan", "پاکستان", 30.1798, 66.9750, "Asia/Karachi"),
    CityLocation("multan_pk", "Multan", "ملتان", "Pakistan", "پاکستان", 30.1575, 71.5249, "Asia/Karachi"),
    CityLocation("faisalabad_pk", "Faisalabad", "فیصل آباد", "Pakistan", "پاکستان", 31.4504, 73.1350, "Asia/Karachi"),
    CityLocation("sialkot_pk", "Sialkot", "سیالکوٹ", "Pakistan", "پاکستان", 32.4945, 74.5229, "Asia/Karachi"),
    CityLocation("gujranwala_pk", "Gujranwala", "گوجرانوالہ", "Pakistan", "پاکستان", 32.1877, 74.1945, "Asia/Karachi"),
    CityLocation("hyderabad_pk", "Hyderabad", "حیدرآباد", "Pakistan", "پاکستان", 25.3960, 68.3578, "Asia/Karachi"),
    CityLocation("bahawalpur_pk", "Bahawalpur", "بہاولپور", "Pakistan", "پاکستان", 29.3544, 71.6911, "Asia/Karachi"),
    CityLocation("sukkur_pk", "Sukkur", "سکھر", "Pakistan", "پاکستان", 27.7131, 68.8492, "Asia/Karachi"),
    CityLocation("abbottabad_pk", "Abbottabad", "ایبٹ آباد", "Pakistan", "پاکستان", 34.1688, 73.2215, "Asia/Karachi"),
    CityLocation("gilgit_pk", "Gilgit", "گلگت", "Pakistan", "پاکستان", 35.9208, 74.3144, "Asia/Karachi"),
    CityLocation("skardu_pk", "Skardu", "سکردو", "Pakistan", "پاکستان", 35.2971, 75.6333, "Asia/Karachi"),
    CityLocation("mingora_pk", "Mingora (Swat)", "مینگورہ (سوات)", "Pakistan", "پاکستان", 34.7717, 72.3602, "Asia/Karachi"),
    CityLocation("sargodha_pk", "Sargodha", "سرگودھا", "Pakistan", "پاکستان", 32.0740, 72.6861, "Asia/Karachi"),
    CityLocation("mardan_pk", "Mardan", "مردان", "Pakistan", "پاکستان", 34.1986, 72.0404, "Asia/Karachi"),
    CityLocation("gwadar_pk", "Gwadar", "گوادر", "Pakistan", "پاکستان", 25.1264, 62.3225, "Asia/Karachi"),
    // Azad Kashmir & Kashmir Cities
    CityLocation("muzaffarabad_ajk", "Muzaffarabad", "مظفرآباد", "Azad Kashmir", "آزاد کشمیر", 34.3700, 73.4711, "Asia/Karachi"),
    CityLocation("mirpur_ajk", "Mirpur", "میرپور", "Azad Kashmir", "آزاد کشمیر", 33.1484, 73.7518, "Asia/Karachi"),
    CityLocation("kotli_ajk", "Kotli", "کوٹلی", "Azad Kashmir", "آزاد کشمیر", 33.5156, 73.9019, "Asia/Karachi"),
    CityLocation("bhimber_ajk", "Bhimber", "بھمبر", "Azad Kashmir", "آزاد کشمیر", 32.9746, 74.0793, "Asia/Karachi"),
    CityLocation("bagh_ajk", "Bagh", "باغ", "Azad Kashmir", "آزاد کشمیر", 33.9803, 73.7747, "Asia/Karachi"),
    CityLocation("rawalakot_ajk", "Rawalakot", "راولاکوٹ", "Azad Kashmir", "آزاد کشمیر", 33.8584, 73.7654, "Asia/Karachi"),
    CityLocation("srinagar_km", "Srinagar", "سری نگر", "Kashmir", "کشمیر", 34.0837, 74.7973, "Asia/Kolkata"),
    CityLocation("jammu_km", "Jammu", "جموں", "Kashmir", "کشمیر", 32.7266, 74.8570, "Asia/Kolkata"),
    // International Islamic & Diaspora Cities
    CityLocation("makkah_sa", "Makkah", "مکہ مکرمہ", "Saudi Arabia", "سعودی عرب", 21.3891, 39.8579, "Asia/Riyadh"),
    CityLocation("madinah_sa", "Madinah", "مدینہ منورہ", "Saudi Arabia", "سعودی عرب", 24.5247, 39.5692, "Asia/Riyadh"),
    CityLocation("riyadh_sa", "Riyadh", "ریاض", "Saudi Arabia", "سعودی عرب", 24.7136, 46.6753, "Asia/Riyadh"),
    CityLocation("dubai_ae", "Dubai", "دبئی", "UAE", "متحدہ عرب امارات", 25.2048, 55.2708, "Asia/Dubai"),
    CityLocation("istanbul_tr", "Istanbul", "استنبول", "Türkiye", "ترکیہ", 41.0082, 28.9784, "Europe/Istanbul"),
    CityLocation("london_uk", "London", "لندن", "United Kingdom", "برطانیہ", 51.5072, -0.1276, "Europe/London"),
    CityLocation("toronto_ca", "Toronto", "ٹورنٹو", "Canada", "کینیڈا", 43.6532, -79.3832, "America/Toronto"),
    CityLocation("newyork_us", "New York", "نیویارک", "United States", "امریکہ", 40.7128, -74.0060, "America/New_York"),
    CityLocation("kl_my", "Kuala Lumpur", "کوالالمپور", "Malaysia", "ملائیشیا", 3.1390, 101.6869, "Asia/Kuala_Lumpur"),
  )
}
