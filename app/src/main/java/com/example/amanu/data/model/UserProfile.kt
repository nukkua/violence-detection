package com.example.amanu.data.model

data class UserProfile(
    val id: String,
    val nombreCompleto: String,
    val numeroCarnet: String,
    val fechaNacimiento: String,
    val lugarNacimiento: String,
    val estadoCivil: String,
    val profesion: String,
    val domicilio: String,
    val genero: String, 
)
