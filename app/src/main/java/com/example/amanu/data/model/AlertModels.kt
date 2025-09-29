package com.example.amanu.data.model

import com.squareup.moshi.Json

// POST /alerts  → crea la alerta y devuelve { id }
data class AlertCreateRequest(
    @Json(name = "user_id") val userId: String?,   // null si no hay
    @Json(name = "message") val message: String,
    @Json(name = "confidence") val confidence: Float,
    @Json(name = "lat") val lat: Double?,
    @Json(name = "lon") val lon: Double?
)

data class AlertCreateResponse(
    @Json(name = "id") val id: String
)

// POST /alerts/{id}/send → dispara Telegram y devuelve { sent: true|false }
data class AlertSendResponse(
    @Json(name = "sent") val sent: Boolean
)
