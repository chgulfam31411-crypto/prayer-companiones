package com.example.ui.theme

import android.app.Activity
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

enum class ThemeMode(val isDark: Boolean) {
  WHITE_BLUE(isDark = false),
  DARK_GREEN(isDark = true),
  DARK_BLUE(isDark = true),
  WHITE_GREEN(isDark = false);

  companion object {
    fun fromStored(value: String?): ThemeMode = when (value) {
      WHITE_BLUE.name, "LIGHT" -> WHITE_BLUE
      DARK_GREEN.name -> DARK_GREEN
      DARK_BLUE.name, "DARK" -> DARK_BLUE
      WHITE_GREEN.name -> WHITE_GREEN
      else -> WHITE_BLUE
    }
  }
}

val LocalAppThemeMode = staticCompositionLocalOf { ThemeMode.WHITE_BLUE }

private val WhiteBlueColorScheme = lightColorScheme(
  primary = Color(0xFF1565C0),
  onPrimary = Color.White,
  primaryContainer = Color(0xFFDCEBFF),
  onPrimaryContainer = Color(0xFF0A2E5C),
  secondary = Color(0xFF0288D1),
  onSecondary = Color.White,
  secondaryContainer = Color(0xFFD5F0FF),
  onSecondaryContainer = Color(0xFF014D78),
  tertiary = Color(0xFF1E88E5),
  onTertiary = Color.White,
  tertiaryContainer = Color(0xFFD6E9FF),
  onTertiaryContainer = Color(0xFF0C3163),
  background = Color(0xFFEDF4FF),
  onBackground = Color(0xFF0B2240),
  surface = Color(0xFFFFFFFF),
  onSurface = Color(0xFF0B2240),
  surfaceVariant = Color(0xFFDCEAFB),
  onSurfaceVariant = Color(0xFF446185),
  outline = Color(0xFFBDD4F2),
  outlineVariant = Color(0xFFBDD4F2).copy(alpha = 0.7f),
  error = ErrorCrimson,
  onError = Color.White,
  errorContainer = ErrorContainerLight,
  onErrorContainer = ErrorCrimson,
)

private val DarkGreenColorScheme = darkColorScheme(
  primary = Color(0xFF52D69A),
  onPrimary = Color(0xFF052416),
  primaryContainer = Color(0xFF123F2B),
  onPrimaryContainer = Color(0xFFD2F7E5),
  secondary = Color(0xFFE5C167),
  onSecondary = Color(0xFF071610),
  secondaryContainer = Color(0xFF392E14),
  onSecondaryContainer = Color(0xFFE5C167),
  tertiary = Color(0xFF6CE5B1),
  onTertiary = Color(0xFF052416),
  tertiaryContainer = Color(0xFF18382A),
  onTertiaryContainer = Color(0xFFEAF6EF),
  background = Color(0xFF071610),
  onBackground = Color(0xFFEAF6EF),
  surface = Color(0xFF0E241A),
  onSurface = Color(0xFFEAF6EF),
  surfaceVariant = Color(0xFF173829),
  onSurfaceVariant = Color(0xFFA0C4B1),
  outline = Color(0xFF275740),
  outlineVariant = Color(0xFF275740).copy(alpha = 0.65f),
  error = ErrorPinkDark,
  onError = ErrorContainerDark,
  errorContainer = ErrorContainerDark,
  onErrorContainer = ErrorPinkDark,
)

private val DarkBlueColorScheme = darkColorScheme(
  primary = Color(0xFF6EB6FF),
  onPrimary = Color(0xFF081C38),
  primaryContainer = Color(0xFF13335E),
  onPrimaryContainer = Color(0xFFD8E9FF),
  secondary = Color(0xFFE5C167),
  onSecondary = Color(0xFF07111F),
  secondaryContainer = Color(0xFF392E14),
  onSecondaryContainer = Color(0xFFE5C167),
  tertiary = Color(0xFF5AD2E6),
  onTertiary = Color(0xFF081C38),
  tertiaryContainer = Color(0xFF172D4D),
  onTertiaryContainer = Color(0xFFEAF2FC),
  background = Color(0xFF07111F),
  onBackground = Color(0xFFEAF2FC),
  surface = Color(0xFF0E1D34),
  onSurface = Color(0xFFEAF2FC),
  surfaceVariant = Color(0xFF172D4D),
  onSurfaceVariant = Color(0xFFA0B6D4),
  outline = Color(0xFF244068),
  outlineVariant = Color(0xFF244068).copy(alpha = 0.65f),
  error = ErrorPinkDark,
  onError = ErrorContainerDark,
  errorContainer = ErrorContainerDark,
  onErrorContainer = ErrorPinkDark,
)

private val WhiteGreenColorScheme = lightColorScheme(
  primary = Color(0xFF0D6B48),
  onPrimary = Color.White,
  primaryContainer = Color(0xFFD5F0E2),
  onPrimaryContainer = Color(0xFF063A26),
  secondary = Color(0xFF1B8A5A),
  onSecondary = Color.White,
  secondaryContainer = Color(0xFFE0F5EA),
  onSecondaryContainer = Color(0xFF09472E),
  tertiary = Color(0xFF2E9C6F),
  onTertiary = Color.White,
  tertiaryContainer = Color(0xFFDDF3E7),
  onTertiaryContainer = Color(0xFF073B27),
  background = Color(0xFFF0F8F4),
  onBackground = Color(0xFF0B2419),
  surface = Color(0xFFFFFFFF),
  onSurface = Color(0xFF0B2419),
  surfaceVariant = Color(0xFFE0EFE6),
  onSurfaceVariant = Color(0xFF436455),
  outline = Color(0xFFB7DBC7),
  outlineVariant = Color(0xFFB7DBC7).copy(alpha = 0.7f),
  error = ErrorCrimson,
  onError = Color.White,
  errorContainer = ErrorContainerLight,
  onErrorContainer = ErrorCrimson,
)

private val AppShapes = Shapes(
  small = RoundedCornerShape(12.dp),
  medium = RoundedCornerShape(18.dp),
  large = RoundedCornerShape(24.dp),
  extraLarge = RoundedCornerShape(32.dp),
)

fun ThemeMode.isGreenTheme(): Boolean = this == ThemeMode.DARK_GREEN || this == ThemeMode.WHITE_GREEN

fun ThemeMode.heroOverlayColors(): List<Color> = if (isGreenTheme()) {
  listOf(
    Color(0xFF0A4D34).copy(alpha = 0.93f),
    Color(0xFF136B4A).copy(alpha = 0.78f),
    Color(0xFF062E1F).copy(alpha = 0.50f),
  )
} else {
  listOf(
    Color(0xFF0F3C78).copy(alpha = 0.93f),
    Color(0xFF1B5CA8).copy(alpha = 0.78f),
    Color(0xFF082247).copy(alpha = 0.50f),
  )
}

fun ThemeMode.emblemBadgeColor(): Color = if (isGreenTheme()) {
  Color(0xFF095C42)
} else {
  Color(0xFF123F78)
}

fun ThemeMode.previewSwatchPair(): Pair<Color, Color> = when (this) {
  ThemeMode.WHITE_BLUE -> Color(0xFFF4F8FF) to Color(0xFF1565C0)
  ThemeMode.DARK_GREEN -> Color(0xFF071610) to Color(0xFF52D69A)
  ThemeMode.DARK_BLUE -> Color(0xFF07111F) to Color(0xFF6EB6FF)
  ThemeMode.WHITE_GREEN -> Color(0xFFF2FAF5) to Color(0xFF0D6B48)
}

@Composable
fun PrayerCompanionTheme(
  themeMode: ThemeMode = ThemeMode.WHITE_BLUE,
  isUrdu: Boolean = false,
  content: @Composable () -> Unit,
) {
  val darkTheme = themeMode.isDark

  val view = LocalView.current
  if (!view.isInEditMode) {
    SideEffect {
      val window = (view.context as? Activity)?.window ?: return@SideEffect
      val controller = WindowCompat.getInsetsController(window, view)
      controller.isAppearanceLightStatusBars = !darkTheme
      controller.isAppearanceLightNavigationBars = !darkTheme
    }
  }

  val colorScheme = when (themeMode) {
    ThemeMode.WHITE_BLUE -> WhiteBlueColorScheme
    ThemeMode.DARK_GREEN -> DarkGreenColorScheme
    ThemeMode.DARK_BLUE -> DarkBlueColorScheme
    ThemeMode.WHITE_GREEN -> WhiteGreenColorScheme
  }

  CompositionLocalProvider(LocalAppThemeMode provides themeMode) {
    MaterialTheme(
      colorScheme = colorScheme,
      typography = buildAppTypography(isUrdu = isUrdu),
      shapes = AppShapes,
      content = content,
    )
  }
}
