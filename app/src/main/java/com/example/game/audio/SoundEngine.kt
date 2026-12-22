package com.example.game.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.example.game.data.GameSettings
import com.example.game.data.WeaponClass
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

/**
 * Procedural PCM Audio Synthesizer for crisp tactical FPS sound effects.
 * Synthesizes realistic gunshots, suppressed shots, hitmarkers, headshots,
 * reload clicks, footsteps, grenades, UI clicks, and killstreak chimes with zero missing assets.
 */
class SoundEngine(context: Context) {

    private val sampleRate = 22050
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val vibrator: Vibrator? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        (context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
    } else {
        @Suppress("DEPRECATION")
        context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

    @Volatile var settings: GameSettings = GameSettings()

    private val samples = mutableMapOf<String, ShortArray>()

    init {
        scope.launch {
            samples["shot_ar"] = synthGunshot(duration = 0.24f, lowFreq = 95f, decay = 18f, crackGain = 0.92f)
            samples["shot_ak"] = synthGunshot(duration = 0.28f, lowFreq = 72f, decay = 14f, crackGain = 0.98f)
            samples["shot_smg"] = synthGunshot(duration = 0.14f, lowFreq = 135f, decay = 28f, crackGain = 0.78f)
            samples["shot_sniper"] = synthGunshot(duration = 0.52f, lowFreq = 54f, decay = 7.5f, crackGain = 1.0f)
            samples["shot_shotgun"] = synthGunshot(duration = 0.36f, lowFreq = 62f, decay = 10.5f, crackGain = 1.0f)
            samples["shot_pistol"] = synthGunshot(duration = 0.16f, lowFreq = 145f, decay = 24f, crackGain = 0.72f)
            samples["shot_suppressed"] = synthSuppressed()
            samples["hitmarker"] = synthTone(0.055f, 1850f, 1200f, 0.55f, noiseMix = 0.35f, decay = 55f)
            samples["headshot"] = synthHeadshot()
            samples["kill_confirm"] = synthKillConfirm()
            samples["reload_out"] = synthTone(0.08f, 620f, 280f, 0.42f, noiseMix = 0.45f, decay = 36f)
            samples["reload_in"] = synthTone(0.11f, 340f, 880f, 0.52f, noiseMix = 0.50f, decay = 28f)
            samples["footstep"] = synthTone(0.09f, 125f, 55f, 0.22f, noiseMix = 0.75f, decay = 32f)
            samples["slide"] = synthTone(0.32f, 280f, 120f, 0.26f, noiseMix = 0.92f, decay = 6f)
            samples["grenade_boom"] = synthExplosion()
            samples["ui_click"] = synthTone(0.045f, 920f, 640f, 0.30f, noiseMix = 0.08f, decay = 60f)
            samples["ui_equip"] = synthTone(0.10f, 480f, 980f, 0.36f, noiseMix = 0.25f, decay = 24f)
            samples["player_hit"] = synthTone(0.14f, 150f, 70f, 0.48f, noiseMix = 0.65f, decay = 18f)
        }
    }

    fun playGunshot(weaponId: String, weaponClass: WeaponClass, suppressed: Boolean, volumeScale: Float = 1f) {
        val key = when {
            suppressed -> "shot_suppressed"
            weaponId == "ak47" -> "shot_ak"
            weaponClass == WeaponClass.ASSAULT -> "shot_ar"
            weaponClass == WeaponClass.SMG -> "shot_smg"
            weaponClass == WeaponClass.SNIPER -> "shot_sniper"
            weaponClass == WeaponClass.SHOTGUN -> "shot_shotgun"
            else -> "shot_pistol"
        }
        play(key, volumeScale)
        if (volumeScale > 0.7f) vibrate(if (weaponClass == WeaponClass.SNIPER || weaponClass == WeaponClass.SHOTGUN) 34L else 14L, 120)
    }

    fun playHitmarker(headshot: Boolean) {
        play(if (headshot) "headshot" else "hitmarker", 0.95f)
        vibrate(if (headshot) 24L else 10L, if (headshot) 180 else 90)
    }

    fun playKillConfirm() {
        play("kill_confirm", 0.92f)
        vibrate(36L, 210)
    }

    fun playReloadOut() = play("reload_out", 0.75f)
    fun playReloadIn() = play("reload_in", 0.85f)
    fun playFootstep(sprint: Boolean) = play("footstep", if (sprint) 0.50f else 0.30f)
    fun playSlide() = play("slide", 0.55f)
    fun playExplosion(volumeScale: Float = 1f) {
        play("grenade_boom", volumeScale)
        vibrate(65L, 230)
    }
    fun playPlayerHit() {
        play("player_hit", 0.75f)
        vibrate(28L, 160)
    }
    fun playUiClick() = play("ui_click", 0.65f)
    fun playUiEquip() = play("ui_equip", 0.75f)

    private fun play(key: String, scale: Float) {
        val pcm = samples[key] ?: return
        val s = settings
        val vol = (s.masterVolume * s.sfxVolume * scale).coerceIn(0f, 1f)
        if (vol < 0.01f) return
        scope.launch {
            try {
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
                    .setBufferSizeInBytes(pcm.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(pcm, 0, pcm.size)
                track.setVolume(vol)
                track.play()
                val sleepMs = ((pcm.size.toFloat() / sampleRate) * 1000f).toLong() + 40L
                kotlinx.coroutines.delay(sleepMs)
                track.stop()
                track.release()
            } catch (_: Exception) {
                // Audio device may be unavailable on headless containers
            }
        }
    }

    private fun vibrate(durationMs: Long, amplitude: Int) {
        if (!settings.hapticsEnabled) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createOneShot(durationMs, amplitude.coerceIn(1, 255)))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(durationMs)
            }
        } catch (_: Exception) {}
    }

    private fun synthGunshot(duration: Float, lowFreq: Float, decay: Float, crackGain: Float): ShortArray {
        val len = (sampleRate * duration).toInt()
        val out = ShortArray(len)
        val rng = Random(lowFreq.toInt())
        var lp = 0f
        for (i in 0 until len) {
            val t = i.toFloat() / sampleRate
            val env = exp(-t * decay)
            val snapEnv = exp(-t * decay * 3.8f)
            val body = sin(2.0 * PI * (lowFreq * (1.4f - 0.8f * (t / duration))).toDouble() * t).toFloat() * env
            val white = rng.nextFloat() * 2f - 1f
            lp += 0.28f * (white - lp)
            val crack = (white * 0.72f + lp * 0.28f) * snapEnv * crackGain
            val tail = lp * exp(-t * (decay * 0.45f)) * 0.42f
            val sample = (body * 0.65f + crack + tail).coerceIn(-1f, 1f)
            out[i] = (sample * 31000f).toInt().toShort()
        }
        return out
    }

    private fun synthSuppressed(): ShortArray {
        val duration = 0.14f
        val len = (sampleRate * duration).toInt()
        val out = ShortArray(len)
        val rng = Random(77)
        var lp = 0f
        for (i in 0 until len) {
            val t = i.toFloat() / sampleRate
            val env = exp(-t * 32f)
            val puff = rng.nextFloat() * 2f - 1f
            lp += 0.14f * (puff - lp)
            val bolt = sin(2.0 * PI * 210.0 * t).toFloat() * exp(-t * 48f) * 0.35f
            val sample = (lp * env * 1.15f + bolt + puff * exp(-t * 65f) * 0.22f).coerceIn(-1f, 1f)
            out[i] = (sample * 22000f).toInt().toShort()
        }
        return out
    }

    private fun synthTone(duration: Float, fStart: Float, fEnd: Float, gain: Float, noiseMix: Float, decay: Float): ShortArray {
        val len = (sampleRate * duration).toInt()
        val out = ShortArray(len)
        val rng = Random(fStart.toInt())
        var phase = 0.0
        for (i in 0 until len) {
            val t = i.toFloat() / sampleRate
            val frac = i.toFloat() / len
            val freq = fStart + (fEnd - fStart) * frac
            phase += 2.0 * PI * freq / sampleRate
            val env = exp(-t * decay)
            val n = rng.nextFloat() * 2f - 1f
            val tone = sin(phase).toFloat()
            val sample = ((tone * (1f - noiseMix) + n * noiseMix) * env * gain).coerceIn(-1f, 1f)
            out[i] = (sample * 28000f).toInt().toShort()
        }
        return out
    }

    private fun synthHeadshot(): ShortArray {
        val len = (sampleRate * 0.16f).toInt()
        val out = ShortArray(len)
        for (i in 0 until len) {
            val t = i.toFloat() / sampleRate
            val env = exp(-t * 28f)
            val ding = sin(2.0 * PI * 2340.0 * t).toFloat() * 0.55f +
                sin(2.0 * PI * 3520.0 * t).toFloat() * 0.35f
            out[i] = ((ding * env).coerceIn(-1f, 1f) * 29000f).toInt().toShort()
        }
        return out
    }

    private fun synthKillConfirm(): ShortArray {
        val len = (sampleRate * 0.28f).toInt()
        val out = ShortArray(len)
        for (i in 0 until len) {
            val t = i.toFloat() / sampleRate
            val note1 = if (t < 0.09f) sin(2.0 * PI * 880.0 * t).toFloat() * exp(-t * 20f) else 0f
            val note2 = if (t >= 0.06f) sin(2.0 * PI * 1320.0 * (t - 0.06f)).toFloat() * exp(-(t - 0.06f) * 14f) else 0f
            out[i] = (((note1 + note2) * 0.65f).coerceIn(-1f, 1f) * 28000f).toInt().toShort()
        }
        return out
    }

    private fun synthExplosion(): ShortArray {
        val len = (sampleRate * 0.85f).toInt()
        val out = ShortArray(len)
        val rng = Random(999)
        var lp = 0f
        for (i in 0 until len) {
            val t = i.toFloat() / sampleRate
            val w = rng.nextFloat() * 2f - 1f
            lp += 0.06f * (w - lp)
            val sub = sin(2.0 * PI * (58f - 28f * t) * t).toFloat() * exp(-t * 4.5f) * 0.72f
            val roar = lp * exp(-t * 3.8f) * 1.4f
            out[i] = ((sub + roar).coerceIn(-1f, 1f) * 31500f).toInt().toShort()
        }
        return out
    }

    fun release() {
        scope.cancel()
    }
}
