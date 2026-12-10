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

        fun buildRemoteViews(context: Context, options: Bundle?, overrideStyle: String? = null): RemoteViews {
            val prefs = context.getSharedPreferences("HomeWidgetPreferences", Context.MODE_PRIVATE)
            val layoutStyle = overrideStyle ?: (prefs.getString("cfg_layoutStyle", "systemStats") ?: "systemStats")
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
            val customBgColor = SystemStatsHelper.readIntSafe(prefs.all["cfg_customBgColor"], 0)
            val customTextColor = SystemStatsHelper.readIntSafe(prefs.all["cfg_customTextColor"], 0)
            val weekRowMode = prefs.getString("cfg_weekRowMode", "calendar") ?: "calendar"

            val weatherLoc = prefs.getString("weather_location", "Hà Nội") ?: "Hà Nội"
            val weatherTemp = prefs.getString("weather_temp", "25°") ?: "25°"
            val weatherFeels = prefs.getString("weather_feels", "25°C") ?: "25°C"
            val weatherCond = prefs.getString("weather_condition", "Có mây") ?: "Có mây"
            val weatherHumidity = SystemStatsHelper.readIntSafe(prefs.all["weather_humidity"], 72)
            val weatherCode = SystemStatsHelper.readIntSafe(prefs.all["weather_code"], 2)
            val weatherHourlyJson = prefs.getString("weather_hourly_json", "[]") ?: "[]"
            val weatherDailyJson = prefs.getString("weather_daily_json", "[]") ?: "[]"
            val notesJson = prefs.getString("saved_notes_json", "[]") ?: "[]"

            val layoutRes = when (layoutStyle) {
                "classic" -> R.layout.widget_layout_classic
                "simple" -> R.layout.widget_layout_simple
                "combined" -> R.layout.widget_layout_combined
                "htcPro" -> R.layout.widget_layout_htc
                "materialYou" -> R.layout.widget_layout_material
                "bentoGrid" -> R.layout.widget_layout_bento
                "minimalZen" -> R.layout.widget_layout_zen
                "hourlyPro" -> R.layout.widget_layout_hourly
                "analogDash" -> R.layout.widget_layout_analog
                "analogClassic" -> R.layout.widget_layout_analog_classic
                "analogBento" -> R.layout.widget_layout_analog_bento
                "analogMinimal" -> R.layout.widget_layout_analog_minimal
                "lunarCalendar" -> R.layout.widget_layout_lunar
                "monthGrid" -> R.layout.widget_layout_month
                "vnDashboard" -> R.layout.widget_layout_vndash
                "countdownCard" -> R.layout.widget_layout_countdown
                else -> R.layout.widget_layout_system
            }

            val views = RemoteViews(context.packageName, layoutRes)

            // Tính kích thước thật của widget (dp) và giới hạn Bitmap nền ở cạnh dài <= 420px để tiết kiệm RAM tối đa mà vẫn giữ đúng tỷ lệ bo góc
            val isLandscape = context.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
            val wDp = if (isLandscape) {
                options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH, 320)?.takeIf { it > 0 } ?: 320
            } else {
                options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 320)?.takeIf { it > 0 } ?: 320
            }
            val hDp = if (isLandscape) {
                options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 180)?.takeIf { it > 0 } ?: 180
            } else {
                options?.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT, 180)?.takeIf { it > 0 } ?: 180
            }

            val maxSide = 360f
            val scaleFactor = maxSide / maxOf(wDp, hDp).toFloat()
            val bmpW = (wDp * scaleFactor).toInt().coerceAtLeast(160)
            val bmpH = (hDp * scaleFactor).toInt().coerceAtLeast(120)
            val bmpCornerPx = cornerRadius * scaleFactor

            // Tự động nới cỡ đồng hồ khi kéo widget cao/rộng hơn
            val responsiveScale = when {
                hDp >= 300 -> 1.28f
                hDp >= 240 -> 1.15f
                else -> 1.0f
            }
            val finalClockScale = (clockScale * responsiveScale).coerceAtMost(1.5f)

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
            val cardBgRes = if (isLight) R.drawable.bg_card_light else R.drawable.bg_card_dark
            val pillBgRes = if (isLight) R.drawable.bg_pill_light else R.drawable.bg_pill_dark

            val bgBitmap = WidgetGraphicsHelper.createBackgroundBitmap(
                widthPx = bmpW,
                heightPx = bmpH,
                appearance = appearance,
                glassOpacity = glassOpacity,
                cornerRadiusPx = bmpCornerPx,
                customBgColor = customBgColor,
                isNightFallback = isNightMode
            )
            views.setImageViewBitmap(R.id.widget_bg_image, bgBitmap)

            val now = Calendar.getInstance()
            val isDayNow = now.get(Calendar.HOUR_OF_DAY) in 6..18
            val clockPattern = if (showSeconds) "HH:mm:ss" else "HH:mm"

            val dayNum = now.get(Calendar.DAY_OF_MONTH)
            val monthNum = now.get(Calendar.MONTH) + 1
            val weekdayStr = LunarCalendarHelper.weekdayName(now)
            val lunar = LunarCalendarHelper.solarToLunar(now)
            val dayCanChi = LunarCalendarHelper.getDayCanChi(lunar.julianDay)
            val stats = SystemStatsHelper.readStats(context)

            // Icon thời tiết 96x96px sắc nét (~36KB RAM, cache LruCache)
            val weatherIconBmp = WidgetGraphicsHelper.createWeatherIconBitmap(
                wmoCode = weatherCode,
                isDay = isDayNow,
                sizePx = 96
            )

            when (layoutStyle) {
                "classic" -> {
                    views.setCharSequence(R.id.tv_clock, "setFormat24Hour", clockPattern)
                    views.setCharSequence(R.id.tv_clock, "setFormat12Hour", clockPattern)
                    views.setTextViewTextSize(R.id.tv_clock, TypedValue.COMPLEX_UNIT_SP, 38f * finalClockScale)
                    views.setTextColor(R.id.tv_clock, textColor)

                    views.setTextViewText(R.id.tv_date, "$weekdayStr, $dayNum tháng $monthNum")
                    views.setTextColor(R.id.tv_date, textColor)

                    views.setViewVisibility(R.id.tv_lunar, if (showLunar) View.VISIBLE else View.GONE)
                    views.setTextViewText(R.id.tv_lunar, "Âm lịch: ${lunar.shortLabel()} · $dayCanChi")
                    views.setTextColor(R.id.tv_lunar, subTextColor)

                    views.setViewVisibility(R.id.area_weather, if (showWeather) View.VISIBLE else View.GONE)
                    views.setInt(R.id.card_weather, "setBackgroundResource", cardBgRes)
                    views.setImageViewBitmap(R.id.iv_weather_icon, weatherIconBmp)
                    views.setTextViewText(R.id.tv_weather_temp, weatherTemp)
                    views.setTextColor(R.id.tv_weather_temp, textColor)
                    views.setTextViewText(R.id.tv_weather_desc, "$weatherCond · Ẩm $weatherHumidity%")
                    views.setTextColor(R.id.tv_weather_desc, textColor)
                    views.setTextViewText(R.id.tv_location, weatherLoc)
                    views.setTextColor(R.id.tv_location, subTextColor)

                    val showAnyMetric = showBattery || showTemp || showRam
                    views.setViewVisibility(R.id.area_system, if (showAnyMetric) View.VISIBLE else View.GONE)

                    views.setInt(R.id.card_battery, "setBackgroundResource", cardBgRes)
                    views.setViewVisibility(R.id.card_battery, if (showBattery) View.VISIBLE else View.GONE)
                    views.setTextViewText(R.id.lbl_battery, if (stats.isCharging) "● PIN ⚡" else "● PIN")
                    views.setTextViewText(R.id.tv_battery, "${stats.batteryLevel}%")
                    views.setTextColor(R.id.tv_battery, textColor)
                    views.setProgressBar(R.id.pb_battery, 100, stats.batteryLevel.coerceIn(0, 100), false)

                    views.setInt(R.id.card_temp, "setBackgroundResource", cardBgRes)
                    views.setViewVisibility(R.id.card_temp, if (showTemp) View.VISIBLE else View.GONE)
                    views.setTextViewText(R.id.tv_temp, String.format(Locale.US, "%.1f°C", stats.batteryTempC))
                    views.setTextColor(R.id.tv_temp, textColor)
                    val tempProg = (((stats.batteryTempC - 20.0) / 30.0) * 100).toInt().coerceIn(5, 100)
                    views.setProgressBar(R.id.pb_temp, 100, tempProg, false)

                    val ramPct = if (stats.ramTotalGb > 0) {
                        ((stats.ramUsedGb / stats.ramTotalGb) * 100).toInt().coerceIn(5, 100)
                    } else 50
                    views.setInt(R.id.card_ram, "setBackgroundResource", cardBgRes)
                    views.setViewVisibility(R.id.card_ram, if (showRam) View.VISIBLE else View.GONE)
                    views.setTextViewText(R.id.tv_ram, "$ramPct%")
                    views.setTextColor(R.id.tv_ram, textColor)
                    views.setProgressBar(R.id.pb_ram, 100, ramPct, false)
                }

                "simple" -> {
                    views.setCharSequence(R.id.tv_clock, "setFormat24Hour", clockPattern)
                    views.setCharSequence(R.id.tv_clock, "setFormat12Hour", clockPattern)
                    views.setTextViewTextSize(R.id.tv_clock, TypedValue.COMPLEX_UNIT_SP, 38f * finalClockScale)
                    views.setTextColor(R.id.tv_clock, textColor)

                    views.setTextViewText(R.id.tv_date, "$weekdayStr, $dayNum tháng $monthNum")
                    views.setTextColor(R.id.tv_date, textColor)

                    views.setViewVisibility(R.id.tv_lunar, if (showLunar) View.VISIBLE else View.GONE)
                    views.setTextViewText(R.id.tv_lunar, "Âm lịch: ${lunar.shortLabel()} · $dayCanChi")
                    views.setTextColor(R.id.tv_lunar, subTextColor)

                    views.setInt(R.id.area_weather, "setBackgroundResource", pillBgRes)
                    views.setViewVisibility(R.id.area_weather, if (showWeather) View.VISIBLE else View.GONE)
                    views.setImageViewBitmap(R.id.iv_weather_icon, weatherIconBmp)
                    views.setTextViewText(R.id.tv_weather_temp, weatherTemp)
                    views.setTextColor(R.id.tv_weather_temp, textColor)
                    views.setTextViewText(R.id.tv_location, weatherLoc)
                    views.setTextColor(R.id.tv_location, subTextColor)

                    views.setInt(R.id.area_forecast, "setBackgroundResource", cardBgRes)
                    populateForecastRow(
                        views = views,
                        dayIds = intArrayOf(R.id.fc_day_0, R.id.fc_day_1, R.id.fc_day_2, R.id.fc_day_3),
                        iconIds = intArrayOf(R.id.fc_icon_0, R.id.fc_icon_1, R.id.fc_icon_2, R.id.fc_icon_3),
                        tempIds = intArrayOf(R.id.fc_temp_0, R.id.fc_temp_1, R.id.fc_temp_2, R.id.fc_temp_3),
                        dailyJson = weatherDailyJson,
                        textColor = textColor,
                        subTextColor = subTextColor,
                        showMinMax = true
                    )
                }

                "combined" -> {
                    views.setInt(R.id.area_clock, "setBackgroundResource", cardBgRes)
                    views.setTextViewTextSize(R.id.tv_clock_hour, TypedValue.COMPLEX_UNIT_SP, 36f * finalClockScale)
                    views.setTextColor(R.id.tv_clock_hour, textColor)
                    views.setTextViewTextSize(R.id.tv_clock_minute, TypedValue.COMPLEX_UNIT_SP, 36f * finalClockScale)
                    views.setTextColor(R.id.tv_clock_minute, accentColor)

                    views.setViewVisibility(R.id.card_battery, if (showBattery) View.VISIBLE else View.GONE)
                    views.setTextViewText(
                        R.id.tv_battery,
                        if (stats.isCharging) "● PIN ${stats.batteryLevel}% ⚡" else "● PIN ${stats.batteryLevel}%"
                    )
                    views.setProgressBar(R.id.pb_battery, 100, stats.batteryLevel.coerceIn(0, 100), false)

                    views.setInt(R.id.area_weather, "setBackgroundResource", cardBgRes)
                    views.setTextViewText(R.id.tv_date, "$weekdayStr, $dayNum/$monthNum")
                    views.setTextColor(R.id.tv_date, textColor)

                    views.setViewVisibility(R.id.tv_lunar, if (showLunar) View.VISIBLE else View.GONE)
                    views.setTextViewText(R.id.tv_lunar, "ÂL ${lunar.shortLabel()} · $dayCanChi")
                    views.setTextColor(R.id.tv_lunar, subTextColor)

                    views.setTextViewText(R.id.tv_location, weatherLoc)
                    views.setTextColor(R.id.tv_location, subTextColor)
                    views.setViewVisibility(R.id.iv_weather_icon, if (showWeather) View.VISIBLE else View.GONE)
                    views.setViewVisibility(R.id.tv_weather_temp, if (showWeather) View.VISIBLE else View.GONE)
                    views.setImageViewBitmap(R.id.iv_weather_icon, weatherIconBmp)
                    views.setTextViewText(R.id.tv_weather_temp, weatherTemp)
                    views.setTextColor(R.id.tv_weather_temp, textColor)

                    views.setInt(R.id.area_forecast, "setBackgroundResource", cardBgRes)
                    populateForecastRow(
                        views = views,
                        dayIds = intArrayOf(R.id.fc_day_0, R.id.fc_day_1, R.id.fc_day_2, R.id.fc_day_3),
                        iconIds = intArrayOf(R.id.fc_icon_0, R.id.fc_icon_1, R.id.fc_icon_2, R.id.fc_icon_3),
                        tempIds = intArrayOf(R.id.fc_temp_0, R.id.fc_temp_1, R.id.fc_temp_2, R.id.fc_temp_3),
                        dailyJson = weatherDailyJson,
                        textColor = textColor,
                        subTextColor = subTextColor,
                        showMinMax = false
                    )
                }

                "htcPro" -> {
                    val flipBgRes = if (isLight) R.drawable.bg_flip_light else R.drawable.bg_flip_dark
                    views.setInt(R.id.flip_box_hour, "setBackgroundResource", flipBgRes)
                    views.setInt(R.id.flip_box_minute, "setBackgroundResource", flipBgRes)

                    val flipTextSp = 48f * finalClockScale.coerceIn(0.8f, 1.3f)
                    views.setTextViewTextSize(R.id.tv_clock_hour, TypedValue.COMPLEX_UNIT_SP, flipTextSp)
                    views.setTextColor(R.id.tv_clock_hour, textColor)
                    views.setTextViewTextSize(R.id.tv_clock_minute, TypedValue.COMPLEX_UNIT_SP, flipTextSp)
                    views.setTextColor(R.id.tv_clock_minute, textColor)
                    views.setTextColor(R.id.tv_flip_colon, subTextColor)

                    views.setViewVisibility(R.id.area_weather, if (showWeather) View.VISIBLE else View.GONE)
                    views.setImageViewBitmap(R.id.iv_weather_icon, weatherIconBmp)
                    views.setTextViewText(R.id.tv_weather_temp, weatherTemp)
                    views.setTextColor(R.id.tv_weather_temp, textColor)
                    views.setTextViewText(R.id.tv_weather_desc, weatherCond)
                    views.setTextColor(R.id.tv_weather_desc, textColor)
                    views.setTextViewText(R.id.tv_weather_extra, "$weatherLoc · Ẩm $weatherHumidity%")
                    views.setTextColor(R.id.tv_weather_extra, subTextColor)

                    views.setInt(R.id.card_footer, "setBackgroundResource", pillBgRes)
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
                        String.format(Locale.US, "● %d%% · %.0f°C", stats.batteryLevel, stats.batteryTempC)
                    )
                }

                "materialYou" -> {
                    views.setCharSequence(R.id.tv_clock, "setFormat24Hour", clockPattern)
                    views.setCharSequence(R.id.tv_clock, "setFormat12Hour", clockPattern)
                    val clockSp = (if (showSeconds) 32f else 40f) * finalClockScale
                    views.setTextViewTextSize(R.id.tv_clock, TypedValue.COMPLEX_UNIT_SP, clockSp)
                    views.setTextColor(R.id.tv_clock, textColor)

                    views.setTextViewText(R.id.tv_date, "$weekdayStr, $dayNum tháng $monthNum")
                    views.setTextColor(R.id.tv_date, textColor)

                    views.setInt(R.id.area_weather, "setBackgroundResource", pillBgRes)
                    views.setViewVisibility(R.id.area_weather, if (showWeather) View.VISIBLE else View.GONE)
                    views.setImageViewBitmap(R.id.iv_weather_icon, weatherIconBmp)
                    views.setTextViewText(R.id.tv_weather_temp, weatherTemp)
                    views.setTextColor(R.id.tv_weather_temp, textColor)
                    views.setTextViewText(R.id.tv_location, weatherLoc)
                    views.setTextColor(R.id.tv_location, subTextColor)

                    views.setInt(R.id.card_date_pill, "setBackgroundResource", pillBgRes)
                    views.setViewVisibility(R.id.card_date_pill, if (showLunar) View.VISIBLE else View.GONE)
                    val quality = LunarCalendarHelper.getDayQuality(lunar.month, lunar.julianDay)
                    views.setTextViewText(R.id.tv_lunar, "Âm lịch: ${lunar.shortLabel()} · $dayCanChi")
                    views.setTextColor(R.id.tv_lunar, textColor)
                    views.setTextViewText(R.id.tv_day_quality, "● $quality")
                    views.setTextColor(R.id.tv_day_quality, accentColor)

                    val showAnyMetric = showBattery || showTemp || showRam
                    views.setViewVisibility(R.id.area_system, if (showAnyMetric) View.VISIBLE else View.GONE)

                    views.setInt(R.id.card_battery, "setBackgroundResource", pillBgRes)
                    views.setViewVisibility(R.id.card_battery, if (showBattery) View.VISIBLE else View.GONE)
                    views.setTextViewText(R.id.lbl_battery, if (stats.isCharging) "● PIN ⚡" else "● PIN")
                    views.setTextViewText(R.id.tv_battery, "${stats.batteryLevel}%")
                    views.setTextColor(R.id.tv_battery, textColor)
                    views.setProgressBar(R.id.pb_battery, 100, stats.batteryLevel.coerceIn(0, 100), false)

                    views.setInt(R.id.card_temp, "setBackgroundResource", pillBgRes)
                    views.setViewVisibility(R.id.card_temp, if (showTemp) View.VISIBLE else View.GONE)
                    views.setTextViewText(R.id.tv_temp, String.format(Locale.US, "%.1f°C", stats.batteryTempC))
                    views.setTextColor(R.id.tv_temp, textColor)
                    val tempProg = (((stats.batteryTempC - 20.0) / 30.0) * 100).toInt().coerceIn(5, 100)
                    views.setProgressBar(R.id.pb_temp, 100, tempProg, false)

                    val ramPct = if (stats.ramTotalGb > 0) {
                        ((stats.ramUsedGb / stats.ramTotalGb) * 100).toInt().coerceIn(5, 100)
                    } else 50
                    views.setInt(R.id.card_ram, "setBackgroundResource", pillBgRes)
                    views.setViewVisibility(R.id.card_ram, if (showRam) View.VISIBLE else View.GONE)
                    views.setTextViewText(R.id.tv_ram, "$ramPct%")
                    views.setTextColor(R.id.tv_ram, textColor)
                    views.setProgressBar(R.id.pb_ram, 100, ramPct, false)
                }

                "bentoGrid" -> {
                    views.setInt(R.id.area_clock, "setBackgroundResource", cardBgRes)
                    views.setTextViewText(R.id.tv_date, "● ${weekdayStr.uppercase(Locale.US)} · $dayNum/$monthNum")
                    views.setTextColor(R.id.tv_date, accentColor)

                    views.setCharSequence(R.id.tv_clock, "setFormat24Hour", clockPattern)
                    views.setCharSequence(R.id.tv_clock, "setFormat12Hour", clockPattern)
                    val clockSp = (if (showSeconds) 25f else 34f) * finalClockScale
                    views.setTextViewTextSize(R.id.tv_clock, TypedValue.COMPLEX_UNIT_SP, clockSp)
                    views.setTextColor(R.id.tv_clock, textColor)

                    views.setViewVisibility(R.id.tv_lunar, if (showLunar) View.VISIBLE else View.GONE)
                    views.setTextViewText(R.id.tv_lunar, "ÂL ${lunar.shortLabel()} · $dayCanChi")
                    views.setTextColor(R.id.tv_lunar, subTextColor)

                    views.setInt(R.id.area_weather, "setBackgroundResource", cardBgRes)
                    views.setViewVisibility(R.id.area_weather, if (showWeather) View.VISIBLE else View.GONE)
                    views.setImageViewBitmap(R.id.iv_weather_icon, weatherIconBmp)
                    views.setTextViewText(R.id.tv_weather_temp, weatherTemp)
                    views.setTextColor(R.id.tv_weather_temp, textColor)
                    views.setTextViewText(R.id.tv_weather_desc, "$weatherCond · Ẩm $weatherHumidity%")
                    views.setTextColor(R.id.tv_weather_desc, textColor)
                    views.setTextViewText(R.id.tv_location, weatherLoc)
                    views.setTextColor(R.id.tv_location, subTextColor)

                    val ramPct = if (stats.ramTotalGb > 0) {
                        ((stats.ramUsedGb / stats.ramTotalGb) * 100).toInt().coerceIn(5, 100)
                    } else 50
                    views.setInt(R.id.area_system, "setBackgroundResource", cardBgRes)
                    views.setTextViewText(R.id.lbl_battery, if (stats.isCharging) "● PIN & NHIỆT ⚡" else "● PIN & NHIỆT")
                    views.setTextViewText(
                        R.id.tv_battery,
                        String.format(Locale.US, "%d%% · %.1f°C", stats.batteryLevel, stats.batteryTempC)
                    )
                    views.setTextColor(R.id.tv_battery, textColor)
                    views.setProgressBar(R.id.pb_battery, 100, stats.batteryLevel.coerceIn(0, 100), false)
                    views.setTextViewText(
                        R.id.tv_ram,
                        String.format(Locale.US, "RAM %d%% · Trống %.0fG", ramPct, stats.storageFreeGb)
                    )
                    views.setTextColor(R.id.tv_ram, subTextColor)

                    views.setInt(R.id.area_forecast, "setBackgroundResource", cardBgRes)
                    populateForecastRow(
                        views = views,
                        dayIds = intArrayOf(R.id.fc_day_0, R.id.fc_day_1, R.id.fc_day_2),
                        iconIds = intArrayOf(R.id.fc_icon_0, R.id.fc_icon_1, R.id.fc_icon_2),
                        tempIds = intArrayOf(R.id.fc_temp_0, R.id.fc_temp_1, R.id.fc_temp_2),
                        dailyJson = weatherDailyJson,
                        textColor = textColor,
                        subTextColor = subTextColor,
                        showMinMax = false
                    )
                }

                "minimalZen" -> {
                    views.setTextViewText(R.id.tv_date, "$weekdayStr, $dayNum/$monthNum")
                    views.setTextColor(R.id.tv_date, textColor)

                    views.setInt(R.id.area_weather, "setBackgroundResource", pillBgRes)
                    views.setViewVisibility(R.id.area_weather, if (showWeather) View.VISIBLE else View.GONE)
                    views.setImageViewBitmap(R.id.iv_weather_icon, weatherIconBmp)
                    views.setTextViewText(R.id.tv_weather_temp, "$weatherTemp · $weatherLoc")
                    views.setTextColor(R.id.tv_weather_temp, textColor)

                    views.setCharSequence(R.id.tv_clock, "setFormat24Hour", clockPattern)
                    views.setCharSequence(R.id.tv_clock, "setFormat12Hour", clockPattern)
                    val clockSp = (if (showSeconds) 36f else 50f) * finalClockScale
                    views.setTextViewTextSize(R.id.tv_clock, TypedValue.COMPLEX_UNIT_SP, clockSp)
                    views.setTextColor(R.id.tv_clock, textColor)

                    val quality = LunarCalendarHelper.getDayQuality(lunar.month, lunar.julianDay)
                    views.setInt(R.id.tv_lunar, "setBackgroundResource", pillBgRes)
                    views.setViewVisibility(R.id.tv_lunar, if (showLunar) View.VISIBLE else View.GONE)
                    views.setTextViewText(R.id.tv_lunar, "Âm lịch ${lunar.shortLabel()} · $dayCanChi · $quality")
                    views.setTextColor(R.id.tv_lunar, accentColor)

                    val ramPct = if (stats.ramTotalGb > 0) {
                        ((stats.ramUsedGb / stats.ramTotalGb) * 100).toInt().coerceIn(5, 100)
                    } else 50
                    val showAnyMetric = showBattery || showTemp || showRam || showStorage
                    views.setInt(R.id.area_system, "setBackgroundResource", pillBgRes)
                    views.setViewVisibility(R.id.area_system, if (showAnyMetric) View.VISIBLE else View.GONE)

                    views.setViewVisibility(R.id.tv_battery, if (showBattery) View.VISIBLE else View.GONE)
                    views.setTextViewText(R.id.tv_battery, "● PIN ${stats.batteryLevel}%")

                    views.setViewVisibility(R.id.tv_temp, if (showTemp) View.VISIBLE else View.GONE)
                    views.setTextViewText(R.id.tv_temp, String.format(Locale.US, "● %.1f°C", stats.batteryTempC))

                    views.setViewVisibility(R.id.tv_ram, if (showRam) View.VISIBLE else View.GONE)
                    views.setTextViewText(R.id.tv_ram, "● RAM $ramPct%")

                    views.setViewVisibility(R.id.tv_storage, if (showStorage) View.VISIBLE else View.GONE)
                    views.setTextViewText(R.id.tv_storage, String.format(Locale.US, "● %.0f GB", stats.storageFreeGb))
                }

                "hourlyPro" -> {
                    views.setCharSequence(R.id.tv_clock, "setFormat24Hour", clockPattern)
                    views.setCharSequence(R.id.tv_clock, "setFormat12Hour", clockPattern)
                    val clockSp = (if (showSeconds) 30f else 36f) * finalClockScale
                    views.setTextViewTextSize(R.id.tv_clock, TypedValue.COMPLEX_UNIT_SP, clockSp)
                    views.setTextColor(R.id.tv_clock, textColor)

                    views.setTextViewText(R.id.tv_date, "$weekdayStr, $dayNum/$monthNum")
                    views.setTextColor(R.id.tv_date, textColor)

                    val quality = LunarCalendarHelper.getDayQuality(lunar.month, lunar.julianDay)
                    views.setViewVisibility(R.id.tv_lunar, if (showLunar) View.VISIBLE else View.GONE)
                    views.setTextViewText(R.id.tv_lunar, "ÂL ${lunar.shortLabel()} · $dayCanChi · $quality")
                    views.setTextColor(R.id.tv_lunar, subTextColor)

                    views.setViewVisibility(R.id.tv_battery, if (showBattery) View.VISIBLE else View.GONE)
                    views.setTextViewText(
                        R.id.tv_battery,
                        String.format(Locale.US, "● Pin %d%% · %.1f°C", stats.batteryLevel, stats.batteryTempC)
                    )

                    views.setInt(R.id.area_weather, "setBackgroundResource", cardBgRes)
                    views.setViewVisibility(R.id.area_weather, if (showWeather) View.VISIBLE else View.GONE)
                    views.setImageViewBitmap(R.id.iv_weather_icon, weatherIconBmp)
                    views.setTextViewText(R.id.tv_weather_temp, weatherTemp)
                    views.setTextColor(R.id.tv_weather_temp, textColor)
                    views.setTextViewText(R.id.tv_weather_desc, "$weatherCond · Ẩm $weatherHumidity%")
                    views.setTextColor(R.id.tv_weather_desc, textColor)
                    views.setTextViewText(R.id.tv_location, weatherLoc)
                    views.setTextColor(R.id.tv_location, subTextColor)

                    views.setInt(R.id.area_forecast, "setBackgroundResource", cardBgRes)
                    populateHourlyRow(
                        views = views,
                        timeIds = intArrayOf(R.id.hr_time_0, R.id.hr_time_1, R.id.hr_time_2, R.id.hr_time_3, R.id.hr_time_4),
                        iconIds = intArrayOf(R.id.hr_icon_0, R.id.hr_icon_1, R.id.hr_icon_2, R.id.hr_icon_3, R.id.hr_icon_4),
                        tempIds = intArrayOf(R.id.hr_temp_0, R.id.hr_temp_1, R.id.hr_temp_2, R.id.hr_temp_3, R.id.hr_temp_4),
                        hourlyJson = weatherHourlyJson,
                        textColor = textColor,
                        subTextColor = subTextColor
                    )
                }

                "analogDash" -> {
                    views.setViewVisibility(R.id.analog_clock_dark, if (isLight) View.GONE else View.VISIBLE)
                    views.setViewVisibility(R.id.analog_clock_light, if (isLight) View.VISIBLE else View.GONE)

                    views.setTextViewText(R.id.tv_date, "$weekdayStr, $dayNum/$monthNum")
                    views.setTextColor(R.id.tv_date, textColor)

                    val qualityShort = LunarCalendarHelper.getDayQuality(lunar.month, lunar.julianDay)
                        .removePrefix("Ngày ")
                    views.setViewVisibility(R.id.tv_lunar, if (showLunar) View.VISIBLE else View.GONE)
                    views.setTextViewText(R.id.tv_lunar, "ÂL ${lunar.shortLabel()} · $dayCanChi · $qualityShort")
                    views.setTextColor(R.id.tv_lunar, accentColor)

                    views.setInt(R.id.area_weather, "setBackgroundResource", pillBgRes)
                    views.setViewVisibility(R.id.area_weather, if (showWeather) View.VISIBLE else View.GONE)
                    views.setImageViewBitmap(R.id.iv_weather_icon, weatherIconBmp)
                    views.setTextViewText(R.id.tv_weather_temp, weatherTemp)
                    views.setTextColor(R.id.tv_weather_temp, textColor)
                    views.setTextViewText(R.id.tv_location, "$weatherCond · $weatherLoc")
                    views.setTextColor(R.id.tv_location, subTextColor)

                    val ramPct = if (stats.ramTotalGb > 0) {
                        ((stats.ramUsedGb / stats.ramTotalGb) * 100).toInt().coerceIn(5, 100)
                    } else 50
                    val showAnyMetric = showBattery || showTemp || showRam
                    views.setInt(R.id.area_system, "setBackgroundResource", pillBgRes)
                    views.setViewVisibility(R.id.area_system, if (showAnyMetric) View.VISIBLE else View.GONE)
                    views.setViewVisibility(R.id.tv_battery, if (showBattery) View.VISIBLE else View.GONE)
                    views.setTextViewText(R.id.tv_battery, "● ${stats.batteryLevel}%")
                    views.setViewVisibility(R.id.tv_temp, if (showTemp) View.VISIBLE else View.GONE)
                    views.setTextViewText(R.id.tv_temp, String.format(Locale.US, "● %.1f°C", stats.batteryTempC))
                    views.setViewVisibility(R.id.tv_ram, if (showRam) View.VISIBLE else View.GONE)
                    views.setTextViewText(R.id.tv_ram, "● RAM $ramPct%")
                }

                "analogClassic" -> {
                    views.setViewVisibility(R.id.analog_clock_dark, if (isLight) View.GONE else View.VISIBLE)
                    views.setViewVisibility(R.id.analog_clock_light, if (isLight) View.VISIBLE else View.GONE)

                    views.setTextViewText(R.id.tv_date, "$weekdayStr, $dayNum/$monthNum")
                    views.setTextColor(R.id.tv_date, textColor)

                    val qualityShort = LunarCalendarHelper.getDayQuality(lunar.month, lunar.julianDay)
                        .removePrefix("Ngày ")
                    views.setViewVisibility(R.id.tv_lunar, if (showLunar) View.VISIBLE else View.GONE)
                    views.setTextViewText(R.id.tv_lunar, "ÂL ${lunar.shortLabel()} · $dayCanChi · $qualityShort")

                    views.setInt(R.id.area_forecast, "setBackgroundResource", cardBgRes)
                    populateForecastRow(
                        views = views,
                        dayIds = intArrayOf(R.id.fc_day_0, R.id.fc_day_1, R.id.fc_day_2),
                        iconIds = intArrayOf(R.id.fc_icon_0, R.id.fc_icon_1, R.id.fc_icon_2),
                        tempIds = intArrayOf(R.id.fc_temp_0, R.id.fc_temp_1, R.id.fc_temp_2),
                        dailyJson = weatherDailyJson,
                        textColor = textColor,
                        subTextColor = subTextColor,
                        showMinMax = false
                    )

                    views.setInt(R.id.area_weather, "setBackgroundResource", pillBgRes)
                    views.setViewVisibility(R.id.iv_weather_icon, if (showWeather) View.VISIBLE else View.GONE)
                    views.setViewVisibility(R.id.tv_weather_temp, if (showWeather) View.VISIBLE else View.GONE)
                    views.setImageViewBitmap(R.id.iv_weather_icon, weatherIconBmp)
                    views.setTextViewText(R.id.tv_weather_temp, "$weatherTemp · $weatherCond · $weatherLoc")
                    views.setTextColor(R.id.tv_weather_temp, textColor)

                    views.setViewVisibility(R.id.tv_battery, if (showBattery) View.VISIBLE else View.GONE)
                    views.setTextViewText(
                        R.id.tv_battery,
                        String.format(Locale.US, "● %d%% · %.0f°C", stats.batteryLevel, stats.batteryTempC)
                    )
                }

                "analogBento" -> {
                    views.setViewVisibility(R.id.analog_clock_dark, if (isLight) View.GONE else View.VISIBLE)
                    views.setViewVisibility(R.id.analog_clock_light, if (isLight) View.VISIBLE else View.GONE)

                    views.setInt(R.id.area_clock, "setBackgroundResource", cardBgRes)
                    views.setTextViewText(R.id.tv_date, "$weekdayStr, $dayNum/$monthNum")
                    views.setTextColor(R.id.tv_date, textColor)

                    views.setViewVisibility(R.id.tv_lunar, if (showLunar) View.VISIBLE else View.GONE)
                    views.setTextViewText(R.id.tv_lunar, "ÂL ${lunar.shortLabel()} · $dayCanChi")
                    views.setTextColor(R.id.tv_lunar, accentColor)

                    views.setInt(R.id.area_weather, "setBackgroundResource", cardBgRes)
                    views.setViewVisibility(R.id.area_weather, if (showWeather) View.VISIBLE else View.GONE)
                    views.setImageViewBitmap(R.id.iv_weather_icon, weatherIconBmp)
                    views.setTextViewText(R.id.tv_weather_temp, "$weatherTemp · $weatherCond")
                    views.setTextColor(R.id.tv_weather_temp, textColor)
                    views.setTextViewText(R.id.tv_location, "$weatherLoc · Ẩm $weatherHumidity%")
                    views.setTextColor(R.id.tv_location, subTextColor)

                    val ramPct = if (stats.ramTotalGb > 0) {
                        ((stats.ramUsedGb / stats.ramTotalGb) * 100).toInt().coerceIn(5, 100)
                    } else 50
                    views.setInt(R.id.card_battery, "setBackgroundResource", cardBgRes)
                    views.setViewVisibility(R.id.card_battery, if (showBattery) View.VISIBLE else View.GONE)
                    views.setTextViewText(R.id.tv_battery, "${stats.batteryLevel}%")
                    views.setTextColor(R.id.tv_battery, textColor)

                    views.setInt(R.id.card_temp, "setBackgroundResource", cardBgRes)
                    views.setViewVisibility(R.id.card_temp, if (showTemp) View.VISIBLE else View.GONE)
                    views.setTextViewText(R.id.tv_temp, String.format(Locale.US, "%.1f°C", stats.batteryTempC))
                    views.setTextColor(R.id.tv_temp, textColor)

                    views.setInt(R.id.card_ram, "setBackgroundResource", cardBgRes)
                    views.setViewVisibility(R.id.card_ram, if (showRam) View.VISIBLE else View.GONE)
                    views.setTextViewText(R.id.tv_ram, "$ramPct%")
                    views.setTextColor(R.id.tv_ram, textColor)

                    views.setInt(R.id.card_storage, "setBackgroundResource", cardBgRes)
                    views.setViewVisibility(R.id.card_storage, if (showStorage) View.VISIBLE else View.GONE)
                    views.setTextViewText(R.id.tv_storage, String.format(Locale.US, "%.0f GB", stats.storageFreeGb))
                    views.setTextColor(R.id.tv_storage, textColor)
                }

                "analogMinimal" -> {
                    views.setViewVisibility(R.id.analog_clock_dark, if (isLight) View.GONE else View.VISIBLE)
                    views.setViewVisibility(R.id.analog_clock_light, if (isLight) View.VISIBLE else View.GONE)

                    views.setTextViewText(R.id.tv_cal_month, "THÁNG $monthNum")
                    views.setTextColor(R.id.tv_cal_month, accentColor)
                    views.setTextViewText(R.id.tv_cal_day, "$dayNum")
                    views.setTextColor(R.id.tv_cal_day, textColor)
                    views.setTextViewText(R.id.tv_date, weekdayStr)
                    views.setTextColor(R.id.tv_date, textColor)
                    views.setViewVisibility(R.id.tv_lunar, if (showLunar) View.VISIBLE else View.GONE)
                    views.setTextViewText(R.id.tv_lunar, "ÂL ${lunar.shortLabel()} · $dayCanChi")
                    views.setTextColor(R.id.tv_lunar, subTextColor)

                    views.setViewVisibility(R.id.iv_weather_icon, if (showWeather) View.VISIBLE else View.GONE)
                    views.setViewVisibility(R.id.tv_weather_temp, if (showWeather) View.VISIBLE else View.GONE)
                    views.setViewVisibility(R.id.tv_location, if (showWeather) View.VISIBLE else View.GONE)
                    views.setImageViewBitmap(R.id.iv_weather_icon, weatherIconBmp)
                    views.setTextViewText(R.id.tv_weather_temp, weatherTemp)
                    views.setTextColor(R.id.tv_weather_temp, textColor)
                    views.setTextViewText(R.id.tv_location, weatherLoc)
                    views.setTextColor(R.id.tv_location, subTextColor)

                    views.setViewVisibility(R.id.tv_battery, if (showBattery) View.VISIBLE else View.GONE)
                    views.setTextViewText(
                        R.id.tv_battery,
                        String.format(Locale.US, "● %d%% · %.0f°C", stats.batteryLevel, stats.batteryTempC)
                    )
                }

                "lunarCalendar" -> {
                    views.setTextViewText(R.id.tv_cal_month, "THÁNG $monthNum")
                    views.setTextViewText(R.id.tv_cal_day, "$dayNum")
                    views.setTextViewText(R.id.tv_date, weekdayStr)

                    views.setCharSequence(R.id.tv_clock, "setFormat24Hour", clockPattern)
                    views.setCharSequence(R.id.tv_clock, "setFormat12Hour", clockPattern)
                    val clockSp = (if (showSeconds) 22f else 26f) * finalClockScale
                    views.setTextViewTextSize(R.id.tv_clock, TypedValue.COMPLEX_UNIT_SP, clockSp)
                    views.setTextColor(R.id.tv_clock, textColor)

                    views.setViewVisibility(R.id.iv_weather_icon, if (showWeather) View.VISIBLE else View.GONE)
                    views.setViewVisibility(R.id.tv_weather_temp, if (showWeather) View.VISIBLE else View.GONE)
                    views.setImageViewBitmap(R.id.iv_weather_icon, weatherIconBmp)
                    views.setTextViewText(R.id.tv_weather_temp, weatherTemp)
                    views.setTextColor(R.id.tv_weather_temp, textColor)

                    val quality = LunarCalendarHelper.getDayQuality(lunar.month, lunar.julianDay)
                    val truc = LunarCalendarHelper.getTruc(lunar.month, lunar.julianDay)
                    val goodHours = LunarCalendarHelper.getAuspiciousHours(lunar.julianDay)
                        .take(4)
                        .joinToString(", ") { it.substringBefore(" ") }
                    val holiday = LunarCalendarHelper.getHolidayName(now, lunar)
                    val (hy, _) = LunarCalendarHelper.getTravelDirections(lunar.julianDay)

                    views.setTextViewText(R.id.tv_lunar, "ÂL: ${lunar.shortLabel()} · $dayCanChi")
                    views.setTextColor(R.id.tv_lunar, textColor)
                    views.setTextViewText(R.id.tv_day_quality, "● $quality · $truc")
                    views.setTextColor(R.id.tv_day_quality, accentColor)
                    views.setTextViewText(R.id.tv_hoang_dao, "Giờ tốt: $goodHours")
                    views.setTextColor(R.id.tv_hoang_dao, subTextColor)

                    views.setInt(R.id.area_system, "setBackgroundResource", pillBgRes)
                    views.setTextViewText(
                        R.id.tv_lunar_extra,
                        if (holiday != null) "Lễ: $holiday" else "Xuất hành: Hỷ Thần $hy"
                    )
                    views.setTextColor(R.id.tv_lunar_extra, subTextColor)
                    views.setViewVisibility(R.id.tv_battery, if (showBattery) View.VISIBLE else View.GONE)
                    views.setTextViewText(
                        R.id.tv_battery,
                        String.format(Locale.US, "● %d%% · %.0f°C", stats.batteryLevel, stats.batteryTempC)
                    )
                }

                "monthGrid" -> {
                    val weekOfYear = now.get(Calendar.WEEK_OF_YEAR)
                    val yearNum = now.get(Calendar.YEAR)
                    views.setTextViewText(R.id.tv_date, weekdayStr)
                    views.setTextColor(R.id.tv_date, textColor)
                    views.setTextViewText(R.id.tv_cal_day, "$dayNum")
                    views.setTextColor(R.id.tv_cal_day, textColor)
                    views.setTextViewText(R.id.tv_cal_week, "Tuần $weekOfYear · $monthNum/$yearNum")
                    views.setTextColor(R.id.tv_cal_week, subTextColor)

                    val lunarLabel = if (lunar.day <= 10) "Mùng ${lunar.day} tháng ${lunar.month}" else "${lunar.day} tháng ${lunar.month}"
                    views.setTextViewText(R.id.tv_lunar, lunarLabel)
                    val mCanChi = LunarCalendarHelper.getMonthCanChi(lunar.month, lunar.year)
                    views.setTextViewText(R.id.tv_lunar_canchi, "Ngày $dayCanChi\nTháng $mCanChi")
                    views.setTextColor(R.id.tv_lunar_canchi, subTextColor)

                    val quality = LunarCalendarHelper.getDayQuality(lunar.month, lunar.julianDay)
                    val goodHours = LunarCalendarHelper.getAuspiciousHours(lunar.julianDay)
                        .take(3)
                        .joinToString(", ") { it.substringBefore(" ") }
                    views.setTextViewText(R.id.tv_day_quality, "● $quality")
                    views.setTextColor(R.id.tv_day_quality, accentColor)
                    views.setTextViewText(R.id.tv_hoang_dao, "Giờ tốt: $goodHours")
                    views.setTextColor(R.id.tv_hoang_dao, subTextColor)

                    views.setInt(R.id.area_calendar_grid, "setBackgroundResource", cardBgRes)
                    views.setTextViewText(R.id.tv_cal_month, "Tháng $monthNum · $yearNum")
                    views.setTextColor(R.id.tv_cal_month, textColor)

                    val cellIds = intArrayOf(
                        R.id.mc_0, R.id.mc_1, R.id.mc_2, R.id.mc_3, R.id.mc_4, R.id.mc_5, R.id.mc_6,
                        R.id.mc_7, R.id.mc_8, R.id.mc_9, R.id.mc_10, R.id.mc_11, R.id.mc_12, R.id.mc_13,
                        R.id.mc_14, R.id.mc_15, R.id.mc_16, R.id.mc_17, R.id.mc_18, R.id.mc_19, R.id.mc_20,
                        R.id.mc_21, R.id.mc_22, R.id.mc_23, R.id.mc_24, R.id.mc_25, R.id.mc_26, R.id.mc_27,
                        R.id.mc_28, R.id.mc_29, R.id.mc_30, R.id.mc_31, R.id.mc_32, R.id.mc_33, R.id.mc_34,
                        R.id.mc_35, R.id.mc_36, R.id.mc_37, R.id.mc_38, R.id.mc_39, R.id.mc_40, R.id.mc_41
                    )
                    val mStart = (now.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, 1) }
                    val dowFirst = mStart.get(Calendar.DAY_OF_WEEK)
                    val offsetBack = if (dowFirst == Calendar.SUNDAY) 6 else (dowFirst - Calendar.MONDAY)
                    mStart.add(Calendar.DAY_OF_MONTH, -offsetBack)
                    val dimColor = Color.argb(105, Color.red(textColor), Color.green(textColor), Color.blue(textColor))
                    val sunColor = Color.parseColor("#EF4444")

                    for (i in cellIds.indices) {
                        val c = (mStart.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, i) }
                        val inCurMonth = c.get(Calendar.MONTH) + 1 == monthNum
                        val isToday = inCurMonth && c.get(Calendar.DAY_OF_MONTH) == dayNum
                        val dS = c.get(Calendar.DAY_OF_MONTH)
                        val lD = LunarCalendarHelper.solarToLunar(c)
                        val lStr = if (lD.day == 1) "1/${lD.month}" else "${lD.day}"
                        views.setTextViewText(cellIds[i], "$dS\n$lStr")
                        if (isToday) {
                            views.setInt(cellIds[i], "setBackgroundResource", R.drawable.bg_today_circle)
                            views.setTextColor(cellIds[i], Color.WHITE)
                        } else {
                            views.setInt(cellIds[i], "setBackgroundResource", 0)
                            val col = when {
                                !inCurMonth -> dimColor
                                i % 7 == 6 -> sunColor
                                else -> textColor
                            }
                            views.setTextColor(cellIds[i], col)
                        }
                    }
                }

                "vnDashboard" -> {
                    val (greeting, quote) = LunarCalendarHelper.getGreetingAndQuote(now)
                    views.setImageViewResource(
                        R.id.iv_vn_map,
                        if (isLight) R.drawable.ic_vn_map_light else R.drawable.ic_vn_map
                    )
                    views.setTextViewText(R.id.tv_greeting, greeting)
                    views.setTextColor(R.id.tv_greeting, textColor)
                    views.setTextViewText(R.id.tv_quote, "“$quote”")
                    views.setTextColor(R.id.tv_quote, subTextColor)

                    views.setCharSequence(R.id.tv_clock, "setFormat24Hour", clockPattern)
                    views.setCharSequence(R.id.tv_clock, "setFormat12Hour", clockPattern)
                    views.setTextViewTextSize(R.id.tv_clock, TypedValue.COMPLEX_UNIT_SP, 28f * finalClockScale)
                    views.setTextColor(R.id.tv_clock, textColor)

                    val weekOfYear = now.get(Calendar.WEEK_OF_YEAR)
                    views.setTextViewText(R.id.tv_cal_day, "$dayNum")
                    views.setTextViewText(R.id.tv_date, "$weekdayStr · W$weekOfYear · T$monthNum/${now.get(Calendar.YEAR)}")
                    views.setTextColor(R.id.tv_date, textColor)

                    val quality = LunarCalendarHelper.getDayQuality(lunar.month, lunar.julianDay)
                    views.setTextViewText(R.id.tv_lunar, "ÂL ${lunar.shortLabel()} · $dayCanChi · ${quality.removePrefix("Ngày ")}")
                    views.setTextColor(R.id.tv_lunar, accentColor)

                    val goodHours = LunarCalendarHelper.getAuspiciousHours(lunar.julianDay)
                        .take(3).joinToString(", ") { it.substringBefore(" ") }
                    views.setTextViewText(R.id.tv_lunar_extra, "● Giờ tốt: $goodHours · Pin ${stats.batteryLevel}%")
                    views.setTextColor(R.id.tv_lunar_extra, subTextColor)

                    views.setInt(R.id.area_weather, "setBackgroundResource", cardBgRes)
                    views.setViewVisibility(R.id.area_weather, if (showWeather) View.VISIBLE else View.GONE)
                    views.setImageViewBitmap(R.id.iv_weather_icon, weatherIconBmp)
                    views.setTextViewText(R.id.tv_weather_temp, weatherTemp)
                    views.setTextColor(R.id.tv_weather_temp, textColor)
                    views.setTextViewText(R.id.tv_weather_desc, weatherCond)
                    views.setTextColor(R.id.tv_weather_desc, textColor)
                    views.setTextViewText(R.id.tv_location, "$weatherLoc · Ẩm $weatherHumidity%")
                    views.setTextColor(R.id.tv_location, subTextColor)

                    val slotIds = intArrayOf(R.id.tv_slot_0, R.id.tv_slot_1, R.id.tv_slot_2)
                    try {
                        val hArr = JSONArray(weatherHourlyJson)
                        for (i in slotIds.indices) {
                            val idx = (i + 1) * 3 - 1
                            if (idx < hArr.length()) {
                                val obj = hArr.getJSONObject(idx)
                                views.setTextViewText(slotIds[i], "${obj.optString("label")}\n${obj.optInt("temp")}°")
                            }
                            views.setTextColor(slotIds[i], subTextColor)
                        }
                    } catch (_: Exception) {
                    }
                }

                "countdownCard" -> {
                    val events = LunarCalendarHelper.getUpcomingEvents(now, notesJson, maxCount = 4)
                    views.setInt(R.id.area_clock, "setBackgroundResource", cardBgRes)
                    if (events.isNotEmpty()) {
                        val first = events[0]
                        views.setTextViewText(R.id.tv_cd_days, "${first.daysLeft}")
                        views.setTextColor(R.id.tv_cd_days, textColor)
                        views.setTextViewText(R.id.tv_cd_title, first.title)
                        views.setTextColor(R.id.tv_cd_title, textColor)
                        val tag = if (first.isLunar) "ÂL" else "DL"
                        val noteSub = if (first.daysLeft == 0) "Hôm nay!" else "$tag ${first.dateBadge}"
                        views.setTextViewText(R.id.tv_cd_date, noteSub)
                        views.setTextColor(R.id.tv_cd_date, accentColor)
                    }

                    views.setCharSequence(R.id.tv_clock, "setFormat24Hour", clockPattern)
                    views.setCharSequence(R.id.tv_clock, "setFormat12Hour", clockPattern)
                    views.setTextColor(R.id.tv_clock, textColor)
                    views.setTextViewText(R.id.tv_battery, "● ${stats.batteryLevel}% · $weatherTemp")

                    val rowIds = intArrayOf(R.id.cd_row_0, R.id.cd_row_1, R.id.cd_row_2)
                    val titleIds = intArrayOf(R.id.cd_title_0, R.id.cd_title_1, R.id.cd_title_2)
                    val daysIds = intArrayOf(R.id.cd_days_0, R.id.cd_days_1, R.id.cd_days_2)
                    for (i in rowIds.indices) {
                        views.setInt(rowIds[i], "setBackgroundResource", cardBgRes)
                        if (i + 1 < events.size) {
                            val ev = events[i + 1]
                            val tag = if (ev.isLunar) "ÂL" else "DL"
                            views.setViewVisibility(rowIds[i], View.VISIBLE)
                            views.setTextViewText(titleIds[i], "${ev.title}\n$tag ${ev.dateBadge}")
                            views.setTextColor(titleIds[i], textColor)
                            views.setTextViewText(daysIds[i], "${ev.daysLeft} ngày")
                            views.setTextColor(daysIds[i], accentColor)
                        } else {
                            views.setViewVisibility(rowIds[i], View.INVISIBLE)
                        }
                    }
                }

                else -> {
                    // Kiểu mới: Thông số hệ thống — TextClock + XML Card + ProgressBar thật (không bao giờ méo)
                    views.setCharSequence(R.id.tv_clock, "setFormat24Hour", clockPattern)
                    views.setCharSequence(R.id.tv_clock, "setFormat12Hour", clockPattern)
                    val baseClockSp = if (showSeconds) 30f else 38f
                    views.setTextViewTextSize(R.id.tv_clock, TypedValue.COMPLEX_UNIT_SP, baseClockSp * finalClockScale)
                    views.setTextColor(R.id.tv_clock, textColor)

                    views.setTextViewText(R.id.tv_date, "$weekdayStr, $dayNum tháng $monthNum")
                    views.setTextColor(R.id.tv_date, textColor)

                    views.setViewVisibility(R.id.tv_lunar, if (showLunar) View.VISIBLE else View.GONE)
                    views.setTextViewText(R.id.tv_lunar, "Âm lịch: ${lunar.shortLabel()} · $dayCanChi")
                    views.setTextColor(R.id.tv_lunar, subTextColor)

                    views.setViewVisibility(R.id.iv_weather_icon, if (showWeather) View.VISIBLE else View.GONE)
                    views.setViewVisibility(R.id.tv_weather_temp, if (showWeather) View.VISIBLE else View.GONE)
                    views.setViewVisibility(R.id.tv_location, if (showWeather) View.VISIBLE else View.GONE)
                    views.setImageViewBitmap(R.id.iv_weather_icon, weatherIconBmp)
                    views.setTextViewText(R.id.tv_weather_temp, weatherTemp)
                    views.setTextColor(R.id.tv_weather_temp, textColor)
                    views.setTextViewText(R.id.tv_location, weatherLoc)
                    views.setTextColor(R.id.tv_location, subTextColor)

                    views.setInt(R.id.card_battery, "setBackgroundResource", cardBgRes)
                    views.setViewVisibility(R.id.card_battery, if (showBattery) View.VISIBLE else View.GONE)
                    views.setTextViewText(R.id.lbl_battery, if (stats.isCharging) "● PIN ⚡" else "● PIN")
                    views.setTextViewText(R.id.tv_battery, "${stats.batteryLevel}%")
                    views.setTextColor(R.id.tv_battery, textColor)
                    views.setProgressBar(R.id.pb_battery, 100, stats.batteryLevel.coerceIn(0, 100), false)

                    views.setInt(R.id.card_temp, "setBackgroundResource", cardBgRes)
                    views.setViewVisibility(R.id.card_temp, if (showTemp) View.VISIBLE else View.GONE)
                    views.setTextViewText(R.id.tv_temp, String.format(Locale.US, "%.1f°C", stats.batteryTempC))
                    views.setTextColor(R.id.tv_temp, textColor)
                    val tempProg = (((stats.batteryTempC - 20.0) / 30.0) * 100).toInt().coerceIn(5, 100)
                    views.setProgressBar(R.id.pb_temp, 100, tempProg, false)

                    val ramPct = if (stats.ramTotalGb > 0) {
                        ((stats.ramUsedGb / stats.ramTotalGb) * 100).toInt().coerceIn(5, 100)
                    } else 50
                    views.setInt(R.id.card_ram, "setBackgroundResource", cardBgRes)
                    views.setViewVisibility(R.id.card_ram, if (showRam) View.VISIBLE else View.GONE)
                    views.setTextViewText(R.id.tv_ram, "$ramPct%")
                    views.setTextColor(R.id.tv_ram, textColor)
                    views.setProgressBar(R.id.pb_ram, 100, ramPct, false)

                    val freePct = if (stats.storageTotalGb > 0) {
                        ((stats.storageFreeGb / stats.storageTotalGb) * 100).toInt().coerceIn(5, 100)
                    } else 60
                    views.setInt(R.id.card_storage, "setBackgroundResource", cardBgRes)
                    views.setViewVisibility(R.id.card_storage, if (showStorage) View.VISIBLE else View.GONE)
                    views.setTextViewText(R.id.tv_storage, String.format(Locale.US, "%.0f GB", stats.storageFreeGb))
                    views.setTextColor(R.id.tv_storage, textColor)
                    views.setProgressBar(R.id.pb_storage, 100, freePct, false)

                    val weekTextIds = intArrayOf(
                        R.id.week_day_0, R.id.week_day_1, R.id.week_day_2, R.id.week_day_3,
                        R.id.week_day_4, R.id.week_day_5, R.id.week_day_6
                    )
                    populateSystemWeekRow(
                        views = views,
                        textIds = weekTextIds,
                        mode = weekRowMode,
                        dailyJson = weatherDailyJson,
                        showLunar = showLunar,
                        textColor = textColor,
                        subTextColor = subTextColor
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
                    val launch = Intent(context, MainActivity::class.java).apply {
                        action = Intent.ACTION_VIEW
                        data = Uri.parse("pmlwidget://open?tab=$tab")
                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
                    }
                    return PendingIntent.getActivity(
                        context,
                        tab.hashCode(),
                        launch,
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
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
                    "materialYou" -> {
                        views.setOnClickPendingIntent(R.id.area_clock, tabIntent("widget"))
                        views.setOnClickPendingIntent(R.id.area_weather, tabIntent("weather"))
                        views.setOnClickPendingIntent(R.id.card_date_pill, tabIntent("calendar"))
                        views.setOnClickPendingIntent(R.id.area_system, tabIntent("system"))
                    }
                    "bentoGrid" -> {
                        views.setOnClickPendingIntent(R.id.area_clock, tabIntent("calendar"))
                        views.setOnClickPendingIntent(R.id.area_weather, tabIntent("weather"))
                        views.setOnClickPendingIntent(R.id.area_system, tabIntent("system"))
                        views.setOnClickPendingIntent(R.id.area_forecast, tabIntent("weather"))
                    }
                    "minimalZen" -> {
                        views.setOnClickPendingIntent(R.id.area_clock, tabIntent("widget"))
                        views.setOnClickPendingIntent(R.id.area_weather, tabIntent("weather"))
                        views.setOnClickPendingIntent(R.id.tv_lunar, tabIntent("calendar"))
                        views.setOnClickPendingIntent(R.id.area_system, tabIntent("system"))
                    }
                    "hourlyPro" -> {
                        views.setOnClickPendingIntent(R.id.area_clock, tabIntent("calendar"))
                        views.setOnClickPendingIntent(R.id.area_weather, tabIntent("weather"))
                        views.setOnClickPendingIntent(R.id.area_forecast, tabIntent("weather"))
                    }
                    "analogDash" -> {
                        views.setOnClickPendingIntent(R.id.area_clock, tabIntent("widget"))
                        views.setOnClickPendingIntent(R.id.area_weather, tabIntent("weather"))
                        views.setOnClickPendingIntent(R.id.tv_lunar, tabIntent("calendar"))
                        views.setOnClickPendingIntent(R.id.area_system, tabIntent("system"))
                    }
                    "analogClassic" -> {
                        views.setOnClickPendingIntent(R.id.area_clock, tabIntent("widget"))
                        views.setOnClickPendingIntent(R.id.tv_lunar, tabIntent("calendar"))
                        views.setOnClickPendingIntent(R.id.area_forecast, tabIntent("weather"))
                        views.setOnClickPendingIntent(R.id.area_weather, tabIntent("weather"))
                    }
                    "analogBento" -> {
                        views.setOnClickPendingIntent(R.id.area_clock, tabIntent("calendar"))
                        views.setOnClickPendingIntent(R.id.area_weather, tabIntent("weather"))
                        views.setOnClickPendingIntent(R.id.area_system, tabIntent("system"))
                    }
                    "analogMinimal" -> {
                        views.setOnClickPendingIntent(R.id.area_clock, tabIntent("widget"))
                        views.setOnClickPendingIntent(R.id.area_cal, tabIntent("calendar"))
                        views.setOnClickPendingIntent(R.id.area_weather, tabIntent("weather"))
                    }
                    "lunarCalendar" -> {
                        views.setOnClickPendingIntent(R.id.area_clock, tabIntent("calendar"))
                        views.setOnClickPendingIntent(R.id.area_weather, tabIntent("weather"))
                        views.setOnClickPendingIntent(R.id.area_system, tabIntent("system"))
                    }
                    "monthGrid" -> {
                        views.setOnClickPendingIntent(R.id.area_clock, tabIntent("calendar"))
                        views.setOnClickPendingIntent(R.id.area_calendar_grid, tabIntent("calendar"))
                    }
                    "vnDashboard" -> {
                        views.setOnClickPendingIntent(R.id.area_clock, tabIntent("calendar"))
                        views.setOnClickPendingIntent(R.id.area_weather, tabIntent("weather"))
                    }
                    "countdownCard" -> {
                        views.setOnClickPendingIntent(R.id.area_clock, tabIntent("calendar"))
                        views.setOnClickPendingIntent(R.id.area_countdown_list, tabIntent("calendar"))
                    }
                }
            }

            return views
        }

        private fun populateSystemWeekRow(
            views: RemoteViews,
            textIds: IntArray,
            mode: String,
            dailyJson: String,
            showLunar: Boolean,
            textColor: Int,
            subTextColor: Int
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
                            views.setTextViewText(textIds[i], "$wd\n$emoji\n$maxT°")
                            if (i == 0) {
                                views.setInt(textIds[i], "setBackgroundResource", R.drawable.bg_today_pill)
                                views.setTextColor(textIds[i], Color.WHITE)
                            } else {
                                views.setInt(textIds[i], "setBackgroundResource", 0)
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
                    views.setInt(textIds[i], "setBackgroundResource", R.drawable.bg_today_pill)
                    views.setTextColor(textIds[i], Color.WHITE)
                } else {
                    views.setInt(textIds[i], "setBackgroundResource", 0)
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
                            WidgetGraphicsHelper.createWeatherIconBitmap(code, true, 56)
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

        private fun populateHourlyRow(
            views: RemoteViews,
            timeIds: IntArray,
            iconIds: IntArray,
            tempIds: IntArray,
            hourlyJson: String,
            textColor: Int,
            subTextColor: Int
        ) {
            try {
                val arr = JSONArray(hourlyJson)
                for (i in timeIds.indices) {
                    if (i < arr.length()) {
                        val item = arr.getJSONObject(i)
                        val lbl = item.optString("label", "--h")
                        val t = item.optInt("temp", 25)
                        val code = item.optInt("code", 2)
                        val isDay = item.optBoolean("isDay", true)
                        views.setTextViewText(timeIds[i], lbl)
                        views.setTextColor(timeIds[i], subTextColor)
                        views.setImageViewBitmap(
                            iconIds[i],
                            WidgetGraphicsHelper.createWeatherIconBitmap(code, isDay, 56)
                        )
                        views.setTextViewText(tempIds[i], "$t°")
                        views.setTextColor(tempIds[i], textColor)
                    } else {
                        views.setTextViewText(timeIds[i], "")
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
        WidgetRefreshJobService.schedule(context)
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
        WidgetRefreshJobService.schedule(context)
        WidgetRealtimeService.syncServiceState(context)
    }

    override fun onDisabled(context: Context) {
        super.onDisabled(context)
        WidgetRefreshJobService.cancel(context)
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
                PmlMiniWidgetProvider.updateAllMiniWidgets(context)
                scheduleMidnightRefresh(context)
            }
            ACTION_REFRESH_WIDGET -> {
                updateAllWidgets(context)
                val pending = goAsync()
                Thread {
                    try {
                        if (SystemStatsHelper.fetchAndSaveWeather(context, force = true)) {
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
