package com.example.game.logic

import android.app.Application
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.game.audio.DarijaLines
import com.example.game.audio.DarijaVoiceManager
import com.example.game.audio.HapticManager
import com.example.game.audio.SoundEffect
import com.example.game.audio.SpatialAudioEngine
import com.example.game.data.GameSaveRepository
import com.example.game.engine.GameWorld
import com.example.game.engine.HorrorRenderer
import com.example.game.engine.Math3D
import com.example.game.engine.RenderSnapshot
import com.example.game.engine.Vec3
import com.example.game.model.AppLanguage
import com.example.game.model.ChapterId
import com.example.game.model.DoorState
import com.example.game.model.DrawerState
import com.example.game.model.EndingType
import com.example.game.model.GameHudState
import com.example.game.model.GameSaveData
import com.example.game.model.GameSettings
import com.example.game.model.HidingSpot
import com.example.game.model.InventoryItem
import com.example.game.model.JinnAiState
import com.example.game.model.JinnScareType
import com.example.game.model.Localization
import com.example.game.model.PickupToast
import com.example.game.model.PuzzleType
import com.example.game.model.SubtitleLine
import com.example.game.model.UiScreen
import com.example.game.model.WorldPickup
import com.example.game.model.WorldPuzzleNode
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sin
import kotlin.random.Random

private sealed class InteractTarget {
    data class Door(val door: DoorState) : InteractTarget()
    data class Drawer(val drawer: DrawerState) : InteractTarget()
    data class Pickup(val pickup: WorldPickup) : InteractTarget()
    data class Hide(val spot: HidingSpot) : InteractTarget()
    data class Puzzle(val node: WorldPuzzleNode) : InteractTarget()
    data object SecretWall : InteractTarget()
    data object FrontGateEscape : InteractTarget()
}

class GameViewModel(application: Application) : AndroidViewModel(application), SensorEventListener {

    val world = GameWorld()
    val renderer = HorrorRenderer(world)

    private val repo = GameSaveRepository(application)
    private val audio = SpatialAudioEngine(application)
    private val voice = DarijaVoiceManager(application)
    private val haptics = HapticManager(application)
    private val weather = WeatherSystem()
    private val fearSystem = FearSystem()
    private val jinnAi = JinnAiController(world)

    private val _settings = MutableStateFlow(GameSettings())
    val settings: StateFlow<GameSettings> = _settings.asStateFlow()

    private val _hud = MutableStateFlow(GameHudState())
    val hud: StateFlow<GameHudState> = _hud.asStateFlow()

    // Mutable Simulation State
    private var footPos = Vec3(0f, 0f, 11.5f)
    private var yaw = 0f
    private var pitch = 0f
    private var currentEyeOffset = 1.65f
    private var headBobPhase = 0f
    private var stepAccum = 0f

    private var joyX = 0f
    private var joyY = 0f
    private var isSprinting = false
    private var isCrouching = false
    private var stamina = 100f
    private var fearLevel = 12f
    private var playerHealth = 100f
    private var batteryLevel = 100f
    private var flashlightOn = true
    private var flashlightFlickerTimer = 0f

    private var activeHidingSpot: HidingSpot? = null
    private var currentChapter = ChapterId.CHAPTER_1_ARRIVAL
    private var generatorRunning = false
    private var secretWallOpen = false
    private val collectedIds = mutableSetOf<String>()
    private val inventoryIds = mutableListOf("flashlight")
    private val openedDoorIds = mutableSetOf("door_main_front")
    private val unlockedDoorIds = mutableSetOf<String>()
    private val openedDrawerIds = mutableSetOf<String>()
    private val solvedPuzzles = mutableSetOf<PuzzleType>()
    private val triggeredEvents = mutableSetOf<String>()
    private var photoPiecesPlaced = mutableSetOf<Int>()

    private val doorProgress = mutableMapOf<String, Float>()
    private val drawerProgress = mutableMapOf<String, Float>()

    private var heartbeatCooldown = 0f
    private var ambientSpookCooldown = 12f
    private var autoSaveTimer = 0f
    private var introProgress = 0f
    private var simJob: Job? = null
    private var currentTarget: InteractTarget? = null
    private var lastGyroNs = 0L

    private val sensorManager = application.getSystemService(SensorManager::class.java)
    private val gyroSensor = sensorManager?.getDefaultSensor(Sensor.TYPE_GYROSCOPE)

    init {
        voice.init()
        audio.start(viewModelScope)
        viewModelScope.launch {
            voice.subtitle.collect { sub ->
                _hud.update { it.copy(activeSubtitle = sub) }
            }
        }
        viewModelScope.launch {
            voice.isSpeaking.collect { speaking ->
                audio.voiceDucking = speaking
            }
        }
        viewModelScope.launch {
            val loaded = repo.loadSettings()
            _settings.value = loaded
            applySettingsToEngines(loaded)
            val hasSave = repo.hasSave()
            _hud.update {
                it.copy(
                    hasSaveFile = hasSave,
                    headphonesConnected = audio.areHeadphonesConnected()
                )
            }
        }
        startSimulationLoop()
    }

    fun startGyroListenerIfNeeded() {
        if (_settings.value.gyroEnabled && gyroSensor != null) {
            lastGyroNs = 0L
            sensorManager?.registerListener(this, gyroSensor, SensorManager.SENSOR_DELAY_GAME)
        } else {
            sensorManager?.unregisterListener(this)
        }
    }

    fun stopGyroListener() {
        sensorManager?.unregisterListener(this)
    }

    override fun onSensorChanged(event: SensorEvent?) {
        if (event?.sensor?.type != Sensor.TYPE_GYROSCOPE) return
        if (!_settings.value.gyroEnabled || _hud.value.screen != UiScreen.PLAYING) return
        if (_hud.value.showPauseMenu || _hud.value.showInventory || _hud.value.activePuzzle != PuzzleType.NONE) return
        if (lastGyroNs != 0L) {
            val dt = (event.timestamp - lastGyroNs) * 1e-9f
            if (dt in 0.0005f..0.1f) {
                val sens = _settings.value.gyroSensitivity * 55f
                // In Landscape mode, rotation around X/Y maps smoothly to look pitch & yaw
                val dYaw = -event.values[0] * sens * dt
                val dPitch = event.values[1] * sens * dt
                yaw = (yaw + dYaw) % 360f
                pitch = Math3D.clamp(pitch + dPitch, -75f, 75f)
            }
        }
        lastGyroNs = event.timestamp
    }

    override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit

    fun onNewGame() {
        viewModelScope.launch {
            showLoadingThen {
                resetWorldState()
                _hud.update { it.copy(screen = UiScreen.INTRO_CUTSCENE, ending = null) }
                runIntroCutscene()
            }
        }
    }

    fun onContinueGame() {
        viewModelScope.launch {
            val save = repo.loadGame() ?: return@launch
            showLoadingThen {
                applySaveData(save)
                _hud.update { it.copy(screen = UiScreen.PLAYING, ending = null) }
                startGyroListenerIfNeeded()
                say(DarijaLines.WAKE_UP, cooldownMs = 2000L)
            }
        }
    }

    private suspend fun showLoadingThen(after: () -> Unit) {
        val ar = _settings.value.language == AppLanguage.ARABIC
        val tip = if (ar)
            "تلميح: استمع جيداً لاتجاه الأصوات، وأطفئ المصباح عند الاختباء داخل الخزانة أو تحت السرير."
        else
            "Tip: Listen closely to 3D sound direction, and turn off your flashlight while hiding."
        _hud.update { it.copy(screen = UiScreen.LOADING, loadingProgress = 0.05f, loadingTip = tip) }
        for (i in 1..10) {
            delay(110L)
            _hud.update { it.copy(loadingProgress = i / 10f) }
        }
        after()
    }

    private fun resetWorldState() {
        footPos = Vec3(0f, 0f, 1.5f) // inside Salon after intro walks in
        yaw = 180f
        pitch = 0f
        currentEyeOffset = 1.65f
        stamina = 100f
        fearLevel = 14f
        playerHealth = 100f
        batteryLevel = 100f
        flashlightOn = true
        activeHidingSpot = null
        currentChapter = ChapterId.CHAPTER_1_ARRIVAL
        generatorRunning = false
        secretWallOpen = false
        collectedIds.clear()
        inventoryIds.clear()
        inventoryIds += "flashlight"
        openedDoorIds.clear()
        openedDoorIds += "door_main_front"
        unlockedDoorIds.clear()
        openedDrawerIds.clear()
        solvedPuzzles.clear()
        triggeredEvents.clear()
        photoPiecesPlaced.clear()
        world.doors.forEach { d ->
            val prog = if (d.id == "door_main_front") 0.85f else 0f
            doorProgress[d.id] = prog
            d.openProgress = prog
            d.isOpen = prog > 0.5f
        }
        world.drawers.forEach { drawerProgress[it.id] = 0f }
        jinnAi.reset()
    }

    private fun runIntroCutscene() {
        viewModelScope.launch {
            val ar = _settings.value.language == AppLanguage.ARABIC
            introProgress = 0f
            audio.isCarIntroActive = true
            footPos = Vec3(-3.6f, 0f, 17.5f)
            yaw = 15f
            pitch = -4f
            _hud.update {
                it.copy(
                    introStageText = if (ar) "طريق ريفي مهجور — منتصف الليل..." else "Lonely Rural Road — Midnight...",
                    introCanSkip = true
                )
            }
            delay(2200L)
            if (_hud.value.screen != UiScreen.INTRO_CUTSCENE) return@launch

            // Car stalls
            audio.isCarIntroActive = false
            audio.play(SoundEffect.CAR_ENGINE_STALL, footPos, 1.0f)
            haptics.thunderRumble()
            say(DarijaLines.CAR_BREAKDOWN)
            delay(3600L)
            if (_hud.value.screen != UiScreen.INTRO_CUTSCENE) return@launch

            // Pan toward house & cemetery
            _hud.update {
                it.copy(introStageText = if (ar) "الدار المهجورة..." else "The Abandoned House...")
            }
            say(DarijaLines.SEE_HOUSE)
            for (step in 0..45) {
                if (_hud.value.screen != UiScreen.INTRO_CUTSCENE) return@launch
                val t = step / 45f
                footPos = Vec3(Math3D.lerp(-3.6f, 0f, t), 0f, Math3D.lerp(17.5f, 6.8f, t))
                yaw = Math3D.lerp(15f, 0f, t)
                pitch = Math3D.lerp(-4f, 6f, t)
                if (step % 12 == 0) audio.play(SoundEffect.FOOTSTEP_DIRT, footPos, 0.55f)
                delay(75L)
            }

            // Enter front door
            audio.play(SoundEffect.DOOR_CREAK, Vec3(0f, 1.2f, 6f), 0.9f)
            delay(700L)
            finishIntroToGameplay()
        }
    }

    fun skipIntro() {
        audio.isCarIntroActive = false
        finishIntroToGameplay()
    }

    private fun finishIntroToGameplay() {
        footPos = Vec3(0f, 0f, 3.6f)
        yaw = 0f
        pitch = 0f
        _hud.update {
            it.copy(
                screen = UiScreen.PLAYING,
                introStageText = "",
                fearLevel = fearLevel
            )
        }
        startGyroListenerIfNeeded()
        say(DarijaLines.WAKE_UP, cooldownMs = 1500L)
        // Trigger ominous upstairs footsteps 4s after entering
        viewModelScope.launch {
            delay(4200L)
            if (_hud.value.screen == UiScreen.PLAYING) {
                audio.play(SoundEffect.FOOTSTEP_GHOST_ABOVE, Vec3(-1f, 3.6f, 1.5f), 0.9f)
                delay(650L)
                audio.play(SoundEffect.FOOTSTEP_GHOST_ABOVE, Vec3(-2f, 3.6f, 0.2f), 0.85f)
                say(DarijaLines.HEAR_FOOTSTEPS)
                delay(3800L)
                audio.play(SoundEffect.WHISPER_EERIE, Vec3(2.8f, 1.6f, -1.5f), 0.85f)
                say(DarijaLines.HEAR_WHISPER)
            }
        }
    }

    // Input setters from Landscape HUD
    fun setJoystick(x: Float, y: Float) {
        joyX = x.coerceIn(-1f, 1f)
        joyY = y.coerceIn(-1f, 1f)
    }

    fun addCameraLook(dx: Float, dy: Float) {
        if (_hud.value.screen != UiScreen.PLAYING) return
        val sens = _settings.value.cameraSensitivity * 0.22f
        yaw = (yaw + dx * sens) % 360f
        pitch = Math3D.clamp(pitch - dy * sens, -78f, 78f)
    }

    fun setSprinting(sprinting: Boolean) {
        isSprinting = sprinting
    }

    fun toggleCrouch() {
        if (activeHidingSpot != null) return
        isCrouching = !isCrouching
        haptics.clickLight()
    }

    fun toggleFlashlight() {
        if (batteryLevel <= 0.5f && !flashlightOn) return
        flashlightOn = !flashlightOn
        audio.play(SoundEffect.FLASHLIGHT_CLICK, null, 0.7f)
        haptics.clickLight()
    }

    fun toggleInventory() {
        _hud.update { it.copy(showInventory = !it.showInventory) }
    }

    fun togglePause() {
        val next = !_hud.value.showPauseMenu
        audio.isPaused = next
        _hud.update { it.copy(showPauseMenu = next, showSettings = false) }
    }

    fun openSettings(open: Boolean) {
        _hud.update { it.copy(showSettings = open) }
    }

    fun updateSettings(newSettings: GameSettings) {
        _settings.value = newSettings
        applySettingsToEngines(newSettings)
        startGyroListenerIfNeeded()
        viewModelScope.launch { repo.saveSettings(newSettings) }
    }

    fun toggleLanguage() {
        val nextLang = if (_settings.value.language == AppLanguage.ARABIC) AppLanguage.ENGLISH else AppLanguage.ARABIC
        updateSettings(_settings.value.copy(language = nextLang))
    }

    private fun applySettingsToEngines(s: GameSettings) {
        audio.sfxVolume = s.sfxVolume
        audio.musicVolume = s.musicVolume
        haptics.enabled = s.vibrationEnabled
    }

    fun saveAndReturnToTitle() {
        viewModelScope.launch {
            performAutoSave()
            audio.isPaused = false
            stopGyroListener()
            _hud.update {
                it.copy(
                    screen = UiScreen.TITLE,
                    showPauseMenu = false,
                    showInventory = false,
                    activePuzzle = PuzzleType.NONE,
                    hasSaveFile = true
                )
            }
        }
    }

    fun useBatteryItem(itemId: String) {
        if (!inventoryIds.contains(itemId)) return
        inventoryIds.remove(itemId)
        batteryLevel = (batteryLevel + 45f).coerceAtMost(100f)
        audio.play(SoundEffect.UNLOCK_LOCK, null, 0.7f)
        haptics.clickLight()
        refreshInventoryInHud()
    }

    fun exitHiding() {
        val spot = activeHidingSpot ?: return
        footPos = spot.approachPos
        activeHidingSpot = null
        isCrouching = false
        audio.play(SoundEffect.DOOR_CREAK, spot.approachPos, 0.45f)
        haptics.clickLight()
    }

    fun interact() {
        if (activeHidingSpot != null) {
            exitHiding()
            return
        }
        val tgt = currentTarget ?: return
        val ar = _settings.value.language == AppLanguage.ARABIC
        when (tgt) {
            is InteractTarget.Door -> handleDoorInteract(tgt.door, ar)
            is InteractTarget.Drawer -> handleDrawerInteract(tgt.drawer)
            is InteractTarget.Pickup -> handlePickupInteract(tgt.pickup, ar)
            is InteractTarget.Hide -> handleHideInteract(tgt.spot)
            is InteractTarget.Puzzle -> handlePuzzleInteract(tgt.node, ar)
            InteractTarget.SecretWall -> handleSecretWallInteract(ar)
            InteractTarget.FrontGateEscape -> {
                _hud.update { it.copy(activePuzzle = PuzzleType.FINAL_TRUTH_CHOICE) }
            }
        }
    }

    private fun handleDoorInteract(door: DoorState, ar: Boolean) {
        val isUnlocked = unlockedDoorIds.contains(door.id) || !door.isLocked
        if (!isUnlocked) {
            // Check key
            if (door.requiredItemId != null && inventoryIds.contains(door.requiredItemId)) {
                unlockedDoorIds += door.id
                audio.play(SoundEffect.UNLOCK_LOCK, door.position, 0.9f)
                haptics.clickLight()
                showToast(
                    if (ar) "تم فتح القفل" else "Unlocked",
                    if (ar) "استخدمت المفتاح لفتح ${door.nameAr}" else "Unlocked ${door.nameEn}"
                )
            } else if (door.requiredPuzzleId != null && !solvedPuzzles.contains(door.requiredPuzzleId)) {
                audio.play(SoundEffect.LOCKED_RATTLE, door.position, 0.8f)
                _hud.update { it.copy(activePuzzle = door.requiredPuzzleId) }
                return
            } else {
                audio.play(SoundEffect.LOCKED_RATTLE, door.position, 0.8f)
                showToast(
                    if (ar) "مقفل" else "Locked",
                    if (ar) "تحتاج إلى مفتاح لفتح هذا الباب." else "You need a key to open this door."
                )
                return
            }
        }

        val wasOpen = openedDoorIds.contains(door.id)
        if (wasOpen) openedDoorIds.remove(door.id) else openedDoorIds.add(door.id)
        audio.play(SoundEffect.DOOR_CREAK, door.position, 0.9f)
        haptics.clickLight()
        jinnAi.registerNoise(door.position, 9f)

        // Door reveal scare (e.g. Bathroom door -> Mirror reflection scare!)
        if (!wasOpen && door.triggersScareOnOpen && !triggeredEvents.contains("scare_${door.id}")) {
            triggeredEvents += "scare_${door.id}"
            audio.triggerHorrorSilence(0.45f)
            jinnAi.triggerScriptedScare(JinnScareType.MIRROR_REFLECTION, footPos, yaw)
            audio.play(SoundEffect.JINN_SHRIEK, Vec3(-4.6f, 1.5f, 5.5f), 0.95f)
            haptics.impactScare()
            say(DarijaLines.SEE_JINN)
        }
    }

    private fun handleDrawerInteract(drawer: DrawerState) {
        val wasOpen = openedDrawerIds.contains(drawer.id)
        if (!wasOpen) {
            openedDrawerIds.add(drawer.id)
            audio.play(SoundEffect.DRAWER_SLIDE, drawer.position, 0.85f)
            jinnAi.registerNoise(drawer.position, 6.5f)
        } else {
            val itemKey = "drawer_${drawer.id}"
            if (drawer.containedItemId != null && !collectedIds.contains(itemKey)) {
                collectedIds += itemKey
                collectItem(drawer.containedItemId)
            } else {
                openedDrawerIds.remove(drawer.id)
                audio.play(SoundEffect.DRAWER_SLIDE, drawer.position, 0.7f)
            }
        }
        haptics.clickLight()
    }

    private fun handlePickupInteract(pk: WorldPickup, ar: Boolean) {
        if (pk.isBuried && pk.requiresToolId != null && !inventoryIds.contains(pk.requiresToolId)) {
            showToast(
                if (ar) "قبر محفور جزئياً" else "Marked Grave",
                if (ar) "الأرض صلبة... تحتاج إلى مجرفة من كوخ المقبرة." else "Hard soil... you need a trowel from the cemetery hut."
            )
            return
        }
        if (pk.isBuried) {
            audio.play(SoundEffect.SHOVEL_DIG, pk.position, 0.95f)
            jinnAi.registerNoise(pk.position, 13f)
        }
        collectedIds += pk.id
        collectItem(pk.itemId)
    }

    private fun collectItem(itemId: String) {
        if (!inventoryIds.contains(itemId)) inventoryIds += itemId
        audio.play(SoundEffect.PICKUP_ITEM, footPos, 0.85f)
        haptics.clickLight()
        val item = Localization.allItems[itemId]
        val ar = _settings.value.language == AppLanguage.ARABIC
        if (item != null) {
            showToast(
                if (ar) item.nameAr else item.nameEn,
                if (ar) item.descAr else item.descEn
            )
        }
        when (itemId) {
            "key_bedroom", "key_basement" -> say(DarijaLines.FOUND_KEY)
            "letter_code", "diary_symbols" -> {
                if (currentChapter == ChapterId.CHAPTER_1_ARRIVAL) {
                    advanceChapter(ChapterId.CHAPTER_2_SECRETS)
                }
                say(DarijaLines.DISCOVER_SECRET)
            }
            "silver_medallion" -> {
                advanceChapter(ChapterId.CHAPTER_5_TRUTH_ESCAPE)
                jinnAi.startChaseNear(footPos)
                say(DarijaLines.SEE_JINN)
            }
        }
        refreshInventoryInHud()
        viewModelScope.launch { performAutoSave() }
    }

    private fun handleHideInteract(spot: HidingSpot) {
        activeHidingSpot = spot
        footPos = spot.insideCamPos
        yaw = spot.peekYaw
        pitch = spot.peekPitch
        isCrouching = true
        audio.play(SoundEffect.DOOR_CREAK, spot.approachPos, 0.55f)
        haptics.clickLight()
        say(DarijaLines.HIDING_BREATH)
    }

    private fun handleSecretWallInteract(ar: Boolean) {
        if (secretWallOpen) return
        if (!inventoryIds.contains("crowbar")) {
            showToast(
                if (ar) "جدار خشبي مجوّف" else "Hollow Wood Panel",
                if (ar) "يبدو أنه يخفي ممراً... تحتاج عتلة حديدية لفتحه." else "Sounds hollow behind... you need an iron crowbar."
            )
            return
        }
        secretWallOpen = true
        audio.play(SoundEffect.DOOR_SLAM, world.secretWallPos, 0.9f)
        haptics.impactScare()
        advanceChapter(ChapterId.CHAPTER_4_CEMETERY_BASEMENT)
        say(DarijaLines.DISCOVER_SECRET)
        viewModelScope.launch { performAutoSave() }
    }

    private fun handlePuzzleInteract(node: WorldPuzzleNode, ar: Boolean) {
        when (node.puzzleType) {
            PuzzleType.GENERATOR_SWITCHBOARD -> {
                if (generatorRunning) {
                    showToast(
                        if (ar) "المولد يعمل" else "Generator Active",
                        if (ar) "التيار الكهربائي مستقر الآن." else "Power is already restored."
                    )
                    return
                }
                if (!inventoryIds.contains("generator_fuse")) {
                    showToast(
                        if (ar) "المولد معطّل" else "Broken Generator",
                        if (ar) "ينقصه فيوز ووقود (ابحث في الغرفة الثالثة بالطابق العلوي)." else "Missing Fuse & Fuel (search Bedroom 3 upstairs)."
                    )
                    return
                }
                _hud.update { it.copy(activePuzzle = PuzzleType.GENERATOR_SWITCHBOARD) }
            }
            PuzzleType.PHOTO_ASSEMBLY -> {
                val ownedCount = listOf("photo_1", "photo_2", "photo_3", "photo_4").count { inventoryIds.contains(it) }
                if (ownedCount < 4) {
                    showToast(
                        if (ar) "صورة عائلية ناقصة ($ownedCount/4)" else "Incomplete Photo ($ownedCount/4)",
                        if (ar) "اجمع أجزاء الصورة الأربعة من غرف المنزل أولاً." else "Collect all 4 torn photo fragments first."
                    )
                    return
                }
                _hud.update { it.copy(activePuzzle = PuzzleType.PHOTO_ASSEMBLY) }
            }
            PuzzleType.SYMBOL_SEQUENCE -> {
                if (!generatorRunning) {
                    showToast(
                        if (ar) "المذبح مقفل بالظلام" else "Altar Sealed",
                        if (ar) "شغّل مولد الكهرباء أولاً لإنارة القبو." else "Start the basement generator first."
                    )
                    return
                }
                _hud.update { it.copy(activePuzzle = PuzzleType.SYMBOL_SEQUENCE) }
            }
            else -> _hud.update { it.copy(activePuzzle = node.puzzleType) }
        }
    }

    // Puzzle Completion Handlers
    fun submitPadlockCode(code: String): Boolean {
        return if (code == "1994") {
            solvedPuzzles += PuzzleType.PADLOCK_4_DIGIT
            unlockedDoorIds += "door_bedroom_3"
            openedDoorIds += "door_bedroom_3"
            audio.play(SoundEffect.UNLOCK_LOCK, null, 0.95f)
            audio.play(SoundEffect.DOOR_CREAK, null, 0.85f)
            haptics.clickLight()
            say(DarijaLines.PUZZLE_SOLVED)
            advanceChapter(ChapterId.CHAPTER_3_JINN_CHASE)
            // Chapter 3 triggers first active Jinn hunt!
            jinnAi.startChaseNear(footPos)
            _hud.update { it.copy(activePuzzle = PuzzleType.NONE, solvedPuzzles = solvedPuzzles.toSet()) }
            viewModelScope.launch { performAutoSave() }
            true
        } else {
            audio.play(SoundEffect.LOCKED_RATTLE, null, 0.8f)
            jinnAi.registerNoise(footPos, 11f)
            false
        }
    }

    fun solvePhotoAssembly(pieces: Set<Int>) {
        photoPiecesPlaced = pieces.toMutableSet()
        if (pieces.size == 4) {
            solvedPuzzles += PuzzleType.PHOTO_ASSEMBLY
            audio.play(SoundEffect.PICKUP_ITEM, null, 0.9f)
            say(DarijaLines.PUZZLE_SOLVED)
            _hud.update { it.copy(activePuzzle = PuzzleType.NONE, solvedPuzzles = solvedPuzzles.toSet()) }
            viewModelScope.launch { performAutoSave() }
        }
    }

    fun solveGeneratorPuzzle() {
        generatorRunning = true
        solvedPuzzles += PuzzleType.GENERATOR_SWITCHBOARD
        audio.play(SoundEffect.GENERATOR_START, Vec3(2.4f, -2.5f, -9.2f), 1.0f)
        haptics.thunderRumble()
        say(DarijaLines.GENERATOR_ON)
        _hud.update {
            it.copy(
                activePuzzle = PuzzleType.NONE,
                generatorRunning = true,
                solvedPuzzles = solvedPuzzles.toSet()
            )
        }
        viewModelScope.launch { performAutoSave() }
    }

    fun submitSymbolSequence(seq: List<String>): Boolean {
        val correct = listOf("MOON", "EYE", "KEY", "SUN")
        return if (seq == correct) {
            solvedPuzzles += PuzzleType.SYMBOL_SEQUENCE
            advanceChapter(ChapterId.CHAPTER_5_TRUTH_ESCAPE)
            audio.play(SoundEffect.UNLOCK_LOCK, null, 1.0f)
            say(DarijaLines.PUZZLE_SOLVED)
            _hud.update {
                it.copy(
                    activePuzzle = PuzzleType.FINAL_TRUTH_CHOICE,
                    solvedPuzzles = solvedPuzzles.toSet()
                )
            }
            viewModelScope.launch { performAutoSave() }
            true
        } else {
            audio.play(SoundEffect.JINN_GROWL, footPos, 0.9f)
            haptics.impactScare()
            fearLevel = (fearLevel + 10f).coerceAtMost(100f)
            false
        }
    }

    fun chooseFinalEnding(liberateCurse: Boolean) {
        val hasMedallion = inventoryIds.contains("silver_medallion")
        val hasPhotoSolved = solvedPuzzles.contains(PuzzleType.PHOTO_ASSEMBLY)
        val ending = when {
            liberateCurse && hasMedallion && hasPhotoSolved -> EndingType.TRUTH_LIBERATION
            !liberateCurse -> EndingType.DESPERATE_ESCAPE
            else -> EndingType.CURSED_TRAPPED
        }
        jinnAi.reset()
        stopGyroListener()
        _hud.update {
            it.copy(
                activePuzzle = PuzzleType.NONE,
                screen = UiScreen.ENDING,
                ending = ending
            )
        }
    }

    fun closeActivePuzzle() {
        _hud.update { it.copy(activePuzzle = PuzzleType.NONE) }
    }

    private fun advanceChapter(next: ChapterId) {
        if (next.number > currentChapter.number) {
            currentChapter = next
        }
    }

    private fun startSimulationLoop() {
        simJob?.cancel()
        simJob = viewModelScope.launch {
            var lastNs = System.nanoTime()
            while (isActive) {
                val now = System.nanoTime()
                val dt = ((now - lastNs) / 1_000_000_000f).coerceIn(0.004f, 0.05f)
                lastNs = now

                val screen = _hud.value.screen
                val paused = _hud.value.showPauseMenu || _hud.value.showInventory || _hud.value.activePuzzle != PuzzleType.NONE
                val isOutside = !world.isInsideHouse(footPos)

                // Always update storm weather even on Title screen for live background!
                val weatherRes = weather.update(dt, isOutside, jinnAi.state)
                if (weatherRes.thunderBoomNow && screen != UiScreen.TITLE) {
                    audio.play(SoundEffect.THUNDER_BOOM, Vec3(footPos.x + 10f, 12f, footPos.z - 8f), 0.95f)
                    haptics.thunderRumble()
                }

                if (screen == UiScreen.PLAYING && !paused) {
                    stepGameplay(dt, weatherRes, isOutside)
                } else {
                    audio.isOutside = true
                    audio.rainIntensity = weatherRes.state.rainIntensity
                    audio.windStrength = weatherRes.state.windStrength
                }

                // Push immutable snapshot to OpenGL ES thread
                renderer.snapshotRef.set(
                    RenderSnapshot(
                        screen = screen,
                        camPos = Vec3(
                            footPos.x,
                            footPos.y + currentEyeOffset + (if (screen == UiScreen.PLAYING && abs(joyX) + abs(joyY) > 0.1f && activeHidingSpot == null) sin(headBobPhase) * 0.045f else 0f),
                            footPos.z
                        ),
                        camYaw = yaw,
                        camPitch = pitch,
                        camRoll = if (fearLevel > 55f) sin(headBobPhase * 0.4f) * ((fearLevel - 55f) * 0.04f) else 0f,
                        flashlightOn = flashlightOn && batteryLevel > 0.5f,
                        flashlightIntensity = computeFlashlightOutput(),
                        generatorRunning = generatorRunning,
                        secretWallOpen = secretWallOpen,
                        jinnVisible = jinnAi.isVisible,
                        jinnPos = jinnAi.pos,
                        jinnYaw = jinnAi.yaw,
                        jinnState = jinnAi.state,
                        jinnScareType = jinnAi.scareType,
                        jinnOpacity = jinnAi.opacity,
                        rainIntensity = weatherRes.state.rainIntensity,
                        fogDensity = weatherRes.state.fogDensity,
                        lightningFlash = weatherRes.state.lightningFlash,
                        windStrength = weatherRes.state.windStrength,
                        fearLevel = fearLevel,
                        quality = _settings.value.quality,
                        doorProgress = doorProgress.toMap(),
                        drawerProgress = drawerProgress.toMap(),
                        collectedPickupIds = collectedIds.toSet(),
                        isInsideHouse = !isOutside
                    )
                )

                delay(16L)
            }
        }
    }

    private fun stepGameplay(
        dt: Float,
        weatherRes: WeatherSystem.WeatherTickResult,
        isOutside: Boolean
    ) {
        val ar = _settings.value.language == AppLanguage.ARABIC
        val isHiding = activeHidingSpot != null

        // 1. Player Movement & Sliding AABB Collision
        var moveNoise = 0f
        if (!isHiding) {
            val mag = kotlin.math.sqrt(joyX * joyX + joyY * joyY)
            val canSprint = isSprinting && !isCrouching && stamina > 5f && mag > 0.35f
            if (canSprint) stamina = (stamina - 22f * dt).coerceAtLeast(0f)
            else stamina = (stamina + 14f * dt).coerceAtMost(100f)

            val speed = when {
                isCrouching -> 1.65f
                canSprint -> 4.35f
                else -> 2.75f
            }

            if (mag > 0.08f) {
                val fwd = Math3D.flatForwardVector(yaw)
                val right = Math3D.rightVector(yaw)
                val moveDir = (fwd * (-joyY) + right * joyX).normalized()
                val dx = moveDir.x * speed * dt
                val dz = moveDir.z * speed * dt

                val nextX = footPos.x + dx
                if (!world.checkCollision(nextX, footPos.z, footPos.y, 0.33f, secretWallOpen, openedDoorIds)) {
                    footPos = footPos.copy(x = nextX)
                }
                val nextZ = footPos.z + dz
                if (!world.checkCollision(footPos.x, nextZ, footPos.y, 0.33f, secretWallOpen, openedDoorIds)) {
                    footPos = footPos.copy(z = nextZ)
                }
                val targetY = world.getFloorHeightAt(footPos.x, footPos.z, footPos.y)
                footPos = footPos.copy(y = Math3D.lerp(footPos.y, targetY, dt * 12f))

                headBobPhase += dt * (if (canSprint) 12f else 8f)
                stepAccum += speed * dt
                moveNoise = if (canSprint) 0.95f else if (isCrouching) 0.15f else 0.45f
                if (stepAccum > 1.45f) {
                    stepAccum = 0f
                    audio.play(
                        if (isOutside) SoundEffect.FOOTSTEP_DIRT else SoundEffect.FOOTSTEP_WOOD,
                        footPos,
                        if (canSprint) 0.72f else if (isCrouching) 0.22f else 0.45f
                    )
                }
            }
        }

        val targetEye = when {
            activeHidingSpot != null -> 0f // already at insideCamPos
            isCrouching -> 0.95f
            else -> 1.65f
        }
        if (activeHidingSpot == null) {
            currentEyeOffset = Math3D.lerp(currentEyeOffset, targetEye, dt * 8f)
        } else {
            currentEyeOffset = 0f
        }

        // 2. Flashlight Battery & Horror Flicker
        if (flashlightOn && batteryLevel > 0f) {
            batteryLevel = (batteryLevel - 0.38f * dt).coerceAtLeast(0f)
            if (batteryLevel <= 0.1f) flashlightOn = false
        }
        if (flashlightFlickerTimer > 0f) flashlightFlickerTimer -= dt

        // 3. Animate Doors & Drawers (sync DoorState openProgress for collision & Jinn AI)
        for (d in world.doors) {
            val isOpened = openedDoorIds.contains(d.id)
            val target = if (isOpened) 1f else 0f
            val cur = doorProgress[d.id] ?: 0f
            val next = Math3D.lerp(cur, target, dt * 6f)
            doorProgress[d.id] = next
            d.openProgress = next
            d.isOpen = isOpened
        }
        for (dr in world.drawers) {
            val target = if (openedDrawerIds.contains(dr.id)) 1f else 0f
            val cur = drawerProgress[dr.id] ?: 0f
            drawerProgress[dr.id] = Math3D.lerp(cur, target, dt * 8f)
        }

        // 4. Story Proximity Triggers (Cemetery entrance & Chapter 1->2 awakening)
        if (isOutside && footPos.x > 8.5f && !triggeredEvents.contains("cemetery_intro")) {
            triggeredEvents += "cemetery_intro"
            say(DarijaLines.ENTER_CEMETERY)
            if (currentChapter == ChapterId.CHAPTER_1_ARRIVAL) advanceChapter(ChapterId.CHAPTER_2_SECRETS)
        }

        // 5. Reactive Jinn AI Update
        val jinnRes = jinnAi.update(
            dt = dt,
            chapter = currentChapter,
            playerPos = footPos,
            playerYaw = yaw,
            playerIsOutside = isOutside,
            playerIsCrouching = isCrouching,
            playerIsHiding = isHiding,
            flashlightOn = flashlightOn && batteryLevel > 0.5f,
            playerNoiseLevel = moveNoise
        )
        if (jinnRes.triggeredSilenceBeforeScare) audio.triggerHorrorSilence(0.55f)
        jinnRes.playGrowlAtPos?.let { audio.play(SoundEffect.JINN_GROWL, it, 0.9f) }
        jinnRes.playShriekAtPos?.let {
            audio.play(SoundEffect.JINN_SHRIEK, it, 1.0f)
            haptics.impactScare()
            say(DarijaLines.SEE_JINN)
        }
        if (jinnRes.flickerFlashlight) flashlightFlickerTimer = 1.8f
        if (jinnRes.playerDamaged > 0f) {
            playerHealth = (playerHealth - jinnRes.playerDamaged).coerceAtLeast(0f)
            fearLevel = (fearLevel + 24f).coerceAtMost(100f)
            haptics.impactScare()
            if (playerHealth <= 0f) {
                // Player succumbed to terror -> Cursed ending
                chooseFinalEnding(liberateCurse = false)
                return
            }
        }

        // 6. Realistic Fear & Heartbeat Pulse
        val jinnDist = jinnAi.pos.distanceTo(footPos)
        fearLevel = fearSystem.updateFear(
            currentFear = fearLevel,
            dt = dt,
            flashlightOn = flashlightOn,
            batteryLevel = batteryLevel,
            generatorRunning = generatorRunning,
            isOutside = isOutside,
            isHiding = isHiding,
            jinnDistance = jinnDist,
            jinnVisible = jinnAi.isVisible,
            jinnState = jinnAi.state,
            thunderBoomNow = weatherRes.thunderBoomNow
        )

        heartbeatCooldown -= dt
        if (fearLevel > 38f || jinnAi.state == JinnAiState.CHASING) {
            val rate = Math3D.lerp(1.1f, 0.42f, (fearLevel / 100f))
            if (heartbeatCooldown <= 0f) {
                heartbeatCooldown = rate
                val intensity = (fearLevel / 100f).coerceIn(0.25f, 1f)
                audio.play(SoundEffect.HEARTBEAT, null, intensity * 0.9f)
                haptics.pulseHeartbeat(intensity)
            }
        }

        // 7. Ambient Horror Spooks (distant scratches, whispers, ceiling footsteps, bathroom/basement drips)
        ambientSpookCooldown -= dt
        if (ambientSpookCooldown <= 0f) {
            ambientSpookCooldown = Random.nextFloat() * 14f + 11f
            val randOffset = Vec3(Random.nextFloat() * 10f - 5f, 1.5f, Random.nextFloat() * 10f - 5f)
            when (Random.nextInt(4)) {
                0 -> audio.play(SoundEffect.SCRATCH_DOOR, footPos + randOffset, 0.65f)
                1 -> audio.play(SoundEffect.WHISPER_EERIE, footPos + randOffset, 0.7f)
                2 -> audio.play(SoundEffect.WATER_DRIP, Vec3(-4.6f, 0.6f, 5.4f), 0.72f)
                else -> if (!isOutside) audio.play(SoundEffect.FOOTSTEP_GHOST_ABOVE, footPos + Vec3(0f, 3.4f, 0f), 0.75f)
            }
        }

        // 8. Spatial Audio Listener Update
        audio.listenerPos = footPos + Vec3(0f, currentEyeOffset, 0f)
        audio.listenerYaw = yaw
        audio.isOutside = isOutside
        audio.rainIntensity = weatherRes.state.rainIntensity
        audio.windStrength = weatherRes.state.windStrength
        audio.fearLevel = fearLevel
        audio.dangerLevel = if (jinnAi.state == JinnAiState.CHASING) 1f else if (jinnAi.isVisible) 0.55f else 0f
        audio.generatorRunning = generatorRunning

        // 9. Update Contextual Look Target
        val prompt = findInteractPrompt(ar)

        // 10. Auto-Save every 15 seconds
        autoSaveTimer += dt
        if (autoSaveTimer >= 15f) {
            autoSaveTimer = 0f
            viewModelScope.launch { performAutoSave() }
        }

        _hud.update {
            it.copy(
                currentChapter = currentChapter,
                chapterTitle = Localization.chapterTitle(currentChapter, _settings.value.language),
                objectiveText = currentObjectiveText(ar),
                zoneName = world.getZoneName(footPos, ar),
                fearLevel = fearLevel,
                stamina = stamina,
                flashlightOn = flashlightOn,
                batteryLevel = batteryLevel,
                isCrouching = isCrouching,
                isHiding = isHiding,
                activeHidingSpot = activeHidingSpot,
                jinnState = jinnAi.state,
                jinnDistance = jinnDist,
                dangerPulse = if (jinnAi.state == JinnAiState.CHASING) 1f else (fearLevel / 100f),
                interactionPrompt = prompt,
                generatorRunning = generatorRunning,
                secretWallOpen = secretWallOpen,
                weather = weatherRes.state,
                playerHealth = playerHealth,
                headphonesConnected = audio.areHeadphonesConnected(),
                inventory = inventoryIds.mapNotNull { id -> Localization.allItems[id] }
            )
        }
    }

    private fun computeFlashlightOutput(): Float {
        if (!flashlightOn || batteryLevel <= 0.5f) return 0f
        val batFactor = (0.35f + 0.65f * (batteryLevel / 100f)).coerceIn(0.25f, 1f)
        val flicker = if (flashlightFlickerTimer > 0f || fearLevel > 78f) {
            if (Random.nextFloat() < 0.25f) 0.15f else 0.9f
        } else 1f
        return batFactor * flicker
    }

    private fun findInteractPrompt(ar: Boolean): String? {
        if (activeHidingSpot != null) {
            return if (ar) "اضغط للخروج من المخبأ" else "Tap to exit hiding"
        }
        val eye = footPos + Vec3(0f, currentEyeOffset, 0f)
        val fwd = Math3D.forwardVector(yaw, pitch)
        var bestDist = 2.65f
        var bestTarget: InteractTarget? = null
        var bestLabel: String? = null

        // Check Pickups
        for (pk in world.pickups) {
            if (collectedIds.contains(pk.id)) continue
            val d = eye.distanceTo(pk.position)
            if (d < bestDist && (pk.position - eye).normalized().dot(fwd) > 0.55f) {
                bestDist = d
                bestTarget = InteractTarget.Pickup(pk)
                val item = Localization.allItems[pk.itemId]
                bestLabel = if (pk.isBuried) {
                    if (ar) "حفر القبر المعلّم" else "Dig Marked Grave"
                } else {
                    if (ar) "التقاط: ${item?.nameAr ?: pk.itemId}" else "Pick up: ${item?.nameEn ?: pk.itemId}"
                }
            }
        }
        // Check Drawers
        for (dr in world.drawers) {
            val d = eye.distanceTo(dr.position)
            if (d < bestDist && (dr.position - eye).normalized().dot(fwd) > 0.45f) {
                bestDist = d
                bestTarget = InteractTarget.Drawer(dr)
                val isOpen = openedDrawerIds.contains(dr.id)
                val hasUncollected = isOpen && dr.containedItemId != null && !collectedIds.contains("drawer_${dr.id}")
                bestLabel = when {
                    hasUncollected -> if (ar) "التقاط الغرض من الدرج" else "Take item from drawer"
                    isOpen -> if (ar) "إغلاق ${dr.nameAr}" else "Close ${dr.nameEn}"
                    else -> if (ar) "فتح ${dr.nameAr}" else "Open ${dr.nameEn}"
                }
            }
        }
        // Check Doors (target midpoint along door leaf width & support wide/open doors cleanly)
        for (door in world.doors) {
            val closedCenter = if (abs(door.baseYaw % 180f) < 10f) {
                door.position + Vec3(door.width * 0.5f, 1.2f, 0f)
            } else {
                door.position + Vec3(0f, 1.2f, door.width * 0.5f)
            }
            val hingeCenter = door.position + Vec3(0f, 1.2f, 0f)
            val isOpen = openedDoorIds.contains(door.id)
            val targetPoint = if (isOpen && eye.distanceTo(hingeCenter) < eye.distanceTo(closedCenter)) {
                hingeCenter
            } else {
                closedCenter
            }
            val d = eye.distanceTo(targetPoint)
            if (d < 2.65f && (targetPoint - eye).normalized().dot(fwd) > 0.32f) {
                bestDist = d
                bestTarget = InteractTarget.Door(door)
                bestLabel = if (isOpen) {
                    if (ar) "إغلاق ${door.nameAr}" else "Close ${door.nameEn}"
                } else {
                    if (ar) "فتح ${door.nameAr}" else "Open ${door.nameEn}"
                }
            }
        }
        // Check Hiding Spots
        for (spot in world.hidingSpots) {
            val d = footPos.distanceTo(spot.approachPos)
            if (d < 2.2f && (spot.insideCamPos - eye).normalized().dot(fwd) > 0.35f) {
                bestTarget = InteractTarget.Hide(spot)
                bestLabel = if (ar) "اختباء: ${spot.nameAr}" else "Hide: ${spot.nameEn}"
            }
        }
        // Check Secret Wall
        if (!secretWallOpen && eye.distanceTo(world.secretWallPos) < 2.5f &&
            (world.secretWallPos - eye).normalized().dot(fwd) > 0.45f) {
            bestTarget = InteractTarget.SecretWall
            bestLabel = if (ar) "فحص الجدار الخشبي المجوّف" else "Inspect Hollow Wall Panel"
        }
        // Check Puzzle Nodes
        for (pz in world.puzzleNodes) {
            if (eye.distanceTo(pz.position) < 2.6f && (pz.position - eye).normalized().dot(fwd) > 0.45f) {
                bestTarget = InteractTarget.Puzzle(pz)
                bestLabel = if (ar) "تفاعل: ${pz.nameAr}" else "Interact: ${pz.nameEn}"
            }
        }
        // Check Final Escape Gate (in Chapter 5)
        if (currentChapter == ChapterId.CHAPTER_5_TRUTH_ESCAPE &&
            eye.distanceTo(Vec3(0f, 1.2f, 6f)) < 2.6f) {
            bestTarget = InteractTarget.FrontGateEscape
            bestLabel = if (ar) "مواجهة الحقيقة والهروب من الدار" else "Face the Truth & Escape"
        }

        currentTarget = bestTarget
        return bestLabel
    }

    private fun currentObjectiveText(ar: Boolean): String = when (currentChapter) {
        ChapterId.CHAPTER_1_ARRIVAL -> if (ar)
            "استكشف الصالة والمطبخ القديم وابحث عن مفتاح غرفة النوم."
        else "Explore the Salon & Kitchen and find the Bedroom key."
        ChapterId.CHAPTER_2_SECRETS -> if (ar)
            "اقرأ الرسالة، اصعد للطابق العلوي، وافتح الغرفة الثالثة المقفولة."
        else "Read the letter, go upstairs, and unlock Bedroom 3's padlock."
        ChapterId.CHAPTER_3_JINN_CHASE -> if (ar)
            "اهرب أو اختبئ داخل الخزائن، وجد العتلة في المخزن لفتح الممر السري."
        else "Evade the Jinn in closets/under beds, get the Crowbar to open the secret wall."
        ChapterId.CHAPTER_4_CEMETERY_BASEMENT -> if (ar)
            "استكشف المقبرة وكوخ الحارس، ثم شغّل مولد القبو."
        else "Search the Cemetery & Keeper's Hut, then start the Basement generator."
        ChapterId.CHAPTER_5_TRUTH_ESCAPE -> if (ar)
            "ركّب الصورة وحل رموز المذبح في القبو لتكشف الحقيقة وتنجو."
        else "Assemble the family photo & solve the Basement altar symbols to escape."
    }

    private fun say(line: SubtitleLine, cooldownMs: Long = 10_000L) {
        voice.speak(line, viewModelScope, _settings.value.sfxVolume, _settings.value.subtitlesEnabled, cooldownMs)
    }

    private fun showToast(title: String, desc: String) {
        val ts = System.currentTimeMillis()
        _hud.update { it.copy(pickupToast = PickupToast(title, desc, ts)) }
        viewModelScope.launch {
            delay(3600L)
            if (_hud.value.pickupToast?.timestampMs == ts) {
                _hud.update { it.copy(pickupToast = null) }
            }
        }
    }

    private fun refreshInventoryInHud() {
        _hud.update {
            it.copy(inventory = inventoryIds.mapNotNull { id -> Localization.allItems[id] })
        }
    }

    private suspend fun performAutoSave() {
        val data = GameSaveData(
            playerX = footPos.x,
            playerY = footPos.y,
            playerZ = footPos.z,
            yaw = yaw,
            pitch = pitch,
            currentChapter = currentChapter,
            fearLevel = fearLevel,
            batteryLevel = batteryLevel,
            flashlightOn = flashlightOn,
            playerHealth = playerHealth,
            generatorRunning = generatorRunning,
            secretWallOpen = secretWallOpen,
            collectedItemIds = collectedIds.toList(),
            openedDoorIds = openedDoorIds.toList(),
            unlockedDoorIds = unlockedDoorIds.toList(),
            openedDrawerIds = openedDrawerIds.toList(),
            solvedPuzzles = solvedPuzzles.map { it.name },
            triggeredEvents = triggeredEvents.toList(),
            photoPiecesPlaced = photoPiecesPlaced.toList()
        )
        repo.saveGame(data)
        _hud.update { it.copy(autoSaveBadgeVisible = true, hasSaveFile = true) }
        delay(1600L)
        _hud.update { it.copy(autoSaveBadgeVisible = false) }
    }

    private fun applySaveData(s: GameSaveData) {
        footPos = Vec3(s.playerX, s.playerY, s.playerZ)
        yaw = s.yaw
        pitch = s.pitch
        currentChapter = s.currentChapter
        fearLevel = s.fearLevel
        batteryLevel = s.batteryLevel
        flashlightOn = s.flashlightOn
        playerHealth = s.playerHealth
        generatorRunning = s.generatorRunning
        secretWallOpen = s.secretWallOpen
        collectedIds.clear()
        collectedIds += s.collectedItemIds
        inventoryIds.clear()
        inventoryIds += "flashlight"
        for (pk in world.pickups) {
            if (collectedIds.contains(pk.id) && !inventoryIds.contains(pk.itemId)) inventoryIds += pk.itemId
        }
        for (dr in world.drawers) {
            if (collectedIds.contains("drawer_${dr.id}") && dr.containedItemId != null && !inventoryIds.contains(dr.containedItemId)) {
                inventoryIds += dr.containedItemId
            }
        }
        openedDoorIds.clear()
        openedDoorIds += s.openedDoorIds
        unlockedDoorIds.clear()
        unlockedDoorIds += s.unlockedDoorIds
        openedDrawerIds.clear()
        openedDrawerIds += s.openedDrawerIds
        solvedPuzzles.clear()
        s.solvedPuzzles.mapNotNull { runCatching { PuzzleType.valueOf(it) }.getOrNull() }.forEach { solvedPuzzles += it }
        triggeredEvents.clear()
        triggeredEvents += s.triggeredEvents
        photoPiecesPlaced = s.photoPiecesPlaced.toMutableSet()
        world.doors.forEach { d ->
            val isOpened = openedDoorIds.contains(d.id)
            val prog = if (isOpened) 1f else 0f
            doorProgress[d.id] = prog
            d.openProgress = prog
            d.isOpen = isOpened
        }
        world.drawers.forEach { drawerProgress[it.id] = if (openedDrawerIds.contains(it.id)) 1f else 0f }
        jinnAi.reset()
        refreshInventoryInHud()
    }

    override fun onCleared() {
        super.onCleared()
        stopGyroListener()
        simJob?.cancel()
        audio.stop()
        voice.release()
    }
}
