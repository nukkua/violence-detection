package com.example.amanu.listening

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow

object ListeningBus {
    private val _listening = MutableStateFlow(false)
    val listening = _listening.asStateFlow()

    fun set(on: Boolean) { _listening.value = on }
}
