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
import android.graphics.drawable.GradientDrawable
import android.text.Editable
import android.text.TextWatcher
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.SeekBar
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
            private val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = dp(context, 1.5f).toFloat()
                color = Color.WHITE
            }
            private val colors = intArrayOf(
                Color.RED, Color.YELLOW, Color.GREEN,
                Color.CYAN, Color.BLUE, Color.MAGENTA, Color.RED
            )

            override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
                sweepPaint.shader = SweepGradient(w / 2f, h / 2f, colors, null)
            }

            override fun onDraw(canvas: Canvas) {
                val r = minOf(width, height) / 2f - borderPaint.strokeWidth
                canvas.drawCircle(width / 2f, height / 2f, r, sweepPaint)
                canvas.drawCircle(width / 2f, height / 2f, r, borderPaint)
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

        val root = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(context, 18f), dp(context, 14f), dp(context, 18f), dp(context, 6f))
        }

        val previewRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val swatch = View(context).apply {
            val s = dp(context, 38f)
            layoutParams = LinearLayout.LayoutParams(s, s)
            background = roundedBox(currentColor, dp(context, 19f), Color.WHITE, dp(context, 2f))
        }
        val hexInput = EditText(context).apply {
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginStart = dp(context, 12f)
            }
            setText(String.format("#%06X", 0xFFFFFF and currentColor))
            isSingleLine = true
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
        }
        previewRow.addView(swatch)
        previewRow.addView(hexInput)
        root.addView(previewRow)

        val svBox = object : View(context) {
            private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
            private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = dp(context, 2.2f).toFloat()
                color = Color.WHITE
            }

            override fun onDraw(canvas: Canvas) {
                val hueColor = Color.HSVToColor(floatArrayOf(hsv[0], 1f, 1f))
                val satShader = LinearGradient(
                    0f, 0f, width.toFloat(), 0f,
                    Color.WHITE, hueColor, Shader.TileMode.CLAMP
                )
                val valShader = LinearGradient(
                    0f, 0f, 0f, height.toFloat(),
                    Color.TRANSPARENT, Color.BLACK, Shader.TileMode.CLAMP
                )
                paint.shader = ComposeShader(satShader, valShader, PorterDuff.Mode.MULTIPLY)
                canvas.drawRoundRect(
                    0f, 0f, width.toFloat(), height.toFloat(),
                    dp(context, 12f).toFloat(), dp(context, 12f).toFloat(), paint
                )
                val cx = hsv[1] * width
                val cy = (1f - hsv[2]) * height
                canvas.drawCircle(cx, cy, dp(context, 8f).toFloat(), ringPaint)
            }

            override fun onTouchEvent(event: MotionEvent): Boolean {
                if (width <= 0 || height <= 0) return false
                when (event.actionMasked) {
                    MotionEvent.ACTION_DOWN, MotionEvent.ACTION_MOVE -> {
                        parent?.requestDisallowInterceptTouchEvent(true)
                        hsv[1] = (event.x / width).coerceIn(0f, 1f)
                        hsv[2] = (1f - event.y / height).coerceIn(0f, 1f)
                        currentColor = Color.HSVToColor(hsv)
                        swatch.background = roundedBox(currentColor, dp(context, 19f), Color.WHITE, dp(context, 2f))
                        updatingFromTouch = true
                        hexInput.setText(String.format("#%06X", 0xFFFFFF and currentColor))
                        updatingFromTouch = false
                        invalidate()
                        return true
                    }
                }
                return super.onTouchEvent(event)
            }
        }.apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                dp(context, 165f)
            ).apply {
                topMargin = dp(context, 14f)
            }
        }
        root.addView(svBox)

        val hueLabel = TextView(context).apply {
            text = "Tông màu"
            setTextColor(pal.textSecondary)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            setPadding(0, dp(context, 10f), 0, dp(context, 2f))
        }
        root.addView(hueLabel)

        val hueBar = SeekBar(context).apply {
            max = 360
            progress = hsv[0].toInt()
            progressDrawable = gradientBox(
                intArrayOf(Color.RED, Color.YELLOW, Color.GREEN, Color.CYAN, Color.BLUE, Color.MAGENTA, Color.RED),
                dp(context, 8f)
            )
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                    if (!fromUser) return
                    hsv[0] = progress.toFloat()
                    currentColor = Color.HSVToColor(hsv)
                    swatch.background = roundedBox(currentColor, dp(context, 19f), Color.WHITE, dp(context, 2f))
                    updatingFromTouch = true
                    hexInput.setText(String.format("#%06X", 0xFFFFFF and currentColor))
                    updatingFromTouch = false
                    svBox.invalidate()
                }
                override fun onStartTrackingTouch(sb: SeekBar?) {}
                override fun onStopTrackingTouch(sb: SeekBar?) {}
            })
        }
        root.addView(hueBar)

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
                        swatch.background = roundedBox(currentColor, dp(context, 19f), Color.WHITE, dp(context, 2f))
                        hueBar.progress = hsv[0].toInt()
                        svBox.invalidate()
                    } catch (_: Exception) {
                    }
                }
            }
        })

        AlertDialog.Builder(context)
            .setTitle(title)
            .setView(root)
            .setNegativeButton("Hủy", null)
            .setPositiveButton("Chọn màu") { _, _ -> onPicked(currentColor) }
            .show()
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
