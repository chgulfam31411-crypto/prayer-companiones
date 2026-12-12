package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BatteryAlert
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.AppLanguage
import com.example.domain.AsrMethod
import com.example.domain.CalculationMethod
import com.example.domain.NotificationMode
import com.example.domain.PrayerType
import com.example.i18n.AppStrings
import com.example.notifications.PrayerAlarmScheduler
import com.example.ui.PrayerUiState
import com.example.ui.theme.ThemeMode
import com.example.ui.theme.previewSwatchPair

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
  state: PrayerUiState,
  strings: AppStrings,
  onBack: () -> Unit,
  onSetLanguage: (AppLanguage) -> Unit,
  onSetThemeMode: (ThemeMode) -> Unit,
  onOpenLocationSheet: () -> Unit,
  onToggleLiveLocation: (Boolean) -> Unit,
  onOpenCityManagement: () -> Unit,
  onSetCalculationMethod: (CalculationMethod) -> Unit,
  onSetAsrMethod: (AsrMethod) -> Unit,
  onTogglePrayerNotification: (PrayerType) -> Unit,
  onSetNotificationMode: (NotificationMode) -> Unit,
  onSetReminderMinutes: (Int) -> Unit,
  onTestNotification: () -> Unit,
  onAdjustPrayerMinutes: (PrayerType, Int) -> Unit,
  onResetAdjustments: () -> Unit,
  onOpenAbout: () -> Unit,
) {
  val context = LocalContext.current
  val isUrdu = state.prefs.language == AppLanguage.URDU
  val cityName = if (isUrdu) state.prefs.location.nameUr else state.prefs.location.nameEn
  val canExactAlarms = remember(state.nowMillis) { PrayerAlarmScheduler.canScheduleExactAlarms(context) }

  var showMethodDialog by remember { mutableStateOf(false) }

  Scaffold(
    containerColor = Color.Transparent,
    topBar = {
      TopAppBar(
        colors = androidx.compose.material3.TopAppBarDefaults.topAppBarColors(
          containerColor = MaterialTheme.colorScheme.background.copy(alpha = 0.65f),
        ),
        title = { Text(strings.settings) },
        navigationIcon = {
          IconButton(onClick = onBack, modifier = Modifier.testTag("settings_back_btn")) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back)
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
      // Language
      item {
        SettingsCard(title = strings.languageLabel) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            AppLanguage.entries.forEach { lang ->
              FilterChip(
                selected = state.prefs.language == lang,
                onClick = { onSetLanguage(lang) },
                label = { Text(lang.nativeName) },
                modifier = Modifier.testTag("lang_${lang.code}_btn"),
              )
            }
          }
        }
      }

      // Theme (4 Color Themes: White Blue, Dark Green, Dark Blue, White Green)
      item {
        SettingsCard(title = strings.themeLabel) {
          val themeOptions = listOf(
            ThemeMode.WHITE_BLUE to strings.themeWhiteBlue,
            ThemeMode.DARK_GREEN to strings.themeDarkGreen,
            ThemeMode.DARK_BLUE to strings.themeDarkBlue,
            ThemeMode.WHITE_GREEN to strings.themeWhiteGreen,
          )
          Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            themeOptions.chunked(2).forEach { rowItems ->
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                rowItems.forEach { (mode, label) ->
                  val selected = state.prefs.themeMode == mode
                  val (bgColor, accentColor) = mode.previewSwatchPair()
                  Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) {
                      MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f)
                    } else {
                      MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.4f)
                    },
                    modifier = Modifier
                      .weight(1f)
                      .clip(RoundedCornerShape(14.dp))
                      .border(
                        width = if (selected) 2.dp else 1.dp,
                        color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                        shape = RoundedCornerShape(14.dp),
                      )
                      .clickable { onSetThemeMode(mode) }
                      .testTag("theme_${mode.name.lowercase()}_btn"),
                  ) {
                    Row(
                      modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Box(
                        modifier = Modifier
                          .size(28.dp)
                          .clip(CircleShape)
                          .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape),
                      ) {
                        Row(modifier = Modifier.fillMaxSize()) {
                          Box(modifier = Modifier.weight(1f).fillMaxSize().background(bgColor))
                          Box(modifier = Modifier.weight(1f).fillMaxSize().background(accentColor))
                        }
                      }
                      Spacer(Modifier.width(10.dp))
                      Text(
                        text = label,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        color = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                      )
                      if (selected) {
                        Spacer(Modifier.width(4.dp))
                        Icon(
                          imageVector = Icons.Rounded.CheckCircle,
                          contentDescription = label,
                          tint = MaterialTheme.colorScheme.primary,
                          modifier = Modifier.size(18.dp),
                        )
                      }
                    }
                  }
                }
              }
            }
          }
        }
      }

      // Location & Calculation Method
      item {
        SettingsCard(title = strings.changeLocation) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .clickable(onClick = onOpenLocationSheet)
              .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(cityName, style = MaterialTheme.typography.titleMedium)
              Text(
                if (state.isLiveTrackingActive) {
                  val lat = String.format(java.util.Locale.ENGLISH, "%.4f", state.prefs.location.latitude)
                  val lon = String.format(java.util.Locale.ENGLISH, "%.4f", state.prefs.location.longitude)
                  "${strings.liveLocationBadge} • $lat°, $lon°"
                } else if (state.prefs.location.isAutoDetected) {
                  strings.autoGpsLabel
                } else {
                  strings.manualCityLabel
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null)
          }

          HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(strings.liveLocationTitle, style = MaterialTheme.typography.labelLarge)
              Text(
                text = when {
                  state.isLiveTrackingActive -> strings.liveLocationSubtitle
                  state.prefs.liveLocationEnabled && !state.hasLocationPermission -> strings.liveLocationPermissionNeeded
                  state.prefs.liveLocationEnabled && !state.isDeviceLocationEnabled -> strings.liveLocationGpsOff
                  else -> strings.liveLocationSubtitle
                },
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Spacer(Modifier.width(8.dp))
            Switch(
              checked = state.prefs.liveLocationEnabled && state.hasLocationPermission && state.isDeviceLocationEnabled,
              onCheckedChange = onToggleLiveLocation,
              modifier = Modifier.testTag("settings_live_location_switch"),
            )
          }

          HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .clickable(onClick = onOpenCityManagement)
              .padding(vertical = 8.dp)
              .testTag("settings_city_mgmt_row"),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(Icons.Rounded.Schedule, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(strings.manageCitiesButton, style = MaterialTheme.typography.labelLarge)
              Text(
                com.example.domain.TimeZoneCatalog.findLabel(state.prefs.location.timeZoneId, isUrdu),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.primary,
              )
            }
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null)
          }

          HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

          Row(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .clickable { showMethodDialog = true }
              .padding(vertical = 8.dp)
              .testTag("calculation_method_row"),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(Icons.Rounded.Schedule, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(strings.calculationMethod, style = MaterialTheme.typography.labelLarge)
              Text(
                if (isUrdu) state.prefs.calculationMethod.nameUr else state.prefs.calculationMethod.nameEn,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.primary,
              )
            }
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null)
          }

          HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))

          Text(strings.asrMethod, style = MaterialTheme.typography.labelLarge)
          Spacer(Modifier.height(6.dp))
          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            AsrMethod.entries.forEach { asr ->
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .clip(RoundedCornerShape(10.dp))
                  .clickable { onSetAsrMethod(asr) }
                  .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                RadioButton(
                  selected = state.prefs.asrMethod == asr,
                  onClick = { onSetAsrMethod(asr) },
                )
                Text(
                  text = if (isUrdu) asr.nameUr else asr.nameEn,
                  style = MaterialTheme.typography.bodyMedium,
                )
              }
            }
          }
        }
      }

      // Azan & Notifications
      item {
        SettingsCard(title = strings.notificationsTitle) {
          Text(strings.notificationMode, style = MaterialTheme.typography.labelLarge)
          Spacer(Modifier.height(6.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            listOf(
              NotificationMode.FULL_AZAN to strings.fullAzan,
              NotificationMode.SIMPLE_CHIME to strings.simpleChime,
              NotificationMode.SILENT to strings.silentMode,
            ).forEach { (mode, label) ->
              FilterChip(
                selected = state.prefs.notificationMode == mode,
                onClick = { onSetNotificationMode(mode) },
                label = { Text(label, maxLines = 1) },
              )
            }
          }

          Spacer(Modifier.height(10.dp))
          Text(strings.reminderBeforePrayer, style = MaterialTheme.typography.labelLarge)
          Spacer(Modifier.height(6.dp))
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            listOf(0, 5, 10, 15, 30).forEach { mins ->
              FilterChip(
                selected = state.prefs.reminderMinutesBefore == mins,
                onClick = { onSetReminderMinutes(mins) },
                label = {
                  Text(if (mins == 0) strings.onTime else "$mins${strings.minutesShort}")
                },
              )
            }
          }

          HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp))

          PrayerType.entries.filter { it.isFard }.forEach { prayer ->
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 2.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(strings.prayerName(prayer), style = MaterialTheme.typography.bodyLarge)
              Switch(
                checked = state.prefs.enabledPrayers[prayer] == true,
                onCheckedChange = { onTogglePrayerNotification(prayer) },
                modifier = Modifier.testTag("settings_switch_${prayer.key}"),
              )
            }
          }

          Spacer(Modifier.height(10.dp))
          Button(
            onClick = onTestNotification,
            modifier = Modifier.fillMaxWidth().testTag("test_notification_button"),
          ) {
            Icon(Icons.Rounded.NotificationsActive, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text(strings.testNotification)
          }

          if (!canExactAlarms && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Spacer(Modifier.height(10.dp))
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = MaterialTheme.colorScheme.secondaryContainer,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Column(modifier = Modifier.padding(12.dp)) {
                Text(strings.exactAlarmPermissionTitle, style = MaterialTheme.typography.titleSmall)
                Text(strings.exactAlarmPermissionBody, style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(6.dp))
                OutlinedButton(
                  onClick = {
                    val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                      data = Uri.parse("package:${context.packageName}")
                    }
                    runCatching { context.startActivity(intent) }
                  },
                ) {
                  Text(strings.grantPermission)
                }
              }
            }
          }

          Spacer(Modifier.height(10.dp))
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Row(
              modifier = Modifier.padding(12.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Icon(Icons.Rounded.BatteryAlert, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
              Spacer(Modifier.width(10.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(strings.batteryOptimizationTitle, style = MaterialTheme.typography.labelLarge)
                Text(strings.batteryOptimizationBody, style = MaterialTheme.typography.bodySmall)
              }
              TextButton(
                onClick = {
                  runCatching {
                    context.startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
                  }
                },
              ) {
                Text(strings.openBatterySettings)
              }
            }
          }
        }
      }

      // Manual Time Adjustments
      item {
        SettingsCard(title = strings.timeAdjustmentsTitle) {
          Text(
            text = strings.timeAdjustmentsDesc,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Spacer(Modifier.height(8.dp))
          PrayerType.entries.filter { it.isFard }.forEach { prayer ->
            val current = state.prefs.adjustments.offsetFor(prayer)
            Row(
              modifier = Modifier.fillMaxWidth(),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Text(strings.prayerName(prayer), style = MaterialTheme.typography.bodyLarge)
              Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { onAdjustPrayerMinutes(prayer, current - 1) }) {
                  Icon(Icons.Rounded.Remove, contentDescription = null)
                }
                Text(
                  text = "${if (current > 0) "+" else ""}$current${strings.minutesShort}",
                  style = MaterialTheme.typography.labelLarge,
                )
                IconButton(onClick = { onAdjustPrayerMinutes(prayer, current + 1) }) {
                  Icon(Icons.Rounded.Add, contentDescription = null)
                }
              }
            }
          }
          TextButton(onClick = onResetAdjustments) {
            Text(strings.resetAdjustments)
          }
        }
      }

      // About & Privacy Policy
      item {
        Surface(
          shape = MaterialTheme.shapes.medium,
          color = MaterialTheme.colorScheme.surface,
          tonalElevation = 2.dp,
          modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium)
            .clickable(onClick = onOpenAbout)
            .testTag("about_privacy_button"),
        ) {
          Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(Icons.Rounded.Info, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.width(12.dp))
            Text(
              text = strings.aboutAndPrivacy,
              style = MaterialTheme.typography.titleMedium,
              modifier = Modifier.weight(1f),
            )
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null)
          }
        }
      }
    }
  }

  if (showMethodDialog) {
    AlertDialog(
      onDismissRequest = { showMethodDialog = false },
      title = { Text(strings.calculationMethod) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          CalculationMethod.entries.forEach { method ->
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable {
                  onSetCalculationMethod(method)
                  showMethodDialog = false
                }
                .padding(vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              RadioButton(
                selected = state.prefs.calculationMethod == method,
                onClick = {
                  onSetCalculationMethod(method)
                  showMethodDialog = false
                },
              )
              Column {
                Text(
                  text = if (isUrdu) method.nameUr else method.nameEn,
                  style = MaterialTheme.typography.bodyMedium,
                  fontWeight = FontWeight.SemiBold,
                )
                Text(
                  text = if (isUrdu) method.sourceUr else method.sourceEn,
                  style = MaterialTheme.typography.labelSmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { showMethodDialog = false }) {
          Text(strings.close)
        }
      },
    )
  }
}

@Composable
private fun SettingsCard(
  title: String,
  content: @Composable () -> Unit,
) {
  Surface(
    shape = MaterialTheme.shapes.medium,
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = 2.dp,
    modifier = Modifier
      .fillMaxWidth()
      .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium),
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Bold,
      )
      Spacer(Modifier.height(10.dp))
      content()
    }
  }
}
