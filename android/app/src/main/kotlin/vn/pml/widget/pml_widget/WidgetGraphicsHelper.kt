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
import android.graphics.Typeface
import kotlin.math.cos
import kotlin.math.sin

object WidgetGraphicsHelper {

    fun createBackgroundBitmap(
        widthPx: Int,
        heightPx: Int,
        appearance: String,
        glassOpacity: Int,
        cornerRadiusPx: Float,
        customBgColor: Int,
        isNightFallback: Boolean
    ): Bitmap {
        val w = widthPx.coerceAtLeast(320)
        val h = heightPx.coerceAtLeast(160)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val pad = 2f
        val rect = RectF(pad, pad, w - pad, h - pad)
        val r = cornerRadiusPx.coerceIn(12f, minOf(w, h) / 2.2f)

        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.2f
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
                    // Liquid Glass: trong suốt thật theo slider, có ánh phản chiếu kính ở góc trên-trái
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

        // Điểm sáng specular mỏng ở mép trên cho hiệu ứng Liquid Glass
        if (appearance == "liquidGlass" && customBgColor == 0) {
            val sheenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    0f, 0f, 0f, h * 0.35f,
                    Color.argb(42, 255, 255, 255),
                    Color.argb(0, 255, 255, 255),
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRoundRect(rect, r, r, sheenPaint)
        }
        return bmp
    }

    fun createGlassCardBitmap(
        widthPx: Int,
        heightPx: Int,
        isLight: Boolean,
        cornerPx: Float = 24f
    ): Bitmap {
        val w = widthPx.coerceAtLeast(80)
        val h = heightPx.coerceAtLeast(48)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val rect = RectF(1f, 1f, w - 1f, h - 1f)

        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isLight) Color.argb(180, 226, 234, 248) else Color.argb(48, 255, 255, 255)
        }
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.6f
            color = if (isLight) Color.argb(35, 15, 23, 42) else Color.argb(65, 255, 255, 255)
        }
        canvas.drawRoundRect(rect, cornerPx, cornerPx, fill)
        canvas.drawRoundRect(rect, cornerPx, cornerPx, stroke)
        return bmp
    }

    fun createStatCardBitmap(
        widthPx: Int,
        heightPx: Int,
        label: String,
        value: String,
        subValue: String,
        progress: Float,
        accentColor: Int,
        isLight: Boolean,
        density: Float
    ): Bitmap {
        val w = widthPx.coerceAtLeast(120)
        val h = heightPx.coerceAtLeast(64)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)

        val corner = 12f * density
        val rect = RectF(1f, 1f, w - 1f, h - 1f)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isLight) Color.argb(210, 235, 241, 252) else Color.argb(46, 255, 255, 255)
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.2f * density
            color = if (isLight) Color.argb(30, 15, 23, 42) else Color.argb(55, 255, 255, 255)
        }
        canvas.drawRoundRect(rect, corner, corner, bgPaint)
        canvas.drawRoundRect(rect, corner, corner, borderPaint)

        val padX = 10f * density
        val padY = 8f * density

        // Chấm màu nhỏ + Nhãn
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentColor }
        canvas.drawCircle(padX + 3.5f * density, padY + 5f * density, 3.2f * density, dotPaint)

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isLight) Color.parseColor("#475569") else Color.argb(210, 226, 232, 240)
            textSize = 9.5f * density
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        canvas.drawText(label, padX + 10f * density, padY + 8.5f * density, labelPaint)

        // Giá trị chính
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isLight) Color.parseColor("#0F172A") else Color.WHITE
            textSize = 14.5f * density
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val valY = h * 0.64f
        canvas.drawText(value, padX, valY, valuePaint)

        // Phụ đề bên phải (nếu có)
        if (subValue.isNotEmpty()) {
            val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (isLight) Color.parseColor("#64748B") else Color.argb(195, 226, 232, 240)
                textSize = 9.5f * density
                textAlign = Paint.Align.RIGHT
            }
            canvas.drawText(subValue, w - padX, valY, subPaint)
        }

        // Thanh Progress Bar dưới đáy
        val barH = 4f * density
        val barTop = h - padY - barH
        val barRect = RectF(padX, barTop, w - padX, barTop + barH)
        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isLight) Color.argb(40, 15, 23, 42) else Color.argb(50, 255, 255, 255)
        }
        canvas.drawRoundRect(barRect, barH / 2, barH / 2, trackPaint)

        val clamped = progress.coerceIn(0.05f, 1f)
        val fillRight = padX + (w - 2 * padX) * clamped
        val fillRect = RectF(padX, barTop, fillRight, barTop + barH)
        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accentColor }
        canvas.drawRoundRect(fillRect, barH / 2, barH / 2, barPaint)

        return bmp
    }

    fun createFlipDigitBitmap(
        digit: String,
        widthPx: Int,
        heightPx: Int,
        textColor: Int,
        isLight: Boolean,
        density: Float
    ): Bitmap {
        val w = widthPx.coerceAtLeast(80)
        val h = heightPx.coerceAtLeast(80)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val corner = 14f * density

        val rect = RectF(1f, 1f, w - 1f, h - 1f)
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, 0f, h.toFloat(),
                if (isLight) Color.argb(235, 248, 250, 255) else Color.argb(72, 255, 255, 255),
                if (isLight) Color.argb(235, 224, 232, 246) else Color.argb(38, 255, 255, 255),
                Shader.TileMode.CLAMP
            )
        }
        val border = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.4f * density
            color = if (isLight) Color.argb(45, 15, 23, 42) else Color.argb(85, 255, 255, 255)
        }
        canvas.drawRoundRect(rect, corner, corner, bg)
        canvas.drawRoundRect(rect, corner, corner, border)

        // Đường chia lật ở giữa
        val splitPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isLight) Color.argb(35, 15, 23, 42) else Color.argb(70, 0, 0, 0)
            strokeWidth = 1.5f * density
        }
        canvas.drawLine(4f, h / 2f, w - 4f, h / 2f, splitPaint)

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColor
            textSize = h * 0.56f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val fm = textPaint.fontMetrics
        val textY = h / 2f - (fm.ascent + fm.descent) / 2f
        canvas.drawText(digit, w / 2f, textY, textPaint)
        return bmp
    }

    fun createWeatherIconBitmap(wmoCode: Int, isDay: Boolean, sizePx: Int): Bitmap {
        val s = sizePx.coerceAtLeast(48)
        val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val f = s / 100f

        val isClear = wmoCode == 0 || wmoCode == 1
        val isPartlyCloudy = wmoCode == 2
        val isCloudy = wmoCode == 3 || wmoCode == 45 || wmoCode == 48
        val isRain = wmoCode in 51..67 || wmoCode in 80..82
        val isStorm = wmoCode >= 95

        if (isClear) {
            if (isDay) {
                drawSun(canvas, 50f * f, 50f * f, 23f * f, f)
            } else {
                drawMoon(canvas, 50f * f, 50f * f, 22f * f, f)
            }
        } else if (isPartlyCloudy) {
            if (isDay) {
                drawSun(canvas, 65f * f, 36f * f, 16f * f, f)
            } else {
                drawMoon(canvas, 65f * f, 36f * f, 15f * f, f)
            }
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
        val path = Path().apply {
            addCircle(cx, cy, r, Path.Direction.CW)
        }
        val cut = Path().apply {
            addCircle(cx + r * 0.48f, cy - r * 0.25f, r * 0.85f, Path.Direction.CW)
        }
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
            setShadowLayer(4f * scale, 0f, 3f * scale, Color.argb(45, 0, 0, 0))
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
