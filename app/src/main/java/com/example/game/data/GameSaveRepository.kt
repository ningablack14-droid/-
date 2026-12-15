package com.example.game.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.game.model.AppLanguage
import com.example.game.model.ChapterId
import com.example.game.model.GameSaveData
import com.example.game.model.GameSettings
import com.example.game.model.GraphicsQuality
import kotlinx.coroutines.flow.first

private val Context.gameDataStore by preferencesDataStore(name = "abandoned_house_prefs")

class GameSaveRepository(private val context: Context) {

    private object Keys {
        val SFX_VOL = floatPreferencesKey("sfx_vol")
        val MUSIC_VOL = floatPreferencesKey("music_vol")
        val QUALITY = stringPreferencesKey("quality")
        val CAM_SENS = floatPreferencesKey("cam_sens")
        val GYRO_ON = booleanPreferencesKey("gyro_on")
        val GYRO_SENS = floatPreferencesKey("gyro_sens")
        val VIBRATION = booleanPreferencesKey("vibration")
        val SUBTITLES = booleanPreferencesKey("subtitles")
        val LANGUAGE = stringPreferencesKey("language")
        val SAVE_DATA = stringPreferencesKey("game_save_v1")
    }

    suspend fun loadSettings(): GameSettings {
        val prefs = context.gameDataStore.data.first()
        return GameSettings(
            sfxVolume = prefs[Keys.SFX_VOL] ?: 0.85f,
            musicVolume = prefs[Keys.MUSIC_VOL] ?: 0.70f,
            quality = prefs[Keys.QUALITY]?.let { runCatching { GraphicsQuality.valueOf(it) }.getOrNull() }
                ?: GraphicsQuality.MEDIUM,
            cameraSensitivity = prefs[Keys.CAM_SENS] ?: 1.0f,
            gyroEnabled = prefs[Keys.GYRO_ON] ?: false,
            gyroSensitivity = prefs[Keys.GYRO_SENS] ?: 0.85f,
            vibrationEnabled = prefs[Keys.VIBRATION] ?: true,
            subtitlesEnabled = prefs[Keys.SUBTITLES] ?: true,
            language = prefs[Keys.LANGUAGE]?.let { runCatching { AppLanguage.valueOf(it) }.getOrNull() }
                ?: AppLanguage.ARABIC
        )
    }

    suspend fun saveSettings(settings: GameSettings) {
        context.gameDataStore.edit { p ->
            p[Keys.SFX_VOL] = settings.sfxVolume
            p[Keys.MUSIC_VOL] = settings.musicVolume
            p[Keys.QUALITY] = settings.quality.name
            p[Keys.CAM_SENS] = settings.cameraSensitivity
            p[Keys.GYRO_ON] = settings.gyroEnabled
            p[Keys.GYRO_SENS] = settings.gyroSensitivity
            p[Keys.VIBRATION] = settings.vibrationEnabled
            p[Keys.SUBTITLES] = settings.subtitlesEnabled
            p[Keys.LANGUAGE] = settings.language.name
        }
    }

    suspend fun hasSave(): Boolean {
        val prefs = context.gameDataStore.data.first()
        return !prefs[Keys.SAVE_DATA].isNullOrBlank()
    }

    suspend fun saveGame(data: GameSaveData) {
        context.gameDataStore.edit { it[Keys.SAVE_DATA] = encodeSaveJson(data) }
    }

    suspend fun loadGame(): GameSaveData? {
        val raw = context.gameDataStore.data.first()[Keys.SAVE_DATA] ?: return null
        return decodeSaveJson(raw)
    }

    suspend fun clearSave() {
        context.gameDataStore.edit { it.remove(Keys.SAVE_DATA) }
    }

    companion object {
        fun encodeSaveJson(data: GameSaveData): String {
            return buildString {
                appendLine("px=${data.playerX}")
                appendLine("py=${data.playerY}")
                appendLine("pz=${data.playerZ}")
                appendLine("yaw=${data.yaw}")
                appendLine("pitch=${data.pitch}")
                appendLine("chapter=${data.currentChapter.name}")
                appendLine("fear=${data.fearLevel}")
                appendLine("battery=${data.batteryLevel}")
                appendLine("flash=${data.flashlightOn}")
                appendLine("health=${data.playerHealth}")
                appendLine("gen=${data.generatorRunning}")
                appendLine("secret=${data.secretWallOpen}")
                appendLine("items=${data.collectedItemIds.joinToString(",")}")
                appendLine("doorsOpen=${data.openedDoorIds.joinToString(",")}")
                appendLine("doorsUnlocked=${data.unlockedDoorIds.joinToString(",")}")
                appendLine("drawersOpen=${data.openedDrawerIds.joinToString(",")}")
                appendLine("puzzles=${data.solvedPuzzles.joinToString(",")}")
                appendLine("events=${data.triggeredEvents.joinToString(",")}")
                appendLine("photoPieces=${data.photoPiecesPlaced.joinToString(",")}")
            }
        }

        fun decodeSaveJson(raw: String): GameSaveData? {
            return runCatching {
                val map = raw.lines()
                    .filter { it.contains('=') }
                    .associate {
                        val idx = it.indexOf('=')
                        it.substring(0, idx) to it.substring(idx + 1)
                    }
                fun list(k: String): List<String> =
                    map[k]?.split(',')?.filter { it.isNotBlank() } ?: emptyList()

                GameSaveData(
                    playerX = map.getValue("px").toFloat(),
                    playerY = map.getValue("py").toFloat(),
                    playerZ = map.getValue("pz").toFloat(),
                    yaw = map.getValue("yaw").toFloat(),
                    pitch = map.getValue("pitch").toFloat(),
                    currentChapter = ChapterId.valueOf(map.getValue("chapter")),
                    fearLevel = map.getValue("fear").toFloat(),
                    batteryLevel = map.getValue("battery").toFloat(),
                    flashlightOn = map.getValue("flash").toBooleanStrict(),
                    playerHealth = map.getValue("health").toFloat(),
                    generatorRunning = map.getValue("gen").toBooleanStrict(),
                    secretWallOpen = map.getValue("secret").toBooleanStrict(),
                    collectedItemIds = list("items"),
                    openedDoorIds = list("doorsOpen"),
                    unlockedDoorIds = list("doorsUnlocked"),
                    openedDrawerIds = list("drawersOpen"),
                    solvedPuzzles = list("puzzles"),
                    triggeredEvents = list("events"),
                    photoPiecesPlaced = list("photoPieces").mapNotNull { it.toIntOrNull() }
                )
            }.getOrNull()
        }
    }
}
