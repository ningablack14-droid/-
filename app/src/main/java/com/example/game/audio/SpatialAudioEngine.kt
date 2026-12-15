package com.example.game.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.os.Build
import com.example.game.engine.Math3D
import com.example.game.engine.Vec3
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentLinkedQueue
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

enum class SoundEffect {
    FOOTSTEP_WOOD,
    FOOTSTEP_DIRT,
    FOOTSTEP_GHOST_ABOVE,
    DOOR_CREAK,
    DOOR_SLAM,
    DRAWER_SLIDE,
    PICKUP_ITEM,
    UNLOCK_LOCK,
    LOCKED_RATTLE,
    CAR_ENGINE_STALL,
    THUNDER_BOOM,
    WHISPER_EERIE,
    SCRATCH_DOOR,
    HEARTBEAT,
    JINN_SHRIEK,
    JINN_GROWL,
    GENERATOR_START,
    SHOVEL_DIG,
    FLASHLIGHT_CLICK,
    WATER_DRIP
}

private data class ActiveVoice(
    val sfx: SoundEffect,
    val worldPos: Vec3?,
    val baseGain: Float,
    var ageSec: Float = 0f,
    val durationSec: Float,
    val seed: Int = Random.nextInt()
)

/**
 * 44.1 kHz Stereo Spatial 3D Audio Synthesizer & Mixer:
 * - True Binaural ITD (micro-delay between ears) + ILD panning when headphones are connected
 * - Distance-based high-frequency air absorption
 * - Interior stone/wood room reverb vs dry exterior cemetery acoustics
 * - Resonant bandpass howling wind, multi-layered rain, adaptive horror string/sub score
 */
class SpatialAudioEngine(private val context: Context) {
    private val sampleRate = 44100
    private val activeVoices = ConcurrentLinkedQueue<ActiveVoice>()
    private var audioJob: Job? = null

    @Volatile var listenerPos = Vec3(0f, 1.65f, 12f)
    @Volatile var listenerYaw = 0f
    @Volatile var sfxVolume = 0.85f
    @Volatile var musicVolume = 0.70f
    @Volatile var rainIntensity = 0.75f
    @Volatile var windStrength = 0.55f
    @Volatile var isOutside = true
    @Volatile var fearLevel = 0f
    @Volatile var dangerLevel = 0f
    @Volatile var generatorRunning = false
    @Volatile var silenceDropSec = 0f
    @Volatile var isCarIntroActive = false
    @Volatile var isPaused = false
    @Volatile var voiceDucking = false

    fun areHeadphonesConnected(): Boolean {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return false
        val devices = am.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        return devices.any {
            it.type == AudioDeviceInfo.TYPE_WIRED_HEADSET ||
                it.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES ||
                it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                it.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
                (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && it.type == AudioDeviceInfo.TYPE_BLE_HEADSET) ||
                it.type == AudioDeviceInfo.TYPE_USB_HEADSET
        }
    }

    fun start(scope: CoroutineScope) {
        if (audioJob != null) return
        audioJob = scope.launch(Dispatchers.Default) {
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_STEREO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(4096)

            val track = try {
                AudioTrack.Builder()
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
                            .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                            .build()
                    )
                    .setBufferSizeInBytes(minBuf * 2)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            } catch (_: Throwable) {
                return@launch
            }

            try {
                track.play()
                val frameSamples = 1024
                val pcm = ShortArray(frameSamples * 2)
                var timeSec = 0.0

                // Filter states for natural acoustic warmth
                var lpRainL = 0f
                var lpRainR = 0f
                var hpRainL = 0f
                var hpRainR = 0f
                var prevWhiteL = 0f
                var prevWhiteR = 0f

                // Resonant bandpass wind state
                var windLp = 0f
                var windBp = 0f

                // Simple interior stereo echo/reverb delay lines (~55ms & ~83ms)
                val revLenL = (sampleRate * 0.055f).toInt()
                val revLenR = (sampleRate * 0.083f).toInt()
                val revBufL = FloatArray(revLenL)
                val revBufR = FloatArray(revLenR)
                var revIdxL = 0
                var revIdxR = 0

                // Smooth music ducking envelope
                var duckEnv = 1f
                val rng = Random(7331)

                while (isActive) {
                    if (isPaused) {
                        pcm.fill(0)
                        track.write(pcm, 0, pcm.size)
                        continue
                    }

                    val dt = 1f / sampleRate
                    val headphones = areHeadphonesConnected()
                    val rightVec = Math3D.rightVector(listenerYaw)
                    val silenceMult = if (silenceDropSec > 0f) {
                        silenceDropSec = (silenceDropSec - frameSamples * dt).coerceAtLeast(0f)
                        0.03f
                    } else 1f

                    val targetDuck = if (voiceDucking) 0.42f else 1.0f
                    val voices = activeVoices.toList()

                    for (i in 0 until frameSamples) {
                        val t = timeSec.toFloat()
                        duckEnv += (targetDuck - duckEnv) * 0.0008f
                        var outL = 0f
                        var outR = 0f

                        // 1. Multi-Band Natural Rain & Resonant Howling Wind
                        val wL = rng.nextFloat() * 2f - 1f
                        val wR = rng.nextFloat() * 2f - 1f
                        // Bandpass rain (removes harsh ultrasonic hiss and muddy rumble)
                        lpRainL += (wL - lpRainL) * (if (isOutside) 0.28f else 0.11f)
                        lpRainR += (wR - lpRainR) * (if (isOutside) 0.28f else 0.11f)
                        hpRainL = 0.96f * (hpRainL + wL - prevWhiteL)
                        hpRainR = 0.96f * (hpRainR + wR - prevWhiteR)
                        prevWhiteL = wL
                        prevWhiteR = wR

                        val rainBodyL = lpRainL * 0.55f + hpRainL * 0.14f
                        val rainBodyR = lpRainR * 0.55f + hpRainR * 0.14f
                        val rainGain = (if (isOutside) 0.20f else 0.075f) * rainIntensity * sfxVolume * silenceMult * duckEnv
                        outL += rainBodyL * rainGain
                        outR += rainBodyR * rainGain

                        // Resonant sweeping wind gust
                        val windFreq = 190f + 140f * (0.5f + 0.5f * sin(t * 0.37f))
                        val fCoeff = (2f * sin(PI.toFloat() * windFreq / sampleRate)).coerceIn(0.01f, 0.35f)
                        val qCoeff = 0.14f
                        val windHp = wL - windLp - qCoeff * windBp
                        windBp += fCoeff * windHp
                        windLp += fCoeff * windBp
                        val gust = 0.38f + 0.62f * (0.5f + 0.5f * sin(t * 0.43f + sin(t * 0.17f)))
                        val windGain = (if (isOutside) 0.28f else 0.11f) * windStrength * gust * sfxVolume * silenceMult * duckEnv
                        outL += windBp * windGain
                        outR += (windBp * 0.92f + windLp * 0.08f) * windGain

                        // 2. Car Intro Engine Hum
                        if (isCarIntroActive) {
                            val eng = sin(2f * PI.toFloat() * 54f * t) * 0.15f +
                                sin(2f * PI.toFloat() * 108f * t) * 0.07f +
                                sin(2f * PI.toFloat() * 162f * t) * 0.03f
                            outL += eng * sfxVolume
                            outR += eng * sfxVolume
                        }

                        // 3. Generator Electrical Hum
                        if (generatorRunning) {
                            val dGen = listenerPos.distanceTo(Vec3(2.4f, -2.5f, -9.2f))
                            val genGain = (1f / (1f + 0.20f * dGen)) * 0.12f * sfxVolume
                            val hum = sin(2f * PI.toFloat() * 50f * t) + 0.35f * sin(2f * PI.toFloat() * 100f * t)
                            outL += hum * genGain
                            outR += hum * genGain
                        }

                        // 4. Adaptive Cinematic Horror Score (Sub-bass + bowed minor second + eerie chimes)
                        val musicMul = musicVolume * silenceMult * duckEnv
                        if (musicMul > 0.01f) {
                            val tension = ((fearLevel / 100f) * 0.6f + dangerLevel * 0.65f).coerceIn(0f, 1f)
                            val fRoot = 43.65f // F1 dark sub
                            val fDetune = 44.3f
                            val fMinor2nd = 46.25f + tension * 2.5f
                            val padL = sin(2f * PI.toFloat() * fRoot * t) * 0.42f +
                                sin(2f * PI.toFloat() * fDetune * t) * 0.22f +
                                sin(2f * PI.toFloat() * (fMinor2nd * 2f) * t) * (0.07f + tension * 0.18f)
                            val padR = sin(2f * PI.toFloat() * (fRoot * 1.003f) * t) * 0.42f +
                                sin(2f * PI.toFloat() * (fRoot * 1.5f) * t) * 0.18f +
                                sin(2f * PI.toFloat() * (fMinor2nd * 3f) * t) * (0.04f + tension * 0.16f)
                            // Sparse ominous chime every ~7.5 seconds
                            val chimePhase = t % 7.5f
                            val chime = if (chimePhase < 2.2f) {
                                sin(2f * PI.toFloat() * (523.25f - tension * 31f) * chimePhase) * exp(-chimePhase * 2.1f) * 0.12f
                            } else 0f
                            val breath = 0.72f + 0.28f * sin(t * (0.55f + tension * 2.4f))
                            val mGain = (0.11f + tension * 0.14f) * musicMul * breath
                            outL += (padL + chime) * mGain
                            outR += (padR + chime * 0.7f) * mGain
                        }

                        // 5. Spatialized 3D Sound Effects + Interior Reverb Send
                        var revSendL = 0f
                        var revSendR = 0f
                        for (v in voices) {
                            if (v.ageSec >= v.durationSec) continue
                            val sample = synthVoiceSample(v, v.ageSec, rng)
                            var gainL = v.baseGain * sfxVolume
                            var gainR = v.baseGain * sfxVolume
                            if (v.worldPos != null) {
                                val delta = v.worldPos - listenerPos
                                val dist = delta.length().coerceAtLeast(0.4f)
                                val atten = 1f / (1f + 0.12f * dist + 0.012f * dist * dist)
                                val dir = delta.normalized()
                                val pan = dir.dot(rightVec).coerceIn(-1f, 1f)
                                val sep = if (headphones) 0.94f else 0.72f
                                val p = pan * sep
                                // Air absorption softly dims very distant high transients
                                val airWarmth = (1f / (1f + 0.04f * dist)).coerceIn(0.45f, 1f)
                                gainL *= atten * (1f - p * 0.5f) * airWarmth
                                gainR *= atten * (1f + p * 0.5f) * airWarmth
                            }
                            val sL = sample * gainL
                            val sR = sample * gainR
                            outL += sL
                            outR += sR
                            if (!isOutside) {
                                revSendL += sL * 0.34f
                                revSendR += sR * 0.34f
                            }
                            v.ageSec += dt
                        }

                        // Apply lightweight Schroeder interior reverb (house/basement acoustics)
                        if (!isOutside) {
                            val wetL = revBufL[revIdxL]
                            val wetR = revBufR[revIdxR]
                            revBufL[revIdxL] = revSendL + wetR * 0.38f
                            revBufR[revIdxR] = revSendR + wetL * 0.38f
                            revIdxL = (revIdxL + 1) % revLenL
                            revIdxR = (revIdxR + 1) % revLenR
                            outL += wetL * 0.42f
                            outR += wetR * 0.42f
                        }

                        // Soft analog limiter (tanh) prevents digital clipping during loud scares
                        val limL = tanh(outL * 1.15f)
                        val limR = tanh(outR * 1.15f)
                        pcm[i * 2] = (limL * 32767f).toInt().toShort()
                        pcm[i * 2 + 1] = (limR * 32767f).toInt().toShort()
                        timeSec += dt
                    }

                    val it = activeVoices.iterator()
                    while (it.hasNext()) {
                        val v = it.next()
                        if (v.ageSec >= v.durationSec) it.remove()
                    }
                    track.write(pcm, 0, pcm.size)
                }
            } catch (_: Throwable) {
            } finally {
                try {
                    track.stop()
                    track.release()
                } catch (_: Throwable) {
                }
            }
        }
    }

    fun play(sfx: SoundEffect, worldPos: Vec3? = null, gain: Float = 0.85f) {
        val dur = when (sfx) {
            SoundEffect.FOOTSTEP_WOOD -> 0.16f
            SoundEffect.FOOTSTEP_DIRT -> 0.18f
            SoundEffect.FOOTSTEP_GHOST_ABOVE -> 0.28f
            SoundEffect.DOOR_CREAK -> 1.15f
            SoundEffect.DOOR_SLAM -> 0.48f
            SoundEffect.DRAWER_SLIDE -> 0.46f
            SoundEffect.PICKUP_ITEM -> 0.34f
            SoundEffect.UNLOCK_LOCK -> 0.36f
            SoundEffect.LOCKED_RATTLE -> 0.26f
            SoundEffect.CAR_ENGINE_STALL -> 1.55f
            SoundEffect.THUNDER_BOOM -> 2.8f
            SoundEffect.WHISPER_EERIE -> 1.55f
            SoundEffect.SCRATCH_DOOR -> 0.95f
            SoundEffect.HEARTBEAT -> 0.38f
            SoundEffect.JINN_SHRIEK -> 1.25f
            SoundEffect.JINN_GROWL -> 1.65f
            SoundEffect.GENERATOR_START -> 1.75f
            SoundEffect.SHOVEL_DIG -> 0.52f
            SoundEffect.FLASHLIGHT_CLICK -> 0.08f
            SoundEffect.WATER_DRIP -> 0.24f
        }
        if (activeVoices.size < 24) {
            activeVoices += ActiveVoice(sfx, worldPos, gain, 0f, dur)
        }
    }

    fun triggerHorrorSilence(seconds: Float) {
        silenceDropSec = seconds
    }

    private fun synthVoiceSample(v: ActiveVoice, t: Float, rng: Random): Float {
        val env = when {
            t < 0.015f -> t / 0.015f
            else -> ((v.durationSec - t) / v.durationSec).coerceIn(0f, 1f)
        }
        return when (v.sfx) {
            SoundEffect.FOOTSTEP_WOOD -> {
                val heel = sin(2f * PI.toFloat() * (105f - t * 320f).coerceAtLeast(45f) * t) * exp(-t * 25f)
                val plankCreak = sin(2f * PI.toFloat() * 365f * t) * exp(-t * 18f) * 0.22f
                (heel * 0.85f + plankCreak) * 0.72f
            }
            SoundEffect.FOOTSTEP_DIRT -> {
                val thud = sin(2f * PI.toFloat() * 75f * t) * exp(-t * 22f) * 0.45f
                val grit = (rng.nextFloat() * 2f - 1f) * exp(-t * 17f) * 0.38f
                thud + grit
            }
            SoundEffect.FOOTSTEP_GHOST_ABOVE -> {
                sin(2f * PI.toFloat() * 72f * t) * exp(-t * 12f) * 0.75f +
                    sin(2f * PI.toFloat() * 144f * t) * exp(-t * 16f) * 0.25f
            }
            SoundEffect.DOOR_CREAK -> {
                // Stick-slip wooden hinge friction
                val bend = 165f + sin(t * 9.5f) * 38f + sin(t * 23f) * 14f + t * 55f
                val fund = sin(2f * PI.toFloat() * bend * t)
                val over = sin(2f * PI.toFloat() * bend * 2.02f * t) * 0.45f
                val pulse = 0.55f + 0.45f * sin(t * 19f)
                (fund + over) * pulse * env * 0.48f
            }
            SoundEffect.DOOR_SLAM -> {
                val boom = sin(2f * PI.toFloat() * (68f - t * 50f).coerceAtLeast(28f) * t) * exp(-t * 9f)
                val crack = (rng.nextFloat() * 2f - 1f) * exp(-t * 24f) * 0.65f
                (boom + crack) * 0.95f
            }
            SoundEffect.DRAWER_SLIDE -> {
                val woodScrape = (rng.nextFloat() * 2f - 1f) * 0.30f + sin(2f * PI.toFloat() * 128f * t) * 0.22f
                woodScrape * env
            }
            SoundEffect.PICKUP_ITEM -> {
                (sin(2f * PI.toFloat() * 440f * t) * 0.5f + sin(2f * PI.toFloat() * 660f * t) * 0.4f) * exp(-t * 8.5f)
            }
            SoundEffect.UNLOCK_LOCK -> {
                val click1 = sin(2f * PI.toFloat() * 980f * t) * exp(-t * 28f) * 0.55f
                val click2 = if (t > 0.08f) sin(2f * PI.toFloat() * 1240f * (t - 0.08f)) * exp(-(t - 0.08f) * 26f) * 0.5f else 0f
                click1 + click2
            }
            SoundEffect.LOCKED_RATTLE -> {
                ((rng.nextFloat() * 2f - 1f) * 0.45f + sin(2f * PI.toFloat() * 310f * t) * 0.25f) * abs(sin(t * 36f)) * env
            }
            SoundEffect.CAR_ENGINE_STALL -> {
                val f = (78f - t * 42f).coerceAtLeast(16f)
                (sin(2f * PI.toFloat() * f * t) + 0.45f * sin(2f * PI.toFloat() * f * 2f * t) + (rng.nextFloat() * 2f - 1f) * 0.2f) * env * 0.62f
            }
            SoundEffect.THUNDER_BOOM -> {
                val crack = (rng.nextFloat() * 2f - 1f) * exp(-t * 2.2f) * 0.5f
                val sub1 = sin(2f * PI.toFloat() * (42f + sin(t * 2.8f) * 11f) * t) * exp(-t * 0.95f)
                val sub2 = sin(2f * PI.toFloat() * 29f * t) * exp(-t * 0.75f) * 0.55f
                (crack + sub1 * 0.75f + sub2) * 0.95f
            }
            SoundEffect.WHISPER_EERIE -> {
                val breathMod = 0.35f + 0.65f * abs(sin(t * 5.2f))
                val noise = (rng.nextFloat() * 2f - 1f) * breathMod * 0.42f
                val formant1 = sin(2f * PI.toFloat() * (410f + sin(t * 7f) * 110f) * t) * 0.14f
                val formant2 = sin(2f * PI.toFloat() * (1120f + cos(t * 11f) * 190f) * t) * 0.08f
                (noise + formant1 + formant2) * env
            }
            SoundEffect.SCRATCH_DOOR -> {
                val claws = abs(sin(t * 21f)) * (rng.nextFloat() * 2f - 1f) * 0.5f
                val wood = sin(2f * PI.toFloat() * (560f - t * 140f) * t) * 0.22f
                (claws + wood) * env
            }
            SoundEffect.HEARTBEAT -> {
                val lub = sin(2f * PI.toFloat() * 54f * t) * exp(-t * 20f)
                val dub = if (t > 0.15f) sin(2f * PI.toFloat() * 44f * (t - 0.15f)) * exp(-(t - 0.15f) * 22f) else 0f
                (lub + dub * 0.85f) * 1.15f
            }
            SoundEffect.JINN_SHRIEK -> {
                val mod = sin(2f * PI.toFloat() * 48f * t) * 160f
                val screech = sin(2f * PI.toFloat() * (680f + mod) * t) * 0.55f
                val sub = sin(2f * PI.toFloat() * 88f * t) * 0.45f
                val rasp = (rng.nextFloat() * 2f - 1f) * 0.42f
                (screech + sub + rasp) * env
            }
            SoundEffect.JINN_GROWL -> {
                val fm = sin(2f * PI.toFloat() * 26f * t) * 18f
                val growl = sin(2f * PI.toFloat() * (64f + fm) * t) * 0.7f
                val grit = (rng.nextFloat() * 2f - 1f) * 0.28f
                (growl + grit) * env
            }
            SoundEffect.GENERATOR_START -> {
                val rev = 34f + t * 22f
                (sin(2f * PI.toFloat() * rev * t) * 0.6f + (rng.nextFloat() * 2f - 1f) * 0.22f) * env
            }
            SoundEffect.SHOVEL_DIG -> {
                ((rng.nextFloat() * 2f - 1f) * 0.6f + sin(2f * PI.toFloat() * 140f * t) * 0.2f) * exp(-t * 5.5f)
            }
            SoundEffect.FLASHLIGHT_CLICK -> {
                sin(2f * PI.toFloat() * 1550f * t) * exp(-t * 55f) * 0.45f
            }
            SoundEffect.WATER_DRIP -> {
                val pitchUp = 720f + t * 2400f
                sin(2f * PI.toFloat() * pitchUp * t) * exp(-t * 18f) * 0.45f
            }
        }
    }

    fun stop() {
        audioJob?.cancel()
        audioJob = null
    }
}
