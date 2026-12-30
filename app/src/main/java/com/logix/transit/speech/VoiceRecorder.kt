package com.logix.transit.speech

import android.annotation.SuppressLint
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import java.io.ByteArrayOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

/** Records one spoken request to memory and stops when the rider pauses. Nothing is written to storage. */
class VoiceRecorder {
    @Volatile
    private var stopRequested = false

    fun stop() {
        stopRequested = true
    }

    /** WAV audio, or null when nobody spoke. The caller must hold RECORD_AUDIO. */
    @SuppressLint("MissingPermission")
    suspend fun record(): ByteArray? = withContext(Dispatchers.IO) {
        stopRequested = false
        val minBuffer = AudioRecord.getMinBufferSize(RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
        check(minBuffer > 0) { "Microphone format unsupported" }
        val recorder = AudioRecord(
            MediaRecorder.AudioSource.VOICE_RECOGNITION, RATE,
            AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, maxOf(minBuffer, RATE)
        )
        try {
            check(recorder.state == AudioRecord.STATE_INITIALIZED) { "Microphone unavailable" }
            recorder.startRecording()
            val gate = SpeechGate(FRAME_MS)
            val frame = ShortArray(RATE * FRAME_MS / 1000)
            val pcm = ByteArrayOutputStream()
            var elapsed = 0
            while (elapsed < MAX_MS && !stopRequested) {
                ensureActive()
                val n = recorder.read(frame, 0, frame.size)
                check(n >= 0) { "Microphone read failed" }
                val bytes = ByteBuffer.allocate(n * 2).order(ByteOrder.LITTLE_ENDIAN)
                for (i in 0 until n) bytes.putShort(frame[i])
                pcm.write(bytes.array())
                elapsed += FRAME_MS
                if (gate.accept(frame, n)) break
                if (!gate.started && elapsed >= NO_SPEECH_MS) break
            }
            if (gate.started) wav(pcm.toByteArray()) else null
        } finally {
            runCatching { recorder.stop() }
            recorder.release()
        }
    }

    private fun wav(pcm: ByteArray): ByteArray =
        ByteBuffer.allocate(44 + pcm.size).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray()); putInt(36 + pcm.size); put("WAVEfmt ".toByteArray())
            putInt(16); putShort(1); putShort(1); putInt(RATE); putInt(RATE * 2); putShort(2); putShort(16)
            put("data".toByteArray()); putInt(pcm.size); put(pcm)
        }.array()

    private companion object {
        const val RATE = 16_000
        const val FRAME_MS = 50
        const val MAX_MS = 15_000
        const val NO_SPEECH_MS = 6_000
    }
}
