package com.example.amanu.onboarding
import android.util.Log

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.amanu.data.model.UserRegistrationRequest
import com.example.amanu.data.model.UserRegistrationResponse
import com.example.amanu.data.model.UserProfile
import com.example.amanu.network.NetworkModule
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate

data class RegistrationUiState(
    val nombreCompleto: String = "",
    val numeroCarnet: String = "",
    val fechaNacimiento: String = "", // YYYY-MM-DD
    val lugarNacimiento: String = "",
    val estadoCivil: String = "",
    val profesion: String = "",
    val domicilio: String = "",
    val genero: String = "",

    val loading: Boolean = false,
    val error: String? = null,
    val success: Boolean = false,

    val errNombre: String? = null,
    val errCarnet: String? = null,
    val errFecha: String? = null,
    val errLugar: String? = null,
    val errEstado: String? = null,
    val errProfesion: String? = null,
    val errDomicilio: String? = null,
    val errGenero: String? = null
)

class RegistrationViewModel : ViewModel() {
    private val _ui = MutableStateFlow(RegistrationUiState())
    val ui: StateFlow<RegistrationUiState> = _ui

    // ✅ renombrado para evitar conflictos con 'set'
    private inline fun mutate(transform: (RegistrationUiState) -> RegistrationUiState) {
        _ui.value = transform(_ui.value)
    }

    fun updateNombre(v: String)    = mutate { it.copy(nombreCompleto = v, errNombre = null) }
    fun updateCarnet(v: String)    = mutate { it.copy(numeroCarnet = v.filter(Char::isDigit), errCarnet = null) }
    fun updateFecha(v: String)     = mutate { it.copy(fechaNacimiento = v, errFecha = null) }
    fun updateLugar(v: String)     = mutate { it.copy(lugarNacimiento = v, errLugar = null) }
    fun updateEstado(v: String)    = mutate { it.copy(estadoCivil = v, errEstado = null) }
    fun updateProfesion(v: String) = mutate { it.copy(profesion = v, errProfesion = null) }
    fun updateDomicilio(v: String) = mutate { it.copy(domicilio = v, errDomicilio = null) }
    fun updateGenero(v: String)    = mutate { it.copy(genero = v, errGenero = null) }

    private fun validate(): Boolean {
        var ok = true
        val st = _ui.value
        if (st.nombreCompleto.trim().length < 3) { mutate { it.copy(errNombre = "Nombre inválido") }; ok = false }
        if (st.numeroCarnet.length !in 5..15)    { mutate { it.copy(errCarnet = "CI inválido") }; ok = false }
        if (st.fechaNacimiento.isBlank())        { mutate { it.copy(errFecha = "Requerido") }; ok = false }
        else {
            val parsed = runCatching { LocalDate.parse(st.fechaNacimiento) }.getOrNull()
            if (parsed == null) {
                mutate { it.copy(errFecha = "Formato YYYY-MM-DD") }; ok = false
            } else if (parsed.isAfter(LocalDate.now())) {
                mutate { it.copy(errFecha = "Fecha inválida") }; ok = false
            }
        }
        if (st.lugarNacimiento.isBlank())        { mutate { it.copy(errLugar = "Requerido") }; ok = false }
        if (st.estadoCivil.isBlank())            { mutate { it.copy(errEstado = "Requerido") }; ok = false }
        if (st.profesion.isBlank())              { mutate { it.copy(errProfesion = "Requerido") }; ok = false }
        if (st.domicilio.isBlank())              { mutate { it.copy(errDomicilio = "Requerido") }; ok = false }
        if (st.genero.isBlank())                 { mutate { it.copy(errGenero = "Selecciona un género") }; ok = false }
        return ok
    }

    // map UI -> API
    private fun mapGeneroToApi(ui: String) = when (ui) {
        "Mujer" -> "mujer"
        "Hombre" -> "hombre"
        else -> "no_especificado"
    }

    fun submit(onSuccess: (UserProfile) -> Unit) {
        if (!validate()) return
        val st = _ui.value
        viewModelScope.launch {
            mutate { it.copy(loading = true, error = null) }
            try {
                val body = UserRegistrationRequest(
                    nombreCompleto = st.nombreCompleto.trim(),
                    numeroCarnet   = st.numeroCarnet.trim(),
                    fechaNacimiento= st.fechaNacimiento.trim(),
                    lugarNacimiento= st.lugarNacimiento.trim(),
                    estadoCivil    = st.estadoCivil.trim(),
                    profesion      = st.profesion.trim(),
                    domicilio      = st.domicilio.trim(),
                    genero         = mapGeneroToApi(st.genero)
                )
                val resp = NetworkModule.api.createUser(body)
                if (resp.isSuccessful) {
                    val res: UserRegistrationResponse? = resp.body()
                    if (res == null) {
                        mutate { it.copy(loading = false, error = "Respuesta vacía del servidor") }
                        return@launch
                    }
                    val profile = UserProfile(
                        id = res.id,
                        nombreCompleto = st.nombreCompleto.trim(),
                        numeroCarnet   = st.numeroCarnet.trim(),
                        fechaNacimiento= st.fechaNacimiento.trim(),
                        lugarNacimiento= st.lugarNacimiento.trim(),
                        estadoCivil    = st.estadoCivil.trim(),
                        profesion      = st.profesion.trim(),
                        domicilio      = st.domicilio.trim(),
                        genero         = st.genero 
                    )
                    mutate { it.copy(loading = false, success = true) }
                    onSuccess(profile)
                } else {
                    mutate { it.copy(loading = false, error = "${resp.code()} ${resp.message()}") }
                }
            } catch (t: Throwable) {
                mutate { it.copy(loading = false, error = t.message ?: "Error de red") }
            }
        }
    }
}
