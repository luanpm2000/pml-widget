package vn.pml.widget.pml_widget

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.net.Uri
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
                val views = buildRemoteViews(context)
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

        private fun buildRemoteViews(context: Context): RemoteViews {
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
            val weatherTemp = prefs.getString("weather_temp", "--°") ?: "--°"
            val weatherCond = prefs.getString("weather_condition", "Đang cập nhật") ?: "Đang cập nhật"
            val weatherEmoji = prefs.getString("weather_emoji", "⛅") ?: "⛅"
            val weatherDailyJson = prefs.getString("weather_daily_json", "[]") ?: "[]"

            val layoutRes = when (layoutStyle) {
                "classic" -> R.layout.widget_layout_classic
                "simple" -> R.layout.widget_layout_simple
                "combined" -> R.layout.widget_layout_combined
                "htcPro" -> R.layout.widget_layout_htc
                else -> R.layout.widget_layout_system
            }

            val views = RemoteViews(context.packageName, layoutRes)

            val isNightMode = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
                Configuration.UI_MODE_NIGHT_YES
            val isLight = appearance == "light"

            val textColor = when {
                customTextColor != 0 -> customTextColor
                isLight -> Color.parseColor("#0F172A")
                else -> Color.WHITE
            }
            val subTextColor = Color.argb(
                205,
                Color.red(textColor),
                Color.green(textColor),
                Color.blue(textColor)
            )
            val accentColor = if (isLight) Color.parseColor("#2563EB") else Color.parseColor("#38BDF8")

            val bgBitmap = createWidgetBackgroundBitmap(
                appearance = appearance,
                glassOpacity = glassOpacity,
                cornerRadiusDp = cornerRadius,
                customBgColor = customBgColor,
                isNightFallback = isNightMode
            )
            views.setImageViewBitmap(R.id.widget_bg_image, bgBitmap)

            val now = Calendar.getInstance()
            val timeFormat = if (showSeconds) "HH:mm:ss" else "HH:mm"
            val timeStr = SimpleDateFormat(timeFormat, Locale.getDefault()).format(now.time)
            val hourStr = SimpleDateFormat("HH", Locale.getDefault()).format(now.time)
            val minStr = SimpleDateFormat("mm", Locale.getDefault()).format(now.time)

            val dayNum = now.get(Calendar.DAY_OF_MONTH)
            val monthNum = now.get(Calendar.MONTH) + 1
            val yearNum = now.get(Calendar.YEAR)
            val weekdayStr = LunarCalendarHelper.weekdayName(now)
            val lunar = LunarCalendarHelper.solarToLunar(now)
            val dayCanChi = LunarCalendarHelper.getDayCanChi(lunar.julianDay)
            val stats = SystemStatsHelper.readStats(context)

            val batPrefix = if (stats.isCharging) "⚡" else "🔋"
            val batText = "$batPrefix ${stats.batteryLevel}%"
            val tempText = String.format(Locale.US, "🌡️ %.1f°C", stats.batteryTempC)
            val ramText = String.format(Locale.US, "🧠 %.1f/%.0fG", stats.ramUsedGb, stats.ramTotalGb)
            val storageText = String.format(Locale.US, "💾 %.0fG", stats.storageFreeGb)

            when (layoutStyle) {
                "classic" -> {
                    views.setTextViewText(R.id.tv_clock, timeStr)
                    views.setTextViewTextSize(R.id.tv_clock, TypedValue.COMPLEX_UNIT_SP, 28f * clockScale)
                    views.setTextColor(R.id.tv_clock, textColor)

                    views.setTextViewText(R.id.tv_date, "$dayNum/$monthNum/$yearNum")
                    views.setTextColor(R.id.tv_date, textColor)

                    views.setViewVisibility(R.id.tv_lunar, if (showLunar) View.VISIBLE else View.GONE)
                    views.setTextViewText(R.id.tv_lunar, "ÂL ${lunar.shortLabel()}")
                    views.setTextColor(R.id.tv_lunar, subTextColor)

                    views.setViewVisibility(R.id.area_weather, if (showWeather) View.VISIBLE else View.GONE)
                    views.setTextViewText(R.id.tv_weather_emoji, weatherEmoji)
                    views.setTextViewText(R.id.tv_weather_temp, "${weatherTemp}C")
                    views.setTextColor(R.id.tv_weather_temp, textColor)
                    views.setTextViewText(R.id.tv_location, "$weatherCond · $weatherLoc")
                    views.setTextColor(R.id.tv_location, subTextColor)

                    views.setViewVisibility(R.id.tv_battery, if (showBattery) View.VISIBLE else View.GONE)
                    views.setTextViewText(R.id.tv_battery, "$batPrefix Pin ${stats.batteryLevel}%")
                    views.setTextColor(R.id.tv_battery, textColor)

                    views.setViewVisibility(R.id.tv_temp, if (showTemp) View.VISIBLE else View.GONE)
                    views.setTextViewText(R.id.tv_temp, tempText)
                    views.setTextColor(R.id.tv_temp, textColor)

                    views.setViewVisibility(R.id.tv_canchi, if (showLunar) View.VISIBLE else View.GONE)
                    views.setTextViewText(R.id.tv_canchi, dayCanChi)
                    views.setTextColor(R.id.tv_canchi, subTextColor)
                }

                "simple" -> {
                    views.setTextViewText(R.id.tv_brand, brandText)
                    views.setTextColor(R.id.tv_brand, accentColor)

                    val dateLabel = if (showLunar) {
                        "$weekdayStr, $dayNum/$monthNum • ÂL ${lunar.shortLabel()}"
                    } else {
                        "$weekdayStr, $dayNum/$monthNum"
                    }
                    views.setTextViewText(R.id.tv_date, dateLabel)
                    views.setTextColor(R.id.tv_date, subTextColor)

                    views.setTextViewText(R.id.tv_clock, timeStr)
                    views.setTextViewTextSize(R.id.tv_clock, TypedValue.COMPLEX_UNIT_SP, 32f * clockScale)
                    views.setTextColor(R.id.tv_clock, textColor)

                    views.setViewVisibility(R.id.area_weather, if (showWeather) View.VISIBLE else View.GONE)
                    views.setTextViewText(R.id.tv_weather_emoji, weatherEmoji)
                    views.setTextViewText(R.id.tv_weather_temp, weatherTemp)
                    views.setTextColor(R.id.tv_weather_temp, textColor)
                    views.setTextViewText(R.id.tv_location, weatherLoc)
                    views.setTextColor(R.id.tv_location, subTextColor)

                    val forecastLine = buildSimpleForecastLine(weatherDailyJson)
                    views.setViewVisibility(
                        R.id.tv_forecast_line,
                        if (showWeather && forecastLine.isNotEmpty()) View.VISIBLE else View.GONE
                    )
                    views.setTextViewText(R.id.tv_forecast_line, forecastLine)
                    views.setTextColor(R.id.tv_forecast_line, subTextColor)
                }

                "combined" -> {
                    views.setTextViewText(R.id.tv_clock_hour, hourStr)
                    views.setTextViewTextSize(R.id.tv_clock_hour, TypedValue.COMPLEX_UNIT_SP, 28f * clockScale)
                    views.setTextColor(R.id.tv_clock_hour, textColor)

                    views.setTextViewText(R.id.tv_clock_minute, minStr)
                    views.setTextViewTextSize(R.id.tv_clock_minute, TypedValue.COMPLEX_UNIT_SP, 28f * clockScale)
                    views.setTextColor(R.id.tv_clock_minute, accentColor)

                    views.setViewVisibility(R.id.tv_battery, if (showBattery) View.VISIBLE else View.GONE)
                    views.setTextViewText(R.id.tv_battery, batText)
                    views.setTextColor(R.id.tv_battery, subTextColor)

                    views.setTextViewText(R.id.tv_date, "$weekdayStr, $dayNum/$monthNum")
                    views.setTextColor(R.id.tv_date, textColor)

                    views.setViewVisibility(R.id.tv_weather_temp, if (showWeather) View.VISIBLE else View.GONE)
                    views.setTextViewText(R.id.tv_weather_temp, "$weatherEmoji $weatherTemp")
                    views.setTextColor(R.id.tv_weather_temp, textColor)

                    views.setViewVisibility(R.id.tv_lunar, if (showLunar) View.VISIBLE else View.GONE)
                    views.setTextViewText(R.id.tv_lunar, "Âm lịch ${lunar.shortLabel()} · $dayCanChi")
                    views.setTextColor(R.id.tv_lunar, subTextColor)

                    val fcIds = intArrayOf(R.id.fc_day_0, R.id.fc_day_1, R.id.fc_day_2, R.id.fc_day_3)
                    populateCombinedForecast(views, fcIds, weatherDailyJson, textColor)
                }

                "htcPro" -> {
                    views.setTextViewText(R.id.tv_clock_hour, hourStr)
                    views.setTextViewTextSize(R.id.tv_clock_hour, TypedValue.COMPLEX_UNIT_SP, 30f * clockScale)
                    views.setTextColor(R.id.tv_clock_hour, textColor)

                    views.setTextViewText(R.id.tv_clock_minute, minStr)
                    views.setTextViewTextSize(R.id.tv_clock_minute, TypedValue.COMPLEX_UNIT_SP, 30f * clockScale)
                    views.setTextColor(R.id.tv_clock_minute, textColor)

                    views.setViewVisibility(R.id.area_weather, if (showWeather) View.VISIBLE else View.GONE)
                    views.setTextViewText(R.id.tv_weather_emoji, weatherEmoji)
                    views.setTextViewText(R.id.tv_weather_temp, "${weatherTemp}C")
                    views.setTextColor(R.id.tv_weather_temp, textColor)

                    val dateLabel = if (showLunar) {
                        "$weekdayStr, $dayNum/$monthNum • ÂL ${lunar.shortLabel()}"
                    } else {
                        "$weekdayStr, $dayNum/$monthNum"
                    }
                    views.setTextViewText(R.id.tv_date, dateLabel)
                    views.setTextColor(R.id.tv_date, textColor)

                    views.setViewVisibility(R.id.tv_battery, if (showBattery) View.VISIBLE else View.GONE)
                    views.setTextViewText(
                        R.id.tv_battery,
                        String.format(Locale.US, "%s · %.0f°C", batText, stats.batteryTempC)
                    )
                    views.setTextColor(R.id.tv_battery, textColor)
                }

                else -> {
                    views.setTextViewText(R.id.tv_clock, timeStr)
                    val baseClockSp = if (showSeconds) 27f else 33f
                    views.setTextViewTextSize(R.id.tv_clock, TypedValue.COMPLEX_UNIT_SP, baseClockSp * clockScale)
                    views.setTextColor(R.id.tv_clock, textColor)

                    views.setTextViewText(R.id.tv_date, "$weekdayStr, $dayNum/$monthNum/$yearNum")
                    views.setTextColor(R.id.tv_date, textColor)

                    views.setViewVisibility(R.id.tv_lunar, if (showLunar) View.VISIBLE else View.GONE)
                    views.setTextViewText(R.id.tv_lunar, "Âm lịch: ${lunar.shortLabel()} ($dayCanChi)")
                    views.setTextColor(R.id.tv_lunar, subTextColor)

                    views.setViewVisibility(R.id.area_weather, if (showWeather) View.VISIBLE else View.GONE)
                    views.setTextViewText(R.id.tv_weather_emoji, weatherEmoji)
                    views.setTextViewText(R.id.tv_weather_temp, weatherTemp)
                    views.setTextColor(R.id.tv_weather_temp, textColor)
                    views.setTextViewText(R.id.tv_location, weatherLoc)
                    views.setTextColor(R.id.tv_location, subTextColor)

                    views.setViewVisibility(R.id.tv_battery, if (showBattery) View.VISIBLE else View.GONE)
                    views.setTextViewText(R.id.tv_battery, batText)
                    views.setTextColor(R.id.tv_battery, textColor)

                    views.setViewVisibility(R.id.tv_temp, if (showTemp) View.VISIBLE else View.GONE)
                    views.setTextViewText(R.id.tv_temp, tempText)
                    views.setTextColor(R.id.tv_temp, textColor)

                    views.setViewVisibility(R.id.tv_ram, if (showRam) View.VISIBLE else View.GONE)
                    views.setTextViewText(R.id.tv_ram, ramText)
                    views.setTextColor(R.id.tv_ram, textColor)

                    views.setViewVisibility(R.id.tv_storage, if (showStorage) View.VISIBLE else View.GONE)
                    views.setTextViewText(R.id.tv_storage, storageText)
                    views.setTextColor(R.id.tv_storage, textColor)

                    val weekIds = intArrayOf(
                        R.id.week_day_0, R.id.week_day_1, R.id.week_day_2, R.id.week_day_3,
                        R.id.week_day_4, R.id.week_day_5, R.id.week_day_6
                    )
                    populateSystemWeekRow(
                        views = views,
                        ids = weekIds,
                        mode = weekRowMode,
                        dailyJson = weatherDailyJson,
                        showLunar = showLunar,
                        textColor = textColor,
                        subTextColor = subTextColor,
                        accentColor = accentColor
                    )
                }
            }

            views.setTextColor(R.id.btn_refresh, subTextColor)

            // Gán nút làm mới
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

            // Gán chạm mở đúng tab trong app (hoặc tắt nếu người dùng cần kéo cỡ widget)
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
                    }
                    "combined" -> {
                        views.setOnClickPendingIntent(R.id.area_clock, tabIntent("system"))
                        views.setOnClickPendingIntent(R.id.tv_date, tabIntent("calendar"))
                        views.setOnClickPendingIntent(R.id.tv_weather_temp, tabIntent("weather"))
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

        private fun createWidgetBackgroundBitmap(
            appearance: String,
            glassOpacity: Int,
            cornerRadiusDp: Int,
            customBgColor: Int,
            isNightFallback: Boolean
        ): Bitmap {
            val width = 640
            val height = 320
            val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bmp)
            val radiusPx = (cornerRadiusDp.coerceIn(6, 40) * 1.6f)
            val rect = RectF(2f, 2f, width - 2f, height - 2f)

            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
            val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = 2.4f
            }

            if (customBgColor != 0) {
                val alpha = if (appearance == "liquidGlass") {
                    ((glassOpacity.coerceIn(5, 98) / 100f) * 235).toInt()
                } else {
                    238
                }
                fillPaint.color = Color.argb(
                    alpha,
                    Color.red(customBgColor),
                    Color.green(customBgColor),
                    Color.blue(customBgColor)
                )
                strokePaint.color = Color.argb(65, 255, 255, 255)
            } else {
                when (appearance) {
                    "light" -> {
                        fillPaint.color = Color.argb(238, 255, 255, 255)
                        strokePaint.color = Color.argb(30, 15, 23, 42)
                    }
                    "dark" -> {
                        fillPaint.color = Color.argb(235, 17, 24, 39)
                        strokePaint.color = Color.argb(55, 255, 255, 255)
                    }
                    else -> {
                        // Liquid Glass: hiệu ứng kính lỏng chuyển sắc nhẹ theo độ trong suốt
                        val baseAlpha = ((glassOpacity.coerceIn(0, 100) / 100f) * 155).toInt().coerceAtLeast(16)
                        val topColor = if (isNightFallback) {
                            Color.argb((baseAlpha * 1.1f).toInt().coerceAtMost(215), 30, 41, 59)
                        } else {
                            Color.argb((baseAlpha * 1.15f).toInt().coerceAtMost(215), 255, 255, 255)
                        }
                        val bottomColor = if (isNightFallback) {
                            Color.argb((baseAlpha * 0.65f).toInt().coerceAtLeast(12), 15, 23, 42)
                        } else {
                            Color.argb((baseAlpha * 0.55f).toInt().coerceAtLeast(10), 226, 232, 240)
                        }
                        fillPaint.shader = LinearGradient(
                            0f, 0f, width.toFloat(), height.toFloat(),
                            topColor, bottomColor, Shader.TileMode.CLAMP
                        )
                        strokePaint.color = Color.argb(95, 255, 255, 255)
                    }
                }
            }

            canvas.drawRoundRect(rect, radiusPx, radiusPx, fillPaint)
            canvas.drawRoundRect(rect, radiusPx, radiusPx, strokePaint)
            return bmp
        }

        private fun populateSystemWeekRow(
            views: RemoteViews,
            ids: IntArray,
            mode: String,
            dailyJson: String,
            showLunar: Boolean,
            textColor: Int,
            subTextColor: Int,
            accentColor: Int
        ) {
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
                            views.setTextViewText(ids[i], "$wd\n$emoji\n$maxT°")
                            views.setTextColor(ids[i], if (i == 0) accentColor else textColor)
                        }
                        return
                    }
                } catch (_: Exception) {
                }
            }

            val today = Calendar.getInstance()
            val monday = (today.clone() as Calendar).apply {
                val dow = get(Calendar.DAY_OF_WEEK) // 1=CN..7=T7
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
                views.setTextViewText(ids[i], label)
                views.setTextColor(ids[i], if (isToday) accentColor else subTextColor)
            }
        }

        private fun buildSimpleForecastLine(dailyJson: String): String {
            return try {
                val arr = JSONArray(dailyJson)
                if (arr.length() == 0) return ""
                val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                val parts = mutableListOf<String>()
                for (i in 0 until minOf(4, arr.length())) {
                    val item = arr.getJSONObject(i)
                    val dCal = Calendar.getInstance().apply {
                        time = sdf.parse(item.getString("date").take(10)) ?: time
                    }
                    val wd = LunarCalendarHelper.weekdayShort(dCal)
                    val emoji = SystemStatsHelper.emojiWmo(item.getInt("weatherCode"))
                    val maxT = Math.round(item.getDouble("tempMax"))
                    parts.add("$wd $emoji $maxT°")
                }
                parts.joinToString("  ·  ")
            } catch (_: Exception) {
                ""
            }
        }

        private fun populateCombinedForecast(
            views: RemoteViews,
            ids: IntArray,
            dailyJson: String,
            textColor: Int
        ) {
            try {
                val arr = JSONArray(dailyJson)
                val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                for (i in ids.indices) {
                    if (i < arr.length()) {
                        val item = arr.getJSONObject(i)
                        val dCal = Calendar.getInstance().apply {
                            time = sdf.parse(item.getString("date").take(10)) ?: time
                        }
                        val wd = LunarCalendarHelper.weekdayShort(dCal)
                        val emoji = SystemStatsHelper.emojiWmo(item.getInt("weatherCode"))
                        val maxT = Math.round(item.getDouble("tempMax"))
                        views.setTextViewText(ids[i], "$wd\n$emoji\n$maxT°")
                        views.setTextColor(ids[i], textColor)
                    } else {
                        views.setTextViewText(ids[i], "")
                    }
                }
            } catch (_: Exception) {
                for (id in ids) views.setTextViewText(id, "")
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
