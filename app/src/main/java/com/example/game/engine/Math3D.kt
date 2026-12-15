package com.example.game.engine

import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

data class Vec3(val x: Float = 0f, val y: Float = 0f, val z: Float = 0f) {
    operator fun plus(o: Vec3) = Vec3(x + o.x, y + o.y, z + o.z)
    operator fun minus(o: Vec3) = Vec3(x - o.x, y - o.y, z - o.z)
    operator fun times(s: Float) = Vec3(x * s, y * s, z * s)
    fun dot(o: Vec3): Float = x * o.x + y * o.y + z * o.z
    fun cross(o: Vec3) = Vec3(
        y * o.z - z * o.y,
        z * o.x - x * o.z,
        x * o.y - y * o.x
    )
    fun length(): Float = sqrt(x * x + y * y + z * z)
    fun lengthSq(): Float = x * x + y * y + z * z
    fun distanceTo(o: Vec3): Float = (this - o).length()
    fun normalized(): Vec3 {
        val len = length()
        return if (len > 1e-5f) Vec3(x / len, y / len, z / len) else Vec3(0f, 0f, -1f)
    }

    fun horizontalDistanceTo(o: Vec3): Float {
        val dx = x - o.x
        val dz = z - o.z
        return sqrt(dx * dx + dz * dz)
    }
}

data class AABB(
    val minX: Float,
    val minY: Float,
    val minZ: Float,
    val maxX: Float,
    val maxY: Float,
    val maxZ: Float
) {
    fun containsXZ(x: Float, z: Float, radius: Float = 0f): Boolean {
        return x + radius > minX && x - radius < maxX && z + radius > minZ && z - radius < maxZ
    }

    fun intersectsCylinder(cx: Float, cz: Float, bottomY: Float, topY: Float, radius: Float): Boolean {
        if (topY <= minY || bottomY >= maxY) return false
        val closestX = max(minX, min(cx, maxX))
        val closestZ = max(minZ, min(cz, maxZ))
        val dx = cx - closestX
        val dz = cz - closestZ
        return (dx * dx + dz * dz) < radius * radius
    }

    /** Ray-AABB slab intersection returning distance t >= 0, or null if missed. */
    fun intersectRay(origin: Vec3, dir: Vec3, maxDist: Float): Float? {
        var tMin = 0f
        var tMax = maxDist

        fun slab(o: Float, d: Float, bMin: Float, bMax: Float): Boolean {
            if (abs(d) < 1e-6f) {
                return o in bMin..bMax
            }
            var t1 = (bMin - o) / d
            var t2 = (bMax - o) / d
            if (t1 > t2) {
                val tmp = t1
                t1 = t2
                t2 = tmp
            }
            tMin = max(tMin, t1)
            tMax = min(tMax, t2)
            return tMin <= tMax
        }

        if (!slab(origin.x, dir.x, minX, maxX)) return null
        if (!slab(origin.y, dir.y, minY, maxY)) return null
        if (!slab(origin.z, dir.z, minZ, maxZ)) return null
        return tMin
    }
}

object Math3D {
    fun forwardVector(yawDeg: Float, pitchDeg: Float): Vec3 {
        val yawRad = Math.toRadians(yawDeg.toDouble()).toFloat()
        val pitchRad = Math.toRadians(pitchDeg.toDouble()).toFloat()
        val cosP = cos(pitchRad)
        return Vec3(
            x = sin(yawRad) * cosP,
            y = sin(pitchRad),
            z = -cos(yawRad) * cosP
        ).normalized()
    }

    fun rightVector(yawDeg: Float): Vec3 {
        val yawRad = Math.toRadians(yawDeg.toDouble()).toFloat()
        return Vec3(cos(yawRad), 0f, sin(yawRad)).normalized()
    }

    fun flatForwardVector(yawDeg: Float): Vec3 {
        val yawRad = Math.toRadians(yawDeg.toDouble()).toFloat()
        return Vec3(sin(yawRad), 0f, -cos(yawRad)).normalized()
    }

    fun lerp(a: Float, b: Float, t: Float): Float = a + (b - a) * t.coerceIn(0f, 1f)

    fun clamp(v: Float, minVal: Float, maxVal: Float): Float = max(minVal, min(maxVal, v))
}
