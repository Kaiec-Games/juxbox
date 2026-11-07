package com.kaiec.juxbox.core

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sign
import kotlin.math.sin
import kotlin.random.Random

enum class Sound { TAP, GOOD, BAD, TICK, BEEP, GO, WIN, BOOM, POP, FLIP }

/**
 * Tiny offline sound + haptics engine. All sounds are synthesised once into WAV files in the
 * cache dir and played through a SoundPool, so there are no audio assets and latency is low.
 */
class Sfx(context: Context, private val prefs: Prefs) {
    private val pool = SoundPool.Builder()
        .setMaxStreams(8)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
        ).build()
    private val ids = HashMap<Sound, Int>()
    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= 31) {
        (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    init {
        val dir = File(context.cacheDir, "sfx").apply { mkdirs() }
        for (s in Sound.entries) {
            val f = File(dir, "${s.name.lowercase()}_v1.wav")
            if (!f.exists()) writeWav(f, synth(s))
            ids[s] = pool.load(f.absolutePath, 1)
        }
    }

    fun play(s: Sound, volume: Float = 1f, rate: Float = 1f) {
        if (!prefs.sound) return
        ids[s]?.let { pool.play(it, volume, volume, 1, 0, rate.coerceIn(0.5f, 2f)) }
    }

    fun buzz(ms: Long = 30) {
        if (!prefs.vibration) return
        val v = vibrator ?: return
        if (!v.hasVibrator()) return
        v.vibrate(VibrationEffect.createOneShot(ms, VibrationEffect.DEFAULT_AMPLITUDE))
    }

    fun release() = pool.release()

    // ---- synthesis -------------------------------------------------------------------------

    private val rate = 22050

    private fun tone(
        ms: Int, f0: Double, f1: Double = f0, vol: Double = 0.5,
        square: Double = 0.0, decay: Double = 3.0,
    ): FloatArray {
        val n = rate * ms / 1000
        val out = FloatArray(n)
        var phase = 0.0
        for (i in 0 until n) {
            val t = i.toDouble() / n
            val f = f0 + (f1 - f0) * t
            phase += 2 * PI * f / rate
            val s = sin(phase)
            val wave = s * (1 - square) + sign(s) * square * 0.6
            val attack = (i / (rate * 0.004)).coerceAtMost(1.0)
            out[i] = (wave * vol * attack * exp(-decay * t)).toFloat()
        }
        return out
    }

    private fun concat(vararg parts: FloatArray): FloatArray {
        val out = FloatArray(parts.sumOf { it.size })
        var o = 0
        for (p in parts) { p.copyInto(out, o); o += p.size }
        return out
    }

    private fun synth(s: Sound): FloatArray = when (s) {
        Sound.TAP -> tone(45, 900.0, 700.0, 0.35, square = 0.3, decay = 4.0)
        Sound.GOOD -> concat(tone(70, 660.0, 700.0, 0.4, 0.2, 1.0), tone(130, 990.0, 1050.0, 0.4, 0.2, 3.0))
        Sound.BAD -> tone(280, 220.0, 140.0, 0.45, square = 0.7, decay = 2.0)
        Sound.TICK -> tone(18, 1800.0, 1600.0, 0.35, 0.0, 6.0)
        Sound.BEEP -> tone(160, 620.0, 620.0, 0.45, 0.2, 1.5)
        Sound.GO -> tone(380, 1240.0, 1240.0, 0.45, 0.2, 2.0)
        Sound.WIN -> concat(
            tone(110, 523.0, 523.0, 0.4, 0.25, 0.8), tone(110, 659.0, 659.0, 0.4, 0.25, 0.8),
            tone(110, 784.0, 784.0, 0.4, 0.25, 0.8), tone(380, 1046.0, 1046.0, 0.45, 0.25, 2.5),
        )
        Sound.POP -> tone(70, 380.0, 1300.0, 0.45, 0.1, 2.0)
        Sound.FLIP -> tone(60, 500.0, 800.0, 0.3, 0.0, 3.0)
        Sound.BOOM -> {
            val n = rate * 900 / 1000
            val rnd = Random(7)
            var lp = 0.0
            FloatArray(n) { i ->
                val t = i.toDouble() / n
                lp += (rnd.nextDouble(-1.0, 1.0) - lp) * (0.25 * (1 - t) + 0.02)
                val rumble = sin(2 * PI * 55 * i / rate) * 0.5
                ((lp * 2.2 + rumble) * 0.8 * exp(-4.0 * t)).toFloat().coerceIn(-1f, 1f)
            }
        }
    }

    private fun writeWav(file: File, samples: FloatArray) {
        val data = ByteBuffer.allocate(samples.size * 2).order(ByteOrder.LITTLE_ENDIAN)
        for (v in samples) data.putShort((v.coerceIn(-1f, 1f) * 32767).toInt().toShort())
        val h = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN)
        h.put("RIFF".toByteArray()); h.putInt(36 + data.capacity()); h.put("WAVE".toByteArray())
        h.put("fmt ".toByteArray()); h.putInt(16); h.putShort(1); h.putShort(1)
        h.putInt(rate); h.putInt(rate * 2); h.putShort(2); h.putShort(16)
        h.put("data".toByteArray()); h.putInt(data.capacity())
        FileOutputStream(file).use { it.write(h.array()); it.write(data.array()) }
    }
}
