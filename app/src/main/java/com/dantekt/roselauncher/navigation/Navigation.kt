package com.dantekt.roselauncher.navigation

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.dantekt.roselauncher.router.main.MainScreen
import com.dantekt.roselauncher.router.splash.SplashScreen

@Composable
fun Navigation() {
    val navController = rememberNavController()
    CompositionLocalProvider(LocalNavHostController provides navController) {
        NavHost(
            navController = navController,
            startDestination = Destinations.Splash.name
        ) {
            composable(Destinations.Splash.name) {
                SplashScreen(
                    onFinished = {
                        navController.navigate(Destinations.MainScreen.name) {
                            popUpTo(Destinations.Splash.name) { inclusive = true }
                        }
                    }
                )
            }
            composable(Destinations.MainScreen.name) {
                MainScreen()
            }
        }
    }
}

val LocalNavHostController =
    staticCompositionLocalOf<NavHostController> { error("LocalNavHostController is not presented") }

enum class Destinations {
    Splash,
    MainScreen
}
