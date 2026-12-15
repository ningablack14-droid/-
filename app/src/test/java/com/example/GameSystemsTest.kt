package com.example

import com.example.game.data.GameSaveRepository
import com.example.game.engine.GameWorld
import com.example.game.engine.Vec3
import com.example.game.logic.FearSystem
import com.example.game.logic.JinnAiController
import com.example.game.logic.WeatherSystem
import com.example.game.model.ChapterId
import com.example.game.model.GameSaveData
import com.example.game.model.JinnAiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GameSystemsTest {

    @Test
    fun worldHasAllHouseZonesCemeteryAndCollisions() {
        val world = GameWorld()
        assertTrue(world.doors.any { it.id == "door_main_front" })
        assertTrue(world.doors.any { it.id == "door_cemetery_gate" })
        assertTrue(world.doors.any { it.id == "door_basement" })
        assertTrue(world.hidingSpots.size >= 5)
        assertTrue(world.drawers.size >= 2)
        assertTrue(world.pickups.any { it.isBuried && it.itemId == "silver_medallion" })

        // Salon center is walkable
        assertFalse(world.checkCollision(0f, 2f, 0f, secretWallOpen = false))
        // North wall at Z=-6 blocks movement
        assertTrue(world.checkCollision(0f, -6f, 0f, secretWallOpen = false))
        // Secret wall blocks until pried open
        assertTrue(world.checkCollision(-1.5f, -2.0f, 0f, secretWallOpen = false))
        assertFalse(world.checkCollision(-1.5f, -2.0f, 0f, secretWallOpen = true))

        // Staircase height interpolates cleanly to upper floor, rooftop, & basement
        val midStairY = world.getFloorHeightAt(5.9f, -3.35f, 1.0f)
        assertTrue(midStairY in 1.2f..2.2f)
        val upperHallY = world.getFloorHeightAt(2.5f, -3.0f, 3.4f)
        assertEquals(3.4f, upperHallY, 0.05f)
        val roofStairMidY = world.getFloorHeightAt(3.1f, 1.2f, 4.5f)
        assertTrue(roofStairMidY in 4.6f..5.6f)
        val roofY = world.getFloorHeightAt(-2.0f, 0f, 6.8f)
        assertEquals(6.8f, roofY, 0.05f)
        val basementY = world.getFloorHeightAt(-1.5f, -9f, -3.2f)
        assertEquals(-3.2f, basementY, 0.05f)

        // Z-aligned doors (cemetery gate, kitchen back door, bedroom 3) align along +Z and clear when opened
        assertTrue(world.checkCollision(7.5f, 9.0f, 0f, secretWallOpen = false))
        assertFalse(world.checkCollision(7.5f, 9.0f, 0f, secretWallOpen = false, openDoorIds = setOf("door_cemetery_gate")))
        assertTrue(world.checkCollision(7.5f, 2.55f, 0f, secretWallOpen = false))
        assertFalse(world.checkCollision(7.5f, 2.55f, 0f, secretWallOpen = false, openDoorIds = setOf("door_kitchen_yard")))
        assertTrue(world.checkCollision(-4.0f, -3.95f, 3.4f, secretWallOpen = false))
        assertFalse(world.checkCollision(-4.0f, -3.95f, 3.4f, secretWallOpen = false, openDoorIds = setOf("door_bedroom_3")))

        // Zone names resolve cleanly for house rooms, cemetery, keeper's hut, rooftop, and basement
        assertEquals("سطح المنزل", world.getZoneName(Vec3(0f, 6.8f, 0f), true))
        assertEquals("القبو السري", world.getZoneName(Vec3(-1.5f, -3.2f, -9f), true))
        assertEquals("كوخ حارس المقبرة", world.getZoneName(Vec3(20f, 0f, -9f), true))
    }

    @Test
    fun jinnAiReactsToNoiseChaseAndHiding() {
        val world = GameWorld()
        val jinn = JinnAiController(world)
        assertEquals(JinnAiState.DORMANT, jinn.state)

        // Awakens in Chapter 2+
        jinn.update(
            dt = 0.05f,
            chapter = ChapterId.CHAPTER_2_SECRETS,
            playerPos = Vec3(0f, 0f, 2f),
            playerYaw = 0f,
            playerIsOutside = false,
            playerIsCrouching = false,
            playerIsHiding = false,
            flashlightOn = true,
            playerNoiseLevel = 0.2f
        )
        assertEquals(JinnAiState.PATROL, jinn.state)

        // Loud noise draws Jinn into investigation
        jinn.registerNoise(Vec3(1f, 0f, 1f), loudness = 30f)
        assertEquals(JinnAiState.INVESTIGATING_NOISE, jinn.state)

        // Start chase & hide in closet silently (flashlight off) -> transitions to SEARCHING_HIDING
        jinn.startChaseNear(Vec3(-9.7f, 0f, 0.2f))
        assertEquals(JinnAiState.CHASING, jinn.state)

        val hideRes = jinn.update(
            dt = 0.05f,
            chapter = ChapterId.CHAPTER_3_JINN_CHASE,
            playerPos = Vec3(-10.65f, 1.55f, 0.2f),
            playerYaw = 90f,
            playerIsOutside = false,
            playerIsCrouching = true,
            playerIsHiding = true,
            flashlightOn = false,
            playerNoiseLevel = 0f
        )
        assertEquals(0f, hideRes.playerDamaged, 0.01f)
        assertEquals(JinnAiState.SEARCHING_HIDING, jinn.state)
    }

    @Test
    fun weatherTriggersLightningAndDelayedThunder() {
        val weather = WeatherSystem()
        var sawLightning = false
        var sawThunder = false
        repeat(400) {
            val res = weather.update(0.05f, isOutside = true, jinnState = JinnAiState.PATROL)
            if (res.lightningTriggeredNow) sawLightning = true
            if (res.thunderBoomNow) sawThunder = true
        }
        assertTrue(sawLightning)
        assertTrue(sawThunder)
    }

    @Test
    fun fearSystemIncreasesInDarkAndCalmsWhenHidingSafely() {
        val fear = FearSystem()
        val darker = fear.updateFear(
            currentFear = 20f, dt = 2f,
            flashlightOn = false, batteryLevel = 50f, generatorRunning = false,
            isOutside = true, isHiding = false, jinnDistance = 15f,
            jinnVisible = false, jinnState = JinnAiState.PATROL, thunderBoomNow = true
        )
        assertTrue(darker > 25f)

        val calmer = fear.updateFear(
            currentFear = 50f, dt = 2f,
            flashlightOn = false, batteryLevel = 50f, generatorRunning = false,
            isOutside = false, isHiding = true, jinnDistance = 14f,
            jinnVisible = false, jinnState = JinnAiState.PATROL, thunderBoomNow = false
        )
        assertTrue(calmer < 50f)
    }

    @Test
    fun saveDataRoundTripPreservesState() {
        val sample = GameSaveData(
            playerX = -5.2f,
            playerY = 3.4f,
            playerZ = -2.1f,
            yaw = 135f,
            pitch = -10f,
            currentChapter = ChapterId.CHAPTER_4_CEMETERY_BASEMENT,
            fearLevel = 42.5f,
            batteryLevel = 68f,
            flashlightOn = true,
            playerHealth = 92f,
            generatorRunning = true,
            secretWallOpen = true,
            collectedItemIds = listOf("pk_letter", "pk_crowbar"),
            openedDoorIds = listOf("door_main_front", "door_bedroom_1"),
            unlockedDoorIds = listOf("door_bedroom_1"),
            openedDrawerIds = listOf("drawer_kitchen"),
            solvedPuzzles = listOf("PADLOCK_4_DIGIT"),
            triggeredEvents = listOf("cemetery_intro"),
            photoPiecesPlaced = listOf(0, 1)
        )
        val encoded = GameSaveRepository.encodeSaveJson(sample)
        val decoded = GameSaveRepository.decodeSaveJson(encoded)
        assertNotNull(decoded)
        assertEquals(sample.currentChapter, decoded!!.currentChapter)
        assertEquals(sample.generatorRunning, decoded.generatorRunning)
        assertEquals(sample.collectedItemIds, decoded.collectedItemIds)
        assertEquals(sample.photoPiecesPlaced, decoded.photoPiecesPlaced)
    }
}
