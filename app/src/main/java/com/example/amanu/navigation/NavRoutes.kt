package com.example.amanu.navigation

sealed interface Route {
    val path: String
}

data object Splash : Route { override val path = "splash" }
data object Onboarding : Route { override val path = "onboarding" }
data object BiometricGate : Route { override val path = "biometric" }
data object Home : Route { override val path = "home" }
data object Settings : Route { override val path = "settings" }
data object Keyword : Route { override val path = "keyword" }
data object Permissions : Route { override val path = "permissions" }


