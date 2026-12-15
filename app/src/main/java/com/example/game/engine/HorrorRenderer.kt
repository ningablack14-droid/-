package com.example.game.engine

import android.opengl.GLES30
import android.opengl.GLSurfaceView
import android.opengl.Matrix
import com.example.game.model.GraphicsQuality
import com.example.game.model.JinnAiState
import com.example.game.model.JinnScareType
import com.example.game.model.UiScreen
import java.util.concurrent.atomic.AtomicReference
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

data class RenderSnapshot(
    val screen: UiScreen = UiScreen.TITLE,
    val camPos: Vec3 = Vec3(0f, 1.65f, 12f),
    val camYaw: Float = 0f,
    val camPitch: Float = 0f,
    val camRoll: Float = 0f,
    val flashlightOn: Boolean = true,
    val flashlightIntensity: Float = 1f,
    val generatorRunning: Boolean = false,
    val secretWallOpen: Boolean = false,
    val jinnVisible: Boolean = false,
    val jinnPos: Vec3 = Vec3(14f, 0f, 3f),
    val jinnYaw: Float = 0f,
    val jinnState: JinnAiState = JinnAiState.DORMANT,
    val jinnScareType: JinnScareType = JinnScareType.NONE,
    val jinnOpacity: Float = 1f,
    val rainIntensity: Float = 0.75f,
    val fogDensity: Float = 0.035f,
    val lightningFlash: Float = 0f,
    val windStrength: Float = 0.5f,
    val fearLevel: Float = 0f,
    val quality: GraphicsQuality = GraphicsQuality.MEDIUM,
    val doorProgress: Map<String, Float> = emptyMap(),
    val drawerProgress: Map<String, Float> = emptyMap(),
    val collectedPickupIds: Set<String> = emptySet(),
    val isInsideHouse: Boolean = false
)

class HorrorRenderer(
    private val world: GameWorld
) : GLSurfaceView.Renderer {

    val snapshotRef = AtomicReference(RenderSnapshot())

    private val textures = TextureAtlas()
    private lateinit var cubeMesh: GlMesh
    private lateinit var quadMesh: GlMesh
    private lateinit var doorMesh: GlMesh

    private var worldProgram = 0
    private var particleProgram = 0

    // Uniform locations for world shader
    private var uMvpLoc = 0
    private var uModelLoc = 0
    private var uTexLoc = 0
    private var uUvScaleLoc = 0
    private var uTintLoc = 0
    private var uCamPosLoc = 0
    private var uFlashPosLoc = 0
    private var uFlashDirLoc = 0
    private var uFlashPowerLoc = 0
    private var uLightningLoc = 0
    private var uFogDensityLoc = 0
    private var uFogColorLoc = 0
    private var uTimeLoc = 0
    private var uSwayLoc = 0
    private var uEmissiveLoc = 0
    private var uMoonBoostLoc = 0
    private var uHighQualityLoc = 0
    private var uLightPosLoc = IntArray(4)
    private var uLightColLoc = IntArray(4)

    // Uniform locations for particle shader
    private var puMvpLoc = 0
    private var puTexLoc = 0
    private var puColorLoc = 0

    private val projMatrix = FloatArray(16)
    private val viewMatrix = FloatArray(16)
    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)

    private var width = 1280
    private var height = 720
    private var animTime = 0f
    private var lastFrameNs = System.nanoTime()

    private data class RainDrop(var x: Float, var y: Float, var z: Float, var speed: Float)
    private data class FogPlane(var x: Float, var y: Float, var z: Float, var scale: Float, var speed: Float)
    private val rainDrops = Array(240) {
        val rng = Random(it + 10)
        RainDrop(rng.nextFloat() * 34f - 10f, rng.nextFloat() * 9f, rng.nextFloat() * 34f - 12f, 9f + rng.nextFloat() * 4f)
    }
    private val fogClouds = Array(28) {
        val rng = Random(it + 500)
        FogPlane(8f + rng.nextFloat() * 15f, 0.7f + rng.nextFloat() * 1.1f, rng.nextFloat() * 22f - 10f, 3.2f + rng.nextFloat() * 2.5f, 0.25f + rng.nextFloat() * 0.35f)
    }
    private val leaves = Array(36) {
        val rng = Random(it + 900)
        RainDrop(rng.nextFloat() * 32f - 8f, 0.3f + rng.nextFloat() * 3.5f, rng.nextFloat() * 26f - 10f, 1.5f + rng.nextFloat() * 1.5f)
    }
    private val dustMotes = Array(48) {
        val rng = Random(it + 1400)
        RainDrop(rng.nextFloat() * 17f - 10f, 0.4f + rng.nextFloat() * 5.6f, rng.nextFloat() * 11f - 5.5f, 0.18f + rng.nextFloat() * 0.25f)
    }
    private val cobwebPositions = listOf(
        Vec3(-3.65f, 2.75f, 5.65f),
        Vec3(3.65f, 2.75f, -1.65f),
        Vec3(-7.15f, 2.75f, 3.15f),
        Vec3(-3.65f, 2.75f, -5.65f),
        Vec3(-1.15f, 6.15f, -1.65f)
    )

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        GLES30.glEnable(GLES30.GL_DEPTH_TEST)
        GLES30.glEnable(GLES30.GL_BLEND)
        GLES30.glBlendFunc(GLES30.GL_SRC_ALPHA, GLES30.GL_ONE_MINUS_SRC_ALPHA)
        GLES30.glClearColor(0.02f, 0.03f, 0.05f, 1f)

        textures.initAll()
        cubeMesh = MeshFactory.createUnitCube()
        quadMesh = MeshFactory.createQuad()
        doorMesh = MeshFactory.createHingedDoorMesh()

        worldProgram = buildProgram(WORLD_VS, WORLD_FS)
        particleProgram = buildProgram(PARTICLE_VS, PARTICLE_FS)

        uMvpLoc = GLES30.glGetUniformLocation(worldProgram, "uMvp")
        uModelLoc = GLES30.glGetUniformLocation(worldProgram, "uModel")
        uTexLoc = GLES30.glGetUniformLocation(worldProgram, "uTex")
        uUvScaleLoc = GLES30.glGetUniformLocation(worldProgram, "uUvScale")
        uTintLoc = GLES30.glGetUniformLocation(worldProgram, "uTint")
        uCamPosLoc = GLES30.glGetUniformLocation(worldProgram, "uCamPos")
        uFlashPosLoc = GLES30.glGetUniformLocation(worldProgram, "uFlashPos")
        uFlashDirLoc = GLES30.glGetUniformLocation(worldProgram, "uFlashDir")
        uFlashPowerLoc = GLES30.glGetUniformLocation(worldProgram, "uFlashPower")
        uLightningLoc = GLES30.glGetUniformLocation(worldProgram, "uLightning")
        uFogDensityLoc = GLES30.glGetUniformLocation(worldProgram, "uFogDensity")
        uFogColorLoc = GLES30.glGetUniformLocation(worldProgram, "uFogColor")
        uTimeLoc = GLES30.glGetUniformLocation(worldProgram, "uTime")
        uSwayLoc = GLES30.glGetUniformLocation(worldProgram, "uSway")
        uEmissiveLoc = GLES30.glGetUniformLocation(worldProgram, "uEmissive")
        uMoonBoostLoc = GLES30.glGetUniformLocation(worldProgram, "uMoonBoost")
        uHighQualityLoc = GLES30.glGetUniformLocation(worldProgram, "uHighQuality")
        for (i in 0 until 4) {
            uLightPosLoc[i] = GLES30.glGetUniformLocation(worldProgram, "uLightPos[$i]")
            uLightColLoc[i] = GLES30.glGetUniformLocation(worldProgram, "uLightCol[$i]")
        }

        puMvpLoc = GLES30.glGetUniformLocation(particleProgram, "uMvp")
        puTexLoc = GLES30.glGetUniformLocation(particleProgram, "uTex")
        puColorLoc = GLES30.glGetUniformLocation(particleProgram, "uColor")
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        this.width = width.coerceAtLeast(1)
        this.height = height.coerceAtLeast(1)
        GLES30.glViewport(0, 0, this.width, this.height)
    }

    override fun onDrawFrame(gl: GL10?) {
        val now = System.nanoTime()
        val dt = ((now - lastFrameNs) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
        lastFrameNs = now
        animTime += dt

        val snap = snapshotRef.get()
        val aspect = width.toFloat() / height.toFloat()
        val fov = 66f + (snap.fearLevel / 100f) * 6f
        Matrix.perspectiveM(projMatrix, 0, fov, aspect, 0.08f, 75f)

        val flashMul = snap.lightningFlash.coerceIn(0f, 1f)
        GLES30.glClearColor(
            0.02f + flashMul * 0.35f,
            0.03f + flashMul * 0.40f,
            0.06f + flashMul * 0.55f,
            1f
        )
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT or GLES30.GL_DEPTH_BUFFER_BIT)

        // Setup View Matrix (Title orbit vs Gameplay/Cutscene FPS)
        val effectiveCamPos: Vec3
        val effectiveDir: Vec3
        if (snap.screen == UiScreen.TITLE || snap.screen == UiScreen.LOADING) {
            val orbitX = 5.5f + sin(animTime * 0.14f) * 3.8f
            val orbitZ = 14.5f + cos(animTime * 0.11f) * 1.6f
            effectiveCamPos = Vec3(orbitX, 2.45f, orbitZ)
            val lookTarget = Vec3(3.5f, 1.8f, 1.5f)
            effectiveDir = (lookTarget - effectiveCamPos).normalized()
            Matrix.setLookAtM(
                viewMatrix, 0,
                effectiveCamPos.x, effectiveCamPos.y, effectiveCamPos.z,
                lookTarget.x, lookTarget.y, lookTarget.z,
                0f, 1f, 0f
            )
        } else {
            effectiveCamPos = snap.camPos
            effectiveDir = Math3D.forwardVector(snap.camYaw, snap.camPitch)
            val target = effectiveCamPos + effectiveDir
            val rollRad = Math.toRadians(snap.camRoll.toDouble()).toFloat()
            val upX = sin(rollRad)
            val upY = cos(rollRad)
            Matrix.setLookAtM(
                viewMatrix, 0,
                effectiveCamPos.x, effectiveCamPos.y, effectiveCamPos.z,
                target.x, target.y, target.z,
                upX, upY, 0f
            )
        }
        Matrix.multiplyMM(vpMatrix, 0, projMatrix, 0, viewMatrix, 0)

        GLES30.glUseProgram(worldProgram)
        GLES30.glUniform3f(uCamPosLoc, effectiveCamPos.x, effectiveCamPos.y, effectiveCamPos.z)
        // Handheld flashlight origin with subtle natural breathing sway
        val swayOffset = sin(animTime * 1.8f) * 0.025f
        val flashRight = Math3D.rightVector(snap.camYaw)
        val handPos = effectiveCamPos + flashRight * (0.14f + swayOffset) + Vec3(0f, -0.15f + cos(animTime * 2.1f) * 0.015f, 0f)
        GLES30.glUniform3f(uFlashPosLoc, handPos.x, handPos.y, handPos.z)
        GLES30.glUniform3f(uFlashDirLoc, effectiveDir.x, effectiveDir.y, effectiveDir.z)
        val flashPower = if (snap.screen == UiScreen.TITLE) 0.35f else if (snap.flashlightOn) snap.flashlightIntensity else 0f
        GLES30.glUniform1f(uFlashPowerLoc, flashPower)
        GLES30.glUniform1f(uLightningLoc, flashMul)
        GLES30.glUniform1f(uFogDensityLoc, snap.fogDensity)
        GLES30.glUniform3f(
            uFogColorLoc,
            0.03f + flashMul * 0.28f,
            0.045f + flashMul * 0.32f,
            0.07f + flashMul * 0.45f
        )
        GLES30.glUniform1f(uTimeLoc, animTime)
        GLES30.glUniform1f(uMoonBoostLoc, if (snap.isInsideHouse) 0.14f else 0.34f)
        GLES30.glUniform1f(uHighQualityLoc, if (snap.quality == GraphicsQuality.LOW) 0f else 1f)

        // Upload up to 4 nearest point lights
        uploadPointLights(snap, effectiveCamPos)

        // 1. Night Sky dome/backdrop box
        drawSkyBackdrop(effectiveCamPos, flashMul)

        // 2. Static 3D House & Cemetery World Blocks (with distance culling)
        val maxDistSq = when (snap.quality) {
            GraphicsQuality.LOW -> 32f * 32f
            GraphicsQuality.MEDIUM -> 46f * 46f
            GraphicsQuality.HIGH -> 68f * 68f
        }
        for (b in world.staticBlocks) {
            if (b.pos.horizontalDistanceTo(effectiveCamPos).let { it * it } > maxDistSq && b.scale.x < 20f) continue
            drawBox(
                b.pos, b.scale, b.rotY, b.rotX, b.texture,
                b.uvScaleX, b.uvScaleY, b.tintR, b.tintG, b.tintB,
                sway = b.isSwayingCurtain, emissive = b.isEmissive
            )
        }

        // 3. Secret Salon Wall Panel (slides open when secretWallOpen is true)
        val wallSlide = if (snap.secretWallOpen) 1.65f else 0f
        drawBox(
            Vec3(-1.5f + wallSlide, 1.6f, -2.0f),
            Vec3(1.65f, 3.2f, 0.2f),
            0f, 0f, TextureId.PLASTER_CRACKED,
            tintR = 0.92f, tintG = 0.88f, tintB = 0.84f
        )

        // 4. Hinged Animated Doors
        for (d in world.doors) {
            val prog = snap.doorProgress[d.id] ?: d.openProgress
            val swingAngle = prog * 92f
            val totalYaw = d.baseYaw + swingAngle
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, d.position.x, d.position.y, d.position.z)
            Matrix.rotateM(modelMatrix, 0, totalYaw, 0f, 1f, 0f)
            Matrix.scaleM(modelMatrix, 0, d.width, d.height, d.thickness)
            bindAndDrawMesh(
                doorMesh,
                if (d.id.contains("cemetery")) TextureId.IRON_RUSTY else TextureId.DOOR_ORNATE,
                1f, 1f, 1f, 1f, 1f, sway = false, emissive = false
            )
        }

        // 5. Sliding Animated Drawers
        for (dr in world.drawers) {
            val prog = snap.drawerProgress[dr.id] ?: dr.openProgress
            val offset = dr.slideDir * (prog * 0.42f)
            drawBox(
                dr.position + offset,
                Vec3(0.55f, 0.22f, 0.55f),
                0f, 0f, TextureId.WOOD_AGED,
                tintR = 1.05f, tintG = 0.95f, tintB = 0.85f
            )
            // Small visible key/fragment inside open drawer before collected
            if (prog > 0.4f && dr.containedItemId != null && !snap.collectedPickupIds.contains("drawer_${dr.id}")) {
                drawBox(
                    dr.position + offset + Vec3(0f, 0.14f, 0f),
                    Vec3(0.16f, 0.06f, 0.16f),
                    animTime * 45f, 0f, TextureId.DOOR_ORNATE,
                    tintR = 1.6f, tintG = 1.3f, tintB = 0.6f, emissive = true
                )
            }
        }

        // 6. Collectible 3D Pickups (subtle glint)
        for (pk in world.pickups) {
            if (snap.collectedPickupIds.contains(pk.id)) continue
            val bob = sin(animTime * 2.2f + pk.position.x) * 0.03f
            val tex = when {
                pk.isBuried -> TextureId.DIRT_CEMETERY
                pk.itemId.contains("battery") -> TextureId.IRON_RUSTY
                pk.itemId.contains("photo") || pk.itemId.contains("letter") || pk.itemId.contains("diary") || pk.itemId.contains("map") -> TextureId.PORTRAIT_FAMILY
                else -> TextureId.DOOR_ORNATE
            }
            val size = if (pk.isBuried) Vec3(0.65f, 0.18f, 0.65f) else Vec3(0.24f, 0.16f, 0.24f)
            drawBox(
                pk.position + Vec3(0f, bob, 0f),
                size,
                if (pk.isBuried) 0f else animTime * 28f,
                0f, tex,
                tintR = if (pk.isBuried) 0.7f else 1.45f,
                tintG = if (pk.isBuried) 0.55f else 1.35f,
                tintB = if (pk.isBuried) 0.45f else 1.15f,
                emissive = !pk.isBuried
            )
        }

        // 7. Articulated 3D Jinn Character (Main Entity + Mirror Reflection scare!)
        if (snap.jinnVisible) {
            drawArticulatedJinn(snap.jinnPos, snap.jinnYaw, snap.jinnState, snap.jinnOpacity)
        } else if (snap.screen == UiScreen.TITLE && sin(animTime * 0.45f) > 0.78f) {
            // Distant silhouette watcher in cemetery during Title Screen
            drawArticulatedJinn(Vec3(13.5f, 0f, 5.0f), -25f, JinnAiState.STALKING, 0.75f)
        }
        if (snap.jinnScareType == JinnScareType.MIRROR_REFLECTION && snap.jinnVisible) {
            // Apparition right behind mirror plane in bathroom
            drawArticulatedJinn(Vec3(-4.6f, 0.35f, 5.72f), 180f, JinnAiState.APPEARANCE_SCARE, 0.9f)
        }

        // 8. Transparent Atmosphere: 3D Rain, Drifting Cemetery Mist, & Flying Leaves
        drawAtmosphereParticles(snap, effectiveCamPos, dt)
    }

    private fun uploadPointLights(snap: RenderSnapshot, camPos: Vec3) {
        val activeLights = mutableListOf<Pair<Vec3, Vec3>>()
        for (l in world.pointLights) {
            if (l.requiresGenerator && !snap.generatorRunning) continue
            if (!snap.quality.enableExtraPointLights && activeLights.size >= 2) break
            val flicker = if (l.flickers) {
                0.78f + 0.22f * sin(animTime * 11f + l.pos.x * 3f) * cos(animTime * 7f)
            } else 1f
            val fearDrop = if (snap.jinnState == JinnAiState.CHASING) 0.55f else 1f
            val i = l.intensity * flicker * fearDrop
            activeLights += l.pos to Vec3(l.colorR * i, l.colorG * i, l.colorB * i)
        }
        // Add eerie crimson/jade aura point light on Jinn when visible
        if (snap.jinnVisible) {
            val isChase = snap.jinnState == JinnAiState.CHASING || snap.jinnState == JinnAiState.APPEARANCE_SCARE
            activeLights += (snap.jinnPos + Vec3(0f, 1.5f, 0f)) to if (isChase) {
                Vec3(1.4f, 0.18f, 0.18f)
            } else {
                Vec3(0.28f, 0.75f, 0.55f)
            }
        }
        val sorted = activeLights.sortedBy { it.first.distanceTo(camPos) }.take(4)
        for (idx in 0 until 4) {
            if (idx < sorted.size) {
                val (p, c) = sorted[idx]
                GLES30.glUniform3f(uLightPosLoc[idx], p.x, p.y, p.z)
                GLES30.glUniform3f(uLightColLoc[idx], c.x, c.y, c.z)
            } else {
                GLES30.glUniform3f(uLightPosLoc[idx], 0f, -999f, 0f)
                GLES30.glUniform3f(uLightColLoc[idx], 0f, 0f, 0f)
            }
        }
    }

    private fun drawSkyBackdrop(camPos: Vec3, flashMul: Float) {
        // Moon quad high in the sky over the cemetery
        GLES30.glDepthMask(false)
        drawBox(
            Vec3(camPos.x + 18f, camPos.y + 18f, camPos.z - 22f),
            Vec3(2.4f, 2.4f, 0.2f),
            -35f, 0f, TextureId.FOG_CLOUD,
            tintR = 0.85f + flashMul * 0.8f, tintG = 0.92f + flashMul * 0.8f, tintB = 1.15f + flashMul,
            emissive = true
        )
        GLES30.glDepthMask(true)
    }

    private fun drawArticulatedJinn(basePos: Vec3, yawDeg: Float, state: JinnAiState, opacity: Float) {
        val hover = sin(animTime * 4.5f) * 0.08f
        val twitch = if (state == JinnAiState.CHASING || state == JinnAiState.APPEARANCE_SCARE) {
            sin(animTime * 27f) * 18f
        } else {
            sin(animTime * 5.2f) * 7f
        }
        val armSwing = if (state == JinnAiState.CHASING) sin(animTime * 11f) * 35f else sin(animTime * 2.5f) * 8f

        // Helper for articulated parts in Jinn local space
        fun drawPart(lx: Float, ly: Float, lz: Float, sx: Float, sy: Float, sz: Float, partPitch: Float, partRoll: Float, tex: TextureId, emissive: Boolean, r: Float, g: Float, b: Float) {
            Matrix.setIdentityM(modelMatrix, 0)
            Matrix.translateM(modelMatrix, 0, basePos.x, basePos.y + hover, basePos.z)
            Matrix.rotateM(modelMatrix, 0, yawDeg, 0f, 1f, 0f)
            Matrix.translateM(modelMatrix, 0, lx, ly, lz)
            if (partPitch != 0f) Matrix.rotateM(modelMatrix, 0, partPitch, 1f, 0f, 0f)
            if (partRoll != 0f) Matrix.rotateM(modelMatrix, 0, partRoll, 0f, 0f, 1f)
            Matrix.scaleM(modelMatrix, 0, sx, sy, sz)
            bindAndDrawMesh(cubeMesh, tex, 1f, 1f, r * opacity, g * opacity, b * opacity, sway = false, emissive = emissive)
        }

        // Tattered shroud lower body / floating cloak + tendrils
        drawPart(0f, 0.72f, 0f, 0.56f, 1.35f, 0.36f, 4f, sin(animTime * 3.1f) * 4f, TextureId.JINN_SHROUD, false, 0.35f, 0.35f, 0.42f)
        drawPart(-0.24f, 0.45f, -0.08f, 0.16f, 0.95f, 0.18f, 12f, sin(animTime * 4.2f) * 9f, TextureId.JINN_SHROUD, false, 0.22f, 0.22f, 0.28f)
        drawPart(0.24f, 0.45f, -0.08f, 0.16f, 0.95f, 0.18f, 10f, -sin(animTime * 4.2f) * 9f, TextureId.JINN_SHROUD, false, 0.22f, 0.22f, 0.28f)
        // Gaunt upper torso & hunched shoulder spine
        drawPart(0f, 1.55f, 0.03f, 0.66f, 0.65f, 0.34f, -10f, twitch * 0.3f, TextureId.JINN_SHROUD, false, 0.42f, 0.4f, 0.48f)
        drawPart(0f, 1.88f, 0.06f, 0.20f, 0.22f, 0.20f, -16f, twitch * 0.5f, TextureId.JINN_SHROUD, false, 0.30f, 0.30f, 0.36f)
        // Unnaturally tilted shrouded head
        drawPart(0f, 2.12f, 0.10f, 0.34f, 0.44f, 0.34f, -12f, twitch, TextureId.JINN_SHROUD, false, 0.3f, 0.3f, 0.35f)
        // Eerie recessed eyes catching the dark
        val eyeRed = if (state == JinnAiState.CHASING || state == JinnAiState.APPEARANCE_SCARE) 1.9f else 0.9f
        val eyeGreen = if (state == JinnAiState.CHASING) 0.22f else 0.95f
        drawPart(-0.08f, 2.14f, 0.28f, 0.055f, 0.04f, 0.03f, 0f, twitch, TextureId.FOG_CLOUD, true, eyeRed, eyeGreen, 0.35f)
        drawPart(0.08f, 2.14f, 0.28f, 0.055f, 0.04f, 0.03f, 0f, twitch, TextureId.FOG_CLOUD, true, eyeRed, eyeGreen, 0.35f)
        // Elongated jointed arms + claws
        drawPart(-0.42f, 1.45f, 0.14f, 0.14f, 0.65f, 0.14f, -32f + armSwing, 14f, TextureId.JINN_SHROUD, false, 0.28f, 0.28f, 0.32f)
        drawPart(-0.48f, 0.98f, 0.30f, 0.10f, 0.58f, 0.10f, -55f + armSwing, 8f, TextureId.JINN_SHROUD, false, 0.22f, 0.22f, 0.26f)
        drawPart(0.42f, 1.45f, 0.14f, 0.14f, 0.65f, 0.14f, -32f - armSwing, -14f, TextureId.JINN_SHROUD, false, 0.28f, 0.28f, 0.32f)
        drawPart(0.48f, 0.98f, 0.30f, 0.10f, 0.58f, 0.10f, -55f - armSwing, -8f, TextureId.JINN_SHROUD, false, 0.22f, 0.22f, 0.26f)
    }

    private fun drawAtmosphereParticles(snap: RenderSnapshot, camPos: Vec3, dt: Float) {
        GLES30.glUseProgram(particleProgram)
        GLES30.glDepthMask(false)

        val maxRain = (snap.quality.maxParticles * 0.6f * snap.rainIntensity).toInt().coerceAtMost(rainDrops.size)
        val rainColorR = 0.65f + snap.lightningFlash * 0.35f
        val rainColorG = 0.78f + snap.lightningFlash * 0.22f

        // 1. 3D Falling Rain outside / through open sky / visible from windows
        for (i in 0 until maxRain) {
            val r = rainDrops[i]
            r.y -= r.speed * dt
            r.x += snap.windStrength * 2.2f * dt
            if (r.y < 0f) {
                r.y = 8.5f
                r.x = camPos.x + (i % 19 - 9) * 1.4f
                r.z = camPos.z + ((i * 7) % 19 - 9) * 1.4f
            }
            // Don't draw rain inside ground/basement rooms (keep rain outside + rooftop!)
            if (r.y < 6.4f && r.x in -11.4f..7.4f && r.z in -5.9f..5.9f) continue
            drawParticleBillboard(Vec3(r.x, r.y, r.z), 0.06f, 0.55f, camPos, TextureId.RAIN_STREAK, rainColorR, rainColorG, 0.95f, 0.45f)
        }

        // 2. Drifting Cemetery Mist & Fog Clouds
        val fogCount = if (snap.quality == GraphicsQuality.LOW) 10 else fogClouds.size
        for (i in 0 until fogCount) {
            val f = fogClouds[i]
            f.x += f.speed * (0.4f + snap.windStrength) * dt
            if (f.x > 24f) f.x = 7.8f
            drawParticleBillboard(Vec3(f.x, f.y, f.z), f.scale, f.scale * 0.55f, camPos, TextureId.FOG_CLOUD, 0.65f, 0.72f, 0.80f, 0.22f)
        }

        // 3. Flying Dry Leaves in Wind
        val leafCount = (snap.quality.maxParticles * 0.12f).toInt().coerceAtMost(leaves.size)
        for (i in 0 until leafCount) {
            val lf = leaves[i]
            lf.x += (1.2f + snap.windStrength * 3.5f) * dt
            lf.y += sin(animTime * 3f + i) * 0.4f * dt
            if (lf.x > 24f) lf.x = -8f
            drawParticleBillboard(Vec3(lf.x, lf.y.coerceIn(0.2f, 4.5f), lf.z), 0.18f, 0.10f, camPos, TextureId.BARK_DRY, 0.6f, 0.45f, 0.3f, 0.75f)
        }

        // 4. Corner Cobwebs & Interior Floating Dust Motes (Medium / High quality)
        if (snap.quality != GraphicsQuality.LOW) {
            for (cw in cobwebPositions) {
                drawParticleBillboard(cw, 0.9f, 0.9f, camPos, TextureId.COBWEB, 0.7f, 0.7f, 0.72f, 0.55f)
            }
            val dustCount = if (snap.quality == GraphicsQuality.HIGH) dustMotes.size else 24
            for (i in 0 until dustCount) {
                val dm = dustMotes[i]
                dm.y += sin(animTime * 0.9f + i) * dm.speed * dt
                drawParticleBillboard(Vec3(dm.x, dm.y, dm.z), 0.045f, 0.045f, camPos, TextureId.DUST_MOTE, 0.95f, 0.9f, 0.75f, 0.35f)
            }
        }

        GLES30.glDepthMask(true)
    }

    private fun drawParticleBillboard(
        pos: Vec3, sx: Float, sy: Float, camPos: Vec3,
        tex: TextureId, r: Float, g: Float, b: Float, a: Float
    ) {
        val dx = camPos.x - pos.x
        val dz = camPos.z - pos.z
        val yaw = Math.toDegrees(kotlin.math.atan2(dx.toDouble(), dz.toDouble())).toFloat()
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, pos.x, pos.y, pos.z)
        Matrix.rotateM(modelMatrix, 0, yaw, 0f, 1f, 0f)
        Matrix.scaleM(modelMatrix, 0, sx, sy, 1f)
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES30.glUniformMatrix4fv(puMvpLoc, 1, false, mvpMatrix, 0)
        GLES30.glUniform4f(puColorLoc, r, g, b, a)
        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, textures.get(tex))
        GLES30.glUniform1i(puTexLoc, 0)
        quadMesh.draw()
    }

    private fun drawBox(
        pos: Vec3, scale: Vec3, rotY: Float, rotX: Float, tex: TextureId,
        uvX: Float = 1f, uvY: Float = 1f,
        tintR: Float = 1f, tintG: Float = 1f, tintB: Float = 1f,
        sway: Boolean = false, emissive: Boolean = false
    ) {
        Matrix.setIdentityM(modelMatrix, 0)
        Matrix.translateM(modelMatrix, 0, pos.x, pos.y, pos.z)
        if (rotY != 0f) Matrix.rotateM(modelMatrix, 0, rotY, 0f, 1f, 0f)
        if (rotX != 0f) Matrix.rotateM(modelMatrix, 0, rotX, 1f, 0f, 0f)
        Matrix.scaleM(modelMatrix, 0, scale.x, scale.y, scale.z)
        bindAndDrawMesh(cubeMesh, tex, uvX, uvY, tintR, tintG, tintB, sway, emissive)
    }

    private fun bindAndDrawMesh(
        mesh: GlMesh, tex: TextureId,
        uvX: Float, uvY: Float,
        tintR: Float, tintG: Float, tintB: Float,
        sway: Boolean, emissive: Boolean
    ) {
        Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)
        GLES30.glUniformMatrix4fv(uMvpLoc, 1, false, mvpMatrix, 0)
        GLES30.glUniformMatrix4fv(uModelLoc, 1, false, modelMatrix, 0)
        GLES30.glUniform2f(uUvScaleLoc, uvX, uvY)
        GLES30.glUniform3f(uTintLoc, tintR, tintG, tintB)
        GLES30.glUniform1f(uSwayLoc, if (sway) 1f else 0f)
        GLES30.glUniform1f(uEmissiveLoc, if (emissive) 1f else 0f)

        GLES30.glActiveTexture(GLES30.GL_TEXTURE0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, textures.get(tex))
        GLES30.glUniform1i(uTexLoc, 0)
        mesh.draw()
    }

    private fun buildProgram(vsSrc: String, fsSrc: String): Int {
        val vs = compileShader(GLES30.GL_VERTEX_SHADER, vsSrc)
        val fs = compileShader(GLES30.GL_FRAGMENT_SHADER, fsSrc)
        val prog = GLES30.glCreateProgram()
        GLES30.glAttachShader(prog, vs)
        GLES30.glAttachShader(prog, fs)
        GLES30.glLinkProgram(prog)
        GLES30.glDeleteShader(vs)
        GLES30.glDeleteShader(fs)
        return prog
    }

    private fun compileShader(type: Int, src: String): Int {
        val id = GLES30.glCreateShader(type)
        GLES30.glShaderSource(id, src)
        GLES30.glCompileShader(id)
        return id
    }

    companion object {
        private const val WORLD_VS = """#version 300 es
layout(location = 0) in vec3 aPos;
layout(location = 1) in vec3 aNormal;
layout(location = 2) in vec2 aUv;

uniform mat4 uMvp;
uniform mat4 uModel;
uniform vec2 uUvScale;
uniform float uTime;
uniform float uSway;

out vec3 vWorldPos;
out vec3 vNormal;
out vec2 vUv;

void main() {
    vec3 pos = aPos;
    if (uSway > 0.5) {
        float wave = sin(uTime * 2.8 + pos.y * 4.0) * (0.5 - pos.y) * 0.14;
        pos.x += wave;
    }
    vec4 worldPos = uModel * vec4(pos, 1.0);
    vWorldPos = worldPos.xyz;
    vNormal = mat3(uModel) * aNormal;
    vUv = aUv * uUvScale;
    gl_Position = uMvp * vec4(pos, 1.0);
}
"""

        private const val WORLD_FS = """#version 300 es
precision mediump float;

in vec3 vWorldPos;
in vec3 vNormal;
in vec2 vUv;

uniform sampler2D uTex;
uniform vec3 uTint;
uniform vec3 uCamPos;
uniform vec3 uFlashPos;
uniform vec3 uFlashDir;
uniform float uFlashPower;
uniform float uLightning;
uniform float uFogDensity;
uniform vec3 uFogColor;
uniform float uEmissive;
uniform float uMoonBoost;
uniform float uHighQuality;
uniform vec3 uLightPos[4];
uniform vec3 uLightCol[4];

out vec4 fragColor;

void main() {
    vec4 albedo = texture(uTex, vUv);
    vec3 N = normalize(vNormal);
    vec3 V = normalize(uCamPos - vWorldPos);

    // Height-based corner/baseboard ambient occlusion for grounded 3D room depth
    float floorH = mod(abs(vWorldPos.y), 3.4);
    float ao = 0.72 + 0.28 * smoothstep(0.0, 0.55, floorH);

    // Base nocturnal moonlight + lightning flash
    vec3 moonDir = normalize(vec3(0.45, 0.85, 0.30));
    float moonDiff = max(dot(N, moonDir), 0.0);
    vec3 lightSum = (vec3(0.045, 0.055, 0.085) + vec3(0.11, 0.14, 0.22) * moonDiff * (uMoonBoost + uLightning * 2.3)) * ao;

    // Warm Tungsten Flashlight Spotlight + subtle cool outer spill + specular wetness
    if (uFlashPower > 0.01) {
        vec3 toFrag = vWorldPos - uFlashPos;
        float dist = length(toFrag);
        vec3 L = normalize(-toFrag);
        float spotCos = dot(normalize(toFrag), normalize(uFlashDir));
        float innerCone = smoothstep(0.84, 0.96, spotCos);
        float outerSpill = smoothstep(0.68, 0.88, spotCos) * 0.35;
        float atten = 1.0 / (1.0 + 0.085 * dist + 0.028 * dist * dist);
        float diff = max(dot(N, L), 0.14);
        vec3 beamCol = mix(vec3(0.75, 0.82, 0.95), vec3(1.10, 0.94, 0.74), innerCone);
        lightSum += beamCol * ((innerCone + outerSpill) * atten * diff * 2.35 * uFlashPower);

        if (uHighQuality > 0.5) {
            vec3 H = normalize(L + V);
            float spec = pow(max(dot(N, H), 0.0), 28.0) * 0.22;
            lightSum += vec3(0.95, 0.90, 0.82) * spec * innerCone * atten * uFlashPower;
        }
    }

    // Up to 4 dynamic point lights (Lanterns, Generator rooms, Jinn aura)
    for (int i = 0; i < 4; i++) {
        vec3 pVec = uLightPos[i] - vWorldPos;
        float d2 = dot(pVec, pVec);
        if (d2 < 110.0) {
            float d = sqrt(d2) + 0.001;
            float att = 1.0 / (1.0 + 0.25 * d + 0.14 * d2);
            float ndotl = max(dot(N, pVec / d), 0.12);
            lightSum += uLightCol[i] * (att * ndotl);
        }
    }

    vec3 lit = albedo.rgb * uTint * (uEmissive > 0.5 ? vec3(1.25) : lightSum);

    // Exponential horror fog
    float camDist = length(vWorldPos - uCamPos);
    float fogFactor = clamp(exp(-pow(camDist * uFogDensity, 1.5)), 0.0, 1.0);
    vec3 finalRgb = mix(uFogColor, lit, fogFactor);
    fragColor = vec4(finalRgb, albedo.a);
}
"""

        private const val PARTICLE_VS = """#version 300 es
layout(location = 0) in vec3 aPos;
layout(location = 2) in vec2 aUv;
uniform mat4 uMvp;
out vec2 vUv;
void main() {
    vUv = aUv;
    gl_Position = uMvp * vec4(aPos, 1.0);
}
"""

        private const val PARTICLE_FS = """#version 300 es
precision mediump float;
in vec2 vUv;
uniform sampler2D uTex;
uniform vec4 uColor;
out vec4 fragColor;
void main() {
    vec4 t = texture(uTex, vUv);
    fragColor = vec4(t.rgb * uColor.rgb, t.a * uColor.a);
}
"""
    }
}
