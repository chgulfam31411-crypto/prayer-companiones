package com.example.ui.screens

import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.AssistChip
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.AppLanguage
import com.example.domain.PrayerCalculator
import com.example.domain.PrayerType
import com.example.i18n.AppStrings
import com.example.ui.PrayerUiState
import com.example.ui.components.PrayerScheduleCard
import com.example.ui.components.formatGregorianDate
import com.example.ui.components.formatHijriDate
import com.example.ui.components.formatTime

private enum class ScheduleViewMode {
  COMBINED,
  AZAN,
  NAMAZ,
}

@Composable
fun PrayerTimesScreen(
  state: PrayerUiState,
  strings: AppStrings,
  onOpenLocationSheet: () -> Unit,
  onOpenSettings: () -> Unit,
  onShiftDay: (Int) -> Unit,
  onResetDay: () -> Unit,
  onTogglePrayerBell: (PrayerType) -> Unit,
  onAdjustPrayerMinutes: (PrayerType, Int) -> Unit,
  onAdjustJamaatMinutes: (PrayerType, Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  val isUrdu = state.prefs.language == AppLanguage.URDU
  val tzId = state.prefs.location.timeZoneId
  val cityName = if (isUrdu) state.prefs.location.nameUr else state.prefs.location.nameEn
  val methodTitle = if (isUrdu) state.prefs.calculationMethod.nameUr else state.prefs.calculationMethod.nameEn
  val asrTitle = if (isUrdu) state.prefs.asrMethod.nameUr else state.prefs.asrMethod.nameEn
  val schedule = state.selectedDayPrayers ?: state.todayPrayers

  var showAdjustControls by remember { mutableStateOf(false) }
  var viewMode by remember { mutableStateOf(ScheduleViewMode.COMBINED) }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = strings.navPrayers,
          style = MaterialTheme.typography.headlineMedium,
        )
        Row {
          IconButton(
            onClick = { showAdjustControls = !showAdjustControls },
            modifier = Modifier.testTag("toggle_adjustments_btn"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Tune,
              contentDescription = strings.timeAdjustmentsTitle,
              tint = if (showAdjustControls) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          AssistChip(
            onClick = onOpenLocationSheet,
            label = { Text(cityName) },
            leadingIcon = {
              Icon(
                Icons.Rounded.LocationOn,
                contentDescription = strings.changeLocation,
                modifier = Modifier.size(16.dp),
              )
            },
            modifier = Modifier.testTag("prayers_location_chip"),
          )
        }
      }
    }

    // Method & Jurisprudence Disclosure Banner
    item {
      Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
        modifier = Modifier
          .fillMaxWidth()
          .clip(MaterialTheme.shapes.medium)
          .clickable(onClick = onOpenSettings),
      ) {
        Column(modifier = Modifier.padding(14.dp)) {
          Text(
            text = "${strings.calculationMethod}: $methodTitle",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
          )
          Spacer(Modifier.height(2.dp))
          Text(
            text = "${strings.asrMethod}: $asrTitle",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
          )
        }
      }
    }

    // Day Switcher
    item {
      Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = Modifier
          .fillMaxWidth()
          .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 6.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          IconButton(
            onClick = { onShiftDay(-1) },
            modifier = Modifier.testTag("prev_day_btn"),
          ) {
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = strings.back)
          }
          Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
              text = formatHijriDate(state.selectedDayHijri, isUrdu),
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.primary,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = formatGregorianDate(state.nowMillis, tzId, state.selectedDayOffset),
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (state.selectedDayOffset != 0) {
              TextButton(onClick = onResetDay, contentPadding = PaddingValues(0.dp)) {
                Text(strings.todayBadge, style = MaterialTheme.typography.labelMedium)
              }
            }
          }
          IconButton(
            onClick = { onShiftDay(1) },
            modifier = Modifier.testTag("next_day_btn"),
          ) {
            Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null)
          }
        }
      }
    }

    // Mode Switcher: Combined / Azan Schedule / Namaz (Jamaat) Schedule
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        listOf(
          ScheduleViewMode.COMBINED to strings.combinedScheduleTab,
          ScheduleViewMode.AZAN to strings.azanScheduleTab,
          ScheduleViewMode.NAMAZ to strings.namazScheduleTab,
        ).forEach { (mode, label) ->
          FilterChip(
            selected = viewMode == mode,
            onClick = { viewMode = mode },
            label = { Text(label, maxLines = 1, overflow = TextOverflow.Ellipsis) },
            modifier = Modifier.weight(1f).testTag("schedule_mode_${mode.name.lowercase()}"),
          )
        }
      }
    }

    // Complete Combined Azan + Namaz Timetable Summary Card
    if (schedule != null && viewMode == ScheduleViewMode.COMBINED) {
      item {
        Surface(
          shape = MaterialTheme.shapes.medium,
          color = MaterialTheme.colorScheme.surface,
          tonalElevation = 2.dp,
          modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium)
            .testTag("combined_azan_namaz_table"),
        ) {
          Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
              text = strings.azanScheduleSummaryTitle,
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
            )
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f))
                .padding(horizontal = 8.dp, vertical = 6.dp),
            ) {
              Text(strings.prayerColHeader, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.85f))
              Text(strings.azanLabel, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.weight(0.9f))
              Text(strings.namazJamaatLabel, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.weight(0.95f))
              Text(strings.endsAtLabel, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold, textAlign = TextAlign.End, modifier = Modifier.weight(0.9f))
            }
            PrayerType.entries.filter { it.isFard }.forEachIndexed { idx, prayer ->
              if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
              val azanStr = formatTime(schedule.timeFor(prayer), tzId)
              val jamaatMillis = schedule.jamaatTimeFor(prayer, state.prefs.jamaatDelays)
              val jamaatStr = jamaatMillis?.let { formatTime(it, tzId) } ?: "—"
              val endMillis = schedule.endTimeFor(prayer, if (state.selectedDayOffset == 0) state.tomorrowPrayers else null)
              val endStr = endMillis?.let { formatTime(it, tzId) } ?: "—"
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = strings.prayerName(prayer),
                  style = MaterialTheme.typography.bodySmall,
                  fontWeight = FontWeight.SemiBold,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.weight(0.85f),
                )
                Text(
                  text = azanStr,
                  style = MaterialTheme.typography.bodySmall,
                  textAlign = TextAlign.End,
                  modifier = Modifier.weight(0.9f),
                )
                Text(
                  text = jamaatStr,
                  style = MaterialTheme.typography.bodySmall,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.primary,
                  textAlign = TextAlign.End,
                  modifier = Modifier.weight(0.95f),
                )
                Text(
                  text = endStr,
                  style = MaterialTheme.typography.bodySmall,
                  fontWeight = FontWeight.SemiBold,
                  color = MaterialTheme.colorScheme.secondary,
                  textAlign = TextAlign.End,
                  modifier = Modifier.weight(0.9f),
                )
              }
            }
          }
        }
      }
    }

    if (schedule != null) {
      val visiblePrayers = if (viewMode == ScheduleViewMode.NAMAZ || viewMode == ScheduleViewMode.AZAN) {
        PrayerType.entries.filter { it.isFard || viewMode == ScheduleViewMode.AZAN }
      } else {
        PrayerType.entries
      }

      items(visiblePrayers, key = { it.key }) { prayer ->
        val isToday = state.selectedDayOffset == 0
        val isNext = isToday && state.nextPrayer?.prayer == prayer
        val enabled = state.prefs.enabledPrayers[prayer] == true
        val offsetMin = state.prefs.adjustments.offsetFor(prayer)
        val jamaatDelayMin = state.prefs.jamaatDelays.delayFor(prayer)
        val azanStr = formatTime(schedule.timeFor(prayer), tzId)
        val jamaatMillis = schedule.jamaatTimeFor(prayer, state.prefs.jamaatDelays)
        val jamaatStr = jamaatMillis?.let { formatTime(it, tzId) }
        val windowInfo = PrayerCalculator.getPrayerWindowInfo(
          prayer = prayer,
          nowMillis = state.nowMillis,
          dayPrayers = schedule,
          tomorrowPrayers = if (isToday) state.tomorrowPrayers else null,
        )
        val endTimeStr = windowInfo?.endMillis?.let { formatTime(it, tzId) }

        PrayerScheduleCard(
          prayer = prayer,
          azanTimeStr = azanStr,
          jamaatTimeStr = if (viewMode == ScheduleViewMode.AZAN) null else jamaatStr,
          windowInfo = windowInfo,
          endTimeStr = endTimeStr,
          isToday = isToday,
          isNext = isNext,
          bellEnabled = enabled,
          isUrdu = isUrdu,
          strings = strings,
          bellTestTag = "prayers_bell_${prayer.key}",
          onToggleBell = { onTogglePrayerBell(prayer) },
          extraBottomContent = if (showAdjustControls) {
            {
              Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                  Text(
                    text = "${strings.azanLabel} (${strings.timeAdjustmentsTitle})",
                    style = MaterialTheme.typography.labelMedium,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                      onClick = { onAdjustPrayerMinutes(prayer, offsetMin - 1) },
                      modifier = Modifier.size(40.dp),
                    ) {
                      Icon(Icons.Rounded.Remove, contentDescription = null)
                    }
                    Text(
                      text = "${if (offsetMin > 0) "+" else ""}$offsetMin${strings.minutesShort}",
                      style = MaterialTheme.typography.labelLarge,
                      modifier = Modifier.padding(horizontal = 6.dp),
                    )
                    IconButton(
                      onClick = { onAdjustPrayerMinutes(prayer, offsetMin + 1) },
                      modifier = Modifier.size(40.dp),
                    ) {
                      Icon(Icons.Rounded.Add, contentDescription = null)
                    }
                  }
                }

                if (prayer.isFard) {
                  Row(
                    modifier = Modifier
                      .fillMaxWidth()
                      .clip(RoundedCornerShape(12.dp))
                      .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                      .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Text(
                      text = strings.jamaatDelayTitle,
                      style = MaterialTheme.typography.labelMedium,
                      modifier = Modifier.weight(1f),
                      maxLines = 1,
                      overflow = TextOverflow.Ellipsis,
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                      IconButton(
                        onClick = { onAdjustJamaatMinutes(prayer, jamaatDelayMin - 5) },
                        modifier = Modifier.size(40.dp),
                      ) {
                        Icon(Icons.Rounded.Remove, contentDescription = null)
                      }
                      Text(
                        text = "+$jamaatDelayMin${strings.minutesShort}",
                        style = MaterialTheme.typography.labelLarge,
                        modifier = Modifier.padding(horizontal = 6.dp),
                      )
                      IconButton(
                        onClick = { onAdjustJamaatMinutes(prayer, jamaatDelayMin + 5) },
                        modifier = Modifier.size(40.dp),
                      ) {
                        Icon(Icons.Rounded.Add, contentDescription = null)
                      }
                    }
                  }
                }
              }
            }
          } else null,
        )
      }
    }
  }
}
