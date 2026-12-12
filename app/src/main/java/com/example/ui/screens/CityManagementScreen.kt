package com.example.ui.screens

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AddLocationAlt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.AppLanguage
import com.example.domain.CityCatalog
import com.example.domain.CityLocation
import com.example.domain.TimeZoneCatalog
import com.example.i18n.AppStrings
import com.example.ui.PrayerUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CityManagementScreen(
  state: PrayerUiState,
  strings: AppStrings,
  onBack: () -> Unit,
  onSelectCity: (CityLocation) -> Unit,
  onAddCustomCity: (name: String, region: String, lat: Double, lon: Double, tzId: String) -> Unit,
  onDeleteCustomCity: (String) -> Unit,
  onSetTimeZoneOverride: (String?) -> Unit,
) {
  val isUrdu = state.prefs.language == AppLanguage.URDU
  val activeTzId = state.prefs.location.timeZoneId
  val activeCityName = if (isUrdu) state.prefs.location.nameUr else state.prefs.location.nameEn

  var showAddDialog by remember { mutableStateOf(false) }
  var showTzDialog by remember { mutableStateOf(false) }

  var newCityName by remember { mutableStateOf("") }
  var newCityRegion by remember { mutableStateOf("") }
  var newLatText by remember { mutableStateOf("") }
  var newLonText by remember { mutableStateOf("") }
  var newCityTz by remember { mutableStateOf("Asia/Karachi") }
  var formError by remember { mutableStateOf<String?>(null) }

  val kashmirAndAjkCities = remember {
    CityCatalog.cities.filter { it.countryEn == "Azad Kashmir" || it.countryEn == "Kashmir" }
  }

  Scaffold(
    containerColor = Color.Transparent,
    topBar = {
      TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(
          containerColor = MaterialTheme.colorScheme.background.copy(alpha = 0.65f),
        ),
        title = {
          Text(
            text = strings.cityManagementTitle,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        },
        navigationIcon = {
          IconButton(onClick = onBack, modifier = Modifier.testTag("city_mgmt_back_btn")) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back)
          }
        },
        actions = {
          IconButton(
            onClick = { showAddDialog = true },
            modifier = Modifier.testTag("city_mgmt_add_btn"),
          ) {
            Icon(Icons.Rounded.AddLocationAlt, contentDescription = strings.addCustomCity)
          }
        },
      )
    },
  ) { innerPadding ->
    LazyColumn(
      modifier = Modifier
        .fillMaxSize()
        .padding(innerPadding),
      contentPadding = PaddingValues(16.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      // Active Time Zone Card
      item {
        Surface(
          shape = MaterialTheme.shapes.large,
          color = MaterialTheme.colorScheme.surface,
          tonalElevation = 2.dp,
          modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
              Icon(Icons.Rounded.Public, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
              Spacer(Modifier.width(10.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(strings.activeTimeZoneLabel, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                Text(
                  text = "$activeCityName • ${TimeZoneCatalog.findLabel(activeTzId, isUrdu)}",
                  style = MaterialTheme.typography.titleSmall,
                  fontWeight = FontWeight.Bold,
                )
              }
            }

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              OutlinedButton(
                onClick = { onSetTimeZoneOverride(null) },
                modifier = Modifier.weight(1f).testTag("tz_auto_btn"),
              ) {
                Text(strings.timeZoneAutoCity, maxLines = 1, overflow = TextOverflow.Ellipsis)
              }
              Button(
                onClick = { showTzDialog = true },
                modifier = Modifier.weight(1f).testTag("tz_select_btn"),
              ) {
                Text(strings.timeZoneLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
              }
            }
          }
        }
      }

      // Add Custom City Action Banner
      item {
        Button(
          onClick = { showAddDialog = true },
          modifier = Modifier.fillMaxWidth().testTag("open_add_city_btn"),
          shape = RoundedCornerShape(16.dp),
        ) {
          Icon(Icons.Rounded.AddLocationAlt, contentDescription = null)
          Spacer(Modifier.width(8.dp))
          Text(strings.addCustomCity)
        }
      }

      // Custom Saved Cities
      if (state.prefs.customCities.isNotEmpty()) {
        item {
          Text(
            text = strings.customCitiesSection,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary,
          )
        }
        items(state.prefs.customCities, key = { it.id }) { city ->
          val selected = city.id == state.prefs.location.id
          Surface(
            shape = MaterialTheme.shapes.medium,
            color = if (selected) {
              MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
            } else {
              MaterialTheme.colorScheme.surface
            },
            modifier = Modifier
              .fillMaxWidth()
              .clip(MaterialTheme.shapes.medium)
              .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium)
              .clickable { onSelectCity(city) }
              .testTag("custom_city_row_${city.id}"),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(Icons.Rounded.LocationCity, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
              Spacer(Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(city.nameEn, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                  text = "${city.countryEn} • ${TimeZoneCatalog.findLabel(city.timeZoneId, isUrdu)}",
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              if (selected) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
              }
              IconButton(
                onClick = { onDeleteCustomCity(city.id) },
                modifier = Modifier.testTag("delete_city_${city.id}"),
              ) {
                Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error)
              }
            }
          }
        }
      }

      // Azad Kashmir & Kashmir Quick Switcher
      item {
        Text(
          text = strings.azadKashmirCities,
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.primary,
        )
      }
      items(kashmirAndAjkCities, key = { it.id }) { city ->
        val selected = city.id == state.prefs.location.id
        Surface(
          shape = MaterialTheme.shapes.medium,
          color = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
          } else {
            MaterialTheme.colorScheme.surface
          },
          modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium)
            .clickable { onSelectCity(city) },
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(Icons.Rounded.LocationCity, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = if (isUrdu) city.nameUr else city.nameEn,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = "${if (isUrdu) city.countryUr else city.countryEn} • ${TimeZoneCatalog.findLabel(city.timeZoneId, isUrdu)}",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            if (selected) {
              Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
          }
        }
      }
    }
  }

  // Time Zone Selector Dialog
  if (showTzDialog) {
    AlertDialog(
      onDismissRequest = { showTzDialog = false },
      title = { Text(strings.timeZoneLabel) },
      text = {
        LazyColumn(modifier = Modifier.fillMaxWidth()) {
          item {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable {
                  onSetTimeZoneOverride(null)
                  showTzDialog = false
                }
                .padding(vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              RadioButton(
                selected = state.prefs.timeZoneOverrideId == null,
                onClick = {
                  onSetTimeZoneOverride(null)
                  showTzDialog = false
                },
              )
              Text(strings.timeZoneAutoCity, style = MaterialTheme.typography.bodyMedium)
            }
          }
          items(TimeZoneCatalog.options, key = { it.id }) { tz ->
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable {
                  onSetTimeZoneOverride(tz.id)
                  showTzDialog = false
                }
                .padding(vertical = 6.dp)
                .testTag("tz_option_${tz.id}"),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              RadioButton(
                selected = state.prefs.timeZoneOverrideId == tz.id,
                onClick = {
                  onSetTimeZoneOverride(tz.id)
                  showTzDialog = false
                },
              )
              Column {
                Text(
                  text = if (isUrdu) tz.labelUr else tz.labelEn,
                  style = MaterialTheme.typography.bodyMedium,
                  fontWeight = FontWeight.SemiBold,
                )
                Text(
                  text = "${tz.id} • ${tz.utcOffsetLabel}",
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { showTzDialog = false }) {
          Text(strings.close)
        }
      },
    )
  }

  // Add Custom City Dialog
  if (showAddDialog) {
    AlertDialog(
      onDismissRequest = { showAddDialog = false },
      title = { Text(strings.addCustomCity) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = newCityName,
            onValueChange = { newCityName = it; formError = null },
            placeholder = { Text(strings.cityNameHint) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("custom_city_name_input"),
          )
          OutlinedTextField(
            value = newCityRegion,
            onValueChange = { newCityRegion = it },
            placeholder = { Text(strings.regionNameHint) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
          )
          Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
              value = newLatText,
              onValueChange = { newLatText = it; formError = null },
              placeholder = { Text(strings.latitudeHint) },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
              singleLine = true,
              modifier = Modifier.weight(1f).testTag("custom_city_lat_input"),
            )
            OutlinedTextField(
              value = newLonText,
              onValueChange = { newLonText = it; formError = null },
              placeholder = { Text(strings.longitudeHint) },
              keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
              singleLine = true,
              modifier = Modifier.weight(1f).testTag("custom_city_lon_input"),
            )
          }
          Text(strings.timeZoneLabel, style = MaterialTheme.typography.labelLarge)
          Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            TimeZoneCatalog.options.take(4).forEach { tz ->
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(8.dp))
                  .clickable { newCityTz = tz.id }
                  .padding(vertical = 2.dp),
              ) {
                RadioButton(selected = newCityTz == tz.id, onClick = { newCityTz = tz.id })
                Text(
                  text = "${if (isUrdu) tz.labelUr else tz.labelEn} (${tz.utcOffsetLabel})",
                  style = MaterialTheme.typography.bodySmall,
                )
              }
            }
          }
          if (formError != null) {
            Text(
              text = formError!!,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.error,
            )
          }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            val lat = newLatText.trim().toDoubleOrNull()
            val lon = newLonText.trim().toDoubleOrNull()
            if (newCityName.isBlank() || lat == null || lon == null || lat !in -90.0..90.0 || lon !in -180.0..180.0) {
              formError = strings.invalidCoordinatesMsg
            } else {
              onAddCustomCity(newCityName, newCityRegion, lat, lon, newCityTz)
              newCityName = ""
              newCityRegion = ""
              newLatText = ""
              newLonText = ""
              formError = null
              showAddDialog = false
            }
          },
          modifier = Modifier.testTag("save_custom_city_btn"),
        ) {
          Text(strings.saveCityButton)
        }
      },
      dismissButton = {
        TextButton(onClick = { showAddDialog = false }) {
          Text(strings.close)
        }
      },
    )
  }
}
