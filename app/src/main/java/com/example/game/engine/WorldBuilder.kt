package com.example.game.engine

import com.example.game.model.DoorState
import com.example.game.model.DrawerState
import com.example.game.model.HidingSpot
import com.example.game.model.HidingType
import com.example.game.model.PuzzleType
import com.example.game.model.WorldPickup
import com.example.game.model.WorldPuzzleNode
import kotlin.math.abs

data class RenderBlock(
    val pos: Vec3,
    val scale: Vec3,
    val rotY: Float = 0f,
    val rotX: Float = 0f,
    val texture: TextureId,
    val uvScaleX: Float = 1f,
    val uvScaleY: Float = 1f,
    val tintR: Float = 1f,
    val tintG: Float = 1f,
    val tintB: Float = 1f,
    val isSwayingCurtain: Boolean = false,
    val isEmissive: Boolean = false,
    val collider: Boolean = true
)

data class PointLightNode(
    val pos: Vec3,
    val colorR: Float,
    val colorG: Float,
    val colorB: Float,
    val intensity: Float,
    val requiresGenerator: Boolean = false,
    val flickers: Boolean = true
)

class GameWorld {
    val staticBlocks = mutableListOf<RenderBlock>()
    val staticColliders = mutableListOf<AABB>()
    val pointLights = mutableListOf<PointLightNode>()
    val doors = mutableListOf<DoorState>()
    val drawers = mutableListOf<DrawerState>()
    val hidingSpots = mutableListOf<HidingSpot>()
    val pickups = mutableListOf<WorldPickup>()
    val puzzleNodes = mutableListOf<WorldPuzzleNode>()

    var secretWallPos = Vec3(-1.5f, 1.5f, -2.0f)
    var secretWallCollider = AABB(-2.4f, 0f, -2.2f, -0.6f, 3.2f, -1.8f)

    init {
        buildHouseAndCemetery()
    }

    private fun addBlock(
        cx: Float, cy: Float, cz: Float,
        sx: Float, sy: Float, sz: Float,
        tex: TextureId,
        rotY: Float = 0f,
        rotX: Float = 0f,
        uvX: Float = 1f,
        uvY: Float = 1f,
        tintR: Float = 1f, tintG: Float = 1f, tintB: Float = 1f,
        sway: Boolean = false,
        emissive: Boolean = false,
        collider: Boolean = true
    ) {
        staticBlocks += RenderBlock(
            pos = Vec3(cx, cy, cz),
            scale = Vec3(sx, sy, sz),
            rotY = rotY,
            rotX = rotX,
            texture = tex,
            uvScaleX = uvX,
            uvScaleY = uvY,
            tintR = tintR, tintG = tintG, tintB = tintB,
            isSwayingCurtain = sway,
            isEmissive = emissive,
            collider = collider
        )
        if (collider && rotY == 0f && rotX == 0f) {
            staticColliders += AABB(
                cx - sx * 0.5f, cy - sy * 0.5f, cz - sz * 0.5f,
                cx + sx * 0.5f, cy + sy * 0.5f, cz + sz * 0.5f
            )
        }
    }

    /** Helper to build a wall spanning from x1..x2, z1..z2, y1..y2. */
    private fun addWall(
        x1: Float, z1: Float, x2: Float, z2: Float,
        y1: Float, y2: Float, tex: TextureId,
        uvTile: Float = 0.5f
    ) {
        val cx = (x1 + x2) * 0.5f
        val cy = (y1 + y2) * 0.5f
        val cz = (z1 + z2) * 0.5f
        val sx = abs(x2 - x1).coerceAtLeast(0.18f)
        val sy = abs(y2 - y1)
        val sz = abs(z2 - z1).coerceAtLeast(0.18f)
        addBlock(cx, cy, cz, sx, sy, sz, tex, uvX = (sx + sz) * uvTile, uvY = sy * uvTile)
    }

    private fun buildHouseAndCemetery() {
        // ============================================================
        // 1. EXTERIOR GROUND, RURAL ROAD, BROKEN CAR, & CEMETERY
        // ============================================================
        // Large dark muddy ground
        addBlock(4f, -0.1f, 2f, 64f, 0.2f, 56f, TextureId.DIRT_CEMETERY, uvX = 18f, uvY = 18f, collider = false)
        // Dirt path from road to porch
        addBlock(0f, 0.01f, 13f, 2.8f, 0.04f, 15f, TextureId.DIRT_CEMETERY, tintR = 0.78f, tintG = 0.72f, tintB = 0.65f, collider = false)
        // Front porch slab + Algerian arched porch pillars + roof overhang
        addBlock(0f, 0.04f, 7.0f, 4.4f, 0.1f, 2.4f, TextureId.STONE_BASEMENT, collider = false)
        addBlock(-1.9f, 1.6f, 7.9f, 0.28f, 3.2f, 0.28f, TextureId.STONE_BASEMENT)
        addBlock(1.9f, 1.6f, 7.9f, 0.28f, 3.2f, 0.28f, TextureId.STONE_BASEMENT)
        addBlock(0f, 3.25f, 7.0f, 4.6f, 0.24f, 2.6f, TextureId.WOOD_AGED, collider = false)

        // Broken-down Algerian rural car at (-4, 0, 17.5) with wheels & faint hazard taillights
        addBlock(-4f, 0.55f, 17.5f, 2.0f, 0.72f, 4.2f, TextureId.CAR_METAL, rotY = 18f, collider = false)
        addBlock(-4f, 1.15f, 17.3f, 1.7f, 0.58f, 2.1f, TextureId.CAR_METAL, rotY = 18f, collider = false)
        addBlock(-4.85f, 0.32f, 16.0f, 0.32f, 0.62f, 0.62f, TextureId.JINN_SHROUD, rotY = 18f, collider = false)
        addBlock(-3.05f, 0.32f, 16.4f, 0.32f, 0.62f, 0.62f, TextureId.JINN_SHROUD, rotY = 18f, collider = false)
        addBlock(-4.4f, 0.62f, 15.5f, 0.35f, 0.16f, 0.12f, TextureId.DOOR_ORNATE, tintR = 1.6f, tintG = 0.25f, tintB = 0.2f, emissive = true, rotY = 18f, collider = false)
        staticColliders += AABB(-5.4f, 0f, 15.2f, -2.6f, 1.8f, 19.8f)

        // Asphalt rural road strip & crooked warning sign
        addBlock(-4f, 0.01f, 20.0f, 32f, 0.03f, 3.8f, TextureId.STONE_BASEMENT, tintR = 0.55f, tintG = 0.55f, tintB = 0.58f, uvX = 10f, uvY = 2f, collider = false)
        addBlock(3.4f, 1.1f, 15.8f, 0.12f, 2.2f, 0.12f, TextureId.IRON_RUSTY, collider = false)
        addBlock(3.4f, 2.0f, 15.8f, 0.75f, 0.5f, 0.08f, TextureId.IRON_RUSTY, rotY = -12f, collider = false)

        // Cemetery perimeter low stone walls (around X: 8..24, Z: -12..14) + rusty iron fence posts
        addWall(7.5f, -12f, 24f, -12f, 0f, 1.4f, TextureId.STONE_BASEMENT) // North cemetery wall
        addWall(24f, -12f, 24f, 14f, 0f, 1.4f, TextureId.STONE_BASEMENT)  // East cemetery wall
        addWall(7.5f, 14f, 24f, 14f, 0f, 1.4f, TextureId.STONE_BASEMENT)  // South cemetery wall
        for (fx in 9..23 step 2) {
            addBlock(fx.toFloat(), 1.85f, 14f, 0.07f, 0.95f, 0.07f, TextureId.IRON_RUSTY, collider = false)
            addBlock(fx.toFloat(), 1.85f, -12f, 0.07f, 0.95f, 0.07f, TextureId.IRON_RUSTY, collider = false)
        }
        // West cemetery divider with gate gap at Z: 7.8..10.2 and kitchen back door at Z: 1.9..3.2
        addWall(7.5f, -12f, 7.5f, 1.9f, 0f, 1.5f, TextureId.STONE_BASEMENT)
        addWall(7.5f, 3.2f, 7.5f, 7.8f, 0f, 1.5f, TextureId.STONE_BASEMENT)
        addWall(7.5f, 10.2f, 7.5f, 14f, 0f, 1.5f, TextureId.STONE_BASEMENT)

        // Rusty Iron Cemetery Gate at (7.5, 0, 7.8)
        doors += DoorState(
            id = "door_cemetery_gate",
            position = Vec3(7.5f, 0f, 7.8f),
            width = 2.4f, height = 2.1f, thickness = 0.12f,
            baseYaw = -90f, isLocked = false,
            nameAr = "بوابة المقبرة الحديدية", nameEn = "Rusty Cemetery Gate"
        )

        // Varied Old Graves, Stepped Algerian Tombs & Headstones in the Cemetery
        val graveCoords = listOf(
            Vec3(11.5f, 0f, 6.5f), Vec3(14.5f, 0f, 6.5f), Vec3(18.0f, 0f, 6.0f),
            Vec3(11.5f, 0f, 2.0f), Vec3(15.0f, 0f, 2.0f), Vec3(19.5f, 0f, 1.5f),
            Vec3(11.5f, 0f, -3.5f), Vec3(14.5f, 0f, -3.5f), Vec3(17.5f, 0f, -3.5f), // Marked disturbed grave!
            Vec3(14.0f, 0f, -7.5f)
        )
        graveCoords.forEachIndexed { idx, g ->
            val rot = if (idx % 3 == 0) 6f else if (idx % 3 == 1) -4f else 0f
            // Grave mound/slab
            addBlock(g.x, 0.18f, g.z, 1.0f, 0.36f, 2.0f, TextureId.GRAVESTONE, rotY = rot,
                tintR = if (idx == 8) 0.65f else 0.9f, tintG = if (idx == 8) 0.55f else 0.9f, tintB = if (idx == 8) 0.45f else 0.9f)
            // Stepped upper shrine stone on older graves
            if (idx % 2 == 0 && idx != 8) {
                addBlock(g.x, 0.44f, g.z, 0.65f, 0.22f, 1.45f, TextureId.GRAVESTONE, rotY = rot)
            }
            // Headstone stele
            addBlock(g.x, 0.72f, g.z - 0.85f, 0.65f, 1.15f, 0.22f, TextureId.GRAVESTONE, rotY = rot)
        }
        // Old Stone Cemetery Well near Keeper's Hut
        addBlock(16.2f, 0.48f, -9.2f, 1.3f, 0.96f, 1.3f, TextureId.STONE_BASEMENT)
        addBlock(16.2f, 1.55f, -9.2f, 1.4f, 0.16f, 1.4f, TextureId.WOOD_AGED, collider = false)

        // Dry Twisted Trees (Trunk + crooked branches)
        val treeCoords = listOf(
            Vec3(10.0f, 0f, 11.2f), Vec3(21.5f, 0f, 9.5f),
            Vec3(21.5f, 0f, -1.0f), Vec3(10.5f, 0f, -9.5f),
            Vec3(-7.0f, 0f, 12.0f)
        )
        for (t in treeCoords) {
            addBlock(t.x, 1.8f, t.z, 0.48f, 3.6f, 0.48f, TextureId.BARK_DRY)
            addBlock(t.x + 0.6f, 3.1f, t.z + 0.2f, 0.22f, 1.8f, 0.22f, TextureId.BARK_DRY, rotY = 25f, rotX = 35f, collider = false)
            addBlock(t.x - 0.5f, 2.8f, t.z - 0.3f, 0.20f, 1.6f, 0.20f, TextureId.BARK_DRY, rotY = -30f, rotX = -32f, collider = false)
        }

        // Small Old Cemetery Keeper's Hut (X: 18..22, Z: -11..-7, entrance south at X: 20, Z: -7)
        addBlock(20f, 0.02f, -9f, 4f, 0.08f, 4f, TextureId.STONE_BASEMENT, collider = false)
        addBlock(20f, 2.65f, -9f, 4.3f, 0.2f, 4.3f, TextureId.WOOD_AGED, collider = false)
        addWall(18f, -11f, 22f, -11f, 0f, 2.6f, TextureId.STONE_BASEMENT)
        addWall(18f, -11f, 18f, -7f, 0f, 2.6f, TextureId.STONE_BASEMENT)
        addWall(22f, -11f, 22f, -7f, 0f, 2.6f, TextureId.STONE_BASEMENT)
        addWall(18f, -7f, 19.3f, -7f, 0f, 2.6f, TextureId.STONE_BASEMENT)
        addWall(20.7f, -7f, 22f, -7f, 0f, 2.6f, TextureId.STONE_BASEMENT)

        // Dim Lanterns outside (Porch + Cemetery path + Hut)
        val lanternPositions = listOf(
            Vec3(1.6f, 2.3f, 6.4f),
            Vec3(9.5f, 2.0f, 8.8f),
            Vec3(16.5f, 2.0f, 3.5f),
            Vec3(19.0f, 2.1f, -6.7f)
        )
        for (lp in lanternPositions) {
            addBlock(lp.x, lp.y * 0.5f, lp.z, 0.14f, lp.y, 0.14f, TextureId.IRON_RUSTY, collider = false)
            addBlock(lp.x, lp.y, lp.z, 0.28f, 0.34f, 0.28f, TextureId.DOOR_ORNATE,
                tintR = 1.6f, tintG = 1.1f, tintB = 0.5f, emissive = true, collider = false)
            pointLights += PointLightNode(lp, 1.0f, 0.68f, 0.35f, intensity = 1.25f, requiresGenerator = false, flickers = true)
        }

        // ============================================================
        // 2. GROUND FLOOR OF THE ALGERIAN HOUSE (Y: 0.0 .. 3.2)
        // ============================================================
        // Ground floor slabs (split around Secret Basement stairwell at X: -2.3..-0.7, Z: -6.0..-2.0)
        addBlock(3.3f, 0f, 0f, 8.2f, 0.1f, 12.2f, TextureId.FLOOR_ZELLIGE, uvX = 5f, uvY = 6f, collider = false)
        addBlock(-6.9f, 0f, 0f, 9.2f, 0.1f, 12.2f, TextureId.FLOOR_ZELLIGE, uvX = 5f, uvY = 6f, collider = false)
        addBlock(-1.5f, 0f, 2.0f, 1.8f, 0.1f, 8.0f, TextureId.FLOOR_ZELLIGE, uvX = 1.2f, uvY = 4f, collider = false)
        // Ground floor exterior perimeter walls:
        // South Front Wall (Z = 6): doorway at X: -0.7..+0.7
        addWall(-11.5f, 6f, -0.7f, 6f, 0f, 3.2f, TextureId.PLASTER_CRACKED)
        addWall(0.7f, 6f, 7.5f, 6f, 0f, 3.2f, TextureId.PLASTER_CRACKED)
        addWall(-0.7f, 6f, 0.7f, 6f, 2.4f, 3.2f, TextureId.PLASTER_CRACKED)
        // North Rear Wall (Z = -6)
        addWall(-11.5f, -6f, 7.5f, -6f, 0f, 3.2f, TextureId.PLASTER_CRACKED)
        // West Outer Wall (X = -11.5, Z = -6..6)
        addWall(-11.5f, -6f, -11.5f, 6f, 0f, 3.2f, TextureId.PLASTER_CRACKED)
        // East Outer Wall (X = 7.5): Kitchen Back Door at Z: 1.9..3.2, broken window at Z: -0.5..0.5
        addWall(7.5f, -6f, 7.5f, 1.9f, 0f, 3.2f, TextureId.PLASTER_CRACKED)
        addWall(7.5f, 3.2f, 7.5f, 6f, 0f, 3.2f, TextureId.PLASTER_CRACKED)
        addWall(7.5f, 1.9f, 7.5f, 3.2f, 2.4f, 3.2f, TextureId.PLASTER_CRACKED)

        // Main Wooden Front Door at (-0.7, 0, 6)
        doors += DoorState(
            id = "door_main_front",
            position = Vec3(-0.7f, 0f, 6f),
            width = 1.4f, height = 2.4f, baseYaw = 0f,
            isOpen = true, openProgress = 0.85f,
            nameAr = "الباب الخشبي الرئيسي", nameEn = "Old Wooden Front Door"
        )
        // Kitchen Back Door to Yard/Cemetery at (7.5, 0, 1.9)
        doors += DoorState(
            id = "door_kitchen_yard",
            position = Vec3(7.5f, 0f, 1.9f),
            width = 1.3f, height = 2.4f, baseYaw = -90f,
            isOpen = false,
            nameAr = "الباب الخلفي نحو المقبرة", nameEn = "Back Door to Cemetery"
        )

        // Salon <-> East Kitchen & Stairwell divider (X = 4):
        // Doorway to Kitchen at Z: 0.5..1.8; Doorway to Staircase bay at Z: -4.8..-3.4
        // Broken window opening looking East at Z: 3.3..4.7 (waist high 1.0..2.4)
        addWall(4f, 4.7f, 4f, 6f, 0f, 3.2f, TextureId.PLASTER_CRACKED)
        addWall(4f, 3.3f, 4f, 4.7f, 0f, 1.0f, TextureId.PLASTER_CRACKED)
        addWall(4f, 3.3f, 4f, 4.7f, 2.4f, 3.2f, TextureId.PLASTER_CRACKED)
        addWall(4f, 1.8f, 4f, 3.3f, 0f, 3.2f, TextureId.PLASTER_CRACKED)
        addWall(4f, 0.5f, 4f, 1.8f, 2.4f, 3.2f, TextureId.PLASTER_CRACKED)
        addWall(4f, -3.4f, 4f, 0.5f, 0f, 3.2f, TextureId.PLASTER_CRACKED)
        addWall(4f, -4.8f, 4f, -3.4f, 2.4f, 3.2f, TextureId.PLASTER_CRACKED)
        addWall(4f, -6f, 4f, -4.8f, 0f, 3.2f, TextureId.PLASTER_CRACKED)
        // Swaying Curtains in Salon broken window
        addBlock(4.02f, 1.75f, 4.0f, 0.06f, 1.5f, 1.3f, TextureId.CURTAIN_FABRIC, sway = true, collider = false)

        // Kitchen / Stairwell divider (Z = -2, X: 4..7.5)
        addWall(4f, -2f, 7.5f, -2f, 0f, 3.2f, TextureId.PLASTER_CRACKED)

        // Salon <-> North Storage divider (Z = -2, X: -4..4) with Secret Panel gap at X: -2.3..-0.7
        addWall(-4f, -2f, -2.3f, -2f, 0f, 3.2f, TextureId.PLASTER_CRACKED)
        addWall(-0.7f, -2f, 4f, -2f, 0f, 3.2f, TextureId.PLASTER_CRACKED)

        // Salon <-> West Corridor divider (X = -4, Z: -6..6):
        // Doorway Salon->Corridor at Z: 0.4..1.8; Doorway Corridor->Storage at Z: -4.7..-3.4
        addWall(-4f, 1.8f, -4f, 6f, 0f, 3.2f, TextureId.PLASTER_CRACKED)
        addWall(-4f, 0.4f, -4f, 1.8f, 2.4f, 3.2f, TextureId.PLASTER_CRACKED)
        addWall(-4f, -3.4f, -4f, 0.4f, 0f, 3.2f, TextureId.PLASTER_CRACKED)
        addWall(-4f, -4.7f, -4f, -3.4f, 2.4f, 3.2f, TextureId.PLASTER_CRACKED)
        addWall(-4f, -6f, -4f, -4.7f, 0f, 3.2f, TextureId.PLASTER_CRACKED)

        // Bathroom (X: -7.5..-4, Z: 3.5..6) doorway at X: -6.2..-5.0, Z: 3.5
        addWall(-7.5f, 3.5f, -6.2f, 3.5f, 0f, 3.2f, TextureId.TILE_BATHROOM)
        addWall(-5.0f, 3.5f, -4f, 3.5f, 0f, 3.2f, TextureId.TILE_BATHROOM)
        addWall(-6.2f, 3.5f, -5.0f, 3.5f, 2.4f, 3.2f, TextureId.TILE_BATHROOM)
        addWall(-7.5f, 3.5f, -7.5f, 6f, 0f, 3.2f, TextureId.TILE_BATHROOM)

        // Bedroom 1 (X: -11.5..-7.5, Z: -2..6) doorway at X: -7.5, Z: 0.4..1.7
        addWall(-7.5f, 1.7f, -7.5f, 3.5f, 0f, 3.2f, TextureId.PLASTER_CRACKED)
        addWall(-7.5f, 0.4f, -7.5f, 1.7f, 2.4f, 3.2f, TextureId.PLASTER_CRACKED)
        addWall(-7.5f, -6f, -7.5f, 0.4f, 0f, 3.2f, TextureId.PLASTER_CRACKED)
        addWall(-11.5f, -2f, -7.5f, -2f, 0f, 3.2f, TextureId.PLASTER_CRACKED)

        // Doors inside Ground Floor (Z-aligned doors use baseYaw = -90f so they swing along +Z into doorway!)
        doors += DoorState(
            id = "door_kitchen",
            position = Vec3(4f, 0f, 0.5f),
            width = 1.3f, height = 2.4f, baseYaw = -90f,
            nameAr = "باب المطبخ القديم", nameEn = "Old Kitchen Door"
        )
        doors += DoorState(
            id = "door_storage",
            position = Vec3(-4f, 0f, -4.7f),
            width = 1.3f, height = 2.4f, baseYaw = -90f,
            nameAr = "باب المخزن", nameEn = "Storage Room Door"
        )
        doors += DoorState(
            id = "door_bathroom",
            position = Vec3(-6.2f, 0f, 3.5f),
            width = 1.2f, height = 2.4f, baseYaw = 0f,
            triggersScareOnOpen = true,
            nameAr = "باب الحمام", nameEn = "Bathroom Door"
        )
        doors += DoorState(
            id = "door_bedroom_1",
            position = Vec3(-7.5f, 0f, 0.4f),
            width = 1.3f, height = 2.4f, baseYaw = -90f,
            isLocked = true, requiredItemId = "key_bedroom",
            nameAr = "باب غرفة النوم الأولى (مقفل)", nameEn = "Bedroom 1 Door (Locked)"
        )

        // Ground Floor Props & Details (distinct per room!)
        // Salon: Woven Algerian rug, low sofa, brass tea table, stopped clock, chandelier, portraits
        addBlock(1.4f, 0.06f, 1.5f, 3.2f, 0.02f, 3.6f, TextureId.RUG_ALGERIAN, collider = false)
        addBlock(2.4f, 0.35f, 2.2f, 1.9f, 0.7f, 0.9f, TextureId.CURTAIN_FABRIC, tintR = 0.65f, tintG = 0.35f, tintB = 0.30f)
        addBlock(2.3f, 0.25f, 0.7f, 1.1f, 0.5f, 0.75f, TextureId.WOOD_AGED)
        addBlock(2.3f, 0.56f, 0.7f, 0.35f, 0.12f, 0.35f, TextureId.DOOR_ORNATE, tintR = 1.4f, tintG = 1.1f, tintB = 0.5f, collider = false) // Brass tea tray
        addBlock(0f, 2.95f, 2.0f, 0.45f, 0.35f, 0.45f, TextureId.IRON_RUSTY, collider = false) // Ceiling chandelier
        addBlock(-3.88f, 1.9f, 2.8f, 0.14f, 1.1f, 0.65f, TextureId.CLOCK_STOPPED, collider = false)
        addBlock(-1.6f, 1.9f, 5.88f, 0.7f, 0.9f, 0.08f, TextureId.PORTRAIT_FAMILY, collider = false)
        addBlock(2.2f, 1.9f, -1.88f, 0.7f, 0.9f, 0.08f, TextureId.PORTRAIT_FAMILY, collider = false)
        // Kitchen: stone counter + stove + dining table + wall shelf + sliding drawer
        addBlock(6.6f, 0.45f, -0.5f, 1.0f, 0.9f, 2.6f, TextureId.STONE_BASEMENT)
        addBlock(6.8f, 1.85f, -0.5f, 0.45f, 0.08f, 2.2f, TextureId.WOOD_AGED, collider = false)
        addBlock(5.2f, 0.45f, -1.4f, 1.2f, 0.9f, 0.9f, TextureId.IRON_RUSTY)
        addBlock(5.4f, 0.38f, 3.8f, 1.2f, 0.76f, 0.85f, TextureId.WOOD_AGED) // Small kitchen table
        drawers += DrawerState(
            id = "drawer_kitchen",
            position = Vec3(6.05f, 0.65f, -0.5f),
            slideDir = Vec3(-1f, 0f, 0f),
            containedItemId = "key_bedroom",
            nameAr = "درج المطبخ القديم", nameEn = "Old Kitchen Drawer"
        )
        // Bathroom: tiled bathtub, sink + wall mirror
        addBlock(-4.6f, 0.45f, 5.4f, 0.8f, 0.9f, 0.6f, TextureId.TILE_BATHROOM)
        addBlock(-6.8f, 0.32f, 4.9f, 0.95f, 0.64f, 1.8f, TextureId.TILE_BATHROOM) // Old tub
        addBlock(-4.6f, 1.65f, 5.88f, 1.1f, 1.2f, 0.08f, TextureId.MIRROR_GLASS, collider = false)
        // Bedroom 1: Algerian rug, Bed (Hiding), Closet (Hiding), Side Drawer
        addBlock(-9.5f, 0.06f, 2.4f, 2.2f, 0.02f, 2.8f, TextureId.RUG_ALGERIAN, collider = false)
        addBlock(-10.2f, 0.45f, 4.3f, 2.0f, 0.75f, 1.4f, TextureId.WOOD_AGED)
        addBlock(-10.8f, 1.15f, 0.2f, 0.95f, 2.3f, 1.4f, TextureId.DOOR_ORNATE) // Closet
        addBlock(-8.5f, 0.4f, 5.2f, 0.8f, 0.8f, 0.7f, TextureId.WOOD_AGED) // Nightstand
        drawers += DrawerState(
            id = "drawer_bedroom1",
            position = Vec3(-8.5f, 0.55f, 4.82f),
            slideDir = Vec3(0f, 0f, -1f),
            containedItemId = "photo_1",
            nameAr = "درج طاولة الغرفة الأولى", nameEn = "Bedroom 1 Drawer"
        )
        hidingSpots += HidingSpot(
            id = "hide_closet_b1", type = HidingType.CLOSET,
            approachPos = Vec3(-9.7f, 0f, 0.2f), insideCamPos = Vec3(-10.65f, 1.55f, 0.2f),
            peekYaw = 90f, peekPitch = 0f,
            nameAr = "خزانة غرفة النوم الأولى", nameEn = "Bedroom 1 Closet"
        )
        hidingSpots += HidingSpot(
            id = "hide_bed_b1", type = HidingType.UNDER_BED,
            approachPos = Vec3(-10.2f, 0f, 3.1f), insideCamPos = Vec3(-10.2f, 0.35f, 4.3f),
            peekYaw = 180f, peekPitch = 0f,
            nameAr = "تحت سرير الغرفة الأولى", nameEn = "Under Bedroom 1 Bed"
        )
        // Storage: stacked crates, dusty barrels, & leaning wooden ladder
        addBlock(1.8f, 0.55f, -4.8f, 1.1f, 1.1f, 1.1f, TextureId.WOOD_AGED)
        addBlock(0.3f, 0.45f, -5.0f, 0.9f, 0.9f, 0.9f, TextureId.WOOD_AGED)
        addBlock(0.3f, 1.20f, -5.0f, 0.65f, 0.65f, 0.65f, TextureId.WOOD_AGED)
        addBlock(-2.6f, 0.65f, -4.8f, 0.9f, 1.3f, 0.9f, TextureId.IRON_RUSTY)
        addBlock(3.2f, 1.3f, -5.5f, 0.6f, 2.6f, 0.12f, TextureId.WOOD_AGED, rotX = -15f, collider = false)

        // Ground floor staircase up to Upper Floor: X: 4.5..7.2, Z: -2.3..-5.7 (climbs as Z goes from -2.3 -> -5.7? No, climbs as Z goes North -> South or South -> North)
        // Let's make it ascend going South from Z = -5.5 (Y=0) to Z = -2.3 (Y=3.4), wait: doorway at X=4, Z=-4.1 enters at Y=0!
        // So steps start at Z=-4.6 (Y=0) and ascend going East? No: X from 4.6 -> 7.2! Even cleaner:
        // Wait: doorway at X=4, Z=-4.1 enters onto X=4.2..7.5, Z=-6..-2. Steps from Z=-3.5 (Y=0) ascending North to Z=-5.8 (Y=3.4) or X from 4.8 (Y=0) to X=7.2 (Y=3.4)!
        // Actually Z from -3.5 (Y=0) ascending North to Z=-5.8 doesn't reach 3.4 gently. Let's have 10 steps from Z=-2.4 (Y=0.3) ascending toward Z=-5.8 (Y=3.4) -> wait: doorway is at X=4, Z=-4.1, which is in the middle!
        // So instead: make the doorway into the Stairwell at X=4, Z=-5.3 (bottom of stairs!), and stairs ascend South from Z=-4.6 (Y=0.2) to Z=-2.1 (Y=3.4)!
        // Let's build visual steps along Z: -4.6 to -2.1 (X: 4.6..7.2)
        for (i in 0 until 10) {
            val frac = (i + 1) / 10f
            val stepY = frac * 3.4f
            val stepZ = -4.6f + frac * 2.5f
            addBlock(5.9f, stepY * 0.5f, stepZ, 2.5f, stepY, 0.28f, TextureId.FLOOR_WOOD_CREAKY, collider = false)
        }

        // ============================================================
        // 3. UPPER FLOOR (Y: 3.4 .. 6.6)
        // ============================================================
        // Upper Floor Slabs (leave stairwell cutout at X: 4.4..7.5, Z: -5.2..-1.9!)
        addBlock(-2.5f, 3.32f, 0f, 13.0f, 0.16f, 12.2f, TextureId.FLOOR_WOOD_CREAKY, uvX = 8f, uvY = 8f, collider = false)
        addBlock(5.8f, 3.32f, 2.0f, 3.6f, 0.16f, 8.2f, TextureId.FLOOR_WOOD_CREAKY, uvX = 3f, uvY = 5f, collider = false)
        // Upper Floor Outer Walls (Y: 3.4 .. 6.6)
        addWall(-9f, 6f, 7.5f, 6f, 3.4f, 6.6f, TextureId.PLASTER_CRACKED)
        addWall(-9f, -6f, 7.5f, -6f, 3.4f, 6.6f, TextureId.PLASTER_CRACKED)
        addWall(-9f, -6f, -9f, 6f, 3.4f, 6.6f, TextureId.PLASTER_CRACKED)
        addWall(7.5f, -6f, 7.5f, 6f, 3.4f, 6.6f, TextureId.PLASTER_CRACKED)

        // Upper Hallway / Bedroom 2 (X: -4..1.5, Z: -2..6), doorway at Z: -2, X: -2..-0.6
        addWall(-4f, -2f, -2.0f, -2f, 3.4f, 6.6f, TextureId.PLASTER_CRACKED)
        addWall(-0.6f, -2f, 1.5f, -2f, 3.4f, 6.6f, TextureId.PLASTER_CRACKED)
        addWall(-2.0f, -2f, -0.6f, -2f, 5.8f, 6.6f, TextureId.PLASTER_CRACKED)
        addWall(1.5f, -2f, 1.5f, 6f, 3.4f, 6.6f, TextureId.PLASTER_CRACKED)

        // Bedroom 3 (Locked Padlock Room, X: -9..-4, Z: -6..6), doorway at X: -4, Z: -4.6..-3.3
        addWall(-4f, -3.3f, -4f, 6f, 3.4f, 6.6f, TextureId.PLASTER_CRACKED)
        addWall(-4f, -4.6f, -4f, -3.3f, 5.8f, 6.6f, TextureId.PLASTER_CRACKED)
        addWall(-4f, -6f, -4f, -4.6f, 3.4f, 6.6f, TextureId.PLASTER_CRACKED)

        doors += DoorState(
            id = "door_bedroom_2",
            position = Vec3(-2.0f, 3.4f, -2f),
            width = 1.4f, height = 2.4f, baseYaw = 0f,
            nameAr = "باب غرفة الطفلة (الطابق العلوي)", nameEn = "Child's Bedroom Door"
        )
        doors += DoorState(
            id = "door_bedroom_3",
            position = Vec3(-4f, 3.4f, -4.6f),
            width = 1.3f, height = 2.4f, baseYaw = -90f,
            isLocked = true, requiredPuzzleId = PuzzleType.PADLOCK_4_DIGIT,
            nameAr = "باب الغرفة المقفولة (قفل أرقام)", nameEn = "Locked Bedroom 3 (4-Digit Padlock)"
        )

        // Upper stairwell wooden safety railing along West edge of stairwell
        addWall(4.3f, -5.2f, 4.3f, -2.1f, 3.4f, 4.35f, TextureId.WOOD_AGED)

        // Bedroom 2 (Child's Room): Rug, Bed, Closet, Toy blocks, Desk
        addBlock(-1.5f, 3.42f, 1.8f, 2.2f, 0.02f, 2.2f, TextureId.RUG_ALGERIAN, collider = false)
        addBlock(-2.8f, 3.8f, 4.4f, 1.7f, 0.72f, 1.2f, TextureId.WOOD_AGED)
        addBlock(0.7f, 4.55f, 3.8f, 0.95f, 2.3f, 1.4f, TextureId.DOOR_ORNATE)
        addBlock(0.5f, 3.8f, 0.5f, 1.1f, 0.8f, 0.8f, TextureId.WOOD_AGED)
        addBlock(-1.6f, 3.55f, 2.5f, 0.28f, 0.28f, 0.28f, TextureId.DOOR_ORNATE, tintR = 0.7f, tintG = 0.9f, tintB = 1.1f, collider = false)
        addBlock(-1.2f, 3.52f, 2.8f, 0.22f, 0.22f, 0.22f, TextureId.ROOF_TERRACOTTA, collider = false)
        hidingSpots += HidingSpot(
            id = "hide_closet_b2", type = HidingType.CLOSET,
            approachPos = Vec3(-0.3f, 3.4f, 3.8f), insideCamPos = Vec3(0.55f, 4.95f, 3.8f),
            peekYaw = -90f, peekPitch = 0f,
            nameAr = "خزانة غرفة الطفلة", nameEn = "Bedroom 2 Closet"
        )
        hidingSpots += HidingSpot(
            id = "hide_bed_b2", type = HidingType.UNDER_BED,
            approachPos = Vec3(-2.8f, 3.4f, 3.1f), insideCamPos = Vec3(-2.8f, 3.72f, 4.4f),
            peekYaw = 180f, peekPitch = 0f,
            nameAr = "تحت سرير غرفة الطفلة", nameEn = "Under Bedroom 2 Bed"
        )

        // Bedroom 3 Props (Bed + Table + Tall Bookcase)
        addBlock(-7.6f, 3.8f, 3.8f, 1.8f, 0.75f, 1.3f, TextureId.WOOD_AGED)
        addBlock(-7.8f, 3.85f, -3.5f, 1.1f, 0.9f, 1.6f, TextureId.WOOD_AGED)
        addBlock(-8.4f, 4.6f, -0.5f, 0.65f, 2.4f, 1.8f, TextureId.WOOD_AGED)
        hidingSpots += HidingSpot(
            id = "hide_bed_b3", type = HidingType.UNDER_BED,
            approachPos = Vec3(-7.6f, 3.4f, 2.5f), insideCamPos = Vec3(-7.6f, 3.72f, 3.8f),
            peekYaw = 180f, peekPitch = 0f,
            nameAr = "تحت سرير الغرفة الثالثة", nameEn = "Under Bedroom 3 Bed"
        )

        // Rooftop Staircase (X: 2.0..4.2, ascending from Z = -0.8 (Y=3.4) to Z = 3.2 (Y=6.8))
        for (i in 0 until 10) {
            val frac = (i + 1) / 10f
            val stepY = 3.4f + frac * 3.4f
            val stepZ = -0.8f + frac * 4.0f
            addBlock(3.1f, 3.4f + (stepY - 3.4f) * 0.5f, stepZ, 2.0f, stepY - 3.4f, 0.44f, TextureId.FLOOR_WOOD_CREAKY, collider = false)
        }

        // ============================================================
        // 4. ROOFTOP (Y = 6.8)
        // ============================================================
        // Roof deck + Terracotta eaves border leaving rooftop stairwell opening at X: 2.0..4.2, Z: -0.9..3.4
        addBlock(-3.5f, 6.72f, 0f, 11.0f, 0.16f, 12.2f, TextureId.STONE_BASEMENT, uvX = 6f, uvY = 6f, collider = false)
        addBlock(5.8f, 6.72f, 0f, 3.4f, 0.16f, 12.2f, TextureId.STONE_BASEMENT, uvX = 3f, uvY = 6f, collider = false)
        addBlock(3.1f, 6.72f, -3.45f, 2.4f, 0.16f, 5.1f, TextureId.STONE_BASEMENT, collider = false)
        addBlock(3.1f, 6.72f, 4.7f, 2.4f, 0.16f, 2.6f, TextureId.STONE_BASEMENT, collider = false)
        addBlock(-0.75f, 6.62f, 6.3f, 17.5f, 0.25f, 0.7f, TextureId.ROOF_TERRACOTTA, uvX = 8f, uvY = 1f, collider = false)
        // Rooftop parapet walls (Y: 6.8..7.8)
        addWall(-9f, 6f, 7.5f, 6f, 6.8f, 7.8f, TextureId.PLASTER_CRACKED)
        addWall(-9f, -6f, 7.5f, -6f, 6.8f, 7.8f, TextureId.PLASTER_CRACKED)
        addWall(-9f, -6f, -9f, 6f, 6.8f, 7.8f, TextureId.PLASTER_CRACKED)
        addWall(7.5f, -6f, 7.5f, 6f, 6.8f, 7.8f, TextureId.PLASTER_CRACKED)
        // Old antenna, stone chimney, & rooftop water cistern barrel
        addBlock(-6.5f, 8.2f, 4.2f, 0.12f, 2.8f, 0.12f, TextureId.IRON_RUSTY, collider = false)
        addBlock(-6.5f, 9.2f, 4.2f, 1.5f, 0.08f, 0.08f, TextureId.IRON_RUSTY, collider = false)
        addBlock(-7.6f, 7.55f, -4.2f, 1.1f, 1.5f, 1.1f, TextureId.STONE_BASEMENT) // Chimney
        addBlock(6.2f, 7.4f, -4.4f, 1.1f, 1.2f, 1.1f, TextureId.IRON_RUSTY) // Old cistern

        // ============================================================
        // 5. SECRET BASEMENT (Y: -3.2 .. 0.0)
        // ============================================================
        // Secret Stairs behind Salon wall (X: -2.2..-0.8, descending from Z: -2.2 (Y=0) to Z: -6.2 (Y=-3.2))
        for (i in 0 until 8) {
            val frac = (i + 1) / 8f
            val stepY = -frac * 3.2f
            val stepZ = -2.2f - frac * 4.0f
            addBlock(-1.5f, stepY - 0.15f, stepZ, 1.5f, 0.3f, 0.55f, TextureId.STONE_BASEMENT, collider = false)
        }
        // Basement Chamber Floor & Stone Support Pillars & Walls (X: -6..4, Z: -12..-6, Y: -3.2..0.0)
        addBlock(-1f, -3.28f, -9f, 10.5f, 0.16f, 6.5f, TextureId.STONE_BASEMENT, uvX = 6f, uvY = 4f, collider = false)
        addWall(-6f, -12f, 4f, -12f, -3.2f, 0f, TextureId.STONE_BASEMENT)
        addWall(-6f, -12f, -6f, -6f, -3.2f, 0f, TextureId.STONE_BASEMENT)
        addWall(4f, -12f, 4f, -6f, -3.2f, 0f, TextureId.STONE_BASEMENT)
        addWall(-6f, -6f, -2.3f, -6f, -3.2f, 0f, TextureId.STONE_BASEMENT)
        addWall(-0.7f, -6f, 4f, -6f, -3.2f, 0f, TextureId.STONE_BASEMENT)
        addBlock(-4.4f, -1.6f, -9.2f, 0.55f, 3.2f, 0.55f, TextureId.STONE_BASEMENT)
        addBlock(0.8f, -1.6f, -9.2f, 0.55f, 3.2f, 0.55f, TextureId.STONE_BASEMENT)
        // Basement Gate Door at (-2.2, -3.2, -6.0)
        doors += DoorState(
            id = "door_basement",
            position = Vec3(-2.2f, -3.2f, -6.0f),
            width = 1.4f, height = 2.4f, baseYaw = 0f,
            isLocked = true, requiredItemId = "key_basement",
            nameAr = "باب القبو الحديدي", nameEn = "Iron Basement Door"
        )
        // Electric Generator at (2.4, -3.2, -9.2)
        addBlock(2.4f, -2.55f, -9.2f, 1.3f, 1.3f, 1.0f, TextureId.IRON_RUSTY, tintR = 0.7f, tintG = 0.8f, tintB = 0.75f)
        // Ritual Truth Altar at (-1.5, -3.2, -11.0) + candles & rug
        addBlock(-1.5f, -3.19f, -10.6f, 2.8f, 0.02f, 2.2f, TextureId.RUG_ALGERIAN, collider = false)
        addBlock(-1.5f, -2.68f, -11.0f, 1.8f, 1.05f, 0.9f, TextureId.GRAVESTONE)
        addBlock(-2.1f, -2.05f, -10.8f, 0.1f, 0.24f, 0.1f, TextureId.DOOR_ORNATE, tintR = 1.8f, tintG = 0.9f, tintB = 0.35f, emissive = true, collider = false)
        addBlock(-0.9f, -2.05f, -10.8f, 0.1f, 0.24f, 0.1f, TextureId.DOOR_ORNATE, tintR = 1.8f, tintG = 0.9f, tintB = 0.35f, emissive = true, collider = false)
        pointLights += PointLightNode(Vec3(-1.5f, -1.8f, -10.7f), 1.0f, 0.48f, 0.20f, intensity = 0.95f, requiresGenerator = false, flickers = true)

        // ============================================================
        // 6. INTERIOR LIGHTS (Flickering & Generator-Powered)
        // ============================================================
        pointLights += PointLightNode(Vec3(0f, 2.9f, 2f), 1.0f, 0.78f, 0.45f, intensity = 1.35f, requiresGenerator = true, flickers = true) // Salon
        pointLights += PointLightNode(Vec3(-5.5f, 2.9f, 0f), 0.9f, 0.65f, 0.35f, intensity = 1.15f, requiresGenerator = true, flickers = true) // Corridor
        pointLights += PointLightNode(Vec3(-1.5f, 6.2f, -3.5f), 0.95f, 0.75f, 0.45f, intensity = 1.25f, requiresGenerator = true, flickers = true) // Upper Hall
        pointLights += PointLightNode(Vec3(-1.5f, -0.4f, -9.0f), 0.75f, 0.95f, 0.70f, intensity = 1.5f, requiresGenerator = true, flickers = false) // Basement

        // ============================================================
        // 7. COLLECTIBLE ITEMS & INTERACTIVE PUZZLE NODES
        // ============================================================
        pickups += WorldPickup("pk_letter", "letter_code", Vec3(-8.5f, 0.85f, 5.2f))          // Bedroom 1 nightstand
        pickups += WorldPickup("pk_battery1", "battery_1", Vec3(-4.6f, 0.95f, 5.4f))         // Bathroom sink
        pickups += WorldPickup("pk_crowbar", "crowbar", Vec3(1.8f, 1.15f, -4.8f))            // Storage crate
        pickups += WorldPickup("pk_photo2", "photo_2", Vec3(0.3f, 0.95f, -5.0f))             // Storage crate
        pickups += WorldPickup("pk_diary", "diary_symbols", Vec3(0.5f, 0.88f + 3.4f, 0.5f))  // Bedroom 2 desk
        pickups += WorldPickup("pk_photo3", "photo_3", Vec3(-2.8f, 0.85f + 3.4f, 4.8f))       // Bedroom 2 bed
        pickups += WorldPickup("pk_fuse", "generator_fuse", Vec3(-7.8f, 1.0f + 3.4f, -3.5f)) // Bedroom 3 table
        pickups += WorldPickup("pk_key_base", "key_basement", Vec3(-7.6f, 0.9f + 3.4f, -3.2f))
        pickups += WorldPickup("pk_photo4", "photo_4", Vec3(-7.6f, 0.85f + 3.4f, 3.8f))      // Bedroom 3 bed
        pickups += WorldPickup("pk_shovel", "shovel", Vec3(20.6f, 0.5f, -9.8f))              // Cemetery hut
        pickups += WorldPickup("pk_map", "map_house", Vec3(19.3f, 0.5f, -9.5f))              // Cemetery hut
        pickups += WorldPickup("pk_battery2", "battery_2", Vec3(21.2f, 0.5f, -8.2f))         // Cemetery hut
        pickups += WorldPickup("pk_medallion", "silver_medallion", Vec3(17.5f, 0.42f, -3.5f), requiresToolId = "shovel", isBuried = true) // Marked grave!

        // Puzzle interaction nodes
        puzzleNodes += WorldPuzzleNode(
            id = "pz_generator",
            puzzleType = PuzzleType.GENERATOR_SWITCHBOARD,
            position = Vec3(2.4f, -2.5f, -9.2f),
            nameAr = "مولد الكهرباء", nameEn = "Electric Generator"
        )
        puzzleNodes += WorldPuzzleNode(
            id = "pz_altar_symbols",
            puzzleType = PuzzleType.SYMBOL_SEQUENCE,
            position = Vec3(-1.5f, -2.4f, -11.0f),
            nameAr = "مذبح النقوش الأربعة", nameEn = "Four-Symbol Stone Altar"
        )
        puzzleNodes += WorldPuzzleNode(
            id = "pz_photo_board",
            puzzleType = PuzzleType.PHOTO_ASSEMBLY,
            position = Vec3(-1.5f, 1.3f, 5.6f), // Salon table / wall board
            nameAr = "تجميع الصورة العائلية", nameEn = "Assemble Family Photo"
        )
    }

    /**
     * Returns smooth floor height Y under (x, z) closest to currentFootY, supporting
     * Ground Floor (0), Upper Floor (3.4), Rooftop (6.8), Secret Basement (-3.2), and all 3 staircases!
     */
    fun getFloorHeightAt(x: Float, z: Float, currentFootY: Float): Float {
        // 1. Ground <-> Upper Staircase (X: 4.5..7.3, Z: -4.8..-2.0)
        if (x in 4.4f..7.4f && z in -4.9f..-1.9f && currentFootY > -1.0f && currentFootY < 4.5f) {
            val t = ((z - (-4.6f)) / 2.5f).coerceIn(0f, 1f)
            return t * 3.4f
        }
        // 2. Upper <-> Rooftop Staircase (X: 2.0..4.2, Z: -0.9..3.4)
        if (x in 1.9f..4.3f && z in -1.0f..3.5f && currentFootY > 2.2f) {
            val t = ((z - (-0.8f)) / 4.0f).coerceIn(0f, 1f)
            return 3.4f + t * 3.4f
        }
        // 3. Salon <-> Secret Basement Staircase (X: -2.3..-0.7, Z: -6.3..-2.1)
        if (x in -2.35f..-0.65f && z in -6.35f..-2.0f && currentFootY < 1.2f) {
            val t = ((-2.2f - z) / 4.0f).coerceIn(0f, 1f)
            return -t * 3.2f
        }
        // 4. Flat floors based on current altitude
        return when {
            currentFootY < -1.6f -> -3.2f
            currentFootY > 5.2f -> 6.8f
            currentFootY > 1.8f -> 3.4f
            else -> 0f
        }
    }

    fun isInsideHouse(pos: Vec3): Boolean {
        if (pos.y < -1.0f) return true // Basement
        return pos.x in -11.5f..7.5f && pos.z in -6f..6f && pos.y < 6.4f
    }

    fun getZoneName(pos: Vec3, ar: Boolean): String {
        if (pos.y < -1.5f) return if (ar) "القبو السري" else "Secret Basement"
        if (pos.y > 5.5f) return if (ar) "سطح المنزل" else "Rooftop"
        if (pos.y > 2.2f) {
            return when {
                pos.x < -4f -> if (ar) "الغرفة الثالثة (المقفولة)" else "Bedroom 3"
                pos.x in -4f..1.5f && pos.z > -2f -> if (ar) "غرفة الطفلة (الطابق العلوي)" else "Child's Bedroom"
                else -> if (ar) "الممر العلوي" else "Upper Hallway"
            }
        }
        if (pos.x > 7.5f) {
            return if (pos.x in 18f..22f && pos.z in -11f..-7f)
                (if (ar) "كوخ حارس المقبرة" else "Cemetery Keeper's Hut")
            else
                (if (ar) "المقبرة الخارجية" else "Old Cemetery")
        }
        if (pos.z > 6f || pos.x < -11.5f) return if (ar) "فناء المنزل والطريق" else "House Yard & Road"
        return when {
            pos.x in -4f..4f && pos.z in -2f..6f -> if (ar) "الصالة الكبيرة" else "Grand Salon"
            pos.x in 4f..7.5f && pos.z > -2f -> if (ar) "المطبخ القديم" else "Old Kitchen"
            pos.x in 4f..7.5f && pos.z <= -2f -> if (ar) "الدرج للطابق العلوي" else "Upper Staircase"
            pos.x in -4f..4f && pos.z < -2f -> if (ar) "المخزن القديم" else "Storage Room"
            pos.x in -7.5f..-4f && pos.z > 3.5f -> if (ar) "الحمام" else "Bathroom"
            pos.x < -7.5f -> if (ar) "غرفة النوم الأولى" else "Bedroom 1"
            else -> if (ar) "الممر المظلم" else "Dark Corridor"
        }
    }

    fun checkCollision(
        cx: Float,
        cz: Float,
        footY: Float,
        radius: Float = 0.34f,
        secretWallOpen: Boolean,
        openDoorIds: Set<String> = emptySet()
    ): Boolean {
        val bottomY = footY + 0.25f
        val topY = footY + 1.65f
        for (box in staticColliders) {
            if (box.intersectsCylinder(cx, cz, bottomY, topY, radius)) return true
        }
        if (!secretWallOpen && secretWallCollider.intersectsCylinder(cx, cz, bottomY, topY, radius)) {
            return true
        }
        for (d in doors) {
            if (d.openProgress < 0.65f && !openDoorIds.contains(d.id)) {
                val halfW = d.width * 0.5f
                val dBox = if (abs(d.baseYaw % 180f) < 10f) {
                    AABB(d.position.x, d.position.y, d.position.z - 0.16f, d.position.x + d.width, d.position.y + d.height, d.position.z + 0.16f)
                } else {
                    AABB(d.position.x - 0.16f, d.position.y, d.position.z, d.position.x + 0.16f, d.position.y + d.height, d.position.z + d.width)
                }
                if (dBox.intersectsCylinder(cx, cz, bottomY, topY, radius)) return true
            }
        }
        // Keep player inside playable exterior bounds
        if (cx < -16f || cx > 23.6f || cz < -11.6f || cz > 21.5f) return true
        return false
    }
}
