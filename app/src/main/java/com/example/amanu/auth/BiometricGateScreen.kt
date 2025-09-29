package com.example.amanu.auth

import androidx.compose.runtime.Composable
import com.example.amanu.biometric.BiometricLock

@Composable
fun BiometricGateScreen(onUnlocked: () -> Unit) {
    BiometricLock(
        title = "Desbloquea Amanu",
        subtitle = "Autentícate para continuar",
        onAuthenticated = onUnlocked,
        onCancelApp = null 
    )
}
