package com.example.game.model

import com.example.game.engine.Vec3

enum class AppLanguage {
    ARABIC,
    ENGLISH
}

enum class GraphicsQuality(val scale: Float, val maxParticles: Int, val enableExtraPointLights: Boolean) {
    LOW(0.68f, 90, false),
    MEDIUM(0.85f, 180, true),
    HIGH(1.0f, 320, true)
}

enum class UiScreen {
    TITLE,
    LOADING,
    INTRO_CUTSCENE,
    PLAYING,
    ENDING
}

enum class ChapterId(val number: Int) {
    CHAPTER_1_ARRIVAL(1),
    CHAPTER_2_SECRETS(2),
    CHAPTER_3_JINN_CHASE(3),
    CHAPTER_4_CEMETERY_BASEMENT(4),
    CHAPTER_5_TRUTH_ESCAPE(5)
}

enum class EndingType {
    TRUTH_LIBERATION,
    DESPERATE_ESCAPE,
    CURSED_TRAPPED
}

enum class JinnAiState {
    DORMANT,
    PATROL,
    INVESTIGATING_NOISE,
    STALKING,
    APPEARANCE_SCARE,
    CHASING,
    SEARCHING_HIDING
}

enum class JinnScareType {
    NONE,
    CORRIDOR_STALK,
    FRONT_AMBUSH,
    WINDOW_PEEK,
    DOOR_REVEAL,
    MIRROR_REFLECTION,
    CEMETERY_WATCHER
}

enum class HidingType {
    CLOSET,
    UNDER_BED
}

enum class PuzzleType {
    NONE,
    PADLOCK_4_DIGIT,
    PHOTO_ASSEMBLY,
    SYMBOL_SEQUENCE,
    GENERATOR_SWITCHBOARD,
    FINAL_TRUTH_CHOICE
}

enum class ItemCategory {
    KEY,
    CLUE,
    TOOL,
    POWER,
    ARTIFACT
}

data class InventoryItem(
    val id: String,
    val nameAr: String,
    val nameEn: String,
    val descAr: String,
    val descEn: String,
    val category: ItemCategory,
    val readableContentAr: String? = null,
    val readableContentEn: String? = null
)

data class DoorState(
    val id: String,
    val position: Vec3,
    val hingeAxisY: Boolean = true,
    val isVerticalHatch: Boolean = false,
    val width: Float = 1.2f,
    val height: Float = 2.4f,
    val thickness: Float = 0.12f,
    val baseYaw: Float = 0f,
    val isLocked: Boolean = false,
    val requiredItemId: String? = null,
    val requiredPuzzleId: PuzzleType? = null,
    var isOpen: Boolean = false,
    var openProgress: Float = 0f,
    val nameAr: String,
    val nameEn: String,
    val triggersScareOnOpen: Boolean = false,
    val scareTriggered: Boolean = false
)

data class DrawerState(
    val id: String,
    val position: Vec3,
    val slideDir: Vec3,
    val isOpen: Boolean = false,
    val openProgress: Float = 0f,
    val containedItemId: String? = null,
    val itemCollected: Boolean = false,
    val nameAr: String,
    val nameEn: String
)

data class HidingSpot(
    val id: String,
    val type: HidingType,
    val approachPos: Vec3,
    val insideCamPos: Vec3,
    val peekYaw: Float,
    val peekPitch: Float,
    val nameAr: String,
    val nameEn: String
)

data class WorldPickup(
    val id: String,
    val itemId: String,
    val position: Vec3,
    val collected: Boolean = false,
    val requiresToolId: String? = null,
    val isBuried: Boolean = false
)

data class WorldPuzzleNode(
    val id: String,
    val puzzleType: PuzzleType,
    val position: Vec3,
    val solved: Boolean = false,
    val nameAr: String,
    val nameEn: String
)

data class GameSettings(
    val sfxVolume: Float = 0.85f,
    val musicVolume: Float = 0.70f,
    val quality: GraphicsQuality = GraphicsQuality.MEDIUM,
    val cameraSensitivity: Float = 1.0f,
    val gyroEnabled: Boolean = false,
    val gyroSensitivity: Float = 0.85f,
    val vibrationEnabled: Boolean = true,
    val subtitlesEnabled: Boolean = true,
    val language: AppLanguage = AppLanguage.ARABIC
)

data class WeatherState(
    val rainIntensity: Float = 0.75f,
    val windStrength: Float = 0.55f,
    val fogDensity: Float = 0.035f,
    val lightningFlash: Float = 0f,
    val thunderPendingDelay: Float = -1f,
    val isOutside: Boolean = false
)

data class SubtitleLine(
    val id: String,
    val textAr: String,
    val textEn: String,
    val speakerAr: String = "كريم",
    val speakerEn: String = "Karim",
    val durationSec: Float = 3.8f
)

data class PickupToast(
    val title: String,
    val description: String,
    val timestampMs: Long
)

data class GameHudState(
    val screen: UiScreen = UiScreen.TITLE,
    val loadingProgress: Float = 0f,
    val loadingTip: String = "",
    val introStageText: String = "",
    val introCanSkip: Boolean = true,
    val currentChapter: ChapterId = ChapterId.CHAPTER_1_ARRIVAL,
    val chapterTitle: String = "",
    val objectiveText: String = "",
    val zoneName: String = "",
    val fearLevel: Float = 12f,
    val stamina: Float = 100f,
    val flashlightOn: Boolean = true,
    val batteryLevel: Float = 100f,
    val isCrouching: Boolean = false,
    val isHiding: Boolean = false,
    val activeHidingSpot: HidingSpot? = null,
    val jinnState: JinnAiState = JinnAiState.DORMANT,
    val jinnDistance: Float = 99f,
    val dangerPulse: Float = 0f,
    val interactionPrompt: String? = null,
    val activeSubtitle: SubtitleLine? = null,
    val pickupToast: PickupToast? = null,
    val inventory: List<InventoryItem> = emptyList(),
    val discoveredCluesCount: Int = 0,
    val generatorRunning: Boolean = false,
    val secretWallOpen: Boolean = false,
    val solvedPuzzles: Set<PuzzleType> = emptySet(),
    val activePuzzle: PuzzleType = PuzzleType.NONE,
    val showInventory: Boolean = false,
    val showPauseMenu: Boolean = false,
    val showSettings: Boolean = false,
    val hasSaveFile: Boolean = false,
    val headphonesConnected: Boolean = false,
    val weather: WeatherState = WeatherState(),
    val ending: EndingType? = null,
    val playerHealth: Float = 100f,
    val autoSaveBadgeVisible: Boolean = false
)

data class GameSaveData(
    val playerX: Float,
    val playerY: Float,
    val playerZ: Float,
    val yaw: Float,
    val pitch: Float,
    val currentChapter: ChapterId,
    val fearLevel: Float,
    val batteryLevel: Float,
    val flashlightOn: Boolean,
    val playerHealth: Float,
    val generatorRunning: Boolean,
    val secretWallOpen: Boolean,
    val collectedItemIds: List<String>,
    val openedDoorIds: List<String>,
    val unlockedDoorIds: List<String>,
    val openedDrawerIds: List<String>,
    val solvedPuzzles: List<String>,
    val triggeredEvents: List<String>,
    val photoPiecesPlaced: List<Int>
)
