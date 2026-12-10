package vn.pml.widget.pml_widget

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import org.json.JSONArray
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

class WeatherTabView(
    context: Context,
    private val onRefreshClicked: () -> Unit
) : ScrollView(context) {

    private val content = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        val h = UiHelper.dp(context, 16f)
        val top = UiHelper.dp(context, 10f)
        val bot = UiHelper.dp(context, 24f)
        setPadding(h, top, h, bot)
    }

    init {
        isVerticalScrollBarEnabled = false
        addView(content)
        refreshUi()
    }

    fun refreshUi(isLoading: Boolean = false) {
        content.removeAllViews()
        val pal = UiHelper.palette(context)
        val prefs = context.getSharedPreferences("HomeWidgetPreferences", Context.MODE_PRIVATE)

        val loc = prefs.getString("weather_location", "Đang xác định vị trí...") ?: "Đang xác định vị trí..."
        val temp = prefs.getString("weather_temp", "--°") ?: "--°"
        val feels = prefs.getString("weather_feels", "--°C") ?: "--°C"
        val cond = prefs.getString("weather_condition", "Kéo hoặc bấm làm mới") ?: "Ổn định"
        val code = SystemStatsHelper.readIntSafe(prefs.all["weather_code"], 2)
        val isDay = SystemStatsHelper.readIntSafe(prefs.all["weather_is_day"], 1) == 1
        val humidity = SystemStatsHelper.readIntSafe(prefs.all["weather_humidity"], 70)
        val wind = prefs.getString("weather_wind", "-- km/h") ?: "-- km/h"
        val updatedMs = prefs.getLong("weather_updated_ms", 0L)

        // Hero Weather Card
        val heroCard = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            val pad = UiHelper.dp(context, 18f)
            setPadding(pad, pad, pad, pad)
            background = UiHelper.roundedBox(
                fillColor = if (pal.isDark) Color.parseColor("#2A0EA5E9") else Color.parseColor("#240EA5E9"),
                radiusPx = UiHelper.dp(context, 22f),
                strokeColor = pal.cardBorder,
                strokePx = 1
            )
        }

        val topRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val tvLoc = TextView(context).apply {
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            text = "● $loc"
            setTextColor(pal.textPrimary)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 17f)
            setTypeface(typeface, Typeface.BOLD)
        }
        val btnRefresh = TextView(context).apply {
            text = if (isLoading) "..." else "↻ Làm mới"
            setTextColor(pal.accent)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
            setTypeface(typeface, Typeface.BOLD)
            setPadding(UiHelper.dp(context, 10f), UiHelper.dp(context, 6f), UiHelper.dp(context, 4f), UiHelper.dp(context, 6f))
            setOnClickListener { if (!isLoading) onRefreshClicked() }
        }
        topRow.addView(tvLoc)
        topRow.addView(btnRefresh)
        heroCard.addView(topRow)

        val midRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, UiHelper.dp(context, 12f), 0, UiHelper.dp(context, 14f))
        }
        val ivIcon = ImageView(context).apply {
            val sz = UiHelper.dp(context, 62f)
            layoutParams = LinearLayout.LayoutParams(sz, sz)
            setImageBitmap(WidgetGraphicsHelper.createWeatherIconBitmap(code, isDay, 128))
        }
        val tempCol = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(UiHelper.dp(context, 16f), 0, 0, 0)
        }
        val tvTemp = TextView(context).apply {
            text = if (temp.endsWith("C")) temp else "${temp}C"
            setTextColor(pal.textPrimary)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 40f)
            setTypeface(typeface, Typeface.BOLD)
            includeFontPadding = false
        }
        val tvCond = TextView(context).apply {
            text = cond
            setTextColor(pal.textSecondary)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            setTypeface(typeface, Typeface.BOLD)
        }
        tempCol.addView(tvTemp)
        tempCol.addView(tvCond)
        midRow.addView(ivIcon)
        midRow.addView(tempCol)
        heroCard.addView(midRow)

        val metricsRow = LinearLayout(context).apply {
            orientation = LinearLayout.HORIZONTAL
        }
        metricsRow.addView(miniStat("Cảm nhận", feels, pal))
        metricsRow.addView(miniStat("Độ ẩm", "$humidity%", pal))
        metricsRow.addView(miniStat("Gió", wind, pal))
        heroCard.addView(metricsRow)

        if (updatedMs > 0L) {
            val sdf = SimpleDateFormat("HH:mm dd/MM", Locale.US)
            val tvUp = TextView(context).apply {
                text = "Cập nhật lúc ${sdf.format(updatedMs)} (Open-Meteo)"
                setTextColor(pal.textSecondary)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
                setPadding(0, UiHelper.dp(context, 10f), 0, 0)
            }
            heroCard.addView(tvUp)
        }
        content.addView(heroCard)

        // Hourly forecast
        val hourlyJson = prefs.getString("weather_hourly_json", "[]") ?: "[]"
        try {
            val arr = JSONArray(hourlyJson)
            if (arr.length() > 0) {
                content.addView(UiHelper.sectionTitle(context, "Theo giờ", pal))
                val hScroll = HorizontalScrollView(context).apply {
                    isHorizontalScrollBarEnabled = false
                }
                val hRow = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
                for (i in 0 until arr.length()) {
                    val item = arr.getJSONObject(i)
                    val card = LinearLayout(context).apply {
                        orientation = LinearLayout.VERTICAL
                        gravity = Gravity.CENTER
                        layoutParams = LinearLayout.LayoutParams(
                            UiHelper.dp(context, 66f),
                            UiHelper.dp(context, 100f)
                        ).apply { marginEnd = UiHelper.dp(context, 8f) }
                        setPadding(UiHelper.dp(context, 6f), UiHelper.dp(context, 8f), UiHelper.dp(context, 6f), UiHelper.dp(context, 8f))
                        background = UiHelper.roundedBox(pal.cardBg, UiHelper.dp(context, 15f), pal.cardBorder, 1)
                    }
                    card.addView(TextView(context).apply {
                        text = item.optString("label", "")
                        setTextColor(pal.textSecondary)
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
                    })
                    card.addView(ImageView(context).apply {
                        val s = UiHelper.dp(context, 28f)
                        layoutParams = LinearLayout.LayoutParams(s, s).apply {
                            topMargin = UiHelper.dp(context, 6f)
                            bottomMargin = UiHelper.dp(context, 6f)
                        }
                        setImageBitmap(
                            WidgetGraphicsHelper.createWeatherIconBitmap(
                                item.optInt("code", 2),
                                item.optBoolean("isDay", true),
                                64
                            )
                        )
                    })
                    card.addView(TextView(context).apply {
                        text = "${item.optInt("temp")}°"
                        setTextColor(pal.textPrimary)
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 13.5f)
                        setTypeface(typeface, Typeface.BOLD)
                    })
                    hRow.addView(card)
                }
                hScroll.addView(hRow)
                content.addView(hScroll)
            }
        } catch (_: Exception) {
        }

        // Daily 7-day forecast
        val dailyJson = prefs.getString("weather_daily_json", "[]") ?: "[]"
        try {
            val dArr = JSONArray(dailyJson)
            if (dArr.length() > 0) {
                content.addView(UiHelper.sectionTitle(context, "7 ngày tới", pal))
                val dailyCard = UiHelper.cardContainer(context, pal, 6f)
                val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
                val today = Calendar.getInstance()
                for (i in 0 until dArr.length()) {
                    if (i > 0) dailyCard.addView(UiHelper.hairlineDivider(context, pal))
                    val item = dArr.getJSONObject(i)
                    val dateStr = item.optString("date", "")
                    val cal = Calendar.getInstance().apply {
                        sdf.parse(dateStr.take(10))?.let { time = it }
                    }
                    val isToday = cal.get(Calendar.YEAR) == today.get(Calendar.YEAR) &&
                        cal.get(Calendar.DAY_OF_YEAR) == today.get(Calendar.DAY_OF_YEAR)
                    val dCode = item.optInt("weatherCode", 2)
                    val minT = Math.round(item.optDouble("tempMin", 20.0))
                    val maxT = Math.round(item.optDouble("tempMax", 28.0))

                    val row = LinearLayout(context).apply {
                        orientation = LinearLayout.HORIZONTAL
                        gravity = Gravity.CENTER_VERTICAL
                        setPadding(UiHelper.dp(context, 10f), UiHelper.dp(context, 10f), UiHelper.dp(context, 10f), UiHelper.dp(context, 10f))
                    }
                    row.addView(ImageView(context).apply {
                        val s = UiHelper.dp(context, 30f)
                        layoutParams = LinearLayout.LayoutParams(s, s).apply {
                            marginEnd = UiHelper.dp(context, 12f)
                        }
                        setImageBitmap(WidgetGraphicsHelper.createWeatherIconBitmap(dCode, true, 64))
                    })
                    val textCol = LinearLayout(context).apply {
                        layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                        orientation = LinearLayout.VERTICAL
                    }
                    val dd = cal.get(Calendar.DAY_OF_MONTH)
                    val mm = cal.get(Calendar.MONTH) + 1
                    textCol.addView(TextView(context).apply {
                        text = if (isToday) "Hôm nay ($dd/$mm)" else "${LunarCalendarHelper.weekdayName(cal)} ($dd/$mm)"
                        setTextColor(pal.textPrimary)
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
                        setTypeface(typeface, if (isToday) Typeface.BOLD else Typeface.NORMAL)
                    })
                    textCol.addView(TextView(context).apply {
                        text = SystemStatsHelper.describeWmo(dCode)
                        setTextColor(pal.textSecondary)
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
                    })
                    row.addView(textCol)
                    row.addView(TextView(context).apply {
                        text = "$minT° / $maxT°"
                        setTextColor(pal.textPrimary)
                        setTextSize(TypedValue.COMPLEX_UNIT_SP, 14.5f)
                        setTypeface(typeface, Typeface.BOLD)
                    })
                    dailyCard.addView(row)
                }
                content.addView(dailyCard)
            }
        } catch (_: Exception) {
        }
    }

    private fun miniStat(label: String, value: String, pal: AppPalette): View {
        return LinearLayout(context).apply {
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
            orientation = LinearLayout.VERTICAL
            addView(TextView(context).apply {
                text = label
                setTextColor(pal.textSecondary)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
            })
            addView(TextView(context).apply {
                text = value
                setTextColor(pal.textPrimary)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 15.5f)
                setTypeface(typeface, Typeface.BOLD)
            })
        }
    }
}
