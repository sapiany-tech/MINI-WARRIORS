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

        // Distinct playful pentatonic melodies per world (-1 = main menu)
        val scale: DoubleArray = when (worldIndex) {
            -1 -> doubleArrayOf(261.63, 329.63, 392.00, 493.88, 523.25, 392.00, 329.63, 293.66) // Hero Menu
            0 -> doubleArrayOf(293.66, 369.99, 440.00, 587.33, 440.00, 392.00, 329.63, 293.66)  // Green Valley
            1 -> doubleArrayOf(293.66, 311.13, 392.00, 440.00, 466.16, 440.00, 392.00, 311.13)  // Desert Kingdom
            2 -> doubleArrayOf(392.00, 493.88, 587.33, 659.25, 587.33, 493.88, 440.00, 392.00)  // Frozen World
            3 -> doubleArrayOf(246.94, 293.66, 329.63, 440.00, 392.00, 329.63, 293.66, 220.00)  // Lost City
            4 -> doubleArrayOf(220.00, 261.63, 293.66, 349.23, 329.63, 261.63, 220.00, 196.00)  // Volcano Land
            5 -> doubleArrayOf(329.63, 392.00, 493.88, 659.25, 587.33, 493.88, 440.00, 329.63)  // Space Station
            else -> doubleArrayOf(261.63, 349.23, 392.00, 523.25, 466.16, 392.00, 349.23, 293.66) // Mystery Island
        }

        musicJob = scope.launch {
            var step = 0
            while (isActive && musicEnabled && musicVolume > 0.01f) {
                val freq = scale[step % scale.size]
                val bass = freq * 0.5
                playTone(freq, 0.24f, (0.09f * musicVolume), bassFreq = bass, wave = 1)
                delay(290L)
                step++
            }
        }
    }

    fun stopMusic() {
        musicJob?.cancel()
        musicJob = null
        currentWorldIndex = -1
    }

    fun playJump() = playAsync(320.0, 590.0, 0.11f, 0.28f)
    fun playJetpackTick() = playAsync(130.0, 190.0, 0.07f, 0.12f, noise = 0.35f)
    fun playCoin() = playAsync(780.0, 1280.0, 0.10f, 0.26f)
    fun playChest() = scope.launch {
        if (!canPlaySfx()) return@launch
        playTone(523.25, 0.10f, 0.25f * sfxVolume)
        delay(80)
        playTone(659.25, 0.10f, 0.25f * sfxVolume)
        delay(80)
        playTone(783.99, 0.18f, 0.28f * sfxVolume)
    }
    fun playHit() = playAsync(220.0, 95.0, 0.11f, 0.32f, noise = 0.25f)
    fun playEnemyKo() = playAsync(440.0, 140.0, 0.16f, 0.32f, noise = 0.2f)
    fun playBossRoar() = playAsync(150.0, 65.0, 0.35f, 0.36f, noise = 0.3f)
    fun playUiClick() = playAsync(540.0, 680.0, 0.05f, 0.18f)
    fun playVictory() = scope.launch {
        if (!canPlaySfx()) return@launch
        val notes = listOf(523.25, 659.25, 783.99, 1046.50)
        notes.forEachIndexed { idx, f ->
            playTone(f, if (idx == notes.lastIndex) 0.32f else 0.12f, 0.26f * sfxVolume)
            delay(105)
        }
    }
    fun playDefeat() = scope.launch {
        if (!canPlaySfx()) return@launch
        playTone(392.0, 0.16f, 0.24f * sfxVolume)
        delay(140)
        playTone(329.63, 0.16f, 0.24f * sfxVolume)
        delay(140)
        playTone(261.63, 0.28f, 0.26f * sfxVolume)
    }

    fun playShoot(behavior: WeaponBehavior) {
        when (behavior) {
            WeaponBehavior.ENERGY_BOLT -> playAsync(680.0, 310.0, 0.08f, 0.22f)
            WeaponBehavior.BUBBLE -> playAsync(420.0, 760.0, 0.09f, 0.20f)
            WeaponBehavior.LASER_BEAM -> playAsync(1120.0, 420.0, 0.10f, 0.24f)
            WeaponBehavior.FREEZE_CRYSTAL -> playAsync(920.0, 610.0, 0.10f, 0.22f)
            WeaponBehavior.SHOCK_ARC -> playAsync(520.0, 960.0, 0.09f, 0.23f, noise = 0.25f)
            WeaponBehavior.PAINT_SPLAT -> playAsync(340.0, 210.0, 0.10f, 0.24f, noise = 0.18f)
            WeaponBehavior.NET_SNARE -> playAsync(480.0, 290.0, 0.10f, 0.22f)
            WeaponBehavior.PLASMA_ORB -> playAsync(260.0, 110.0, 0.18f, 0.30f)
        }
    }

    private fun canPlaySfx(): Boolean = sfxEnabled && sfxVolume > 0.01f

    private fun playAsync(
        startFreq: Double,
        endFreq: Double,
        durationSec: Float,
        gain: Float,
        noise: Float = 0f
    ) {
        if (!canPlaySfx()) return
        scope.launch {
            playSweep(startFreq, endFreq, durationSec, gain * sfxVolume, noise)
        }
    }

    private fun playSweep(
        startFreq: Double,
        endFreq: Double,
        durationSec: Float,
        gain: Float,
        noise: Float
    ) {
        val count = (sampleRate * durationSec).toInt().coerceAtLeast(64)
        val pcm = ShortArray(count)
        var phase = 0.0
        var seed = 1337
        for (i in 0 until count) {
            val t = i.toFloat() / count
            val freq = startFreq + (endFreq - startFreq) * t
            phase += 2.0 * PI * freq / sampleRate
            val env = exp(-t * 3.8).toFloat()
            val clean = sin(phase)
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
            val main = if (wave == 1) (sin(p1) * 0.7 + sin(p1 * 2.0) * 0.25) else sin(p1)
            val low = if (bassFreq > 0.0) {
                p2 += 2.0 * PI * bassFreq / sampleRate
                sin(p2) * 0.35
            } else 0.0
            val attack = (t / 0.08f).coerceAtMost(1f)
            val decay = exp(-t * 3.2).toFloat()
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
