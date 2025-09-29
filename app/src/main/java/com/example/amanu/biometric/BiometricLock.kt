package com.example.amanu.biometric

import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.Log
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_STRONG
import androidx.biometric.BiometricManager.Authenticators.BIOMETRIC_WEAK
import androidx.biometric.BiometricManager.Authenticators.DEVICE_CREDENTIAL
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity

private const val TAG = "BiometricLock"

// Configuración de autenticadores según API level
private fun getAuthenticators(): Int {
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        // Android 11+ soporta la combinación
        BIOMETRIC_STRONG or DEVICE_CREDENTIAL
    } else {
        // Android 10 y anteriores solo biométrica
        BIOMETRIC_WEAK
    }
}

private fun Context.findFragmentActivityOrNull(): FragmentActivity? {
    var ctx: Context? = this
    while (ctx is ContextWrapper) {
        if (ctx is FragmentActivity) return ctx
        ctx = ctx.baseContext
    }
    return null
}

@Composable
fun BiometricLock(
    title: String = "Desbloquea Amanu",
    subtitle: String = "Autentícate para continuar",
    onAuthenticated: () -> Unit,
    onCancelApp: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val activity = remember { context.findFragmentActivityOrNull() }
    val executor = remember { ContextCompat.getMainExecutor(context) }
    val handler = remember { Handler(Looper.getMainLooper()) }
    val authenticators = remember { getAuthenticators() }

    var errorMsg by remember { mutableStateOf<String?>(null) }
    var canAuth by remember { mutableStateOf(BiometricManager.BIOMETRIC_STATUS_UNKNOWN) }
    var isAuthenticating by remember { mutableStateOf(false) }

    // Verificar capacidades de autenticación
    LaunchedEffect(Unit) {
        try {
            canAuth = BiometricManager.from(context).canAuthenticate(authenticators)
            Log.d(TAG, "API Level: ${Build.VERSION.SDK_INT}, Authenticators: $authenticators, Result: $canAuth")
        } catch (e: Exception) {
            Log.e(TAG, "Error checking biometric capabilities", e)
            errorMsg = "Error al verificar capacidades biométricas: ${e.message}"
        }
    }

    fun launch() {
        if (activity == null) {
            errorMsg = "Error: MainActivity debe heredar de FragmentActivity."
            Log.e(TAG, "Activity is null or not FragmentActivity")
            return
        }

        if (isAuthenticating) {
            Log.d(TAG, "Already authenticating, ignoring launch request")
            return
        }

        try {
            isAuthenticating = true
            errorMsg = null

            val prompt = BiometricPrompt(
                activity, 
                executor, 
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                        Log.d(TAG, "Authentication succeeded")
                        isAuthenticating = false
                        onAuthenticated()
                    }

                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                        Log.e(TAG, "Authentication error: $errorCode - $errString")
                        isAuthenticating = false
                        
                        // No mostrar error si el usuario canceló
                        if (errorCode != BiometricPrompt.ERROR_USER_CANCELED && 
                            errorCode != BiometricPrompt.ERROR_NEGATIVE_BUTTON) {
                            errorMsg = errString.toString()
                        }
                    }

                    override fun onAuthenticationFailed() {
                        Log.w(TAG, "Authentication failed")
                        isAuthenticating = false
                        errorMsg = "Autenticación fallida. Intenta de nuevo."
                    }
                }
            )

            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                // Android 11+: Soporta biométrica + PIN/patrón
                BiometricPrompt.PromptInfo.Builder()
                    .setTitle(title)
                    .setSubtitle(subtitle)
                    .setAllowedAuthenticators(BIOMETRIC_STRONG or DEVICE_CREDENTIAL)
                    .build()
            } else {
                // Android 10 y anteriores: Solo biométrica con botón cancelar
                BiometricPrompt.PromptInfo.Builder()
                    .setTitle(title)
                    .setSubtitle(subtitle)
                    .setDescription("Usa tu huella dactilar o reconocimiento facial")
                    .setNegativeButtonText("Cancelar")
                    .setAllowedAuthenticators(BIOMETRIC_WEAK)
                    .build()
            }

            // Usar Handler para evitar "FragmentManager is already executing transactions"
            handler.post {
                try {
                    prompt.authenticate(info)
                    Log.d(TAG, "BiometricPrompt.authenticate called successfully")
                } catch (e: Exception) {
                    Log.e(TAG, "Error calling authenticate", e)
                    isAuthenticating = false
                    errorMsg = "Error al mostrar prompt: ${e.message}"
                }
            }

        } catch (e: Exception) {
            Log.e(TAG, "Error setting up biometric prompt", e)
            isAuthenticating = false
            errorMsg = "Error de configuración: ${e.message}"
        }
    }

    // Auto-lanzar solo si es posible autenticar
    LaunchedEffect(canAuth) {
        if (canAuth == BiometricManager.BIOMETRIC_SUCCESS && !isAuthenticating) {
            // Pequeño delay para asegurar que la UI esté lista
            handler.postDelayed({ launch() }, 300)
        }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                Text(
                    text = "🔒 Protección biométrica",
                    style = MaterialTheme.typography.headlineSmall,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        subtitle
                    } else {
                        "Usa tu huella dactilar o reconocimiento facial para continuar"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    textAlign = TextAlign.Center,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (isAuthenticating) {
                    CircularProgressIndicator()
                    Text(
                        text = "Autenticando...",
                        style = MaterialTheme.typography.bodySmall
                    )
                }

                errorMsg?.let { error ->
                    Card(
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.errorContainer
                        )
                    ) {
                        Text(
                            text = error,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.padding(12.dp),
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Button(
                        onClick = {
                            if (!isAuthenticating) {
                                launch()
                            }
                        },
                        modifier = Modifier.weight(1f),
                        enabled = !isAuthenticating && activity != null
                    ) {
                        Text("Autenticar")
                    }

                    if (canAuth == BiometricManager.BIOMETRIC_ERROR_NONE_ENROLLED) {
                        OutlinedButton(
                            onClick = {
                                val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                                    Intent(Settings.ACTION_BIOMETRIC_ENROLL).apply {
                                        putExtra(Settings.EXTRA_BIOMETRIC_AUTHENTICATORS_ALLOWED, 
                                                BIOMETRIC_STRONG or DEVICE_CREDENTIAL)
                                    }
                                } else {
                                    Intent(Settings.ACTION_SECURITY_SETTINGS)
                                }
                                intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                context.startActivity(intent)
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Configurar")
                        }
                    }
                }

                onCancelApp?.let { cancelAction ->
                    TextButton(onClick = cancelAction) {
                        Text("Salir de la app")
                    }
                }

                // Información de debug en modo desarrollo
                if (Log.isLoggable(TAG, Log.DEBUG)) {
                    Text(
                        text = "Debug: API ${Build.VERSION.SDK_INT}, canAuth=$canAuth, authenticators=$authenticators",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
