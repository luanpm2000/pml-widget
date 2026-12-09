import 'dart:convert';
import 'dart:io';
import 'package:flutter/services.dart';
import 'package:shared_preferences/shared_preferences.dart';
import '../models/weather_data.dart';
import '../models/widget_config.dart';

class WidgetBridgeService {
  static const String _configKey = 'widget_config_v1';
  static const MethodChannel _channel = MethodChannel('vn.pml.widget/system');

  Future<void> init({void Function(String tab)? onTabRequested}) async {
    _channel.setMethodCallHandler((call) async {
      if (call.method == 'onWidgetTab' && call.arguments is String) {
        onTabRequested?.call(call.arguments as String);
      }
    });
  }

  Future<String?> getInitialTab() async {
    if (!Platform.isAndroid) return null;
    try {
      return await _channel.invokeMethod<String>('getInitialTab');
    } catch (_) {
      return null;
    }
  }

  Future<WidgetConfig> loadConfig() async {
    final prefs = await SharedPreferences.getInstance();
    final raw = prefs.getString(_configKey);
    if (raw == null || raw.isEmpty) return const WidgetConfig();
    try {
      var cfg = WidgetConfig.fromJsonString(raw);
      if (!(prefs.getBool('migrated_realtime_on_v16') ?? false)) {
        cfg = cfg.copyWith(realtimeServiceEnabled: true);
        await prefs.setBool('migrated_realtime_on_v16', true);
        await prefs.setString(_configKey, cfg.toJsonString());
      }
      return cfg;
    } catch (_) {
      return const WidgetConfig();
    }
  }

  Future<void> saveAndSyncConfig(WidgetConfig config, {WeatherData? weather}) async {
    final prefs = await SharedPreferences.getInstance();
    await prefs.setString(_configKey, config.toJsonString());

    if (!Platform.isAndroid) return;
    try {
      final payload = <String, dynamic>{
        'cfg_layoutStyle': config.layoutStyle.name,
        'cfg_appearance': config.appearance.name,
        'cfg_glassOpacity': config.glassOpacity,
        'cfg_cornerRadius': config.cornerRadius,
        'cfg_clockScale': config.clockScale,
        'cfg_showSeconds': config.showSeconds,
        'cfg_showLunar': config.showLunar,
        'cfg_showWeather': config.showWeather,
        'cfg_showBattery': config.showBattery,
        'cfg_showTemp': config.showTemp,
        'cfg_showRam': config.showRam,
        'cfg_showStorage': config.showStorage,
        'cfg_tapToOpen': config.tapToOpen,
        'cfg_realtimeService': config.realtimeServiceEnabled,
        'cfg_brandText': config.brandText,
        'cfg_customBgColor': config.customBgColor ?? 0,
        'cfg_customTextColor': config.customTextColor ?? 0,
        'cfg_weekRowMode': config.weekRowMode.name,
      };
      if (weather != null) {
        payload.addAll(_weatherPayload(weather));
      }
      await _channel.invokeMethod('saveWidgetPayload', payload);
    } catch (_) {}
  }

  Future<void> saveWeatherToWidget(WeatherData weather) async {
    if (!Platform.isAndroid) return;
    try {
      await _channel.invokeMethod('saveWidgetPayload', _weatherPayload(weather));
    } catch (_) {}
  }

  Map<String, dynamic> _weatherPayload(WeatherData weather) => {
        'weather_location': weather.locationName,
        'weather_temp': '${weather.currentTemp.round()}°',
        'weather_condition': weather.conditionText,
        'weather_emoji': weather.emoji,
        'weather_code': weather.weatherCode,
        'weather_humidity': weather.humidity,
        'weather_wind': '${weather.windSpeed.round()} km/h',
        'weather_lat': weather.latitude,
        'weather_lon': weather.longitude,
        'weather_daily_json': jsonEncode(weather.daily.map((d) => d.toJson()).toList()),
      };

  Future<SystemStats> getSystemStats() async {
    if (!Platform.isAndroid) {
      return const SystemStats();
    }
    try {
      final result = await _channel.invokeMethod<Map<dynamic, dynamic>>('getSystemStats');
      if (result != null) {
        return SystemStats.fromMap(result);
      }
    } catch (_) {}
    return const SystemStats();
  }

  Future<bool> hasPinnedWidget() async {
    if (!Platform.isAndroid) return false;
    try {
      return await _channel.invokeMethod<bool>('hasPinnedWidget') ?? false;
    } catch (_) {
      return false;
    }
  }

  Future<String> requestPinWidget() async {
    if (!Platform.isAndroid) return 'unsupported';
    try {
      final status = await _channel.invokeMethod<String>('requestPinWidget');
      return status ?? 'unsupported';
    } catch (_) {
      return 'unsupported';
    }
  }

  Future<bool> isIgnoringBatteryOptimizations() async {
    if (!Platform.isAndroid) return true;
    try {
      return await _channel.invokeMethod<bool>('isIgnoringBatteryOptimizations') ?? false;
    } catch (_) {
      return false;
    }
  }

  Future<void> requestIgnoreBatteryOptimizations() async {
    if (!Platform.isAndroid) return;
    try {
      await _channel.invokeMethod('requestIgnoreBatteryOptimizations');
    } catch (_) {}
  }

  Future<bool> hasNotificationPermission() async {
    if (!Platform.isAndroid) return true;
    try {
      return await _channel.invokeMethod<bool>('hasNotificationPermission') ?? false;
    } catch (_) {
      return false;
    }
  }

  Future<bool> requestNotificationPermission() async {
    if (!Platform.isAndroid) return true;
    try {
      return await _channel.invokeMethod<bool>('requestNotificationPermission') ?? false;
    } catch (_) {
      return false;
    }
  }

  Future<List<int>> getSystemWallpaperColors() async {
    if (!Platform.isAndroid) return const [];
    try {
      final raw = await _channel.invokeMethod<List<dynamic>>('getWallpaperColors');
      if (raw == null) return const [];
      return raw.whereType<int>().toList();
    } catch (_) {
      return const [];
    }
  }
}
