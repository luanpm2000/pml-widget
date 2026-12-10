package vn.pml.widget.pml_widget

import android.app.ActivityManager
import android.app.usage.StorageStatsManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Environment
import android.os.StatFs
import android.os.storage.StorageManager
import org.json.JSONArray
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Calendar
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

        var totalStorageGb: Double
        var freeStorageGb: Double
        try {
            val ssm = context.getSystemService(Context.STORAGE_STATS_SERVICE) as StorageStatsManager
            totalStorageGb = ssm.getTotalBytes(StorageManager.UUID_DEFAULT) / 1_000_000_000.0
            freeStorageGb = ssm.getFreeBytes(StorageManager.UUID_DEFAULT) / 1_000_000_000.0
        } catch (_: Exception) {
            val stat = StatFs(Environment.getDataDirectory().path)
            totalStorageGb = stat.totalBytes / 1_000_000_000.0
            freeStorageGb = stat.availableBytes / 1_000_000_000.0
        }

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

    fun hasNetwork(context: Context): Boolean {
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
            val network = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(network) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } catch (_: Exception) {
            false
        }
    }

    private fun httpGetString(urlStr: String, timeoutMs: Int = 5500): String? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL(urlStr).openConnection() as HttpURLConnection).apply {
                connectTimeout = timeoutMs
                readTimeout = timeoutMs
                requestMethod = "GET"
            }
            if (conn.responseCode == 200) {
                conn.inputStream.bufferedReader().use { it.readText() }
            } else {
                null
            }
        } catch (_: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    fun resolveIpLocationFallback(): Pair<Double, Double>? {
        val urls = listOf("https://ipwho.is/", "https://get.geojs.io/v1/ip/geo.json")
        for (url in urls) {
            try {
                val body = httpGetString(url, 4000) ?: continue
                val obj = JSONObject(body)
                if (obj.has("success") && !obj.optBoolean("success", true)) continue
                val lat = obj.optDouble("latitude", obj.optString("latitude").toDoubleOrNull() ?: Double.NaN)
                val lon = obj.optDouble("longitude", obj.optString("longitude").toDoubleOrNull() ?: Double.NaN)
                if (!lat.isNaN() && !lon.isNaN()) {
                    return lat to lon
                }
            } catch (_: Exception) {
            }
        }
        return null
    }

    fun reverseGeocodeVi(lat: Double, lon: Double): String {
        return try {
            val url = String.format(
                Locale.US,
                "https://api.bigdatacloud.net/data/reverse-geocode-client?latitude=%.5f&longitude=%.5f&localityLanguage=vi",
                lat,
                lon
            )
            val body = httpGetString(url, 5000) ?: return "Vị trí hiện tại"
            val data = JSONObject(body)
            val locality = data.optString("locality", "").trim()
            val city = data.optString("city", "").trim()
            val principal = data.optString("principalSubdivision", "").trim()
            val parts = mutableListOf<String>()
            if (locality.isNotEmpty()) parts.add(locality)
            if (city.isNotEmpty() && city != locality) parts.add(city)
            if (principal.isNotEmpty() && principal != city) parts.add(principal)
            if (parts.isNotEmpty()) parts.take(2).joinToString(", ") else "Vị trí hiện tại"
        } catch (_: Exception) {
            "Vị trí hiện tại"
        }
    }

    fun fetchAndSaveWeather(
        context: Context,
        force: Boolean = false,
        overrideLat: Double? = null,
        overrideLon: Double? = null,
        overrideLocName: String? = null
    ): Boolean {
        return try {
            if (!hasNetwork(context)) return false

            val prefs = context.getSharedPreferences("HomeWidgetPreferences", Context.MODE_PRIVATE)
            val nowMs = System.currentTimeMillis()
            val lastUpdate = prefs.getLong("weather_updated_ms", 0L)
            val minGapMs = (WidgetRefreshJobService.weatherIntervalMs(context) - 60_000L).coerceAtLeast(60_000L)
            if (!force && overrideLat == null && nowMs - lastUpdate < minGapMs) {
                return false
            }

            val lat = overrideLat ?: readDoubleSafe(prefs.all["weather_lat"], 21.0285)
            val lon = overrideLon ?: readDoubleSafe(prefs.all["weather_lon"], 105.8542)

            val urlStr = String.format(
                Locale.US,
                "https://api.open-meteo.com/v1/forecast?latitude=%.4f&longitude=%.4f" +
                    "&current=temperature_2m,relative_humidity_2m,apparent_temperature,is_day,weather_code,wind_speed_10m" +
                    "&hourly=temperature_2m,weather_code" +
                    "&daily=weather_code,temperature_2m_max,temperature_2m_min&timezone=auto&forecast_days=7",
                lat,
                lon
            )
            val body = httpGetString(urlStr, 7000) ?: return false
            val json = JSONObject(body)
            val current = json.getJSONObject("current")
            val temp = Math.round(current.getDouble("temperature_2m")).toInt()
            val feels = Math.round(current.optDouble("apparent_temperature", temp.toDouble())).toInt()
            val code = current.getInt("weather_code")
            val isDay = current.optInt("is_day", 1) == 1
            val humidity = current.optInt("relative_humidity_2m", 70)
            val wind = Math.round(current.optDouble("wind_speed_10m", 10.0)).toInt()

            val hourlyArr = JSONArray()
            json.optJSONObject("hourly")?.let { hourly ->
                val hTimes = hourly.getJSONArray("time")
                val hTemps = hourly.getJSONArray("temperature_2m")
                val hCodes = hourly.getJSONArray("weather_code")
                val sdfH = SimpleDateFormat("yyyy-MM-dd'T'HH:mm", Locale.US)
                val cutoff = System.currentTimeMillis() - 3600_000L
                for (i in 0 until hTimes.length()) {
                    if (hourlyArr.length() >= 24) break
                    val tStr = hTimes.getString(i)
                    val parsedMs = try {
                        sdfH.parse(tStr)?.time ?: 0L
                    } catch (_: Exception) {
                        0L
                    }
                    if (parsedMs >= cutoff) {
                        val hhLabel = tStr.substringAfter("T", "00:00").take(2) + "h"
                        hourlyArr.put(
                            JSONObject().apply {
                                put("label", hhLabel)
                                put("temp", Math.round(hTemps.getDouble(i)))
                                put("code", hCodes.getInt(i))
                                val hr = tStr.substringAfter("T", "12").take(2).toIntOrNull() ?: 12
                                put("isDay", hr in 6..18)
                            }
                        )
                    }
                }
            }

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
                putFloat("weather_lat", lat.toFloat())
                putFloat("weather_lon", lon.toFloat())
                if (!overrideLocName.isNullOrBlank()) {
                    putString("weather_location", overrideLocName)
                }
                putString("weather_temp", "${temp}°")
                putString("weather_feels", "${feels}°C")
                putString("weather_condition", describeWmo(code))
                putString("weather_emoji", emojiWmo(code, isDay))
                putInt("weather_code", code)
                putInt("weather_is_day", if (isDay) 1 else 0)
                putInt("weather_humidity", humidity)
                putString("weather_wind", "$wind km/h")
                putString("weather_hourly_json", hourlyArr.toString())
                putString("weather_daily_json", dailyArr.toString())
                putLong("weather_updated_ms", nowMs)
                apply()
            }
            true
        } catch (_: Exception) {
            false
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
