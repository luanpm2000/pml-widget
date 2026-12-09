import 'dart:convert';

enum WidgetLayoutStyle {
  systemStats, // Kiểu mới: Thông số hệ thống (Pin, nhiệt độ, RAM, ổ cứng + đồng hồ + lịch tuần)
  classic, // Cổ điển: Thời tiết + pin + nhiệt độ + lịch âm dương
  simple, // Đơn giản: Đồng hồ + thời tiết + dự báo (không pin)
  combined, // Kết hợp: Đồng hồ dọc + pin + lịch tuần & dự báo 4 ngày
  htcPro, // HTC Pro: Đồng hồ lật 2 thẻ lớn + ngày dương/âm + pin + thời tiết lớn
  materialYou, // Material Pill: Phong cách Pixel / One UI viên thuốc bo tròn
  bentoGrid, // Bento iOS 18: Chia khối đa năng hiện đại + thời tiết nổi bật
  minimalZen, // Tối giản Zen: Đồng hồ căn giữa cỡ lớn + Âm lịch Hoàng Đạo
}

enum WidgetAppearance {
  light, // Chuẩn sáng
  dark, // Chuẩn tối
  liquidGlass, // Liquid Glass (kính lỏng hoà hình nền)
}

enum WeekRowMode {
  calendar, // Lịch tuần 7 ngày
  forecast, // Dự báo thời tiết 7 ngày
}

class WidgetConfig {
  final WidgetLayoutStyle layoutStyle;
  final WidgetAppearance appearance;
  final int glassOpacity; // 0 - 100
  final int cornerRadius; // 8 - 36
  final double clockScale; // 0.8 - 1.3
  final bool showSeconds;
  final bool showLunar;
  final bool showWeather;
  final bool showBattery;
  final bool showTemp;
  final bool showRam;
  final bool showStorage;
  final bool tapToOpen;
  final bool realtimeServiceEnabled;
  final String brandText;
  final int? customBgColor;
  final int? customTextColor;
  final WeekRowMode weekRowMode;

  const WidgetConfig({
    this.layoutStyle = WidgetLayoutStyle.systemStats,
    this.appearance = WidgetAppearance.liquidGlass,
    this.glassOpacity = 42,
    this.cornerRadius = 24,
    this.clockScale = 1.0,
    this.showSeconds = false,
    this.showLunar = true,
    this.showWeather = true,
    this.showBattery = true,
    this.showTemp = true,
    this.showRam = true,
    this.showStorage = true,
    this.tapToOpen = true,
    this.realtimeServiceEnabled = false,
    this.brandText = 'PML Widget',
    this.customBgColor,
    this.customTextColor,
    this.weekRowMode = WeekRowMode.calendar,
  });

  WidgetConfig copyWith({
    WidgetLayoutStyle? layoutStyle,
    WidgetAppearance? appearance,
    int? glassOpacity,
    int? cornerRadius,
    double? clockScale,
    bool? showSeconds,
    bool? showLunar,
    bool? showWeather,
    bool? showBattery,
    bool? showTemp,
    bool? showRam,
    bool? showStorage,
    bool? tapToOpen,
    bool? realtimeServiceEnabled,
    String? brandText,
    int? customBgColor,
    bool clearCustomBgColor = false,
    int? customTextColor,
    bool clearCustomTextColor = false,
    WeekRowMode? weekRowMode,
  }) {
    return WidgetConfig(
      layoutStyle: layoutStyle ?? this.layoutStyle,
      appearance: appearance ?? this.appearance,
      glassOpacity: glassOpacity ?? this.glassOpacity,
      cornerRadius: cornerRadius ?? this.cornerRadius,
      clockScale: clockScale ?? this.clockScale,
      showSeconds: showSeconds ?? this.showSeconds,
      showLunar: showLunar ?? this.showLunar,
      showWeather: showWeather ?? this.showWeather,
      showBattery: showBattery ?? this.showBattery,
      showTemp: showTemp ?? this.showTemp,
      showRam: showRam ?? this.showRam,
      showStorage: showStorage ?? this.showStorage,
      tapToOpen: tapToOpen ?? this.tapToOpen,
      realtimeServiceEnabled: realtimeServiceEnabled ?? this.realtimeServiceEnabled,
      brandText: brandText ?? this.brandText,
      customBgColor: clearCustomBgColor ? null : (customBgColor ?? this.customBgColor),
      customTextColor: clearCustomTextColor ? null : (customTextColor ?? this.customTextColor),
      weekRowMode: weekRowMode ?? this.weekRowMode,
    );
  }

  Map<String, dynamic> toJson() => {
        'layoutStyle': layoutStyle.name,
        'appearance': appearance.name,
        'glassOpacity': glassOpacity,
        'cornerRadius': cornerRadius,
        'clockScale': clockScale,
        'showSeconds': showSeconds,
        'showLunar': showLunar,
        'showWeather': showWeather,
        'showBattery': showBattery,
        'showTemp': showTemp,
        'showRam': showRam,
        'showStorage': showStorage,
        'tapToOpen': tapToOpen,
        'realtimeServiceEnabled': realtimeServiceEnabled,
        'brandText': brandText,
        'customBgColor': customBgColor,
        'customTextColor': customTextColor,
        'weekRowMode': weekRowMode.name,
      };

  factory WidgetConfig.fromJson(Map<String, dynamic> json) {
    return WidgetConfig(
      layoutStyle: WidgetLayoutStyle.values.firstWhere(
        (e) => e.name == json['layoutStyle'],
        orElse: () => WidgetLayoutStyle.systemStats,
      ),
      appearance: WidgetAppearance.values.firstWhere(
        (e) => e.name == json['appearance'],
        orElse: () => WidgetAppearance.liquidGlass,
      ),
      glassOpacity: (json['glassOpacity'] as num?)?.toInt() ?? 42,
      cornerRadius: (json['cornerRadius'] as num?)?.toInt() ?? 24,
      clockScale: (json['clockScale'] as num?)?.toDouble() ?? 1.0,
      showSeconds: json['showSeconds'] as bool? ?? false,
      showLunar: json['showLunar'] as bool? ?? true,
      showWeather: json['showWeather'] as bool? ?? true,
      showBattery: json['showBattery'] as bool? ?? true,
      showTemp: json['showTemp'] as bool? ?? true,
      showRam: json['showRam'] as bool? ?? true,
      showStorage: json['showStorage'] as bool? ?? true,
      tapToOpen: json['tapToOpen'] as bool? ?? true,
      realtimeServiceEnabled: json['realtimeServiceEnabled'] as bool? ?? false,
      brandText: json['brandText'] as String? ?? 'PML Widget',
      customBgColor: (json['customBgColor'] as num?)?.toInt(),
      customTextColor: (json['customTextColor'] as num?)?.toInt(),
      weekRowMode: WeekRowMode.values.firstWhere(
        (e) => e.name == json['weekRowMode'],
        orElse: () => WeekRowMode.calendar,
      ),
    );
  }

  String toJsonString() => jsonEncode(toJson());

  factory WidgetConfig.fromJsonString(String raw) =>
      WidgetConfig.fromJson(jsonDecode(raw) as Map<String, dynamic>);

  static String layoutTitle(WidgetLayoutStyle style) {
    switch (style) {
      case WidgetLayoutStyle.systemStats:
        return 'Thông số máy';
      case WidgetLayoutStyle.classic:
        return 'Cổ điển';
      case WidgetLayoutStyle.simple:
        return 'Đơn giản';
      case WidgetLayoutStyle.combined:
        return 'Kết hợp';
      case WidgetLayoutStyle.htcPro:
        return 'Đồng hồ lật';
      case WidgetLayoutStyle.materialYou:
        return 'Viên thuốc Pill';
      case WidgetLayoutStyle.bentoGrid:
        return 'Bento Đa khối';
      case WidgetLayoutStyle.minimalZen:
        return 'Tối giản Zen';
    }
  }

  static String layoutSubtitle(WidgetLayoutStyle style) {
    switch (style) {
      case WidgetLayoutStyle.systemStats:
        return 'Đồng hồ, pin, nhiệt, RAM, ổ cứng & lịch';
      case WidgetLayoutStyle.classic:
        return 'Thời tiết chi tiết, pin, nhiệt & âm lịch';
      case WidgetLayoutStyle.simple:
        return 'Đồng hồ, thời tiết & dự báo gọn nhẹ';
      case WidgetLayoutStyle.combined:
        return 'Đồng hồ dọc, pin & dự báo 4 ngày';
      case WidgetLayoutStyle.htcPro:
        return 'Hai thẻ lật lớn, thời tiết, ngày & pin';
      case WidgetLayoutStyle.materialYou:
        return 'Phong cách One UI / Pixel bo tròn hiện đại';
      case WidgetLayoutStyle.bentoGrid:
        return 'Ô Bento iOS thời tiết lớn & dự báo';
      case WidgetLayoutStyle.minimalZen:
        return 'Giờ căn giữa lớn, Âm lịch & Hoàng Đạo';
    }
  }

  static String appearanceTitle(WidgetAppearance appearance) {
    switch (appearance) {
      case WidgetAppearance.light:
        return 'Chuẩn sáng';
      case WidgetAppearance.dark:
        return 'Chuẩn tối';
      case WidgetAppearance.liquidGlass:
        return 'Liquid Glass';
    }
  }
}
