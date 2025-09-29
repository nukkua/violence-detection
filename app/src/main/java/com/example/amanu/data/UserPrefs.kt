package com.example.amanu.data

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.stringPreferencesKey
import com.example.amanu.data.model.UserProfile


private const val PREFS_NAME = "amanu_prefs"
val Context.dataStore by preferencesDataStore(PREFS_NAME)


object PrefKeys {
    val OnboardingDone = booleanPreferencesKey("onboarding_done")
    val UserId = stringPreferencesKey("user_id")
    val UserNombre = stringPreferencesKey("user_nombre")
    val UserCI = stringPreferencesKey("user_ci")
    val UserFechaNac = stringPreferencesKey("user_fecha_nac")
    val UserLugarNac = stringPreferencesKey("user_lugar_nac")
    val UserEstadoCivil = stringPreferencesKey("user_estado_civil")
    val UserProfesion = stringPreferencesKey("user_profesion")
    val UserDomicilio = stringPreferencesKey("user_domicilio")
    val UserGenero = stringPreferencesKey("user_genero")
    val WakeWord = stringPreferencesKey("wake_work")
}


class UserPrefs(private val context: Context) {
    val onboardingDone: Flow<Boolean> = context.dataStore.data.map { it[PrefKeys.OnboardingDone] ?: false }
    val userProfile                   = context.dataStore.data.map { prefs ->
        val id = prefs[PrefKeys.UserId] ?: return@map null
        UserProfile(
            id = id,
            nombreCompleto = prefs[PrefKeys.UserNombre].orEmpty(),
            numeroCarnet   = prefs[PrefKeys.UserCI].orEmpty(),
            fechaNacimiento= prefs[PrefKeys.UserFechaNac].orEmpty(),
            lugarNacimiento= prefs[PrefKeys.UserLugarNac].orEmpty(),
            estadoCivil    = prefs[PrefKeys.UserEstadoCivil].orEmpty(),
            profesion      = prefs[PrefKeys.UserProfesion].orEmpty(),
            domicilio      = prefs[PrefKeys.UserDomicilio].orEmpty(),
            genero         = prefs[PrefKeys.UserGenero].orEmpty()
        )
    }
    val wakeWord: Flow<String> = context.dataStore.data.map {
        it[PrefKeys.WakeWord].orEmpty()
    }


    val userId: Flow<String> = context.dataStore.data.map { it[PrefKeys.UserId].orEmpty() }
    val userName = context.dataStore.data.map { it[PrefKeys.UserNombre].orEmpty() } 

    suspend fun setOnboardingDone(value: Boolean) {
        context.dataStore.edit { prefs  ->
            prefs[PrefKeys.OnboardingDone] = value
        }
    }

    suspend fun saveUserProfile(p: UserProfile) {
        context.dataStore.edit {
            it[PrefKeys.UserId]          = p.id
            it[PrefKeys.UserNombre]      = p.nombreCompleto
            it[PrefKeys.UserCI]          = p.numeroCarnet
            it[PrefKeys.UserFechaNac]    = p.fechaNacimiento
            it[PrefKeys.UserLugarNac]    = p.lugarNacimiento
            it[PrefKeys.UserEstadoCivil] = p.estadoCivil
            it[PrefKeys.UserProfesion]   = p.profesion
            it[PrefKeys.UserDomicilio]   = p.domicilio
            it[PrefKeys.UserGenero]      = p.genero
        }
    }
    suspend fun setWakeWord(word: String) {
        context.dataStore.edit{ it[PrefKeys.WakeWord] = word}
    }
}
