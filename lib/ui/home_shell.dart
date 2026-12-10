import 'dart:async';
import 'package:flutter/material.dart';
import '../models/weather_data.dart';
import '../models/widget_config.dart';
import '../services/notes_service.dart';
import '../services/weather_service.dart';
import '../services/widget_bridge_service.dart';
import 'tabs/system_settings_tab.dart';
import 'tabs/viet_calendar_tab.dart';
import 'tabs/weather_tab.dart';
import 'tabs/widget_studio_tab.dart';

class HomeShell extends StatefulWidget {
  const HomeShell({super.key});

  @override
  State<HomeShell> createState() => _HomeShellState();
}

class _HomeShellState extends State<HomeShell> with WidgetsBindingObserver {
  final _bridge = WidgetBridgeService();
  final _weatherService = WeatherService();
  final _notesService = NotesService();

  int _tabIndex = 0;
  WidgetConfig _config = const WidgetConfig();
  WeatherData? _weather;
  CityPreset _city = WeatherService.vietnamCities.first;
  bool _useGps = true;
  bool _loadingWeather = false;
  SystemStats _stats = const SystemStats();
  bool _batteryUnrestricted = false;
  bool _notificationGranted = false;
  bool _hasPinnedWidget = false;
  List<int> _systemWallpaperColors = const [];

  Timer? _statsTimer;

  @override
  void initState() {
    super.initState();
    WidgetsBinding.instance.addObserver(this);
    _bootstrap();
  }

  @override
  void dispose() {
    WidgetsBinding.instance.removeObserver(this);
    _statsTimer?.cancel();
    super.dispose();
  }

  @override
  void didChangeAppLifecycleState(AppLifecycleState state) {
    if (state == AppLifecycleState.resumed) {
      _startStatsTimer();
      if (_tabIndex == 0 || _tabIndex == 3) {
        _refreshSystemStats();
      }
      _checkBatteryStatus();
      _checkNotificationStatus();
      _refreshWallpaperColors();
      _refreshPinnedWidgetStatus();
    } else if (state == AppLifecycleState.paused ||
        state == AppLifecycleState.inactive ||
        state == AppLifecycleState.hidden) {
      _statsTimer?.cancel();
      _statsTimer = null;
    }
  }

  void _startStatsTimer() {
    _statsTimer?.cancel();
    _statsTimer = null;
    if (_tabIndex != 0 && _tabIndex != 3) return;
    _statsTimer = Timer.periodic(const Duration(seconds: 4), (_) {
      if (_tabIndex == 0 || _tabIndex == 3) {
        _refreshSystemStats();
      }
    });
  }

  Future<void> _bootstrap() async {
    await _bridge.init(onTabRequested: _handleTabName);

    final loadedCfg = await _bridge.loadConfig();
    final cachedWeather = await _weatherService.loadCachedWeather();
    final savedCity = await _weatherService.getSavedCity();
    final useGps = await _weatherService.getUseGps();
    final stats = await _bridge.getSystemStats();
    final batteryOk = await _bridge.isIgnoringBatteryOptimizations();
    final notifOk = await _bridge.hasNotificationPermission();
    final wallpaperColors = await _bridge.getSystemWallpaperColors();
    final hasWidget = await _bridge.hasPinnedWidget();

    if (mounted) {
      setState(() {
        _config = loadedCfg;
        _weather = cachedWeather;
        _city = savedCity;
        _useGps = useGps;
        _stats = stats;
        _batteryUnrestricted = batteryOk;
        _notificationGranted = notifOk;
        _hasPinnedWidget = hasWidget;
        _systemWallpaperColors = wallpaperColors;
      });
    }

    await _bridge.saveAndSyncConfig(loadedCfg, weather: cachedWeather);

    // Lắng nghe chạm từ Widget
    final initialTab = await _bridge.getInitialTab();
    _handleTabName(initialTab);

    _startStatsTimer();

    await _refreshWeather();
  }

  void _handleTabName(String? tab) {
    if (tab == null || !mounted) return;
    int? target;
    if (tab == 'weather') target = 1;
    if (tab == 'calendar') target = 2;
    if (tab == 'system') target = 3;
    if (tab == 'widget') target = 0;
    if (target != null && mounted) {
      setState(() => _tabIndex = target!);
      _startStatsTimer();
    }
  }

  Future<void> _refreshSystemStats() async {
    final s = await _bridge.getSystemStats();
    if (mounted) setState(() => _stats = s);
  }

  Future<void> _checkBatteryStatus() async {
    final ok = await _bridge.isIgnoringBatteryOptimizations();
    if (mounted) setState(() => _batteryUnrestricted = ok);
  }

  Future<void> _checkNotificationStatus() async {
    final ok = await _bridge.hasNotificationPermission();
    if (mounted) setState(() => _notificationGranted = ok);
  }

  Future<void> _refreshWallpaperColors() async {
    final colors = await _bridge.getSystemWallpaperColors();
    if (mounted && colors.isNotEmpty) {
      setState(() => _systemWallpaperColors = colors);
    }
  }

  Future<void> _refreshPinnedWidgetStatus() async {
    final hasWidget = await _bridge.hasPinnedWidget();
    if (mounted && hasWidget != _hasPinnedWidget) {
      setState(() => _hasPinnedWidget = hasWidget);
    }
  }

  Future<void> _refreshWeather({bool openSettingsIfDenied = false}) async {
    if (_loadingWeather) return;
    if (mounted) setState(() => _loadingWeather = true);

    try {
      double lat = _city.lat;
      double lon = _city.lon;
      String locName = _city.name;

      if (_useGps) {
        final gps = await _weatherService.tryResolveGpsLocation(
          openSettings: openSettingsIfDenied,
        );
        if (gps != null) {
          lat = gps.lat;
          lon = gps.lon;
          locName = gps.name;
          if (mounted) {
            setState(() => _city = CityPreset(locName, lat, lon));
          }
        }
      }

      final fresh = await _weatherService.fetchWeather(
        lat: lat,
        lon: lon,
        locationName: locName,
      );

      if (mounted) {
        setState(() => _weather = fresh);
      }
      await _bridge.saveWeatherToWidget(fresh);
    } catch (e) {
      if (mounted) {
        ScaffoldMessenger.of(context).showSnackBar(
          SnackBar(content: Text('Không cập nhật được thời tiết: $e')),
        );
      }
    } finally {
      if (mounted) setState(() => _loadingWeather = false);
    }
  }

  Future<void> _updateConfig(WidgetConfig newCfg) async {
    setState(() => _config = newCfg);
    await _bridge.saveAndSyncConfig(newCfg, weather: _weather);
  }

  Future<void> _pinWidget() async {
    await _bridge.saveAndSyncConfig(_config, weather: _weather);
    final status = await _bridge.requestPinWidget();
    await _refreshPinnedWidgetStatus();
    if (!mounted) return;
    if (status == 'replaced') {
      ScaffoldMessenger.of(context).showSnackBar(
        const SnackBar(
          content: Text('Đã thay thế Widget cũ trên màn hình chính!'),
          behavior: SnackBarBehavior.floating,
        ),
      );
      return;
    }
    if (status == 'unsupported') {
      showDialog<void>(
        context: context,
        builder: (ctx) => AlertDialog(
          title: const Text('Thêm Widget ra màn hình chính'),
          content: const Text(
            'Thiết bị hoặc Launcher hiện tại yêu cầu thêm thủ công:\n\n'
            '1. Ra màn hình chính và nhấn giữ khoảng trống.\n'
            '2. Chọn mục "Tiện ích" (Widgets).\n'
            '3. Tìm "PML Widget" và kéo thả ra màn hình chính.',
          ),
          actions: [
            FilledButton(
              onPressed: () => Navigator.of(ctx).pop(),
              child: const Text('Đã hiểu'),
            ),
          ],
        ),
      );
    }
  }

  @override
  Widget build(BuildContext context) {
    final titles = [
      'PML Widget',
      'Thời tiết',
      'Lịch Việt',
      'Hệ thống',
    ];

    final isDark = Theme.of(context).brightness == Brightness.dark;

    return Container(
      decoration: BoxDecoration(
        gradient: LinearGradient(
          begin: Alignment.topLeft,
          end: Alignment.bottomRight,
          colors: isDark
              ? const [Color(0xFF071124), Color(0xFF0F1D3A), Color(0xFF132244)]
              : const [Color(0xFFE6F4FF), Color(0xFFEEF2FF), Color(0xFFE8FDFA)],
        ),
      ),
      child: Scaffold(
        backgroundColor: Colors.transparent,
        appBar: AppBar(
          title: Text(
            titles[_tabIndex],
            style: const TextStyle(fontWeight: FontWeight.w800),
          ),
          centerTitle: false,
        ),
        body: IndexedStack(
          index: _tabIndex,
          children: [
            WidgetStudioTab(
              config: _config,
              weather: _weather,
              stats: _stats,
              systemWallpaperColors: _systemWallpaperColors,
              hasPinnedWidget: _hasPinnedWidget,
              isVisible: _tabIndex == 0,
              onConfigChanged: _updateConfig,
              onPinWidget: _pinWidget,
              onRefreshAll: () async {
                await _refreshSystemStats();
                await _refreshWallpaperColors();
                await _refreshWeather();
              },
            ),
            WeatherTab(
              weather: _weather,
              useGps: _useGps,
              isLoading: _loadingWeather,
              currentCity: _city,
              weatherService: _weatherService,
              onToggleGps: (v) async {
                await _weatherService.setUseGps(v);
                setState(() => _useGps = v);
                await _refreshWeather(openSettingsIfDenied: v);
              },
              onSelectCity: (city) async {
                await _weatherService.saveCity(city);
                await _weatherService.setUseGps(false);
                setState(() {
                  _city = city;
                  _useGps = false;
                });
                await _refreshWeather();
              },
              onRefresh: _refreshWeather,
            ),
            VietCalendarTab(notesService: _notesService),
            SystemSettingsTab(
              stats: _stats,
              config: _config,
              isBatteryUnrestricted: _batteryUnrestricted,
              isNotificationGranted: _notificationGranted,
              onConfigChanged: _updateConfig,
              onRequestBatteryUnrestricted: () async {
                await _bridge.requestIgnoreBatteryOptimizations();
                await Future<void>.delayed(const Duration(seconds: 1));
                await _checkBatteryStatus();
              },
              onRequestNotificationPermission: () async {
                await _bridge.requestNotificationPermission();
                await Future<void>.delayed(const Duration(milliseconds: 500));
                await _checkNotificationStatus();
              },
            ),
          ],
        ),
        bottomNavigationBar: NavigationBar(
          backgroundColor: isDark
              ? const Color(0xFF0B162C).withValues(alpha: 0.92)
              : Colors.white.withValues(alpha: 0.88),
          indicatorColor: const Color(0xFF0EA5E9).withValues(alpha: 0.2),
          selectedIndex: _tabIndex,
          onDestinationSelected: (idx) {
            setState(() => _tabIndex = idx);
            if (idx == 0 || idx == 3) {
              _refreshSystemStats();
              _startStatsTimer();
            } else {
              _statsTimer?.cancel();
              _statsTimer = null;
            }
          },
          destinations: const [
            NavigationDestination(
              icon: Icon(Icons.widgets_outlined),
              selectedIcon: Icon(Icons.widgets, color: Color(0xFF0284C7)),
              label: 'Widget',
            ),
            NavigationDestination(
              icon: Icon(Icons.wb_sunny_outlined),
              selectedIcon: Icon(Icons.wb_sunny, color: Color(0xFF0284C7)),
              label: 'Thời tiết',
            ),
            NavigationDestination(
              icon: Icon(Icons.calendar_month_outlined),
              selectedIcon: Icon(Icons.calendar_month, color: Color(0xFF0284C7)),
              label: 'Lịch Việt',
            ),
            NavigationDestination(
              icon: Icon(Icons.memory_outlined),
              selectedIcon: Icon(Icons.memory, color: Color(0xFF0284C7)),
              label: 'Hệ thống',
            ),
          ],
        ),
      ),
    );
  }
}
