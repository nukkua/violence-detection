package com.example.amanu.data.model

data class AlertRequest(
    val user_id: String,
    val message: String,
    val confidence: Float,
    val lat: Double?,
    val lon: Double?
)

data class AlertResponse(val ok: Boolean = true)

