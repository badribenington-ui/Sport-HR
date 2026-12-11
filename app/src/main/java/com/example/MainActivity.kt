package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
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
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Map
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.example.data.model.SportType
import com.example.ui.components.BleScannerSheet
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.GoalsScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.LiveTrackingScreen
import com.example.ui.screens.MapScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StatisticsScreen
import com.example.ui.screens.WorkoutDetailScreen
import com.example.ui.theme.EmeraldContainer
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.SportBackground
import com.example.ui.theme.SportSurface
import com.example.ui.theme.SportTrackHRTheme
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.viewmodel.SportTrackViewModel
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable

@Serializable data object DashboardRoute
@Serializable data object MapRoute
@Serializable data object StatsRoute
@Serializable data object HistoryRoute
@Serializable data object GoalsRoute
@Serializable data object SettingsRoute
@Serializable data object LiveTrackingRoute
@Serializable data class WorkoutDetailRoute(val workoutId: Long)

private data class NavTab(
    val label: String,
    val icon: ImageVector,
    val route: Any
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                Color.Transparent.toArgb(),
                Color.Transparent.toArgb()
            ),
            navigationBarStyle = SystemBarStyle.light(
                SportSurface.toArgb(),
                SportSurface.toArgb()
            )
        )
        setContent {
            SportTrackHRTheme {
                SportTrackRoot()
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SportTrackRoot(
    viewModel: SportTrackViewModel = viewModel()
) {
    val context = LocalContext.current
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    val workouts by viewModel.workouts.collectAsStateWithLifecycle()
    val workoutsWithDetails by viewModel.workoutsWithDetails.collectAsStateWithLifecycle()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val summary by viewModel.dashboardSummary.collectAsStateWithLifecycle()
    val personalRecords by viewModel.personalRecords.collectAsStateWithLifecycle()
    val dailyBuckets by viewModel.dailyBuckets.collectAsStateWithLifecycle()
    val weeklyBuckets by viewModel.weeklyBuckets.collectAsStateWithLifecycle()
    val monthlyBuckets by viewModel.monthlyBuckets.collectAsStateWithLifecycle()
    val liveTracking by viewModel.liveTracking.collectAsStateWithLifecycle()
    val bleState by viewModel.bleState.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()

    var showBleSheet by remember { mutableStateOf(false) }
    var pendingStartSport by remember { mutableStateOf<SportType?>(null) }

    val workoutPermissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val fineGranted = results[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val coarseGranted = results[Manifest.permission.ACCESS_COARSE_LOCATION] == true ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED

        val targetSport = pendingStartSport
        pendingStartSport = null

        if (fineGranted || coarseGranted) {
            if (targetSport != null) {
                viewModel.startWorkout(targetSport)
                navController.navigate(LiveTrackingRoute) { launchSingleTop = true }
            }
        } else {
            coroutineScope.launch {
                snackbarHostState.showSnackbar("Izin GPS diperlukan untuk merekam rute dan jarak latihan.")
            }
        }
    }

    val blePermissionsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        viewModel.refreshBleEnvironment()
        val granted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            results[Manifest.permission.BLUETOOTH_SCAN] == true &&
                results[Manifest.permission.BLUETOOTH_CONNECT] == true
        } else {
            results[Manifest.permission.ACCESS_FINE_LOCATION] == true
        }

        if (granted) {
            viewModel.startBleScan()
        } else {
            coroutineScope.launch {
                snackbarHostState.showSnackbar("Izin Bluetooth (Nearby Devices) diperlukan untuk memindai Huawei Band 11.")
            }
        }
    }

    fun requestWorkoutStart(sportType: SportType) {
        val perms = mutableListOf(
            Manifest.permission.ACCESS_FINE_LOCATION,
            Manifest.permission.ACCESS_COARSE_LOCATION
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            perms.add(Manifest.permission.POST_NOTIFICATIONS)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            perms.add(Manifest.permission.BLUETOOTH_CONNECT)
        }

        val hasLocation = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        val needsNotif = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED

        if (hasLocation && !needsNotif) {
            viewModel.startWorkout(sportType)
            navController.navigate(LiveTrackingRoute) { launchSingleTop = true }
        } else {
            pendingStartSport = sportType
            workoutPermissionsLauncher.launch(perms.toTypedArray())
        }
    }

    fun requestBleScan() {
        val perms = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            arrayOf(Manifest.permission.BLUETOOTH_SCAN, Manifest.permission.BLUETOOTH_CONNECT)
        } else {
            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
        }
        val allGranted = perms.all {
            ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
        }
        if (allGranted) {
            viewModel.startBleScan()
        } else {
            blePermissionsLauncher.launch(perms)
        }
    }

    fun openAppDetailsSettings() {
        val intent = Intent(
            Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
            Uri.fromParts("package", context.packageName, null)
        )
        runCatching { context.startActivity(intent) }
    }

    fun openBatterySettings() {
        val batteryIntent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
        runCatching { context.startActivity(batteryIntent) }
            .onFailure { openAppDetailsSettings() }
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDest = navBackStackEntry?.destination

    val isFullScreenRoute = currentDest?.hasRoute<LiveTrackingRoute>() == true ||
        currentDest?.hasRoute<WorkoutDetailRoute>() == true

    val bottomTabs = remember {
        listOf(
            NavTab("Beranda", Icons.Rounded.Home, DashboardRoute),
            NavTab("Peta", Icons.Rounded.Map, MapRoute),
            NavTab("Statistik", Icons.Rounded.BarChart, StatsRoute),
            NavTab("Riwayat", Icons.Rounded.History, HistoryRoute),
            NavTab("Target", Icons.Rounded.Flag, GoalsRoute)
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            containerColor = SportBackground,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                if (!isFullScreenRoute) {
                    TopAppBar(
                        title = {
                            val titleText = when {
                                currentDest?.hasRoute<SettingsRoute>() == true -> "Pengaturan"
                                currentDest?.hasRoute<MapRoute>() == true -> "Peta Rute"
                                currentDest?.hasRoute<StatsRoute>() == true -> "Statistik"
                                currentDest?.hasRoute<HistoryRoute>() == true -> "Riwayat"
                                currentDest?.hasRoute<GoalsRoute>() == true -> "Target"
                                else -> "SportTrack HR"
                            }
                            Text(titleText, style = MaterialTheme.typography.titleLarge, color = TextPrimary)
                        },
                        actions = {
                            if (currentDest?.hasRoute<SettingsRoute>() != true) {
                                IconButton(
                                    onClick = {
                                        navController.navigate(SettingsRoute) { launchSingleTop = true }
                                    },
                                    modifier = Modifier.testTag("settings_nav_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Settings,
                                        contentDescription = "Pengaturan",
                                        tint = TextPrimary
                                    )
                                }
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = SportBackground,
                            titleContentColor = TextPrimary
                        )
                    )
                }
            },
            bottomBar = {
                if (!isFullScreenRoute && !useRail) {
                    NavigationBar(containerColor = SportSurface) {
                        bottomTabs.forEach { tab ->
                            val selected = currentDest?.hasRoute(tab.route::class) == true
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = EmeraldPrimary,
                                    selectedTextColor = EmeraldPrimary,
                                    indicatorColor = EmeraldContainer,
                                    unselectedIconColor = TextMuted,
                                    unselectedTextColor = TextMuted
                                )
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (!isFullScreenRoute && useRail) {
                    NavigationRail(containerColor = SportSurface) {
                        bottomTabs.forEach { tab ->
                            val selected = currentDest?.hasRoute(tab.route::class) == true
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    navController.navigate(tab.route) {
                                        popUpTo(navController.graph.findStartDestination().id) {
                                            saveState = true
                                        }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                icon = { Icon(tab.icon, contentDescription = tab.label) },
                                label = { Text(tab.label) }
                            )
                        }
                        NavigationRailItem(
                            selected = currentDest?.hasRoute<SettingsRoute>() == true,
                            onClick = {
                                navController.navigate(SettingsRoute) { launchSingleTop = true }
                            },
                            icon = { Icon(Icons.Rounded.Settings, contentDescription = "Pengaturan") },
                            label = { Text("Pengaturan") }
                        )
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    NavHost(
                        navController = navController,
                        startDestination = DashboardRoute
                    ) {
                        composable<DashboardRoute> {
                            DashboardScreen(
                                summary = summary,
                                settings = settings,
                                bleState = bleState,
                                liveTracking = liveTracking,
                                onStartWorkout = { sport -> requestWorkoutStart(sport) },
                                onOpenLiveTracking = {
                                    navController.navigate(LiveTrackingRoute) { launchSingleTop = true }
                                },
                                onOpenBleSheet = { showBleSheet = true },
                                onOpenGoals = {
                                    navController.navigate(GoalsRoute) { launchSingleTop = true }
                                },
                                onOpenBatterySettings = { openBatterySettings() },
                                onDismissHyperOsTip = { viewModel.dismissHyperOsTip() }
                            )
                        }

                        composable<MapRoute> {
                            MapScreen(
                                liveTracking = liveTracking,
                                workoutsWithDetails = workoutsWithDetails,
                                useOnlineTiles = settings.useOnlineMapTiles,
                                isOnline = isOnline
                            )
                        }

                        composable<StatsRoute> {
                            StatisticsScreen(
                                workouts = workouts,
                                personalRecords = personalRecords,
                                dailyBuckets = dailyBuckets,
                                weeklyBuckets = weeklyBuckets,
                                monthlyBuckets = monthlyBuckets,
                                onOpenWorkoutDetail = { id ->
                                    navController.navigate(WorkoutDetailRoute(id))
                                }
                            )
                        }

                        composable<HistoryRoute> {
                            HistoryScreen(
                                workouts = workouts,
                                onOpenWorkoutDetail = { id ->
                                    navController.navigate(WorkoutDetailRoute(id))
                                },
                                onDeleteWorkout = { id -> viewModel.deleteWorkout(id) }
                            )
                        }

                        composable<GoalsRoute> {
                            GoalsScreen(
                                summary = summary,
                                settings = settings,
                                onUpdateTargets = { w, m -> viewModel.updateTargets(w, m) },
                                onToggleGoalNotifications = { enabled ->
                                    viewModel.setGoalNotificationsEnabled(enabled)
                                }
                            )
                        }

                        composable<SettingsRoute> {
                            SettingsScreen(
                                settings = settings,
                                bleState = bleState,
                                onOpenBleSheet = { showBleSheet = true },
                                onDisconnectBle = { viewModel.disconnectBle(clearSaved = true) },
                                onToggleAutoReconnectBle = { viewModel.setAutoReconnectBle(it) },
                                onToggleKeepScreenOn = { viewModel.setKeepScreenOn(it) },
                                onToggleOnlineMap = { viewModel.setUseOnlineMapTiles(it) },
                                onOpenBatterySettings = { openBatterySettings() },
                                onOpenAppPermissions = { openAppDetailsSettings() }
                            )
                        }

                        composable<LiveTrackingRoute> {
                            LiveTrackingScreen(
                                liveState = liveTracking,
                                bleState = bleState,
                                keepScreenOn = settings.keepScreenOn,
                                useOnlineTiles = settings.useOnlineMapTiles,
                                isOnline = isOnline,
                                onBackToDashboard = {
                                    navController.popBackStack()
                                },
                                onPause = { viewModel.pauseWorkout() },
                                onResume = { viewModel.resumeWorkout() },
                                onStopAndSave = { notes ->
                                    viewModel.stopAndSaveWorkout(notes) { savedId ->
                                        navController.popBackStack()
                                        if (savedId != null) {
                                            navController.navigate(WorkoutDetailRoute(savedId))
                                        }
                                    }
                                },
                                onDiscard = {
                                    viewModel.discardWorkout()
                                    navController.popBackStack()
                                },
                                onOpenBleSheet = { showBleSheet = true },
                                onOpenFullMap = {
                                    navController.navigate(MapRoute) { launchSingleTop = true }
                                }
                            )
                        }

                        composable<WorkoutDetailRoute> { backStackEntry ->
                            val route = backStackEntry.toRoute<WorkoutDetailRoute>()
                            val detail by viewModel.observeWorkoutDetail(route.workoutId)
                                .collectAsStateWithLifecycle(initialValue = null)
                            WorkoutDetailScreen(
                                detail = detail,
                                useOnlineTiles = settings.useOnlineMapTiles,
                                isOnline = isOnline,
                                onBack = { navController.popBackStack() },
                                onDeleteWorkout = { id -> viewModel.deleteWorkout(id) }
                            )
                        }
                    }
                }
            }
        }
    }

    if (showBleSheet) {
        BleScannerSheet(
            bleState = bleState,
            onDismiss = {
                viewModel.stopBleScan()
                showBleSheet = false
            },
            onRequestPermissionsAndScan = { requestBleScan() },
            onStopScan = { viewModel.stopBleScan() },
            onConnectDevice = { device ->
                viewModel.connectBleDevice(device.address, device.name)
            },
            onDisconnect = {
                viewModel.disconnectBle(clearSaved = false)
            }
        )
    }
}
