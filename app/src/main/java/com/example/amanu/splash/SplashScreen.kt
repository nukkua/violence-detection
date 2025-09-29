package com.example.amanu.splash

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.example.amanu.data.UserPrefs
import com.example.amanu.navigation.BiometricGate
import com.example.amanu.navigation.Onboarding
import kotlinx.coroutines.flow.first
import androidx.compose.ui.platform.LocalContext


@Composable
fun SplashScreen(onNext: (String) -> Unit) {
    val ctx = LocalContext.current
    LaunchedEffect(Unit) {
        val prefs = UserPrefs(ctx)
        val done = prefs.onboardingDone.first()
        onNext(if (done) BiometricGate.path else Onboarding.path)
    }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
    }
}
