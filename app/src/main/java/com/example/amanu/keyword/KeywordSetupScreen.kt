@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.example.amanu.keyword

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel

import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.CardDefaults

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.consumeWindowInsets

@Composable
fun KeywordSetupScreen(
    onDone: () -> Unit
) {
    val vm: KeywordViewModel = viewModel()
    val ui by vm.ui.collectAsState()

    val suggestions = listOf(
        "Auxilio", "Luna Roja", "Ayuda", "Socorro",
        "Emergencia", "Matecito", "Código 22", "Vector"
    )

    Scaffold(
        topBar = { CenterAlignedTopAppBar(title = { Text("Palabra clave") }) },
        contentWindowInsets = WindowInsets.safeDrawing,   // 👈 respeta notch/barras
        bottomBar = {
            Surface(tonalElevation = 2.dp) {
                Column(
                    Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars) // 👈 arriba de la nav bar (gestos o 3 botones)
                    .imePadding()                                     // 👈 sube cuando aparece el teclado
                    .padding(16.dp)
                ) {
                    Button(
                        onClick = { vm.save(); if (vm.ui.value.saved) onDone() },
                        enabled = !ui.saving && ui.text.isNotBlank(),
                        modifier = Modifier.fillMaxWidth().height(56.dp)
                    ) {
                        if (ui.saving) {
                            CircularProgressIndicator(Modifier.size(20.dp))
                            Spacer(Modifier.width(12.dp))
                            Text("Guardando…")
                        } else {
                            Text("Guardar y continuar")
                        }
                    }
                    if (ui.saved) {
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.CheckCircle, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text("Palabra clave guardada")
                        }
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                "Elige una palabra o frase que, al decirla, active el modo de alerta.",
                style = MaterialTheme.typography.bodyMedium
            )

            OutlinedTextField(
                value = ui.text,
                onValueChange = vm::updateText,
                label = { Text("Tu palabra clave") },
                placeholder = { Text("Ej. \"Luna Roja\"") },
                isError = ui.error != null,
                supportingText = {
                    Text(ui.error ?: "${ui.text.trim().length}/24 caracteres")
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(
                    capitalization = KeyboardCapitalization.Words,
                    imeAction = ImeAction.Done
                ),
                modifier = Modifier.fillMaxWidth()
            )

            // Sugerencias (tap = autocompletar)
            Text("Sugerencias", style = MaterialTheme.typography.titleSmall)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                suggestions.forEach { s ->
                    SuggestionChip(
                        onClick = { vm.updateText(s) },
                        label = { Text(s) }
                    )
                }
            }

            // Tips UX
            ElevatedCard(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Consejos rápidos", style = MaterialTheme.typography.titleMedium)
                    AssistChip(onClick = {}, enabled = false, label = { Text("Fácil de pronunciar") })
                    AssistChip(onClick = {}, enabled = false, label = { Text("Poco común") })
                    AssistChip(onClick = {}, enabled = false, label = { Text("Corta (≤ 3 palabras)") })
                }
            }

            // Aviso legal
            ElevatedCard(Modifier.fillMaxWidth(), colors = CardDefaults.elevatedCardColors()) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.Top) {
                    Icon(Icons.Outlined.Info, contentDescription = null)
                    Spacer(Modifier.width(12.dp))
                    Text(
                        "Activar la palabra clave inicia acciones de seguridad que pueden incluir grabación y notificaciones. " +
                        "Úsala solo en emergencias. Verifica las leyes locales sobre grabación y privacidad. " +
                        "La responsabilidad del uso recae en el usuario.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            Spacer(Modifier.height(80.dp)) // espacio para el botón inferior
        }
    }
}

@Composable
private fun FlowRow(
    modifier: Modifier = Modifier,
    horizontalArrangement: Arrangement.Horizontal = Arrangement.spacedBy(8.dp),
    verticalArrangement: Arrangement.Vertical = Arrangement.spacedBy(8.dp),
    content: @Composable () -> Unit
) {
    // Para MVP, usamos un Column con Wrap simple
    Column(modifier, verticalArrangement = verticalArrangement) {
        Row(horizontalArrangement = horizontalArrangement) { content() }
    }
}

