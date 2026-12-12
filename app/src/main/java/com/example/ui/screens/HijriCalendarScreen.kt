package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.domain.AppLanguage
import com.example.domain.HijriCalendarEngine
import com.example.domain.HijriDate
import com.example.i18n.AppStrings
import com.example.ui.PrayerUiState
import com.example.ui.components.formatGregorianDate
import com.example.ui.components.formatHijriDate
import com.example.ui.components.formatShortGregorian
import java.util.Calendar

@Composable
fun HijriCalendarScreen(
  state: PrayerUiState,
  strings: AppStrings,
  onAdjustHijriDays: (Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  val isUrdu = state.prefs.language == AppLanguage.URDU
  val todayHijri = state.todayHijri
  var viewYear by remember(todayHijri.year) { mutableIntStateOf(todayHijri.year) }
  var viewMonth by remember(todayHijri.month) { mutableIntStateOf(todayHijri.month) }

  val daysInMonth = HijriCalendarEngine.daysInHijriMonth(viewYear, viewMonth)
  val firstDayGreg = HijriCalendarEngine.hijriToGregorian(
    HijriDate(viewYear, viewMonth, 1),
    state.prefs.hijriAdjustmentDays,
  )
  val firstDayOfWeekIndex = remember(firstDayGreg) {
    Calendar.getInstance().apply {
      set(Calendar.YEAR, firstDayGreg.first)
      set(Calendar.MONTH, firstDayGreg.second - 1)
      set(Calendar.DAY_OF_MONTH, firstDayGreg.third)
    }.get(Calendar.DAY_OF_WEEK) - 1 // 0 = Sun..6 = Sat
  }

  val monthTitle = "${HijriCalendarEngine.monthName(viewMonth, isUrdu)} $viewYear ${if (isUrdu) "ھ" else "AH"}"
  val weekdays = if (isUrdu) {
    listOf("اتو", "پیر", "منگ", "بدھ", "جمع", "جمعہ", "ہفتہ")
  } else {
    listOf("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat")
  }

  val monthEvents = remember(viewMonth) {
    HijriCalendarEngine.eventsForMonth(viewMonth)
  }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      Text(
        text = strings.calendarTitle,
        style = MaterialTheme.typography.headlineMedium,
      )
    }

    // Current Date Dual Banner
    item {
      Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(16.dp)) {
          Text(
            text = strings.todayBadge,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
          )
          Text(
            text = formatHijriDate(todayHijri, isUrdu),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = formatGregorianDate(state.nowMillis, state.prefs.location.timeZoneId),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
          )
        }
      }
    }

    // Moon-sighting Adjustment Stepper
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
            .padding(horizontal = 14.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(strings.moonSightingAdjust, style = MaterialTheme.typography.titleSmall)
            Text(
              text = "${if (state.prefs.hijriAdjustmentDays > 0) "+" else ""}${state.prefs.hijriAdjustmentDays} ${strings.daysOffset}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.primary,
            )
          }
          Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
              onClick = { onAdjustHijriDays(state.prefs.hijriAdjustmentDays - 1) },
              enabled = state.prefs.hijriAdjustmentDays > -2,
              modifier = Modifier.testTag("hijri_minus_btn"),
            ) {
              Icon(Icons.Rounded.Remove, contentDescription = null)
            }
            IconButton(
              onClick = { onAdjustHijriDays(state.prefs.hijriAdjustmentDays + 1) },
              enabled = state.prefs.hijriAdjustmentDays < 2,
              modifier = Modifier.testTag("hijri_plus_btn"),
            ) {
              Icon(Icons.Rounded.Add, contentDescription = null)
            }
          }
        }
      }
    }

    // Monthly Calendar Grid Card
    item {
      Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = Modifier
          .fillMaxWidth()
          .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
      ) {
        Column(modifier = Modifier.padding(14.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            IconButton(
              onClick = {
                if (viewMonth == 1) {
                  viewMonth = 12
                  viewYear -= 1
                } else {
                  viewMonth -= 1
                }
              },
              modifier = Modifier.testTag("hijri_prev_month_btn"),
            ) {
              Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = null)
            }
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
              Text(
                text = monthTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
              )
              if (viewYear != todayHijri.year || viewMonth != todayHijri.month) {
                TextButton(
                  onClick = {
                    viewYear = todayHijri.year
                    viewMonth = todayHijri.month
                  },
                  contentPadding = PaddingValues(0.dp),
                ) {
                  Text(strings.todayBadge, style = MaterialTheme.typography.labelMedium)
                }
              }
            }
            IconButton(
              onClick = {
                if (viewMonth == 12) {
                  viewMonth = 1
                  viewYear += 1
                } else {
                  viewMonth += 1
                }
              },
              modifier = Modifier.testTag("hijri_next_month_btn"),
            ) {
              Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = null)
            }
          }

          Spacer(Modifier.height(8.dp))

          // Weekday Headers
          Row(modifier = Modifier.fillMaxWidth()) {
            weekdays.forEach { wd ->
              Text(
                text = wd,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.weight(1f),
              )
            }
          }

          Spacer(Modifier.height(8.dp))

          val totalCells = firstDayOfWeekIndex + daysInMonth
          val rowCount = (totalCells + 6) / 7
          Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for (r in 0 until rowCount) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                for (c in 0 until 7) {
                  val cellIndex = r * 7 + c
                  val dayNum = cellIndex - firstDayOfWeekIndex + 1
                  if (dayNum in 1..daysInMonth) {
                    val cellHijri = HijriDate(viewYear, viewMonth, dayNum)
                    val isToday = cellHijri == todayHijri
                    val hasEvent = HijriCalendarEngine.eventForDate(cellHijri) != null
                    Box(
                      contentAlignment = Alignment.Center,
                      modifier = Modifier
                        .weight(1f)
                        .aspectRatio(1f)
                        .clip(CircleShape)
                        .background(
                          if (isToday) MaterialTheme.colorScheme.primary else Color.Transparent,
                        )
                        .then(
                          if (hasEvent && !isToday) {
                            Modifier.border(1.dp, MaterialTheme.colorScheme.secondary, CircleShape)
                          } else {
                            Modifier
                          },
                        ),
                    ) {
                      Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                          text = dayNum.toString(),
                          style = MaterialTheme.typography.bodyMedium,
                          fontWeight = if (isToday || hasEvent) FontWeight.Bold else FontWeight.Normal,
                          color = if (isToday) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                        )
                        if (hasEvent) {
                          Box(
                            modifier = Modifier
                              .size(5.dp)
                              .background(
                                if (isToday) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.secondary,
                                CircleShape,
                              ),
                          )
                        }
                      }
                    }
                  } else {
                    Spacer(Modifier.weight(1f).aspectRatio(1f))
                  }
                }
              }
            }
          }
        }
      }
    }

    // Important Islamic Dates
    item {
      Text(
        text = strings.importantIslamicDates,
        style = MaterialTheme.typography.titleMedium,
      )
    }

    val eventsToDisplay = monthEvents.ifEmpty { HijriCalendarEngine.importantEvents }
    items(eventsToDisplay, key = { "${it.hijriMonth}_${it.hijriDay}" }) { event ->
      val greg = HijriCalendarEngine.hijriToGregorian(
        HijriDate(viewYear, event.hijriMonth, event.hijriDay),
        state.prefs.hijriAdjustmentDays,
      )
      Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 1.dp,
        modifier = Modifier
          .fillMaxWidth()
          .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium),
      ) {
        Row(
          modifier = Modifier.padding(14.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Surface(
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.secondaryContainer,
            modifier = Modifier.size(44.dp),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                Icons.Rounded.Event,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
              )
            }
          }
          Spacer(Modifier.width(12.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = if (isUrdu) event.titleUr else event.titleEn,
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "${event.hijriDay} ${HijriCalendarEngine.monthName(event.hijriMonth, isUrdu)} • ${formatShortGregorian(greg.first, greg.second, greg.third)}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }
  }
}
