package com.typeday.journal.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.io.File
import kotlin.random.Random

class TypewriterAudioEngine(
    private val context: Context,
    scope: CoroutineScope
) {
    private val soundPool: SoundPool = SoundPool.Builder()
        .setMaxStreams(12)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        )
        .build()

    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    private val keyStrikeIds = IntArray(6)
    private var spacebarId = 0
    private var backspaceId = 0
    private var marginBellId = 0
    private var carriageReturnId = 0
    private var paperLoadId = 0
    private var loaded = false

    @Volatile
    var soundEnabled: Boolean = true

    @Volatile
    var volume: Float = 0.30f

    @Volatile
    var hapticsEnabled: Boolean = true

    init {
        scope.launch(Dispatchers.IO) {
            val sfxDir = File(context.cacheDir, "typeday_sfx")
            val files = TypewriterSoundSynthesizer.ensureAllSamples(sfxDir)
            for (i in 0 until 6) {
                files["key_strike_${i + 1}"]?.let { f ->
                    keyStrikeIds[i] = soundPool.load(f.absolutePath, 1)
                }
            }
            files["spacebar"]?.let { spacebarId = soundPool.load(it.absolutePath, 1) }
            files["backspace"]?.let { backspaceId = soundPool.load(it.absolutePath, 1) }
            files["margin_bell"]?.let { marginBellId = soundPool.load(it.absolutePath, 1) }
            files["carriage_return"]?.let { carriageReturnId = soundPool.load(it.absolutePath, 1) }
            files["paper_load"]?.let { paperLoadId = soundPool.load(it.absolutePath, 1) }
            loaded = true
        }
    }

    fun playKeyStrike(isSpace: Boolean = false) {
        if (soundEnabled && loaded) {
            val id = if (isSpace) spacebarId else keyStrikeIds[Random.nextInt(keyStrikeIds.size)]
            if (id != 0) {
                val gain = volume * (0.88f + Random.nextFloat() * 0.12f)
                val rate = 0.96f + Random.nextFloat() * 0.08f
                soundPool.play(id, gain, gain, 1, 0, rate)
            }
        }
        vibratePredefined(if (isSpace) VibrationEffect.EFFECT_CLICK else VibrationEffect.EFFECT_TICK)
    }

    fun playBackspace() {
        if (soundEnabled && loaded && backspaceId != 0) {
            val gain = volume * 0.82f
            val rate = 0.97f + Random.nextFloat() * 0.06f
            soundPool.play(backspaceId, gain, gain, 1, 0, rate)
        }
        vibratePredefined(VibrationEffect.EFFECT_TICK)
    }

    fun playMarginBell() {
        if (soundEnabled && loaded && marginBellId != 0) {
            val gain = volume * 0.92f
            soundPool.play(marginBellId, gain, gain, 2, 0, 1.0f)
        }
        vibrateDoublePulse()
    }

    fun playCarriageReturn() {
        if (soundEnabled && loaded && carriageReturnId != 0) {
            val gain = volume
            soundPool.play(carriageReturnId, gain, gain, 2, 0, 1.0f)
        }
        vibratePredefined(VibrationEffect.EFFECT_HEAVY_CLICK)
    }

    fun playPaperLoad() {
        if (soundEnabled && loaded && paperLoadId != 0) {
            val gain = volume * 0.78f
            soundPool.play(paperLoadId, gain, gain, 1, 0, 1.0f)
        }
        vibratePredefined(VibrationEffect.EFFECT_TICK)
    }

    private fun vibratePredefined(effectId: Int) {
        if (!hapticsEnabled) return
        val vib = vibrator ?: return
        if (!vib.hasVibrator()) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            vib.vibrate(VibrationEffect.createPredefined(effectId))
        } else {
            @Suppress("DEPRECATION")
            vib.vibrate(10L)
        }
    }

    private fun vibrateDoublePulse() {
        if (!hapticsEnabled) return
        val vib = vibrator ?: return
        if (!vib.hasVibrator()) return
        vib.vibrate(VibrationEffect.createWaveform(longArrayOf(0L, 14L, 35L, 14L), -1))
    }

    fun release() {
        soundPool.release()
    }
}
