package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.clickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.AppLanguage
import com.example.i18n.AppStrings
import com.example.ui.PrayerUiState
import com.example.ui.components.formatCountdown
import com.example.ui.components.formatShortGregorian
import com.example.ui.components.formatTime
import androidx.compose.ui.draw.clip
import com.example.ui.theme.GoldBright
import com.example.ui.theme.LocalAppThemeMode
import com.example.ui.theme.heroOverlayColors

@Composable
fun RamadanScreen(
  state: PrayerUiState,
  strings: AppStrings,
  onOpenLocationSheet: () -> Unit,
  onToggleRamadanNotifications: (Boolean) -> Unit,
  onOpenRozaDuas: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val isUrdu = state.prefs.language == AppLanguage.URDU
  val tzId = state.prefs.location.timeZoneId
  val cityName = if (isUrdu) state.prefs.location.nameUr else state.prefs.location.nameEn
  val today = state.todayPrayers
  val inRamadanNow = state.todayHijri.month == 9
  val methodSource = if (isUrdu) state.prefs.calculationMethod.sourceUr else state.prefs.calculationMethod.sourceEn

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = strings.ramadanTitle,
          style = MaterialTheme.typography.headlineMedium,
        )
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
        )
      }
    }

    // Ramadan Hero Banner Card
    item {
      Card(
        shape = MaterialTheme.shapes.large,
        elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
        modifier = Modifier.fillMaxWidth().testTag("ramadan_hero_card"),
      ) {
        val themeMode = LocalAppThemeMode.current
        Box(modifier = Modifier.fillMaxWidth()) {
          Image(
            painter = painterResource(id = R.drawable.img_ramadan_lantern_banner),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.matchParentSize(),
          )
          Box(
            modifier = Modifier
              .matchParentSize()
              .background(
                Brush.horizontalGradient(themeMode.heroOverlayColors()),
              ),
          )
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(20.dp),
          ) {
            Surface(
              shape = RoundedCornerShape(50),
              color = GoldBright.copy(alpha = 0.2f),
              modifier = Modifier.border(1.dp, GoldBright.copy(alpha = 0.6f), RoundedCornerShape(50)),
            ) {
              Text(
                text = if (inRamadanNow) {
                  "${strings.ramadanActiveBadge} • ${state.todayHijri.day}"
                } else {
                  "${strings.ramadanUpcomingBadge} • ${state.ramadanYear} ${if (isUrdu) "ھ" else "AH"}"
                },
                style = MaterialTheme.typography.labelMedium,
                color = GoldBright,
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              )
            }
            Spacer(Modifier.height(14.dp))
            Text(
              text = if (state.isTargetingIftar) strings.remainingUntilIftar else strings.remainingUntilSehri,
              style = MaterialTheme.typography.labelLarge,
              color = Color.White.copy(alpha = 0.85f),
            )
            Text(
              text = formatCountdown(state.ramadanCountdownSeconds),
              style = MaterialTheme.typography.displayLarge,
              color = Color.White,
            )
            Spacer(Modifier.height(14.dp))
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color.White.copy(alpha = 0.14f),
                modifier = Modifier.weight(1f),
              ) {
                Column(modifier = Modifier.padding(12.dp)) {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.NightsStay, contentDescription = null, tint = GoldBright, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.sehriEnds, style = MaterialTheme.typography.labelMedium, color = GoldBright)
                  }
                  Spacer(Modifier.height(4.dp))
                  Text(
                    text = today?.let { formatTime(it.sehriEndMillis, tzId) } ?: "--:--",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                  )
                }
              }
              Surface(
                shape = RoundedCornerShape(14.dp),
                color = Color.White.copy(alpha = 0.14f),
                modifier = Modifier.weight(1f),
              ) {
                Column(modifier = Modifier.padding(12.dp)) {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.WbTwilight, contentDescription = null, tint = GoldBright, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.iftarTime, style = MaterialTheme.typography.labelMedium, color = GoldBright)
                  }
                  Spacer(Modifier.height(4.dp))
                  Text(
                    text = today?.let { formatTime(it.iftarMillis, tzId) } ?: "--:--",
                    style = MaterialTheme.typography.titleLarge,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                  )
                }
              }
            }
          }
        }
      }
    }

    // Direct shortcut to Roza Duas (Sehri Niyyat, Iftar Duas, Taraweeh & Shab-e-Qadr)
    item {
      Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
        tonalElevation = 2.dp,
        modifier = Modifier
          .fillMaxWidth()
          .clip(MaterialTheme.shapes.medium)
          .border(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f), MaterialTheme.shapes.medium)
          .clickable(onClick = onOpenRozaDuas)
          .testTag("ramadan_roza_duas_card"),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 14.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.secondary.copy(alpha = 0.2f),
            modifier = Modifier.size(42.dp),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.Rounded.MenuBook,
                contentDescription = strings.readRozaDuasButton,
                tint = MaterialTheme.colorScheme.secondary,
                modifier = Modifier.size(22.dp),
              )
            }
          }
          Spacer(Modifier.width(14.dp))
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = strings.readRozaDuasButton,
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Text(
              text = strings.readRozaDuasSubtitle,
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
            )
          }
        }
      }
    }

    // Source / Accuracy note + Notifications Switch
    item {
      Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp,
        modifier = Modifier
          .fillMaxWidth()
          .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium),
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            text = "${strings.calculationMethod}: $methodSource",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.primary,
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              Icons.Rounded.NotificationsActive,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.secondary,
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
              Text(strings.ramadanNotifications, style = MaterialTheme.typography.titleSmall)
              Text(
                strings.ramadanNotificationsDesc,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Switch(
              checked = state.prefs.ramadanNotificationsEnabled,
              onCheckedChange = onToggleRamadanNotifications,
              modifier = Modifier.testTag("ramadan_notif_switch"),
            )
          }
        }
      }
    }

    // 30-Day Ramadan Timetable Header
    item {
      Text(
        text = "${strings.ramadanScheduleTitle} (${state.ramadanYear})",
        style = MaterialTheme.typography.titleMedium,
        modifier = Modifier.padding(top = 4.dp),
      )
      Spacer(Modifier.height(6.dp))
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(strings.ramadanDayCol, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(0.9f))
          Text(strings.sehriCol, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
          Text(strings.fajrCol, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
          Text(strings.iftarCol, style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
        }
      }
    }

    items(state.ramadanSchedule, key = { it.ramadanDay }) { row ->
      val isTodayRoza = inRamadanNow && state.todayHijri.day == row.ramadanDay
      Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (isTodayRoza) {
          MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f)
        } else {
          MaterialTheme.colorScheme.surface
        },
        modifier = Modifier
          .fillMaxWidth()
          .border(
            width = if (isTodayRoza) 1.5.dp else 1.dp,
            color = if (isTodayRoza) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant,
            shape = RoundedCornerShape(12.dp),
          ),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(0.9f)) {
            Text(
              text = "${row.ramadanDay}",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = formatShortGregorian(row.gregorianYear, row.gregorianMonth, row.gregorianDay),
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Text(
            text = formatTime(row.sehriEndMillis, tzId),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.weight(1f),
          )
          Text(
            text = formatTime(row.fajrMillis, tzId),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.weight(1f),
          )
          Text(
            text = formatTime(row.iftarMillis, tzId),
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.weight(1f),
          )
        }
      }
    }
  }
}
