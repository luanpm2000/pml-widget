package vn.pml.widget.pml_widget

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.util.TypedValue
import android.view.Gravity
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.util.Locale

class SystemTabView(
    context: Context,
    private val onWeatherIntervalChanged: (String) -> Unit,
    private val onBatteryClick: () -> Unit,
    private val onNotifClick: () -> Unit
) : ScrollView(context) {

    private val content = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        val h = UiHelper.dp(context, 16f)
        setPadding(h, UiHelper.dp(context, 10f), h, UiHelper.dp(context, 24f))
    }

    private lateinit var tvPinVal: TextView
    private lateinit var tvPinSub: TextView
    private lateinit var tvTempVal: TextView
    private lateinit var tvTempSub: TextView
    private lateinit var tvRamVal: TextView
    private lateinit var tvRamSub: TextView
    private lateinit var tvStoVal: TextView
    private lateinit var tvStoSub: TextView
    private lateinit var tvIntervalDesc: TextView
    private val intervalBtns = mutableMapOf<String, TextView>()
    private lateinit var tvBatIcon: TextView
    private lateinit var tvBatSub: TextView
    private lateinit var btnBat: TextView
    private lateinit var tvNotifIcon: TextView
    private lateinit var tvNotifSub: TextView
    private lateinit var btnNotif: TextView

    init {
        isVerticalScrollBarEnabled = false
        addView(content)
        buildLayout()
    }

    private fun buildLayout() {
        val pal = UiHelper.palette(context)
        val prefs = context.getSharedPreferences("HomeWidgetPreferences", Context.MODE_PRIVATE)

        content.addView(UiHelper.sectionTitle(context, "Thông số máy", pal).apply {
            setPadding(0, UiHelper.dp(context, 4f), 0, UiHelper.dp(context, 8f))
        })

        val row1 = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply { bottomMargin = UiHelper.dp(context, 10f) }
        }
        val row2 = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            )
        }

        val cPin = metricCard("● Pin", Color.parseColor("#22C55E"), pal).also { (v, s, card) ->
            tvPinVal = v; tvPinSub = s
            (card.layoutParams as LinearLayout.LayoutParams).marginEnd = UiHelper.dp(context, 10f)
            row1.addView(card)
        }
        metricCard("● Nhiệt độ", Color.parseColor("#F59E0B"), pal).also { (v, s, card) ->
            tvTempVal = v; tvTempSub = s
            row1.addView(card)
        }
        metricCard("● RAM", pal.accent, pal).also { (v, s, card) ->
            tvRamVal = v; tvRamSub = s
            (card.layoutParams as LinearLayout.LayoutParams).marginEnd = UiHelper.dp(context, 10f)
            row2.addView(card)
        }
        metricCard("● Bộ nhớ trống", Color.parseColor("#0EA5E9"), pal).also { (v, s, card) ->
            tvStoVal = v; tvStoSub = s
            row2.addView(card)
        }
        content.addView(row1)
        content.addView(row2)

        content.addView(UiHelper.sectionTitle(context, "Chạy nền & Pin", pal))

        val settingsCard = UiHelper.cardContainer(context, pal, 6f)

        // Weather update interval selector (device metrics remain continuous when screen is on)
        val rtCol = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(UiHelper.dp(context, 10f), UiHelper.dp(context, 10f), UiHelper.dp(context, 10f), UiHelper.dp(context, 12f))
        }
        rtCol.addView(TextView(context).apply {
            text = "Chu kỳ cập nhật thời tiết"
            setTextColor(pal.textPrimary)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            setTypeface(typeface, Typeface.BOLD)
        })
        tvIntervalDesc = TextView(context).apply {
            setTextColor(pal.textSecondary)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            setPadding(0, UiHelper.dp(context, 3f), 0, UiHelper.dp(context, 10f))
        }
        rtCol.addView(tvIntervalDesc)

        val segWrap = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            val pad = UiHelper.dp(context, 3f)
            setPadding(pad, pad, pad, pad)
            background = UiHelper.roundedBox(pal.selectedBg, UiHelper.dp(context, 12f), pal.cardBorder, 1)
        }
        intervalBtns.clear()
        val modes = listOf("30m" to "30 phút", "60m" to "1 tiếng", "120m" to "2 tiếng")
        for ((key, label) in modes) {
            val btn = TextView(context).apply {
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                gravity = Gravity.CENTER
                text = label
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                setPadding(0, UiHelper.dp(context, 8f), 0, UiHelper.dp(context, 8f))
                setOnClickListener {
                    applyIntervalVisuals(key, pal)
                    onWeatherIntervalChanged(key)
                }
            }
            intervalBtns[key] = btn
            segWrap.addView(btn)
        }
        rtCol.addView(segWrap)
        settingsCard.addView(rtCol)
        settingsCard.addView(UiHelper.hairlineDivider(context, pal))

        // Battery optimization row
        val batRefs = buildActionRow(
            title = "Không giới hạn pin",
            pal = pal,
            onAction = onBatteryClick
        )
        tvBatIcon = batRefs.icon; tvBatSub = batRefs.sub; btnBat = batRefs.btn
        settingsCard.addView(batRefs.row)
        settingsCard.addView(UiHelper.hairlineDivider(context, pal))

        // Notification permission row
        val notifRefs = buildActionRow(
            title = "Thông báo",
            pal = pal,
            onAction = onNotifClick
        )
        tvNotifIcon = notifRefs.icon; tvNotifSub = notifRefs.sub; btnNotif = notifRefs.btn
        settingsCard.addView(notifRefs.row)

        content.addView(settingsCard)

        // Version & App Info card
        content.addView(UiHelper.sectionTitle(context, "Phiên bản & Thông tin", pal))
        val infoCard = UiHelper.cardContainer(context, pal, 14f)
        val verName = try {
            context.packageManager.getPackageInfo(context.packageName, 0).versionName ?: "1.0"
        } catch (_: Exception) {
            "1.0"
        }
        infoCard.addView(TextView(context).apply {
            text = "PML Widget v$verName"
            setTextColor(pal.textPrimary)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f)
            setTypeface(typeface, Typeface.BOLD)
        })
        infoCard.addView(TextView(context).apply {
            text = "17 kiểu Widget + Icon Lịch 1x1 · Lịch Âm UTC+7 · Không quảng cáo · Siêu nhẹ & Tiết kiệm pin"
            setTextColor(pal.textSecondary)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
            setPadding(0, UiHelper.dp(context, 4f), 0, 0)
        })
        content.addView(infoCard)

        updateMetrics(false, false)
    }

    fun updateMetrics(isBatteryUnrestricted: Boolean, isNotificationGranted: Boolean) {
        val s = SystemStatsHelper.readStats(context)
        val pal = UiHelper.palette(context)
        applyIntervalVisuals(WidgetRefreshJobService.weatherMode(context), pal)

        tvPinVal.text = "${s.batteryLevel}%"
        tvPinSub.text = when {
            s.isCharging -> "Đang sạc"
            s.batteryLevel <= 20 -> "Pin yếu"
            else -> "Ổn định"
        }

        tvTempVal.text = String.format(Locale.US, "%.1f°C", s.batteryTempC)
        tvTempSub.text = if (s.batteryTempC >= 41.0) "Máy nóng" else "Bình thường"

        tvRamVal.text = String.format(Locale.US, "%.1f GB", s.ramUsedGb)
        tvRamSub.text = String.format(Locale.US, "Tổng %.0f GB", s.ramTotalGb)

        tvStoVal.text = String.format(Locale.US, "%.0f GB", s.storageFreeGb)
        tvStoSub.text = String.format(Locale.US, "Tổng %.0f GB", s.storageTotalGb)

        val okGreen = Color.parseColor("#16A34A")
        val warnOrange = Color.parseColor("#EA580C")

        tvBatIcon.text = if (isBatteryUnrestricted) "✓" else "!"
        tvBatIcon.setTextColor(if (isBatteryUnrestricted) okGreen else warnOrange)
        tvBatSub.text = if (isBatteryUnrestricted) {
            "Đã cho phép chạy nền."
        } else {
            "Giúp Widget không bị hệ thống đóng."
        }
        btnBat.text = if (isBatteryUnrestricted) "Kiểm tra" else "Bật"

        tvNotifIcon.text = if (isNotificationGranted) "✓" else "!"
        tvNotifIcon.setTextColor(if (isNotificationGranted) okGreen else warnOrange)
        tvNotifSub.text = if (isNotificationGranted) {
            "Đã bật quyền thông báo & nhắc lịch."
        } else {
            "Chạm Cấp quyền để bật nhắc lịch & dịch vụ nền."
        }
        btnNotif.text = if (isNotificationGranted) "Kiểm tra" else "Cấp quyền"
    }

    private fun applyIntervalVisuals(mode: String, pal: AppPalette) {
        for ((key, btn) in intervalBtns) {
            val active = key == mode
            btn.setTextColor(if (active) Color.WHITE else pal.textSecondary)
            btn.setTypeface(btn.typeface, if (active) Typeface.BOLD else Typeface.NORMAL)
            btn.background = if (active) UiHelper.roundedBox(pal.accent, UiHelper.dp(context, 9f)) else null
        }
        tvIntervalDesc.text = when (mode) {
            "60m" -> "Thời tiết làm mới mỗi 1 tiếng để tiết kiệm pin & mạng. Pin, Nhiệt độ, RAM & Đồng hồ vẫn cập nhật liên tục khi sáng màn hình."
            "120m" -> "Thời tiết làm mới mỗi 2 tiếng (siêu tiết kiệm). Pin, Nhiệt độ, RAM & Đồng hồ vẫn cập nhật liên tục khi sáng màn hình."
            else -> "Thời tiết làm mới mỗi 30 phút (khuyên dùng). Pin, Nhiệt độ, RAM & Đồng hồ vẫn cập nhật liên tục khi sáng màn hình."
        }
    }

    private fun metricCard(
        title: String,
        accent: Int,
        pal: AppPalette
    ): Triple<TextView, TextView, LinearLayout> {
        val card = LinearLayout(context).apply {
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            orientation = LinearLayout.VERTICAL
            val pad = UiHelper.dp(context, 13f)
            setPadding(pad, pad, pad, pad)
            background = UiHelper.roundedBox(pal.cardBg, UiHelper.dp(context, 18f), pal.cardBorder, 1)
        }
        card.addView(TextView(context).apply {
            text = title
            setTextColor(accent)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12.5f)
            setTypeface(typeface, Typeface.BOLD)
        })
        val valView = TextView(context).apply {
            text = "--"
            setTextColor(pal.textPrimary)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 21f)
            setTypeface(typeface, Typeface.BOLD)
            setPadding(0, UiHelper.dp(context, 4f), 0, UiHelper.dp(context, 2f))
        }
        val subView = TextView(context).apply {
            text = "--"
            setTextColor(pal.textSecondary)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
        }
        card.addView(valView)
        card.addView(subView)
        return Triple(valView, subView, card)
    }

    private data class ActionRowRefs(val icon: TextView, val sub: TextView, val btn: TextView, val row: LinearLayout)

    private fun buildActionRow(title: String, pal: AppPalette, onAction: () -> Unit): ActionRowRefs {
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(UiHelper.dp(context, 10f), UiHelper.dp(context, 10f), UiHelper.dp(context, 10f), UiHelper.dp(context, 10f))
        }
        val ic = TextView(context).apply {
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f)
            setTypeface(typeface, Typeface.BOLD)
            setPadding(UiHelper.dp(context, 4f), 0, UiHelper.dp(context, 12f), 0)
        }
        val textCol = LinearLayout(context).apply {
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f).apply {
                marginEnd = UiHelper.dp(context, 8f)
            }
            orientation = LinearLayout.VERTICAL
            addView(TextView(context).apply {
                text = title
                setTextColor(pal.textPrimary)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
                setTypeface(typeface, Typeface.BOLD)
            })
        }
        val sub = TextView(context).apply {
            setTextColor(pal.textSecondary)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
        }
        textCol.addView(sub)

        val btn = TextView(context).apply {
            setTextColor(pal.accent)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
            setTypeface(typeface, Typeface.BOLD)
            setPadding(UiHelper.dp(context, 14f), UiHelper.dp(context, 8f), UiHelper.dp(context, 14f), UiHelper.dp(context, 8f))
            background = UiHelper.roundedBox(pal.selectedBg, UiHelper.dp(context, 12f))
            setOnClickListener { onAction() }
        }
        row.addView(ic)
        row.addView(textCol)
        row.addView(btn)
        return ActionRowRefs(ic, sub, btn, row)
    }
}
