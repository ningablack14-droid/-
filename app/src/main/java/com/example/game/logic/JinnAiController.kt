package com.example.game.logic

import com.example.game.engine.GameWorld
import com.example.game.engine.Math3D
import com.example.game.engine.Vec3
import com.example.game.model.ChapterId
import com.example.game.model.JinnAiState
import com.example.game.model.JinnScareType
import kotlin.math.atan2
import kotlin.random.Random

class JinnAiController(private val world: GameWorld) {

    var state: JinnAiState = JinnAiState.DORMANT
        private set
    var scareType: JinnScareType = JinnScareType.NONE
        private set
    var pos: Vec3 = Vec3(14f, 0f, 3f)
        private set
    var yaw: Float = 0f
        private set
    var isVisible: Boolean = false
        private set
    var opacity: Float = 1f
        private set

    private var stateTimer = 0f
    private var nextEventCooldown = 14f
    private var lastScareKind = JinnScareType.NONE
    private var investigateTarget: Vec3? = null
    private var sawPlayerHide = false
    private val rng = Random(9911)

    private val patrolWaypoints = listOf(
        Vec3(-5.5f, 0f, 0f),     // West dark corridor
        Vec3(0f, 0f, 1.5f),      // Salon
        Vec3(5.8f, 0f, 0.2f),    // Kitchen
        Vec3(-1.5f, 3.4f, -3.5f),// Upper hall
        Vec3(13.5f, 0f, 3.0f),   // Cemetery center
        Vec3(16.5f, 0f, -4.0f),  // Marked grave area
        Vec3(-1.5f, -3.2f, -8.5f)// Secret basement
    )
    private var waypointIdx = 0

    data class JinnTickResult(
        val triggeredScareNow: Boolean = false,
        val scareType: JinnScareType = JinnScareType.NONE,
        val triggeredSilenceBeforeScare: Boolean = false,
        val playerDamaged: Float = 0f,
        val playGrowlAtPos: Vec3? = null,
        val playShriekAtPos: Vec3? = null,
        val flickerFlashlight: Boolean = false
    )

    fun reset() {
        state = JinnAiState.DORMANT
        scareType = JinnScareType.NONE
        pos = Vec3(14f, 0f, 3f)
        isVisible = false
        stateTimer = 0f
        nextEventCooldown = 16f
        sawPlayerHide = false
    }

    fun registerNoise(noisePos: Vec3, loudness: Float) {
        if (state == JinnAiState.DORMANT) return
        val dist = pos.distanceTo(noisePos)
        if (dist < loudness && state != JinnAiState.CHASING && state != JinnAiState.APPEARANCE_SCARE) {
            investigateTarget = noisePos
            state = JinnAiState.INVESTIGATING_NOISE
            stateTimer = 7f
            isVisible = true
            opacity = 0.85f
        }
    }

    fun triggerScriptedScare(type: JinnScareType, playerPos: Vec3, playerYaw: Float) {
        lastScareKind = type
        scareType = type
        state = JinnAiState.APPEARANCE_SCARE
        stateTimer = when (type) {
            JinnScareType.FRONT_AMBUSH -> 1.7f
            JinnScareType.MIRROR_REFLECTION -> 2.8f
            JinnScareType.DOOR_REVEAL -> 1.9f
            else -> 3.8f
        }
        isVisible = true
        opacity = 0.95f
        val fwd = Math3D.flatForwardVector(playerYaw)
        pos = when (type) {
            JinnScareType.FRONT_AMBUSH -> playerPos + fwd * 1.9f
            JinnScareType.CORRIDOR_STALK -> playerPos + fwd * 6.5f
            JinnScareType.WINDOW_PEEK -> Vec3(7.9f, 0.3f, 4.0f)
            JinnScareType.DOOR_REVEAL -> playerPos + fwd * 2.2f
            JinnScareType.MIRROR_REFLECTION -> Vec3(-4.6f, 0.2f, 5.2f)
            JinnScareType.CEMETERY_WATCHER -> Vec3(14.5f, 0f, 1.5f)
            JinnScareType.NONE -> playerPos + fwd * 5f
        }
        pos = pos.copy(y = if (type == JinnScareType.WINDOW_PEEK) 0.4f else playerPos.y)
        faceToward(playerPos)
    }

    fun startChaseNear(playerPos: Vec3) {
        state = JinnAiState.CHASING
        scareType = JinnScareType.NONE
        stateTimer = 14f
        isVisible = true
        opacity = 1.0f
        sawPlayerHide = false
        // Spawn at fair 6m chase distance
        val offset = if (playerPos.x > 7.5f) Vec3(5.5f, 0f, 4.5f) else Vec3(5.5f, 0f, -4.5f)
        pos = Vec3(
            (playerPos.x + offset.x).coerceIn(-10f, 22f),
            playerPos.y,
            (playerPos.z + offset.z).coerceIn(-10f, 12f)
        )
    }

    fun update(
        dt: Float,
        chapter: ChapterId,
        playerPos: Vec3,
        playerYaw: Float,
        playerIsOutside: Boolean,
        playerIsCrouching: Boolean,
        playerIsHiding: Boolean,
        flashlightOn: Boolean,
        playerNoiseLevel: Float
    ): JinnTickResult {
        var result = JinnTickResult()
        stateTimer -= dt
        nextEventCooldown -= dt

        // Chapter 1 starts dormant until player explores inside; awakens dynamically from Chapter 2+
        if (chapter == ChapterId.CHAPTER_1_ARRIVAL && state == JinnAiState.DORMANT) {
            return result
        }
        if (state == JinnAiState.DORMANT && chapter.number >= 2) {
            state = JinnAiState.PATROL
            stateTimer = 10f
        }

        val dist = pos.distanceTo(playerPos)
        val playerFwd = Math3D.flatForwardVector(playerYaw)
        val toJinn = (pos - playerPos).normalized()
        val playerLookingAtJinn = playerFwd.dot(toJinn) > 0.72f

        // Detect if Jinn sees player enter hiding while very close
        if (playerIsHiding && state == JinnAiState.CHASING && dist < 3.2f) {
            sawPlayerHide = true
        }

        when (state) {
            JinnAiState.DORMANT -> Unit

            JinnAiState.PATROL -> {
                isVisible = dist < 13f
                opacity = 0.75f
                val target = patrolWaypoints[waypointIdx]
                moveToward(target, 1.55f, dt)
                if (pos.horizontalDistanceTo(target) < 0.8f || stateTimer <= 0f) {
                    waypointIdx = (waypointIdx + 1) % patrolWaypoints.size
                    stateTimer = 8f
                }
                // React to player noise or outside cemetery risk
                val detectRange = (if (flashlightOn) 8.5f else 4.5f) *
                    (if (playerIsCrouching) 0.65f else 1.0f) *
                    (if (playerIsOutside) 1.35f else 1.0f)
                if (!playerIsHiding && dist < detectRange) {
                    state = if (chapter.number >= 3 && rng.nextFloat() < 0.55f) JinnAiState.CHASING else JinnAiState.STALKING
                    stateTimer = if (state == JinnAiState.CHASING) 11f else 6f
                    isVisible = true
                    result = result.copy(playGrowlAtPos = pos, flickerFlashlight = true)
                } else if (playerNoiseLevel > 0.65f && dist < 14f) {
                    investigateTarget = playerPos
                    state = JinnAiState.INVESTIGATING_NOISE
                    stateTimer = 6f
                } else if (nextEventCooldown <= 0f && !playerIsHiding) {
                    // Varied unpredictable scare! Never repeats the same type back-to-back
                    val candidates = mutableListOf(
                        JinnScareType.CORRIDOR_STALK,
                        JinnScareType.FRONT_AMBUSH,
                        JinnScareType.WINDOW_PEEK
                    )
                    if (playerIsOutside) candidates += JinnScareType.CEMETERY_WATCHER
                    candidates.remove(lastScareKind)
                    val picked = candidates.random(rng)
                    triggerScriptedScare(picked, playerPos, playerYaw)
                    nextEventCooldown = rng.nextFloat() * 16f + 16f
                    result = result.copy(
                        triggeredScareNow = true,
                        scareType = picked,
                        triggeredSilenceBeforeScare = true,
                        playShriekAtPos = pos,
                        flickerFlashlight = true
                    )
                }
            }

            JinnAiState.INVESTIGATING_NOISE -> {
                isVisible = dist < 14f
                opacity = 0.88f
                val tgt = investigateTarget ?: playerPos
                moveToward(tgt, 2.1f, dt)
                if (!playerIsHiding && dist < (if (flashlightOn) 7.5f else 4.2f)) {
                    state = JinnAiState.CHASING
                    stateTimer = 11f
                    result = result.copy(playShriekAtPos = pos, flickerFlashlight = true)
                } else if (stateTimer <= 0f || pos.horizontalDistanceTo(tgt) < 0.9f) {
                    state = JinnAiState.PATROL
                    stateTimer = 8f
                }
            }

            JinnAiState.STALKING -> {
                isVisible = true
                opacity = 0.82f
                faceToward(playerPos)
                // Slowly creeps closer when player isn't shining flashlight directly at it
                val speed = if (playerLookingAtJinn && flashlightOn) 0.45f else 1.9f
                moveToward(playerPos, speed, dt)
                if (playerIsHiding && !sawPlayerHide) {
                    state = JinnAiState.SEARCHING_HIDING
                    stateTimer = 5.5f
                } else if (dist < 4.5f && chapter.number >= 3) {
                    state = JinnAiState.CHASING
                    stateTimer = 10f
                    result = result.copy(playShriekAtPos = pos, flickerFlashlight = true)
                } else if (stateTimer <= 0f) {
                    isVisible = false
                    state = JinnAiState.PATROL
                    stateTimer = 9f
                }
            }

            JinnAiState.APPEARANCE_SCARE -> {
                isVisible = true
                faceToward(playerPos)
                opacity = (stateTimer / 0.7f).coerceIn(0.15f, 1.0f)
                if (stateTimer <= 0f) {
                    isVisible = false
                    scareType = JinnScareType.NONE
                    state = JinnAiState.PATROL
                    stateTimer = 10f
                }
            }

            JinnAiState.CHASING -> {
                isVisible = true
                opacity = 1.0f
                val chaseSpeed = if (playerIsOutside) 3.45f else 3.05f
                moveToward(playerPos, chaseSpeed, dt)
                if (playerIsHiding && !sawPlayerHide) {
                    state = JinnAiState.SEARCHING_HIDING
                    stateTimer = 6.0f
                    result = result.copy(playGrowlAtPos = pos)
                } else if (dist < 1.35f) {
                    result = result.copy(
                        playerDamaged = 34f,
                        playShriekAtPos = pos,
                        flickerFlashlight = true
                    )
                    // Disappear briefly after hit so player has recovery window
                    isVisible = false
                    state = JinnAiState.PATROL
                    stateTimer = 12f
                    nextEventCooldown = 18f
                } else if (stateTimer <= 0f || dist > 20f) {
                    isVisible = false
                    state = JinnAiState.PATROL
                    stateTimer = 10f
                }
            }

            JinnAiState.SEARCHING_HIDING -> {
                isVisible = true
                opacity = 0.9f
                faceToward(playerPos)
                if (!playerIsHiding) {
                    // Player left hiding spot right in front of Jinn!
                    state = JinnAiState.CHASING
                    stateTimer = 9f
                    result = result.copy(playShriekAtPos = pos)
                } else if (flashlightOn && dist < 5.5f) {
                    // Shining light from inside closet/bed gives away position!
                    result = result.copy(playerDamaged = 28f, playShriekAtPos = pos)
                    state = JinnAiState.PATROL
                    isVisible = false
                    stateTimer = 10f
                } else if (stateTimer <= 0f) {
                    // Jinn fails to find player and drifts away
                    isVisible = false
                    state = JinnAiState.PATROL
                    stateTimer = 12f
                    nextEventCooldown = 16f
                }
            }
        }

        return result
    }

    private fun moveToward(target: Vec3, speed: Float, dt: Float) {
        val dx = target.x - pos.x
        val dz = target.z - pos.z
        val lenSq = dx * dx + dz * dz
        if (lenSq > 0.04f) {
            val len = kotlin.math.sqrt(lenSq)
            val nx = dx / len
            val nz = dz / len
            pos = Vec3(
                pos.x + nx * speed * dt,
                Math3D.lerp(pos.y, target.y, dt * 2.5f),
                pos.z + nz * speed * dt
            )
            yaw = Math.toDegrees(atan2(nx.toDouble(), nz.toDouble())).toFloat()
        }
    }

    private fun faceToward(target: Vec3) {
        val dx = target.x - pos.x
        val dz = target.z - pos.z
        yaw = Math.toDegrees(atan2(dx.toDouble(), dz.toDouble())).toFloat()
    }
}
