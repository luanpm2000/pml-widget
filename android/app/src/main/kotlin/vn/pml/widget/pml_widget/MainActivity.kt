package vn.pml.widget.pml_widget

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.app.WallpaperManager
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.Typeface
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
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

class MainActivity : Activity() {

    private val handler = Handler(Looper.getMainLooper())
    private var activeTab = 0
    private var isResumedState = false
    private var isWeatherLoading = false

    private lateinit var rootLayout: LinearLayout
    private lateinit var tvHeaderTitle: TextView
    private lateinit var tabContainer: FrameLayout
    private lateinit var bottomBar: LinearLayout

    private lateinit var widgetTab: WidgetStudioTabView
    private lateinit var weatherTab: WeatherTabView
    private lateinit var calendarTab: CalendarTabView
    private lateinit var systemTab: SystemTabView

    private var navTabs = mutableListOf<LinearLayout>()
    private val tabTitles = listOf("PML Widget", "Thời tiết", "Lịch Việt", "Hệ thống")
    private val tabLabels = listOf("Widget", "Thời tiết", "Lịch Việt", "Hệ thống")

    private val statsTicker = object : Runnable {
        override fun run() {
            if (!isResumedState) return
            if (activeTab == 0) {
                widgetTab.refreshPreviewOnly()
            } else if (activeTab == 3) {
                systemTab.updateMetrics(isIgnoringBattery(), isNotificationAllowed())
            }
            handler.postDelayed(this, 4000L)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        ensureDefaultPrefs()

        val pal = UiHelper.palette(this)
        rootLayout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = UiHelper.gradientBox(intArrayOf(pal.bgTop, pal.bgMid, pal.bgBot), 0)
        }

        // Top Bar
        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(
                UiHelper.dp(this@MainActivity, 18f),
                UiHelper.dp(this@MainActivity, 10f),
                UiHelper.dp(this@MainActivity, 18f),
                UiHelper.dp(this@MainActivity, 8f)
            )
        }
        tvHeaderTitle = TextView(this).apply {
            text = tabTitles[0]
            setTextColor(pal.textPrimary)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 22f)
            setTypeface(typeface, Typeface.BOLD)
        }
        topBar.addView(tvHeaderTitle)
        rootLayout.addView(topBar)

        // Tab Container
        tabContainer = FrameLayout(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        }

        widgetTab = WidgetStudioTabView(
            context = this,
            onPinOrReplaceClicked = { handlePinOrReplaceWidget() },
            onRefreshAllClicked = {
                refreshEnvironment()
                refreshWeatherAuto(force = true)
            }
        )
        weatherTab = WeatherTabView(this) {
            refreshWeatherAuto(force = true)
        }
        calendarTab = CalendarTabView(this)
        systemTab = SystemTabView(
            context = this,
            onIntervalChanged = { mode ->
                prefs().edit()
                    .putString("cfg_updateInterval", mode)
                    .putBoolean("cfg_realtimeService", mode == "realtime")
                    .apply()
                WidgetRefreshJobService.schedule(this, forceReschedule = true)
                WidgetRealtimeService.syncServiceState(this)
            },
            onBatteryClick = { requestBatteryOptimization() },
            onNotifClick = { handleNotificationPermissionRequest() }
        )

        tabContainer.addView(widgetTab)
        tabContainer.addView(weatherTab)
        tabContainer.addView(calendarTab)
        tabContainer.addView(systemTab)
        rootLayout.addView(tabContainer)

        // Bottom Navigation Bar
        bottomBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setBackgroundColor(pal.navBg)
            setPadding(
                UiHelper.dp(this@MainActivity, 8f),
                UiHelper.dp(this@MainActivity, 6f),
                UiHelper.dp(this@MainActivity, 8f),
                UiHelper.dp(this@MainActivity, 8f)
            )
        }
        buildBottomNav(pal)
        rootLayout.addView(bottomBar)

        // Edge-to-edge Window Insets
        ViewCompat.setOnApplyWindowInsetsListener(rootLayout) { _, insets ->
            val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            topBar.setPadding(
                UiHelper.dp(this, 18f),
                bars.top + UiHelper.dp(this, 10f),
                UiHelper.dp(this, 18f),
                UiHelper.dp(this, 6f)
            )
            bottomBar.setPadding(
                UiHelper.dp(this, 8f),
                UiHelper.dp(this, 6f),
                UiHelper.dp(this, 8f),
                bars.bottom + UiHelper.dp(this, 6f)
            )
            insets
        }

        setContentView(rootLayout)

        extractTabFromIntent(intent)?.let { selectTabByName(it) } ?: selectTab(0)

        refreshEnvironment()
        WidgetRefreshJobService.schedule(this)
        WidgetRealtimeService.syncServiceState(this)
        PmlAppWidgetProvider.updateAllWidgets(this)
        refreshWeatherAuto(force = false)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractTabFromIntent(intent)?.let { selectTabByName(it) }
    }

    override fun onResume() {
        super.onResume()
        isResumedState = true
        refreshEnvironment()
        systemTab.updateMetrics(isIgnoringBattery(), isNotificationAllowed())
        startStatsTicker()
    }

    override fun onPause() {
        super.onPause()
        isResumedState = false
        handler.removeCallbacks(statsTicker)
    }

    override fun onDestroy() {
        handler.removeCallbacks(statsTicker)
        super.onDestroy()
    }

    private fun startStatsTicker() {
        handler.removeCallbacks(statsTicker)
        if (activeTab == 0 || activeTab == 3) {
            handler.postDelayed(statsTicker, 4000L)
        }
    }

    private fun prefs() = getSharedPreferences("HomeWidgetPreferences", Context.MODE_PRIVATE)

    private fun ensureDefaultPrefs() {
        val p = prefs()
        if (!p.getBoolean("migrated_native_v21", false)) {
            p.edit().apply {
                putBoolean("migrated_native_v21", true)
                if (!p.contains("cfg_updateInterval")) {
                    putString("cfg_updateInterval", "30m")
                    putBoolean("cfg_realtimeService", false)
                }
                if (!p.contains("cfg_layoutStyle")) {
                    putString("cfg_layoutStyle", "systemStats")
                }
                if (!p.contains("cfg_appearance")) {
                    putString("cfg_appearance", "liquidGlass")
                }
                apply()
            }
        }
    }

    private fun buildBottomNav(pal: AppPalette) {
        bottomBar.removeAllViews()
        navTabs.clear()
        for (i in 0..3) {
            val item = LinearLayout(this).apply {
                layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                setPadding(0, UiHelper.dp(this@MainActivity, 4f), 0, UiHelper.dp(this@MainActivity, 4f))
                setOnClickListener { selectTab(i) }
            }
            val pill = FrameLayout(this).apply {
                layoutParams = LinearLayout.LayoutParams(
                    UiHelper.dp(this@MainActivity, 56f),
                    UiHelper.dp(this@MainActivity, 32f)
                )
                val iconSz = UiHelper.dp(this@MainActivity, 21f)
                addView(
                    UiHelper.navIconView(this@MainActivity, i, pal.textSecondary),
                    FrameLayout.LayoutParams(iconSz, iconSz, Gravity.CENTER)
                )
            }
            val lbl = TextView(this).apply {
                text = tabLabels[i]
                gravity = Gravity.CENTER
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
                setPadding(0, UiHelper.dp(this@MainActivity, 2f), 0, 0)
            }
            item.addView(pill)
            item.addView(lbl)
            navTabs.add(item)
            bottomBar.addView(item)
        }
        updateNavSelection(pal)
    }

    private fun updateNavSelection(pal: AppPalette) {
        for (i in navTabs.indices) {
            val item = navTabs[i]
            val pill = item.getChildAt(0) as FrameLayout
            val icon = pill.getChildAt(0) as UiHelper.NavIconView
            val lbl = item.getChildAt(1) as TextView
            val sel = i == activeTab
            pill.background = if (sel) UiHelper.roundedBox(pal.selectedBg, UiHelper.dp(this, 16f)) else null
            val col = if (sel) pal.accent else pal.textSecondary
            icon.iconColor = col
            lbl.setTextColor(col)
            lbl.setTypeface(null, if (sel) Typeface.BOLD else Typeface.NORMAL)
        }
    }

    private fun selectTab(idx: Int) {
        activeTab = idx.coerceIn(0, 3)
        val pal = UiHelper.palette(this)
        tvHeaderTitle.text = tabTitles[activeTab]
        widgetTab.visibility = if (activeTab == 0) View.VISIBLE else View.GONE
        weatherTab.visibility = if (activeTab == 1) View.VISIBLE else View.GONE
        calendarTab.visibility = if (activeTab == 2) View.VISIBLE else View.GONE
        systemTab.visibility = if (activeTab == 3) View.VISIBLE else View.GONE
        updateNavSelection(pal)
        if (activeTab == 0) widgetTab.refreshPreviewOnly()
        if (activeTab == 1) weatherTab.refreshUi(isWeatherLoading)
        if (activeTab == 2) calendarTab.refreshUi()
        if (activeTab == 3) systemTab.updateMetrics(isIgnoringBattery(), isNotificationAllowed())
        startStatsTicker()
    }

    private fun extractTabFromIntent(intent: Intent?): String? {
        val data = intent?.data ?: return null
        if (data.scheme != "pmlwidget") return null
        return data.getQueryParameter("tab") ?: data.host
    }

    private fun selectTabByName(tab: String) {
        val target = when (tab) {
            "weather" -> 1
            "calendar" -> 2
            "system" -> 3
            else -> 0
        }
        selectTab(target)
    }

    private fun hasPinnedWidget(): Boolean {
        val manager = AppWidgetManager.getInstance(this)
        val provider = ComponentName(this, PmlAppWidgetProvider::class.java)
        return manager.getAppWidgetIds(provider).isNotEmpty()
    }

    private fun refreshEnvironment() {
        widgetTab.setEnvironment(readSystemWallpaperColors(), hasPinnedWidget())
    }

    private fun handlePinOrReplaceWidget() {
        val manager = AppWidgetManager.getInstance(this)
        val provider = ComponentName(this, PmlAppWidgetProvider::class.java)
        val existingIds = manager.getAppWidgetIds(provider)
        if (existingIds.isNotEmpty()) {
            PmlAppWidgetProvider.updateAllWidgets(this)
            Toast.makeText(this, "Đã thay thế Widget cũ trên màn hình chính!", Toast.LENGTH_SHORT).show()
            refreshEnvironment()
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && manager.isRequestPinAppWidgetSupported) {
            val ok = manager.requestPinAppWidget(provider, null, null)
            if (ok) {
                handler.postDelayed({ refreshEnvironment() }, 1200L)
                return
            }
        }
        AlertDialog.Builder(this)
            .setTitle("Thêm Widget ra màn hình chính")
            .setMessage(
                "Thiết bị yêu cầu thêm thủ công:\n\n" +
                    "1. Ra màn hình chính và nhấn giữ khoảng trống.\n" +
                    "2. Chọn mục \"Tiện ích\" (Widgets).\n" +
                    "3. Tìm \"PML Widget\" và kéo thả ra màn hình chính."
            )
            .setPositiveButton("Đã hiểu", null)
            .show()
    }

    private fun refreshWeatherAuto(force: Boolean) {
        if (isWeatherLoading) return
        val lastMs = prefs().getLong("weather_updated_ms", 0L)
        val hasHourly = !prefs().getString("weather_hourly_json", "").isNullOrEmpty()
        if (!force && hasHourly && lastMs > 0L && System.currentTimeMillis() - lastMs < 15 * 60 * 1000L) {
            weatherTab.refreshUi(false)
            return
        }

        isWeatherLoading = true
        weatherTab.refreshUi(true)

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED
        ) {
            resolveActiveCoarseLocation { latLon ->
                fetchWeatherAsync(latLon)
            }
            return
        }

        val p = prefs()
        val askedBefore = p.getBoolean("asked_loc_perm", false)
        val canAsk = ActivityCompat.shouldShowRequestPermissionRationale(this, Manifest.permission.ACCESS_COARSE_LOCATION)
        if (!askedBefore || canAsk) {
            p.edit().putBoolean("asked_loc_perm", true).apply()
            ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION), 2002)
        } else {
            fetchWeatherAsync(null)
        }
    }

    private fun fetchWeatherAsync(nativeLatLon: Pair<Double, Double>?) {
        Thread {
            try {
                val coords = nativeLatLon ?: SystemStatsHelper.resolveIpLocationFallback()
                val lat = coords?.first
                val lon = coords?.second
                val locName = if (lat != null && lon != null) {
                    SystemStatsHelper.reverseGeocodeVi(lat, lon)
                } else null

                val updated = SystemStatsHelper.fetchAndSaveWeather(
                    context = this,
                    force = true,
                    overrideLat = lat,
                    overrideLon = lon,
                    overrideLocName = locName
                )
                runOnUiThread {
                    isWeatherLoading = false
                    weatherTab.refreshUi(false)
                    if (updated) {
                        PmlAppWidgetProvider.updateAllWidgets(this)
                        widgetTab.refreshPreviewOnly()
                    }
                }
            } catch (_: Exception) {
                runOnUiThread {
                    isWeatherLoading = false
                    weatherTab.refreshUi(false)
                }
            }
        }.start()
    }

    @Suppress("MissingPermission")
    private fun resolveActiveCoarseLocation(onDone: (Pair<Double, Double>?) -> Unit) {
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
                    if (best == null || loc.time > best.time) best = loc
                } catch (_: Exception) {
                }
            }

            if (best != null && (System.currentTimeMillis() - best.time) < 15 * 60 * 1000L) {
                onDone(best.latitude to best.longitude)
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
                onDone(best?.let { it.latitude to it.longitude })
                return
            }

            var completed = false
            fun finishWith(loc: Location?) {
                if (completed) return
                completed = true
                val chosen = loc ?: best
                onDone(chosen?.let { it.latitude to it.longitude })
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val cs = CancellationSignal()
                val timeout = Runnable { cs.cancel(); finishWith(null) }
                handler.postDelayed(timeout, 4500L)
                lm.getCurrentLocation(activeProvider, cs, ContextCompat.getMainExecutor(this)) { loc ->
                    handler.removeCallbacks(timeout)
                    finishWith(loc)
                }
            } else {
                val listener = object : LocationListener {
                    override fun onLocationChanged(location: Location) {
                        try { lm.removeUpdates(this) } catch (_: Exception) {}
                        finishWith(location)
                    }
                    @Deprecated("Deprecated")
                    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) {}
                    override fun onProviderEnabled(provider: String) {}
                    override fun onProviderDisabled(provider: String) {}
                }
                val timeout = Runnable {
                    try { lm.removeUpdates(listener) } catch (_: Exception) {}
                    finishWith(null)
                }
                handler.postDelayed(timeout, 4500L)
                @Suppress("DEPRECATION")
                lm.requestSingleUpdate(activeProvider, listener, Looper.getMainLooper())
            }
        } catch (_: Exception) {
            onDone(null)
        }
    }

    private fun isIgnoringBattery(): Boolean {
        val pm = getSystemService(Context.POWER_SERVICE) as PowerManager
        return pm.isIgnoringBatteryOptimizations(packageName)
    }

    private fun requestBatteryOptimization() {
        try {
            val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                data = Uri.parse("package:$packageName")
            }
            startActivity(intent)
        } catch (_: Exception) {
            try {
                startActivity(Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS))
            } catch (_: Exception) {
            }
        }
    }

    private fun isNotificationAllowed(): Boolean {
        if (!NotificationManagerCompat.from(this).areNotificationsEnabled()) return false
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            return ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) ==
                PackageManager.PERMISSION_GRANTED
        }
        return true
    }

    private fun handleNotificationPermissionRequest() {
        if (isNotificationAllowed()) {
            openNotificationSettings()
            return
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val p = prefs()
            val askedBefore = p.getBoolean("asked_notif_perm", false)
            val canShow = ActivityCompat.shouldShowRequestPermissionRationale(this, Manifest.permission.POST_NOTIFICATIONS)
            if (!askedBefore || canShow) {
                p.edit().putBoolean("asked_notif_perm", true).apply()
                ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 2001)
                return
            }
        }
        openNotificationSettings()
    }

    private fun openNotificationSettings() {
        try {
            val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                putExtra(Settings.EXTRA_APP_PACKAGE, packageName)
            }
            startActivity(intent)
        } catch (_: Exception) {
            try {
                startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.parse("package:$packageName")
                })
            } catch (_: Exception) {
            }
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<out String>,
        grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        when (requestCode) {
            2001 -> {
                val granted = isNotificationAllowed()
                if (!granted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    if (!ActivityCompat.shouldShowRequestPermissionRationale(this, Manifest.permission.POST_NOTIFICATIONS)) {
                        openNotificationSettings()
                    }
                }
                systemTab.updateMetrics(isIgnoringBattery(), granted)
            }
            2002 -> {
                if (grantResults.isNotEmpty() && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                    resolveActiveCoarseLocation { latLon -> fetchWeatherAsync(latLon) }
                } else {
                    fetchWeatherAsync(null)
                }
            }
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
