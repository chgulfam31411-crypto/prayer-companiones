package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.domain.AppLanguage
import com.example.i18n.stringsFor
import com.example.ui.MainViewModel
import com.example.ui.components.AppBackgroundBackdrop
import com.example.ui.components.LocationPickerSheet
import com.example.ui.components.SplashOverlay
import com.example.ui.screens.AboutScreen
import com.example.ui.screens.CityManagementScreen
import com.example.ui.screens.DuasKalimasScreen
import com.example.ui.screens.HijriCalendarScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.PrayerTimesScreen
import com.example.ui.screens.QiblaScreen
import com.example.ui.screens.RamadanScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.TasbeehScreen
import com.example.ui.theme.PrayerCompanionTheme
import kotlinx.coroutines.delay

object Routes {
  const val HOME = "home"
  const val PRAYERS = "prayers"
  const val QIBLA = "qibla"
  const val RAMADAN = "ramadan"
  const val CALENDAR = "calendar"
  const val TASBEEH = "tasbeeh"
  const val DUAS_KALIMAS = "duas_kalimas"
  const val CITY_MANAGEMENT = "city_management"
  const val SETTINGS = "settings"
  const val ABOUT = "about"
}

private data class BottomTab(
  val route: String,
  val label: String,
  val selectedIcon: ImageVector,
  val unselectedIcon: ImageVector,
)

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()
    setContent {
      PrayerCompanionApp()
    }
  }
}

@Composable
fun PrayerCompanionApp(viewModel: MainViewModel = viewModel()) {
  val state by viewModel.uiState.collectAsStateWithLifecycle()
  val isUrdu = state.prefs.language == AppLanguage.URDU
  val strings = stringsFor(state.prefs.language)
  val context = LocalContext.current

  var showSplash by remember { mutableStateOf(true) }
  var showLocationSheet by remember { mutableStateOf(false) }
  var showLocationRationale by remember { mutableStateOf(false) }
  var showNotificationRationale by remember { mutableStateOf(false) }

  val snackbarHostState = remember { SnackbarHostState() }

  LaunchedEffect(Unit) {
    delay(900L)
    showSplash = false
  }

  LaunchedEffect(state.statusMessage) {
    val msg = state.statusMessage
    if (msg != null) {
      snackbarHostState.showSnackbar(msg)
      viewModel.clearStatusMessage()
    }
  }

  val locationPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestMultiplePermissions(),
  ) { result ->
    viewModel.refreshLocationStatus()
    val granted = result[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
      result[Manifest.permission.ACCESS_COARSE_LOCATION] == true
    if (granted) {
      viewModel.setLiveLocationEnabled(true)
      viewModel.detectCurrentLocation()
    } else {
      showLocationRationale = true
    }
  }

  val lifecycleOwner = LocalLifecycleOwner.current
  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) {
        viewModel.refreshLocationStatus()
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
  }

  val notificationPermissionLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.RequestPermission(),
  ) { granted ->
    if (!granted) {
      showNotificationRationale = true
    }
  }

  // Request POST_NOTIFICATIONS smoothly once splash dismisses on Android 13+
  LaunchedEffect(showSplash) {
    if (!showSplash && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      val granted = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.POST_NOTIFICATIONS,
      ) == PackageManager.PERMISSION_GRANTED
      if (!granted) {
        notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
      }
    }
  }

  val openDeviceLocationSettings: () -> Unit = {
    runCatching {
      context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
    }
  }

  val requestLocationDetection: () -> Unit = {
    val coarse = ContextCompat.checkSelfPermission(
      context,
      Manifest.permission.ACCESS_COARSE_LOCATION,
    ) == PackageManager.PERMISSION_GRANTED
    val fine = ContextCompat.checkSelfPermission(
      context,
      Manifest.permission.ACCESS_FINE_LOCATION,
    ) == PackageManager.PERMISSION_GRANTED
    if (coarse || fine) {
      if (!state.isDeviceLocationEnabled) {
        viewModel.setLiveLocationEnabled(true)
        openDeviceLocationSettings()
      } else {
        viewModel.detectCurrentLocation()
      }
    } else {
      locationPermissionLauncher.launch(
        arrayOf(
          Manifest.permission.ACCESS_COARSE_LOCATION,
          Manifest.permission.ACCESS_FINE_LOCATION,
        ),
      )
    }
  }

  val handleToggleLiveLocation: (Boolean) -> Unit = { enabled ->
    if (!enabled) {
      viewModel.setLiveLocationEnabled(false)
    } else {
      val coarse = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_COARSE_LOCATION,
      ) == PackageManager.PERMISSION_GRANTED
      val fine = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.ACCESS_FINE_LOCATION,
      ) == PackageManager.PERMISSION_GRANTED
      viewModel.setLiveLocationEnabled(true)
      if (!(coarse || fine)) {
        locationPermissionLauncher.launch(
          arrayOf(
            Manifest.permission.ACCESS_COARSE_LOCATION,
            Manifest.permission.ACCESS_FINE_LOCATION,
          ),
        )
      } else if (!state.isDeviceLocationEnabled) {
        openDeviceLocationSettings()
      }
    }
  }

  PrayerCompanionTheme(
    themeMode = state.prefs.themeMode,
    isUrdu = isUrdu,
  ) {
    CompositionLocalProvider(
      LocalLayoutDirection provides if (isUrdu) LayoutDirection.Rtl else LayoutDirection.Ltr,
    ) {
      val navController = rememberNavController()
      val navBackStackEntry by navController.currentBackStackEntryAsState()
      val currentDestination = navBackStackEntry?.destination
      val currentRoute = currentDestination?.route

      val tabs = listOf(
        BottomTab(Routes.HOME, strings.navHome, Icons.Rounded.Home, Icons.Outlined.Home),
        BottomTab(Routes.PRAYERS, strings.navPrayers, Icons.Rounded.Schedule, Icons.Outlined.Schedule),
        BottomTab(Routes.QIBLA, strings.navQibla, Icons.Rounded.Explore, Icons.Outlined.Explore),
        BottomTab(Routes.RAMADAN, strings.navRamadan, Icons.Rounded.NightsStay, Icons.Outlined.NightsStay),
        BottomTab(Routes.CALENDAR, strings.navCalendar, Icons.Rounded.CalendarMonth, Icons.Outlined.CalendarMonth),
      )
      val showBottomOrRailNav = currentRoute in tabs.map { it.route }

      val navigateToTab: (String) -> Unit = { route ->
        navController.navigate(route) {
          popUpTo(navController.graph.findStartDestination().id) {
            saveState = true
          }
          launchSingleTop = true
          restoreState = true
        }
      }

      val isDarkMode = state.prefs.themeMode.isDark

      AppBackgroundBackdrop(isDark = isDarkMode) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
          val useNavigationRail = maxWidth >= 840.dp

          Scaffold(
            containerColor = Color.Transparent,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
              if (showBottomOrRailNav && !useNavigationRail) {
                NavigationBar(
                  containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                  tonalElevation = 4.dp,
                ) {
                tabs.forEach { tab ->
                  val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                  NavigationBarItem(
                    selected = selected,
                    onClick = { navigateToTab(tab.route) },
                    icon = {
                      Icon(
                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                        contentDescription = tab.label,
                      )
                    },
                    label = {
                      Text(
                        text = tab.label,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                      )
                    },
                    modifier = Modifier.testTag("nav_tab_${tab.route}"),
                  )
                }
              }
            }
          },
        ) { innerPadding ->
          Row(
            modifier = Modifier
              .fillMaxSize()
              .padding(innerPadding),
          ) {
            if (showBottomOrRailNav && useNavigationRail) {
              NavigationRail(
                containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
              ) {
                tabs.forEach { tab ->
                  val selected = currentDestination?.hierarchy?.any { it.route == tab.route } == true
                  NavigationRailItem(
                    selected = selected,
                    onClick = { navigateToTab(tab.route) },
                    icon = {
                      Icon(
                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                        contentDescription = tab.label,
                      )
                    },
                    label = { Text(tab.label, maxLines = 1) },
                    modifier = Modifier.testTag("nav_rail_${tab.route}"),
                  )
                }
              }
            }

            Box(modifier = Modifier.weight(1f).fillMaxSize()) {
              NavHost(
                navController = navController,
                startDestination = Routes.HOME,
              ) {
                composable(Routes.HOME) {
                  HomeScreen(
                    state = state,
                    strings = strings,
                    onOpenLocationSheet = { showLocationSheet = true },
                    onToggleLanguage = { viewModel.toggleLanguage() },
                    onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                    onNavigateTab = { targetRoute ->
                      if (targetRoute == Routes.TASBEEH || targetRoute == Routes.DUAS_KALIMAS) {
                        navController.navigate(targetRoute)
                      } else {
                        navigateToTab(targetRoute)
                      }
                    },
                    onTogglePrayerBell = { viewModel.togglePrayerNotification(it) },
                    onEnableLiveLocation = { handleToggleLiveLocation(true) },
                  )
                }
                composable(Routes.PRAYERS) {
                  PrayerTimesScreen(
                    state = state,
                    strings = strings,
                    onOpenLocationSheet = { showLocationSheet = true },
                    onOpenSettings = { navController.navigate(Routes.SETTINGS) },
                    onShiftDay = { viewModel.shiftSelectedDay(it) },
                    onResetDay = { viewModel.resetSelectedDay() },
                    onTogglePrayerBell = { viewModel.togglePrayerNotification(it) },
                    onAdjustPrayerMinutes = { p, m -> viewModel.setPrayerAdjustment(p, m) },
                    onAdjustJamaatMinutes = { p, m -> viewModel.setJamaatDelay(p, m) },
                  )
                }
                composable(Routes.QIBLA) {
                  QiblaScreen(
                    state = state,
                    strings = strings,
                    onOpenLocationSheet = { showLocationSheet = true },
                  )
                }
                composable(Routes.RAMADAN) {
                  RamadanScreen(
                    state = state,
                    strings = strings,
                    onOpenLocationSheet = { showLocationSheet = true },
                    onToggleRamadanNotifications = { viewModel.setRamadanNotificationsEnabled(it) },
                    onOpenRozaDuas = {
                      navController.navigate("${Routes.DUAS_KALIMAS}?category=roza")
                    },
                  )
                }
                composable(Routes.CALENDAR) {
                  HijriCalendarScreen(
                    state = state,
                    strings = strings,
                    onAdjustHijriDays = { viewModel.setHijriAdjustment(it) },
                  )
                }
                composable(Routes.SETTINGS) {
                  SettingsScreen(
                    state = state,
                    strings = strings,
                    onBack = { navController.popBackStack() },
                    onSetLanguage = { viewModel.setLanguage(it) },
                    onSetThemeMode = { viewModel.setThemeMode(it) },
                    onOpenLocationSheet = { showLocationSheet = true },
                    onToggleLiveLocation = handleToggleLiveLocation,
                    onOpenCityManagement = { navController.navigate(Routes.CITY_MANAGEMENT) },
                    onSetCalculationMethod = { viewModel.setCalculationMethod(it) },
                    onSetAsrMethod = { viewModel.setAsrMethod(it) },
                    onTogglePrayerNotification = { viewModel.togglePrayerNotification(it) },
                    onSetNotificationMode = { viewModel.setNotificationMode(it) },
                    onSetReminderMinutes = { viewModel.setReminderMinutes(it) },
                    onTestNotification = { viewModel.sendTestNotification() },
                    onAdjustPrayerMinutes = { p, m -> viewModel.setPrayerAdjustment(p, m) },
                    onResetAdjustments = { viewModel.resetAdjustments() },
                    onOpenAbout = { navController.navigate(Routes.ABOUT) },
                  )
                }
                composable(Routes.CITY_MANAGEMENT) {
                  CityManagementScreen(
                    state = state,
                    strings = strings,
                    onBack = { navController.popBackStack() },
                    onSelectCity = { viewModel.selectCity(it) },
                    onAddCustomCity = { name, region, lat, lon, tz ->
                      viewModel.addCustomCity(name, region, lat, lon, tz)
                    },
                    onDeleteCustomCity = { viewModel.deleteCustomCity(it) },
                    onSetTimeZoneOverride = { viewModel.setTimeZoneOverride(it) },
                  )
                }
                composable(Routes.ABOUT) {
                  AboutScreen(
                    strings = strings,
                    onBack = { navController.popBackStack() },
                  )
                }
                composable(Routes.TASBEEH) {
                  TasbeehScreen(
                    state = state,
                    strings = strings,
                    onBack = { navController.popBackStack() },
                    onSelectTasbeeh = { viewModel.selectTasbeeh(it) },
                    onIncrement = { viewModel.incrementTasbeeh(it) },
                    onDecrement = { viewModel.decrementTasbeeh(it) },
                    onResetCurrent = { viewModel.resetCurrentTasbeeh(it) },
                    onClearTotal = { viewModel.clearTotalTasbeeh(it) },
                    onSetTarget = { viewModel.setTasbeehTarget(it) },
                    onToggleHaptic = { viewModel.setTasbeehHaptic(it) },
                    onAddCustomDhikr = { viewModel.addCustomTasbeeh(it) },
                  )
                }
                composable(
                  route = "${Routes.DUAS_KALIMAS}?category={category}",
                  arguments = listOf(
                    navArgument("category") {
                      type = NavType.StringType
                      nullable = true
                      defaultValue = null
                    },
                  ),
                ) { backStackEntry ->
                  val initialCategoryId = backStackEntry.arguments?.getString("category")
                  DuasKalimasScreen(
                    language = state.prefs.language,
                    strings = strings,
                    initialCategoryId = initialCategoryId,
                    onBack = { navController.popBackStack() },
                  )
                }
              }
            }
          }
        }

        if (showLocationSheet) {
          LocationPickerSheet(
            currentCity = state.prefs.location,
            customCities = state.prefs.customCities,
            isUrdu = isUrdu,
            isDetecting = state.isDetectingLocation,
            liveLocationEnabled = state.prefs.liveLocationEnabled,
            hasLocationPermission = state.hasLocationPermission,
            isDeviceLocationEnabled = state.isDeviceLocationEnabled,
            isLiveTrackingActive = state.isLiveTrackingActive,
            strings = strings,
            onDetectGps = {
              requestLocationDetection()
            },
            onToggleLiveLocation = handleToggleLiveLocation,
            onSelectCity = { viewModel.selectCity(it) },
            onOpenCityManagement = { navController.navigate(Routes.CITY_MANAGEMENT) },
            onDismiss = { showLocationSheet = false },
          )
        }

        if (showLocationRationale) {
          AlertDialog(
            onDismissRequest = { showLocationRationale = false },
            title = { Text(strings.locationPermissionTitle) },
            text = { Text(strings.locationPermissionBody) },
            confirmButton = {
              TextButton(onClick = { showLocationRationale = false }) {
                Text(strings.close)
              }
            },
          )
        }

        if (showNotificationRationale) {
          AlertDialog(
            onDismissRequest = { showNotificationRationale = false },
            title = { Text(strings.notificationPermissionTitle) },
            text = { Text(strings.notificationPermissionBody) },
            confirmButton = {
              TextButton(onClick = { showNotificationRationale = false }) {
                Text(strings.close)
              }
            },
          )
        }

        SplashOverlay(visible = showSplash, strings = strings)
        }
      }
    }
  }
}
