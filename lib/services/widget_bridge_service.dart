import 'dart:convert';
import 'dart:io';
import 'package:flutter/services.dart';
import 'package:home_widget/home_widget.dart';
import 'package:shared_preferences/shared_preferences.dart';
import '../models/weather_data.dart';
import '../models/widget_config.dart';

class WidgetBridgeService {
  static const String _configKey = 'widget_config_v1';
  static const String appGroupId = 'group.vn.pml.widget';
  static const String androidProviderName = 'PmlAppWidgetProvider';
  static const String iOSWidgetName = 'PmlHomeWidget';
  static const MethodChannel _channel = MethodChannel('vn.pml.widget/system');

  Future<void> init() async {
    try {
      await HomeWidget.setAppGroupId(appGroupId);
    } catch (_) {}
  }

  Future<WidgetConfig> loadConfig() async {
    final prefs = await SharedPreferences.getInstance();
    final raw = prefs.getString(_configKey);
    if (raw == null || raw.isEmpty) return const WidgetConfig();
    try {
      var cfg = WidgetConfig.fromJsonString(raw);
      // Tắt dịch vụ nền ngốn RAM 1 lần khi nâng cấp từ bản cũ (< v1.0.6)
      if (!(prefs.getBool('migrated_low_ram_v6') ?? false)) {
        cfg = cfg.copyWith(realtimeServiceEnabled: false);
        await prefs.setBool('migrated_low_ram_v6', true);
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

    try {
      await HomeWidget.saveWidgetData<String>('cfg_layoutStyle', config.layoutStyle.name);
      await HomeWidget.saveWidgetData<String>('cfg_appearance', config.appearance.name);
      await HomeWidget.saveWidgetData<int>('cfg_glassOpacity', config.glassOpacity);
      await HomeWidget.saveWidgetData<int>('cfg_cornerRadius', config.cornerRadius);
      await HomeWidget.saveWidgetData<double>('cfg_clockScale', config.clockScale);
      await HomeWidget.saveWidgetData<bool>('cfg_showSeconds', config.showSeconds);
      await HomeWidget.saveWidgetData<bool>('cfg_showLunar', config.showLunar);
      await HomeWidget.saveWidgetData<bool>('cfg_showWeather', config.showWeather);
      await HomeWidget.saveWidgetData<bool>('cfg_showBattery', config.showBattery);
      await HomeWidget.saveWidgetData<bool>('cfg_showTemp', config.showTemp);
      await HomeWidget.saveWidgetData<bool>('cfg_showRam', config.showRam);
      await HomeWidget.saveWidgetData<bool>('cfg_showStorage', config.showStorage);
      await HomeWidget.saveWidgetData<bool>('cfg_tapToOpen', config.tapToOpen);
      await HomeWidget.saveWidgetData<bool>('cfg_realtimeService', config.realtimeServiceEnabled);
      await HomeWidget.saveWidgetData<String>('cfg_brandText', config.brandText);
      await HomeWidget.saveWidgetData<int>('cfg_customBgColor', config.customBgColor ?? 0);
      await HomeWidget.saveWidgetData<int>('cfg_customTextColor', config.customTextColor ?? 0);
      await HomeWidget.saveWidgetData<String>('cfg_weekRowMode', config.weekRowMode.name);

      if (weather != null) {
        await saveWeatherToWidget(weather);
      }

      if (Platform.isAndroid) {
        await _channel.invokeMethod('setRealtimeService', {
          'enabled': config.realtimeServiceEnabled,
        });
        await _channel.invokeMethod('refreshWidgets');
      }

      await HomeWidget.updateWidget(
        name: androidProviderName,
        androidName: androidProviderName,
        iOSName: iOSWidgetName,
      );
    } catch (_) {}
  }

  Future<void> saveWeatherToWidget(WeatherData weather) async {
    try {
      await HomeWidget.saveWidgetData<String>('weather_location', weather.locationName);
      await HomeWidget.saveWidgetData<String>(
        'weather_temp',
        '${weather.currentTemp.round()}°',
      );
      await HomeWidget.saveWidgetData<String>('weather_condition', weather.conditionText);
      await HomeWidget.saveWidgetData<String>('weather_emoji', weather.emoji);
      await HomeWidget.saveWidgetData<int>('weather_code', weather.weatherCode);
      await HomeWidget.saveWidgetData<int>('weather_humidity', weather.humidity);
      await HomeWidget.saveWidgetData<String>(
        'weather_wind',
        '${weather.windSpeed.round()} km/h',
      );
      await HomeWidget.saveWidgetData<double>('weather_lat', weather.latitude);
      await HomeWidget.saveWidgetData<double>('weather_lon', weather.longitude);
      await HomeWidget.saveWidgetData<String>(
        'weather_daily_json',
        jsonEncode(weather.daily.map((d) => d.toJson()).toList()),
      );

      if (Platform.isAndroid) {
        await _channel.invokeMethod('refreshWidgets');
      }
      await HomeWidget.updateWidget(
        name: androidProviderName,
        androidName: androidProviderName,
        iOSName: iOSWidgetName,
      );
    } catch (_) {}
  }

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

  Future<bool> requestPinWidget() async {
    if (!Platform.isAndroid) return false;
    try {
      final ok = await _channel.invokeMethod<bool>('requestPinWidget');
      return ok ?? false;
    } catch (_) {
      return false;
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

  Future<void> requestNotificationPermission() async {
    if (!Platform.isAndroid) return;
    try {
      await _channel.invokeMethod('requestNotificationPermission');
    } catch (_) {}
  }
}
