package com.example.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Translate
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.AppLanguage
import com.example.domain.PrayerCalculator
import com.example.domain.PrayerType
import com.example.i18n.AppStrings
import com.example.ui.PrayerUiState
import com.example.ui.components.PrayerScheduleCard
import com.example.ui.components.formatCountdown
import com.example.ui.components.formatGregorianDate
import com.example.ui.components.formatHijriDate
import com.example.ui.components.formatTime
import com.example.ui.theme.GoldBright
import com.example.ui.theme.LocalAppThemeMode
import com.example.ui.theme.heroOverlayColors

@Composable
fun HomeScreen(
  state: PrayerUiState,
  strings: AppStrings,
  onOpenLocationSheet: () -> Unit,
  onToggleLanguage: () -> Unit,
  onOpenSettings: () -> Unit,
  onNavigateTab: (String) -> Unit,
  onTogglePrayerBell: (PrayerType) -> Unit,
  onEnableLiveLocation: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val isUrdu = state.prefs.language == AppLanguage.URDU
  val tzId = state.prefs.location.timeZoneId
  val cityName = if (isUrdu) state.prefs.location.nameUr else state.prefs.location.nameEn
  val gregorianDate = formatGregorianDate(state.nowMillis, tzId)
  val hijriDate = formatHijriDate(state.todayHijri, isUrdu)

  BoxWithConstraints(modifier = modifier.fillMaxSize()) {
    val isWide = maxWidth >= 680.dp

    LazyColumn(
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      item {
        HomeTopHeader(
          strings = strings,
          cityName = cityName,
          isLiveActive = state.isLiveTrackingActive,
          isUrdu = isUrdu,
          onOpenLocationSheet = onOpenLocationSheet,
          onToggleLanguage = onToggleLanguage,
          onOpenSettings = onOpenSettings,
        )
      }

      item {
        LiveLocationStatusBar(
          state = state,
          cityName = cityName,
          strings = strings,
          onEnableLiveLocation = onEnableLiveLocation,
          onOpenLocationSheet = onOpenLocationSheet,
        )
      }

      if (isWide) {
        item {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.Top,
          ) {
            Column(
              modifier = Modifier.weight(1f),
              verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
              NextPrayerHeroCard(
                state = state,
                strings = strings,
                gregorianDate = gregorianDate,
                hijriDate = hijriDate,
                cityName = cityName,
                tzId = tzId,
              )
              QuickAccessGrid(
                strings = strings,
                onNavigateTab = onNavigateTab,
              )
            }
            Column(
              modifier = Modifier.weight(1f),
              verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              TodayScheduleSection(
                state = state,
                strings = strings,
                tzId = tzId,
                onTogglePrayerBell = onTogglePrayerBell,
                onSeeAll = { onNavigateTab("prayers") },
              )
            }
          }
        }
      } else {
        item {
          NextPrayerHeroCard(
            state = state,
            strings = strings,
            gregorianDate = gregorianDate,
            hijriDate = hijriDate,
            cityName = cityName,
            tzId = tzId,
          )
        }
        item {
          QuickAccessGrid(
            strings = strings,
            onNavigateTab = onNavigateTab,
          )
        }
        item {
          TodayScheduleSection(
            state = state,
            strings = strings,
            tzId = tzId,
            onTogglePrayerBell = onTogglePrayerBell,
            onSeeAll = { onNavigateTab("prayers") },
          )
        }
      }
      item { Spacer(Modifier.height(8.dp)) }
    }
  }
}

@Composable
private fun HomeTopHeader(
  strings: AppStrings,
  cityName: String,
  isLiveActive: Boolean,
  isUrdu: Boolean,
  onOpenLocationSheet: () -> Unit,
  onToggleLanguage: () -> Unit,
  onOpenSettings: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      modifier = Modifier.weight(1f),
    ) {
      Surface(
        shape = CircleShape,
        color = Color(0xFF0D2D53),
        border = androidx.compose.foundation.BorderStroke(1.5.dp, GoldBright.copy(alpha = 0.75f)),
        modifier = Modifier.size(44.dp),
      ) {
        Image(
          painter = painterResource(id = R.drawable.img_launcher_emblem),
          contentDescription = strings.appTitle,
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize().clip(CircleShape),
        )
      }
      Spacer(Modifier.width(10.dp))
      Column {
        Text(
          text = strings.appTitle,
          style = MaterialTheme.typography.titleLarge,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Surface(
          shape = RoundedCornerShape(50),
          color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
          modifier = Modifier
            .padding(top = 2.dp)
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onOpenLocationSheet)
            .testTag("home_location_chip"),
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          ) {
            Icon(
              imageVector = if (isLiveActive) Icons.Rounded.MyLocation else Icons.Rounded.LocationOn,
              contentDescription = strings.changeLocation,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(14.dp),
            )
            Spacer(Modifier.width(4.dp))
            Text(
              text = cityName,
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            if (isLiveActive) {
              Spacer(Modifier.width(6.dp))
              Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.primary,
              ) {
                Text(
                  text = strings.liveLocationBadge,
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onPrimary,
                  modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                )
              }
            }
            Icon(
              imageVector = Icons.Rounded.KeyboardArrowDown,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(16.dp),
            )
          }
        }
      }
    }

    Row(verticalAlignment = Alignment.CenterVertically) {
      Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        modifier = Modifier
          .clip(RoundedCornerShape(14.dp))
          .clickable(onClick = onToggleLanguage)
          .testTag("quick_language_toggle"),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.Translate,
            contentDescription = strings.languageLabel,
            tint = MaterialTheme.colorScheme.onSecondaryContainer,
            modifier = Modifier.size(16.dp),
          )
          Spacer(Modifier.width(4.dp))
          Text(
            text = if (isUrdu) "EN" else "اردو",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSecondaryContainer,
          )
        }
      }
      Spacer(Modifier.width(4.dp))
      IconButton(
        onClick = onOpenSettings,
        modifier = Modifier.testTag("home_settings_button"),
      ) {
        Icon(
          imageVector = Icons.Rounded.Settings,
          contentDescription = strings.settings,
          tint = MaterialTheme.colorScheme.onBackground,
        )
      }
    }
  }
}

@Composable
private fun LiveLocationStatusBar(
  state: PrayerUiState,
  cityName: String,
  strings: AppStrings,
  onEnableLiveLocation: () -> Unit,
  onOpenLocationSheet: () -> Unit,
) {
  val latStr = String.format(java.util.Locale.ENGLISH, "%.4f", state.prefs.location.latitude)
  val lonStr = String.format(java.util.Locale.ENGLISH, "%.4f", state.prefs.location.longitude)

  val (bgColor, borderColor, messageText, actionLabel, onClickAction) = when {
    state.isLiveTrackingActive -> listOf(
      MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
      MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
      "${strings.liveLocationBadge}: $cityName ($latStr°, $lonStr°)",
      null,
      onOpenLocationSheet,
    )
    state.prefs.liveLocationEnabled && !state.hasLocationPermission -> listOf(
      MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
      MaterialTheme.colorScheme.secondary.copy(alpha = 0.65f),
      strings.liveLocationPermissionNeeded,
      strings.grantPermission,
      onEnableLiveLocation,
    )
    state.prefs.liveLocationEnabled && !state.isDeviceLocationEnabled -> listOf(
      MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f),
      MaterialTheme.colorScheme.error.copy(alpha = 0.65f),
      strings.liveLocationGpsOff,
      strings.openLocationSettingsBtn,
      onEnableLiveLocation,
    )
    else -> listOf(
      MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
      MaterialTheme.colorScheme.outlineVariant,
      "${strings.manualCityLabel}: $cityName ($latStr°, $lonStr°)",
      strings.enableLiveLocationBtn,
      onEnableLiveLocation,
    )
  }

  @Suppress("UNCHECKED_CAST")
  val bg = bgColor as Color
  val border = borderColor as Color
  val msg = messageText as String
  val action = actionLabel as String?
  val click = onClickAction as () -> Unit

  Surface(
    shape = RoundedCornerShape(14.dp),
    color = bg,
    modifier = Modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(14.dp))
      .border(1.dp, border, RoundedCornerShape(14.dp))
      .clickable(onClick = click)
      .testTag("live_location_banner"),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 9.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Icon(
        imageVector = Icons.Rounded.MyLocation,
        contentDescription = strings.liveLocationTitle,
        tint = if (state.isLiveTrackingActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(18.dp),
      )
      Spacer(Modifier.width(8.dp))
      Text(
        text = msg,
        style = MaterialTheme.typography.bodySmall,
        fontWeight = if (state.isLiveTrackingActive) FontWeight.SemiBold else FontWeight.Medium,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.weight(1f),
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
      if (action != null) {
        Spacer(Modifier.width(8.dp))
        Surface(
          shape = RoundedCornerShape(50),
          color = MaterialTheme.colorScheme.primary,
        ) {
          Text(
            text = action,
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimary,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun NextPrayerHeroCard(
  state: PrayerUiState,
  strings: AppStrings,
  gregorianDate: String,
  hijriDate: String,
  cityName: String,
  tzId: String,
) {
  val next = state.nextPrayer
  val prayerName = next?.let { strings.prayerName(it.prayer) } ?: "--"
  val triggerTime = next?.let { formatTime(it.triggerTimeMillis, tzId) } ?: "--:--"
  val countdownText = next?.let { formatCountdown(it.remainingSeconds) } ?: "00:00:00"
  val progress = next?.progressFraction ?: 0f

  Card(
    shape = MaterialTheme.shapes.large,
    elevation = CardDefaults.cardElevation(defaultElevation = 6.dp),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("next_prayer_hero_card"),
  ) {
    val themeMode = LocalAppThemeMode.current
    Box(modifier = Modifier.fillMaxWidth()) {
      Image(
        painter = painterResource(id = R.drawable.img_hero_mosque_banner),
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier.matchParentSize(),
      )
      Box(
        modifier = Modifier
          .matchParentSize()
          .background(
            Brush.horizontalGradient(
              colors = themeMode.heroOverlayColors(),
            ),
          ),
      )

      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(20.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.Top,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = hijriDate,
              style = MaterialTheme.typography.titleMedium,
              color = GoldBright,
              fontWeight = FontWeight.SemiBold,
            )
            Text(
              text = gregorianDate,
              style = MaterialTheme.typography.bodySmall,
              color = Color.White.copy(alpha = 0.84f),
            )
          }
          Surface(
            shape = RoundedCornerShape(50),
            color = Color.White.copy(alpha = 0.14f),
            modifier = Modifier.border(
              1.dp,
              GoldBright.copy(alpha = 0.45f),
              RoundedCornerShape(50),
            ),
          ) {
            Text(
              text = cityName,
              style = MaterialTheme.typography.labelMedium,
              color = Color.White,
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
            )
          }
        }

        Spacer(Modifier.height(18.dp))

        Text(
          text = strings.nextPrayer,
          style = MaterialTheme.typography.labelLarge,
          color = GoldBright.copy(alpha = 0.95f),
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.Bottom,
        ) {
          val nextJamaatMillis = next?.let { state.todayPrayers?.jamaatTimeFor(it.prayer, state.prefs.jamaatDelays) }
          val jamaatTimeStr = nextJamaatMillis?.let { formatTime(it, tzId) }
          Column {
            Text(
              text = prayerName,
              style = MaterialTheme.typography.displayLarge,
              color = Color.White,
            )
            Text(
              text = if (jamaatTimeStr != null) {
                "${strings.azanLabel} $triggerTime • ${strings.namazJamaatLabel} $jamaatTimeStr"
              } else {
                triggerTime
              },
              style = MaterialTheme.typography.titleMedium,
              color = Color.White.copy(alpha = 0.92f),
            )
          }
          Column(horizontalAlignment = Alignment.End) {
            Text(
              text = strings.remainingTime,
              style = MaterialTheme.typography.labelSmall,
              color = Color.White.copy(alpha = 0.78f),
            )
            Text(
              text = countdownText,
              style = MaterialTheme.typography.headlineMedium,
              color = Color.White,
              fontWeight = FontWeight.Bold,
            )
          }
        }

        Spacer(Modifier.height(14.dp))

        LinearProgressIndicator(
          progress = { progress },
          modifier = Modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(RoundedCornerShape(50)),
          color = GoldBright,
          trackColor = Color.White.copy(alpha = 0.2f),
          strokeCap = StrokeCap.Round,
        )
      }
    }
  }
}

@Composable
private fun QuickAccessGrid(
  strings: AppStrings,
  onNavigateTab: (String) -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    Text(
      text = strings.quickAccess,
      style = MaterialTheme.typography.titleMedium,
      color = MaterialTheme.colorScheme.onBackground,
    )
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      QuickTile(
        title = strings.navTasbeeh,
        icon = Icons.Rounded.TouchApp,
        accent = MaterialTheme.colorScheme.primary,
        testTag = "quick_tasbeeh_card",
        modifier = Modifier.weight(1f),
        onClick = { onNavigateTab("tasbeeh") },
      )
      QuickTile(
        title = strings.navQibla,
        icon = Icons.Rounded.Explore,
        accent = MaterialTheme.colorScheme.tertiary,
        testTag = "quick_qibla_card",
        modifier = Modifier.weight(1f),
        onClick = { onNavigateTab("qibla") },
      )
    }
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      QuickTile(
        title = strings.navRamadan,
        icon = Icons.Rounded.NightsStay,
        accent = MaterialTheme.colorScheme.secondary,
        testTag = "quick_ramadan_card",
        modifier = Modifier.weight(1f),
        onClick = { onNavigateTab("ramadan") },
      )
      QuickTile(
        title = strings.navCalendar,
        icon = Icons.Rounded.CalendarMonth,
        accent = MaterialTheme.colorScheme.primary,
        testTag = "quick_calendar_card",
        modifier = Modifier.weight(1f),
        onClick = { onNavigateTab("calendar") },
      )
    }
    Surface(
      shape = MaterialTheme.shapes.medium,
      color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
      tonalElevation = 2.dp,
      modifier = Modifier
        .fillMaxWidth()
        .clip(MaterialTheme.shapes.medium)
        .border(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f), MaterialTheme.shapes.medium)
        .clickable { onNavigateTab("duas_kalimas") }
        .testTag("quick_duas_card"),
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
          modifier = Modifier.size(44.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Rounded.MenuBook,
              contentDescription = strings.navDuasKalimas,
              tint = MaterialTheme.colorScheme.secondary,
              modifier = Modifier.size(24.dp),
            )
          }
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = strings.duasKalimasTitle,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
          )
          Text(
            text = strings.duasKalimasSubtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }
  }
}

@Composable
private fun QuickTile(
  title: String,
  icon: ImageVector,
  accent: Color,
  testTag: String,
  modifier: Modifier = Modifier,
  onClick: () -> Unit,
) {
  Surface(
    shape = MaterialTheme.shapes.medium,
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = 2.dp,
    shadowElevation = 2.dp,
    modifier = modifier
      .clip(MaterialTheme.shapes.medium)
      .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium)
      .clickable(onClick = onClick)
      .testTag(testTag),
  ) {
    Column(
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
      modifier = Modifier.padding(vertical = 14.dp, horizontal = 8.dp),
    ) {
      Surface(
        shape = CircleShape,
        color = accent.copy(alpha = 0.14f),
        modifier = Modifier.size(40.dp),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Icon(
            imageVector = icon,
            contentDescription = title,
            tint = accent,
            modifier = Modifier.size(22.dp),
          )
        }
      }
      Spacer(Modifier.height(8.dp))
      Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun TodayScheduleSection(
  state: PrayerUiState,
  strings: AppStrings,
  tzId: String,
  onTogglePrayerBell: (PrayerType) -> Unit,
  onSeeAll: () -> Unit,
) {
  val today = state.todayPrayers ?: return
  val nextType = state.nextPrayer?.prayer
  val isUrdu = state.prefs.language == AppLanguage.URDU

  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = strings.todaySchedule,
        style = MaterialTheme.typography.titleMedium,
      )
      Text(
        text = if (isUrdu) state.prefs.calculationMethod.nameUr else state.prefs.calculationMethod.nameEn,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.primary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
        modifier = Modifier
          .widthIn(max = 180.dp)
          .clip(RoundedCornerShape(8.dp))
          .clickable(onClick = onSeeAll)
          .padding(4.dp),
      )
    }

    PrayerType.entries.forEach { prayer ->
      val isNext = prayer == nextType
      val bellEnabled = state.prefs.enabledPrayers[prayer] == true
      val azanTimeStr = formatTime(today.timeFor(prayer), tzId)
      val jamaatMillis = today.jamaatTimeFor(prayer, state.prefs.jamaatDelays)
      val jamaatStr = jamaatMillis?.let { formatTime(it, tzId) }
      val windowInfo = PrayerCalculator.getPrayerWindowInfo(
        prayer = prayer,
        nowMillis = state.nowMillis,
        dayPrayers = today,
        tomorrowPrayers = state.tomorrowPrayers,
      )
      val endTimeStr = windowInfo?.endMillis?.let { formatTime(it, tzId) }

      PrayerScheduleCard(
        prayer = prayer,
        azanTimeStr = azanTimeStr,
        jamaatTimeStr = jamaatStr,
        windowInfo = windowInfo,
        endTimeStr = endTimeStr,
        isToday = true,
        isNext = isNext,
        bellEnabled = bellEnabled,
        isUrdu = isUrdu,
        strings = strings,
        bellTestTag = "home_bell_${prayer.key}",
        onToggleBell = { onTogglePrayerBell(prayer) },
      )
    }
  }
}

fun prayerIcon(prayer: PrayerType): ImageVector = when (prayer) {
  PrayerType.FAJR -> Icons.Rounded.WbTwilight
  PrayerType.SUNRISE -> Icons.Rounded.WbSunny
  PrayerType.DHUHR -> Icons.Rounded.WbSunny
  PrayerType.ASR -> Icons.Rounded.Schedule
  PrayerType.MAGHRIB -> Icons.Rounded.WbTwilight
  PrayerType.ISHA -> Icons.Rounded.NightsStay
}
