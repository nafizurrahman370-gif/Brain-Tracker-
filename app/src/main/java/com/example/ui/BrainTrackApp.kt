package com.example.ui

import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.AppContainer
import com.example.data.remote.GoogleAuthHelper
import com.example.data.remote.authStateFlow
import com.example.domain.model.BrainStage
import com.example.ui.screens.BrainEvolutionDialog
import com.example.ui.screens.BrainTrackSplashScreen
import com.example.ui.screens.FriendsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.OnboardingScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StatisticsScreen
import com.example.ui.screens.TrackerScreen
import com.example.ui.theme.BrainTrackMono
import com.example.ui.theme.BrainTrackTheme
import com.example.ui.viewmodel.MainViewModel
import com.example.ui.viewmodel.SocialViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.delay

object BrainTrackRoutes {
    const val ROUTE_HOME = "home"
    const val ROUTE_TRACKER = "tracker"
    const val ROUTE_STATISTICS = "statistics"
    const val ROUTE_FRIENDS = "friends"
    const val ROUTE_SETTINGS = "settings"
}

enum class BrainTrackDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    HOME(BrainTrackRoutes.ROUTE_HOME, "Home", Icons.Rounded.Home, Icons.Outlined.Home, "nav_home"),
    TRACKER(BrainTrackRoutes.ROUTE_TRACKER, "Tracker", Icons.Rounded.TrackChanges, Icons.Outlined.TrackChanges, "nav_tracker"),
    STATISTICS(BrainTrackRoutes.ROUTE_STATISTICS, "Statistics", Icons.Rounded.BarChart, Icons.Outlined.BarChart, "nav_statistics"),
    FRIENDS(BrainTrackRoutes.ROUTE_FRIENDS, "Friends", Icons.Rounded.Group, Icons.Outlined.Group, "nav_friends"),
    SETTINGS(BrainTrackRoutes.ROUTE_SETTINGS, "Settings", Icons.Rounded.Settings, Icons.Outlined.Settings, "nav_settings")
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BrainTrackApp(
    container: AppContainer,
    skipSplashForTest: Boolean = false
) {
    val mainViewModel: MainViewModel = viewModel(
        factory = MainViewModel.factory(container)
    )
    val settings by mainViewModel.settings.collectAsStateWithLifecycle()
    val dashboard by mainViewModel.dashboard.collectAsStateWithLifecycle()
    val permissionState by mainViewModel.permissionState.collectAsStateWithLifecycle()
    val focusTimer by mainViewModel.focusTimer.collectAsStateWithLifecycle()
    val statusBanner by mainViewModel.statusBanner.collectAsStateWithLifecycle()
    val availablePlans by mainViewModel.availablePlans.collectAsStateWithLifecycle()

    val currentUser by Firebase.auth.authStateFlow()
        .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

    var showSplash by remember { mutableStateOf(!skipSplashForTest) }
    var showQuickFocusSheet by remember { mutableStateOf(false) }
    var showBrainEvolutionDialog by remember { mutableStateOf(false) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        if (!skipSplashForTest) {
            delay(1000L)
            showSplash = false
        }
    }

    LaunchedEffect(statusBanner) {
        val msg = statusBanner
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            mainViewModel.clearBanner()
        }
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        mainViewModel.refreshPermissionState()
        mainViewModel.refreshUsageStats()
    }

    fun openUsageAccessSettings() {
        runCatching {
            context.startActivity(container.usageStatsTracker.createUsageAccessSettingsIntent())
        }
    }

    fun shareCsvReport() {
        mainViewModel.exportCsvReport { uri ->
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/csv"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "BrainTrack Wellbeing Report")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(shareIntent, "Export BrainTrack Report"))
        }
    }

    BrainTrackTheme(
        darkTheme = settings.darkModeEnabled,
        followSystemTheme = settings.followSystemTheme
    ) {
        when {
            showSplash -> BrainTrackSplashScreen()
            !settings.onboardingCompleted -> OnboardingScreen(
                onComplete = { targetMin -> mainViewModel.completeOnboarding(targetMin) }
            )
            else -> {
                val navController = rememberNavController()
                val backStackEntry by navController.currentBackStackEntryAsState()
                val currentRoute = backStackEntry?.destination?.route ?: BrainTrackRoutes.ROUTE_HOME

                fun navigateToTab(route: String) {
                    navController.navigate(route) {
                        popUpTo(navController.graph.findStartDestination().id) {
                            saveState = true
                        }
                        launchSingleTop = true
                        restoreState = true
                    }
                }

                BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                    val useNavRail = maxWidth >= 600.dp

                    Scaffold(
                        modifier = Modifier.fillMaxSize(),
                        contentWindowInsets = WindowInsets.safeDrawing,
                        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                        bottomBar = {
                            if (!useNavRail) {
                                NavigationBar(
                                    modifier = Modifier.windowInsetsPadding(WindowInsets.navigationBars)
                                ) {
                                    BrainTrackDestination.entries.forEach { dest ->
                                        val selected = currentRoute == dest.route
                                        NavigationBarItem(
                                            selected = selected,
                                            onClick = { navigateToTab(dest.route) },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                    contentDescription = dest.label
                                                )
                                            },
                                            label = { Text(dest.label, maxLines = 1) },
                                            modifier = Modifier.testTag(dest.testTag)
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
                            if (useNavRail) {
                                NavigationRail(modifier = Modifier.fillMaxHeight()) {
                                    BrainTrackDestination.entries.forEach { dest ->
                                        val selected = currentRoute == dest.route
                                        NavigationRailItem(
                                            selected = selected,
                                            onClick = { navigateToTab(dest.route) },
                                            icon = {
                                                Icon(
                                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                                    contentDescription = dest.label
                                                )
                                            },
                                            label = { Text(dest.label) },
                                            modifier = Modifier.testTag(dest.testTag)
                                        )
                                    }
                                }
                            }

                            NavHost(
                                navController = navController,
                                startDestination = BrainTrackRoutes.ROUTE_HOME,
                                modifier = Modifier.weight(1f)
                            ) {
                                composable(BrainTrackRoutes.ROUTE_HOME) {
                                    HomeScreen(
                                        dashboard = dashboard,
                                        trackingActive = settings.trackingActive,
                                        permissionState = permissionState,
                                        focusTimer = focusTimer,
                                        onToggleTracking = { mainViewModel.toggleTracking(it) },
                                        onRefreshUsage = { mainViewModel.refreshUsageStats() },
                                        onGrantUsageAccess = { openUsageAccessSettings() },
                                        onQuickFocusClick = { showQuickFocusSheet = true },
                                        onQuickAddReel = { platformId, delta ->
                                            mainViewModel.incrementManualReel(platformId, delta)
                                        },
                                        onOpenBrainDetails = { showBrainEvolutionDialog = true }
                                    )
                                }
                                composable(BrainTrackRoutes.ROUTE_TRACKER) {
                                    TrackerScreen(
                                        dashboard = dashboard,
                                        permissionState = permissionState,
                                        focusTimer = focusTimer,
                                        onGrantUsageAccess = { openUsageAccessSettings() },
                                        onSyncNow = { mainViewModel.refreshUsageStats() },
                                        onIncrementReel = { id, delta -> mainViewModel.incrementManualReel(id, delta) },
                                        onUpdateTrackedApp = { pkg, sel, limit, restrict ->
                                            mainViewModel.updateTrackedApp(pkg, sel, limit, restrict)
                                        },
                                        onUpdateDailyGoal = { overall, reels, focus, warn, brk ->
                                            mainViewModel.updateDailyGoal(overall, reels, focus, warn, brk)
                                        },
                                        onStartFocus = { mins, lbl -> mainViewModel.startFocusTimer(mins, lbl) },
                                        onStopFocus = { save -> mainViewModel.stopFocusTimer(save) }
                                    )
                                }
                                composable(BrainTrackRoutes.ROUTE_STATISTICS) {
                                    StatisticsScreen(
                                        dashboard = dashboard,
                                        onExportCsv = { shareCsvReport() },
                                        onOpenProInfo = { navigateToTab(BrainTrackRoutes.ROUTE_SETTINGS) }
                                    )
                                }
                                composable(BrainTrackRoutes.ROUTE_FRIENDS) {
                                    val user = currentUser
                                    if (user == null) {
                                        FriendsScreen(
                                            currentUser = null,
                                            dashboard = dashboard,
                                            socialSharingEnabled = settings.socialSharingEnabled,
                                            onToggleSocialSharing = { mainViewModel.setSocialSharing(it) },
                                            socialViewModel = null
                                        )
                                    } else {
                                        val uid = user.uid
                                        key(uid) {
                                            val socialViewModel: SocialViewModel = viewModel(
                                                key = uid,
                                                factory = viewModelFactory {
                                                    initializer {
                                                        SocialViewModel(
                                                            syncRepository = container.firestoreSyncRepository,
                                                            currentUserId = uid
                                                        )
                                                    }
                                                }
                                            )
                                            FriendsScreen(
                                                currentUser = user,
                                                dashboard = dashboard,
                                                socialSharingEnabled = settings.socialSharingEnabled,
                                                onToggleSocialSharing = { mainViewModel.setSocialSharing(it) },
                                                socialViewModel = socialViewModel
                                            )
                                        }
                                    }
                                }
                                composable(BrainTrackRoutes.ROUTE_SETTINGS) {
                                    val user = currentUser
                                    val socialVmForDelete: SocialViewModel? = if (user != null) {
                                        val uid = user.uid
                                        viewModel(
                                            key = "settings_$uid",
                                            factory = viewModelFactory {
                                                initializer {
                                                    SocialViewModel(
                                                        syncRepository = container.firestoreSyncRepository,
                                                        currentUserId = uid
                                                    )
                                                }
                                            }
                                        )
                                    } else {
                                        null
                                    }

                                    SettingsScreen(
                                        settings = settings,
                                        dashboard = dashboard,
                                        permissionState = permissionState,
                                        currentUser = user,
                                        availablePlans = availablePlans,
                                        onDarkModeChange = { mainViewModel.setDarkMode(it) },
                                        onFollowSystemChange = { mainViewModel.setFollowSystemTheme(it) },
                                        onLanguageChange = { mainViewModel.setLanguage(it) },
                                        onGrantUsageAccess = { openUsageAccessSettings() },
                                        onOpenTrackerSettings = { navigateToTab(BrainTrackRoutes.ROUTE_TRACKER) },
                                        onUpdateNotificationPrefs = { mainViewModel.updateNotificationPrefs(it) },
                                        onExportData = { shareCsvReport() },
                                        onSignOut = {
                                            val cm = CredentialManager.create(context)
                                            GoogleAuthHelper.signOut(cm, scope)
                                        },
                                        onDeleteAllData = {
                                            if (socialVmForDelete != null) {
                                                socialVmForDelete.deleteCloudData {
                                                    val cm = CredentialManager.create(context)
                                                    GoogleAuthHelper.signOut(cm, scope) {
                                                        mainViewModel.deleteAllLocalData {}
                                                    }
                                                }
                                            } else {
                                                mainViewModel.deleteAllLocalData {}
                                            }
                                        }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (showQuickFocusSheet) {
            ModalBottomSheet(onDismissRequest = { showQuickFocusSheet = false }) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text("Quick Focus Session", style = MaterialTheme.typography.headlineSmall)
                    Spacer(modifier = Modifier.height(6.dp))
                    val mins = focusTimer.remainingSeconds / 60
                    val secs = focusTimer.remainingSeconds % 60
                    Text(
                        text = "%02d:%02d".format(mins, secs),
                        style = BrainTrackMono.MetricHero,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    if (focusTimer.isRunning) {
                        Button(
                            onClick = {
                                mainViewModel.stopFocusTimer(true)
                                showQuickFocusSheet = false
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.onErrorContainer
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.Stop, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Finish & Save Focus")
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            listOf(15, 25, 45).forEach { preset ->
                                FilledTonalButton(
                                    onClick = {
                                        mainViewModel.startFocusTimer(preset, "Quick Focus")
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("${preset}m")
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(24.dp))
                }
            }
        }

        if (showBrainEvolutionDialog) {
            val currentStage = BrainStage.fromLevel(dashboard.brainProgress?.stageLevel ?: 1)
            BrainEvolutionDialog(
                currentStage = currentStage,
                achievements = dashboard.achievements,
                onDismiss = { showBrainEvolutionDialog = false }
            )
        }
    }
}
