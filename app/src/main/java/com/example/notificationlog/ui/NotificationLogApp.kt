package com.example.notificationlog.ui

import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.notificationlog.viewmodel.MainViewModel

@Composable
fun NotificationLogApp(mainViewModel: MainViewModel = viewModel()) {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = "main") {
        composable("main") {
            MainScreen(
                viewModel = mainViewModel,
                onOpenDetail = { id -> navController.navigate("detail/$id") },
                onOpenSettings = { navController.navigate("settings") }
            )
        }

        composable(
            route = "detail/{id}",
            arguments = listOf(navArgument("id") { type = NavType.IntType })
        ) { entry ->
            val id = entry.arguments?.getInt("id") ?: -1
            val item = mainViewModel.getItemById(id)
            DetailScreen(
                item = item,
                onBack = { navController.popBackStack() },
                onOpenImage = { file -> navController.navigate("image/${Uri.encode(file)}") },
                onDelete = { mainViewModel.deleteItem(it) }
            )
        }

        composable(
            route = "image/{file}",
            arguments = listOf(navArgument("file") { type = NavType.StringType })
        ) { entry ->
            val file = entry.arguments?.getString("file") ?: ""
            ImageScreen(
                fileName = file,
                onClose = { navController.popBackStack() }
            )
        }

        composable("settings") {
            SettingsScreen(
                themeMode = mainViewModel.themeMode,
                onThemeModeChange = { mainViewModel.updateThemeMode(it) },
                onBack = { navController.popBackStack() },
                onDataChanged = { mainViewModel.load() }
            )
        }
    }
}
