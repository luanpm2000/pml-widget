package vn.pml.widget.pml_widget

import android.Manifest
import android.app.WallpaperManager
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import io.flutter.embedding.android.FlutterActivity
import io.flutter.embedding.engine.FlutterEngine
import io.flutter.plugin.common.MethodChannel

class MainActivity : FlutterActivity() {
    private val channelName = "vn.pml.widget/system"
    private var methodChannel: MethodChannel? = null
    private var pendingLocationResult: MethodChannel.Result? = null
    private var pendingNotificationResult: MethodChannel.Result? = null

    override fun configureFlutterEngine(flutterEngine: FlutterEngine) {
        super.configureFlutterEngine(flutterEngine)
        val channel = MethodChannel(flutterEngine.dartExecutor.binaryMessenger, channelName)
        methodChannel = channel

        channel.setMethodCallHandler { call, result ->
            try {
                when (call.method) {
                    "getSystemStats" -> {
                        val s = SystemStatsHelper.readStats(this)
                        result.success(
                            mapOf(
                                "batteryLevel" to s.batteryLevel,
                                "isCharging" to s.isCharging,
                                "batteryTempC" to s.batteryTempC,
                                "ramUsedGb" to s.ramUsedGb,
                                "ramTotalGb" to s.ramTotalGb,
                                "storageFreeGb" to s.storageFreeGb,
                                "storageTotalGb" to s.storageTotalGb
                            )
                        )
                    }
                    "saveWidgetPayload" -> {
                        val data = call.arguments as? Map<*, *>
                        if (data != null) {
                            val prefs = getSharedPreferences("HomeWidgetPreferences", Context.MODE_PRIVATE)
                            val editor = prefs.edit()
                            for ((k, v) in data) {
                                val key = k?.toString() ?: continue
                                when (v) {
                                    is Boolean -> editor.putBoolean(key, v)
                                    is Int -> editor.putInt(key, v)
                                    is Long -> editor.putLong(key, v)
                                    is Double -> editor.putFloat(key, v.toFloat())
                                    is Float -> editor.putFloat(key, v)
                                    is String -> editor.putString(key, v)
                                }
                            }
                            editor.apply()
                        }
                        WidgetRealtimeService.syncServiceState(this)
                        PmlAppWidgetProvider.updateAllWidgets(this)
                        result.success(true)
                    }
                    "refreshWidgets" -> {
                        PmlAppWidgetProvider.updateAllWidgets(this)
                        result.success(true)
                    }
                    "setRealtimeService" -> {
                        val enabled = call.argument<Boolean>("enabled") ?: false
                        val prefs = getSharedPreferences("HomeWidgetPreferences", Context.MODE_PRIVATE)
                        prefs.edit().putBoolean("cfg_realtimeService", enabled).apply()
                        WidgetRealtimeService.syncServiceState(this)
                        result.success(true)
                    }
                    "getInitialTab" -> {
                        result.success(extractTabFromIntent(intent))
                    }
                    "getCoarseLocation" -> {
                        val openSettings = call.argument<Boolean>("openSettings") ?: false
                        handleCoarseLocationRequest(result, openSettings)
                    }
                    "getWallpaperColors" -> {
                        result.success(readSystemWallpaperColors())
                    }
                    "hasPinnedWidget" -> {
                        val manager = AppWidgetManager.getInstance(this)
                        val provider = ComponentName(this, PmlAppWidgetProvider::class.java)
                        result.success(manager.getAppWidgetIds(provider).isNotEmpty())
                    }
                    "requestPinWidget" -> {
                        val manager = AppWidgetManager.getInstance(this)
                        val provider = ComponentName(this, PmlAppWidgetProvider::class.java)
                        val existingIds = manager.getAppWidgetIds(provider)
                        if (existingIds.isNotEmpty()) {
                            PmlAppWidgetProvider.updateAllWidgets(this)
                            result.success("replaced")
                        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                            manager.isRequestPinAppWidgetSupported
                        ) {
                            val ok = manager.requestPinAppWidget(provider, null, null)
                            result.success(if (ok) "pinned" else "unsupported")
                        } else {
                            result.success("unsupported")
                        }
                    }
                    "isIgnoringBatteryOptimizations" -> {
                        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
                        result.success(pm.isIgnoringBatteryOptimizations(packageName))
                    }
                    "requestIgnoreBatteryOptimizations" -> {
                        try {
                            val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                                data = Uri.parse("package:$packageName")
                            }
                            startActivity(intent)
                        } catch (_: Exception) {
                            val fallback = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                            startActivity(fallback)
                        }
                        result.success(true)
                    }
                    "hasNotificationPermission" -> {
                        result.success(isNotificationAllowed())
                    }
                    "requestNotificationPermission" -> {
                        handleNotificationPermissionRequest(result)
                    }
                    "syncReminders" -> {
                        val notesJson = call.argument<String>("notesJson") ?: "[]"
                        ReminderReceiver.syncRemindersFromJson(this, notesJson)
                        result.success(true)
                    }
                    else -> result.notImplemented()
                }
            } catch (e: Exception) {
                result.error("NATIVE_ERROR", e.message, null)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val tab = extractTabFromIntent(intent)
        if (tab != null) {
            methodChannel?.invokeMethod("onWidgetTab", tab)
        }
    }

    private fun extractTabFromIntent(intent: Intent?): String? {
        val data = intent?.data ?: return null
        if (data.scheme != "pmlwidget") return null
        return data.getQueryParameter("tab") ?: data.host
    }

    private fun handleCoarseLocationRequest(
        result: MethodChannel.Result,
        openSettingsIfDenied: Boolean = false
    ) {
        if (ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            val prefs = getSharedPreferences("HomeWidgetPreferences", Context.MODE_PRIVATE)
            val askedBefore = prefs.getBoolean("asked_loc_perm", false)
            val canShowRationale = ActivityCompat.shouldShowRequestPermissionRationale(
                this,
                Manifest.permission.ACCESS_COARSE_LOCATION
            )
            if (!askedBefore || canShowRationale) {
                prefs.edit().putBoolean("asked_loc_perm", true).apply()
                pendingLocationResult?.success(null)
                pendingLocationResult = result
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION),
                    2002
                )
                return
            }
            if (openSettingsIfDenied) {
                openAppDetailsSettings()
            }
            result.success(null)
            return
        }
        resolveActiveCoarseLocation(result)
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == 2001) {
            val pending = pendingNotificationResult
            pendingNotificationResult = null
            val granted = isNotificationAllowed()
            if (!granted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val canAskAgain = ActivityCompat.shouldShowRequestPermissionRationale(
                    this,
                    Manifest.permission.POST_NOTIFICATIONS
                )
                if (!canAskAgain) {
                    openNotificationSettings()
                }
            }
            pending?.success(granted)
            return
        }
        if (requestCode == 2002) {
            val pending = pendingLocationResult
            pendingLocationResult = null
            if (pending == null) return
            if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                resolveActiveCoarseLocation(pending)
            } else {
                pending.success(null)
            }
        }
    }

    private fun isNotificationAllowed(): Boolean {
        if (!NotificationManagerCompat.from(this).areNotificationsEnabled()) return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return ContextCompat.checkSelfPermission(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        }
        return true
    }

    private fun handleNotificationPermissionRequest(result: MethodChannel.Result) {
        if (isNotificationAllowed()) {
            openNotificationSettings()
            result.success(true)
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val prefs = getSharedPreferences("HomeWidgetPreferences", Context.MODE_PRIVATE)
            val askedBefore = prefs.getBoolean("asked_notif_perm", false)
            val canShowRationale = ActivityCompat.shouldShowRequestPermissionRationale(
                this,
                Manifest.permission.POST_NOTIFICATIONS
            )
            if (!askedBefore || canShowRationale) {
                prefs.edit().putBoolean("asked_notif_perm", true).apply()
                pendingNotificationResult?.success(false)
                pendingNotificationResult = result
                ActivityCompat.requestPermissions(
                    this,
                    arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                    2001
                )
                return
            }
        }
        openNotificationSettings()
        result.success(isNotificationAllowed())
    }

    private fun openNotificationSettings() {
        try {
            val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
            }
            startActivity(intent)
        } catch (_: Exception) {
            openAppDetailsSettings()
        }
    }

    private fun openAppDetailsSettings() {
        try {
            val fallback = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.parse("package:$packageName")
            }
            startActivity(fallback)
        } catch (_: Exception) {
        }
    }

    @Suppress("MissingPermission")
    private fun resolveActiveCoarseLocation(result: MethodChannel.Result) {
        try {
            val lm = getSystemService(Context.LOCATION_SERVICE) as LocationManager
            val providers = mutableListOf<String>()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                providers.add(LocationManager.FUSED_PROVIDER)
            }
            providers.add(LocationManager.NETWORK_PROVIDER)
            providers.add(LocationManager.PASSIVE_PROVIDER)
            providers.add(LocationManager.GPS_PROVIDER)

            var best: Location? = null
            for (p in providers) {
                try {
                    if (!lm.isProviderEnabled(p)) continue
                    val loc = lm.getLastKnownLocation(p) ?: continue
                    if (best == null || loc.time > best.time) {
                        best = loc
                    }
                } catch (_: Exception) {
                }
            }

            val isFresh = best != null && (System.currentTimeMillis() - best.time) < 15 * 60 * 1000L
            if (isFresh && best != null) {
                result.success(mapOf("lat" to best.latitude, "lon" to best.longitude))
                return
            }

            val activeProvider = providers.firstOrNull { p ->
                p != LocationManager.PASSIVE_PROVIDER && try {
                    lm.isProviderEnabled(p)
                } catch (_: Exception) {
                    false
                }
            }
            if (activeProvider == null) {
                result.success(best?.let { mapOf("lat" to it.latitude, "lon" to it.longitude) })
                return
            }

            val mainHandler = Handler(Looper.getMainLooper())
            var completed = false
            fun finishWith(loc: Location?) {
                if (completed) return
                completed = true
                val chosen = loc ?: best
                result.success(chosen?.let { mapOf("lat" to it.latitude, "lon" to it.longitude) })
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val cancelSignal = CancellationSignal()
                val timeout = Runnable {
                    cancelSignal.cancel()
                    finishWith(null)
                }
                mainHandler.postDelayed(timeout, 4500L)
                lm.getCurrentLocation(
                    activeProvider,
                    cancelSignal,
                    ContextCompat.getMainExecutor(this)
                ) { loc ->
                    mainHandler.removeCallbacks(timeout)
                    finishWith(loc)
                }
            } else {
                val listener = object : LocationListener {
                    override fun onLocationChanged(location: Location) {
                        mainHandler.removeCallbacksAndMessages(null)
                        try {
                            lm.removeUpdates(this)
                        } catch (_: Exception) {
                        }
                        finishWith(location)
                    }

                    @Deprecated("Deprecated in Java")
                    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
                    override fun onProviderEnabled(provider: String) {}
                    override fun onProviderDisabled(provider: String) {}
                }
                val timeout = Runnable {
                    try {
                        lm.removeUpdates(listener)
                    } catch (_: Exception) {
                    }
                    finishWith(null)
                }
                mainHandler.postDelayed(timeout, 4500L)
                @Suppress("DEPRECATION")
                lm.requestSingleUpdate(activeProvider, listener, Looper.getMainLooper())
            }
        } catch (_: Exception) {
            result.success(null)
        }
    }

    private fun readSystemWallpaperColors(): List<Int> {
        val out = mutableListOf<Int>()
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                val wm = WallpaperManager.getInstance(this)
                val colors = wm.getWallpaperColors(WallpaperManager.FLAG_SYSTEM)
                if (colors != null) {
                    out.add(colors.primaryColor.toArgb())
                    colors.secondaryColor?.let { out.add(it.toArgb()) }
                    colors.tertiaryColor?.let { out.add(it.toArgb()) }
                }
            }
            if (out.size < 2 && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val a1 = ContextCompat.getColor(this, android.R.color.system_accent1_600)
                val a2 = ContextCompat.getColor(this, android.R.color.system_accent2_700)
                val n1 = ContextCompat.getColor(this, android.R.color.system_neutral1_900)
                for (c in listOf(a1, a2, n1)) {
                    if (!out.contains(c)) out.add(c)
                }
            }
        } catch (_: Exception) {
        }
        return out.distinct().take(3)
    }
}
