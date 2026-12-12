package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.RotateLeft
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.CompassCalibration
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.AppLanguage
import com.example.domain.QiblaCalculator
import com.example.i18n.AppStrings
import com.example.sensors.CompassAccuracy
import com.example.ui.PrayerUiState
import java.util.Locale
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

@Composable
fun QiblaScreen(
  state: PrayerUiState,
  strings: AppStrings,
  onOpenLocationSheet: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val isUrdu = state.prefs.language == AppLanguage.URDU
  val cityName = if (isUrdu) state.prefs.location.nameUr else state.prefs.location.nameEn
  val qiblaBearing = state.qiblaBearingDeg.toFloat()
  val azimuth = if (state.compass.isSensorAvailable) state.compass.azimuthDegrees else 0f
  val haptic = LocalHapticFeedback.current

  val rawDiff = ((qiblaBearing - azimuth + 540f) % 360f) - 180f
  val isAligned = state.compass.isSensorAvailable && abs(rawDiff) <= 5f
  val isFlat = !state.compass.isSensorAvailable ||
    (abs(state.compass.pitchDegrees) <= 15f && abs(state.compass.rollDegrees) <= 15f)

  // Haptic pulse once when the user locks onto Qibla
  var wasAligned by remember { mutableStateOf(false) }
  LaunchedEffect(isAligned) {
    if (isAligned && !wasAligned) {
      haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    }
    wasAligned = isAligned
  }

  val animatedDialRotation by animateFloatAsState(
    targetValue = -azimuth,
    animationSpec = spring(stiffness = Spring.StiffnessMediumLow, dampingRatio = 0.85f),
    label = "dialRotation",
  )

  val pillBgColor by animateColorAsState(
    targetValue = if (isAligned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.78f),
    label = "pillBg",
  )

  val cardinal = QiblaCalculator.cardinalDirection(state.qiblaBearingDeg, isUrdu)
  val bearingText = String.format(Locale.ENGLISH, "%.1f%s %s", state.qiblaBearingDeg, strings.degreesUnit, cardinal)
  val headingText = if (state.compass.isSensorAvailable) {
    val headingCard = QiblaCalculator.cardinalDirection(azimuth.toDouble(), isUrdu)
    "${azimuth.roundToInt()}${strings.degreesUnit} $headingCard"
  } else {
    "--"
  }
  val distanceText = String.format(Locale.ENGLISH, "%,.0f %s", state.distanceToKaabaKm, strings.kmUnit)
  val coordsText = String.format(
    Locale.ENGLISH,
    "%.2f%s, %.2f%s",
    state.prefs.location.latitude,
    strings.degreesUnit,
    state.prefs.location.longitude,
    strings.degreesUnit,
  )

  val textMeasurer = rememberTextMeasurer()

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = strings.qiblaTitle,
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
          modifier = Modifier.testTag("qibla_location_chip"),
        )
      }
    }

    // Sensor Unavailable or Calibration Warning
    if (!state.compass.isSensorAvailable) {
      item {
        Surface(
          shape = MaterialTheme.shapes.medium,
          color = MaterialTheme.colorScheme.errorContainer,
          modifier = Modifier.fillMaxWidth().testTag("sensor_unavailable_banner"),
        ) {
          Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.Top,
          ) {
            Icon(
              Icons.Rounded.WarningAmber,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onErrorContainer,
            )
            Spacer(Modifier.width(10.dp))
            Column {
              Text(
                text = strings.sensorUnavailableTitle,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onErrorContainer,
              )
              Spacer(Modifier.height(2.dp))
              Text(
                text = strings.sensorUnavailableBody,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onErrorContainer,
              )
            }
          }
        }
      }
    } else if (state.compass.accuracy == CompassAccuracy.LOW) {
      item {
        Surface(
          shape = MaterialTheme.shapes.medium,
          color = MaterialTheme.colorScheme.secondaryContainer,
          modifier = Modifier.fillMaxWidth().testTag("compass_calibration_banner"),
        ) {
          Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.Top,
          ) {
            Icon(
              Icons.Rounded.CompassCalibration,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onSecondaryContainer,
            )
            Spacer(Modifier.width(10.dp))
            Column {
              Text(
                text = strings.calibrationTitle,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
              )
              Spacer(Modifier.height(2.dp))
              Text(
                text = strings.calibrationInstructions,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
              )
            }
          }
        }
      }
    }

    // Precision Monochrome Compass Dial
    item {
      Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
          .widthIn(max = 356.dp)
          .fillMaxWidth(0.90f)
          .aspectRatio(1f)
          .testTag("qibla_compass_dial"),
      ) {
        val primaryColor = MaterialTheme.colorScheme.primary
        val surfaceColor = MaterialTheme.colorScheme.surface
        val onSurfaceColor = MaterialTheme.colorScheme.onSurface
        val mutedColor = MaterialTheme.colorScheme.onSurfaceVariant
        val outlineColor = MaterialTheme.colorScheme.outline

        Canvas(modifier = Modifier.fillMaxSize()) {
          val radius = size.minDimension / 2f
          val center = Offset(size.width / 2f, size.height / 2f)

          // Outer ambient halo when aligned with Qibla
          if (isAligned) {
            drawCircle(
              brush = Brush.radialGradient(
                listOf(primaryColor.copy(alpha = 0.25f), Color.Transparent),
                center = center,
                radius = radius,
              ),
              radius = radius,
              center = center,
            )
          }

          // Outer Bezel Ring
          drawCircle(
            color = surfaceColor,
            radius = radius * 0.92f,
            center = center,
          )
          drawCircle(
            color = if (isAligned) primaryColor else outlineColor,
            radius = radius * 0.92f,
            center = center,
            style = Stroke(width = if (isAligned) 3.5.dp.toPx() else 2.dp.toPx()),
          )

          // Subtle inner concentric rings & 8-pointed Islamic geometric rosette
          drawCircle(
            color = outlineColor.copy(alpha = 0.28f),
            radius = radius * 0.68f,
            center = center,
            style = Stroke(width = 1.dp.toPx()),
          )
          val starRadius = radius * 0.54f
          for (i in 0 until 8) {
            val a1 = Math.toRadians((i * 45).toDouble())
            val a2 = Math.toRadians(((i + 3) * 45).toDouble())
            drawLine(
              color = mutedColor.copy(alpha = 0.12f),
              start = Offset(
                center.x + (starRadius * cos(a1)).toFloat(),
                center.y + (starRadius * sin(a1)).toFloat(),
              ),
              end = Offset(
                center.x + (starRadius * cos(a2)).toFloat(),
                center.y + (starRadius * sin(a2)).toFloat(),
              ),
              strokeWidth = 1.dp.toPx(),
            )
          }

          // Shortest-path Turn Guidance Arc along the outer bezel
          if (state.compass.isSensorAvailable && !isAligned) {
            val arcInset = radius * 0.08f
            drawArc(
              color = primaryColor.copy(alpha = 0.85f),
              startAngle = -90f,
              sweepAngle = rawDiff,
              useCenter = false,
              topLeft = Offset(arcInset, arcInset),
              size = Size(size.width - arcInset * 2, size.height - arcInset * 2),
              style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round),
            )
          }

          // Rotating Compass Rose (72 precision ticks + Cardinal Labels + Qibla Pointer)
          rotate(degrees = animatedDialRotation, pivot = center) {
            for (deg in 0 until 360 step 5) {
              val isCardinal = deg % 90 == 0
              val isMajor = deg % 30 == 0
              val isMedium = deg % 15 == 0
              val tickLen = when {
                isCardinal -> 15.dp.toPx()
                isMajor -> 11.dp.toPx()
                isMedium -> 7.dp.toPx()
                else -> 4.dp.toPx()
              }
              val tickColor = when {
                deg == 0 -> primaryColor
                isCardinal -> onSurfaceColor
                isMajor -> mutedColor
                else -> outlineColor.copy(alpha = 0.65f)
              }
              val strokeW = when {
                isCardinal -> 2.8.dp.toPx()
                isMajor -> 1.8.dp.toPx()
                else -> 1.dp.toPx()
              }
              rotate(degrees = deg.toFloat(), pivot = center) {
                drawLine(
                  color = tickColor,
                  start = Offset(center.x, center.y - radius * 0.89f),
                  end = Offset(center.x, center.y - radius * 0.89f + tickLen),
                  strokeWidth = strokeW,
                  cap = StrokeCap.Round,
                )
              }
            }

            // Rotating Cardinal Markers (N / E / S / W)
            val cardinals = listOf(0f to "N", 90f to "E", 180f to "S", 270f to "W")
            val labelRadius = radius * 0.72f
            cardinals.forEach { (deg, letter) ->
              val rad = Math.toRadians((deg - 90f).toDouble())
              val lx = center.x + (labelRadius * cos(rad)).toFloat()
              val ly = center.y + (labelRadius * sin(rad)).toFloat()
              val isNorth = letter == "N"
              val measured = textMeasurer.measure(
                text = letter,
                style = TextStyle(
                  fontSize = if (isNorth) 14.sp else 12.sp,
                  fontWeight = FontWeight.Bold,
                  color = if (isNorth) primaryColor else mutedColor,
                ),
              )
              rotate(degrees = -animatedDialRotation, pivot = Offset(lx, ly)) {
                drawText(
                  textLayoutResult = measured,
                  topLeft = Offset(lx - measured.size.width / 2f, ly - measured.size.height / 2f),
                )
              }
            }

            // Qibla Pointer Needle & Detailed Kaaba Emblem
            rotate(degrees = qiblaBearing, pivot = center) {
              val needlePath = Path().apply {
                moveTo(center.x, center.y - radius * 0.78f)
                lineTo(center.x - 13.dp.toPx(), center.y + 10.dp.toPx())
                lineTo(center.x, center.y - 4.dp.toPx())
                lineTo(center.x + 13.dp.toPx(), center.y + 10.dp.toPx())
                close()
              }
              drawPath(
                path = needlePath,
                brush = Brush.verticalGradient(listOf(primaryColor, primaryColor.copy(alpha = 0.55f))),
              )
              // Counter-tail subtle stem
              drawLine(
                color = mutedColor.copy(alpha = 0.45f),
                start = Offset(center.x, center.y + 8.dp.toPx()),
                end = Offset(center.x, center.y + radius * 0.42f),
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round,
              )

              // Stylized Kaaba cube at needle tip
              val kaabaSize = 24.dp.toPx()
              val kaabaTop = center.y - radius * 0.88f
              drawRect(
                color = Color(0xFF0A0A0A),
                topLeft = Offset(center.x - kaabaSize / 2f, kaabaTop),
                size = Size(kaabaSize, kaabaSize),
              )
              drawRect(
                color = Color.White,
                topLeft = Offset(center.x - kaabaSize / 2f, kaabaTop),
                size = Size(kaabaSize, kaabaSize),
                style = Stroke(width = 1.2.dp.toPx()),
              )
              // Kiswah band
              drawRect(
                color = Color.White,
                topLeft = Offset(center.x - kaabaSize / 2f, kaabaTop + kaabaSize * 0.24f),
                size = Size(kaabaSize, kaabaSize * 0.16f),
              )
              // Kaaba door accent
              drawRect(
                color = Color.White.copy(alpha = 0.9f),
                topLeft = Offset(center.x - kaabaSize * 0.10f, kaabaTop + kaabaSize * 0.52f),
                size = Size(kaabaSize * 0.20f, kaabaSize * 0.34f),
              )
            }
          }

          // Top Device Heading Lubber Notch
          val notchPath = Path().apply {
            moveTo(center.x, center.y - radius * 0.90f)
            lineTo(center.x - 6.dp.toPx(), center.y - radius * 0.98f)
            lineTo(center.x + 6.dp.toPx(), center.y - radius * 0.98f)
            close()
          }
          drawPath(path = notchPath, color = primaryColor)

          // Central 2D Spirit Level Ring & Tilt Bubble
          val levelRadius = 22.dp.toPx()
          drawCircle(
            color = surfaceColor.copy(alpha = 0.92f),
            radius = levelRadius,
            center = center,
          )
          drawCircle(
            color = if (isFlat) primaryColor else mutedColor,
            radius = levelRadius,
            center = center,
            style = Stroke(width = 1.5.dp.toPx()),
          )
          // Crosshair inside level
          drawLine(
            color = outlineColor.copy(alpha = 0.55f),
            start = Offset(center.x - levelRadius * 0.6f, center.y),
            end = Offset(center.x + levelRadius * 0.6f, center.y),
            strokeWidth = 1.dp.toPx(),
          )
          drawLine(
            color = outlineColor.copy(alpha = 0.55f),
            start = Offset(center.x, center.y - levelRadius * 0.6f),
            end = Offset(center.x, center.y + levelRadius * 0.6f),
            strokeWidth = 1.dp.toPx(),
          )
          // Spirit bubble offset proportional to roll/pitch
          val maxTiltOffset = levelRadius * 0.58f
          val bubbleX = (state.compass.rollDegrees / 45f).coerceIn(-1f, 1f) * maxTiltOffset
          val bubbleY = (-state.compass.pitchDegrees / 45f).coerceIn(-1f, 1f) * maxTiltOffset
          drawCircle(
            color = if (isFlat) primaryColor else mutedColor,
            radius = 5.5.dp.toPx(),
            center = Offset(center.x + bubbleX, center.y + bubbleY),
          )
        }
      }
    }

    // Live Directional Turn Guidance / Alignment Pill
    item {
      val turnAbs = abs(rawDiff).roundToInt()
      val isTurnRight = rawDiff > 0f
      Surface(
        shape = RoundedCornerShape(50),
        color = pillBgColor,
        modifier = Modifier
          .border(
            1.dp,
            if (isAligned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
            RoundedCornerShape(50),
          )
          .testTag("qibla_guidance_pill"),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp),
        ) {
          when {
            !state.compass.isSensorAvailable -> {
              Text(
                text = strings.turnPhoneHint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
              )
            }
            isAligned -> {
              Icon(
                Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(18.dp),
              )
              Spacer(Modifier.width(8.dp))
              Text(
                text = strings.alignedWithQibla,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimary,
              )
            }
            else -> {
              Icon(
                imageVector = if (isTurnRight) Icons.AutoMirrored.Rounded.RotateRight else Icons.AutoMirrored.Rounded.RotateLeft,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
              )
              Spacer(Modifier.width(8.dp))
              Text(
                text = "${if (isTurnRight) strings.turnRightHint else strings.turnLeftHint} $turnAbs${strings.degreesUnit}",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
              )
              if (!isFlat) {
                Text(
                  text = " • ${strings.keepFlatHint}",
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }
      }
    }

    // Bearing & Heading Row
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        CompassStatCard(
          label = strings.qiblaDirection,
          value = bearingText,
          modifier = Modifier.weight(1f),
        )
        CompassStatCard(
          label = strings.currentHeadingLabel,
          value = headingText,
          modifier = Modifier.weight(1f),
        )
      }
    }

    // Distance & Coordinates Row
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        CompassStatCard(
          label = strings.distanceToKaaba,
          value = distanceText,
          modifier = Modifier.weight(1f),
        )
        CompassStatCard(
          label = strings.coordinatesLabel,
          value = coordsText,
          modifier = Modifier.weight(1f),
        )
      }
    }

    // Sensor accuracy footer + always-accessible calibration tip
    if (state.compass.isSensorAvailable) {
      item {
        val accLabel = when (state.compass.accuracy) {
          CompassAccuracy.HIGH -> strings.sensorAccuracyHigh
          CompassAccuracy.MEDIUM -> strings.sensorAccuracyMedium
          CompassAccuracy.LOW -> strings.sensorAccuracyLow
          CompassAccuracy.UNAVAILABLE -> strings.sensorUnavailableTitle
        }
        Surface(
          shape = MaterialTheme.shapes.medium,
          color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
          modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium),
        ) {
          Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Box(
              modifier = Modifier
                .size(10.dp)
                .background(
                  color = when (state.compass.accuracy) {
                    CompassAccuracy.HIGH -> MaterialTheme.colorScheme.primary
                    CompassAccuracy.MEDIUM -> MaterialTheme.colorScheme.onSurfaceVariant
                    else -> MaterialTheme.colorScheme.outline
                  },
                  shape = CircleShape,
                ),
            )
            Spacer(Modifier.width(10.dp))
            Column {
              Text(accLabel, style = MaterialTheme.typography.labelLarge)
              Text(
                text = strings.calibrationInstructions,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun CompassStatCard(
  label: String,
  value: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = MaterialTheme.shapes.medium,
    color = MaterialTheme.colorScheme.surface,
    tonalElevation = 2.dp,
    modifier = modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium),
  ) {
    Column(modifier = Modifier.padding(14.dp)) {
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Spacer(Modifier.height(4.dp))
      Text(
        text = value,
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.primary,
      )
    }
  }
}
