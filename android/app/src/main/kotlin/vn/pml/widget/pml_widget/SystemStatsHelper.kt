package vn.pml.widget.pml_widget

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Environment
import android.os.StatFs
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale

data class NativeSystemStats(
    val batteryLevel: Int,
    val isCharging: Boolean,
    val batteryTempC: Double,
    val ramUsedGb: Double,
    val ramTotalGb: Double,
    val storageFreeGb: Double,
    val storageTotalGb: Double
)

object SystemStatsHelper {
    fun readStats(context: Context): NativeSystemStats {
        val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val batteryPct = if (level >= 0 && scale > 0) (level * 100) / scale else 85

        val status = intent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL

        val tempRaw = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 330) ?: 330
        val tempC = tempRaw / 10.0

        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am.getMemoryInfo(memInfo)
        val totalRamGb = memInfo.totalMem / (1024.0 * 1024.0 * 1024.0)
        val usedRamGb = (memInfo.totalMem - memInfo.availMem) / (1024.0 * 1024.0 * 1024.0)

        val stat = StatFs(Environment.getDataDirectory().path)
        val totalStorageGb = stat.totalBytes / (1024.0 * 1024.0 * 1024.0)
        val freeStorageGb = stat.availableBytes / (1024.0 * 1024.0 * 1024.0)

        return NativeSystemStats(
            batteryLevel = batteryPct,
            isCharging = isCharging,
            batteryTempC = tempC,
            ramUsedGb = usedRamGb,
            ramTotalGb = totalRamGb,
            storageFreeGb = freeStorageGb,
            storageTotalGb = totalStorageGb
        )
    }

    fun fetchAndSaveWeather(context: Context, force: Boolean = false): Boolean {
        var conn: HttpURLConnection? = null
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            if (!caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)) return false

            val prefs = context.getSharedPreferences("HomeWidgetPreferences", Context.MODE_PRIVATE)
            val nowMs = System.currentTimeMillis()
            val lastUpdate = prefs.getLong("weather_updated_ms", 0L)
            if (!force && nowMs - lastUpdate < 20 * 60 * 1000L) {
                return false
            }

            val lat = readDoubleSafe(prefs.all["weather_lat"], 21.0285)
            val lon = readDoubleSafe(prefs.all["weather_lon"], 105.8542)

            val urlStr = String.format(
                Locale.US,
                "https://api.open-meteo.com/v1/forecast?latitude=%.4f&longitude=%.4f" +
                    "&current=temperature_2m,relative_humidity_2m,is_day,weather_code,wind_speed_10m" +
                    "&daily=weather_code,temperature_2m_max,temperature_2m_min&timezone=auto&forecast_days=7",
                lat,
                lon
            )
            conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                connectTimeout = 7000
                readTimeout = 7000
                requestMethod = "GET"
            }
            if (conn.responseCode != 200) return false
            val body = conn.inputStream.bufferedReader().use { it.readText() }
            val json = JSONObject(body)
            val current = json.getJSONObject("current")
            val temp = Math.round(current.getDouble("temperature_2m")).toInt()
            val code = current.getInt("weather_code")
            val isDay = current.optInt("is_day", 1) == 1
            val humidity = current.optInt("relative_humidity_2m", 70)
            val wind = Math.round(current.optDouble("wind_speed_10m", 10.0)).toInt()

            val daily = json.getJSONObject("daily")
            val dTimes = daily.getJSONArray("time")
            val dMax = daily.getJSONArray("temperature_2m_max")
            val dMin = daily.getJSONArray("temperature_2m_min")
            val dCodes = daily.getJSONArray("weather_code")
            val dailyArr = JSONArray()
            for (i in 0 until dTimes.length()) {
                dailyArr.put(
                    JSONObject().apply {
                        put("date", dTimes.getString(i))
                        put("tempMax", dMax.getDouble(i))
                        put("tempMin", dMin.getDouble(i))
                        put("weatherCode", dCodes.getInt(i))
                    }
                )
            }

            prefs.edit().apply {
                putString("weather_temp", "${temp}°")
                putString("weather_condition", describeWmo(code))
                putString("weather_emoji", emojiWmo(code, isDay))
                putInt("weather_code", code)
                putInt("weather_humidity", humidity)
                putString("weather_wind", "$wind km/h")
                putString("weather_daily_json", dailyArr.toString())
                putLong("weather_updated_ms", nowMs)
                apply()
            }
            true
        } catch (_: Exception) {
            false
        } finally {
            conn?.disconnect()
        }
    }

    fun readDoubleSafe(raw: Any?, fallback: Double): Double {
        return when (raw) {
            is Double -> raw
            is Float -> raw.toDouble()
            is Int -> raw.toDouble()
            is Long -> {
                val decoded = java.lang.Double.longBitsToDouble(raw)
                if (!decoded.isNaN() && decoded in -1000.0..1000.0) decoded else raw.toDouble()
            }
            is String -> raw.toDoubleOrNull() ?: fallback
            else -> fallback
        }
    }

    fun readIntSafe(raw: Any?, fallback: Int): Int {
        return when (raw) {
            is Int -> raw
            is Long -> raw.toInt()
            is Float -> raw.toInt()
            is Double -> raw.toInt()
            is String -> raw.toIntOrNull() ?: fallback
            else -> fallback
        }
    }

    fun describeWmo(code: Int): String {
        return when {
            code == 0 -> "Trời quang"
            code == 1 -> "Ít mây"
            code == 2 -> "Có mây"
            code == 3 -> "Nhiều mây"
            code == 45 || code == 48 -> "Sương mù"
            code in 51..55 -> "Mưa phùn"
            code in 61..67 -> "Mưa rào"
            code in 71..77 -> "Tuyết rơi"
            code in 80..82 -> "Mưa rào lớn"
            code >= 95 -> "Dông bão"
            else -> "Ổn định"
        }
    }

    fun emojiWmo(code: Int, isDay: Boolean = true): String {
        return when {
            code == 0 || code == 1 -> if (isDay) "☀️" else "🌙"
            code == 2 -> if (isDay) "⛅" else "☁️"
            code == 3 -> "☁️"
            code == 45 || code == 48 -> "🌫️"
            code in 51..67 -> "🌧️"
            code in 80..82 -> "🌦️"
            code >= 95 -> "⛈️"
            else -> if (isDay) "🌤️" else "🌙"
        }
    }
}
