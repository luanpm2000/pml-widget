package vn.pml.widget.pml_widget

import android.app.Dialog
import android.appwidget.AppWidgetManager
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.os.Bundle
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.Window
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.SeekBar
import android.widget.Switch
import android.widget.TextView

class WidgetStudioTabView(
    context: Context,
    private val onPinOrReplaceClicked: () -> Unit,
    private val onRefreshAllClicked: () -> Unit
) : LinearLayout(context) {

    private data class StyleSpec(val key: String, val title: String, val subtitle: String)

    private val styles = listOf(
        StyleSpec("systemStats", "Thông số máy", "Đồng hồ, pin, nhiệt, RAM, ổ cứng & lịch"),
        StyleSpec("hourlyPro", "Theo giờ Pro", "Dự báo 5 giờ tới, đồng hồ & âm lịch"),
        StyleSpec("lunarCalendar", "Lịch Vạn Niên", "Tờ lịch nổi, Can Chi & Giờ Hoàng Đạo"),
        StyleSpec("analogDash", "Đồng hồ Kim", "Mặt đồng hồ kim tối giản & thời tiết"),
        StyleSpec("bentoGrid", "Bento Đa khối", "Ô Bento iOS bất đối xứng & dự báo"),
        StyleSpec("materialYou", "Viên thuốc Pill", "Viên thuốc Material You bo tròn hiện đại"),
        StyleSpec("htcPro", "Đồng hồ lật", "Hai thẻ lật glossy, thời tiết & âm lịch"),
        StyleSpec("minimalZen", "Tối giản Zen", "Giờ cực đại căn giữa & Hoàng Đạo"),
        StyleSpec("simple", "Đơn giản", "One UI gọn gàng kèm dự báo 4 ngày"),
        StyleSpec("combined", "Kết hợp", "Đồng hồ dọc, pin & dự báo 4 ngày"),
        StyleSpec("classic", "Cổ điển", "Thời tiết chi tiết, pin, nhiệt & RAM")
    )

    private val bgPresets = listOf(
        0, 0xFF0F172A.toInt(), 0xFF1E1B4B.toInt(),
        0xFF064E3B.toInt(), 0xFF0EA5E9.toInt(), 0xFF7C2D12.toInt(), 0xFFFFFFFF.toInt()
    )
    private val textPresets = listOf(
        0, 0xFFFFFFFF.toInt(), 0xFF0F172A.toInt(),
        0xFF38BDF8.toInt(), 0xFFFDE047.toInt(), 0xFFF472B6.toInt(), 0xFF34D399.toInt()
    )

    private val pinnedHeader = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        val h = UiHelper.dp(context, 16f)
        setPadding(h, UiHelper.dp(context, 4f), h, UiHelper.dp(context, 8f))
    }
    private val scrollBody = ScrollView(context).apply {
        isVerticalScrollBarEnabled = false
        layoutParams = LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f)
    }
    private val content = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        val h = UiHelper.dp(context, 16f)
        setPadding(h, UiHelper.dp(context, 2f), h, UiHelper.dp(context, 24f))
    }

    private var wallpaperIndex = 0
    private var wallpaperColors: List<Int> = emptyList()
    private var hasPinnedWidget = false

    private var previewBackdrop: FrameLayout? = null
    private var previewHolder: FrameLayout? = null
    private var btnWallpaper: LinearLayout? = null
    private var tvPinBtn: TextView? = null
    private var styleCardsHolder: LinearLayout? = null
    private var opacityRow: LinearLayout? = null
    private var colorRowsHolder: LinearLayout? = null

    init {
        orientation = VERTICAL
        addView(pinnedHeader)
        scrollBody.addView(content)
        addView(scrollBody)
        rebuildAll()
    }

    fun setEnvironment(colors: List<Int>, pinned: Boolean) {
        wallpaperColors = colors
        hasPinnedWidget = pinned
        updatePinButton()
        updateWallpaperButton()
        refreshPreviewOnly()
    }

    fun refreshPreviewOnly() {
        val backdrop = previewBackdrop ?: return
        val holder = previewHolder ?: return

        val gradColors = resolveBackdropColors(wallpaperIndex)
        backdrop.background = UiHelper.gradientBox(gradColors, UiHelper.dp(context, 22f))

        holder.removeAllViews()
        val opts = Bundle().apply {
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 320)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 320)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 185)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 185)
        }
        val rv = PmlAppWidgetProvider.buildRemoteViews(context, opts)
        val inflated = rv.apply(context, holder)
        holder.addView(
            inflated,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )
    }

    private fun resolveBackdropColors(idx: Int): IntArray {
        val norm = idx % 5
        if (norm == 0) {
            if (wallpaperColors.size >= 3) return wallpaperColors.take(3).toIntArray()
            if (wallpaperColors.size == 2) return intArrayOf(wallpaperColors[0], wallpaperColors[1])
            if (wallpaperColors.size == 1) return intArrayOf(wallpaperColors[0], 0xFF0F172A.toInt())
        }
        return when (norm) {
            1 -> intArrayOf(0xFF0F172A.toInt(), 0xFF312E81.toInt(), 0xFF0E7490.toInt())
            2 -> intArrayOf(0xFF7C2D12.toInt(), 0xFFBE185D.toInt(), 0xFF4C1D95.toInt())
            3 -> intArrayOf(0xFF064E3B.toInt(), 0xFF047857.toInt(), 0xFF0F766E.toInt())
            else -> intArrayOf(0xFFCBD5E1.toInt(), 0xFF93C5FD.toInt(), 0xFFE0E7FF.toInt())
        }
    }

    private fun prefs() = context.getSharedPreferences("HomeWidgetPreferences", Context.MODE_PRIVATE)

    private fun syncWidgets() {
        refreshPreviewOnly()
        PmlAppWidgetProvider.updateAllWidgets(context)
        WidgetRealtimeService.syncServiceState(context)
    }

    fun rebuildAll() {
        pinnedHeader.removeAllViews()
        content.removeAllViews()
        val pal = UiHelper.palette(context)
        val p = prefs()

        // Pinned Header Row: Xem trước + Nền máy + Refresh
        val topRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, UiHelper.dp(context, 6f))
        }
        topRow.addView(TextView(context).apply {
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            text = "Xem trước"
            setTextColor(pal.textPrimary)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f)
            setTypeface(typeface, Typeface.BOLD)
        })
        btnWallpaper = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(UiHelper.dp(context, 10f), UiHelper.dp(context, 4f), UiHelper.dp(context, 10f), UiHelper.dp(context, 4f))
            setOnClickListener {
                wallpaperIndex = (wallpaperIndex + 1) % 5
                updateWallpaperButton()
                refreshPreviewOnly()
            }
        }
        updateWallpaperButton()
        topRow.addView(btnWallpaper)

        topRow.addView(TextView(context).apply {
            text = "↻"
            setTextColor(pal.textPrimary)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 19f)
            setPadding(UiHelper.dp(context, 10f), UiHelper.dp(context, 2f), UiHelper.dp(context, 4f), UiHelper.dp(context, 2f))
            setOnClickListener { onRefreshAllClicked() }
        })
        pinnedHeader.addView(topRow)

        // Pinned Live Preview Frame (stays visible while scrolling controls below!)
        previewBackdrop = FrameLayout(context).apply {
            val pad = UiHelper.dp(context, 11f)
            setPadding(pad, pad, pad, pad)
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                UiHelper.dp(context, 212f)
            )
        }
        previewHolder = FrameLayout(context).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        }
        previewBackdrop!!.addView(previewHolder)
        pinnedHeader.addView(previewBackdrop)
        refreshPreviewOnly()

        // Action CTA button: Thêm / Thay thế Widget
        tvPinBtn = TextView(context).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = UiHelper.dp(context, 9f) }
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            setTypeface(typeface, Typeface.BOLD)
            setPadding(0, UiHelper.dp(context, 11f), 0, UiHelper.dp(context, 11f))
            background = UiHelper.gradientBox(
                intArrayOf(Color.parseColor("#0EA5E9"), Color.parseColor("#6366F1")),
                UiHelper.dp(context, 14f)
            )
            setOnClickListener { onPinOrReplaceClicked() }
        }
        updatePinButton()
        pinnedHeader.addView(tvPinBtn)

        // Kiểu Widget Section: 1-tap visual Gallery header + 2-column vertical chip grid
        val styleHead = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, UiHelper.dp(context, 8f), 0, UiHelper.dp(context, 8f))
        }
        styleHead.addView(TextView(context).apply {
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            text = "Kiểu Widget (${styles.size})"
            setTextColor(pal.textPrimary)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            setTypeface(typeface, Typeface.BOLD)
        })
        styleHead.addView(TextView(context).apply {
            text = "Xem tất cả mẫu ⊞"
            setTextColor(pal.accent)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
            setTypeface(typeface, Typeface.BOLD)
            setPadding(UiHelper.dp(context, 10f), UiHelper.dp(context, 5f), UiHelper.dp(context, 10f), UiHelper.dp(context, 5f))
            background = UiHelper.roundedBox(pal.selectedBg, UiHelper.dp(context, 12f), pal.cardBorder, 1)
            setOnClickListener { showStyleGalleryDialog(pal) }
        })
        content.addView(styleHead)

        styleCardsHolder = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        content.addView(styleCardsHolder)
        rebuildStyleCards(pal)

        // Diện mạo Segmented Control
        content.addView(UiHelper.sectionTitle(context, "Diện mạo", pal))
        val appValues = listOf("light" to "Chuẩn sáng", "dark" to "Chuẩn tối", "liquidGlass" to "Liquid Glass")
        content.addView(buildSegmentedRow(appValues, p.getString("cfg_appearance", "liquidGlass") ?: "liquidGlass", pal) { chosen ->
            p.edit().putString("cfg_appearance", chosen).apply()
            opacityRow?.visibility = if (chosen == "liquidGlass") View.VISIBLE else View.GONE
            syncWidgets()
        })

        // Sliders Card
        val slidersCard = UiHelper.cardContainer(context, pal, 12f).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = UiHelper.dp(context, 12f) }
        }

        opacityRow = sliderRow(
            label = "Độ mờ kính",
            min = 0,
            max = 100,
            initial = SystemStatsHelper.readIntSafe(p.all["cfg_glassOpacity"], 42),
            suffix = "%",
            pal = pal
        ) { valInt ->
            p.edit().putInt("cfg_glassOpacity", valInt).apply()
            syncWidgets()
        }.also {
            it.visibility = if ((p.getString("cfg_appearance", "liquidGlass") ?: "liquidGlass") == "liquidGlass") {
                View.VISIBLE
            } else View.GONE
            slidersCard.addView(it)
        }

        slidersCard.addView(
            sliderRow(
                label = "Bo góc",
                min = 8,
                max = 36,
                initial = SystemStatsHelper.readIntSafe(p.all["cfg_cornerRadius"], 24),
                suffix = " dp",
                pal = pal
            ) { valInt ->
                p.edit().putInt("cfg_cornerRadius", valInt).apply()
                syncWidgets()
            }
        )

        val initScale = (SystemStatsHelper.readDoubleSafe(p.all["cfg_clockScale"], 1.0) * 100).toInt().coerceIn(80, 130)
        slidersCard.addView(
            sliderRow(
                label = "Cỡ đồng hồ",
                min = 80,
                max = 130,
                initial = initScale,
                suffix = "%",
                pal = pal
            ) { valInt ->
                p.edit().putFloat("cfg_clockScale", valInt / 100f).apply()
                syncWidgets()
            }
        )
        content.addView(slidersCard)

        // Colors Card (Màu nền & Màu chữ + Rainbow picker)
        colorRowsHolder = UiHelper.cardContainer(context, pal, 12f).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { topMargin = UiHelper.dp(context, 12f) }
        }
        content.addView(colorRowsHolder)
        rebuildColorRows(pal)

        // Options Card (Dải 7 ngày + Switches)
        content.addView(UiHelper.sectionTitle(context, "Hiển thị & Tương tác", pal))
        val optsCard = UiHelper.cardContainer(context, pal, 8f)

        val weekHeader = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(UiHelper.dp(context, 6f), UiHelper.dp(context, 4f), UiHelper.dp(context, 6f), UiHelper.dp(context, 8f))
            addView(TextView(context).apply {
                text = "Dải 7 ngày"
                setTextColor(pal.textPrimary)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                setTypeface(typeface, Typeface.BOLD)
                setPadding(0, 0, 0, UiHelper.dp(context, 6f))
            })
        }
        weekHeader.addView(
            buildSegmentedRow(
                listOf("calendar" to "Lịch tuần", "forecast" to "Thời tiết"),
                p.getString("cfg_weekRowMode", "calendar") ?: "calendar",
                pal
            ) { mode ->
                p.edit().putString("cfg_weekRowMode", mode).apply()
                syncWidgets()
            }
        )
        optsCard.addView(weekHeader)

        val toggles = listOf(
            Triple("cfg_showSeconds", "Hiện giây", false),
            Triple("cfg_showLunar", "Hiện Âm lịch", true),
            Triple("cfg_showWeather", "Hiện Thời tiết", true),
            Triple("cfg_showBattery", "Hiện Pin", true),
            Triple("cfg_showTemp", "Hiện Nhiệt độ", true),
            Triple("cfg_showRam", "Hiện RAM", true),
            Triple("cfg_showStorage", "Hiện Bộ nhớ", true),
            Triple("cfg_tapToOpen", "Chạm Widget để mở app", true)
        )
        for ((key, title, def) in toggles) {
            optsCard.addView(UiHelper.hairlineDivider(context, pal))
            optsCard.addView(switchRow(title, p.getBoolean(key, def), pal) { checked ->
                p.edit().putBoolean(key, checked).apply()
                syncWidgets()
            })
        }
        content.addView(optsCard)
    }

    private fun updateWallpaperButton() {
        val btn = btnWallpaper ?: return
        val pal = UiHelper.palette(context)
        btn.removeAllViews()
        if (wallpaperIndex == 0 && wallpaperColors.isNotEmpty()) {
            for (c in wallpaperColors.take(3)) {
                btn.addView(View(context).apply {
                    val s = UiHelper.dp(context, 10f)
                    layoutParams = LinearLayout.LayoutParams(s, s).apply { marginEnd = UiHelper.dp(context, 3f) }
                    background = UiHelper.roundedBox(c, s / 2, Color.WHITE, UiHelper.dp(context, 1f))
                })
            }
        }
        btn.addView(TextView(context).apply {
            text = if (wallpaperIndex == 0) {
                if (wallpaperColors.isNotEmpty()) " Nền máy" else "Đổi nền"
            } else {
                "Nền $wallpaperIndex"
            }
            setTextColor(pal.accent)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
            setTypeface(typeface, Typeface.BOLD)
        })
    }

    private fun updatePinButton() {
        val btn = tvPinBtn ?: return
        btn.text = if (hasPinnedWidget) "↻  Thay thế Widget hiện có" else "+  Thêm Widget"
    }

    private fun rebuildStyleCards(pal: AppPalette) {
        val holder = styleCardsHolder ?: return
        holder.removeAllViews()
        val current = prefs().getString("cfg_layoutStyle", "systemStats") ?: "systemStats"

        val totalSlots = styles.size + 1 // 11 styles + 1 Gallery button = 12 balanced 2-col tiles
        for (rowIdx in 0 until totalSlots step 2) {
            val row = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = UiHelper.dp(context, 7f) }
            }
            for (col in 0..1) {
                val idx = rowIdx + col
                val isLeft = col == 0
                if (idx < styles.size) {
                    val spec = styles[idx]
                    val selected = current == spec.key
                    val chip = LinearLayout(context).apply {
                        orientation = LinearLayout.HORIZONTAL
                        gravity = Gravity.CENTER_VERTICAL
                        layoutParams = LinearLayout.LayoutParams(
                            0,
                            LinearLayout.LayoutParams.WRAP_CONTENT,
                            1f
                        ).apply { if (isLeft) marginEnd = UiHelper.dp(context, 7f) }
                        setPadding(UiHelper.dp(context, 11f), UiHelper.dp(context, 9f), UiHelper.dp(context, 10f), UiHelper.dp(context, 9f))
                        background = UiHelper.roundedBox(
                            fillColor = if (selected) pal.selectedBg else pal.cardBg,
                            radiusPx = UiHelper.dp(context, 14f),
                            strokeColor = if (selected) pal.selectedBorder else pal.cardBorder,
                            strokePx = UiHelper.dp(context, if (selected) 2f else 1f)
                        )
                        setOnClickListener {
                            prefs().edit().putString("cfg_layoutStyle", spec.key).apply()
                            rebuildStyleCards(pal)
                            syncWidgets()
                        }
                    }
                    chip.addView(TextView(context).apply {
                        layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                        text = spec.title
                        maxLines = 1
                        ellipsize = TextUtils.TruncateAt.END
                        setTextColor(if (selected) pal.accent else pal.textPrimary)
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                        setTypeface(typeface, if (selected) Typeface.BOLD else Typeface.NORMAL)
                    })
                    if (selected) {
                        chip.addView(TextView(context).apply {
                            text = "✓"
                            setTextColor(pal.accent)
                            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                            setTypeface(typeface, Typeface.BOLD)
                        })
                    }
                    row.addView(chip)
                } else {
                    val galleryTile = LinearLayout(context).apply {
                        orientation = LinearLayout.HORIZONTAL
                        gravity = Gravity.CENTER
                        layoutParams = LinearLayout.LayoutParams(
                            0,
                            LinearLayout.LayoutParams.WRAP_CONTENT,
                            1f
                        )
                        setPadding(UiHelper.dp(context, 10f), UiHelper.dp(context, 9f), UiHelper.dp(context, 10f), UiHelper.dp(context, 9f))
                        background = UiHelper.roundedBox(
                            fillColor = pal.selectedBg,
                            radiusPx = UiHelper.dp(context, 14f),
                            strokeColor = pal.accent,
                            strokePx = UiHelper.dp(context, 1.2f)
                        )
                        setOnClickListener { showStyleGalleryDialog(pal) }
                    }
                    galleryTile.addView(TextView(context).apply {
                        text = "⊞  Thư viện ảnh"
                        maxLines = 1
                        setTextColor(pal.accent)
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                        setTypeface(typeface, Typeface.BOLD)
                    })
                    row.addView(galleryTile)
                }
            }
            holder.addView(row)
        }
    }

    private fun showStyleGalleryDialog(pal: AppPalette) {
        val dlg = Dialog(context)
        dlg.requestWindowFeature(Window.FEATURE_NO_TITLE)
        dlg.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))

        val outer = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            val pad = UiHelper.dp(context, 16f)
            setPadding(pad, UiHelper.dp(context, 14f), pad, pad)
            val outerBg = if (pal.isDark) Color.parseColor("#0F172A") else Color.parseColor("#F8FAFC")
            background = UiHelper.roundedBox(outerBg, UiHelper.dp(context, 24f), pal.cardBorder, 1)
        }

        val header = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, 0, 0, UiHelper.dp(context, 10f))
        }
        header.addView(TextView(context).apply {
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            text = "Chọn kiểu Widget (${styles.size})"
            setTextColor(pal.textPrimary)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f)
            setTypeface(typeface, Typeface.BOLD)
        })
        header.addView(TextView(context).apply {
            text = "Đóng"
            setTextColor(pal.accent)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
            setTypeface(typeface, Typeface.BOLD)
            setPadding(UiHelper.dp(context, 10f), UiHelper.dp(context, 4f), UiHelper.dp(context, 4f), UiHelper.dp(context, 4f))
            setOnClickListener { dlg.dismiss() }
        })
        outer.addView(header)

        val current = prefs().getString("cfg_layoutStyle", "systemStats") ?: "systemStats"
        val gradColors = resolveBackdropColors(wallpaperIndex)
        val opts = Bundle().apply {
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 320)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 320)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 185)
            putInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 185)
        }

        val scroll = ScrollView(context).apply {
            isVerticalScrollBarEnabled = true
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                (context.resources.displayMetrics.heightPixels * 0.72f).toInt()
            )
        }
        val list = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }

        for (spec in styles) {
            val selected = current == spec.key
            val card = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply { bottomMargin = UiHelper.dp(context, 12f) }
                val pad = UiHelper.dp(context, 10f)
                setPadding(pad, pad, pad, pad)
                background = UiHelper.roundedBox(
                    fillColor = if (selected) pal.selectedBg else pal.cardBg,
                    radiusPx = UiHelper.dp(context, 18f),
                    strokeColor = if (selected) pal.accent else pal.cardBorder,
                    strokePx = UiHelper.dp(context, if (selected) 2.2f else 1f)
                )
                setOnClickListener {
                    prefs().edit().putString("cfg_layoutStyle", spec.key).apply()
                    rebuildStyleCards(pal)
                    syncWidgets()
                    dlg.dismiss()
                }
            }

            val titleRow = LinearLayout(context).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(UiHelper.dp(context, 4f), 0, UiHelper.dp(context, 4f), UiHelper.dp(context, 6f))
            }
            val titleCol = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            }
            titleCol.addView(TextView(context).apply {
                text = spec.title
                setTextColor(if (selected) pal.accent else pal.textPrimary)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f)
                setTypeface(typeface, Typeface.BOLD)
            })
            titleCol.addView(TextView(context).apply {
                text = spec.subtitle
                setTextColor(pal.textSecondary)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
                maxLines = 1
                ellipsize = TextUtils.TruncateAt.END
            })
            titleRow.addView(titleCol)
            titleRow.addView(TextView(context).apply {
                text = if (selected) "Đang chọn ✓" else "Chọn"
                setTextColor(if (selected) Color.WHITE else pal.accent)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
                setTypeface(typeface, Typeface.BOLD)
                setPadding(UiHelper.dp(context, 10f), UiHelper.dp(context, 4f), UiHelper.dp(context, 10f), UiHelper.dp(context, 4f))
                background = UiHelper.roundedBox(
                    if (selected) pal.accent else pal.selectedBg,
                    UiHelper.dp(context, 10f)
                )
            })
            card.addView(titleRow)

            // Live rendered miniature widget preview
            val previewFrame = FrameLayout(context).apply {
                layoutParams = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    UiHelper.dp(context, 212f)
                )
                val p = UiHelper.dp(context, 9f)
                setPadding(p, p, p, p)
                background = UiHelper.gradientBox(gradColors, UiHelper.dp(context, 16f))
            }
            try {
                val rv = PmlAppWidgetProvider.buildRemoteViews(context, opts, overrideStyle = spec.key)
                previewFrame.addView(
                    rv.apply(context, previewFrame),
                    FrameLayout.LayoutParams(
                        FrameLayout.LayoutParams.MATCH_PARENT,
                        FrameLayout.LayoutParams.MATCH_PARENT
                    )
                )
            } catch (_: Exception) {
            }
            card.addView(previewFrame)
            list.addView(card)
        }

        scroll.addView(list)
        outer.addView(scroll)
        dlg.setContentView(outer)
        val dm = context.resources.displayMetrics
        dlg.window?.setLayout((dm.widthPixels * 0.94f).toInt(), LinearLayout.LayoutParams.WRAP_CONTENT)
        dlg.show()
    }

    private fun rebuildColorRows(pal: AppPalette) {
        val holder = colorRowsHolder ?: return
        holder.removeAllViews()
        val p = prefs()
        val curBg = SystemStatsHelper.readIntSafe(p.all["cfg_customBgColor"], 0)
        val curTxt = SystemStatsHelper.readIntSafe(p.all["cfg_customTextColor"], 0)

        holder.addView(colorPresetRow("Màu nền", bgPresets, curBg, pal, onPick = { col ->
            p.edit().putInt("cfg_customBgColor", col).apply()
            rebuildColorRows(pal)
            syncWidgets()
        }) {
            UiHelper.showColorPickerDialog(context, "Chọn màu nền", curBg) { picked ->
                p.edit().putInt("cfg_customBgColor", picked).apply()
                rebuildColorRows(pal)
                syncWidgets()
            }
        })

        holder.addView(UiHelper.hairlineDivider(context, pal).apply {
            (layoutParams as LinearLayout.LayoutParams).apply {
                topMargin = UiHelper.dp(context, 8f)
                bottomMargin = UiHelper.dp(context, 8f)
            }
        })

        holder.addView(colorPresetRow("Màu chữ", textPresets, curTxt, pal, onPick = { col ->
            p.edit().putInt("cfg_customTextColor", col).apply()
            rebuildColorRows(pal)
            syncWidgets()
        }) {
            UiHelper.showColorPickerDialog(context, "Chọn màu chữ", curTxt) { picked ->
                p.edit().putInt("cfg_customTextColor", picked).apply()
                rebuildColorRows(pal)
                syncWidgets()
            }
        })
    }

    private fun colorPresetRow(
        title: String,
        presets: List<Int>,
        selected: Int,
        pal: AppPalette,
        onPick: (Int) -> Unit,
        onRainbow: () -> Unit
    ): LinearLayout {
        val box = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        box.addView(TextView(context).apply {
            text = title
            setTextColor(pal.textPrimary)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
            setTypeface(typeface, Typeface.BOLD)
            setPadding(0, 0, 0, UiHelper.dp(context, 8f))
        })
        val scroll = HorizontalScrollView(context).apply { isHorizontalScrollBarEnabled = false }
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        val sz = UiHelper.dp(context, 29f)
        val gapEnd = UiHelper.dp(context, 6f)
        // Auto (0) pill button (clean & unmistakable)
        val isAuto = selected == 0
        row.addView(TextView(context).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                sz
            ).apply { marginEnd = gapEnd }
            gravity = Gravity.CENTER
            text = "Mặc định"
            setTextColor(if (isAuto) Color.WHITE else pal.textPrimary)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            setTypeface(typeface, Typeface.BOLD)
            setPadding(UiHelper.dp(context, 10f), 0, UiHelper.dp(context, 10f), 0)
            background = UiHelper.roundedBox(
                fillColor = if (isAuto) pal.accent else pal.selectedBg,
                radiusPx = sz / 2,
                strokeColor = if (isAuto) pal.accent else pal.cardBorder,
                strokePx = 1
            )
            setOnClickListener { onPick(0) }
        })

        // Smooth 7-color Rainbow HSV picker circle placed upfront so it is always visible without scrolling
        val isCustom = selected != 0 && selected !in presets
        val rainbowHalo = FrameLayout(context).apply {
            layoutParams = LinearLayout.LayoutParams(sz, sz).apply { marginEnd = gapEnd }
            val pad = UiHelper.dp(context, 2.5f)
            setPadding(pad, pad, pad, pad)
            background = if (isCustom) {
                UiHelper.roundedBox(Color.TRANSPARENT, sz / 2, pal.accent, UiHelper.dp(context, 2f))
            } else {
                null
            }
            contentDescription = "Chọn màu tùy chỉnh"
            setOnClickListener { onRainbow() }
        }
        rainbowHalo.addView(UiHelper.rainbowCircleView(context, 28f).apply {
            layoutParams = FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
            setOnClickListener { onRainbow() }
        })
        row.addView(rainbowHalo)

        for (c in presets.filter { it != 0 }) {
            val isSel = selected == c
            val lum = (Color.red(c) * 0.299 + Color.green(c) * 0.587 + Color.blue(c) * 0.114)
            val checkColor = if (lum > 185) Color.parseColor("#0F172A") else Color.WHITE

            val halo = FrameLayout(context).apply {
                layoutParams = LinearLayout.LayoutParams(sz, sz).apply { marginEnd = gapEnd }
                val gap = UiHelper.dp(context, 2.5f)
                setPadding(gap, gap, gap, gap)
                background = if (isSel) {
                    UiHelper.roundedBox(Color.TRANSPARENT, sz / 2, pal.accent, UiHelper.dp(context, 2f))
                } else {
                    null
                }
                setOnClickListener { onPick(c) }
            }
            val dot = TextView(context).apply {
                layoutParams = FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.MATCH_PARENT,
                    FrameLayout.LayoutParams.MATCH_PARENT
                )
                gravity = Gravity.CENTER
                text = if (isSel) "✓" else ""
                setTextColor(checkColor)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                setTypeface(typeface, Typeface.BOLD)
                background = UiHelper.roundedBox(
                    fillColor = c,
                    radiusPx = sz / 2,
                    strokeColor = pal.cardBorder,
                    strokePx = UiHelper.dp(context, 1f).coerceAtLeast(1)
                )
            }
            halo.addView(dot)
            row.addView(halo)
        }

        scroll.addView(row)
        box.addView(scroll)
        return box
    }

    private fun buildSegmentedRow(
        items: List<Pair<String, String>>,
        selectedKey: String,
        pal: AppPalette,
        onSelected: (String) -> Unit
    ): LinearLayout {
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(UiHelper.dp(context, 3f), UiHelper.dp(context, 3f), UiHelper.dp(context, 3f), UiHelper.dp(context, 3f))
            background = UiHelper.roundedBox(pal.cardBg, UiHelper.dp(context, 14f), pal.cardBorder, 1)
        }
        fun render(active: String) {
            row.removeAllViews()
            for ((k, label) in items) {
                val isAct = k == active
                row.addView(TextView(context).apply {
                    layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                    gravity = Gravity.CENTER
                    text = label
                    setTextColor(if (isAct) Color.WHITE else pal.textPrimary)
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
                    setTypeface(typeface, Typeface.BOLD)
                    setPadding(UiHelper.dp(context, 4f), UiHelper.dp(context, 8f), UiHelper.dp(context, 4f), UiHelper.dp(context, 8f))
                    background = if (isAct) UiHelper.roundedBox(pal.accent, UiHelper.dp(context, 11f)) else null
                    setOnClickListener {
                        render(k)
                        onSelected(k)
                    }
                })
            }
        }
        render(selectedKey)
        return row
    }

    private fun sliderRow(
        label: String,
        min: Int,
        max: Int,
        initial: Int,
        suffix: String,
        pal: AppPalette,
        onChange: (Int) -> Unit
    ): LinearLayout {
        val box = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, UiHelper.dp(context, 4f), 0, UiHelper.dp(context, 6f))
        }
        val header = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
        val tvLabel = TextView(context).apply {
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            text = label
            setTextColor(pal.textPrimary)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
            setTypeface(typeface, Typeface.BOLD)
        }
        val tvVal = TextView(context).apply {
            text = "$initial$suffix"
            setTextColor(pal.accent)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setTypeface(typeface, Typeface.BOLD)
        }
        header.addView(tvLabel)
        header.addView(tvVal)
        box.addView(header)

        val sb = SeekBar(context).apply {
            this.max = max - min
            progress = (initial - min).coerceIn(0, max - min)
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(seekBar: SeekBar?, p: Int, fromUser: Boolean) {
                    val v = p + min
                    tvVal.text = "$v$suffix"
                    if (fromUser) onChange(v)
                }
                override fun onStartTrackingTouch(seekBar: SeekBar?) {}
                override fun onStopTrackingTouch(seekBar: SeekBar?) {}
            })
        }
        box.addView(sb)
        return box
    }

    private fun switchRow(title: String, initial: Boolean, pal: AppPalette, onToggle: (Boolean) -> Unit): LinearLayout {
        return LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(UiHelper.dp(context, 6f), UiHelper.dp(context, 8f), UiHelper.dp(context, 6f), UiHelper.dp(context, 8f))
            addView(TextView(context).apply {
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                text = title
                setTextColor(pal.textPrimary)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            })
            addView(Switch(context).apply {
                isChecked = initial
                setOnCheckedChangeListener { _, checked -> onToggle(checked) }
            })
        }
    }
}
