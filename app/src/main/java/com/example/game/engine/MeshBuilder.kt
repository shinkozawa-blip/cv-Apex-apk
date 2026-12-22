package com.example.game.engine

import android.opengl.GLES20
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Interleaved vertex layout: [posX, posY, posZ, normX, normY, normZ, u, v, r, g, b, a] = 12 floats (48 bytes).
 */
class GlMesh(private val data: FloatArray, val vertexCount: Int) {
    val buffer: FloatBuffer = ByteBuffer.allocateDirect(data.size * 4)
        .order(ByteOrder.nativeOrder())
        .asFloatBuffer()
        .apply { put(data); position(0) }

    companion object {
        const val STRIDE_FLOATS = 12
        const val STRIDE_BYTES = STRIDE_FLOATS * 4
    }

    fun bindAndDraw(
        posHandle: Int,
        normHandle: Int,
        uvHandle: Int,
        colHandle: Int
    ) {
        buffer.position(0)
        GLES20.glVertexAttribPointer(posHandle, 3, GLES20.GL_FLOAT, false, STRIDE_BYTES, buffer)
        GLES20.glEnableVertexAttribArray(posHandle)

        if (normHandle >= 0) {
            buffer.position(3)
            GLES20.glVertexAttribPointer(normHandle, 3, GLES20.GL_FLOAT, false, STRIDE_BYTES, buffer)
            GLES20.glEnableVertexAttribArray(normHandle)
        }

        if (uvHandle >= 0) {
            buffer.position(6)
            GLES20.glVertexAttribPointer(uvHandle, 2, GLES20.GL_FLOAT, false, STRIDE_BYTES, buffer)
            GLES20.glEnableVertexAttribArray(uvHandle)
        }

        if (colHandle >= 0) {
            buffer.position(8)
            GLES20.glVertexAttribPointer(colHandle, 4, GLES20.GL_FLOAT, false, STRIDE_BYTES, buffer)
            GLES20.glEnableVertexAttribArray(colHandle)
        }

        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, vertexCount)
    }
}

class MeshBuilder {
    private val floats = ArrayList<Float>(1024)

    fun vertex(
        x: Float, y: Float, z: Float,
        nx: Float, ny: Float, nz: Float,
        u: Float, v: Float,
        r: Float, g: Float, b: Float, a: Float = 1f
    ) {
        floats.add(x); floats.add(y); floats.add(z)
        floats.add(nx); floats.add(ny); floats.add(nz)
        floats.add(u); floats.add(v)
        floats.add(r); floats.add(g); floats.add(b); floats.add(a)
    }

    private fun quad(
        x0: Float, y0: Float, z0: Float,
        x1: Float, y1: Float, z1: Float,
        x2: Float, y2: Float, z2: Float,
        x3: Float, y3: Float, z3: Float,
        nx: Float, ny: Float, nz: Float,
        u1: Float, v1: Float,
        r: Float, g: Float, b: Float, a: Float = 1f
    ) {
        vertex(x0, y0, z0, nx, ny, nz, 0f, v1, r, g, b, a)
        vertex(x1, y1, z1, nx, ny, nz, u1, v1, r, g, b, a)
        vertex(x2, y2, z2, nx, ny, nz, u1, 0f, r, g, b, a)

        vertex(x0, y0, z0, nx, ny, nz, 0f, v1, r, g, b, a)
        vertex(x2, y2, z2, nx, ny, nz, u1, 0f, r, g, b, a)
        vertex(x3, y3, z3, nx, ny, nz, 0f, 0f, r, g, b, a)
    }

    fun addBox(
        cx: Float, cy: Float, cz: Float,
        sx: Float, sy: Float, sz: Float,
        r: Float = 1f, g: Float = 1f, b: Float = 1f, a: Float = 1f,
        uvScale: Float = 0.5f,
        bottomFace: Boolean = true
    ) {
        val x0 = cx - sx * 0.5f; val x1 = cx + sx * 0.5f
        val y0 = cy - sy * 0.5f; val y1 = cy + sy * 0.5f
        val z0 = cz - sz * 0.5f; val z1 = cz + sz * 0.5f
        val ux = (sx * uvScale).coerceAtLeast(0.25f)
        val uy = (sy * uvScale).coerceAtLeast(0.25f)
        val uz = (sz * uvScale).coerceAtLeast(0.25f)

        // Front (+Z)
        quad(x0, y0, z1, x1, y0, z1, x1, y1, z1, x0, y1, z1, 0f, 0f, 1f, ux, uy, r, g, b, a)
        // Back (-Z)
        quad(x1, y0, z0, x0, y0, z0, x0, y1, z0, x1, y1, z0, 0f, 0f, -1f, ux, uy, r * 0.94f, g * 0.94f, b * 0.94f, a)
        // Right (+X)
        quad(x1, y0, z1, x1, y0, z0, x1, y1, z0, x1, y1, z1, 1f, 0f, 0f, uz, uy, r * 0.90f, g * 0.90f, b * 0.90f, a)
        // Left (-X)
        quad(x0, y0, z0, x0, y0, z1, x0, y1, z1, x0, y1, z0, -1f, 0f, 0f, uz, uy, r * 0.88f, g * 0.88f, b * 0.88f, a)
        // Top (+Y)
        quad(x0, y1, z1, x1, y1, z1, x1, y1, z0, x0, y1, z0, 0f, 1f, 0f, ux, uz, r * 1.04f, g * 1.04f, b * 1.04f, a)
        // Bottom (-Y)
        if (bottomFace) {
            quad(x0, y0, z0, x1, y0, z0, x1, y0, z1, x0, y0, z1, 0f, -1f, 0f, ux, uz, r * 0.65f, g * 0.65f, b * 0.65f, a)
        }
    }

    fun addAabb(
        minX: Float, minY: Float, minZ: Float,
        maxX: Float, maxY: Float, maxZ: Float,
        r: Float, g: Float, b: Float, uvScale: Float = 0.5f,
        bottomFace: Boolean = false
    ) {
        addBox(
            (minX + maxX) * 0.5f, (minY + maxY) * 0.5f, (minZ + maxZ) * 0.5f,
            maxX - minX, maxY - minY, maxZ - minZ,
            r, g, b, 1f, uvScale, bottomFace
        )
    }

    /** Sculpted vertical cylinder/tapered limb or torso segment */
    fun addCylinderY(
        cx: Float, y0: Float, y1: Float, cz: Float,
        rBottom: Float, rTop: Float,
        segments: Int = 10,
        r: Float = 1f, g: Float = 1f, b: Float = 1f, a: Float = 1f,
        caps: Boolean = true
    ) {
        val step = (2.0 * PI / segments).toFloat()
        for (i in 0 until segments) {
            val a0 = i * step
            val a1 = (i + 1) * step
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)
            val x00 = cx + c0 * rBottom; val z00 = cz + s0 * rBottom
            val x10 = cx + c1 * rBottom; val z10 = cz + s1 * rBottom
            val x11 = cx + c1 * rTop; val z11 = cz + s1 * rTop
            val x01 = cx + c0 * rTop; val z01 = cz + s0 * rTop
            val u0 = i.toFloat() / segments
            val u1 = (i + 1).toFloat() / segments

            vertex(x00, y0, z00, c0, 0f, s0, u0, 1f, r, g, b, a)
            vertex(x10, y0, z10, c1, 0f, s1, u1, 1f, r, g, b, a)
            vertex(x11, y1, z11, c1, 0f, s1, u1, 0f, r, g, b, a)

            vertex(x00, y0, z00, c0, 0f, s0, u0, 1f, r, g, b, a)
            vertex(x11, y1, z11, c1, 0f, s1, u1, 0f, r, g, b, a)
            vertex(x01, y1, z01, c0, 0f, s0, u0, 0f, r, g, b, a)

            if (caps) {
                vertex(cx, y1, cz, 0f, 1f, 0f, 0.5f, 0.5f, r * 1.05f, g * 1.05f, b * 1.05f, a)
                vertex(x01, y1, z01, 0f, 1f, 0f, 0f, 0f, r, g, b, a)
                vertex(x11, y1, z11, 0f, 1f, 0f, 1f, 0f, r, g, b, a)

                vertex(cx, y0, cz, 0f, -1f, 0f, 0.5f, 0.5f, r * 0.7f, g * 0.7f, b * 0.7f, a)
                vertex(x10, y0, z10, 0f, -1f, 0f, 1f, 0f, r * 0.7f, g * 0.7f, b * 0.7f, a)
                vertex(x00, y0, z00, 0f, -1f, 0f, 0f, 0f, r * 0.7f, g * 0.7f, b * 0.7f, a)
            }
        }
    }

    /** Horizontal cylinder along Z axis — ideal for weapon barrels, suppressors, optics, and scopes */
    fun addCylinderZ(
        cx: Float, cy: Float, z0: Float, z1: Float,
        rBack: Float, rFront: Float,
        segments: Int = 10,
        r: Float = 1f, g: Float = 1f, b: Float = 1f, a: Float = 1f,
        caps: Boolean = true
    ) {
        val step = (2.0 * PI / segments).toFloat()
        for (i in 0 until segments) {
            val a0 = i * step
            val a1 = (i + 1) * step
            val c0 = cos(a0); val s0 = sin(a0)
            val c1 = cos(a1); val s1 = sin(a1)
            val x00 = cx + c0 * rBack; val y00 = cy + s0 * rBack
            val x10 = cx + c1 * rBack; val y10 = cy + s1 * rBack
            val x11 = cx + c1 * rFront; val y11 = cy + s1 * rFront
            val x01 = cx + c0 * rFront; val y01 = cy + s0 * rFront
            val u0 = i.toFloat() / segments
            val u1 = (i + 1).toFloat() / segments

            vertex(x00, y00, z0, c0, s0, 0f, u0, 1f, r, g, b, a)
            vertex(x10, y10, z0, c1, s1, 0f, u1, 1f, r, g, b, a)
            vertex(x11, y11, z1, c1, s1, 0f, u1, 0f, r, g, b, a)

            vertex(x00, y00, z0, c0, s0, 0f, u0, 1f, r, g, b, a)
            vertex(x11, y11, z1, c1, s1, 0f, u1, 0f, r, g, b, a)
            vertex(x01, y01, z1, c0, s0, 0f, u0, 0f, r, g, b, a)

            if (caps) {
                vertex(cx, cy, z1, 0f, 0f, 1f, 0.5f, 0.5f, r * 0.4f, g * 0.4f, b * 0.4f, a)
                vertex(x01, y01, z1, 0f, 0f, 1f, 0f, 0f, r * 0.5f, g * 0.5f, b * 0.5f, a)
                vertex(x11, y11, z1, 0f, 0f, 1f, 1f, 0f, r * 0.5f, g * 0.5f, b * 0.5f, a)

                vertex(cx, cy, z0, 0f, 0f, -1f, 0.5f, 0.5f, r * 0.7f, g * 0.7f, b * 0.7f, a)
                vertex(x10, y10, z0, 0f, 0f, -1f, 1f, 0f, r * 0.7f, g * 0.7f, b * 0.7f, a)
                vertex(x00, y00, z0, 0f, 0f, -1f, 0f, 0f, r * 0.7f, g * 0.7f, b * 0.7f, a)
            }
        }
    }

    /** Sculpted UV sphere — used for realistic rounded human head, helmet dome, shoulders, joints, sky dome */
    fun addSphere(
        cx: Float, cy: Float, cz: Float,
        rx: Float, ry: Float, rz: Float,
        stacks: Int = 8, slices: Int = 12,
        r: Float = 1f, g: Float = 1f, b: Float = 1f, a: Float = 1f,
        insideOut: Boolean = false
    ) {
        for (st in 0 until stacks) {
            val phi0 = (-PI * 0.5 + PI * st / stacks).toFloat()
            val phi1 = (-PI * 0.5 + PI * (st + 1) / stacks).toFloat()
            val v0 = 1f - st.toFloat() / stacks
            val v1 = 1f - (st + 1).toFloat() / stacks
            for (sl in 0 until slices) {
                val th0 = (2.0 * PI * sl / slices).toFloat()
                val th1 = (2.0 * PI * (sl + 1) / slices).toFloat()
                val u0 = sl.toFloat() / slices
                val u1 = (sl + 1).toFloat() / slices

                val n00x = cos(phi0) * cos(th0); val n00y = sin(phi0); val n00z = cos(phi0) * sin(th0)
                val n10x = cos(phi0) * cos(th1); val n10y = sin(phi0); val n10z = cos(phi0) * sin(th1)
                val n11x = cos(phi1) * cos(th1); val n11y = sin(phi1); val n11z = cos(phi1) * sin(th1)
                val n01x = cos(phi1) * cos(th0); val n01y = sin(phi1); val n01z = cos(phi1) * sin(th0)

                val p00x = cx + n00x * rx; val p00y = cy + n00y * ry; val p00z = cz + n00z * rz
                val p10x = cx + n10x * rx; val p10y = cy + n10y * ry; val p10z = cz + n10z * rz
                val p11x = cx + n11x * rx; val p11y = cy + n11y * ry; val p11z = cz + n11z * rz
                val p01x = cx + n01x * rx; val p01y = cy + n01y * ry; val p01z = cz + n01z * rz

                if (!insideOut) {
                    vertex(p00x, p00y, p00z, n00x, n00y, n00z, u0, v0, r, g, b, a)
                    vertex(p10x, p10y, p10z, n10x, n10y, n10z, u1, v0, r, g, b, a)
                    vertex(p11x, p11y, p11z, n11x, n11y, n11z, u1, v1, r, g, b, a)

                    vertex(p00x, p00y, p00z, n00x, n00y, n00z, u0, v0, r, g, b, a)
                    vertex(p11x, p11y, p11z, n11x, n11y, n11z, u1, v1, r, g, b, a)
                    vertex(p01x, p01y, p01z, n01x, n01y, n01z, u0, v1, r, g, b, a)
                } else {
                    vertex(p00x, p00y, p00z, -n00x, -n00y, -n00z, u0, v0, r, g, b, a)
                    vertex(p11x, p11y, p11z, -n11x, -n11y, -n11z, u1, v1, r, g, b, a)
                    vertex(p10x, p10y, p10z, -n10x, -n10y, -n10z, u1, v0, r, g, b, a)

                    vertex(p00x, p00y, p00z, -n00x, -n00y, -n00z, u0, v0, r, g, b, a)
                    vertex(p01x, p01y, p01z, -n01x, -n01y, -n01z, u0, v1, r, g, b, a)
                    vertex(p11x, p11y, p11z, -n11x, -n11y, -n11z, u1, v1, r, g, b, a)
                }
            }
        }
    }

    fun build(): GlMesh = GlMesh(floats.toFloatArray(), floats.size / GlMesh.STRIDE_FLOATS)
}
