package com.example.game.engine

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.opengl.GLES30
import android.opengl.GLUtils
import kotlin.math.sin
import kotlin.random.Random

enum class TextureId {
    PLASTER_CRACKED,
    WOOD_AGED,
    DOOR_ORNATE,
    FLOOR_ZELLIGE,
    FLOOR_WOOD_CREAKY,
    STONE_BASEMENT,
    TILE_BATHROOM,
    MIRROR_GLASS,
    DIRT_CEMETERY,
    GRAVESTONE,
    BARK_DRY,
    IRON_RUSTY,
    PORTRAIT_FAMILY,
    CLOCK_STOPPED,
    CURTAIN_FABRIC,
    JINN_SHROUD,
    FOG_CLOUD,
    RAIN_STREAK,
    SKY_NIGHT,
    CAR_METAL,
    COBWEB,
    DUST_MOTE,
    RUG_ALGERIAN,
    ROOF_TERRACOTTA
}

class TextureAtlas {
    private val textures = mutableMapOf<TextureId, Int>()

    fun initAll() {
        textures[TextureId.PLASTER_CRACKED] = createTexture(512) { c, s -> drawCrackedPlaster(c, s) }
        textures[TextureId.WOOD_AGED] = createTexture(256) { c, s -> drawWood(c, s, 0xFF3E2A1E.toInt(), 0xFF261810.toInt()) }
        textures[TextureId.DOOR_ORNATE] = createTexture(512) { c, s -> drawOrnateDoor(c, s) }
        textures[TextureId.FLOOR_ZELLIGE] = createTexture(512) { c, s -> drawZelligeFloor(c, s) }
        textures[TextureId.FLOOR_WOOD_CREAKY] = createTexture(256) { c, s -> drawWoodPlanks(c, s) }
        textures[TextureId.STONE_BASEMENT] = createTexture(512) { c, s -> drawStoneBrick(c, s) }
        textures[TextureId.TILE_BATHROOM] = createTexture(256) { c, s -> drawBathroomTiles(c, s) }
        textures[TextureId.MIRROR_GLASS] = createTexture(256) { c, s -> drawMirror(c, s) }
        textures[TextureId.DIRT_CEMETERY] = createTexture(256) { c, s -> drawDirt(c, s) }
        textures[TextureId.GRAVESTONE] = createTexture(512) { c, s -> drawGravestone(c, s) }
        textures[TextureId.BARK_DRY] = createTexture(128) { c, s -> drawWood(c, s, 0xFF2C241E.toInt(), 0xFF17120F.toInt()) }
        textures[TextureId.IRON_RUSTY] = createTexture(128) { c, s -> drawRustyIron(c, s) }
        textures[TextureId.PORTRAIT_FAMILY] = createTexture(512) { c, s -> drawOldPortrait(c, s) }
        textures[TextureId.CLOCK_STOPPED] = createTexture(256) { c, s -> drawStoppedClock(c, s) }
        textures[TextureId.CURTAIN_FABRIC] = createTexture(128) { c, s -> drawCurtain(c, s) }
        textures[TextureId.JINN_SHROUD] = createTexture(128) { c, s -> drawJinnTexture(c, s) }
        textures[TextureId.FOG_CLOUD] = createTexture(128) { c, s -> drawSoftCloud(c, s) }
        textures[TextureId.RAIN_STREAK] = createTexture(64) { c, s -> drawRainStreak(c, s) }
        textures[TextureId.SKY_NIGHT] = createTexture(256) { c, s -> drawNightSky(c, s) }
        textures[TextureId.CAR_METAL] = createTexture(128) { c, s -> drawRustyCar(c, s) }
        textures[TextureId.COBWEB] = createTexture(128) { c, s -> drawCobweb(c, s) }
        textures[TextureId.DUST_MOTE] = createTexture(32) { c, s -> drawDustMote(c, s) }
        textures[TextureId.RUG_ALGERIAN] = createTexture(256) { c, s -> drawAlgerianRug(c, s) }
        textures[TextureId.ROOF_TERRACOTTA] = createTexture(256) { c, s -> drawTerracottaRoof(c, s) }
    }

    fun get(id: TextureId): Int = textures[id] ?: 0

    fun release() {
        val ids = textures.values.toIntArray()
        if (ids.isNotEmpty()) {
            GLES30.glDeleteTextures(ids.size, ids, 0)
        }
        textures.clear()
    }

    private fun createTexture(size: Int, drawer: (Canvas, Int) -> Unit): Int {
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawer(canvas, size)
        val texIds = IntArray(1)
        GLES30.glGenTextures(1, texIds, 0)
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, texIds[0])
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR_MIPMAP_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MAG_FILTER, GLES30.GL_LINEAR)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_REPEAT)
        GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_REPEAT)
        GLUtils.texImage2D(GLES30.GL_TEXTURE_2D, 0, bmp, 0)
        GLES30.glGenerateMipmap(GLES30.GL_TEXTURE_2D)
        bmp.recycle()
        return texIds[0]
    }

    private fun drawCrackedPlaster(canvas: Canvas, s: Int) {
        val rng = Random(42)
        canvas.drawColor(Color.rgb(118, 110, 98))
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        // Exposed brick patches where plaster peeled off
        p.color = Color.rgb(78, 44, 34)
        for (i in 0..3) {
            val bx = rng.nextFloat() * (s - 90f) + 20f
            val by = rng.nextFloat() * (s - 90f) + 20f
            canvas.drawCircle(bx, by, 34f, p)
            canvas.drawCircle(bx + 24f, by + 12f, 22f, p)
        }
        // Damp stains & mold spots
        for (i in 0..75) {
            val gray = rng.nextInt(54, 128)
            p.color = Color.argb(65, gray, gray - 6, gray - 14)
            canvas.drawCircle(rng.nextFloat() * s, rng.nextFloat() * s, rng.nextFloat() * 44f + 10f, p)
        }
        // Deep plaster cracks
        p.color = Color.argb(205, 22, 18, 16)
        p.strokeWidth = 2.6f
        p.style = Paint.Style.STROKE
        for (i in 0..22) {
            var x = rng.nextFloat() * s
            var y = rng.nextFloat() * s
            for (seg in 0..6) {
                val nx = x + rng.nextFloat() * 52f - 26f
                val ny = y + rng.nextFloat() * 52f - 20f
                canvas.drawLine(x, y, nx, ny, p)
                x = nx
                y = ny
            }
        }
    }

    private fun drawWood(canvas: Canvas, s: Int, baseColor: Int, darkColor: Int) {
        val rng = Random(101)
        canvas.drawColor(baseColor)
        val p = Paint()
        p.color = darkColor
        for (y in 0 until s step 3) {
            p.alpha = rng.nextInt(40, 140)
            p.strokeWidth = rng.nextFloat() * 2f + 1f
            canvas.drawLine(0f, y.toFloat(), s.toFloat(), y + rng.nextFloat() * 4f - 2f, p)
        }
    }

    private fun drawOrnateDoor(canvas: Canvas, s: Int) {
        drawWood(canvas, s, 0xFF472C1E.toInt(), 0xFF23130B.toInt())
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.style = Paint.Style.STROKE
        p.strokeWidth = 6f
        p.color = 0xFF21120A.toInt()
        canvas.drawRect(18f, 18f, s - 18f, s - 18f, p)
        // Algerian arched panel motif
        canvas.drawArc(44f, 34f, s - 44f, 130f, 180f, 180f, false, p)
        canvas.drawRect(44f, 82f, s - 44f, s - 40f, p)
        p.style = Paint.Style.FILL
        p.color = 0xFF9C7A3C.toInt() // brass handle
        canvas.drawCircle(s - 34f, s * 0.54f, 9f, p)
    }

    private fun drawZelligeFloor(canvas: Canvas, s: Int) {
        canvas.drawColor(Color.rgb(74, 70, 64))
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val tile = s / 4f
        for (gx in 0 until 4) {
            for (gy in 0 until 4) {
                val x = gx * tile
                val y = gy * tile
                p.color = if ((gx + gy) % 2 == 0) Color.rgb(66, 78, 82) else Color.rgb(108, 98, 84)
                canvas.drawRect(x + 2, y + 2, x + tile - 2, y + tile - 2, p)
                p.color = Color.argb(90, 20, 18, 16)
                p.style = Paint.Style.STROKE
                p.strokeWidth = 2f
                canvas.drawRect(x + 8, y + 8, x + tile - 8, y + tile - 8, p)
                p.style = Paint.Style.FILL
            }
        }
    }

    private fun drawWoodPlanks(canvas: Canvas, s: Int) {
        drawWood(canvas, s, 0xFF4B3322.toInt(), 0xFF24150C.toInt())
        val p = Paint()
        p.color = 0xFF140B06.toInt()
        p.strokeWidth = 3f
        val plankH = s / 5f
        for (i in 1..4) {
            canvas.drawLine(0f, i * plankH, s.toFloat(), i * plankH, p)
        }
    }

    private fun drawStoneBrick(canvas: Canvas, s: Int) {
        val rng = Random(77)
        canvas.drawColor(Color.rgb(42, 44, 48))
        val p = Paint()
        val rowH = s / 6f
        val colW = s / 3f
        for (r in 0 until 6) {
            val offset = if (r % 2 == 0) 0f else colW * 0.5f
            for (c in -1..3) {
                val v = rng.nextInt(46, 76)
                p.color = Color.rgb(v, v + 2, v + 5)
                canvas.drawRect(c * colW + offset + 3, r * rowH + 3, (c + 1) * colW + offset - 3, (r + 1) * rowH - 3, p)
            }
        }
    }

    private fun drawBathroomTiles(canvas: Canvas, s: Int) {
        canvas.drawColor(Color.rgb(75, 86, 84))
        val rng = Random(12)
        val p = Paint()
        val cell = s / 8f
        for (x in 0 until 8) {
            for (y in 0 until 8) {
                val shade = rng.nextInt(96, 128)
                p.color = Color.rgb(shade - 10, shade + 2, shade)
                canvas.drawRect(x * cell + 1.5f, y * cell + 1.5f, (x + 1) * cell - 1.5f, (y + 1) * cell - 1.5f, p)
            }
        }
    }

    private fun drawMirror(canvas: Canvas, s: Int) {
        canvas.drawColor(Color.rgb(26, 34, 42))
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = Color.argb(60, 140, 165, 185)
        p.strokeWidth = 10f
        canvas.drawLine(20f, 30f, s - 40f, s - 60f, p)
        p.strokeWidth = 4f
        canvas.drawLine(50f, 20f, s - 20f, s - 90f, p)
        p.style = Paint.Style.STROKE
        p.color = Color.rgb(68, 48, 32)
        p.strokeWidth = 14f
        canvas.drawRect(0f, 0f, s.toFloat(), s.toFloat(), p)
    }

    private fun drawDirt(canvas: Canvas, s: Int) {
        val rng = Random(303)
        canvas.drawColor(Color.rgb(44, 36, 28))
        val p = Paint()
        for (i in 0..350) {
            val c = rng.nextInt(28, 68)
            p.color = Color.rgb(c + 6, c, c - 6)
            canvas.drawCircle(rng.nextFloat() * s, rng.nextFloat() * s, rng.nextFloat() * 5f + 1f, p)
        }
    }

    private fun drawGravestone(canvas: Canvas, s: Int) {
        val rng = Random(909)
        canvas.drawColor(Color.rgb(92, 94, 90))
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        for (i in 0..80) {
            val g = rng.nextInt(55, 115)
            p.color = Color.argb(80, g, g, g)
            canvas.drawCircle(rng.nextFloat() * s, rng.nextFloat() * s, rng.nextFloat() * 16f + 4f, p)
        }
        p.color = Color.argb(140, 35, 42, 30)
        p.strokeWidth = 3f
        canvas.drawLine(s * 0.25f, s * 0.35f, s * 0.75f, s * 0.35f, p)
        canvas.drawLine(s * 0.32f, s * 0.45f, s * 0.68f, s * 0.45f, p)
    }

    private fun drawRustyIron(canvas: Canvas, s: Int) {
        val rng = Random(19)
        canvas.drawColor(Color.rgb(48, 34, 28))
        val p = Paint()
        for (i in 0..90) {
            p.color = Color.argb(110, rng.nextInt(70, 125), rng.nextInt(32, 58), 20)
            canvas.drawCircle(rng.nextFloat() * s, rng.nextFloat() * s, rng.nextFloat() * 10f + 2f, p)
        }
    }

    private fun drawOldPortrait(canvas: Canvas, s: Int) {
        canvas.drawColor(Color.rgb(28, 22, 18))
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = Color.rgb(94, 78, 56)
        canvas.drawOval(s * 0.34f, s * 0.22f, s * 0.66f, s * 0.56f, p)
        canvas.drawRect(s * 0.26f, s * 0.55f, s * 0.74f, s * 0.90f, p)
        // Scratched eyes
        p.color = Color.rgb(15, 10, 10)
        p.strokeWidth = 4f
        canvas.drawLine(s * 0.38f, s * 0.36f, s * 0.62f, s * 0.38f, p)
        p.style = Paint.Style.STROKE
        p.color = Color.rgb(86, 62, 34)
        p.strokeWidth = 14f
        canvas.drawRect(6f, 6f, s - 6f, s - 6f, p)
    }

    private fun drawStoppedClock(canvas: Canvas, s: Int) {
        canvas.drawColor(Color.rgb(52, 34, 22))
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = Color.rgb(212, 198, 170)
        canvas.drawCircle(s / 2f, s / 2f, s * 0.38f, p)
        p.color = Color.rgb(25, 20, 18)
        p.style = Paint.Style.STROKE
        p.strokeWidth = 5f
        canvas.drawCircle(s / 2f, s / 2f, s * 0.38f, p)
        // Hands frozen at 4:00
        canvas.drawLine(s / 2f, s / 2f, s / 2f, s * 0.24f, p)
        canvas.drawLine(s / 2f, s / 2f, s * 0.72f, s * 0.62f, p)
    }

    private fun drawCurtain(canvas: Canvas, s: Int) {
        canvas.drawColor(Color.rgb(84, 76, 70))
        val p = Paint()
        for (x in 0 until s step 12) {
            p.color = Color.argb(90, 32, 28, 26)
            canvas.drawRect(x.toFloat(), 0f, x + 5f, s.toFloat(), p)
        }
    }

    private fun drawJinnTexture(canvas: Canvas, s: Int) {
        canvas.drawColor(Color.rgb(12, 12, 16))
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        for (y in 0 until s step 4) {
            val v = (14 + 8 * sin(y * 0.2f)).toInt().coerceIn(4, 30)
            p.color = Color.rgb(v, v, v + 5)
            canvas.drawLine(0f, y.toFloat(), s.toFloat(), y.toFloat(), p)
        }
    }

    private fun drawSoftCloud(canvas: Canvas, s: Int) {
        canvas.drawColor(Color.TRANSPARENT)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val cx = s / 2f
        val cy = s / 2f
        for (r in 56 downTo 8 step 6) {
            p.color = Color.argb(18, 180, 198, 215)
            canvas.drawCircle(cx, cy, r.toFloat(), p)
        }
    }

    private fun drawRainStreak(canvas: Canvas, s: Int) {
        canvas.drawColor(Color.TRANSPARENT)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = Color.argb(170, 175, 200, 225)
        p.strokeWidth = 3f
        canvas.drawLine(s / 2f, 2f, s / 2f, s - 2f, p)
    }

    private fun drawNightSky(canvas: Canvas, s: Int) {
        canvas.drawColor(Color.rgb(8, 12, 22))
        val rng = Random(515)
        val p = Paint()
        for (i in 0..90) {
            p.color = Color.argb(rng.nextInt(70, 200), 210, 220, 240)
            canvas.drawCircle(rng.nextFloat() * s, rng.nextFloat() * s, 1.4f, p)
        }
    }

    private fun drawRustyCar(canvas: Canvas, s: Int) {
        canvas.drawColor(Color.rgb(52, 62, 72))
        val p = Paint()
        p.color = Color.rgb(28, 32, 38)
        canvas.drawRect(12f, 16f, s - 12f, s * 0.45f, p)
    }

    private fun drawCobweb(canvas: Canvas, s: Int) {
        canvas.drawColor(Color.TRANSPARENT)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = Color.argb(130, 200, 200, 195)
        p.strokeWidth = 1.6f
        p.style = Paint.Style.STROKE
        for (i in 0..6) {
            val endX = (i / 6f) * s
            canvas.drawLine(0f, 0f, endX, s.toFloat(), p)
            canvas.drawLine(0f, 0f, s.toFloat(), endX, p)
        }
        for (r in 1..5) {
            val rad = r * (s * 0.19f)
            canvas.drawArc(-rad, -rad, rad, rad, 0f, 90f, false, p)
        }
    }

    private fun drawDustMote(canvas: Canvas, s: Int) {
        canvas.drawColor(Color.TRANSPARENT)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.color = Color.argb(165, 235, 225, 200)
        canvas.drawCircle(s / 2f, s / 2f, s * 0.32f, p)
    }

    private fun drawAlgerianRug(canvas: Canvas, s: Int) {
        canvas.drawColor(Color.rgb(86, 26, 24))
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        p.style = Paint.Style.STROKE
        p.color = Color.rgb(168, 132, 72)
        p.strokeWidth = 8f
        canvas.drawRect(14f, 14f, s - 14f, s - 14f, p)
        p.color = Color.rgb(34, 48, 56)
        p.strokeWidth = 4f
        canvas.drawRect(32f, 32f, s - 32f, s - 32f, p)
        // Traditional Berber diamond motif in center
        val path = android.graphics.Path().apply {
            moveTo(s / 2f, s * 0.24f)
            lineTo(s * 0.76f, s / 2f)
            lineTo(s / 2f, s * 0.76f)
            lineTo(s * 0.24f, s / 2f)
            close()
        }
        p.color = Color.rgb(190, 152, 90)
        p.strokeWidth = 5f
        canvas.drawPath(path, p)
    }

    private fun drawTerracottaRoof(canvas: Canvas, s: Int) {
        val rng = Random(818)
        canvas.drawColor(Color.rgb(92, 46, 34))
        val p = Paint()
        val rowH = s / 6f
        val colW = s / 6f
        for (r in 0 until 6) {
            for (c in 0 until 6) {
                val shade = rng.nextInt(-14, 15)
                p.color = Color.rgb(98 + shade, 48 + shade / 2, 34 + shade / 2)
                canvas.drawRect(c * colW + 2f, r * rowH + 2f, (c + 1) * colW - 2f, (r + 1) * rowH - 2f, p)
            }
        }
    }
}
