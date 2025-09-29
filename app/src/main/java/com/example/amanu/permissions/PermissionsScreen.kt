@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.example.amanu.permissions

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.ContactEmergency
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat


private enum class PermStatus { Granted, Denied, NeedsSettings }

private data class PermItem(
    val key: String,
    val title: String,
    val description: String,
    val required: Boolean,
    val icon: @Composable () -> Unit,
    val permissions: List<String>,   // vacío si se maneja por settings (ej: notifs < 33)
    val isNotificationsSettingsOnly: Boolean = false // true en notifs <33
)

@Composable
fun PermissionsScreen(
    onContinue: () -> Unit
) {
    val ctx = LocalContext.current
    val activity = ctx as? Activity

    // 🔑 record de si ya pedimos el permiso (para distinguir primer intento vs “no volver a preguntar”)
    val requested = remember { mutableStateMapOf<String, Boolean>() }

    // Definición de permisos
    val items = remember {
        buildList {
            add(
                PermItem(
                    key = "mic",
                    title = "Micrófono",
                    description = "Necesario para la palabra clave y la grabación durante una alerta.",
                    required = true,
                    icon = { Icon(Icons.Outlined.Mic, contentDescription = null) },
                    permissions = listOf(Manifest.permission.RECORD_AUDIO)
                )
            )
            add(
                PermItem(
                    key = "notifs",
                    title = "Notificaciones",
                    description = "Para mostrar alertas y mantener el servicio en primer plano visible.",
                    required = true,
                    icon = { Icon(Icons.Outlined.Notifications, contentDescription = null) },
                    permissions = if (Build.VERSION.SDK_INT >= 33)
                        listOf(Manifest.permission.POST_NOTIFICATIONS)
                    else emptyList(),
                    isNotificationsSettingsOnly = Build.VERSION.SDK_INT < 33
                )
            )
            add(
                PermItem(
                    key = "loc",
                    title = "Ubicación (precisa)",
                    description = "Adjunta tu ubicación a la alerta para asistencia más rápida.",
                    required = false,
                    icon = { Icon(Icons.Outlined.LocationOn, contentDescription = null) },
                    permissions = listOf(Manifest.permission.ACCESS_FINE_LOCATION)
                )
            )
            add(
                PermItem(
                    key = "contacts",
                    title = "Contactos",
                    description = "Para seleccionar contactos de emergencia.",
                    required = false,
                    icon = { Icon(Icons.Outlined.ContactEmergency, contentDescription = null) },
                    permissions = listOf(Manifest.permission.READ_CONTACTS)
                )
            )
        }
    }

    // Launcher genérico
    val multiLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        // Nada aquí: el estado se recalcula por abajo
    }

    fun statusFor(item: PermItem): PermStatus {
        // Notificaciones <33: no existe diálogo runtime → settings o nada
        if (item.isNotificationsSettingsOnly) {
            val enabled = NotificationManagerCompat.from(ctx).areNotificationsEnabled()
            return if (enabled) PermStatus.Granted else PermStatus.NeedsSettings
        }

        // Permisos normales (incluye notifs 33+)
        var allGranted = true
        var anyDeniedNoRationale = false
        item.permissions.forEach { p ->
            val granted = ContextCompat.checkSelfPermission(ctx, p) ==
                android.content.pm.PackageManager.PERMISSION_GRANTED
            if (!granted) {
                allGranted = false
                // Solo mostramos “Abrir ajustes” si YA lo pedimos y ahora no hay rationale (no volver a preguntar)
                val noRationale = activity != null && !ActivityCompat.shouldShowRequestPermissionRationale(activity, p)
                if (requested[item.key] == true && noRationale) {
                    anyDeniedNoRationale = true
                }
            }
        }
        return when {
            allGranted -> PermStatus.Granted
            anyDeniedNoRationale -> PermStatus.NeedsSettings
            else -> PermStatus.Denied
        }
    }

    fun requestFor(item: PermItem) {
        if (item.isNotificationsSettingsOnly) return // <33 no hay request inline
        if (item.permissions.isNotEmpty()) {
            requested[item.key] = true
            multiLauncher.launch(item.permissions.toTypedArray())
        }
    }

    fun openAppSettings() {
        val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", ctx.packageName, null)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        ctx.startActivity(intent)
    }

    fun openAppNotificationSettings() {
        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, ctx.packageName)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        ctx.startActivity(intent)
    }

    val allRequiredGranted = items.filter { it.required }.all { statusFor(it) == PermStatus.Granted }

    Scaffold(
        topBar = { CenterAlignedTopAppBar(title = { Text("Permisos") }) },
        contentWindowInsets = WindowInsets.safeDrawing,
        bottomBar = {
            Surface(tonalElevation = 2.dp) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.navigationBars)
                        .imePadding()
                        .padding(16.dp)
                ) {
                    Button(
                        onClick = onContinue,
                        enabled = allRequiredGranted,
                        modifier = Modifier.fillMaxWidth().height(56.dp)
                    ) {
                        Text(if (allRequiredGranted) "Continuar" else "Otorga los permisos requeridos")
                    }
                    if (!allRequiredGranted) {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Para continuar, concede al menos Micrófono y Notificaciones.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .consumeWindowInsets(padding)
                .padding(16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                "Gestiona los permisos aquí mismo. Si rechazas y marcas “no volver a preguntar”, te daremos la opción de abrir Ajustes.",
                style = MaterialTheme.typography.bodyMedium
            )

            items.forEach { item ->
                val st = statusFor(item)

                ElevatedCard(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            item.icon()
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(item.title, style = MaterialTheme.typography.titleMedium)
                                Text(item.description, style = MaterialTheme.typography.bodySmall)
                                if (item.required) {
                                    Spacer(Modifier.height(6.dp))
                                    AssistChip(onClick = {}, enabled = false, label = { Text("Requerido") })
                                }
                            }
                        }

                        when (st) {
                            PermStatus.Granted -> {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Concedido", color = MaterialTheme.colorScheme.primary)
                                }
                            }

                            PermStatus.Denied -> {
                                // 👉 Botón inline para pedir el permiso (no abre ajustes)
                                Button(
                                    onClick = { requestFor(item) },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Permitir")
                                    Spacer(Modifier.width(6.dp))
                                    Icon(Icons.Outlined.ChevronRight, contentDescription = null)
                                }

                                if (item.isNotificationsSettingsOnly) {
                                    // Caso especial notifs <33: no hay diálogo runtime → solo ajustes
                                    OutlinedButton(
                                        onClick = { openAppNotificationSettings() },
                                        modifier = Modifier.fillMaxWidth()
                                    ) { Text("Abrir ajustes de notificaciones") }
                                }
                            }

                            PermStatus.NeedsSettings -> {
                                // 👉 “Abrir ajustes” SOLITO en el card (no al final del row)
                                OutlinedButton(
                                    onClick = {
                                        if (item.isNotificationsSettingsOnly) openAppNotificationSettings()
                                        else openAppSettings()
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Abrir ajustes")
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(90.dp))
        }
    }
}
