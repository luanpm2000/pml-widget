import 'dart:convert';

class HourlyForecast {
  final DateTime time;
  final double temperature;
  final int weatherCode;

  const HourlyForecast({
    required this.time,
    required this.temperature,
    required this.weatherCode,
  });

  Map<String, dynamic> toJson() => {
        'time': time.toIso8601String(),
        'temperature': temperature,
        'weatherCode': weatherCode,
      };

  factory HourlyForecast.fromJson(Map<String, dynamic> json) => HourlyForecast(
        time: DateTime.parse(json['time'] as String),
        temperature: (json['temperature'] as num).toDouble(),
        weatherCode: (json['weatherCode'] as num).toInt(),
      );
}

class DailyForecast {
  final DateTime date;
  final double tempMax;
  final double tempMin;
  final int weatherCode;

  const DailyForecast({
    required this.date,
    required this.tempMax,
    required this.tempMin,
    required this.weatherCode,
  });

  Map<String, dynamic> toJson() => {
        'date': date.toIso8601String(),
        'tempMax': tempMax,
        'tempMin': tempMin,
        'weatherCode': weatherCode,
      };

  factory DailyForecast.fromJson(Map<String, dynamic> json) => DailyForecast(
        date: DateTime.parse(json['date'] as String),
        tempMax: (json['tempMax'] as num).toDouble(),
        tempMin: (json['tempMin'] as num).toDouble(),
        weatherCode: (json['weatherCode'] as num).toInt(),
      );
}

class WeatherData {
  final String locationName;
  final double latitude;
  final double longitude;
  final double currentTemp;
  final double apparentTemp;
  final int humidity;
  final double windSpeed;
  final int weatherCode;
  final bool isDay;
  final DateTime updatedAt;
  final List<HourlyForecast> hourly;
  final List<DailyForecast> daily;

  const WeatherData({
    required this.locationName,
    required this.latitude,
    required this.longitude,
    required this.currentTemp,
    required this.apparentTemp,
    required this.humidity,
    required this.windSpeed,
    required this.weatherCode,
    required this.isDay,
    required this.updatedAt,
    required this.hourly,
    required this.daily,
  });

  String get conditionText => describeWmoCode(weatherCode);
  String get emoji => emojiForWmoCode(weatherCode, isDay: isDay);

  Map<String, dynamic> toJson() => {
        'locationName': locationName,
        'latitude': latitude,
        'longitude': longitude,
        'currentTemp': currentTemp,
        'apparentTemp': apparentTemp,
        'humidity': humidity,
        'windSpeed': windSpeed,
        'weatherCode': weatherCode,
        'isDay': isDay,
        'updatedAt': updatedAt.toIso8601String(),
        'hourly': hourly.map((e) => e.toJson()).toList(),
        'daily': daily.map((e) => e.toJson()).toList(),
      };

  factory WeatherData.fromJson(Map<String, dynamic> json) => WeatherData(
        locationName: json['locationName'] as String,
        latitude: (json['latitude'] as num).toDouble(),
        longitude: (json['longitude'] as num).toDouble(),
        currentTemp: (json['currentTemp'] as num).toDouble(),
        apparentTemp: (json['apparentTemp'] as num).toDouble(),
        humidity: (json['humidity'] as num).toInt(),
        windSpeed: (json['windSpeed'] as num).toDouble(),
        weatherCode: (json['weatherCode'] as num).toInt(),
        isDay: json['isDay'] as bool? ?? true,
        updatedAt: DateTime.parse(json['updatedAt'] as String),
        hourly: (json['hourly'] as List<dynamic>? ?? [])
            .map((e) => HourlyForecast.fromJson(e as Map<String, dynamic>))
            .toList(),
        daily: (json['daily'] as List<dynamic>? ?? [])
            .map((e) => DailyForecast.fromJson(e as Map<String, dynamic>))
            .toList(),
      );

  String toJsonString() => jsonEncode(toJson());
  factory WeatherData.fromJsonString(String raw) =>
      WeatherData.fromJson(jsonDecode(raw) as Map<String, dynamic>);

  static String describeWmoCode(int code) {
    if (code == 0) return 'Trời quang';
    if (code == 1) return 'Ít mây';
    if (code == 2) return 'Có mây';
    if (code == 3) return 'Nhiều mây';
    if (code == 45 || code == 48) return 'Sương mù';
    if (code >= 51 && code <= 55) return 'Mưa phùn';
    if (code >= 56 && code <= 57) return 'Mưa phùn lạnh';
    if (code >= 61 && code <= 65) return 'Mưa rào';
    if (code >= 66 && code <= 67) return 'Mưa lạnh';
    if (code >= 71 && code <= 77) return 'Tuyết rơi';
    if (code >= 80 && code <= 82) return 'Mưa rào lớn';
    if (code >= 85 && code <= 86) return 'Mưa tuyết';
    if (code == 95) return 'Dông bão';
    if (code == 96 || code == 99) return 'Dông kèm mưa đá';
    return 'Ổn định';
  }

  static String emojiForWmoCode(int code, {bool isDay = true}) {
    if (code == 0 || code == 1) return isDay ? '☀️' : '🌙';
    if (code == 2) return isDay ? '⛅' : '☁️';
    if (code == 3) return '☁️';
    if (code == 45 || code == 48) return '🌫️';
    if (code >= 51 && code <= 67) return '🌧️';
    if (code >= 80 && code <= 82) return '🌦️';
    if (code >= 95) return '⛈️';
    return isDay ? '🌤️' : '🌙';
  }
}

class CityPreset {
  final String name;
  final double lat;
  final double lon;

  const CityPreset(this.name, this.lat, this.lon);
}

class SystemStats {
  final int batteryLevel;
  final bool isCharging;
  final double batteryTempC;
  final double ramUsedGb;
  final double ramTotalGb;
  final double storageFreeGb;
  final double storageTotalGb;

  const SystemStats({
    this.batteryLevel = 85,
    this.isCharging = false,
    this.batteryTempC = 33.5,
    this.ramUsedGb = 4.6,
    this.ramTotalGb = 8.0,
    this.storageFreeGb = 64.0,
    this.storageTotalGb = 128.0,
  });

  factory SystemStats.fromMap(Map<dynamic, dynamic> map) {
    return SystemStats(
      batteryLevel: (map['batteryLevel'] as num?)?.toInt() ?? 85,
      isCharging: map['isCharging'] as bool? ?? false,
      batteryTempC: (map['batteryTempC'] as num?)?.toDouble() ?? 33.5,
      ramUsedGb: (map['ramUsedGb'] as num?)?.toDouble() ?? 4.6,
      ramTotalGb: (map['ramTotalGb'] as num?)?.toDouble() ?? 8.0,
      storageFreeGb: (map['storageFreeGb'] as num?)?.toDouble() ?? 64.0,
      storageTotalGb: (map['storageTotalGb'] as num?)?.toDouble() ?? 128.0,
    );
  }
}
