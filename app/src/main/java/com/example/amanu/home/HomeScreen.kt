package com.example.amanu.home

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.amanu.data.UserPrefs
import com.example.amanu.listening.ListeningBus
import com.example.amanu.listening.ListeningService

@Composable
fun HomeScreen(onOpenSettings: () -> Unit) {
    val ctx = LocalContext.current
    val prefs = remember { UserPrefs(ctx) }
    val profile by prefs.userProfile.collectAsState(initial = null)

    // estado real del service
    val isListening by ListeningBus.listening.collectAsState()

    // ---- permisos actuales (se re-evalúan al recomponer) ----
    val micGranted = ContextCompat.checkSelfPermission(
        ctx, Manifest.permission.RECORD_AUDIO
    ) == PackageManager.PERMISSION_GRANTED

    val notifsGranted = if (Build.VERSION.SDK_INT >= 33) {
        ContextCompat.checkSelfPermission(
            ctx, Manifest.permission.POST_NOTIFICATIONS
        ) == PackageManager.PERMISSION_GRANTED
    } else {
        NotificationManagerCompat.from(ctx).areNotificationsEnabled()
    }

    val locGranted = ContextCompat.checkSelfPermission(
        ctx, Manifest.permission.ACCESS_FINE_LOCATION
    ) == PackageManager.PERMISSION_GRANTED

    // Reglas: para ACTIVAR se requiere mic & notifs; para DETENER siempre permitir
    val canStart = micGranted && notifsGranted
    val buttonEnabled = if (isListening) true else canStart

    // Toggle del servicio (sin valores de retorno → Unit)
    val toggle: () -> Unit = {
        if (isListening) {
            ctx.stopService(Intent(ctx, ListeningService::class.java))
        } else {
            ContextCompat.startForegroundService(ctx, Intent(ctx, ListeningService::class.java))
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Amanu")
                        profile?.nombreCompleto?.takeIf { it.isNotBlank() }?.let { nombre ->
                            Text("Bienvenido, $nombre", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                },
                actions = {
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            painter = painterResource(id = android.R.drawable.ic_menu_preferences),
                            contentDescription = "Settings"
                        )
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                if (isListening) "Modo escucha: ACTIVADO" else "Modo escucha: APAGADO",
                style = MaterialTheme.typography.titleLarge
            )

            Spacer(Modifier.height(24.dp))

            // Botón principal
            FilledTonalButton(
                onClick = toggle,
                enabled = buttonEnabled,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(64.dp)
            ) {
                Text(if (isListening) "Detener" else "Activar Modo Escucha")
            }

            // Mensajes de requisito (solo si está deshabilitado para activar)
            if (!isListening && !canStart) {
                Spacer(Modifier.height(12.dp))
                ElevatedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Necesitas permisos para activar:", style = MaterialTheme.typography.titleSmall)
                        if (!micGranted) Text("• Micrófono no concedido", color = MaterialTheme.colorScheme.error)
                        if (!notifsGranted) Text("• Notificaciones desactivadas", color = MaterialTheme.colorScheme.error)
                        Spacer(Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = onOpenSettings,
                            modifier = Modifier.fillMaxWidth()
                        ) { Text("Revisar permisos") }
                    }
                }
            }

            // Advertencia de ubicación (opcional, no bloquea)
            if (!locGranted) {
                Spacer(Modifier.height(12.dp))
                AssistChip(
                    onClick = onOpenSettings,
                    label = { Text("Sugerencia: activa Ubicación para mejor asistencia") }
                )
            }
        }
    }
}
