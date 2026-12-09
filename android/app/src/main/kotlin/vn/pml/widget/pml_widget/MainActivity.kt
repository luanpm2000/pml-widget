package vn.pml.widget.pml_widget

import android.Manifest
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.app.ActivityCompat
import androidx.core.content.ContextCompat
import io.flutter.embedding.android.FlutterActivity
import io.flutter.embedding.engine.FlutterEngine
import io.flutter.plugin.common.MethodChannel

class MainActivity : FlutterActivity() {
    private val channelName = "vn.pml.widget/system"

    override fun configureFlutterEngine(flutterEngine: FlutterEngine) {
        super.configureFlutterEngine(flutterEngine)
        MethodChannel(flutterEngine.dartExecutor.binaryMessenger, channelName)
            .setMethodCallHandler { call, result ->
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
                        "refreshWidgets" -> {
                            PmlAppWidgetProvider.updateAllWidgets(this)
                            result.success(true)
                        }
                        "setRealtimeService" -> {
                            val enabled = call.argument<Boolean>("enabled") ?: true
                            val prefs = getSharedPreferences("HomeWidgetPreferences", Context.MODE_PRIVATE)
                            prefs.edit().putBoolean("cfg_realtimeService", enabled).apply()
                            WidgetRealtimeService.syncServiceState(this)
                            result.success(true)
                        }
                        "requestPinWidget" -> {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                                val manager = AppWidgetManager.getInstance(this)
                                val provider = ComponentName(this, PmlAppWidgetProvider::class.java)
                                if (manager.isRequestPinAppWidgetSupported) {
                                    val ok = manager.requestPinAppWidget(provider, null, null)
                                    result.success(ok)
                                } else {
                                    result.success(false)
                                }
                            } else {
                                result.success(false)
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
                        "requestNotificationPermission" -> {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                if (ContextCompat.checkSelfPermission(
                                        this,
                                        Manifest.permission.POST_NOTIFICATIONS
                                    ) != PackageManager.PERMISSION_GRANTED
                                ) {
                                    ActivityCompat.requestPermissions(
                                        this,
                                        arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                                        2001
                                    )
                                }
                            }
                            result.success(true)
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
}
