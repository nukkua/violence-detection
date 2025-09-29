package com.example.amanu.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ChevronRight


import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.remember
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.platform.LocalContext
import com.example.amanu.data.UserPrefs

@Composable
fun SettingsScreen(
    onOpenKeyword: () -> Unit,
    onOpenPermissions: () -> Unit
) {   

    var listening by remember { mutableStateOf(false) }


    val ctx = LocalContext.current
    val prefs = remember { UserPrefs(ctx) }
    val wakeWord by prefs.wakeWord.collectAsState(initial = null)


    Column(Modifier.fillMaxSize().padding(24.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text("Ajustes", style = MaterialTheme.typography.headlineSmall)

        ListItem(
            headlineContent = { Text("Palabra clave") },
            supportingContent = { 
                Text("Configura la palabra de activación. Palabra Actual: $wakeWord")
            },
            trailingContent = { Icon(Icons.Default.Edit, contentDescription = null) },
            modifier = Modifier.clickable { onOpenKeyword() } 
        )

        HorizontalDivider()

        ListItem(
            headlineContent = { Text("Permisos") },
            supportingContent = { Text("Micrófono, notificaciones, ubicación, contactos") },
            trailingContent = { Icon(Icons.Default.ChevronRight, contentDescription = null) },
            modifier = Modifier.clickable { onOpenPermissions() } 
        )

        HorizontalDivider()

        ListItem(
            headlineContent = { Text("Conectar Telegram") },
            supportingContent = { Text("Empareja con el bot para alertas") },
            trailingContent = { Icon(Icons.Default.ChevronRight, contentDescription = null) }
        )
    }
}
