package com.timeshtamp.app.navigation

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.timeshtamp.app.R
import com.timeshtamp.feature.batch.BatchScreen
import com.timeshtamp.feature.camera.CameraScreen
import com.timeshtamp.feature.gallery.GalleryScreen
import com.timeshtamp.feature.settings.SettingsScreen

sealed class TopRoute(val route: String) {
    data object Camera : TopRoute("camera")
    data object Gallery : TopRoute("gallery")
    data object Import : TopRoute("import")
    data object Settings : TopRoute("settings")
}

@Composable
fun TimeshtampNavHost() {
    val navController = rememberNavController()
    val items = listOf(
        TopRoute.Camera to Icons.Default.PhotoCamera,
        TopRoute.Gallery to Icons.Default.Collections,
        TopRoute.Import to Icons.Default.PhotoLibrary,
        TopRoute.Settings to Icons.Default.Settings,
    )

    Scaffold(
        bottomBar = {
            NavigationBar {
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentDestination = navBackStackEntry?.destination
                items.forEach { (route, icon) ->
                    NavigationBarItem(
                        icon = { Icon(icon, contentDescription = route.route) },
                        label = {
                            Text(
                                when (route) {
                                    TopRoute.Camera -> stringResource(R.string.nav_camera)
                                    TopRoute.Gallery -> stringResource(R.string.nav_gallery)
                                    TopRoute.Import -> stringResource(R.string.nav_import)
                                    TopRoute.Settings -> stringResource(R.string.nav_settings)
                                },
                            )
                        },
                        selected = currentDestination?.hierarchy?.any { it.route == route.route } == true,
                        onClick = {
                            navController.navigate(route.route) {
                                popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                    )
                }
            }
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = TopRoute.Camera.route,
            modifier = Modifier.padding(padding),
        ) {
            composable(TopRoute.Camera.route) { CameraScreen() }
            composable(TopRoute.Gallery.route) { GalleryScreen() }
            composable(TopRoute.Import.route) { BatchScreen() }
            composable(TopRoute.Settings.route) { SettingsScreen() }
        }
    }
}
