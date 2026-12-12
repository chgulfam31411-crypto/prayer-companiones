package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.domain.PrayerType
import com.example.domain.PrayerWindowInfo
import com.example.domain.PrayerWindowStatus
import com.example.i18n.AppStrings
import com.example.ui.screens.prayerIcon

fun formatMinutesSummary(totalMinutes: Int, isUrdu: Boolean): String {
  val safe = totalMinutes.coerceAtLeast(1)
  return if (safe < 60) {
    if (isUrdu) "$safe منٹ" else "$safe min"
  } else {
    val hours = safe / 60
    val rem = safe % 60
    if (isUrdu) {
      if (rem == 0) "$safe منٹ ($hours گھنٹے)" else "$safe منٹ ($hours گھنٹے $rem منٹ)"
    } else {
      if (rem == 0) "$safe min (${hours}h)" else "$safe min (${hours}h ${rem}m)"
    }
  }
}

@Composable
fun PrayerScheduleCard(
  prayer: PrayerType,
  azanTimeStr: String,
  jamaatTimeStr: String?,
  windowInfo: PrayerWindowInfo?,
  endTimeStr: String?,
  isToday: Boolean,
  isNext: Boolean,
  bellEnabled: Boolean,
  isUrdu: Boolean,
  strings: AppStrings,
  bellTestTag: String,
  onToggleBell: () -> Unit,
  modifier: Modifier = Modifier,
  extraBottomContent: (@Composable () -> Unit)? = null,
) {
  val isActiveNow = isToday && windowInfo?.status == PrayerWindowStatus.ACTIVE
  val isUrgentEnding = isActiveNow && (windowInfo?.minutesRemainingToPray ?: 999) <= 20

  val cardBg = when {
    isActiveNow -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.88f)
    isNext -> MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f)
    else -> MaterialTheme.colorScheme.surface
  }
  val borderColor = when {
    isActiveNow -> MaterialTheme.colorScheme.primary
    isNext -> MaterialTheme.colorScheme.secondary
    else -> MaterialTheme.colorScheme.outlineVariant
  }

  Surface(
    shape = MaterialTheme.shapes.medium,
    color = cardBg,
    tonalElevation = if (isActiveNow || isNext) 4.dp else 1.dp,
    modifier = modifier
      .fillMaxWidth()
      .border(
        width = if (isActiveNow || isNext) 1.5.dp else 1.dp,
        color = borderColor,
        shape = MaterialTheme.shapes.medium,
      ),
  ) {
    if (!prayer.isFard) {
      // Sunrise / Tulu-e-Aftab compact informational card
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Icon(
          imageVector = prayerIcon(prayer),
          contentDescription = null,
          tint = MaterialTheme.colorScheme.secondary,
          modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = strings.prayerName(prayer),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
          )
          Text(
            text = strings.sunriseEndsFajrNote,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
        Text(
          text = azanTimeStr,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
          color = MaterialTheme.colorScheme.secondary,
        )
      }
      return@Surface
    }

    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 12.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      // Top section: Left vertical stack (Prayer Name -> Azan -> Namaz with Jamaat), Right Reminder button
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
          // 1. Top: Prayer Name + optional Active badge
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = prayerIcon(prayer),
              contentDescription = null,
              tint = if (isActiveNow || isNext) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(20.dp),
            )
            Text(
              text = strings.prayerName(prayer),
              style = MaterialTheme.typography.titleMedium,
              fontWeight = FontWeight.Bold,
              color = if (isActiveNow) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            if (isActiveNow) {
              Surface(
                shape = RoundedCornerShape(50),
                color = MaterialTheme.colorScheme.primary,
              ) {
                Text(
                  text = strings.activeNowBadge,
                  style = MaterialTheme.typography.labelSmall,
                  fontWeight = FontWeight.Bold,
                  color = MaterialTheme.colorScheme.onPrimary,
                  modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                )
              }
            }
          }

          // 2. Below Prayer Name: Azan time (Line 1)
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(start = 28.dp),
          ) {
            Text(
              text = "${strings.azanLabel}: ",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text = azanTimeStr,
              style = MaterialTheme.typography.bodyLarge,
              fontWeight = FontWeight.SemiBold,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }

          // 3. Below Azan: Namaz with Jamaat time (Line 2)
          if (jamaatTimeStr != null) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.padding(start = 28.dp),
            ) {
              Text(
                text = "${strings.namazWithJamaatLabel}: ",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = jamaatTimeStr,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary,
              )
            }
          }

          // 4. Below Namaz: Namaz End Time (Line 3)
          if (endTimeStr != null) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.padding(start = 28.dp),
            ) {
              Text(
                text = "${strings.namazEndTimeLabel}: ",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
              Text(
                text = endTimeStr,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.secondary,
              )
            }
          }
        }

        Spacer(Modifier.width(10.dp))

        // Opposite them: Reminder toggle pill (>= 48dp touch target)
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = if (bellEnabled) {
            MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
          } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
          },
          modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .border(
              1.dp,
              if (bellEnabled) MaterialTheme.colorScheme.primary.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outlineVariant,
              RoundedCornerShape(14.dp),
            )
            .clickable(onClick = onToggleBell)
            .testTag(bellTestTag),
        ) {
          Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
          ) {
            Icon(
              imageVector = if (bellEnabled) Icons.Rounded.NotificationsActive else Icons.Outlined.NotificationsOff,
              contentDescription = "${strings.prayerName(prayer)} ${strings.reminderLabel}",
              tint = if (bellEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.height(2.dp))
            Text(
              text = strings.reminderLabel,
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.SemiBold,
              color = if (bellEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
              text = if (bellEnabled) strings.reminderOnLabel else strings.reminderOffLabel,
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.Bold,
              color = if (bellEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }

      // Bottom section: Remaining minutes to pray individually (without Jamaat) before prayer time expires
      if (windowInfo != null && endTimeStr != null) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f))
        val stripBg = when {
          isUrgentEnding -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.72f)
          isActiveNow -> MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
          else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.50f)
        }
        val stripTint = when {
          isUrgentEnding -> MaterialTheme.colorScheme.onErrorContainer
          isActiveNow -> MaterialTheme.colorScheme.primary
          else -> MaterialTheme.colorScheme.onSurfaceVariant
        }

        val totalStr = formatMinutesSummary(windowInfo.totalWindowMinutes, isUrdu)
        val statusMessage = when {
          !isToday -> if (isUrdu) {
            "بغیر جماعت پڑھنے کا کل وقت: $totalStr (${strings.endsAtLabel}: $endTimeStr)"
          } else {
            "Solo prayer window: $totalStr (${strings.endsAtLabel}: $endTimeStr)"
          }
          windowInfo.status == PrayerWindowStatus.ACTIVE -> {
            val remStr = formatMinutesSummary(windowInfo.minutesRemainingToPray, isUrdu)
            if (isUrdu) {
              "باقی وقت: $remStr — آپ $remStr کے اندر بغیر جماعت نماز پڑھ سکتے ہیں (${strings.endsAtLabel}: $endTimeStr)"
            } else {
              "$remStr left — Pray without Jamaat within $remStr (${strings.endsAtLabel}: $endTimeStr)"
            }
          }
          windowInfo.status == PrayerWindowStatus.UPCOMING -> {
            val startStr = formatMinutesSummary(windowInfo.minutesUntilStart, isUrdu)
            if (isUrdu) {
              "شروع ہونے میں $startStr • بغیر جماعت $totalStr کے اندر پڑھ سکتے ہیں (${strings.endsAtLabel}: $endTimeStr)"
            } else {
              "Starts in $startStr • Pray without Jamaat within $totalStr (${strings.endsAtLabel}: $endTimeStr)"
            }
          }
          else -> if (isUrdu) {
            "آج کا وقت گزر چکا (بغیر جماعت کا وقت $totalStr تھا • ${strings.endsAtLabel}: $endTimeStr)"
          } else {
            "Time ended for today (Solo window was $totalStr • ${strings.endsAtLabel}: $endTimeStr)"
          }
        }

        Row(
          modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(stripBg)
            .padding(horizontal = 10.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Icon(
            imageVector = Icons.Rounded.Timer,
            contentDescription = null,
            tint = stripTint,
            modifier = Modifier.size(16.dp),
          )
          Spacer(Modifier.width(8.dp))
          Text(
            text = statusMessage,
            style = MaterialTheme.typography.bodySmall,
            fontWeight = if (isActiveNow) FontWeight.Bold else FontWeight.Medium,
            color = stripTint,
          )
        }
      }

      if (extraBottomContent != null) {
        extraBottomContent()
      }
    }
  }
}
