package com.example.amanu.listening

import java.io.ByteArrayOutputStream
import java.io.File

object WavUtil {
    fun pcm16ToWav(pcm: ByteArray, sampleRate: Int = 16_000, outFile: File) {
        val channels = 1
        val byteRate = sampleRate * channels * 2
        val totalDataLen = pcm.size + 36

        val header = ByteArrayOutputStream().apply {
            write("RIFF".toByteArray())
            write(intLE(totalDataLen))
            write("WAVE".toByteArray())
            write("fmt ".toByteArray())
            write(intLE(16))                 // subchunk1 size
            write(shortLE(1))                // audio format = PCM
            write(shortLE(channels.toShort()))
            write(intLE(sampleRate))
            write(intLE(byteRate))
            write(shortLE((channels * 2).toShort())) // block align
            write(shortLE(16))               // bits per sample
            write("data".toByteArray())
            write(intLE(pcm.size))
        }.toByteArray()

        outFile.outputStream().use { it.write(header); it.write(pcm) }
    }

    private fun intLE(v: Int) = byteArrayOf(
        (v and 0xff).toByte(),
        ((v shr 8) and 0xff).toByte(),
        ((v shr 16) and 0xff).toByte(),
        ((v shr 24) and 0xff).toByte()
    )

    private fun shortLE(v: Short) = byteArrayOf(
        (v.toInt() and 0xff).toByte(),
        ((v.toInt() shr 8) and 0xff).toByte()
    )
}
