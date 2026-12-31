package com.fakenotify.studio.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.fakenotify.studio.data.NotifData
import com.fakenotify.studio.data.Storage
import com.fakenotify.studio.notify.NotificationHelper
import kotlinx.coroutines.launch

object Routes {
    const val HOME = "home"
    const val CREATE = "create"
    const val PREVIEW = "preview"
    const val HISTORY = "history"
    const val TEMPLATES = "templates"
    const val SETTINGS = "settings"
    const val ABOUT = "about"
}

private data class NavItem(val route: String, val label: String, val icon: ImageVector)

@Composable
fun FakeNotifyApp() {
    val context = LocalContext.current
    val state = remember { AppState(context.applicationContext).also { it.refresh() } }
    val nav = rememberNavController()
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    var permissionGranted by remember { mutableStateOf(NotificationHelper.hasPermission(context)) }
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        permissionGranted = granted || NotificationHelper.hasPermission(context)
    }
    val requestPermission: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            NotificationHelper.openSystemSettings(context)
        }
    }

    LaunchedEffect(Unit) {
        if (!permissionGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    // Re-check permission and reload history when returning to the app.
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                permissionGranted = NotificationHelper.hasPermission(context)
                state.refresh()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    fun toast(msg: String) {
        scope.launch { snackbar.showSnackbar(msg) }
    }

    val send: (NotifData) -> Unit = { n ->
        if (!NotificationHelper.hasPermission(context)) {
            requestPermission()
            toast("Notification permission is required")
        } else {
            val ok = NotificationHelper.schedule(context, n)
            state.refresh()
            toast(
                when {
                    !ok -> "Could not send the notification"
                    n.delaySeconds > 0 -> "Scheduled in ${formatDelay(n.delaySeconds)}"
                    else -> "Notification sent ✓"
                }
            )
        }
    }

    val items = listOf(
        NavItem(Routes.HOME, "Home", Icons.Filled.Home),
        NavItem(Routes.CREATE, "Create", Icons.Filled.Add),
        NavItem(Routes.HISTORY, "History", Icons.AutoMirrored.Filled.List),
        NavItem(Routes.TEMPLATES, "Templates", Icons.Filled.Star),
        NavItem(Routes.SETTINGS, "Settings", Icons.Filled.Settings)
    )
    val backStack by nav.currentBackStackEntryAsState()
    val current = backStack?.destination?.route

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            NavigationBar(containerColor = Surface1) {
                items.forEach { item ->
                    NavigationBarItem(
                        selected = current == item.route,
                        onClick = {
                            nav.navigate(item.route) {
                                popUpTo(nav.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(item.icon, contentDescription = item.label) },
                        label = { Text(item.label, fontSize = 10.sp) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = Color.Black,
                            selectedTextColor = NeonGreen,
                            indicatorColor = NeonGreen,
                            unselectedIconColor = TextDim,
                            unselectedTextColor = TextDim
                        )
                    )
                }
            }
        }
    ) { padding ->
        NavHost(
            navController = nav,
            startDestination = Routes.HOME,
            modifier = Modifier.padding(padding),
            enterTransition = { fadeIn(tween(280)) + slideInHorizontally(tween(280)) { it / 10 } },
            exitTransition = { fadeOut(tween(200)) }
        ) {
            composable(Routes.HOME) {
                HomeScreen(
                    state = state,
                    permissionGranted = permissionGranted,
                    onRequestPermission = requestPermission,
                    onNavigate = { nav.navigate(it) }
                )
            }
            composable(Routes.CREATE) {
                CreateScreen(
                    state = state,
                    onPreview = { nav.navigate(Routes.PREVIEW) },
                    onSend = { send(state.draft()) },
                    onSaveTemplate = { name ->
                        Storage.saveTemplate(context, state.draft(name))
                        state.refresh()
                        toast("Template saved")
                    }
                )
            }
            composable(Routes.PREVIEW) {
                PreviewScreen(
                    state = state,
                    onBack = { nav.popBackStack() },
                    onSend = { send(state.draft()) }
                )
            }
            composable(Routes.HISTORY) {
                HistoryScreen(
                    state = state,
                    onResend = { n -> send(n.copy(id = System.currentTimeMillis(), delaySeconds = 0)) },
                    onClear = {
                        Storage.clearHistory(context)
                        state.refresh()
                    }
                )
            }
            composable(Routes.TEMPLATES) {
                TemplatesScreen(
                    state = state,
                    onUse = { n ->
                        state.load(n)
                        nav.navigate(Routes.CREATE)
                    },
                    onSend = { n -> send(n.copy(id = System.currentTimeMillis())) },
                    onDelete = { n ->
                        Storage.deleteTemplate(context, n.id)
                        state.refresh()
                        toast("Template deleted")
                    }
                )
            }
            composable(Routes.SETTINGS) {
                SettingsScreen(
                    permissionGranted = permissionGranted,
                    onRequestPermission = requestPermission,
                    onOpenSystemSettings = { NotificationHelper.openSystemSettings(context) },
                    onCancelScheduled = {
                        NotificationHelper.cancelScheduled(context)
                        toast("Scheduled notifications cancelled")
                    },
                    onClearHistory = {
                        Storage.clearHistory(context)
                        state.refresh()
                        toast("History cleared")
                    },
                    onAbout = { nav.navigate(Routes.ABOUT) }
                )
            }
            composable(Routes.ABOUT) {
                AboutScreen(onBack = { nav.popBackStack() })
            }
        }
    }
}

fun formatDelay(seconds: Int): String = when {
    seconds <= 0 -> "Now"
    seconds < 60 -> "${seconds}s"
    seconds < 3600 -> "${seconds / 60} min"
    else -> "${seconds / 3600} h"
}
