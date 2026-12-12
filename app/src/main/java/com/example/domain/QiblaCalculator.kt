package com.example.domain

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

object QiblaCalculator {

  // Kaaba coordinates in Masjid al-Haram, Makkah
  const val KAABA_LATITUDE = 21.422487
  const val KAABA_LONGITUDE = 39.826206
  private const val EARTH_RADIUS_KM = 6371.0

  /**
   * Returns Qibla bearing in degrees clockwise from True North [0, 360).
   */
  fun calculateQiblaBearing(latitude: Double, longitude: Double): Double {
    val latRad = Math.toRadians(latitude)
    val lonRad = Math.toRadians(longitude)
    val kaabaLatRad = Math.toRadians(KAABA_LATITUDE)
    val kaabaLonRad = Math.toRadians(KAABA_LONGITUDE)

    val deltaLon = kaabaLonRad - lonRad
    val y = sin(deltaLon)
    val x = cos(latRad) * kotlin.math.tan(kaabaLatRad) - sin(latRad) * cos(deltaLon)
    var bearing = Math.toDegrees(atan2(y, x))
    if (bearing < 0) bearing += 360.0
    return bearing
  }

  /**
   * Returns great-circle distance from user location to Kaaba in kilometers.
   */
  fun calculateDistanceToKaabaKm(latitude: Double, longitude: Double): Double {
    val dLat = Math.toRadians(KAABA_LATITUDE - latitude)
    val dLon = Math.toRadians(KAABA_LONGITUDE - longitude)
    val lat1 = Math.toRadians(latitude)
    val lat2 = Math.toRadians(KAABA_LATITUDE)

    val a = sin(dLat / 2).pow(2) + cos(lat1) * cos(lat2) * sin(dLon / 2).pow(2)
    val c = 2 * atan2(sqrt(a), sqrt(1 - a))
    return EARTH_RADIUS_KM * c
  }

  fun cardinalDirection(bearingDeg: Double, isUrdu: Boolean): String {
    val normalized = ((bearingDeg % 360.0) + 360.0) % 360.0
    val index = (((normalized + 22.5) / 45.0).toInt()) % 8
    return if (isUrdu) {
      when (index) {
        0 -> "شمال"
        1 -> "شمال مشرق"
        2 -> "مشرق"
        3 -> "جنوب مشرق"
        4 -> "جنوب"
        5 -> "جنوب مغرب"
        6 -> "مغرب"
        else -> "شمال مغرب"
      }
    } else {
      when (index) {
        0 -> "N"
        1 -> "NE"
        2 -> "E"
        3 -> "SE"
        4 -> "S"
        5 -> "SW"
        6 -> "W"
        else -> "NW"
      }
    }
  }
}
