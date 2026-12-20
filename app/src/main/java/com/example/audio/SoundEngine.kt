package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.data.model.WeaponBehavior
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

class SoundEngine {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var musicJob: Job? = null
    private var currentWorldIndex: Int = -1

    @Volatile var sfxEnabled: Boolean = true
    @Volatile var musicEnabled: Boolean = true
    @Volatile var sfxVolume: Float = 0.85f
    @Volatile var musicVolume: Float = 0.45f

    private val sampleRate = 22050

    fun configure(sfxOn: Boolean, musicOn: Boolean, sfxVol: Float, musicVol: Float) {
        sfxEnabled = sfxOn
        musicEnabled = musicOn
        sfxVolume = sfxVol.coerceIn(0f, 1f)
        musicVolume = musicVol.coerceIn(0f, 1f)
        if (!musicEnabled || musicVolume <= 0.01f) {
            stopMusic()
        }
    }

    fun startWorldMusic(worldIndex: Int) {
        if (!musicEnabled || musicVolume <= 0.01f) return
        if (currentWorldIndex == worldIndex && musicJob?.isActive == true) return
        stopMusic()
        currentWorldIndex = worldIndex

        val scale: DoubleArray = when (worldIndex) {
            -1 -> doubleArrayOf(261.63, 329.63, 392.00, 493.88, 523.25, 392.00, 329.63, 293.66)
            0 -> doubleArrayOf(293.66, 369.99, 440.00, 587.33, 440.00, 392.00, 329.63, 293.66)
            1 -> doubleArrayOf(293.66, 311.13, 392.00, 440.00, 466.16, 440.00, 392.00, 311.13)
            2 -> doubleArrayOf(392.00, 493.88, 587.33, 659.25, 587.33, 493.88, 440.00, 392.00)
            3 -> doubleArrayOf(246.94, 293.66, 329.63, 440.00, 392.00, 329.63, 293.66, 220.00)
            4 -> doubleArrayOf(220.00, 261.63, 293.66, 349.23, 329.63, 261.63, 220.00, 196.00)
            5 -> doubleArrayOf(329.63, 392.00, 493.88, 659.25, 587.33, 493.88, 440.00, 329.63)
            else -> doubleArrayOf(261.63, 349.23, 392.00, 523.25, 466.16, 392.00, 349.23, 293.66)
        }

        musicJob = scope.launch {
            var step = 0
            while (isActive && musicEnabled && musicVolume > 0.01f) {
                val freq = scale[step % scale.size]
                val bass = if (step % 2 == 0) freq * 0.5 else 0.0
                playTone(freq, 0.24f, (0.085f * musicVolume), bassFreq = bass, wave = 1)
                delay(285L)
                step++
            }
        }
    }

    fun stopMusic() {
        musicJob?.cancel()
        musicJob = null
        currentWorldIndex = -1
    }

    private fun jitter(factor: Double = 0.05): Double = 1.0 + (Random.nextDouble() * 2.0 - 1.0) * factor

    fun playJump() {
        val j = jitter(0.06)
        playAsync(290.0 * j, 620.0 * j, 0.12f, 0.30f, harmonic = 0.22f)
    }

    fun playLand(intensity: Float = 0.6f) {
        val k = intensity.coerceIn(0.25f, 1f)
        playAsync(145.0, 58.0, 0.08f, 0.22f * k, noise = 0.42f)
    }

    fun playDash() {
        playAsync(540.0, 210.0, 0.14f, 0.28f, noise = 0.52f, harmonic = 0.15f)
    }

    fun playJetpackTick() {
        val j = jitter(0.08)
        playAsync(118.0 * j, 178.0 * j, 0.075f, 0.13f, noise = 0.42f)
    }

    fun playCoin() {
        val j = jitter(0.03)
        scope.launch {
            if (!canPlaySfx()) return@launch
            playTone(880.0 * j, 0.06f, 0.22f * sfxVolume, wave = 1)
            delay(48)
            playTone(1318.5 * j, 0.11f, 0.25f * sfxVolume, wave = 1)
        }
    }

    fun playHeal() = scope.launch {
        if (!canPlaySfx()) return@launch
        playTone(587.33, 0.09f, 0.24f * sfxVolume, wave = 1)
        delay(65)
        playTone(783.99, 0.10f, 0.25f * sfxVolume, wave = 1)
        delay(65)
        playTone(1046.50, 0.18f, 0.28f * sfxVolume, wave = 1)
    }

    fun playChest() = scope.launch {
        if (!canPlaySfx()) return@launch
        playTone(523.25, 0.09f, 0.25f * sfxVolume, wave = 1)
        delay(70)
        playTone(659.25, 0.09f, 0.26f * sfxVolume, wave = 1)
        delay(70)
        playTone(783.99, 0.11f, 0.27f * sfxVolume, wave = 1)
        delay(75)
        playTone(1046.50, 0.20f, 0.29f * sfxVolume, wave = 1)
    }

    fun playPlayerJoined() = scope.launch {
        if (!canPlaySfx()) return@launch
        playTone(659.25, 0.09f, 0.26f * sfxVolume, wave = 1)
        delay(80)
        playTone(987.77, 0.18f, 0.30f * sfxVolume, wave = 1)
    }

    fun playEmotePop() {
        val j = jitter(0.08)
        playAsync(420.0 * j, 920.0 * j, 0.09f, 0.24f, harmonic = 0.25f)
    }

    fun playPowerWave() = scope.launch {
        if (!canPlaySfx()) return@launch
        playTone(392.00, 0.12f, 0.24f * sfxVolume, bassFreq = 196.0, wave = 1)
        delay(90)
        playTone(523.25, 0.20f, 0.27f * sfxVolume, bassFreq = 261.63, wave = 1)
    }

    fun playHit() {
        val j = jitter(0.07)
        playAsync(235.0 * j, 82.0, 0.12f, 0.34f, noise = 0.35f, harmonic = 0.2f)
    }

    fun playEnemyKo() {
        val j = jitter(0.06)
        playAsync(480.0 * j, 125.0, 0.17f, 0.33f, noise = 0.28f, harmonic = 0.25f)
    }

    fun playBossRoar() = playAsync(155.0, 58.0, 0.38f, 0.38f, noise = 0.34f, harmonic = 0.35f)

    fun playUiClick() {
        val j = jitter(0.04)
        playAsync(560.0 * j, 740.0 * j, 0.055f, 0.20f, harmonic = 0.18f)
    }

    fun playVictory() = scope.launch {
        if (!canPlaySfx()) return@launch
        val notes = listOf(523.25, 659.25, 783.99, 1046.50)
        notes.forEachIndexed { idx, f ->
            playTone(f, if (idx == notes.lastIndex) 0.34f else 0.12f, 0.28f * sfxVolume, bassFreq = f * 0.5, wave = 1)
            delay(100)
        }
    }

    fun playDefeat() = scope.launch {
        if (!canPlaySfx()) return@launch
        playTone(392.0, 0.16f, 0.24f * sfxVolume, wave = 1)
        delay(140)
        playTone(329.63, 0.16f, 0.24f * sfxVolume, wave = 1)
        delay(140)
        playTone(261.63, 0.30f, 0.26f * sfxVolume, bassFreq = 130.8, wave = 1)
    }

    fun playShoot(behavior: WeaponBehavior) {
        val j = jitter(0.06)
        when (behavior) {
            WeaponBehavior.ENERGY_BOLT -> playAsync(720.0 * j, 280.0 * j, 0.085f, 0.24f, harmonic = 0.28f)
            WeaponBehavior.BUBBLE -> playAsync(400.0 * j, 820.0 * j, 0.095f, 0.22f, harmonic = 0.15f)
            WeaponBehavior.LASER_BEAM -> playAsync(1180.0 * j, 410.0 * j, 0.11f, 0.26f, harmonic = 0.35f)
            WeaponBehavior.FREEZE_CRYSTAL -> playAsync(980.0 * j, 620.0 * j, 0.10f, 0.23f, harmonic = 0.30f)
            WeaponBehavior.SHOCK_ARC -> playAsync(540.0 * j, 1020.0 * j, 0.095f, 0.25f, noise = 0.32f, harmonic = 0.25f)
            WeaponBehavior.PAINT_SPLAT -> playAsync(360.0 * j, 185.0 * j, 0.105f, 0.25f, noise = 0.24f)
            WeaponBehavior.NET_SNARE -> playAsync(500.0 * j, 280.0 * j, 0.10f, 0.22f, noise = 0.15f)
            WeaponBehavior.PLASMA_ORB -> playAsync(290.0 * j, 98.0 * j, 0.19f, 0.32f, harmonic = 0.38f, noise = 0.12f)
        }
    }

    private fun canPlaySfx(): Boolean = sfxEnabled && sfxVolume > 0.01f

    private fun playAsync(
        startFreq: Double,
        endFreq: Double,
        durationSec: Float,
        gain: Float,
        noise: Float = 0f,
        harmonic: Float = 0f
    ) {
        if (!canPlaySfx()) return
        scope.launch {
            playSweep(startFreq, endFreq, durationSec, gain * sfxVolume, noise, harmonic)
        }
    }

    private fun playSweep(
        startFreq: Double,
        endFreq: Double,
        durationSec: Float,
        gain: Float,
        noise: Float,
        harmonic: Float
    ) {
        val count = (sampleRate * durationSec).toInt().coerceAtLeast(64)
        val pcm = ShortArray(count)
        var phase = 0.0
        var seed = 1337 + Random.nextInt(500)
        for (i in 0 until count) {
            val t = i.toFloat() / count
            val freq = startFreq + (endFreq - startFreq) * t
            phase += 2.0 * PI * freq / sampleRate
            val env = (if (t < 0.06f) t / 0.06f else 1f) * exp(-t * 3.6).toFloat()
            val clean = sin(phase) + (if (harmonic > 0f) sin(phase * 2.0) * harmonic else 0.0)
            seed = seed * 1664525 + 1013904223
            val rnd = ((seed ushr 16) and 0xFFFF) / 32768.0 - 1.0
            val mixed = clean * (1f - noise) + rnd * noise
            pcm[i] = (mixed * env * gain * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        writeTrack(pcm)
    }

    private fun playTone(
        freq: Double,
        durationSec: Float,
        gain: Float,
        bassFreq: Double = 0.0,
        wave: Int = 0
    ) {
        val count = (sampleRate * durationSec).toInt().coerceAtLeast(64)
        val pcm = ShortArray(count)
        var p1 = 0.0
        var p2 = 0.0
        for (i in 0 until count) {
            val t = i.toFloat() / count
            p1 += 2.0 * PI * freq / sampleRate
            val main = if (wave == 1) (sin(p1) * 0.72 + sin(p1 * 2.0) * 0.24 + sin(p1 * 3.0) * 0.08) else sin(p1)
            val low = if (bassFreq > 0.0) {
                p2 += 2.0 * PI * bassFreq / sampleRate
                sin(p2) * 0.34
            } else 0.0
            val attack = (t / 0.07f).coerceAtMost(1f)
            val decay = exp(-t * 3.1).toFloat()
            val env = attack * decay
            pcm[i] = ((main + low) * env * gain * Short.MAX_VALUE).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        writeTrack(pcm)
    }

    private fun writeTrack(pcm: ShortArray) {
        runCatching {
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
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
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(maxOf(minBuf, pcm.size * 2))
                .build()
            track.write(pcm, 0, pcm.size)
            track.play()
            val ms = ((pcm.size.toFloat() / sampleRate) * 1000f).toLong() + 30L
            Thread.sleep(ms.coerceAtMost(600L))
            track.stop()
            track.release()
        }
    }

    fun release() {
        stopMusic()
    }
}
