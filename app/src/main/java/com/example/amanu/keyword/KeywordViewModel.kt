package com.example.amanu.keyword

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.amanu.data.UserPrefs
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class KeywordUiState(
    val text: String = "",
    val error: String? = null,
    val saving: Boolean = false,
    val saved: Boolean = false
)

class KeywordViewModel(app: Application) : AndroidViewModel(app) {
    private val prefs = UserPrefs(app)
    private val _ui = MutableStateFlow(KeywordUiState())
    val ui = _ui.asStateFlow()

    init {
        // precarga la palabra guardada
        viewModelScope.launch {
            prefs.wakeWord.collect { word ->
                if (word.isNotBlank()) _ui.value = _ui.value.copy(text = word)
            }
        }
    }

    fun updateText(v: String) {
        _ui.value = _ui.value.copy(text = v, error = null, saved = false)
    }

    private fun validate(s: String): String? {
        val t = s.trim()
        if (t.length !in 3..24) return "Usa entre 3 y 24 caracteres"
        if (!t.matches(Regex("[A-Za-zÁÉÍÓÚÜÑáéíóúüñ0-9 ]+"))) return "Solo letras, números y espacios"

        val comunes = setOf("hola", "buenos días", "buenas", "hey", "ok", "amanu")
        if (comunes.contains(t.lowercase())) return "Muy común. Elige algo menos accidental"
        return null
    }

    fun save() {
        val err = validate(_ui.value.text)
        if (err != null) {
            _ui.value = _ui.value.copy(error = err)
            return
        }
        viewModelScope.launch {
            _ui.value = _ui.value.copy(saving = true, error = null)
            prefs.setWakeWord(_ui.value.text.trim())
            _ui.value = _ui.value.copy(saving = false, saved = true)
        }
    }
}
