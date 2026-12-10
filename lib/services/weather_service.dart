import 'dart:convert';
import 'dart:io';
import 'package:flutter/services.dart';
import 'package:http/http.dart' as http;
import 'package:shared_preferences/shared_preferences.dart';
import '../models/weather_data.dart';

class WeatherService {
  static const String _cacheKey = 'cached_weather_v1';
  static const String _cityPrefKey = 'selected_city_v1';
  static const String _useGpsPrefKey = 'weather_use_gps_v1';
  static const MethodChannel _channel = MethodChannel('vn.pml.widget/system');

  static const List<CityPreset> vietnamCities = [
    CityPreset('Hà Nội', 21.0285, 105.8542),
    CityPreset('TP. Hồ Chí Minh', 10.8231, 106.6297),
    CityPreset('Đà Nẵng', 16.0544, 108.2022),
    CityPreset('Hải Phòng', 20.8449, 106.6881),
    CityPreset('Cần Thơ', 10.0452, 105.7469),
    CityPreset('Huế', 16.4637, 107.5909),
    CityPreset('Nha Trang', 12.2388, 109.1967),
    CityPreset('Đà Lạt', 11.9404, 108.4583),
    CityPreset('Vũng Tàu', 10.3460, 107.0843),
    CityPreset('Quy Nhơn', 13.7829, 109.2197),
    CityPreset('Vinh', 18.6796, 105.6813),
    CityPreset('Hạ Long', 20.9599, 107.0425),
    CityPreset('Biên Hòa', 10.9574, 106.8427),
    CityPreset('Buôn Ma Thuột', 12.6662, 108.0382),
    CityPreset('Phú Quốc', 10.2899, 103.9840),
  ];

  Future<WeatherData?> loadCachedWeather() async {
    final prefs = await SharedPreferences.getInstance();
    final raw = prefs.getString(_cacheKey);
    if (raw == null || raw.isEmpty) return null;
    try {
      return WeatherData.fromJsonString(raw);
    } catch (_) {
      return null;
    }
  }

  Future<bool> getUseGps() async {
    final prefs = await SharedPreferences.getInstance();
    if (!(prefs.getBool('migrated_auto_location_v17') ?? false)) {
      await prefs.setBool('migrated_auto_location_v17', true);
      if (!prefs.containsKey(_cityPrefKey)) {
        await prefs.setBool(_useGpsPrefKey, true);
      }
    }
    return prefs.getBool(_useGpsPrefKey) ?? true;
  }

  Future<void> setUseGps(bool enabled) async {
    final prefs = await SharedPreferences.getInstance();
    await prefs.setBool(_useGpsPrefKey, enabled);
  }

  Future<CityPreset> getSavedCity() async {
    final prefs = await SharedPreferences.getInstance();
    final raw = prefs.getString(_cityPrefKey);
    if (raw != null) {
      try {
        final m = jsonDecode(raw) as Map<String, dynamic>;
        return CityPreset(
          m['name'] as String,
          (m['lat'] as num).toDouble(),
          (m['lon'] as num).toDouble(),
        );
      } catch (_) {}
    }
    return vietnamCities.first;
  }

  Future<void> saveCity(CityPreset city) async {
    final prefs = await SharedPreferences.getInstance();
    await prefs.setString(
      _cityPrefKey,
      jsonEncode({'name': city.name, 'lat': city.lat, 'lon': city.lon}),
    );
  }

  Future<({double lat, double lon, String name})?> tryResolveGpsLocation({
    bool openSettings = false,
  }) async {
    if (Platform.isAndroid) {
      try {
        final res = await _channel
            .invokeMethod<Map<dynamic, dynamic>>(
              'getCoarseLocation',
              {'openSettings': openSettings},
            )
            .timeout(const Duration(seconds: 8));
        final lat = (res?['lat'] as num?)?.toDouble();
        final lon = (res?['lon'] as num?)?.toDouble();
        if (lat != null && lon != null) {
          final name = await reverseGeocodeVi(lat, lon);
          return (lat: lat, lon: lon, name: name);
        }
      } catch (_) {}
    }
    return _tryResolveIpLocation();
  }

  Future<({double lat, double lon, String name})?> _tryResolveIpLocation() async {
    final endpoints = <String>[
      'https://ipwho.is/',
      'https://get.geojs.io/v1/ip/geo.json',
    ];
    for (final url in endpoints) {
      try {
        final resp = await http.get(Uri.parse(url)).timeout(const Duration(seconds: 4));
        if (resp.statusCode != 200) continue;
        final data = jsonDecode(resp.body) as Map<String, dynamic>;
        if (data['success'] == false) continue;
        final latRaw = data['latitude'];
        final lonRaw = data['longitude'];
        final lat = latRaw is num ? latRaw.toDouble() : double.tryParse('$latRaw');
        final lon = lonRaw is num ? lonRaw.toDouble() : double.tryParse('$lonRaw');
        if (lat == null || lon == null) continue;
        final city = (data['city'] as String?)?.trim() ?? '';
        final region = (data['region'] as String?)?.trim() ?? '';
        final rev = await reverseGeocodeVi(lat, lon);
        final fallbackName = [city, if (region.isNotEmpty && region != city) region]
            .where((s) => s.isNotEmpty)
            .join(', ');
        final name = rev != 'Vị trí hiện tại'
            ? rev
            : (fallbackName.isNotEmpty ? fallbackName : 'Vị trí hiện tại');
        return (lat: lat, lon: lon, name: name);
      } catch (_) {}
    }
    return null;
  }

  Future<String> reverseGeocodeVi(double lat, double lon) async {
    try {
      final uri = Uri.parse(
        'https://api.bigdatacloud.net/data/reverse-geocode-client'
        '?latitude=$lat&longitude=$lon&localityLanguage=vi',
      );
      final resp = await http.get(uri).timeout(const Duration(seconds: 6));
      if (resp.statusCode == 200) {
        final data = jsonDecode(resp.body) as Map<String, dynamic>;
        final locality = (data['locality'] as String?)?.trim() ?? '';
        final city = (data['city'] as String?)?.trim() ?? '';
        final principal = (data['principalSubdivision'] as String?)?.trim() ?? '';
        final parts = <String>[
          if (locality.isNotEmpty) locality,
          if (city.isNotEmpty && city != locality) city,
          if (principal.isNotEmpty && principal != city) principal,
        ];
        if (parts.isNotEmpty) {
          return parts.take(2).join(', ');
        }
      }
    } catch (_) {}
    return 'Vị trí hiện tại';
  }

  Future<List<CityPreset>> searchCity(String query) async {
    final trimmed = query.trim();
    if (trimmed.isEmpty) return vietnamCities;
    try {
      final uri = Uri.parse(
        'https://geocoding-api.open-meteo.com/v1/search'
        '?name=${Uri.encodeQueryComponent(trimmed)}&count=8&language=vi&format=json',
      );
      final resp = await http.get(uri).timeout(const Duration(seconds: 6));
      if (resp.statusCode == 200) {
        final data = jsonDecode(resp.body) as Map<String, dynamic>;
        final results = data['results'] as List<dynamic>? ?? [];
        if (results.isNotEmpty) {
          return results.map((item) {
            final m = item as Map<String, dynamic>;
            final name = m['name'] as String? ?? '';
            final admin1 = m['admin1'] as String? ?? '';
            final country = m['country'] as String? ?? '';
            final label = [name, if (admin1.isNotEmpty && admin1 != name) admin1, if (country.isNotEmpty) country].join(', ');
            return CityPreset(
              label,
              (m['latitude'] as num).toDouble(),
              (m['longitude'] as num).toDouble(),
            );
          }).toList();
        }
      }
    } catch (_) {}

    final lower = trimmed.toLowerCase();
    return vietnamCities
        .where((c) => c.name.toLowerCase().contains(lower))
        .toList();
  }

  Future<WeatherData> fetchWeather({
    required double lat,
    required double lon,
    required String locationName,
  }) async {
    final uri = Uri.parse(
      'https://api.open-meteo.com/v1/forecast'
      '?latitude=$lat&longitude=$lon'
      '&current=temperature_2m,relative_humidity_2m,apparent_temperature,is_day,weather_code,wind_speed_10m'
      '&hourly=temperature_2m,weather_code'
      '&daily=weather_code,temperature_2m_max,temperature_2m_min'
      '&timezone=auto&forecast_days=7',
    );

    final resp = await http.get(uri).timeout(const Duration(seconds: 10));
    if (resp.statusCode != 200) {
      throw Exception('Không thể tải thời tiết (${resp.statusCode})');
    }

    final json = jsonDecode(resp.body) as Map<String, dynamic>;
    final current = json['current'] as Map<String, dynamic>;

    final hourlyMap = json['hourly'] as Map<String, dynamic>;
    final hTimes = hourlyMap['time'] as List<dynamic>;
    final hTemps = hourlyMap['temperature_2m'] as List<dynamic>;
    final hCodes = hourlyMap['weather_code'] as List<dynamic>;

    final now = DateTime.now();
    final hourlyList = <HourlyForecast>[];
    for (var i = 0; i < hTimes.length; i++) {
      final t = DateTime.parse(hTimes[i] as String);
      if (!t.isBefore(now.subtract(const Duration(hours: 1))) && hourlyList.length < 24) {
        hourlyList.add(
          HourlyForecast(
            time: t,
            temperature: (hTemps[i] as num).toDouble(),
            weatherCode: (hCodes[i] as num).toInt(),
          ),
        );
      }
    }

    final dailyMap = json['daily'] as Map<String, dynamic>;
    final dTimes = dailyMap['time'] as List<dynamic>;
    final dMax = dailyMap['temperature_2m_max'] as List<dynamic>;
    final dMin = dailyMap['temperature_2m_min'] as List<dynamic>;
    final dCodes = dailyMap['weather_code'] as List<dynamic>;

    final dailyList = <DailyForecast>[];
    for (var i = 0; i < dTimes.length; i++) {
      dailyList.add(
        DailyForecast(
          date: DateTime.parse(dTimes[i] as String),
          tempMax: (dMax[i] as num).toDouble(),
          tempMin: (dMin[i] as num).toDouble(),
          weatherCode: (dCodes[i] as num).toInt(),
        ),
      );
    }

    final result = WeatherData(
      locationName: locationName,
      latitude: lat,
      longitude: lon,
      currentTemp: (current['temperature_2m'] as num).toDouble(),
      apparentTemp: (current['apparent_temperature'] as num).toDouble(),
      humidity: (current['relative_humidity_2m'] as num).toInt(),
      windSpeed: (current['wind_speed_10m'] as num).toDouble(),
      weatherCode: (current['weather_code'] as num).toInt(),
      isDay: (current['is_day'] as num?)?.toInt() == 1,
      updatedAt: DateTime.now(),
      hourly: hourlyList,
      daily: dailyList,
    );

    final prefs = await SharedPreferences.getInstance();
    await prefs.setString(_cacheKey, result.toJsonString());
    return result;
  }
}
