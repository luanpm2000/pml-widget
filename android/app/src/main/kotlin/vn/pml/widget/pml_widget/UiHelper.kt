package vn.pml.widget.pml_widget

import android.app.AlertDialog
import android.content.Context
import android.content.res.Configuration
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ComposeShader
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.Shader
import android.graphics.SweepGradient
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.GradientDrawable
import android.text.Editable
import android.text.TextWatcher
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.Window
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView

data class AppPalette(
    val isDark: Boolean,
    val bgTop: Int,
    val bgMid: Int,
    val bgBot: Int,
    val cardBg: Int,
    val cardBorder: Int,
    val selectedBg: Int,
    val selectedBorder: Int,
    val textPrimary: Int,
    val textSecondary: Int,
    val accent: Int,
    val navBg: Int
)

object UiHelper {
    fun palette(context: Context): AppPalette {
        val isDark = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        return if (isDark) {
            AppPalette(
                isDark = true,
                bgTop = Color.parseColor("#071124"),
                bgMid = Color.parseColor("#0F1D3A"),
                bgBot = Color.parseColor("#132244"),
                cardBg = Color.parseColor("#CC111C33"),
                cardBorder = Color.parseColor("#2AFFFFFF"),
                selectedBg = Color.parseColor("#330EA5E9"),
                selectedBorder = Color.parseColor("#38BDF8"),
                textPrimary = Color.parseColor("#F8FAFC"),
                textSecondary = Color.parseColor("#94A3B8"),
                accent = Color.parseColor("#38BDF8"),
                navBg = Color.parseColor("#EB0B162C")
            )
        } else {
            AppPalette(
                isDark = false,
                bgTop = Color.parseColor("#E6F4FF"),
                bgMid = Color.parseColor("#EEF2FF"),
                bgBot = Color.parseColor("#E8FDFA"),
                cardBg = Color.parseColor("#DDF8FAFC"),
                cardBorder = Color.parseColor("#200F172A"),
                selectedBg = Color.parseColor("#220EA5E9"),
                selectedBorder = Color.parseColor("#0284C7"),
                textPrimary = Color.parseColor("#0F172A"),
                textSecondary = Color.parseColor("#475569"),
                accent = Color.parseColor("#0284C7"),
                navBg = Color.parseColor("#EBFFFFFF")
            )
        }
    }

    fun dp(context: Context, value: Float): Int =
        TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP,
            value,
            context.resources.displayMetrics
        ).toInt()

    fun roundedBox(
        fillColor: Int,
        radiusPx: Int,
        strokeColor: Int = Color.TRANSPARENT,
        strokePx: Int = 0
    ): GradientDrawable {
        return GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radiusPx.toFloat()
            setColor(fillColor)
            if (strokePx > 0 && strokeColor != Color.TRANSPARENT) {
                setStroke(strokePx, strokeColor)
            }
        }
    }

    fun gradientBox(colors: IntArray, radiusPx: Int): GradientDrawable {
        return GradientDrawable(GradientDrawable.Orientation.TL_BR, colors).apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = radiusPx.toFloat()
        }
    }

    fun sectionTitle(context: Context, title: String, pal: AppPalette): TextView {
        return TextView(context).apply {
            text = title
            setTextColor(pal.textPrimary)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
            setTypeface(typeface, Typeface.BOLD)
            setPadding(0, dp(context, 14f), 0, dp(context, 8f))
        }
    }

    fun cardContainer(context: Context, pal: AppPalette, padDp: Float = 14f): LinearLayout {
        val pad = dp(context, padDp)
        return LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)
            background = roundedBox(
                fillColor = pal.cardBg,
                radiusPx = dp(context, 18f),
                strokeColor = pal.cardBorder,
                strokePx = dp(context, 1f).coerceAtLeast(1)
            )
        }
    }

    fun hairlineDivider(context: Context, pal: AppPalette): View {
        return View(context).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                1
            )
            setBackgroundColor(pal.cardBorder)
        }
    }

    fun rainbowCircleView(context: Context, sizeDp: Float): View {
        val sizePx = dp(context, sizeDp)
        return object : View(context) {
            private val sweepPaint = Paint(Paint.ANTI_ALIAS_FLAG)
            private val innerGlow = Paint(Paint.ANTI_ALIAS_FLAG)
            private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = dp(context, 1.4f).toFloat()
                color = Color.parseColor("#30000000")
            }
            private val colors = intArrayOf(
                0xFFFF3B30.toInt(), 0xFFFF9500.toInt(), 0xFFFFCC00.toInt(),
                0xFF34C759.toInt(), 0xFF0EA5E9.toInt(), 0xFF6366F1.toInt(),
                0xFFEC4899.toInt(), 0xFFFF3B30.toInt()
            )

            override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
                val cx = w / 2f
                val cy = h / 2f
                sweepPaint.shader = SweepGradient(cx, cy, colors, null)
                innerGlow.shader = android.graphics.RadialGradient(
                    cx, cy, minOf(w, h) / 2f,
                    Color.argb(140, 255, 255, 255),
                    Color.TRANSPARENT,
                    Shader.TileMode.CLAMP
                )
            }

            override fun onDraw(canvas: Canvas) {
                val cx = width / 2f
                val cy = height / 2f
                val r = minOf(width, height) / 2f - ringPaint.strokeWidth
                canvas.drawCircle(cx, cy, r, sweepPaint)
                canvas.drawCircle(cx, cy, r, innerGlow)
                canvas.drawCircle(cx, cy, r, ringPaint)
            }
        }.apply {
            layoutParams = LinearLayout.LayoutParams(sizePx, sizePx)
        }
    }

    fun showColorPickerDialog(
        context: Context,
        title: String,
        initialColor: Int,
        onPicked: (Int) -> Unit
    ) {
        val pal = palette(context)
        val hsv = FloatArray(3)
        Color.colorToHSV(if (initialColor != 0) initialColor else Color.parseColor("#0EA5E9"), hsv)
        var currentColor = Color.HSVToColor(hsv)
        var updatingFromTouch = false

        val dialog = AlertDialog.Builder(context).create()
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))

        val cardBg = if (pal.isDark) Color.parseColor("#F50F172A") else Color.parseColor("#FCFFFFFF")
        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            val pad = dp(context, 18f)
            setPadding(pad, pad, pad, pad)
            background = roundedBox(cardBg, dp(context, 24f), pal.cardBorder, dp(context, 1f))
        }

        // Header: Title + live swatch + HEX badge
        val header = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, dp(context, 12f))
        }
        header.addView(TextView(context).apply {
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            text = title
            setTextColor(pal.textPrimary)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f)
            setTypeface(typeface, Typeface.BOLD)
        })
        val swatch = View(context).apply {
            val s = dp(context, 34f)
            layoutParams = LinearLayout.LayoutParams(s, s)
            background = roundedBox(currentColor, s / 2, pal.cardBorder, dp(context, 2f))
        }
        val hexInput = EditText(context).apply {
            layoutParams = LinearLayout.LayoutParams(dp(context, 92f), LinearLayout.LayoutParams.WRAP_CONTENT).apply {
                marginStart = dp(context, 10f)
            }
            gravity = Gravity.CENTER
            setText(String.format("#%06X", 0xFFFFFF and currentColor))
            setTextColor(pal.textPrimary)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
            setTypeface(Typeface.MONOSPACE, Typeface.BOLD)
            isSingleLine = true
            setPadding(dp(context, 8f), dp(context, 7f), dp(context, 8f), dp(context, 7f))
            background = roundedBox(pal.selectedBg, dp(context, 10f), pal.cardBorder, 1)
        }
        header.addView(swatch)
        header.addView(hexInput)
        root.addView(header)

        lateinit var svBox: View
        lateinit var hueSlider: View

        fun syncVisuals(updateHex: Boolean = true) {
            swatch.background = roundedBox(currentColor, dp(context, 17f), pal.cardBorder, dp(context, 2f))
            if (updateHex) {
                updatingFromTouch = true
                hexInput.setText(String.format("#%06X", 0xFFFFFF and currentColor))
                updatingFromTouch = false
            }
            svBox.invalidate()
            hueSlider.invalidate()
        }

        // 2D Saturation-Value Canvas
        svBox = object : View(context) {
            private val satPaint = Paint(Paint.ANTI_ALIAS_FLAG)
            private val valPaint = Paint(Paint.ANTI_ALIAS_FLAG)
            private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = dp(context, 1f).toFloat()
                color = pal.cardBorder
            }
            private val outerRing = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = dp(context, 2.6f).toFloat()
                color = Color.WHITE
            }
            private val shadowRing = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = dp(context, 1.4f).toFloat()
                color = Color.parseColor("#88000000")
            }

            override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
                valPaint.shader = LinearGradient(
                    0f, 0f, 0f, h.toFloat(),
                    Color.TRANSPARENT, Color.BLACK, Shader.TileMode.CLAMP
                )
            }

            override fun onDraw(canvas: Canvas) {
                val hueColor = Color.HSVToColor(floatArrayOf(hsv[0], 1f, 1f))
                satPaint.shader = LinearGradient(
                    0f, 0f, width.toFloat(), 0f,
                    Color.WHITE, hueColor, Shader.TileMode.CLAMP
                )
                val r = dp(context, 16f).toFloat()
                canvas.drawRoundRect(0f, 0f, width.toFloat(), height.toFloat(), r, r, satPaint)
                canvas.drawRoundRect(0f, 0f, width.toFloat(), height.toFloat(), r, r, valPaint)
                canvas.drawRoundRect(0.5f, 0.5f, width - 0.5f, height - 0.5f, r, r, borderPaint)
                val cx = (hsv[1] * width).coerceIn(dp(context, 10f).toFloat(), (width - dp(context, 10f)).toFloat())
                val cy = ((1f - hsv[2]) * height).coerceIn(dp(context, 10f).toFloat(), (height - dp(context, 10f)).toFloat())
                canvas.drawCircle(cx, cy, dp(context, 9.5f).toFloat(), shadowRing)
                canvas.drawCircle(cx, cy, dp(context, 8f).toFloat(), outerRing)
            }

            override fun onTouchEvent(event: MotionEvent): Boolean {
                if (width <= 0 || height <= 0) return false
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                        parent?.requestDisallowInterceptTouchEvent(true)
                        hsv[1] = (event.x / width).coerceIn(0f, 1f)
                        hsv[2] = (1f - event.y / height).coerceIn(0f, 1f)
                        currentColor = Color.HSVToColor(hsv)
                        syncVisuals()
                        return true
                    }
                }
                return super.onTouchEvent(event)
            }
        }.apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(context, 172f)
            )
        }
        root.addView(svBox)

        // Custom smooth rainbow Hue capsule slider
        hueSlider = object : View(context) {
            private val huePaint = Paint(Paint.ANTI_ALIAS_FLAG)
            private val thumbFill = Paint(Paint.ANTI_ALIAS_FLAG)
            private val thumbStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = dp(context, 2.5f).toFloat()
                color = Color.WHITE
            }
            private val thumbShadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = dp(context, 4f).toFloat()
                color = Color.parseColor("#35000000")
            }
            private val hueSpectrum = intArrayOf(
                Color.RED, Color.YELLOW, Color.GREEN, Color.CYAN, Color.BLUE, Color.MAGENTA, Color.RED
            )

            override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
                val pad = dp(context, 10f).toFloat()
                huePaint.shader = LinearGradient(pad, 0f, w - pad, 0f, hueSpectrum, null, Shader.TileMode.CLAMP)
            }

            override fun onDraw(canvas: Canvas) {
                val pad = dp(context, 10f).toFloat()
                val barH = dp(context, 14f).toFloat()
                val cy = height / 2f
                canvas.drawRoundRect(pad, cy - barH / 2f, width - pad, cy + barH / 2f, barH / 2f, barH / 2f, huePaint)
                val usable = (width - 2 * pad).coerceAtLeast(1f)
                val tx = pad + (hsv[0] / 360f) * usable
                val tr = dp(context, 10f).toFloat()
                thumbFill.color = Color.HSVToColor(floatArrayOf(hsv[0], 1f, 1f))
                canvas.drawCircle(tx, cy, tr, thumbShadow)
                canvas.drawCircle(tx, cy, tr, thumbFill)
                canvas.drawCircle(tx, cy, tr, thumbStroke)
            }

            override fun onTouchEvent(event: MotionEvent): Boolean {
                val pad = dp(context, 10f).toFloat()
                val usable = (width - 2 * pad).coerceAtLeast(1f)
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                        parent?.requestDisallowInterceptTouchEvent(true)
                        hsv[0] = (((event.x - pad) / usable) * 360f).coerceIn(0f, 360f)
                        currentColor = Color.HSVToColor(hsv)
                        syncVisuals()
                        return true
                    }
                }
                return super.onTouchEvent(event)
            }
        }.apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(context, 34f)
            ).apply { topMargin = dp(context, 12f) }
        }
        root.addView(hueSlider)

        // Curated quick palette strip inside dialog
        val quickRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(0, dp(context, 10f), 0, dp(context, 14f))
        }
        val quickColors = intArrayOf(
            0xFF0EA5E9.toInt(), 0xFF6366F1.toInt(), 0xFFEC4899.toInt(),
            0xFF10B981.toInt(), 0xFFF59E0B.toInt(), 0xFF0F172A.toInt(), 0xFFFFFFFF.toInt()
        )
        for (qc in quickColors) {
            val s = dp(context, 26f)
            quickRow.addView(View(context).apply {
                layoutParams = LinearLayout.LayoutParams(s, s).apply {
                    marginStart = dp(context, 4f)
                    marginEnd = dp(context, 4f)
                }
                background = roundedBox(qc, s / 2, pal.cardBorder, 1)
                setOnClickListener {
                    Color.colorToHSV(qc, hsv)
                    currentColor = qc
                    syncVisuals()
                }
            })
        }
        root.addView(quickRow)

        hexInput.addTextChangedListener(object : TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: Editable?) {
                if (updatingFromTouch) return
                val raw = s?.toString()?.trim() ?: return
                val clean = if (raw.startsWith("#")) raw else "#$raw"
                if (clean.length == 7) {
                    try {
                        val parsed = Color.parseColor(clean)
                        Color.colorToHSV(parsed, hsv)
                        currentColor = parsed
                        syncVisuals(updateHex = false)
                    } catch (_: Exception) {
                    }
                }
            }
        })

        // Action Buttons Row
        val btnRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.END
        }
        btnRow.addView(TextView(context).apply {
            text = "Huỷ"
            setTextColor(pal.textSecondary)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f)
            setTypeface(typeface, Typeface.BOLD)
            setPadding(dp(context, 16f), dp(context, 10f), dp(context, 16f), dp(context, 10f))
            setOnClickListener { dialog.dismiss() }
        })
        btnRow.addView(TextView(context).apply {
            text = "Áp dụng"
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f)
            setTypeface(typeface, Typeface.BOLD)
            setPadding(dp(context, 20f), dp(context, 10f), dp(context, 20f), dp(context, 10f))
            background = gradientBox(intArrayOf(0xFF0EA5E9.toInt(), 0xFF6366F1.toInt()), dp(context, 12f))
            setOnClickListener {
                onPicked(currentColor)
                dialog.dismiss()
            }
        })
        root.addView(btnRow)

        dialog.setView(root)
        dialog.show()
    }

    class NavIconView(
        context: Context,
        private val tabIdx: Int,
        initialColor: Int
    ) : View(context) {
        var iconColor: Int = initialColor
            set(value) {
                field = value
                invalidate()
            }
        private val p = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            strokeWidth = dp(context, 1.8f).toFloat()
        }

        init {
            val sz = dp(context, 22f)
            layoutParams = LinearLayout.LayoutParams(sz, sz)
        }

        override fun onDraw(canvas: Canvas) {
            p.color = iconColor
            val u = width / 24f
            when (tabIdx) {
                0 -> {
                    val r = 2f * u
                    canvas.drawRoundRect(3f * u, 3f * u, 10.5f * u, 10.5f * u, r, r, p)
                    canvas.drawRoundRect(13.5f * u, 3f * u, 21f * u, 10.5f * u, r, r, p)
                    canvas.drawRoundRect(3f * u, 13.5f * u, 10.5f * u, 21f * u, r, r, p)
                    canvas.drawRoundRect(13.5f * u, 13.5f * u, 21f * u, 21f * u, r, r, p)
                }
                1 -> {
                    canvas.drawCircle(12f * u, 12f * u, 4.5f * u, p)
                    for (a in 0 until 8) {
                        val rad = Math.toRadians(a * 45.0)
                        val c = Math.cos(rad).toFloat()
                        val s = Math.sin(rad).toFloat()
                        canvas.drawLine(12f * u + c * 7.2f * u, 12f * u + s * 7.2f * u, 12f * u + c * 9.8f * u, 12f * u + s * 9.8f * u, p)
                    }
                }
                2 -> {
                    val r = 2.5f * u
                    canvas.drawRoundRect(3.5f * u, 5f * u, 20.5f * u, 20.5f * u, r, r, p)
                    canvas.drawLine(3.5f * u, 9.8f * u, 20.5f * u, 9.8f * u, p)
                    canvas.drawLine(8f * u, 3f * u, 8f * u, 6.5f * u, p)
                    canvas.drawLine(16f * u, 3f * u, 16f * u, 6.5f * u, p)
                }
                else -> {
                    canvas.drawCircle(12f * u, 12f * u, 3.2f * u, p)
                    canvas.drawCircle(12f * u, 12f * u, 7.6f * u, p)
                    for (a in 0 until 4) {
                        val rad = Math.toRadians(a * 90.0)
                        val c = Math.cos(rad).toFloat()
                        val s = Math.sin(rad).toFloat()
                        canvas.drawLine(12f * u + c * 7.6f * u, 12f * u + s * 7.6f * u, 12f * u + c * 10.2f * u, 12f * u + s * 10.2f * u, p)
                    }
                }
            }
        }
    }

    fun navIconView(context: Context, tabIdx: Int, initialColor: Int): NavIconView =
        NavIconView(context, tabIdx, initialColor)
}
