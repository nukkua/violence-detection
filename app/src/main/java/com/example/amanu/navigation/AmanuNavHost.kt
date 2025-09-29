package com.example.amanu.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import com.example.amanu.splash.SplashScreen
import com.example.amanu.onboarding.OnboardingScreen
import com.example.amanu.auth.BiometricGateScreen
import com.example.amanu.home.HomeScreen
import com.example.amanu.settings.SettingsScreen
import com.example.amanu.keyword.KeywordSetupScreen
import com.example.amanu.permissions.PermissionsScreen


@Composable
fun AmanuNavHost(nav: NavHostController) {
    NavHost(navController = nav, startDestination = Splash.path) {
        composable(Splash.path) {
            SplashScreen(onNext = { next -> nav.navigate(next) { popUpTo(Splash.path) { inclusive = true } } }) 
        }
        composable(Onboarding.path) { OnboardingScreen(onFinished = { nav.navigate(BiometricGate.path) { popUpTo(Onboarding.path) { inclusive = true } } }) }
        composable(BiometricGate.path) { BiometricGateScreen(onUnlocked = { nav.navigate(Home.path) { popUpTo(BiometricGate.path) { inclusive = true } } }) }
        composable(Home.path) { HomeScreen(onOpenSettings = { nav.navigate(Settings.path) }) }
        composable(Settings.path) {
            SettingsScreen(
                onOpenKeyword = {nav.navigate(Keyword.path)},
                onOpenPermissions = {nav.navigate(Permissions.path)}
            ) 
        }
        composable(Keyword.path) {
            KeywordSetupScreen (
                onDone = { nav.popBackStack() }
            )
        }
        composable(Permissions.path) {
            PermissionsScreen(onContinue = { nav.popBackStack() }) 
        }

    }
}
