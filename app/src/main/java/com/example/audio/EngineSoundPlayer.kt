package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.sin

object EngineSoundPlayer {
    private const val SAMPLE_RATE = 22050
    private const val DURATION_SEC = 1.2f

    suspend fun playEngineRev() = withContext(Dispatchers.Default) {
        val sampleCount = (SAMPLE_RATE * DURATION_SEC).toInt()
        val pcm = ShortArray(sampleCount)

        var phaseSaw = 0.0
        var phaseTri = 0.0
        var lpState = 0.0

        for (i in 0 until sampleCount) {
            val t = i.toDouble() / SAMPLE_RATE

            val fSaw = when {
                t < 0.35 -> expInterp(74.0, 188.0, t / 0.35)
                else -> expInterp(188.0, 105.0, (t - 0.35) / 0.85)
            }
            val fTri = when {
                t < 0.38 -> expInterp(43.0, 92.0, t / 0.38)
                else -> expInterp(92.0, 51.0, (t - 0.38) / 0.82)
            }
            val cutoff = when {
                t < 0.32 -> expInterp(780.0, 1800.0, t / 0.32)
                else -> expInterp(1800.0, 430.0, (t - 0.32) / 0.88)
            }

            phaseSaw = (phaseSaw + fSaw / SAMPLE_RATE) % 1.0
            phaseTri = (phaseTri + fTri / SAMPLE_RATE) % 1.0

            val saw = 2.0 * phaseSaw - 1.0
            val tri = 4.0 * kotlin.math.abs(phaseTri - 0.5) - 1.0
            val mixed = 0.55 * saw + 0.45 * tri

            val alpha = (2.0 * Math.PI * cutoff / SAMPLE_RATE).coerceIn(0.01, 0.99)
            lpState += alpha * (mixed - lpState)

            val gain = when {
                t < 0.08 -> (t / 0.08).coerceIn(0.0, 1.0)
                else -> exp(-3.5 * ((t - 0.08) / (DURATION_SEC - 0.08)))
            }

            val sample = (lpState * gain * 0.38 * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            pcm[i] = sample.toShort()
        }

        runCatching {
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(pcm.size * 2)
                .setTransferMode(AudioTrack.MODE_STATIC)
                .build()

            track.write(pcm, 0, pcm.size)
            track.play()
            kotlinx.coroutines.delay(1250)
            track.stop()
            track.release()
        }
    }

    private fun expInterp(start: Double, end: Double, fraction: Double): Double {
        val f = fraction.coerceIn(0.0, 1.0)
        return start * exp(ln(end / start) * f)
    }
}
