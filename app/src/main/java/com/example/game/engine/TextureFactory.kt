package com.example.game.engine

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.opengl.GLES20
import android.opengl.GLUtils
import kotlin.random.Random

/**
 * Generates crisp procedural military textures directly into OpenGL ES 2D texture objects.
 */
class TextureFactory {

    private val texIds = IntArray(TexId.entries.size)

    fun loadAll() {
        GLES20.glGenTextures(texIds.size, texIds, 0)
        TexId.entries.forEach { id ->
            val bmp = generateBitmap(id)
            GLES20.glBindTexture(GLES20.GL_TEXTURE_2D, texIds[id.key])
            val isSky = id == TexId.SKY_DESERT || id == TexId.SKY_URBAN
            GLES20.glTexParameteri(
                GLES20.GL_TEXTURE_2D,
                GLES20.GL_TEXTURE_MIN_FILTER,
                if (isSky) GLES20.GL_LINEAR else GLES20.GL_LINEAR_MIPMAP_LINEAR
            )
            GLES20.glTexParameteri(GLES20.GL_TEXTURE_2D, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR)
            GLES20.glTexParameteri(
                GLES20.GL_TEXTURE_2D,
                GLES20.GL_TEXTURE_WRAP_S,
                if (isSky) GLES20.GL_CLAMP_TO_EDGE else GLES20.GL_REPEAT
            )
            GLES20.glTexParameteri(
                GLES20.GL_TEXTURE_2D,
                GLES20.GL_TEXTURE_WRAP_T,
                if (isSky) GLES20.GL_CLAMP_TO_EDGE else GLES20.GL_REPEAT
            )
            GLUtils.texImage2D(GLES20.GL_TEXTURE_2D, 0, bmp, 0)
            if (!isSky) {
                GLES20.glGenerateMipmap(GLES20.GL_TEXTURE_2D)
            }
            bmp.recycle()
        }
    }

    fun get(id: TexId): Int = texIds[id.key]

    fun release() {
        GLES20.glDeleteTextures(texIds.size, texIds, 0)
    }

    private fun generateBitmap(id: TexId): Bitmap = when (id) {
        TexId.FLOOR_DESERT -> makeDesertFloor()
        TexId.FLOOR_URBAN -> makeUrbanFloor()
        TexId.CONCRETE_WALL -> makeConcreteWall()
        TexId.CONTAINER_OCHRE -> makeContainer(0xFF9F6B35.toInt(), 0xFF6B421E.toInt(), 0xFFB8844A.toInt())
        TexId.CONTAINER_BLUE -> makeContainer(0xFF2D4B6A.toInt(), 0xFF1D3248.toInt(), 0xFF476A8F.toInt())
        TexId.CONTAINER_RUST -> makeContainer(0xFF7B3429.toInt(), 0xFF4F1F18.toInt(), 0xFF9A4B3E.toInt())
        TexId.WOOD_CRATE -> makeWoodCrate()
        TexId.SANDBAG -> makeSandbag()
        TexId.HAZARD -> makeHazard()
        TexId.GUNMETAL -> makeGunmetal()
        TexId.FABRIC -> makeFabric()
        TexId.WHITE -> makeWhite()
        TexId.SKY_DESERT -> makeSky(0xFF23426B.toInt(), 0xFF7C6B6A.toInt(), 0xFFEAA15A.toInt(), 0xFFF7D59C.toInt())
        TexId.SKY_URBAN -> makeSky(0xFF101826.toInt(), 0xFF243247.toInt(), 0xFF46556B.toInt(), 0xFF6B7785.toInt())
    }

    private fun makeDesertFloor(): Bitmap {
        val sz = 256
        val bmp = Bitmap.createBitmap(sz, sz, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(162, 134, 98))
        val p = Paint()
        val rng = Random(11)
        // Dust blotches & pebbles
        for (i in 0 until 260) {
            val delta = rng.nextInt(-22, 24)
            p.color = Color.argb(95, (160 + delta).coerceIn(0, 255), (132 + delta).coerceIn(0, 255), (96 + delta).coerceIn(0, 255))
            c.drawCircle(rng.nextFloat() * sz, rng.nextFloat() * sz, rng.nextFloat() * 14f + 2f, p)
        }
        // Subtle slab joints
        p.color = Color.argb(70, 92, 74, 52)
        p.strokeWidth = 2f
        c.drawLine(0f, sz * 0.5f, sz.toFloat(), sz * 0.5f, p)
        c.drawLine(sz * 0.5f, 0f, sz * 0.5f, sz.toFloat(), p)
        // Fine grit
        for (i in 0 until 900) {
            val g = rng.nextInt(-30, 30)
            p.color = Color.argb(120, (148 + g).coerceIn(0, 255), (122 + g).coerceIn(0, 255), (88 + g).coerceIn(0, 255))
            c.drawRect(rng.nextFloat() * sz, rng.nextFloat() * sz, rng.nextFloat() * sz + 2f, rng.nextFloat() * sz + 2f, p)
        }
        return bmp
    }

    private fun makeUrbanFloor(): Bitmap {
        val sz = 256
        val bmp = Bitmap.createBitmap(sz, sz, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(68, 74, 84))
        val p = Paint()
        val rng = Random(23)
        for (i in 0 until 240) {
            val d = rng.nextInt(-18, 22)
            p.color = Color.argb(85, (68 + d).coerceIn(0, 255), (74 + d).coerceIn(0, 255), (84 + d).coerceIn(0, 255))
            c.drawCircle(rng.nextFloat() * sz, rng.nextFloat() * sz, rng.nextFloat() * 16f + 3f, p)
        }
        // Subtle rain damp sheen patches
        p.color = Color.argb(38, 120, 145, 175)
        for (i in 0 until 12) {
            c.drawOval(
                rng.nextFloat() * sz - 24f,
                rng.nextFloat() * sz - 18f,
                rng.nextFloat() * sz + 24f,
                rng.nextFloat() * sz + 18f,
                p
            )
        }
        // Tactical concrete grid seams
        p.color = Color.argb(110, 38, 42, 48)
        p.strokeWidth = 3f
        c.drawLine(0f, sz * 0.5f, sz.toFloat(), sz * 0.5f, p)
        c.drawLine(sz * 0.5f, 0f, sz * 0.5f, sz.toFloat(), p)
        p.color = Color.argb(70, 210, 168, 52)
        p.strokeWidth = 4f
        c.drawLine(8f, 18f, 44f, 18f, p)
        return bmp
    }

    private fun makeConcreteWall(): Bitmap {
        val sz = 256
        val bmp = Bitmap.createBitmap(sz, sz, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(138, 134, 124))
        val p = Paint()
        val rng = Random(37)
        for (i in 0 until 200) {
            val d = rng.nextInt(-26, 26)
            p.color = Color.argb(70, (136 + d).coerceIn(0, 255), (132 + d).coerceIn(0, 255), (122 + d).coerceIn(0, 255))
            c.drawRect(rng.nextFloat() * sz, rng.nextFloat() * sz, rng.nextFloat() * sz + 22f, rng.nextFloat() * sz + 12f, p)
        }
        // Panel lines & form-tie holes
        p.color = Color.argb(130, 72, 68, 62)
        p.strokeWidth = 3f
        for (y in listOf(0f, 85f, 170f, 254f)) c.drawLine(0f, y, sz.toFloat(), y, p)
        for (x in listOf(0f, 128f, 254f)) c.drawLine(x, 0f, x, sz.toFloat(), p)
        p.color = Color.argb(140, 58, 55, 50)
        for (x in listOf(22f, 106f, 150f, 234f)) {
            for (y in listOf(22f, 64f, 108f, 150f, 192f, 234f)) {
                c.drawCircle(x, y, 2.5f, p)
            }
        }
        // Lower grime band
        p.shader = LinearGradient(0f, sz * 0.65f, 0f, sz.toFloat(), Color.TRANSPARENT, Color.argb(95, 52, 46, 38), Shader.TileMode.CLAMP)
        c.drawRect(0f, sz * 0.65f, sz.toFloat(), sz.toFloat(), p)
        return bmp
    }

    private fun makeContainer(base: Int, dark: Int, hi: Int): Bitmap {
        val sz = 256
        val bmp = Bitmap.createBitmap(sz, sz, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(base)
        val p = Paint()
        // Vertical corrugated ribs
        val ribW = 16
        for (x in 0 until sz step ribW) {
            p.color = dark
            c.drawRect(x.toFloat(), 0f, (x + 5).toFloat(), sz.toFloat(), p)
            p.color = hi
            c.drawRect((x + 6).toFloat(), 0f, (x + 10).toFloat(), sz.toFloat(), p)
        }
        // Top & bottom structural frame beams
        p.color = dark
        c.drawRect(0f, 0f, sz.toFloat(), 18f, p)
        c.drawRect(0f, (sz - 20).toFloat(), sz.toFloat(), sz.toFloat(), p)
        p.color = Color.argb(80, 0, 0, 0)
        c.drawRect(0f, 18f, sz.toFloat(), 24f, p)
        // Weathered rust speckles
        val rng = Random(base)
        for (i in 0 until 95) {
            p.color = Color.argb(rng.nextInt(30, 85), 62, 34, 22)
            c.drawCircle(rng.nextFloat() * sz, rng.nextFloat() * sz, rng.nextFloat() * 8f + 2f, p)
        }
        // Subtle stencil stripe
        p.color = Color.argb(90, 235, 230, 215)
        c.drawRect(22f, 52f, 84f, 64f, p)
        c.drawRect(22f, 70f, 64f, 76f, p)
        return bmp
    }

    private fun makeWoodCrate(): Bitmap {
        val sz = 256
        val bmp = Bitmap.createBitmap(sz, sz, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(138, 102, 62))
        val p = Paint()
        val rng = Random(51)
        for (y in 0 until sz step 32) {
            val d = rng.nextInt(-14, 14)
            p.color = Color.rgb((138 + d).coerceIn(0, 255), (102 + d).coerceIn(0, 255), (62 + d).coerceIn(0, 255))
            c.drawRect(0f, y.toFloat(), sz.toFloat(), (y + 30).toFloat(), p)
            p.color = Color.rgb(74, 52, 30)
            c.drawRect(0f, (y + 30).toFloat(), sz.toFloat(), (y + 32).toFloat(), p)
        }
        // Diagonal brace & steel frame
        p.style = Paint.Style.STROKE
        p.strokeWidth = 18f
        p.color = Color.rgb(112, 82, 48)
        c.drawRect(9f, 9f, (sz - 9).toFloat(), (sz - 9).toFloat(), p)
        p.strokeWidth = 12f
        c.drawLine(18f, 18f, (sz - 18).toFloat(), (sz - 18).toFloat(), p)
        // Corner metal brackets
        p.style = Paint.Style.FILL
        p.color = Color.rgb(58, 62, 68)
        for (bx in listOf(0f, sz - 24f)) for (by in listOf(0f, sz - 24f)) {
            c.drawRect(bx, by, bx + 24f, by + 24f, p)
        }
        return bmp
    }

    private fun makeSandbag(): Bitmap {
        val sz = 128
        val bmp = Bitmap.createBitmap(sz, sz, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(150, 128, 92))
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        for (row in 0 until 4) {
            val y = row * 32f
            val offset = if (row % 2 == 0) 0f else 32f
            for (col in -1..2) {
                val x = col * 64f + offset
                p.color = Color.rgb(122, 102, 72)
                c.drawRoundRect(x + 2f, y + 2f, x + 62f, y + 30f, 12f, 12f, p)
                p.color = Color.rgb(168, 146, 108)
                c.drawRoundRect(x + 5f, y + 4f, x + 59f, y + 22f, 10f, 10f, p)
            }
        }
        return bmp
    }

    private fun makeHazard(): Bitmap {
        val sz = 128
        val bmp = Bitmap.createBitmap(sz, sz, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(225, 170, 32))
        val p = Paint()
        p.color = Color.rgb(26, 28, 32)
        p.strokeWidth = 22f
        for (i in -sz until sz * 2 step 44) {
            c.drawLine(i.toFloat(), 0f, (i + sz).toFloat(), sz.toFloat(), p)
        }
        return bmp
    }

    private fun makeGunmetal(): Bitmap {
        val sz = 128
        val bmp = Bitmap.createBitmap(sz, sz, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(52, 56, 64))
        val p = Paint()
        val rng = Random(91)
        for (y in 0 until sz step 2) {
            val d = rng.nextInt(-8, 10)
            p.color = Color.rgb((52 + d).coerceIn(0, 255), (56 + d).coerceIn(0, 255), (64 + d).coerceIn(0, 255))
            c.drawLine(0f, y.toFloat(), sz.toFloat(), y.toFloat(), p)
        }
        return bmp
    }

    private fun makeFabric(): Bitmap {
        val sz = 128
        val bmp = Bitmap.createBitmap(sz, sz, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.rgb(205, 205, 205))
        val p = Paint()
        val rng = Random(133)
        // Subtle digital tactical camo pattern (multiplied with operator color)
        for (i in 0 until 90) {
            val v = rng.nextInt(155, 245)
            p.color = Color.argb(110, v, v, v)
            val w = rng.nextInt(8, 26).toFloat()
            val h = rng.nextInt(6, 18).toFloat()
            val x = rng.nextFloat() * sz
            val y = rng.nextFloat() * sz
            c.drawRect(x, y, x + w, y + h, p)
        }
        return bmp
    }

    private fun makeWhite(): Bitmap {
        val bmp = Bitmap.createBitmap(4, 4, Bitmap.Config.ARGB_8888)
        bmp.eraseColor(Color.WHITE)
        return bmp
    }

    private fun makeSky(top: Int, mid: Int, horizon: Int, glow: Int): Bitmap {
        val w = 256
        val h = 256
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        val p = Paint()
        p.shader = LinearGradient(
            0f, 0f, 0f, h.toFloat(),
            intArrayOf(top, mid, horizon, glow, mid),
            floatArrayOf(0f, 0.34f, 0.52f, 0.60f, 1.0f),
            Shader.TileMode.CLAMP
        )
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
        // Soft atmospheric clouds
        p.shader = null
        val rng = Random(top)
        for (i in 0 until 32) {
            p.color = Color.argb(rng.nextInt(18, 42), 255, 240, 220)
            val cx = rng.nextFloat() * w
            val cy = rng.nextFloat() * h * 0.45f + 20f
            c.drawOval(cx - 42f, cy - 10f, cx + 42f, cy + 10f, p)
        }
        return bmp
    }
}
