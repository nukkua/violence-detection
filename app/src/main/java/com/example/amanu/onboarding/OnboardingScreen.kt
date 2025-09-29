@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package com.example.amanu.onboarding

import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.amanu.data.UserPrefs
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId

import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.DropdownMenuItem


@Composable
fun OnboardingScreen(onFinished: () -> Unit) {
    val vm: RegistrationViewModel = viewModel()
    val ui by vm.ui.collectAsState()
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()



    val maxWidth = 560.dp

    Scaffold(topBar = {
        CenterAlignedTopAppBar(title = { Text("Registro (Onboarding)") })
    }) { padding ->
        Box(
            modifier = Modifier
            .fillMaxSize()
            .padding(padding),
            contentAlignment = Alignment.TopCenter
        ){
            Column(
                modifier = Modifier
                .padding(16.dp)
                .widthIn(max = 560.dp)
                .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Nombre completo
                OutlinedTextField(
                    value = ui.nombreCompleto,
                    onValueChange = vm::updateNombre,
                    label = { Text("Nombre completo") },
                    isError = ui.errNombre != null,
                    supportingText = { ui.errNombre?.let { Text(it) } },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next
                    )
                )

                // CI
                OutlinedTextField(
                    value = ui.numeroCarnet,
                    onValueChange = vm::updateCarnet,
                    label = { Text("Número de carnet de identidad") },
                    isError = ui.errCarnet != null,
                    supportingText = { ui.errCarnet?.let { Text(it) } },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(
                        keyboardType = KeyboardType.Number,
                        imeAction = ImeAction.Next
                    )
                )

                // Fecha de nacimiento
                var showDate by remember { mutableStateOf(false) }
                val datePickerState = rememberDatePickerState()
                if (showDate) {
                    DatePickerDialog(
                        onDismissRequest = { showDate = false },
                        confirmButton = {
                            TextButton(onClick = {
                                val millis = datePickerState.selectedDateMillis
                                if (millis != null) {
                                    val local = Instant.ofEpochMilli(millis)
                                    .atZone(ZoneId.systemDefault())
                                    .toLocalDate()
                                    vm.updateFecha(local.toString())
                                }
                                showDate = false
                            }) { Text("OK") }
                        },
                        dismissButton = { TextButton(onClick = { showDate = false }) { Text("Cancelar") } }
                    ) {
                        DatePicker(state = datePickerState)
                    }
                }

                OutlinedTextField(
                    value = ui.fechaNacimiento,
                    onValueChange = {},
                    label = { Text("Fecha de nacimiento (YYYY-MM-DD)") },
                    isError = ui.errFecha != null,
                    supportingText = { ui.errFecha?.let { Text(it) } },
                    singleLine = true,
                    readOnly = true,
                    trailingIcon = {
                        IconButton(onClick = { showDate = true }) {
                            Icon(Icons.Filled.CalendarToday, contentDescription = null)
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                )

                // Lugar de nacimiento
                val departamentos = listOf(
                    "La Paz", "Cochabamba", "Santa Cruz", "Oruro", "Potosí",
                    "Chuquisaca", "Tarija", "Beni", "Pando"
                )
                var expandedLugar by remember { mutableStateOf(false) }
                ExposedDropdownMenuBox(
                    expanded = expandedLugar,
                    onExpandedChange = { expandedLugar = !expandedLugar }
                ) {
                    OutlinedTextField(
                        modifier = Modifier.menuAnchor().fillMaxWidth(),
                        value = ui.lugarNacimiento,
                        onValueChange = {}, 
                        readOnly = true,
                        label = { Text("Lugar de nacimiento") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expandedLugar) },
                        isError = ui.errLugar != null,
                        supportingText = { ui.errLugar?.let { Text(it) } }
                    )
                    ExposedDropdownMenu(
                        expanded = expandedLugar,
                        onDismissRequest = { expandedLugar = false }
                    ) {
                        departamentos.forEach { dpto ->
                            DropdownMenuItem(
                                text = { Text(dpto) },
                                onClick = {
                                    vm.updateLugar(dpto) // ya tienes este método
                                    expandedLugar = false
                                }
                            )
                        }
                    }
                }

                val estados = listOf("Soltero/a", "Casado/a", "Unión libre", "Divorciado/a", "Viudo/a")
                var expanded by remember { mutableStateOf(false) }
                ExposedDropdownMenuBox(expanded = expanded, onExpandedChange = { expanded = !expanded }) {
                    OutlinedTextField(
                        modifier = Modifier.menuAnchor().fillMaxWidth(),
                        value = ui.estadoCivil,
                        onValueChange = {},
                        readOnly = true,
                        label = { Text("Estado civil") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded) },
                        isError = ui.errEstado != null,
                        supportingText = { ui.errEstado?.let { Text(it) } }
                    )
                    ExposedDropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                        estados.forEach { option ->
                            DropdownMenuItem(text = { Text(option) }, onClick = {
                                vm.updateEstado(option)
                                expanded = false
                            })
                        }
                    }
                }

                val generosUi = listOf("Mujer", "Hombre", "No especificado")
                var expandedGenero by remember { mutableStateOf(false) }
                ExposedDropdownMenuBox(
                    expanded = expandedGenero,
                    onExpandedChange = { expandedGenero = !expandedGenero }
                ) {
                    OutlinedTextField(
                        modifier = Modifier.menuAnchor().fillMaxWidth(),
                        value = ui.genero,
                        onValueChange = {}, // readOnly; se elige del menú
                        readOnly = true,
                        label = { Text("Género") },
                        trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expandedGenero) },
                        isError = ui.errGenero != null,
                        supportingText = { ui.errGenero?.let { Text(it) } }
                    )
                    ExposedDropdownMenu(
                        expanded = expandedGenero,
                        onDismissRequest = { expandedGenero = false }
                    ) {
                        generosUi.forEach { g ->
                            DropdownMenuItem(
                                text = { Text(g) },
                                onClick = {
                                    vm.updateGenero(g)
                                    expandedGenero = false
                                }
                            )
                        }
                    }
                }

                // Profesión/ocupación
                OutlinedTextField(
                    value = ui.profesion,
                    onValueChange = vm::updateProfesion,
                    label = { Text("Profesión / ocupación") },
                    isError = ui.errProfesion != null,
                    supportingText = { ui.errProfesion?.let { Text(it) } },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Words,
                        imeAction = ImeAction.Next
                    )
                )

                // Domicilio
                OutlinedTextField(
                    value = ui.domicilio,
                    onValueChange = vm::updateDomicilio,
                    label = { Text("Domicilio") },
                    isError = ui.errDomicilio != null,
                    supportingText = { ui.errDomicilio?.let { Text(it) } },
                    modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(
                        capitalization = KeyboardCapitalization.Sentences,
                        imeAction = ImeAction.Done
                    ),
                    minLines = 2,
                    maxLines = 4
                )

                if (ui.error != null) {
                    Text(ui.error!!, color = MaterialTheme.colorScheme.error)
                }

                Button(
                    enabled = !ui.loading,
                    onClick = {
                        vm.submit { profile ->
                            scope.launch {
                                val prefs = UserPrefs(ctx)
                                prefs.saveUserProfile(profile)
                                prefs.setOnboardingDone(true)
                                onFinished()
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth().height(56.dp)
                ) {
                    if (ui.loading) {
                        CircularProgressIndicator(Modifier.size(20.dp))
                        Spacer(Modifier.width(12.dp))
                    }
                    Text(if (ui.loading) "Registrando…" else "Crear cuenta y continuar")
                }

                Spacer(Modifier.height(12.dp))
            }
        }
    }
}
