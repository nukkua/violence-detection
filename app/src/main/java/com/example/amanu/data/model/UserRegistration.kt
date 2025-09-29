package com.example.amanu.data.model

import com.squareup.moshi.Json


data class UserRegistrationRequest(
    @Json(name = "nombre") val nombreCompleto: String,
    @Json(name = "ci") val numeroCarnet: String,
    @Json(name = "nacido_el") val fechaNacimiento: String, 
    @Json(name = "nacido_en") val lugarNacimiento: String,
    @Json(name = "estado_civil") val estadoCivil: String,
    @Json(name = "profesion") val profesion: String,
    @Json(name = "domicilio") val domicilio: String,
    @Json(name = "genero") val genero: String
)


data class UserRegistrationResponse(
    @Json(name = "id") val id: String,
    @Json(name = "created_at") val createdAt: String
)
