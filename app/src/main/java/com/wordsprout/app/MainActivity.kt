package com.wordsprout.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.wordsprout.app.ui.HandwritingScreen
import com.wordsprout.app.ui.HomeScreen
import com.wordsprout.app.ui.LibraryScreen
import com.wordsprout.app.ui.SentenceScreen
import com.wordsprout.app.ui.SettingsScreen
import com.wordsprout.app.ui.StudyScreen
import com.wordsprout.app.ui.theme.Cream
import com.wordsprout.app.ui.theme.LeafGreenDark
import com.wordsprout.app.ui.theme.LeafGreenLight
import com.wordsprout.app.ui.theme.SoftGray
import com.wordsprout.app.ui.theme.WordSproutTheme
import com.wordsprout.app.viewmodel.AppViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT),
        )
        setContent {
            WordSproutTheme {
                val vm: AppViewModel = viewModel()
                AppRoot(vm)
            }
        }
    }
}

@Composable
private fun AppRoot(vm: AppViewModel) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val route = backStackEntry?.destination?.route
    val wide = LocalConfiguration.current.screenWidthDp >= 840
    val showNav = route == "home" || route == "sentences" || route == "handwriting" || route == "library" || route == "settings"

    Scaffold(
        containerColor = Cream,
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
            if (!wide && showNav) {
                NavigationBar(containerColor = Color.White) {
                    NavigationBarItem(
                        selected = route == "home",
                        onClick = { navigateTo(navController, "home") },
                        icon = { Icon(Icons.Filled.Home, contentDescription = null) },
                        label = { Text("今日") },
                        colors = bottomItemColors(),
                    )
                    NavigationBarItem(
                        selected = route == "sentences",
                        onClick = { navigateTo(navController, "sentences") },
                        icon = { Text("💬", fontSize = 17.sp) },
                        label = { Text("对话") },
                        colors = bottomItemColors(),
                    )
                    NavigationBarItem(
                        selected = route == "handwriting",
                        onClick = { navigateTo(navController, "handwriting") },
                        icon = { Icon(Icons.Filled.Edit, contentDescription = null) },
                        label = { Text("手写") },
                        colors = bottomItemColors(),
                    )
                    NavigationBarItem(
                        selected = route == "library",
                        onClick = { navigateTo(navController, "library") },
                        icon = { Icon(Icons.AutoMirrored.Filled.List, contentDescription = null) },
                        label = { Text("词库") },
                        colors = bottomItemColors(),
                    )
                    NavigationBarItem(
                        selected = route == "settings",
                        onClick = { navigateTo(navController, "settings") },
                        icon = { Icon(Icons.Filled.Settings, contentDescription = null) },
                        label = { Text("设置") },
                        colors = bottomItemColors(),
                    )
                }
            }
        },
    ) { padding ->
        Row(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize(),
        ) {
            if (wide && showNav) {
                NavigationRail(
                    containerColor = Color.White,
                    header = {
                        Text(
                            "🌱",
                            fontSize = 26.sp,
                            modifier = Modifier.padding(vertical = 18.dp),
                        )
                    },
                ) {
                    NavigationRailItem(
                        selected = route == "home",
                        onClick = { navigateTo(navController, "home") },
                        icon = { Icon(Icons.Filled.Home, contentDescription = null) },
                        label = { Text("今日", fontSize = 12.sp) },
                        colors = railItemColors(),
                    )
                    NavigationRailItem(
                        selected = route == "sentences",
                        onClick = { navigateTo(navController, "sentences") },
                        icon = { Text("💬", fontSize = 20.sp) },
                        label = { Text("对话", fontSize = 12.sp) },
                        colors = railItemColors(),
                    )
                    NavigationRailItem(
                        selected = route == "handwriting",
                        onClick = { navigateTo(navController, "handwriting") },
                        icon = { Icon(Icons.Filled.Edit, contentDescription = null) },
                        label = { Text("手写", fontSize = 12.sp) },
                        colors = railItemColors(),
                    )
                    NavigationRailItem(
                        selected = route == "library",
                        onClick = { navigateTo(navController, "library") },
                        icon = { Icon(Icons.AutoMirrored.Filled.List, contentDescription = null) },
                        label = { Text("词库", fontSize = 12.sp) },
                        colors = railItemColors(),
                    )
                    NavigationRailItem(
                        selected = route == "settings",
                        onClick = { navigateTo(navController, "settings") },
                        icon = { Icon(Icons.Filled.Settings, contentDescription = null) },
                        label = { Text("设置", fontSize = 12.sp) },
                        colors = railItemColors(),
                    )
                }
            }
            NavHost(
                navController = navController,
                startDestination = "home",
                modifier = Modifier.weight(1f),
            ) {
                composable("home") {
                    HomeScreen(
                        vm = vm,
                        onStart = {
                            if (vm.startStudy()) {
                                navController.navigate("study")
                            }
                        },
                        onHandwriting = { navController.navigate("handwriting") },
                    )
                }
                composable("handwriting") { HandwritingScreen(vm) }
                composable("sentences") { SentenceScreen(vm) }
                composable("library") { LibraryScreen(vm) }
                composable("settings") { SettingsScreen(vm) }
                composable("study") {
                    StudyScreen(vm) { navController.popBackStack() }
                }
            }
        }
    }
}

@Composable
private fun bottomItemColors() = NavigationBarItemDefaults.colors(
    selectedIconColor = LeafGreenDark,
    selectedTextColor = LeafGreenDark,
    indicatorColor = LeafGreenLight,
    unselectedIconColor = SoftGray,
    unselectedTextColor = SoftGray,
)

@Composable
private fun railItemColors() = NavigationRailItemDefaults.colors(
    selectedIconColor = LeafGreenDark,
    selectedTextColor = LeafGreenDark,
    indicatorColor = LeafGreenLight,
    unselectedIconColor = SoftGray,
    unselectedTextColor = SoftGray,
)

private fun navigateTo(navController: NavHostController, route: String) {
    navController.navigate(route) {
        popUpTo(navController.graph.findStartDestination().id) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
