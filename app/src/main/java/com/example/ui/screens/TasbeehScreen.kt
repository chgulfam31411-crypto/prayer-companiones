package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.domain.AppLanguage
import com.example.domain.TasbeehCatalog
import com.example.i18n.AppStrings
import com.example.ui.PrayerUiState
import com.example.ui.theme.GoldBright
import com.example.ui.theme.LocalAppThemeMode
import com.example.ui.theme.UrduFontFamily
import com.example.ui.theme.isGreenTheme
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TasbeehScreen(
  state: PrayerUiState,
  strings: AppStrings,
  onBack: () -> Unit,
  onSelectTasbeeh: (String) -> Unit,
  onIncrement: (String) -> Unit,
  onDecrement: (String) -> Unit,
  onResetCurrent: (String) -> Unit,
  onClearTotal: (String) -> Unit,
  onSetTarget: (Int) -> Unit,
  onToggleHaptic: (Boolean) -> Unit,
  onAddCustomDhikr: (String) -> Unit,
) {
  val isUrdu = state.prefs.language == AppLanguage.URDU
  val haptic = LocalHapticFeedback.current

  val allItems = remember(state.prefs.customTasbeehItems) {
    TasbeehCatalog.defaultItems + state.prefs.customTasbeehItems
  }
  val activeItem = remember(allItems, state.prefs.selectedTasbeehId) {
    allItems.firstOrNull { it.id == state.prefs.selectedTasbeehId } ?: allItems.first()
  }

  val currentCount = state.prefs.tasbeehCurrentCounts[activeItem.id] ?: 0
  val savedTotal = state.prefs.tasbeehTotalCounts[activeItem.id] ?: 0
  val grandTotal = remember(state.prefs.tasbeehTotalCounts) {
    state.prefs.tasbeehTotalCounts.values.sum()
  }
  val target = state.prefs.tasbeehTarget // 0 = Unlimited

  var showAddDialog by remember { mutableStateOf(false) }
  var customText by remember { mutableStateOf("") }
  var showClearConfirm by remember { mutableStateOf(false) }

  Scaffold(
    containerColor = Color.Transparent,
    topBar = {
      TopAppBar(
        colors = androidx.compose.material3.TopAppBarDefaults.topAppBarColors(
          containerColor = MaterialTheme.colorScheme.background.copy(alpha = 0.65f),
        ),
        title = { Text(strings.tasbeehTitle) },
        navigationIcon = {
          IconButton(onClick = onBack, modifier = Modifier.testTag("tasbeeh_back_btn")) {
            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = strings.back)
          }
        },
        actions = {
          IconButton(
            onClick = { onToggleHaptic(!state.prefs.tasbeehHapticEnabled) },
            modifier = Modifier.testTag("tasbeeh_haptic_btn"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Vibration,
              contentDescription = strings.tasbeehVibration,
              tint = if (state.prefs.tasbeehHapticEnabled) {
                MaterialTheme.colorScheme.secondary
              } else {
                MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
              },
            )
          }
          IconButton(
            onClick = { showAddDialog = true },
            modifier = Modifier.testTag("tasbeeh_add_custom_btn"),
          ) {
            Icon(Icons.Rounded.Add, contentDescription = strings.tasbeehAddCustom)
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
      verticalArrangement = Arrangement.spacedBy(16.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      // Grand Total Saved Banner
      item {
        Surface(
          shape = MaterialTheme.shapes.medium,
          color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Text(
              text = strings.tasbeehGrandTotal,
              style = MaterialTheme.typography.titleSmall,
              color = MaterialTheme.colorScheme.onPrimaryContainer,
            )
            Text(
              text = grandTotal.toString(),
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
              modifier = Modifier.testTag("tasbeeh_grand_total_text"),
            )
          }
        }
      }

      // Horizontal Dhikr Selector Chips
      item {
        LazyRow(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          items(allItems, key = { it.id }) { item ->
            val selected = item.id == activeItem.id
            val itemSaved = state.prefs.tasbeehTotalCounts[item.id] ?: 0
            FilterChip(
              selected = selected,
              onClick = { onSelectTasbeeh(item.id) },
              label = {
                Text(
                  text = "${if (isUrdu) item.titleUr else item.titleEn} ($itemSaved)",
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              },
              modifier = Modifier.testTag("tasbeeh_chip_${item.id}"),
            )
          }
        }
      }

      // Active Dhikr Arabic & Meaning Card
      item {
        Surface(
          shape = MaterialTheme.shapes.large,
          color = MaterialTheme.colorScheme.surface,
          tonalElevation = 3.dp,
          modifier = Modifier
            .fillMaxWidth()
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.large),
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 20.dp, vertical = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
          ) {
            Text(
              text = activeItem.arabicText,
              fontFamily = UrduFontFamily,
              fontSize = 30.sp,
              lineHeight = 44.sp,
              fontWeight = FontWeight.Bold,
              color = MaterialTheme.colorScheme.primary,
              textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(6.dp))
            Text(
              text = if (isUrdu) activeItem.meaningUr else "${activeItem.titleEn} • ${activeItem.meaningEn}",
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              textAlign = TextAlign.Center,
            )
          }
        }
      }

      // Interactive Circular Tasbeeh Counter Button
      item {
        val interactionSource = remember { MutableInteractionSource() }
        val isPressed by interactionSource.collectIsPressedAsState()
        val scale by animateFloatAsState(
          targetValue = if (isPressed) 0.94f else 1f,
          animationSpec = spring(stiffness = Spring.StiffnessMedium, dampingRatio = 0.6f),
          label = "tasbeehTapScale",
        )

        val sweepFraction = if (target > 0) {
          val mod = currentCount % target
          if (currentCount > 0 && mod == 0) 1f else mod.toFloat() / target.toFloat()
        } else {
          ((currentCount % 33).toFloat() / 33f)
        }
        val rounds = if (target > 0) currentCount / target else 0

        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
              .size(236.dp)
              .scale(scale),
          ) {
            val trackColor = MaterialTheme.colorScheme.surfaceVariant
            val primaryColor = MaterialTheme.colorScheme.primary
            val accentStroke = MaterialTheme.colorScheme.onSurfaceVariant

            Canvas(modifier = Modifier.fillMaxSize()) {
              val strokeW = 12.dp.toPx()
              val inset = strokeW / 2f + 6.dp.toPx()
              val arcSize = Size(size.width - inset * 2, size.height - inset * 2)
              val topLeft = Offset(inset, inset)

              // Outer bead markers (33 subtle dots around the ring)
              val beadRadius = size.minDimension / 2f - 3.dp.toPx()
              val center = Offset(size.width / 2f, size.height / 2f)
              for (i in 0 until 33) {
                val angle = Math.toRadians((i * (360.0 / 33.0)) - 90.0)
                val bx = center.x + (beadRadius * cos(angle)).toFloat()
                val by = center.y + (beadRadius * sin(angle)).toFloat()
                drawCircle(
                  color = accentStroke.copy(alpha = 0.4f),
                  radius = 2.dp.toPx(),
                  center = Offset(bx, by),
                )
              }

              drawArc(
                color = trackColor,
                startAngle = -90f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeW, cap = StrokeCap.Round),
              )
              drawArc(
                color = primaryColor,
                startAngle = -90f,
                sweepAngle = 360f * sweepFraction,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeW, cap = StrokeCap.Round),
              )
            }

            // Main Tactile Tap Button
            val themeMode = LocalAppThemeMode.current
            val orbColors = if (themeMode.isGreenTheme()) {
              listOf(Color(0xFF147A53), Color(0xFF073B27))
            } else {
              listOf(Color(0xFF1A5FB4), Color(0xFF0B2954))
            }
            Box(
              contentAlignment = Alignment.Center,
              modifier = Modifier
                .size(182.dp)
                .clip(CircleShape)
                .background(Brush.radialGradient(colors = orbColors))
                .border(2.dp, GoldBright.copy(alpha = 0.85f), CircleShape)
                .clickable(
                  interactionSource = interactionSource,
                  indication = ripple(color = Color.White),
                  onClick = {
                    if (state.prefs.tasbeehHapticEnabled) {
                      haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                    onIncrement(activeItem.id)
                  },
                )
                .testTag("tasbeeh_tap_button"),
            ) {
              Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                modifier = Modifier.padding(12.dp),
              ) {
                Text(
                  text = currentCount.toString(),
                  fontSize = 48.sp,
                  fontWeight = FontWeight.Bold,
                  color = Color.White,
                  modifier = Modifier.testTag("tasbeeh_current_count_text"),
                )
                if (target > 0) {
                  Text(
                    text = "/ $target  •  ${strings.tasbeehRoundsLabel}: $rounds",
                    style = MaterialTheme.typography.labelMedium,
                    color = Color.White.copy(alpha = 0.9f),
                  )
                } else {
                  Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                      imageVector = Icons.Rounded.TouchApp,
                      contentDescription = null,
                      tint = Color.White.copy(alpha = 0.9f),
                      modifier = Modifier.size(16.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                      text = strings.tasbeehUnlimited,
                      style = MaterialTheme.typography.labelMedium,
                      color = Color.White.copy(alpha = 0.9f),
                    )
                  }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                  text = "${strings.tasbeehTotalSaved}: $savedTotal",
                  style = MaterialTheme.typography.labelSmall,
                  color = Color.White.copy(alpha = 0.82f),
                  modifier = Modifier.testTag("tasbeeh_saved_total_text"),
                )
              }
            }
          }

          Text(
            text = strings.tasbeehTapHint,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      // Target Mode Chips (Unlimited, 33, 99, 100)
      item {
        Column(
          modifier = Modifier.fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = strings.tasbeehTargetLabel,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            listOf(0, 33, 99, 100).forEach { mode ->
              FilterChip(
                selected = target == mode,
                onClick = { onSetTarget(mode) },
                leadingIcon = if (mode == 0) {
                  { Icon(Icons.Rounded.AllInclusive, contentDescription = null, modifier = Modifier.size(16.dp)) }
                } else null,
                label = {
                  Text(if (mode == 0) strings.tasbeehUnlimited else mode.toString())
                },
                modifier = Modifier.testTag("tasbeeh_target_$mode"),
              )
            }
          }
        }
      }

      // Controls Row (-1, Reset Current, Clear Saved)
      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          OutlinedButton(
            onClick = { onDecrement(activeItem.id) },
            enabled = currentCount > 0,
            modifier = Modifier.weight(0.8f).testTag("tasbeeh_minus_btn"),
          ) {
            Icon(Icons.Rounded.Remove, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text("1")
          }
          OutlinedButton(
            onClick = { onResetCurrent(activeItem.id) },
            enabled = currentCount > 0,
            modifier = Modifier.weight(1.3f).testTag("tasbeeh_reset_current_btn"),
          ) {
            Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text(strings.tasbeehResetCurrent, maxLines = 1, overflow = TextOverflow.Ellipsis)
          }
          OutlinedButton(
            onClick = { showClearConfirm = true },
            enabled = savedTotal > 0,
            modifier = Modifier.weight(1.2f).testTag("tasbeeh_clear_total_btn"),
          ) {
            Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(4.dp))
            Text(strings.tasbeehClearTotal, maxLines = 1, overflow = TextOverflow.Ellipsis)
          }
        }
      }

      // Saved Tasbeeh History Breakdown
      item {
        Column(
          modifier = Modifier.fillMaxWidth(),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = strings.tasbeehSavedRecords,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(top = 4.dp),
          )
          allItems.forEach { item ->
            val countSaved = state.prefs.tasbeehTotalCounts[item.id] ?: 0
            val cur = state.prefs.tasbeehCurrentCounts[item.id] ?: 0
            val isSelected = item.id == activeItem.id
            Surface(
              shape = MaterialTheme.shapes.medium,
              color = if (isSelected) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
              } else {
                MaterialTheme.colorScheme.surface
              },
              tonalElevation = 1.dp,
              modifier = Modifier
                .fillMaxWidth()
                .clip(MaterialTheme.shapes.medium)
                .border(
                  1.dp,
                  if (isSelected) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.outlineVariant,
                  MaterialTheme.shapes.medium,
                )
                .clickable { onSelectTasbeeh(item.id) },
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = if (isUrdu) item.titleUr else item.titleEn,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                  )
                  Text(
                    text = "${strings.tasbeehCurrentCount}: $cur",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
                Surface(
                  shape = RoundedCornerShape(50),
                  color = MaterialTheme.colorScheme.secondaryContainer,
                ) {
                  Text(
                    text = "$countSaved",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                  )
                }
              }
            }
          }
        }
      }
    }
  }

  if (showAddDialog) {
    AlertDialog(
      onDismissRequest = { showAddDialog = false },
      title = { Text(strings.tasbeehAddCustom) },
      text = {
        OutlinedTextField(
          value = customText,
          onValueChange = { customText = it },
          placeholder = { Text(strings.tasbeehCustomHint) },
          singleLine = true,
          modifier = Modifier
            .fillMaxWidth()
            .testTag("tasbeeh_custom_input"),
        )
      },
      confirmButton = {
        Button(
          onClick = {
            if (customText.isNotBlank()) {
              onAddCustomDhikr(customText)
              customText = ""
              showAddDialog = false
            }
          },
          modifier = Modifier.testTag("tasbeeh_custom_save_btn"),
        ) {
          Text(strings.tasbeehAddButton)
        }
      },
      dismissButton = {
        TextButton(onClick = { showAddDialog = false }) {
          Text(strings.close)
        }
      },
    )
  }

  if (showClearConfirm) {
    AlertDialog(
      onDismissRequest = { showClearConfirm = false },
      title = { Text(strings.tasbeehClearTotal) },
      text = { Text(strings.tasbeehClearTotalConfirm) },
      confirmButton = {
        Button(
          onClick = {
            onClearTotal(activeItem.id)
            showClearConfirm = false
          },
        ) {
          Text(strings.tasbeehClearTotal)
        }
      },
      dismissButton = {
        TextButton(onClick = { showClearConfirm = false }) {
          Text(strings.close)
        }
      },
    )
  }
}
