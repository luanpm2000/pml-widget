package vn.pml.widget.pml_widget

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import androidx.core.app.NotificationCompat

class WidgetRealtimeService : Service() {

    companion object {
        private const val CHANNEL_ID = "pml_widget_realtime"
        private const val NOTIFICATION_ID = 4102

        fun syncServiceState(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, PmlAppWidgetProvider::class.java))

            val intent = Intent(context, WidgetRealtimeService::class.java)
            if (ids.isNotEmpty()) {
                try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        context.startForegroundService(intent)
                    } else {
                        context.startService(intent)
                    }
                } catch (_: Exception) {
                }
            } else {
                context.stopService(intent)
            }
        }
    }

    private val handler = Handler(Looper.getMainLooper())
    private var lastBatteryLevel = -1
    private var lastChargingState: Boolean? = null
    private var isFetchingWeather = false
    private var isRunning = false

    private val screenReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_SCREEN_ON, Intent.ACTION_USER_PRESENT -> {
                    PmlAppWidgetProvider.updateAllWidgets(this@WidgetRealtimeService)
                    maybeFetchWeatherAsync()
                    scheduleNextTick()
                }
                Intent.ACTION_SCREEN_OFF -> {
                    handler.removeCallbacks(tickRunnable)
                }
                Intent.ACTION_BATTERY_CHANGED -> {
                    val lvl = intent.getIntExtra(android.os.BatteryManager.EXTRA_LEVEL, -1)
                    val scale = intent.getIntExtra(android.os.BatteryManager.EXTRA_SCALE, 100)
                    val pct = if (lvl >= 0 && scale > 0) (lvl * 100) / scale else -1
                    val st = intent.getIntExtra(android.os.BatteryManager.EXTRA_STATUS, -1)
                    val chg = st == android.os.BatteryManager.BATTERY_STATUS_CHARGING ||
                        st == android.os.BatteryManager.BATTERY_STATUS_FULL
                    if (pct >= 0 && (pct != lastBatteryLevel || chg != lastChargingState)) {
                        val isFirstSticky = lastBatteryLevel == -1
                        lastBatteryLevel = pct
                        lastChargingState = chg
                        if (!isFirstSticky) {
                            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
                            if (pm.isInteractive) {
                                PmlAppWidgetProvider.updateAllWidgets(this@WidgetRealtimeService)
                            }
                        }
                    }
                }
                Intent.ACTION_POWER_CONNECTED, Intent.ACTION_POWER_DISCONNECTED -> {
                    val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
                    if (pm.isInteractive) {
                        PmlAppWidgetProvider.updateAllWidgets(this@WidgetRealtimeService)
                    }
                }
            }
        }
    }

    private fun maybeFetchWeatherAsync() {
        if (isFetchingWeather) return
        val prefs = getSharedPreferences("HomeWidgetPreferences", Context.MODE_PRIVATE)
        val lastUpdate = prefs.getLong("weather_updated_ms", 0L)
        val intervalMs = WidgetRefreshJobService.weatherIntervalMs(this)
        if (System.currentTimeMillis() - lastUpdate < intervalMs - 60_000L) return

        isFetchingWeather = true
        Thread {
            try {
                if (SystemStatsHelper.fetchAndSaveWeather(this@WidgetRealtimeService, force = false)) {
                    PmlAppWidgetProvider.updateAllWidgets(this@WidgetRealtimeService)
                }
            } finally {
                isFetchingWeather = false
            }
        }.start()
    }

    private val tickRunnable = object : Runnable {
        override fun run() {
            if (!isRunning) return
            val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
            if (!pm.isInteractive) return

            PmlAppWidgetProvider.updateAllWidgets(this@WidgetRealtimeService)
            maybeFetchWeatherAsync()
            scheduleNextTick()
        }
    }

    private fun scheduleNextTick() {
        handler.removeCallbacks(tickRunnable)
        val prefs = getSharedPreferences("HomeWidgetPreferences", Context.MODE_PRIVATE)
        val showSeconds = prefs.getBoolean("cfg_showSeconds", false)
        val delayMs = if (showSeconds) 1000L else 15000L
        handler.postDelayed(tickRunnable, delayMs)
    }

    override fun onCreate() {
        super.onCreate()
        isRunning = true
        createNotificationChannel()
        startForeground(NOTIFICATION_ID, buildSilentNotification())

        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_ON)
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_USER_PRESENT)
            addAction(Intent.ACTION_BATTERY_CHANGED)
            addAction(Intent.ACTION_POWER_CONNECTED)
            addAction(Intent.ACTION_POWER_DISCONNECTED)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(screenReceiver, filter, RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(screenReceiver, filter)
        }

        scheduleNextTick()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        PmlAppWidgetProvider.updateAllWidgets(this)
        scheduleNextTick()
        return START_STICKY
    }

    override fun onDestroy() {
        isRunning = false
        handler.removeCallbacks(tickRunnable)
        try {
            unregisterReceiver(screenReceiver)
        } catch (_: Exception) {
        }
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Cập nhật Widget realtime",
                NotificationManager.IMPORTANCE_MIN
            ).apply {
                description = "Giữ Widget đồng hồ, pin, nhiệt độ và thời tiết luôn mới"
                setShowBadge(false)
                lockscreenVisibility = Notification.VISIBILITY_SECRET
                enableLights(false)
                enableVibration(false)
            }
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(channel)
        }
    }

    private fun buildSilentNotification(): Notification {
        val openIntent = Intent(this, MainActivity::class.java)
        val pi = PendingIntent.getActivity(
            this,
            100,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle("PML Widget đang chạy ngầm")
            .setContentText("Cập nhật đồng hồ, pin, RAM và thời tiết")
            .setPriority(NotificationCompat.PRIORITY_MIN)
            .setSilent(true)
            .setOngoing(true)
            .setVisibility(NotificationCompat.VISIBILITY_SECRET)
            .setContentIntent(pi)
            .build()
    }
}
