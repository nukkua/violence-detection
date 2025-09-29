package com.example.amanu.listening

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import android.media.AudioRecord
import android.media.AudioFormat
import android.media.MediaRecorder
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.amanu.data.UserPrefs
import com.example.amanu.data.model.AlertCreateRequest 
import com.example.amanu.network.NetworkModule
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import java.text.Normalizer
import java.io.ByteArrayOutputStream
import java.io.File
import okhttp3.MultipartBody
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.asRequestBody
import okhttp3.RequestBody.Companion.toRequestBody


class ListeningService : Service() {

    companion object { 
        private const val TAG = "ListeningService" 
    }

    private val DO_PREDICT_SESSION = true

    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mainScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private var recognizer: SpeechRecognizer? = null
    private var wakeWord: String = ""
    private var userId: String = ""
    private var alertSent = false
    private var isListening = false

    private val channelId = "listening_fgs"
    private val notifId = 42

    private fun rb(s: String) = s.toRequestBody("text/plain".toMediaType())

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForegroundNow("Preparando escucha…")
        ListeningBus.set(true)

        ioScope.launch {
            val prefs = UserPrefs(this@ListeningService)
            wakeWord = runCatching { prefs.wakeWord.first() }.getOrDefault("").trim().ifBlank { "alerta" }
            userId = runCatching { prefs.userId.first() }.getOrDefault("")

            val micGranted = ContextCompat.checkSelfPermission(
                this@ListeningService, android.Manifest.permission.RECORD_AUDIO
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED

            if (!micGranted) {
                Log.e(TAG, "RECORD_AUDIO no concedido")
                updateNotif("Micrófono no concedido")
                delay(800)
                stopSelf()
                return@launch
            }

            startRecognizerOnMainSafely()
        }
        return START_STICKY
    }

    override fun onDestroy() {
        ListeningBus.set(false)
        stopRecognizerOnMain()
        mainScope.cancel()
        ioScope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    // ---------- Notificación ----------
    private fun startForegroundNow(content: String) {
        ensureChannel()
        val notif = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentTitle("Amanu — Modo escucha")
            .setContentText(content)
            .setOngoing(true)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build()
        startForeground(notifId, notif)
    }

    private fun updateNotif(content: String) {
        try {
            val notif = NotificationCompat.Builder(this, channelId)
                .setSmallIcon(android.R.drawable.ic_btn_speak_now)
                .setContentTitle("Amanu — Modo escucha")
                .setContentText(content)
                .setOngoing(true)
                .build()
            NotificationManagerCompat.from(this).notify(notifId, notif)
        } catch (e: Exception) {
            Log.e(TAG, "Error actualizando notificación", e)
        }
    }

    private fun ensureChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            val ch = NotificationChannel(channelId, "Modo escucha", NotificationManager.IMPORTANCE_LOW)
            getSystemService(NotificationManager::class.java).createNotificationChannel(ch)
        }
    }

    // ---------- SpeechRecognizer en MAIN ----------
    private fun startRecognizerOnMainSafely() = mainScope.launch {
        try {
            if (!SpeechRecognizer.isRecognitionAvailable(this@ListeningService)) {
                Log.e(TAG, "Reconocimiento no disponible")
                updateNotif("Reconocimiento no disponible")
                stopSelfSafe()
                return@launch
            }

            recognizer = SpeechRecognizer.createSpeechRecognizer(this@ListeningService).apply {
                setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) { 
                        Log.d(TAG, "ReadyForSpeech")
                        isListening = true
                        updateNotif("Escuchando: \"${wakeWord}\"")
                    }
                    
                    override fun onBeginningOfSpeech() {
                        Log.d(TAG, "BeginningOfSpeech")
                    }
                    
                    override fun onRmsChanged(rmsdB: Float) {}
                    override fun onBufferReceived(buffer: ByteArray?) {}
                    override fun onEndOfSpeech() {
                        Log.d(TAG, "EndOfSpeech")
                    }
                    
                    override fun onError(error: Int) {
                        Log.w(TAG, "onError=$error → retry")
                        isListening = false
                        
                        // Solo reintentar si no se ha enviado alerta
                        if (!alertSent) {
                            Handler(Looper.getMainLooper()).postDelayed({
                                startListeningOnMain()
                            }, 400)
                        }
                    }
                    
                    override fun onResults(results: Bundle) {
                        val texts = results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        val confs = results.getFloatArray(SpeechRecognizer.CONFIDENCE_SCORES)
                        Log.d(TAG, "onResults: $texts conf=${confs?.toList()}")
                        
                        texts?.firstOrNull()?.let { updateNotif("Escuché: $it") }
                        
                        // Procesar para detectar wake word
                        handleHypotheses(texts, confs)
                        
                        // Continuar escuchando si no se detectó wake word
                        if (!alertSent) {
                            isListening = false
                            Handler(Looper.getMainLooper()).postDelayed({
                                startListeningOnMain()
                            }, 200)
                        }
                    }
                    
                    override fun onPartialResults(partialResults: Bundle) {
                        val texts = partialResults.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        Log.v(TAG, "partial: $texts")
                        texts?.firstOrNull()?.let { updateNotif("Escuchando: $it") }
                        handleHypotheses(texts, null)
                    }
                    
                    override fun onEvent(eventType: Int, params: Bundle?) {}
                })
            }

            startListeningOnMain()
            updateNotif("Escuchando: \"${wakeWord}\"")
            
        } catch (t: Throwable) {
            Log.e(TAG, "Fallo al crear SpeechRecognizer", t)
            updateNotif("No se pudo iniciar escucha")
            stopSelfSafe()
        }
    }

    private fun startListeningOnMain() {
        if (isListening || alertSent) return
        
        mainScope.launch {
            try {
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                    putExtra(RecognizerIntent.EXTRA_CALLING_PACKAGE, packageName)
                    // fuerza español
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE, "es-BO")
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, "es-BO")
                    putExtra(RecognizerIntent.EXTRA_PROMPT, "")
                }
                recognizer?.startListening(intent)
            } catch (t: Throwable) {
                Log.e(TAG, "startListening lanzó excepción", t)
                updateNotif("Error escuchando")
            }
        }
    }

    private fun stopRecognizerOnMain() = mainScope.launch {
        try {
            recognizer?.stopListening()
            recognizer?.destroy()
            recognizer = null
        } catch (e: Exception) {
            Log.e(TAG, "Error deteniendo recognizer", e)
        }
    }

    // ---------- Detección ----------
    private fun handleHypotheses(texts: ArrayList<String>?, confidences: FloatArray?) {
        if (texts.isNullOrEmpty() || alertSent) return
        
        val ww = norm(wakeWord)
        var bestIdx = -1
        var bestConf = 0f
        
        texts.forEachIndexed { i, raw ->
            val s = norm(raw)
            val c = confidences?.getOrNull(i) ?: 0.6f
            // match flexible: contiene, ignora acentos y mayúsculas
            if (s.contains(ww) && c >= bestConf) {
                bestConf = c
                bestIdx = i
            }
        }
        
        if (bestIdx >= 0) {
            alertSent = true
            Log.i(TAG, "WakeWord detectada: ${texts[bestIdx]} (c=$bestConf)")
            stopRecognizerOnMain()
            ioScope.launch { onWakeWordDetected(texts[bestIdx], bestConf) }
        }
    }

    private fun norm(s: String): String {
        val noAccents = Normalizer.normalize(s.lowercase(), Normalizer.Form.NFD)
            .replace("\\p{Mn}+".toRegex(), "")
        return noAccents.trim()
    }

    // ---------- Enviar alerta ----------
    private suspend fun onWakeWordDetected(message: String, confidence: Float) {
        updateNotif("Alerta detectada, enviando…")

        val loc = lastKnownLocation()
        val userIdOrNull = userId.takeIf { it.isNotBlank() }

        try {
            // 1) CREATE /alerts
            val createResp = NetworkModule.api.createAlert(
                AlertCreateRequest(
                    userId = userIdOrNull,
                    message = message,
                    confidence = confidence,
                    lat = loc?.latitude,
                    lon = loc?.longitude
                )
            )
            
            if (!createResp.isSuccessful) {
                updateNotif("Error al crear alerta (${createResp.code()})")
                delay(800)
                stopSelf()
                return
            }

            val alertId = createResp.body()?.id
            if (alertId.isNullOrBlank()) {
                updateNotif("Crear alerta sin id")
                delay(800)
                stopSelf()
                return
            }

            // 2) SEND /alerts/{id}/send
            // this works
            val sendResp = NetworkModule.api.sendAlertById(alertId)
            if (sendResp.isSuccessful && (sendResp.body()?.sent == true)) {
                updateNotif("Alerta enviada ✅")
            } else {
                updateNotif("Error al enviar (send) (${sendResp.code()})")
            }
            
            // aislar
            if (!DO_PREDICT_SESSION) {
                // flujo rápido: hace send y sale (útil para smoke tests)
                val sendResp = NetworkModule.api.sendAlertById(alertId)
                if (sendResp.isSuccessful && (sendResp.body()?.sent == true)) {
                    updateNotif("Alerta enviada ✅")
                    Log.i(TAG, "Create+Send OK alertId=$alertId")
                } else {
                    updateNotif("Error al enviar (send) (${sendResp.code()})")
                    Log.w(TAG, "Create ok pero send falló alertId=$alertId code=${sendResp.code()}")
                }
                delay(800)
                stopSelf()
                return
            }
            updateNotif("Grabando 15s para análisis…")
            Log.i(TAG, "Iniciando runPredictSession for alertId=$alertId")
            try {
                runPredictSession(alertId)
                updateNotif("Sesión de análisis finalizada")
                Log.i(TAG, "runPredictSession finalizado for alertId=$alertId")
            } catch (t: Throwable) {
                Log.e(TAG, "runPredictSession falló", t)
                updateNotif("Error durante análisis")
            }
            // aislar
        } catch (e: Exception) {
            Log.e(TAG, "Error enviando alerta", e)
            updateNotif("Error de red al enviar alerta")
        }

        delay(600)
        stopSelf()
    }

    private suspend fun runPredictSession(alertId: String) = withContext(Dispatchers.IO) {
        // === Config de grabación / ventanas ===
        val SAMPLE_RATE = 16_000
        val BYTES_PER_SEC = SAMPLE_RATE * 2            // PCM16 → 32000 B/s
        val WINDOW_MS = 4_000                           // 4 s por ventana
        val TOTAL_MS  = 24_000                          // 24 s en total
        val WINDOWS   = TOTAL_MS / WINDOW_MS            // 6 ventanas

        val minBuf = AudioRecord.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(BYTES_PER_SEC / 2)

        val recorder = AudioRecord(
            MediaRecorder.AudioSource.MIC,
            SAMPLE_RATE,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            minBuf
        )

        try {
            val buf = ByteArray(minBuf)
            var elapsedMs = 0
            recorder.startRecording()

            for (ix in 0 until WINDOWS) {
                // 1) Acumular EXACTAMENTE 4 s de PCM16
                val targetBytes = BYTES_PER_SEC * (WINDOW_MS / 1000) // 128000 bytes
                val baos = ByteArrayOutputStream(targetBytes + 1024)
                var readBytesTotal = 0
                val startMs = elapsedMs

                val startWall = SystemClock.elapsedRealtime()
                while (readBytesTotal < targetBytes) {
                    val n = recorder.read(buf, 0, buf.size)
                    if (n > 0) {
                        baos.write(buf, 0, n)
                        readBytesTotal += n
                    }
                }
                val durMs = (SystemClock.elapsedRealtime() - startWall)
                .toInt()
                .coerceAtLeast(WINDOW_MS)
                elapsedMs += durMs

                // 2) Convertir a WAV 16k mono y POST /predict
                val pcm = baos.toByteArray() // 4 s PCM16 @16kHz mono
                val wavFile = File.createTempFile("win_${ix}_", ".wav", cacheDir)
                WavUtil.pcm16ToWav(pcm, SAMPLE_RATE, wavFile)   // ← genera audio/wav correcto

                val audioPart = MultipartBody.Part.createFormData(
                    "audio",
                    wavFile.name,
                    wavFile.asRequestBody("audio/wav".toMediaType())
                )

                val resp = withTimeoutOrNull(10_000L) {
                    NetworkModule.api.predict(
                        audio = audioPart,
                        alertId   = rb(alertId),                // @Part("alert_id")
                        windowIx  = rb(ix.toString()),          // @Part("window_ix")
                        startMs   = rb(startMs.toString()),     // @Part("start_ms")
                        durMs     = rb(WINDOW_MS.toString()),   // @Part("dur_ms")
                        finalFlag = rb((ix == WINDOWS - 1).toString()) // @Part("final")
                    )
                }

                wavFile.delete()

                if (resp == null || !resp.isSuccessful) {
                    Log.w(TAG, "predict falló en ventana $ix → ${resp?.code()}")
                } else if (resp.body()?.urgent == true) {
                    Log.i(TAG, "URGENTE en ventana $ix → corto sesión")
                    break
                }
            }
        } finally {
            runCatching { recorder.stop() }
            runCatching { recorder.release() }
        }
    }

    // ---------- Utilidades ----------
    private fun stopSelfSafe() { 
        runCatching { stopSelf() } 
    }

    private fun lastKnownLocation(): Location? = runCatching {
        val lm = getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val gps = runCatching { 
            if (ContextCompat.checkSelfPermission(
                this, android.Manifest.permission.ACCESS_FINE_LOCATION
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                lm.getLastKnownLocation(LocationManager.GPS_PROVIDER)
            } else null
        }.getOrNull()

        val net = runCatching { 
            if (ContextCompat.checkSelfPermission(
                this, android.Manifest.permission.ACCESS_FINE_LOCATION
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED) {
                lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER)
            } else null
        }.getOrNull()

        gps ?: net
    }.getOrNull()
}
