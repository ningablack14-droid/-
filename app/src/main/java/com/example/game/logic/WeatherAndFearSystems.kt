package com.example.game.logic

import com.example.game.model.JinnAiState
import com.example.game.model.WeatherState
import kotlin.math.sin
import kotlin.random.Random

class WeatherSystem {
    private var stormClock = 0f
    private var nextLightningIn = 9.5f
    private var thunderDelay = -1f
    private val rng = Random(2026)

    data class WeatherTickResult(
        val state: WeatherState,
        val lightningTriggeredNow: Boolean,
        val thunderBoomNow: Boolean
    )

    fun update(dt: Float, isOutside: Boolean, jinnState: JinnAiState): WeatherTickResult {
        stormClock += dt
        val stormWave = 0.55f + 0.45f * sin(stormClock * 0.08f)
        val rain = (0.45f + stormWave * 0.50f).coerceIn(0.35f, 1.0f)
        val wind = (0.35f + stormWave * 0.60f).coerceIn(0.25f, 1.0f)

        var lightningFlash = 0f
        var lightningTriggeredNow = false
        nextLightningIn -= dt
        if (nextLightningIn <= 0f) {
            lightningTriggeredNow = true
            lightningFlash = 0.95f
            nextLightningIn = rng.nextFloat() * 14f + 8f
            thunderDelay = rng.nextFloat() * 1.4f + 0.5f
        } else if (nextLightningIn > 0f && thunderDelay > 0f) {
            // Brief secondary flicker tail right after flash
            lightningFlash = (thunderDelay * 0.35f).coerceIn(0f, 0.45f)
        }

        var thunderBoomNow = false
        if (thunderDelay >= 0f) {
            thunderDelay -= dt
            if (thunderDelay <= 0f) {
                thunderDelay = -1f
                thunderBoomNow = true
            }
        }

        val baseFog = if (isOutside) 0.052f else 0.022f
        val jinnFogBoost = if (jinnState == JinnAiState.CHASING || jinnState == JinnAiState.APPEARANCE_SCARE) 0.026f else 0f
        val fogDensity = baseFog + stormWave * 0.014f + jinnFogBoost

        return WeatherTickResult(
            state = WeatherState(
                rainIntensity = rain,
                windStrength = wind,
                fogDensity = fogDensity,
                lightningFlash = lightningFlash,
                thunderPendingDelay = thunderDelay,
                isOutside = isOutside
            ),
            lightningTriggeredNow = lightningTriggeredNow,
            thunderBoomNow = thunderBoomNow
        )
    }
}

class FearSystem {
    fun updateFear(
        currentFear: Float,
        dt: Float,
        flashlightOn: Boolean,
        batteryLevel: Float,
        generatorRunning: Boolean,
        isOutside: Boolean,
        isHiding: Boolean,
        jinnDistance: Float,
        jinnVisible: Boolean,
        jinnState: JinnAiState,
        thunderBoomNow: Boolean
    ): Float {
        var delta = 0f

        // Darkness builds dread
        val inDark = !flashlightOn && !generatorRunning
        if (inDark && !isHiding) {
            delta += 2.6f * dt
        } else if (flashlightOn && batteryLevel > 10f && jinnState != JinnAiState.CHASING) {
            delta -= 1.8f * dt
        }

        // Generator lit rooms soothe fear slightly
        if (generatorRunning && !isOutside && jinnState != JinnAiState.CHASING) {
            delta -= 2.2f * dt
        }

        // Cemetery outside is inherently scarier
        if (isOutside) {
            delta += 0.9f * dt
        }

        // Jinn proximity & direct sight spike fear rapidly
        if (jinnVisible) {
            val prox = ((12f - jinnDistance).coerceAtLeast(0f) / 12f)
            delta += (4.5f + prox * 11f) * dt
        }
        if (jinnState == JinnAiState.CHASING) {
            delta += 9.5f * dt
        } else if (jinnState == JinnAiState.SEARCHING_HIDING && isHiding) {
            delta += 4.2f * dt
        } else if (isHiding && jinnDistance > 7f) {
            // Catching breath safely inside closet/under bed
            delta -= 4.5f * dt
        }

        var next = currentFear + delta
        if (thunderBoomNow) next += 6f
        return next.coerceIn(0f, 100f)
    }
}
