package com.example.game.engine

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

data class Vec3(var x: Float = 0f, var y: Float = 0f, var z: Float = 0f) {
    fun copyFrom(o: Vec3) {
        x = o.x; y = o.y; z = o.z
    }

    fun distTo(o: Vec3): Float {
        val dx = x - o.x
        val dy = y - o.y
        val dz = z - o.z
        return sqrt(dx * dx + dy * dy + dz * dz)
    }

    fun distXZ(ox: Float, oz: Float): Float {
        val dx = x - ox
        val dz = z - oz
        return sqrt(dx * dx + dz * dz)
    }
}

enum class TexId(val key: Int) {
    FLOOR_DESERT(0),
    FLOOR_URBAN(1),
    CONCRETE_WALL(2),
    CONTAINER_OCHRE(3),
    CONTAINER_BLUE(4),
    CONTAINER_RUST(5),
    WOOD_CRATE(6),
    SANDBAG(7),
    HAZARD(8),
    GUNMETAL(9),
    FABRIC(10),
    WHITE(11),
    SKY_DESERT(12),
    SKY_URBAN(13)
}

data class ArenaBox(
    val minX: Float,
    val minY: Float,
    val minZ: Float,
    val maxX: Float,
    val maxY: Float,
    val maxZ: Float,
    val tex: TexId,
    val tintR: Float = 1f,
    val tintG: Float = 1f,
    val tintB: Float = 1f,
    val uvScale: Float = 0.5f,
    val collidable: Boolean = true
) {
    val centerX: Float get() = (minX + maxX) * 0.5f
    val centerY: Float get() = (minY + maxY) * 0.5f
    val centerZ: Float get() = (minZ + maxZ) * 0.5f
}

object RayMath {
    /**
     * Slab intersection test returning distance t >= 0 along normalized ray (ox,oy,oz) + t*(dx,dy,dz),
     * or Float.MAX_VALUE on miss.
     */
    fun intersectAabb(
        ox: Float, oy: Float, oz: Float,
        dx: Float, dy: Float, dz: Float,
        minX: Float, minY: Float, minZ: Float,
        maxX: Float, maxY: Float, maxZ: Float,
        maxDist: Float = 200f
    ): Float {
        var tmin = 0f
        var tmax = maxDist

        if (abs(dx) < 1e-6f) {
            if (ox < minX || ox > maxX) return Float.MAX_VALUE
        } else {
            val inv = 1f / dx
            var t1 = (minX - ox) * inv
            var t2 = (maxX - ox) * inv
            if (t1 > t2) { val tmp = t1; t1 = t2; t2 = tmp }
            tmin = max(tmin, t1)
            tmax = min(tmax, t2)
            if (tmin > tmax) return Float.MAX_VALUE
        }

        if (abs(dy) < 1e-6f) {
            if (oy < minY || oy > maxY) return Float.MAX_VALUE
        } else {
            val inv = 1f / dy
            var t1 = (minY - oy) * inv
            var t2 = (maxY - oy) * inv
            if (t1 > t2) { val tmp = t1; t1 = t2; t2 = tmp }
            tmin = max(tmin, t1)
            tmax = min(tmax, t2)
            if (tmin > tmax) return Float.MAX_VALUE
        }

        if (abs(dz) < 1e-6f) {
            if (oz < minZ || oz > maxZ) return Float.MAX_VALUE
        } else {
            val inv = 1f / dz
            var t1 = (minZ - oz) * inv
            var t2 = (maxZ - oz) * inv
            if (t1 > t2) { val tmp = t1; t1 = t2; t2 = tmp }
            tmin = max(tmin, t1)
            tmax = min(tmax, t2)
            if (tmin > tmax) return Float.MAX_VALUE
        }

        return if (tmin >= 0f && tmin <= maxDist) tmin else Float.MAX_VALUE
    }

    /** Ray against vertical cylinder (centered at cx, cz from y0 to y1 with radius r) */
    fun intersectCylinderY(
        ox: Float, oy: Float, oz: Float,
        dx: Float, dy: Float, dz: Float,
        cx: Float, y0: Float, y1: Float, cz: Float,
        r: Float,
        maxDist: Float
    ): Float {
        val ocX = ox - cx
        val ocZ = oz - cz
        val a = dx * dx + dz * dz
        val b = 2f * (ocX * dx + ocZ * dz)
        val c = ocX * ocX + ocZ * ocZ - r * r
        if (a < 1e-6f) return Float.MAX_VALUE
        val disc = b * b - 4f * a * c
        if (disc < 0f) return Float.MAX_VALUE
        val sqrtD = sqrt(disc)
        val t1 = (-b - sqrtD) / (2f * a)
        val t2 = (-b + sqrtD) / (2f * a)
        val t = when {
            t1 in 0f..maxDist -> t1
            t2 in 0f..maxDist -> t2
            else -> return Float.MAX_VALUE
        }
        val hy = oy + dy * t
        return if (hy in y0..y1) t else Float.MAX_VALUE
    }

    /** Ray against sphere centered at (cx,cy,cz) with radius r (great for precise headshots) */
    fun intersectSphere(
        ox: Float, oy: Float, oz: Float,
        dx: Float, dy: Float, dz: Float,
        cx: Float, cy: Float, cz: Float,
        r: Float,
        maxDist: Float
    ): Float {
        val ocX = ox - cx
        val ocY = oy - cy
        val ocZ = oz - cz
        val b = 2f * (ocX * dx + ocY * dy + ocZ * dz)
        val c = ocX * ocX + ocY * ocY + ocZ * ocZ - r * r
        val disc = b * b - 4f * c
        if (disc < 0f) return Float.MAX_VALUE
        val t = (-b - sqrt(disc)) * 0.5f
        return if (t in 0f..maxDist) t else Float.MAX_VALUE
    }

    fun normalizeAngleDiff(target: Float, current: Float): Float {
        var diff = target - current
        while (diff > Math.PI.toFloat()) diff -= (Math.PI * 2.0).toFloat()
        while (diff < -Math.PI.toFloat()) diff += (Math.PI * 2.0).toFloat()
        return diff
    }
}
