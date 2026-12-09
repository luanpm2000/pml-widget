package vn.pml.widget.pml_widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.util.TypedValue
import android.view.View
import android.widget.RemoteViews
import es.antonborri.home_widget.HomeWidgetLaunchIntent
import org.json.JSONArray
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class PmlAppWidgetProvider : AppWidgetProvider() {

    companion object {
        const val ACTION_REFRESH_WIDGET = "vn.pml.widget.ACTION_REFRESH_WIDGET"

        fun updateAllWidgets(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val component = ComponentName(context, PmlAppWidgetProvider::class.java)
            val ids = manager.getAppWidgetIds(component)
            if (ids.isEmpty()) return
            for (id in ids) {
                val options = manager.getAppWidgetOptions(id)
                val views = buildRemoteViews(context, options)
                manager.updateAppWidget(id, views)
            }
        }

        fun scheduleMidnightRefresh(context: Context) {
            val am = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val cal = Calendar.getInstance().apply {
                add(Calendar.DAY_OF_YEAR, 1)
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 3)
                set(Calendar.MILLISECOND, 0)
            }
            val intent = Intent(context, PmlAppWidgetProvider::class.java).apply {
                action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
            }
            val pi = PendingIntent.getBroadcast(
                context,
                9001,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            am.set(AlarmManager.RTC, cal.timeInMillis, pi)
        }

        private fun buildRemoteViews(context: Context, options: Bundle?): RemoteViews {
            val prefs = context.getSharedPreferences("HomeWidgetPreferences", Context.MODE_PRIVATE)
            val layoutStyle = prefs.getString("cfg_layoutStyle", "systemStats") ?: "systemStats"
            val appearance = prefs.getString("cfg_appearance", "liquidGlass") ?: "liquidGlass"
            val glassOpacity = SystemStatsHelper.readIntSafe(prefs.all["cfg_glassOpacity"], 42)
            val cornerRadius = SystemStatsHelper.readIntSafe(prefs.all["cfg_cornerRadius"], 24)
            val clockScale = SystemStatsHelper.readDoubleSafe(prefs.all["cfg_clockScale"], 1.0)
                .coerceIn(0.8, 1.3).toFloat()

            val showSeconds = prefs.getBoolean("cfg_showSeconds", false)
            val showLunar = prefs.getBoolean("cfg_showLunar", true)
            val showWeather = prefs.getBoolean("cfg_showWeather", true)
            val showBattery = prefs.getBoolean("cfg_showBattery", true)
            val showTemp = prefs.getBoolean("cfg_showTemp", true)
            val showRam = prefs.getBoolean("cfg_showRam", true)
            val showStorage = prefs.getBoolean("cfg_showStorage", true)
            val tapToOpen = prefs.getBoolean("cfg_tapToOpen", true)
            val brandText = prefs.getString("cfg_brandText", "PML Widget")?.ifBlank { "PML Widget" } ?: "PML Widget"
            val customBgColor = SystemStatsHelper.readIntSafe(prefs.all["cfg_customBgColor"], 0)
            val customTextColor = SystemStatsHelper.readIntSafe(prefs.all["cfg_customTextColor"], 0)
            val weekRowMode = prefs.getString("cfg_weekRowMode", "calendar") ?: "calendar"

            val weatherLoc = prefs.getString("weather_location", "Hà Nội") ?: "Hà Nội"
            val weatherTemp = prefs.getString("weather_temp", "25°") ?: "25°"
            val weatherCond = prefs.getString("weather_condition", "Có mây") ?: "Có mây"
            val weatherCode = SystemStatsHelper.readIntSafe(prefs.all["weather_code"], 2)
            val weatherDailyJson = prefs.getString("weather_daily_json", "[]") ?: "[]"

            val layoutRes = when (layoutStyle) {
                "classic" -> R.layout.widget_layout_classic
                "simple" -> R.layout.widget_layout_simple
                "combined" -> R.layout.widget_layout_combined
                "htcPro" -> R.layout.widget_layout_htc
                else -> R.layout.widget_layout_system
            }

            val views = RemoteViews(context.packageName, layoutRes)
            val density = context.resources.displayMetrics.density

            // Tính kích thước thật của widget trên màn hình chính để vẽ Bitmap đúng tỷ lệ 1:1
            val minWdp = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 320)?.takeIf { it > 0 } ?: 320
            val maxHdp = options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 180)?.takeIf { it > 0 } ?: 180
            val widgetWPx = (minWdp * density).toInt().coerceIn(320, 1400)
            val widgetHPx = (maxHdp * density).toInt().coerceIn(180, 900)

            val isNightMode = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                Configuration.UI_MODE_NIGHT_YES
            val isLight = appearance == "light"

            val textColor = when {
                customTextColor != 0 -> customTextColor
                isLight -> Color.parseColor("#0F172A")
                else -> Color.WHITE
            }
            val subTextColor = Color.argb(
                215,
                Color.red(textColor),
                Color.green(textColor),
                Color.blue(textColor)
            )
            val accentColor = if (isLight) Color.parseColor("#2563EB") else Color.parseColor("#38BDF8")

            val bgBitmap = WidgetGraphicsHelper.createBackgroundBitmap(
                widthPx = widgetWPx,
                heightPx = widgetHPx,
                appearance = appearance,
                glassOpacity = glassOpacity,
                cornerRadiusPx = cornerRadius * density,
                customBgColor = customBgColor,
                isNightFallback = isNightMode
            )
            views.setImageViewBitmap(R.id.widget_bg_image, bgBitmap)

            val now = Calendar.getInstance()
            val isDayNow = now.get(Calendar.HOUR_OF_DAY) in 6..18
            val timeFormat = if (showSeconds) "HH:mm:ss" else "HH:mm"
            val timeStr = SimpleDateFormat(timeFormat, Locale.getDefault()).format(now.time)
            val hourStr = SimpleDateFormat("HH", Locale.getDefault()).format(now.time)
            val minStr = SimpleDateFormat("mm", Locale.getDefault()).format(now.time)

            val dayNum = now.get(Calendar.DAY_OF_MONTH)
            val monthNum = now.get(Calendar.MONTH) + 1
            val weekdayStr = LunarCalendarHelper.weekdayName(now)
            val lunar = LunarCalendarHelper.solarToLunar(now)
            val dayCanChi = LunarCalendarHelper.getDayCanChi(lunar.julianDay)
            val stats = SystemStatsHelper.readStats(context)

            val weatherIconSize = (48 * density).toInt()
            val weatherIconBmp = WidgetGraphicsHelper.createWeatherIconBitmap(
                wmoCode = weatherCode,
                isDay = isDayNow,
                sizePx = weatherIconSize
            )

            when (layoutStyle) {
                "classic" -> {
                    views.setTextViewText(R.id.tv_clock, timeStr)
                    views.setTextViewTextSize(R.id.tv_clock, TypedValue.COMPLEX_UNIT_SP, 40f * clockScale)
                    views.setTextColor(R.id.tv_clock, textColor)

                    views.setTextViewText(R.id.tv_date, "$weekdayStr, $dayNum tháng $monthNum")
                    views.setTextColor(R.id.tv_date, textColor)

                    views.setViewVisibility(R.id.tv_lunar, if (showLunar) View.VISIBLE else View.GONE)
                    views.setTextViewText(R.id.tv_lunar, "Âm lịch: ${lunar.shortLabel()} · $dayCanChi")
                    views.setTextColor(R.id.tv_lunar, subTextColor)

                    views.setViewVisibility(R.id.area_weather, if (showWeather) View.VISIBLE else View.GONE)
                    views.setTextViewText(R.id.tv_brand, "● $brandText")
                    views.setTextColor(R.id.tv_brand, subTextColor)
                    views.setTextViewText(R.id.tv_weather_temp, weatherTemp)
                    views.setTextColor(R.id.tv_weather_temp, textColor)

                    views.setImageViewBitmap(
                        R.id.iv_weather_card_bg,
                        WidgetGraphicsHelper.createGlassCardBitmap(
                            (160 * density).toInt(), (56 * density).toInt(), isLight, 14f * density
                        )
                    )
                    views.setImageViewBitmap(R.id.iv_weather_icon, weatherIconBmp)
                    views.setTextViewText(R.id.tv_weather_desc, weatherCond)
                    views.setTextColor(R.id.tv_weather_desc, textColor)
                    views.setTextViewText(R.id.tv_location, "📍 $weatherLoc")
                    views.setTextColor(R.id.tv_location, subTextColor)

                    val cardW = (170 * density).toInt()
                    val cardH = (48 * density).toInt()
                    views.setViewVisibility(R.id.iv_stat_battery, if (showBattery) View.VISIBLE else View.GONE)
                    views.setImageViewBitmap(
                        R.id.iv_stat_battery,
                        WidgetGraphicsHelper.createStatCardBitmap(
                            cardW, cardH,
                            if (stats.isCharging) "PIN · SẠC" else "PIN",
                            "${stats.batteryLevel}%",
                            if (stats.isCharging) "⚡" else "",
                            stats.batteryLevel / 100f,
                            Color.parseColor("#22C55E"),
                            isLight, density
                        )
                    )
                    views.setViewVisibility(R.id.iv_stat_temp, if (showTemp) View.VISIBLE else View.GONE)
                    views.setImageViewBitmap(
                        R.id.iv_stat_temp,
                        WidgetGraphicsHelper.createStatCardBitmap(
                            cardW, cardH,
                            "NHIỆT ĐỘ MÁY",
                            String.format(Locale.US, "%.1f°C", stats.batteryTempC),
                            if (stats.batteryTempC >= 40) "Nóng" else "Ổn",
                            ((stats.batteryTempC - 20.0) / 30.0).toFloat(),
                            Color.parseColor("#F59E0B"),
                            isLight, density
                        )
                    )
                }

                "simple" -> {
                    views.setTextViewText(R.id.tv_brand, "● $brandText")
                    views.setTextColor(R.id.tv_brand, accentColor)

                    val dateLabel = if (showLunar) {
                        "$weekdayStr, $dayNum/$monthNum • ÂL ${lunar.shortLabel()}"
                    } else {
                        "$weekdayStr, $dayNum/$monthNum"
                    }
                    views.setTextViewText(R.id.tv_date, dateLabel)
                    views.setTextColor(R.id.tv_date, subTextColor)

                    views.setTextViewText(R.id.tv_clock, timeStr)
                    views.setTextViewTextSize(R.id.tv_clock, TypedValue.COMPLEX_UNIT_SP, 40f * clockScale)
                    views.setTextColor(R.id.tv_clock, textColor)

                    views.setViewVisibility(R.id.area_weather, if (showWeather) View.VISIBLE else View.GONE)
                    views.setImageViewBitmap(R.id.iv_weather_icon, weatherIconBmp)
                    views.setTextViewText(R.id.tv_weather_temp, weatherTemp)
                    views.setTextColor(R.id.tv_weather_temp, textColor)
                    views.setTextViewText(R.id.tv_location, "📍 $weatherLoc")
                    views.setTextColor(R.id.tv_location, subTextColor)

                    populateForecastRow(
                        views = views,
                        dayIds = intArrayOf(R.id.fc_day_0, R.id.fc_day_1, R.id.fc_day_2, R.id.fc_day_3),
                        iconIds = intArrayOf(R.id.fc_icon_0, R.id.fc_icon_1, R.id.fc_icon_2, R.id.fc_icon_3),
                        tempIds = intArrayOf(R.id.fc_temp_0, R.id.fc_temp_1, R.id.fc_temp_2, R.id.fc_temp_3),
                        dailyJson = weatherDailyJson,
                        textColor = textColor,
                        subTextColor = subTextColor,
                        iconSizePx = (24 * density).toInt(),
                        showMinMax = true
                    )
                }

                "combined" -> {
                    views.setImageViewBitmap(
                        R.id.iv_left_card_bg,
                        WidgetGraphicsHelper.createGlassCardBitmap(
                            (100 * density).toInt(), (130 * density).toInt(), isLight, 16f * density
                        )
                    )
                    views.setTextViewText(R.id.tv_clock_hour, hourStr)
                    views.setTextViewTextSize(R.id.tv_clock_hour, TypedValue.COMPLEX_UNIT_SP, 34f * clockScale)
                    views.setTextColor(R.id.tv_clock_hour, textColor)

                    views.setTextViewText(R.id.tv_clock_minute, minStr)
                    views.setTextViewTextSize(R.id.tv_clock_minute, TypedValue.COMPLEX_UNIT_SP, 34f * clockScale)
                    views.setTextColor(R.id.tv_clock_minute, accentColor)

                    views.setViewVisibility(R.id.tv_battery, if (showBattery) View.VISIBLE else View.GONE)
                    views.setTextViewText(
                        R.id.tv_battery,
                        "${if (stats.isCharging) "⚡" else "🔋"} ${stats.batteryLevel}%"
                    )
                    views.setTextColor(R.id.tv_battery, subTextColor)

                    views.setTextViewText(R.id.tv_date, "$weekdayStr, $dayNum/$monthNum")
                    views.setTextColor(R.id.tv_date, textColor)

                    views.setViewVisibility(R.id.tv_lunar, if (showLunar) View.VISIBLE else View.GONE)
                    views.setTextViewText(R.id.tv_lunar, "Âm lịch ${lunar.shortLabel()} · $dayCanChi")
                    views.setTextColor(R.id.tv_lunar, subTextColor)

                    views.setViewVisibility(R.id.iv_weather_icon, if (showWeather) View.VISIBLE else View.GONE)
                    views.setViewVisibility(R.id.tv_weather_temp, if (showWeather) View.VISIBLE else View.GONE)
                    views.setImageViewBitmap(R.id.iv_weather_icon, weatherIconBmp)
                    views.setTextViewText(R.id.tv_weather_temp, weatherTemp)
                    views.setTextColor(R.id.tv_weather_temp, textColor)

                    populateForecastRow(
                        views = views,
                        dayIds = intArrayOf(R.id.fc_day_0, R.id.fc_day_1, R.id.fc_day_2, R.id.fc_day_3),
                        iconIds = intArrayOf(R.id.fc_icon_0, R.id.fc_icon_1, R.id.fc_icon_2, R.id.fc_icon_3),
                        tempIds = intArrayOf(R.id.fc_temp_0, R.id.fc_temp_1, R.id.fc_temp_2, R.id.fc_temp_3),
                        dailyJson = weatherDailyJson,
                        textColor = textColor,
                        subTextColor = subTextColor,
                        iconSizePx = (26 * density).toInt(),
                        showMinMax = false
                    )
                }

                "htcPro" -> {
                    val flipW = (74 * density * clockScale).toInt()
                    val flipH = (76 * density * clockScale).toInt()
                    views.setImageViewBitmap(
                        R.id.iv_flip_hour,
                        WidgetGraphicsHelper.createFlipDigitBitmap(hourStr, flipW, flipH, textColor, isLight, density)
                    )
                    views.setImageViewBitmap(
                        R.id.iv_flip_minute,
                        WidgetGraphicsHelper.createFlipDigitBitmap(minStr, flipW, flipH, textColor, isLight, density)
                    )
                    views.setTextColor(R.id.tv_flip_colon, textColor)

                    views.setViewVisibility(R.id.area_weather, if (showWeather) View.VISIBLE else View.GONE)
                    views.setImageViewBitmap(R.id.iv_weather_icon, weatherIconBmp)
                    views.setTextViewText(R.id.tv_weather_temp, "${weatherTemp}C · $weatherLoc")
                    views.setTextColor(R.id.tv_weather_temp, textColor)

                    val dateLabel = if (showLunar) {
                        "$weekdayStr, $dayNum/$monthNum • ÂL ${lunar.shortLabel()} ($dayCanChi)"
                    } else {
                        "$weekdayStr, $dayNum/$monthNum"
                    }
                    views.setTextViewText(R.id.tv_date, dateLabel)
                    views.setTextColor(R.id.tv_date, textColor)

                    views.setViewVisibility(R.id.tv_battery, if (showBattery) View.VISIBLE else View.GONE)
                    views.setTextViewText(
                        R.id.tv_battery,
                        String.format(
                            Locale.US,
                            "%s %d%% · %.0f°C",
                            if (stats.isCharging) "⚡" else "🔋",
                            stats.batteryLevel,
                            stats.batteryTempC
                        )
                    )
                    views.setTextColor(R.id.tv_battery, accentColor)
                }

                else -> {
                    // Kiểu mới: Thông số hệ thống + đồng hồ lớn + thẻ progress bar + dải 7 ngày
                    views.setTextViewText(R.id.tv_clock, timeStr)
                    val baseClockSp = if (showSeconds) 30f else 38f
                    views.setTextViewTextSize(R.id.tv_clock, TypedValue.COMPLEX_UNIT_SP, baseClockSp * clockScale)
                    views.setTextColor(R.id.tv_clock, textColor)

                    views.setTextViewText(R.id.tv_date, "$weekdayStr, $dayNum tháng $monthNum")
                    views.setTextColor(R.id.tv_date, textColor)

                    views.setViewVisibility(R.id.tv_lunar, if (showLunar) View.VISIBLE else View.GONE)
                    views.setTextViewText(R.id.tv_lunar, "Âm lịch: ${lunar.shortLabel()} · $dayCanChi")
                    views.setTextColor(R.id.tv_lunar, subTextColor)

                    views.setTextViewText(R.id.tv_brand, "● $brandText")
                    views.setTextColor(R.id.tv_brand, subTextColor)

                    views.setViewVisibility(R.id.iv_weather_icon, if (showWeather) View.VISIBLE else View.GONE)
                    views.setViewVisibility(R.id.tv_weather_temp, if (showWeather) View.VISIBLE else View.GONE)
                    views.setViewVisibility(R.id.tv_location, if (showWeather) View.VISIBLE else View.GONE)
                    views.setImageViewBitmap(R.id.iv_weather_icon, weatherIconBmp)
                    views.setTextViewText(R.id.tv_weather_temp, weatherTemp)
                    views.setTextColor(R.id.tv_weather_temp, textColor)
                    views.setTextViewText(R.id.tv_location, weatherLoc)
                    views.setTextColor(R.id.tv_location, subTextColor)

                    val cardW = (112 * density).toInt()
                    val cardH = (56 * density).toInt()

                    views.setViewVisibility(R.id.iv_stat_battery, if (showBattery) View.VISIBLE else View.GONE)
                    views.setImageViewBitmap(
                        R.id.iv_stat_battery,
                        WidgetGraphicsHelper.createStatCardBitmap(
                            cardW, cardH,
                            if (stats.isCharging) "PIN ⚡" else "PIN",
                            "${stats.batteryLevel}%",
                            if (stats.batteryLevel <= 20) "Yếu" else "",
                            stats.batteryLevel / 100f,
                            Color.parseColor("#22C55E"),
                            isLight, density
                        )
                    )

                    views.setViewVisibility(R.id.iv_stat_temp, if (showTemp) View.VISIBLE else View.GONE)
                    views.setImageViewBitmap(
                        R.id.iv_stat_temp,
                        WidgetGraphicsHelper.createStatCardBitmap(
                            cardW, cardH,
                            "NHIỆT ĐỘ",
                            String.format(Locale.US, "%.1f°C", stats.batteryTempC),
                            "",
                            ((stats.batteryTempC - 20.0) / 30.0).toFloat(),
                            Color.parseColor("#F59E0B"),
                            isLight, density
                        )
                    )

                    val ramPct = if (stats.ramTotalGb > 0) (stats.ramUsedGb / stats.ramTotalGb).toFloat() else 0.5f
                    views.setViewVisibility(R.id.iv_stat_ram, if (showRam) View.VISIBLE else View.GONE)
                    views.setImageViewBitmap(
                        R.id.iv_stat_ram,
                        WidgetGraphicsHelper.createStatCardBitmap(
                            cardW, cardH,
                            "RAM",
                            "${(ramPct * 100).toInt()}%",
                            String.format(Locale.US, "%.1f/%.0fG", stats.ramUsedGb, stats.ramTotalGb),
                            ramPct,
                            Color.parseColor("#A855F7"),
                            isLight, density
                        )
                    )

                    val storageUsedPct = if (stats.storageTotalGb > 0) {
                        ((stats.storageTotalGb - stats.storageFreeGb) / stats.storageTotalGb).toFloat()
                    } else 0.4f
                    views.setViewVisibility(R.id.iv_stat_storage, if (showStorage) View.VISIBLE else View.GONE)
                    views.setImageViewBitmap(
                        R.id.iv_stat_storage,
                        WidgetGraphicsHelper.createStatCardBitmap(
                            cardW, cardH,
                            "TRỐNG",
                            String.format(Locale.US, "%.0f GB", stats.storageFreeGb),
                            String.format(Locale.US, "/%.0fG", stats.storageTotalGb),
                            1f - storageUsedPct,
                            Color.parseColor("#38BDF8"),
                            isLight, density
                        )
                    )

                    val weekTextIds = intArrayOf(
                        R.id.week_day_0, R.id.week_day_1, R.id.week_day_2, R.id.week_day_3,
                        R.id.week_day_4, R.id.week_day_5, R.id.week_day_6
                    )
                    val weekBgIds = intArrayOf(
                        R.id.week_bg_0, R.id.week_bg_1, R.id.week_bg_2, R.id.week_bg_3,
                        R.id.week_bg_4, R.id.week_bg_5, R.id.week_bg_6
                    )
                    populateSystemWeekRow(
                        views = views,
                        textIds = weekTextIds,
                        bgIds = weekBgIds,
                        mode = weekRowMode,
                        dailyJson = weatherDailyJson,
                        showLunar = showLunar,
                        textColor = textColor,
                        subTextColor = subTextColor,
                        accentColor = accentColor,
                        isLight = isLight,
                        density = density
                    )
                }
            }

            views.setTextColor(R.id.btn_refresh, subTextColor)

            val refreshIntent = Intent(context, PmlAppWidgetProvider::class.java).apply {
                action = ACTION_REFRESH_WIDGET
            }
            val refreshPi = PendingIntent.getBroadcast(
                context,
                8810,
                refreshIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            views.setOnClickPendingIntent(R.id.btn_refresh, refreshPi)

            if (tapToOpen) {
                fun tabIntent(tab: String): PendingIntent {
                    return HomeWidgetLaunchIntent.getActivity(
                        context,
                        MainActivity::class.java,
                        Uri.parse("pmlwidget://open?tab=$tab")
                    )
                }
                views.setOnClickPendingIntent(R.id.widget_root, tabIntent("widget"))
                when (layoutStyle) {
                    "systemStats" -> {
                        views.setOnClickPendingIntent(R.id.area_clock, tabIntent("calendar"))
                        views.setOnClickPendingIntent(R.id.area_weather, tabIntent("weather"))
                        views.setOnClickPendingIntent(R.id.area_system, tabIntent("system"))
                        views.setOnClickPendingIntent(R.id.area_week, tabIntent("calendar"))
                    }
                    "classic" -> {
                        views.setOnClickPendingIntent(R.id.area_clock, tabIntent("calendar"))
                        views.setOnClickPendingIntent(R.id.area_weather, tabIntent("weather"))
                        views.setOnClickPendingIntent(R.id.area_system, tabIntent("system"))
                    }
                    "simple" -> {
                        views.setOnClickPendingIntent(R.id.area_weather, tabIntent("weather"))
                        views.setOnClickPendingIntent(R.id.tv_date, tabIntent("calendar"))
                        views.setOnClickPendingIntent(R.id.area_forecast, tabIntent("weather"))
                    }
                    "combined" -> {
                        views.setOnClickPendingIntent(R.id.area_clock, tabIntent("system"))
                        views.setOnClickPendingIntent(R.id.tv_date, tabIntent("calendar"))
                        views.setOnClickPendingIntent(R.id.area_forecast, tabIntent("weather"))
                    }
                    "htcPro" -> {
                        views.setOnClickPendingIntent(R.id.area_clock, tabIntent("widget"))
                        views.setOnClickPendingIntent(R.id.area_weather, tabIntent("weather"))
                        views.setOnClickPendingIntent(R.id.tv_date, tabIntent("calendar"))
                        views.setOnClickPendingIntent(R.id.tv_battery, tabIntent("system"))
                    }
                }
            }

            return views
        }

        private fun populateSystemWeekRow(
            views: RemoteViews,
            textIds: IntArray,
            bgIds: IntArray,
            mode: String,
            dailyJson: String,
            showLunar: Boolean,
            textColor: Int,
            subTextColor: Int,
            accentColor: Int,
            isLight: Boolean,
            density: Float
        ) {
            val pillBmp = WidgetGraphicsHelper.createBackgroundBitmap(
                widthPx = (52 * density).toInt(),
                heightPx = (44 * density).toInt(),
                appearance = if (isLight) "light" else "liquidGlass",
                glassOpacity = 70,
                cornerRadiusPx = 11f * density,
                customBgColor = accentColor,
                isNightFallback = false
            )

            if (mode == "forecast") {
                try {
                    val arr = JSONArray(dailyJson)
                    if (arr.length() >= 7) {
                        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                        for (i in 0 until 7) {
                            val item = arr.getJSONObject(i)
                            val dateStr = item.getString("date").take(10)
                            val dCal = Calendar.getInstance().apply {
                                time = sdf.parse(dateStr) ?: time
                            }
                            val wd = LunarCalendarHelper.weekdayShort(dCal)
                            val emoji = SystemStatsHelper.emojiWmo(item.getInt("weatherCode"))
                            val maxT = Math.round(item.getDouble("tempMax"))
                            views.setTextViewText(textIds[i], "$wd\n$emoji\n$maxT°")
                            if (i == 0) {
                                views.setImageViewBitmap(bgIds[i], pillBmp)
                                views.setTextColor(textIds[i], Color.WHITE)
                            } else {
                                views.setImageViewBitmap(bgIds[i], null)
                                views.setTextColor(textIds[i], textColor)
                            }
                        }
                        return
                    }
                } catch (_: Exception) {
                }
            }

            val today = Calendar.getInstance()
            val monday = (today.clone() as Calendar).apply {
                val dow = get(Calendar.DAY_OF_WEEK)
                val diffFromMon = if (dow == Calendar.SUNDAY) 6 else (dow - Calendar.MONDAY)
                add(Calendar.DAY_OF_MONTH, -diffFromMon)
            }
            for (i in 0 until 7) {
                val d = (monday.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, i) }
                val isToday = d.get(Calendar.YEAR) == today.get(Calendar.YEAR) &&
                    d.get(Calendar.DAY_OF_YEAR) == today.get(Calendar.DAY_OF_YEAR)
                val wd = LunarCalendarHelper.weekdayShort(d)
                val dayNum = d.get(Calendar.DAY_OF_MONTH)
                val lunar = LunarCalendarHelper.solarToLunar(d)
                val lunarTxt = if (lunar.day == 1) "${lunar.day}/${lunar.month}" else "${lunar.day}"
                val label = if (showLunar) "$wd\n$dayNum\n$lunarTxt" else "$wd\n$dayNum"
                views.setTextViewText(textIds[i], label)
                if (isToday) {
                    views.setImageViewBitmap(bgIds[i], pillBmp)
                    views.setTextColor(textIds[i], Color.WHITE)
                } else {
                    views.setImageViewBitmap(bgIds[i], null)
                    views.setTextColor(textIds[i], subTextColor)
                }
            }
        }

        private fun populateForecastRow(
            views: RemoteViews,
            dayIds: IntArray,
            iconIds: IntArray,
            tempIds: IntArray,
            dailyJson: String,
            textColor: Int,
            subTextColor: Int,
            iconSizePx: Int,
            showMinMax: Boolean
        ) {
            try {
                val arr = JSONArray(dailyJson)
                val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                for (i in dayIds.indices) {
                    if (i < arr.length()) {
                        val item = arr.getJSONObject(i)
                        val dCal = Calendar.getInstance().apply {
                            time = sdf.parse(item.getString("date").take(10)) ?: time
                        }
                        val wd = LunarCalendarHelper.weekdayShort(dCal)
                        val code = item.getInt("weatherCode")
                        val maxT = Math.round(item.getDouble("tempMax"))
                        val minT = Math.round(item.getDouble("tempMin"))
                        views.setTextViewText(dayIds[i], wd)
                        views.setTextColor(dayIds[i], subTextColor)
                        views.setImageViewBitmap(
                            iconIds[i],
                            WidgetGraphicsHelper.createWeatherIconBitmap(code, true, iconSizePx)
                        )
                        views.setTextViewText(
                            tempIds[i],
                            if (showMinMax) "$maxT° $minT°" else "$maxT°"
                        )
                        views.setTextColor(tempIds[i], textColor)
                    } else {
                        views.setTextViewText(dayIds[i], "")
                        views.setTextViewText(tempIds[i], "")
                    }
                }
            } catch (_: Exception) {
            }
        }
    }

    override fun onUpdate(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetIds: IntArray
    ) {
        updateAllWidgets(context)
        scheduleMidnightRefresh(context)
        WidgetRealtimeService.syncServiceState(context)
    }

    override fun onAppWidgetOptionsChanged(
        context: Context,
        appWidgetManager: AppWidgetManager,
        appWidgetId: Int,
        newOptions: Bundle
    ) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions)
        val views = buildRemoteViews(context, newOptions)
        appWidgetManager.updateAppWidget(appWidgetId, views)
    }

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        scheduleMidnightRefresh(context)
        WidgetRealtimeService.syncServiceState(context)
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        context.stopService(Intent(context, WidgetRealtimeService::class.java))
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        when (intent.action) {
            Intent.ACTION_DATE_CHANGED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            AppWidgetManager.ACTION_APPWIDGET_UPDATE -> {
                updateAllWidgets(context)
                scheduleMidnightRefresh(context)
            }
            ACTION_REFRESH_WIDGET -> {
                updateAllWidgets(context)
                val pending = goAsync()
                Thread {
                    try {
                        if (SystemStatsHelper.fetchAndSaveWeather(context)) {
                            updateAllWidgets(context)
                        }
                    } finally {
                        pending.finish()
                    }
                }.start()
            }
        }
    }
}
