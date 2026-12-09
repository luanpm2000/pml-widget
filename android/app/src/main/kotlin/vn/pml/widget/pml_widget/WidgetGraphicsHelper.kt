package vn.pml.widget.pml_widget

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.util.LruCache
import kotlin.math.cos
import kotlin.math.sin

object WidgetGraphicsHelper {

    private val bgCache = LruCache<String, Bitmap>(2)
    private val iconCache = LruCache<String, Bitmap>(6)

    fun createBackgroundBitmap(
        widthPx: Int,
        heightPx: Int,
        appearance: String,
        glassOpacity: Int,
        cornerRadiusPx: Float,
        customBgColor: Int,
        isNightFallback: Boolean
    ): Bitmap {
        val w = widthPx.coerceAtLeast(160)
        val h = heightPx.coerceAtLeast(120)
        val key = "$w|$h|$appearance|$glassOpacity|${cornerRadiusPx.toInt()}|$customBgColor|$isNightFallback"
        bgCache.get(key)?.takeIf { !it.isRecycled }?.let { return it }

        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val pad = 1.5f
        val rect = RectF(pad, pad, w - pad, h - pad)
        val r = cornerRadiusPx.coerceIn(8f, minOf(w, h) / 2.2f)

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.6f
        }

        if (customBgColor != 0) {
            val alpha = if (appearance == "liquidGlass") {
                ((glassOpacity.coerceIn(8, 95) / 100f) * 230).toInt()
            } else {
                240
            }
            val rC = Color.red(customBgColor)
            val gC = Color.green(customBgColor)
            val bC = Color.blue(customBgColor)
            fillPaint.shader = LinearGradient(
                0f, 0f, w.toFloat(), h.toFloat(),
                Color.argb(alpha, rC, gC, bC),
                Color.argb((alpha * 0.85f).toInt(), (rC * 0.85f).toInt(), (gC * 0.85f).toInt(), (bC * 0.85f).toInt()),
                Shader.TileMode.CLAMP
            )
            strokePaint.color = Color.argb(90, 255, 255, 255)
        } else {
            when (appearance) {
                "light" -> {
                    fillPaint.shader = LinearGradient(
                        0f, 0f, 0f, h.toFloat(),
                        Color.argb(245, 252, 253, 255),
                        Color.argb(242, 238, 243, 252),
                        Shader.TileMode.CLAMP
                    )
                    strokePaint.color = Color.argb(38, 15, 23, 42)
                }
                "dark" -> {
                    fillPaint.shader = LinearGradient(
                        0f, 0f, w.toFloat(), h.toFloat(),
                        Color.argb(240, 20, 28, 48),
                        Color.argb(244, 10, 15, 29),
                        Shader.TileMode.CLAMP
                    )
                    strokePaint.color = Color.argb(65, 255, 255, 255)
                }
                else -> {
                    val pct = glassOpacity.coerceIn(0, 100) / 100f
                    val alphaTop = (18 + pct * 145).toInt().coerceIn(18, 195)
                    val alphaBot = (12 + pct * 115).toInt().coerceIn(12, 165)
                    if (isNightFallback) {
                        fillPaint.shader = LinearGradient(
                            0f, 0f, w.toFloat(), h.toFloat(),
                            Color.argb(alphaTop, 30, 44, 76),
                            Color.argb(alphaBot, 12, 19, 38),
                            Shader.TileMode.CLAMP
                        )
                    } else {
                        fillPaint.shader = LinearGradient(
                            0f, 0f, w.toFloat(), h.toFloat(),
                            Color.argb(alphaTop, 25, 38, 68),
                            Color.argb(alphaBot, 15, 24, 46),
                            Shader.TileMode.CLAMP
                        )
                    }
                    strokePaint.shader = LinearGradient(
                        0f, 0f, w.toFloat(), h.toFloat(),
                        Color.argb(155, 255, 255, 255),
                        Color.argb(45, 255, 255, 255),
                        Shader.TileMode.CLAMP
                    )
                }
            }
        }

        canvas.drawRoundRect(rect, r, r, fillPaint)
        canvas.drawRoundRect(rect, r, r, strokePaint)

        if (appearance == "liquidGlass" && customBgColor == 0) {
            val sheenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, 0f, h * 0.35f,
                    Color.argb(40, 255, 255, 255),
                    Color.argb(0, 255, 255, 255),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRoundRect(rect, r, r, sheenPaint)
        }
        bgCache.put(key, bmp)
        return bmp
    }

    fun createWeatherIconBitmap(wmoCode: Int, isDay: Boolean, sizePx: Int): Bitmap {
        val s = sizePx.coerceAtLeast(48)
        val key = "$wmoCode|$isDay|$s"
        iconCache.get(key)?.takeIf { !it.isRecycled }?.let { return it }
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val f = s / 100f

        val isClear = wmoCode == 0 || wmoCode == 1
        val isPartlyCloudy = wmoCode == 2
        val isCloudy = wmoCode == 3 || wmoCode == 45 || wmoCode == 48
        val isRain = wmoCode in 51..67 || wmoCode in 80..82
        val isStorm = wmoCode >= 95

        if (isClear) {
            if (isDay) drawSun(canvas, 50f * f, 50f * f, 23f * f, f)
            else drawMoon(canvas, 50f * f, 50f * f, 22f * f, f)
        } else if (isPartlyCloudy) {
            if (isDay) drawSun(canvas, 65f * f, 36f * f, 16f * f, f)
            else drawMoon(canvas, 65f * f, 36f * f, 15f * f, f)
            drawCloud(canvas, 45f * f, 58f * f, 1.0f * f, dark = false)
        } else if (isCloudy) {
            drawCloud(canvas, 54f * f, 45f * f, 0.85f * f, dark = true)
            drawCloud(canvas, 44f * f, 56f * f, 1.0f * f, dark = false)
        } else if (isRain) {
            drawCloud(canvas, 48f * f, 44f * f, 0.95f * f, dark = true)
            drawRainDrops(canvas, f)
        } else if (isStorm) {
            drawCloud(canvas, 48f * f, 42f * f, 0.95f * f, dark = true)
            drawLightning(canvas, f)
        } else {
            drawSun(canvas, 64f * f, 36f * f, 16f * f, f)
            drawCloud(canvas, 45f * f, 58f * f, 0.98f * f, dark = false)
        }

        iconCache.put(key, bmp)
        return bmp
    }

    private fun drawSun(canvas: Canvas, cx: Float, cy: Float, r: Float, f: Float) {
        val glow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx, cy, r * 1.65f,
                Color.argb(110, 255, 200, 50),
                Color.argb(0, 255, 180, 0),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(cx, cy, r * 1.65f, glow)

        val rayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FDB813")
            strokeWidth = 3.2f * f
            strokeCap = Paint.Cap.ROUND
        }
        for (i in 0 until 8) {
            val angle = Math.toRadians(i * 45.0)
            val x1 = cx + cos(angle).toFloat() * (r * 1.18f)
            val y1 = cy + sin(angle).toFloat() * (r * 1.18f)
            val x2 = cx + cos(angle).toFloat() * (r * 1.45f)
            val y2 = cy + sin(angle).toFloat() * (r * 1.45f)
            canvas.drawLine(x1, y1, x2, y2, rayPaint)
        }

        val sunPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                cx - r, cy - r, cx + r, cy + r,
                Color.parseColor("#FFE066"),
                Color.parseColor("#FF8C00"),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawCircle(cx, cy, r, sunPaint)
    }

    private fun drawMoon(canvas: Canvas, cx: Float, cy: Float, r: Float, f: Float) {
        val moonPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                cx - r, cy - r, cx + r, cy + r,
                Color.parseColor("#FEF08A"),
                Color.parseColor("#F59E0B"),
                Shader.TileMode.CLAMP
            )
        }
        val path = Path().apply { addCircle(cx, cy, r, Path.Direction.CW) }
        val cut = Path().apply { addCircle(cx + r * 0.48f, cy - r * 0.25f, r * 0.85f, Path.Direction.CW) }
        path.op(cut, Path.Op.DIFFERENCE)
        canvas.drawPath(path, moonPaint)

        val starPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FEF9C3") }
        canvas.drawCircle(cx + r * 0.9f, cy - r * 0.8f, 2.8f * f, starPaint)
        canvas.drawCircle(cx + r * 1.25f, cy - r * 0.1f, 2.0f * f, starPaint)
    }

    private fun drawCloud(canvas: Canvas, cx: Float, cy: Float, scale: Float, dark: Boolean) {
        val topColor = if (dark) Color.parseColor("#E2E8F0") else Color.parseColor("#FFFFFF")
        val botColor = if (dark) Color.parseColor("#94A3B8") else Color.parseColor("#CBD5E1")

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                cx, cy - 22f * scale, cx, cy + 18f * scale,
                topColor, botColor, Shader.TileMode.CLAMP
            )
        }
        val path = Path().apply {
            addCircle(cx - 16f * scale, cy + 2f * scale, 14f * scale, Path.Direction.CW)
            addCircle(cx - 2f * scale, cy - 7f * scale, 18f * scale, Path.Direction.CW)
            addCircle(cx + 16f * scale, cy + 1f * scale, 14f * scale, Path.Direction.CW)
            addRoundRect(
                RectF(cx - 30f * scale, cy - 2f * scale, cx + 30f * scale, cy + 16f * scale),
                12f * scale, 12f * scale, Path.Direction.CW
            )
        }
        canvas.drawPath(path, paint)
    }

    private fun drawRainDrops(canvas: Canvas, f: Float) {
        val dropPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#38BDF8")
            strokeWidth = 4.2f * f
            strokeCap = Paint.Cap.ROUND
        }
        val xs = floatArrayOf(32f, 48f, 64f)
        for (i in xs.indices) {
            val x = xs[i] * f
            val yTop = (66f + (i % 2) * 5f) * f
            canvas.drawLine(x, yTop, x - 4f * f, yTop + 12f * f, dropPaint)
        }
    }

    private fun drawLightning(canvas: Canvas, f: Float) {
        val boltPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FACC15")
            style = Paint.Style.FILL
        }
        val path = Path().apply {
            moveTo(52f * f, 54f * f)
            lineTo(42f * f, 72f * f)
            lineTo(50f * f, 72f * f)
            lineTo(45f * f, 88f * f)
            lineTo(62f * f, 67f * f)
            lineTo(53f * f, 67f * f)
            close()
        }
        canvas.drawPath(path, boltPaint)
    }
}
