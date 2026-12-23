package com.typeday.journal.audio

import java.io.BufferedOutputStream
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin
import kotlin.random.Random

/**
 * Generates deterministic 16-bit PCM 44.1kHz WAV samples for mechanical typewriter actions.
 * Cached in app cacheDir on first launch so SoundPool plays with zero latency.
 */
object TypewriterSoundSynthesizer {

    private const val SAMPLE_RATE = 44100

    fun ensureAllSamples(dir: File): Map<String, File> {
        if (!dir.exists()) dir.mkdirs()
        val rng = Random(42)

        val specs = listOf(
            "key_strike_1" to { synthKeyStrike(1850.0, 210.0, 95.0, rng) },
            "key_strike_2" to { synthKeyStrike(2020.0, 235.0, 105.0, rng) },
            "key_strike_3" to { synthKeyStrike(1740.0, 195.0, 88.0, rng) },
            "key_strike_4" to { synthKeyStrike(2150.0, 245.0, 110.0, rng) },
            "key_strike_5" to { synthKeyStrike(1920.0, 220.0, 98.0, rng) },
            "key_strike_6" to { synthKeyStrike(1680.0, 205.0, 92.0, rng) },
            "spacebar" to { synthSpacebar(rng) },
            "backspace" to { synthBackspace(rng) },
            "margin_bell" to { synthMarginBell(rng) },
            "carriage_return" to { synthCarriageReturn(rng) },
            "paper_load" to { synthPaperLoad(rng) }
        )

        val out = LinkedHashMap<String, File>(specs.size)
        for ((name, generator) in specs) {
            val file = File(dir, "$name.wav")
            if (!file.exists() || file.length() < 128L) {
                writeWav(file, generator())
            }
            out[name] = file
        }
        return out
    }

    private fun synthKeyStrike(
        metalFreq: Double,
        bodyFreq: Double,
        decay: Double,
        rng: Random
    ): DoubleArray {
        val len = (SAMPLE_RATE * 0.065).toInt()
        val buf = DoubleArray(len)
        var lp = 0.0
        for (i in 0 until len) {
            val t = i.toDouble() / SAMPLE_RATE
            val noise = rng.nextDouble() * 2.0 - 1.0
            val impact = noise * exp(-t * 750.0) * 0.95
            val metal = sin(2.0 * PI * metalFreq * t) * exp(-t * 140.0) * 0.35
            val body = sin(2.0 * PI * bodyFreq * t) * exp(-t * decay) * 0.55
            lp = lp * 0.65 + noise * 0.35
            val clack = lp * exp(-t * 180.0) * 0.45
            buf[i] = (impact + metal + body + clack) * 0.85
        }
        return buf
    }

    private fun synthSpacebar(rng: Random): DoubleArray {
        val len = (SAMPLE_RATE * 0.085).toInt()
        val buf = DoubleArray(len)
        var lp = 0.0
        for (i in 0 until len) {
            val t = i.toDouble() / SAMPLE_RATE
            val noise = rng.nextDouble() * 2.0 - 1.0
            lp = lp * 0.82 + noise * 0.18
            val thud = sin(2.0 * PI * 135.0 * t) * exp(-t * 65.0) * 0.70
            val spring = sin(2.0 * PI * 420.0 * t) * exp(-t * 120.0) * 0.25
            buf[i] = (thud + spring + lp * exp(-t * 95.0) * 0.50) * 0.85
        }
        return buf
    }

    private fun synthBackspace(rng: Random): DoubleArray {
        val len = (SAMPLE_RATE * 0.075).toInt()
        val buf = DoubleArray(len)
        for (i in 0 until len) {
            val t = i.toDouble() / SAMPLE_RATE
            val n1 = (rng.nextDouble() * 2.0 - 1.0) * exp(-t * 320.0)
            val t2 = t - 0.022
            val n2 = if (t2 > 0) (rng.nextDouble() * 2.0 - 1.0) * exp(-t2 * 380.0) * 0.75 else 0.0
            val ring = sin(2.0 * PI * 2400.0 * t) * exp(-t * 160.0) * 0.28
            buf[i] = (n1 * 0.75 + n2 * 0.65 + ring) * 0.85
        }
        return buf
    }

    private fun synthMarginBell(rng: Random): DoubleArray {
        val len = (SAMPLE_RATE * 0.55).toInt()
        val buf = DoubleArray(len)
        for (i in 0 until len) {
            val t = i.toDouble() / SAMPLE_RATE
            val p1 = sin(2.0 * PI * 2480.0 * t) * exp(-t * 6.5) * 0.65
            val p2 = sin(2.0 * PI * 4970.0 * t) * exp(-t * 10.5) * 0.28
            val p3 = sin(2.0 * PI * 6680.0 * t) * exp(-t * 15.0) * 0.14
            val strike = (rng.nextDouble() * 2.0 - 1.0) * exp(-t * 450.0) * 0.35
            buf[i] = (p1 + p2 + p3 + strike) * 0.80
        }
        return buf
    }

    private fun synthCarriageReturn(rng: Random): DoubleArray {
        val len = (SAMPLE_RATE * 0.28).toInt()
        val buf = DoubleArray(len)
        var lp = 0.0
        val ratchetTimes = doubleArrayOf(0.015, 0.045, 0.075)
        for (i in 0 until len) {
            val t = i.toDouble() / SAMPLE_RATE
            val noise = rng.nextDouble() * 2.0 - 1.0
            lp = lp * 0.7 + noise * 0.3
            val zip = lp * exp(-((t - 0.07) / 0.055).pow(2)) * 0.35
            var ratchet = 0.0
            for (rt in ratchetTimes) {
                val dt = t - rt
                if (dt > 0) {
                    ratchet += sin(2.0 * PI * 1550.0 * dt) * exp(-dt * 260.0) * 0.35
                }
            }
            val dtClunk = t - 0.16
            val clunk = if (dtClunk > 0) {
                (sin(2.0 * PI * 145.0 * dtClunk) * 0.75 + noise * 0.45) * exp(-dtClunk * 65.0)
            } else {
                0.0
            }
            buf[i] = (zip + ratchet + clunk).coerceIn(-0.95, 0.95)
        }
        return buf
    }

    private fun synthPaperLoad(rng: Random): DoubleArray {
        val len = (SAMPLE_RATE * 0.24).toInt()
        val buf = DoubleArray(len)
        var lp = 0.0
        for (i in 0 until len) {
            val t = i.toDouble() / SAMPLE_RATE
            val noise = rng.nextDouble() * 2.0 - 1.0
            lp = lp * 0.85 + noise * 0.15
            val whoosh = (noise - lp) * exp(-((t - 0.09) / 0.06).pow(2)) * 0.50
            val dtLock = t - 0.17
            val lock = if (dtLock > 0) {
                sin(2.0 * PI * 260.0 * dtLock) * exp(-dtLock * 130.0) * 0.45
            } else {
                0.0
            }
            buf[i] = whoosh + lock
        }
        return buf
    }

    private fun writeWav(file: File, samples: DoubleArray) {
        val dataSize = samples.size * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(36 + dataSize)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16)
            putShort(1) // PCM
            putShort(1) // Mono
            putInt(SAMPLE_RATE)
            putInt(SAMPLE_RATE * 2)
            putShort(2)
            putShort(16)
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(dataSize)
        }

        val pcmBuffer = ByteBuffer.allocate(dataSize).order(ByteOrder.LITTLE_ENDIAN)
        for (sample in samples) {
            val clamped = max(-1.0, min(1.0, sample))
            pcmBuffer.putShort((clamped * 32767.0).toInt().toShort())
        }

        BufferedOutputStream(FileOutputStream(file)).use { out ->
            out.write(header.array())
            out.write(pcmBuffer.array())
        }
    }
}
