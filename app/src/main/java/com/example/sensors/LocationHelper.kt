package com.example.sensors

import android.Manifest
import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.Looper
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import com.example.domain.CityCatalog
import com.example.domain.CityLocation
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import java.util.Locale
import java.util.TimeZone
import kotlin.coroutines.resume
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

class LocationHelper(private val context: Context) {

  private val fusedClient by lazy { LocationServices.getFusedLocationProviderClient(context) }

  fun hasLocationPermission(): Boolean {
    val coarse = ContextCompat.checkSelfPermission(
      context,
      Manifest.permission.ACCESS_COARSE_LOCATION,
    ) == PackageManager.PERMISSION_GRANTED
    val fine = ContextCompat.checkSelfPermission(
      context,
      Manifest.permission.ACCESS_FINE_LOCATION,
    ) == PackageManager.PERMISSION_GRANTED
    return coarse || fine
  }

  fun isLocationServicesEnabled(): Boolean {
    val lm = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager ?: return false
    return LocationManagerCompat.isLocationEnabled(lm)
  }

  fun observeLocationServicesEnabled(): Flow<Boolean> = callbackFlow {
    trySend(isLocationServicesEnabled())
    val receiver = object : BroadcastReceiver() {
      override fun onReceive(ctx: Context?, intent: Intent?) {
        trySend(isLocationServicesEnabled())
      }
    }
    val filter = IntentFilter().apply {
      addAction(LocationManager.PROVIDERS_CHANGED_ACTION)
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
        addAction(LocationManager.MODE_CHANGED_ACTION)
      }
    }
    ContextCompat.registerReceiver(context, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
    awaitClose {
      runCatching { context.unregisterReceiver(receiver) }
    }
  }

  @SuppressLint("MissingPermission")
  fun observeLiveLocation(): Flow<CityLocation> = callbackFlow {
    if (!hasLocationPermission() || !isLocationServicesEnabled()) {
      close()
      return@callbackFlow
    }

    val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    // Emit last known / immediate fix first for fast UI responsiveness
    fusedClient.lastLocation.addOnSuccessListener { last ->
      if (last != null) {
        scope.launch {
          trySend(buildCityFromLocation(last))
        }
      }
    }

    val request = LocationRequest.Builder(Priority.PRIORITY_BALANCED_POWER_ACCURACY, 15_000L)
      .setMinUpdateIntervalMillis(8_000L)
      .setMinUpdateDistanceMeters(150f)
      .build()

    val callback = object : LocationCallback() {
      override fun onLocationResult(result: LocationResult) {
        val loc = result.lastLocation ?: return
        scope.launch {
          trySend(buildCityFromLocation(loc))
        }
      }
    }

    fusedClient.requestLocationUpdates(request, callback, Looper.getMainLooper())
    awaitClose {
      fusedClient.removeLocationUpdates(callback)
    }
  }

  @SuppressLint("MissingPermission")
  suspend fun detectCurrentLocation(): CityLocation? {
    if (!hasLocationPermission()) return null

    val location: Location? = suspendCancellableCoroutine { cont ->
      val cts = CancellationTokenSource()
      cont.invokeOnCancellation { cts.cancel() }

      fusedClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cts.token)
        .addOnSuccessListener { current ->
          if (current != null) {
            if (cont.isActive) cont.resume(current)
          } else {
            fusedClient.lastLocation
              .addOnSuccessListener { last ->
                if (cont.isActive) cont.resume(last)
              }
              .addOnFailureListener {
                if (cont.isActive) cont.resume(null)
              }
          }
        }
        .addOnFailureListener {
          fusedClient.lastLocation
            .addOnSuccessListener { last ->
              if (cont.isActive) cont.resume(last)
            }
            .addOnFailureListener {
              if (cont.isActive) cont.resume(null)
            }
        }
    }

    if (location == null) return null
    return buildCityFromLocation(location)
  }

  private suspend fun buildCityFromLocation(location: Location): CityLocation {
    val resolvedNames = reverseGeocode(location.latitude, location.longitude)
    val nearestCatalog = findNearestCatalogCity(location.latitude, location.longitude)
    val cityNameEn = resolvedNames?.first ?: nearestCatalog?.nameEn ?: "Live Location"
    val cityNameUr = nearestCatalog?.takeIf {
      it.nameEn.equals(cityNameEn, ignoreCase = true)
    }?.nameUr ?: cityNameEn
    val countryEn = resolvedNames?.second ?: nearestCatalog?.countryEn ?: ""
    val countryUr = nearestCatalog?.takeIf {
      it.countryEn.equals(countryEn, ignoreCase = true)
    }?.countryUr ?: countryEn

    return CityLocation(
      id = "gps_${String.format(Locale.ENGLISH, "%.4f_%.4f", location.latitude, location.longitude)}",
      nameEn = cityNameEn,
      nameUr = cityNameUr,
      countryEn = countryEn,
      countryUr = countryUr,
      latitude = location.latitude,
      longitude = location.longitude,
      timeZoneId = TimeZone.getDefault().id,
      isAutoDetected = true,
    )
  }

  private suspend fun reverseGeocode(lat: Double, lon: Double): Pair<String, String>? =
    withContext(Dispatchers.IO) {
      if (!Geocoder.isPresent()) return@withContext null
      try {
        val geocoder = Geocoder(context, Locale.ENGLISH)
        val address: Address? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
          suspendCancellableCoroutine { cont ->
            geocoder.getFromLocation(lat, lon, 1) { list ->
              if (cont.isActive) cont.resume(list.firstOrNull())
            }
          }
        } else {
          @Suppress("DEPRECATION")
          geocoder.getFromLocation(lat, lon, 1)?.firstOrNull()
        }
        val city = address?.locality ?: address?.subAdminArea ?: address?.adminArea
        val country = address?.countryName ?: ""
        if (!city.isNullOrBlank()) city to country else null
      } catch (_: Exception) {
        null
      }
    }

  private fun findNearestCatalogCity(lat: Double, lon: Double): CityLocation? {
    val nearest = CityCatalog.cities.minByOrNull { c ->
      distanceKm(lat, lon, c.latitude, c.longitude)
    } ?: return null
    return if (distanceKm(lat, lon, nearest.latitude, nearest.longitude) <= 60.0) {
      nearest
    } else {
      null
    }
  }

  companion object {
    fun distanceKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
      val dLat = Math.toRadians(lat2 - lat1)
      val dLon = Math.toRadians(lon2 - lon1)
      val a = sin(dLat / 2).pow(2) +
        cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
      val c = 2 * atan2(sqrt(a), sqrt(1 - a))
      return 6371.0 * c
    }
  }
}
