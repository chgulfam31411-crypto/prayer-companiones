package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.GpsFixed
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.CityCatalog
import com.example.domain.CityLocation
import com.example.domain.HijriCalendarEngine
import com.example.domain.HijriDate
import com.example.i18n.AppStrings
import com.example.ui.theme.GoldBright
import com.example.ui.theme.LocalAppThemeMode
import com.example.ui.theme.emblemBadgeColor
import com.example.ui.theme.isGreenTheme
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.cos
import kotlin.math.sin

fun formatTime(millis: Long, timeZoneId: String): String {
  val fmt = SimpleDateFormat("h:mm a", Locale.ENGLISH)
  fmt.timeZone = TimeZone.getTimeZone(timeZoneId)
  return fmt.format(Date(millis))
}

fun formatCountdown(totalSeconds: Long): String {
  val safe = totalSeconds.coerceAtLeast(0L)
  val h = safe / 3600L
  val m = (safe % 3600L) / 60L
  val s = safe % 60L
  return String.format(Locale.ENGLISH, "%02d:%02d:%02d", h, m, s)
}

fun formatGregorianDate(millis: Long, timeZoneId: String, dayOffset: Int = 0): String {
  val tz = TimeZone.getTimeZone(timeZoneId)
  val cal = Calendar.getInstance(tz).apply {
    timeInMillis = millis
    add(Calendar.DAY_OF_MONTH, dayOffset)
  }
  val fmt = SimpleDateFormat("EEE, d MMM yyyy", Locale.ENGLISH)
  fmt.timeZone = tz
  return fmt.format(cal.time)
}

fun formatShortGregorian(year: Int, month: Int, day: Int): String {
  val cal = Calendar.getInstance().apply {
    set(Calendar.YEAR, year)
    set(Calendar.MONTH, month - 1)
    set(Calendar.DAY_OF_MONTH, day)
  }
  return SimpleDateFormat("d MMM", Locale.ENGLISH).format(cal.time)
}

fun formatHijriDate(hijri: HijriDate, isUrdu: Boolean): String {
  val monthName = HijriCalendarEngine.monthName(hijri.month, isUrdu)
  val suffix = if (isUrdu) "ھ" else "AH"
  return "${hijri.day} $monthName ${hijri.year} $suffix"
}

@Composable
fun IslamicStarLatticeBackground(
  modifier: Modifier = Modifier,
  lineColor: Color = GoldBright.copy(alpha = 0.08f),
) {
  Canvas(modifier = modifier) {
    val step = 64.dp.toPx()
    val cols = (size.width / step).toInt() + 2
    val rows = (size.height / step).toInt() + 2
    val radius = step * 0.34f
    for (r in 0..rows) {
      for (c in 0..cols) {
        val cx = c * step + if (r % 2 == 1) step * 0.5f else 0f
        val cy = r * step
        for (i in 0 until 8) {
          val a1 = Math.toRadians((i * 45).toDouble())
          val a2 = Math.toRadians(((i + 3) * 45).toDouble())
          drawLine(
            color = lineColor,
            start = Offset(cx + (radius * cos(a1)).toFloat(), cy + (radius * sin(a1)).toFloat()),
            end = Offset(cx + (radius * cos(a2)).toFloat(), cy + (radius * sin(a2)).toFloat()),
            strokeWidth = 1.dp.toPx(),
          )
        }
        drawCircle(
          color = lineColor.copy(alpha = lineColor.alpha * 0.7f),
          radius = radius * 0.35f,
          center = Offset(cx, cy),
          style = Stroke(width = 0.8.dp.toPx()),
        )
      }
    }
  }
}

@Composable
fun AppBackgroundBackdrop(
  isDark: Boolean,
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit,
) {
  val themeMode = LocalAppThemeMode.current
  val green = themeMode.isGreenTheme()

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.background),
  ) {
    Image(
      painter = painterResource(id = R.drawable.img_islamic_night_bg),
      contentDescription = null,
      contentScale = ContentScale.Crop,
      alpha = if (isDark) 0.42f else 0.20f,
      modifier = Modifier.fillMaxSize(),
    )
    Box(
      modifier = Modifier
        .fillMaxSize()
        .background(
          Brush.verticalGradient(
            colors = if (isDark) {
              if (green) {
                listOf(
                  Color(0xFF071610).copy(alpha = 0.48f),
                  Color(0xFF0A2419).copy(alpha = 0.30f),
                  Color(0xFF071610).copy(alpha = 0.56f),
                )
              } else {
                listOf(
                  Color(0xFF07111F).copy(alpha = 0.45f),
                  Color(0xFF0D203B).copy(alpha = 0.28f),
                  Color(0xFF07111F).copy(alpha = 0.52f),
                )
              }
            } else {
              listOf(
                MaterialTheme.colorScheme.background.copy(alpha = 0.72f),
                MaterialTheme.colorScheme.background.copy(alpha = 0.66f),
                MaterialTheme.colorScheme.background.copy(alpha = 0.78f),
              )
            },
          ),
        ),
    )
    content()
  }
}

@Composable
fun SplashOverlay(
  visible: Boolean,
  strings: AppStrings,
) {
  val themeMode = LocalAppThemeMode.current
  val splashColors = if (themeMode.isGreenTheme()) {
    listOf(Color(0xFF0B4F36), Color(0xFF063122), Color(0xFF041D14))
  } else {
    listOf(Color(0xFF103F7D), Color(0xFF09254D), Color(0xFF051329))
  }

  AnimatedVisibility(
    visible = visible,
    exit = fadeOut(animationSpec = tween(450)) + scaleOut(targetScale = 1.04f, animationSpec = tween(450)),
  ) {
      Box(
        modifier = Modifier
          .fillMaxSize()
          .background(Brush.verticalGradient(splashColors)),
        contentAlignment = Alignment.Center,
      ) {
        IslamicStarLatticeBackground(
          modifier = Modifier.fillMaxSize(),
          lineColor = GoldBright.copy(alpha = 0.10f),
        )
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(16.dp),
          modifier = Modifier.padding(32.dp),
        ) {
          Surface(
            shape = CircleShape,
            color = Color(0xFF0D2D53),
            shadowElevation = 12.dp,
            border = androidx.compose.foundation.BorderStroke(2.dp, GoldBright.copy(alpha = 0.7f)),
            modifier = Modifier.size(116.dp),
          ) {
            Image(
              painter = painterResource(id = R.drawable.img_launcher_emblem),
              contentDescription = strings.appTitle,
              contentScale = ContentScale.Crop,
              modifier = Modifier.fillMaxSize().clip(CircleShape),
            )
          }
          Text(
            text = "Prayer Reminder",
            style = MaterialTheme.typography.displaySmall,
            color = Color.White,
          )
          Text(
            text = "پریئر ریمائنڈر",
            style = MaterialTheme.typography.headlineMedium,
            color = GoldBright,
          )
        }
      }
  }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LocationPickerSheet(
  currentCity: CityLocation,
  customCities: List<CityLocation>,
  isUrdu: Boolean,
  isDetecting: Boolean,
  liveLocationEnabled: Boolean,
  hasLocationPermission: Boolean,
  isDeviceLocationEnabled: Boolean,
  isLiveTrackingActive: Boolean,
  strings: AppStrings,
  onDetectGps: () -> Unit,
  onToggleLiveLocation: (Boolean) -> Unit,
  onSelectCity: (CityLocation) -> Unit,
  onOpenCityManagement: () -> Unit,
  onDismiss: () -> Unit,
) {
  val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
  var query by remember { mutableStateOf("") }

  val allAvailableCities = remember(customCities) {
    customCities + CityCatalog.cities
  }

  val filteredCities = remember(query, allAvailableCities) {
    val q = query.trim().lowercase(Locale.ENGLISH)
    if (q.isEmpty()) {
      allAvailableCities
    } else {
      allAvailableCities.filter {
        it.nameEn.lowercase(Locale.ENGLISH).contains(q) ||
          it.nameUr.contains(q) ||
          it.countryEn.lowercase(Locale.ENGLISH).contains(q) ||
          it.countryUr.contains(q)
      }
    }
  }

  val customFiltered = remember(filteredCities, customCities) {
    val ids = customCities.map { it.id }.toSet()
    filteredCities.filter { it.id in ids }
  }
  val pakistanCities = remember(filteredCities, customCities) {
    val ids = customCities.map { it.id }.toSet()
    filteredCities.filter { it.id !in ids && it.countryEn == "Pakistan" }
  }
  val azadKashmirCities = remember(filteredCities, customCities) {
    val ids = customCities.map { it.id }.toSet()
    filteredCities.filter { it.id !in ids && (it.countryEn == "Azad Kashmir" || it.countryEn == "Kashmir") }
  }
  val globalCities = remember(filteredCities, customCities) {
    val ids = customCities.map { it.id }.toSet()
    filteredCities.filter {
      it.id !in ids && it.countryEn != "Pakistan" && it.countryEn != "Azad Kashmir" && it.countryEn != "Kashmir"
    }
  }

  ModalBottomSheet(
    onDismissRequest = onDismiss,
    sheetState = sheetState,
    containerColor = MaterialTheme.colorScheme.surface,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 20.dp)
        .padding(bottom = 24.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = strings.changeLocation,
          style = MaterialTheme.typography.headlineSmall,
        )
        IconButton(
          onClick = onDismiss,
          modifier = Modifier.testTag("close_location_sheet_btn"),
        ) {
          Icon(Icons.Rounded.Close, contentDescription = strings.close)
        }
      }

      Spacer(Modifier.height(10.dp))

      // Live Location (Auto GPS) Switch Card
      val latStr = String.format(Locale.ENGLISH, "%.4f", currentCity.latitude)
      val lonStr = String.format(Locale.ENGLISH, "%.4f", currentCity.longitude)
      Surface(
        shape = RoundedCornerShape(16.dp),
        color = if (isLiveTrackingActive) {
          MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
        } else {
          MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        },
        modifier = Modifier
          .fillMaxWidth()
          .testTag("sheet_live_location_card"),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = Icons.Rounded.MyLocation,
            contentDescription = null,
            tint = if (isLiveTrackingActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(Modifier.width(10.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = strings.liveLocationTitle,
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = when {
                isLiveTrackingActive -> "${strings.liveLocationBadge} • $latStr°, $lonStr°"
                liveLocationEnabled && !hasLocationPermission -> strings.liveLocationPermissionNeeded
                liveLocationEnabled && !isDeviceLocationEnabled -> strings.liveLocationGpsOff
                else -> strings.liveLocationSubtitle
              },
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          androidx.compose.material3.Switch(
            checked = liveLocationEnabled && hasLocationPermission && isDeviceLocationEnabled,
            onCheckedChange = onToggleLiveLocation,
            modifier = Modifier.testTag("sheet_live_location_switch"),
          )
        }
      }

      Spacer(Modifier.height(10.dp))

      Button(
        onClick = onDetectGps,
        enabled = !isDetecting,
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 50.dp)
          .testTag("detect_gps_button"),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
          containerColor = MaterialTheme.colorScheme.primary,
        ),
      ) {
        if (isDetecting) {
          CircularProgressIndicator(
            modifier = Modifier.size(18.dp),
            strokeWidth = 2.dp,
            color = MaterialTheme.colorScheme.onPrimary,
          )
          Spacer(Modifier.width(10.dp))
          Text(strings.detectingLocation)
        } else {
          Icon(Icons.Rounded.MyLocation, contentDescription = null)
          Spacer(Modifier.width(10.dp))
          Text(strings.detectLocation)
        }
      }

      Spacer(Modifier.height(8.dp))

      androidx.compose.material3.OutlinedButton(
        onClick = {
          onDismiss()
          onOpenCityManagement()
        },
        modifier = Modifier
          .fillMaxWidth()
          .testTag("sheet_manage_cities_btn"),
        shape = RoundedCornerShape(16.dp),
      ) {
        Text(strings.manageCitiesButton)
      }

      Spacer(Modifier.height(10.dp))

      OutlinedTextField(
        value = query,
        onValueChange = { query = it },
        placeholder = { Text(strings.searchCityHint, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
        trailingIcon = {
          if (query.isNotEmpty()) {
            IconButton(onClick = { query = "" }) {
              Icon(Icons.Rounded.Close, contentDescription = strings.close)
            }
          }
        },
        singleLine = true,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("city_search_input"),
      )

      Spacer(Modifier.height(12.dp))

      LazyColumn(
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(max = 360.dp),
        contentPadding = PaddingValues(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        if (customFiltered.isNotEmpty()) {
          item {
            Text(
              text = strings.customCitiesSection,
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.secondary,
              modifier = Modifier.padding(vertical = 6.dp),
            )
          }
          items(customFiltered, key = { it.id }) { city ->
            CityRow(
              city = city,
              isSelected = city.id == currentCity.id,
              isUrdu = isUrdu,
              onClick = {
                onSelectCity(city)
                onDismiss()
              },
            )
          }
          item { HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp)) }
        }
        if (pakistanCities.isNotEmpty()) {
          item {
            Text(
              text = strings.pakistanCities,
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.primary,
              modifier = Modifier.padding(vertical = 6.dp),
            )
          }
          items(pakistanCities, key = { it.id }) { city ->
            CityRow(
              city = city,
              isSelected = city.id == currentCity.id,
              isUrdu = isUrdu,
              onClick = {
                onSelectCity(city)
                onDismiss()
              },
            )
          }
        }
        if (azadKashmirCities.isNotEmpty()) {
          item {
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            Text(
              text = strings.azadKashmirCities,
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.primary,
              modifier = Modifier.padding(vertical = 6.dp),
            )
          }
          items(azadKashmirCities, key = { it.id }) { city ->
            CityRow(
              city = city,
              isSelected = city.id == currentCity.id,
              isUrdu = isUrdu,
              onClick = {
                onSelectCity(city)
                onDismiss()
              },
            )
          }
        }
        if (globalCities.isNotEmpty()) {
          item {
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
            Text(
              text = strings.globalCities,
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.primary,
              modifier = Modifier.padding(vertical = 6.dp),
            )
          }
          items(globalCities, key = { it.id }) { city ->
            CityRow(
              city = city,
              isSelected = city.id == currentCity.id,
              isUrdu = isUrdu,
              onClick = {
                onSelectCity(city)
                onDismiss()
              },
            )
          }
        }
      }
    }
  }
}

@Composable
private fun CityRow(
  city: CityLocation,
  isSelected: Boolean,
  isUrdu: Boolean,
  onClick: () -> Unit,
) {
  val bg = if (isSelected) {
    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
  } else {
    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)
  }
  Row(
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(14.dp))
      .background(bg)
      .clickable(onClick = onClick)
      .padding(horizontal = 14.dp, vertical = 12.dp)
      .testTag("city_item_${city.id}"),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Icon(
      imageVector = if (city.isAutoDetected) Icons.Rounded.GpsFixed else Icons.Rounded.LocationCity,
      contentDescription = null,
      tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
      modifier = Modifier.size(20.dp),
    )
    Spacer(Modifier.width(12.dp))
    Column(modifier = Modifier.weight(1f)) {
      Text(
        text = if (isUrdu) city.nameUr else city.nameEn,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
      )
      Text(
        text = if (isUrdu) city.countryUr else city.countryEn,
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    if (isSelected) {
      Icon(
        imageVector = Icons.Rounded.CheckCircle,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
      )
    }
  }
}
