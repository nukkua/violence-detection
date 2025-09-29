package com.example.amanu.data.model

data class ServerAgg(
    val n: Int,
    val max: Double,
    val mean: Double,
    val decision: String
)
data class PredictResponse(
    val label: String,
    val confidence: Double,
    val alert_id: String,
    val sent: Boolean,
    val urgent: Boolean,
    val model_version: String,
    val server_agg: ServerAgg?
)
