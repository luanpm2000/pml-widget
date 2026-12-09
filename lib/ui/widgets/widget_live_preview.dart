import 'dart:async';
import 'dart:math' as math;
import 'dart:ui';
import 'package:flutter/material.dart';
import '../../core/vietnamese_lunar.dart';
import '../../models/weather_data.dart';
import '../../models/widget_config.dart';

class WidgetLivePreview extends StatefulWidget {
  final WidgetConfig config;
  final WeatherData? weather;
  final SystemStats stats;
  final int wallpaperIndex;
  final List<int> systemWallpaperColors;
  final bool isVisible;

  const WidgetLivePreview({
    super.key,
    required this.config,
    required this.weather,
    required this.stats,
    this.wallpaperIndex = 0,
    this.systemWallpaperColors = const [],
    this.isVisible = true,
  });

  @override
  State<WidgetLivePreview> createState() => _WidgetLivePreviewState();
}

class _WidgetLivePreviewState extends State<WidgetLivePreview>
    with WidgetsBindingObserver {
  Timer? _timer;
  DateTime _now = DateTime.now();
  bool _isResumed = true;

  @override
  void initState() {
    super.initState();
    WidgetsBinding.instance.addObserver(this);
    _rescheduleTimer();
  }

  @override
  void didUpdateWidget(covariant WidgetLivePreview oldWidget) {
    super.didUpdateWidget(oldWidget);
    if (oldWidget.isVisible != widget.isVisible ||
        oldWidget.config.showSeconds != widget.config.showSeconds) {
      if (widget.isVisible && !oldWidget.isVisible) {
        _now = DateTime.now();
      }
      _rescheduleTimer();
    }
  }

  @override
  void didChangeAppLifecycleState(AppLifecycleState state) {
    final resumed = state == AppLifecycleState.resumed;
    if (_isResumed == resumed) return;
    _isResumed = resumed;
    if (resumed && mounted) {
      setState(() => _now = DateTime.now());
    }
    _rescheduleTimer();
  }

  void _rescheduleTimer() {
    _timer?.cancel();
    _timer = null;
    if (!widget.isVisible || !_isResumed) return;
    final period = widget.config.showSeconds
        ? const Duration(seconds: 1)
        : const Duration(seconds: 15);
    _timer = Timer.periodic(period, (_) {
      if (mounted) setState(() => _now = DateTime.now());
    });
  }

  @override
  void dispose() {
    WidgetsBinding.instance.removeObserver(this);
    _timer?.cancel();
    super.dispose();
  }

  List<Color> _wallpaperColors(int index) {
    final normalized = index % 5;
    if (normalized == 0) {
      if (widget.systemWallpaperColors.length >= 3) {
        return widget.systemWallpaperColors.take(3).map(Color.new).toList();
      }
      if (widget.systemWallpaperColors.length == 2) {
        final c1 = Color(widget.systemWallpaperColors[0]);
        final c2 = Color(widget.systemWallpaperColors[1]);
        return [c1, Color.lerp(c1, c2, 0.5)!, c2];
      }
      if (widget.systemWallpaperColors.length == 1) {
        final c = Color(widget.systemWallpaperColors.first);
        return [c, Color.lerp(c, const Color(0xFF0F172A), 0.45)!, c.withValues(alpha: 0.85)];
      }
      return const [Color(0xFF0F172A), Color(0xFF312E81), Color(0xFF0E7490)];
    }
    switch (normalized) {
      case 1:
        return const [Color(0xFF0F172A), Color(0xFF312E81), Color(0xFF0E7490)];
      case 2:
        return const [Color(0xFF7C2D12), Color(0xFFBE185D), Color(0xFF4C1D95)];
      case 3:
        return const [Color(0xFF064E3B), Color(0xFF047857), Color(0xFF0F766E)];
      default:
        return const [Color(0xFFCBD5E1), Color(0xFF93C5FD), Color(0xFFE0E7FF)];
    }
  }

  @override
  Widget build(BuildContext context) {
    final cfg = widget.config;
    final radius = cfg.cornerRadius.toDouble();

    final isDarkText = cfg.customTextColor != null
        ? false
        : cfg.appearance == WidgetAppearance.light;

    final Color textColor = cfg.customTextColor != null
        ? Color(cfg.customTextColor!)
        : (isDarkText ? const Color(0xFF0F172A) : Colors.white);

    final Color subTextColor = textColor.withValues(alpha: 0.78);
    final Color accentColor = isDarkText
        ? const Color(0xFF2563EB)
        : const Color(0xFF38BDF8);

    Color bgColor;
    if (cfg.customBgColor != null) {
      final base = Color(cfg.customBgColor!);
      final alpha = cfg.appearance == WidgetAppearance.liquidGlass
          ? (cfg.glassOpacity / 100.0).clamp(0.05, 0.98)
          : 0.94;
      bgColor = base.withValues(alpha: alpha);
    } else if (cfg.appearance == WidgetAppearance.light) {
      bgColor = Colors.white.withValues(alpha: 0.94);
    } else if (cfg.appearance == WidgetAppearance.dark) {
      bgColor = const Color(0xFF111827).withValues(alpha: 0.93);
    } else {
      final alpha = (cfg.glassOpacity / 100.0).clamp(0.06, 0.92);
      bgColor = Colors.white.withValues(alpha: alpha * 0.35);
    }

    final borderColor = cfg.appearance == WidgetAppearance.light
        ? Colors.black.withValues(alpha: 0.08)
        : Colors.white.withValues(alpha: 0.24);

    return Container(
      padding: const EdgeInsets.all(14),
      decoration: BoxDecoration(
        borderRadius: BorderRadius.circular(24),
        gradient: LinearGradient(
          begin: Alignment.topLeft,
          end: Alignment.bottomRight,
          colors: _wallpaperColors(widget.wallpaperIndex),
        ),
        boxShadow: [
          BoxShadow(
            color: Colors.black.withValues(alpha: 0.22),
            blurRadius: 18,
            offset: const Offset(0, 8),
          ),
        ],
      ),
      child: ClipRRect(
        borderRadius: BorderRadius.circular(radius),
        child: BackdropFilter(
          filter: ImageFilter.blur(
            sigmaX: cfg.appearance == WidgetAppearance.liquidGlass ? 16 : 0,
            sigmaY: cfg.appearance == WidgetAppearance.liquidGlass ? 16 : 0,
          ),
          child: Container(
            padding: const EdgeInsets.all(14),
            decoration: BoxDecoration(
              color: bgColor,
              borderRadius: BorderRadius.circular(radius),
              border: Border.all(color: borderColor, width: 1.1),
            ),
            child: _buildBody(cfg, textColor, subTextColor, accentColor),
          ),
        ),
      ),
    );
  }

  String _timeString(WidgetConfig cfg) {
    final hh = _now.hour.toString().padLeft(2, '0');
    final mm = _now.minute.toString().padLeft(2, '0');
    if (cfg.showSeconds) {
      final ss = _now.second.toString().padLeft(2, '0');
      return '$hh:$mm:$ss';
    }
    return '$hh:$mm';
  }

  Widget _buildBody(
    WidgetConfig cfg,
    Color textColor,
    Color subTextColor,
    Color accentColor,
  ) {
    final info = VietnameseLunar.inspect(_now);
    final weather = widget.weather;
    final stats = widget.stats;

    switch (cfg.layoutStyle) {
      case WidgetLayoutStyle.systemStats:
        return _buildSystemStatsLayout(
          cfg,
          info,
          weather,
          stats,
          textColor,
          subTextColor,
          accentColor,
        );
      case WidgetLayoutStyle.classic:
        return _buildClassicLayout(
          cfg,
          info,
          weather,
          stats,
          textColor,
          subTextColor,
          accentColor,
        );
      case WidgetLayoutStyle.simple:
        return _buildSimpleLayout(
          cfg,
          info,
          weather,
          textColor,
          subTextColor,
          accentColor,
        );
      case WidgetLayoutStyle.combined:
        return _buildCombinedLayout(
          cfg,
          info,
          weather,
          stats,
          textColor,
          subTextColor,
          accentColor,
        );
      case WidgetLayoutStyle.htcPro:
        return _buildHtcProLayout(
          cfg,
          info,
          weather,
          stats,
          textColor,
          subTextColor,
          accentColor,
        );
      case WidgetLayoutStyle.materialYou:
        return _buildMaterialYouLayout(
          cfg,
          info,
          weather,
          stats,
          textColor,
          subTextColor,
          accentColor,
        );
      case WidgetLayoutStyle.bentoGrid:
        return _buildBentoGridLayout(
          cfg,
          info,
          weather,
          stats,
          textColor,
          subTextColor,
          accentColor,
        );
      case WidgetLayoutStyle.minimalZen:
        return _buildMinimalZenLayout(
          cfg,
          info,
          weather,
          stats,
          textColor,
          subTextColor,
          accentColor,
        );
    }
  }

  Widget _buildSystemStatsLayout(
    WidgetConfig cfg,
    DayDetailInfo info,
    WeatherData? weather,
    SystemStats stats,
    Color textColor,
    Color subTextColor,
    Color accentColor,
  ) {
    final ramPct = stats.ramTotalGb > 0 ? (stats.ramUsedGb / stats.ramTotalGb).clamp(0.05, 1.0) : 0.5;
    final freePct = stats.storageTotalGb > 0
        ? (stats.storageFreeGb / stats.storageTotalGb).clamp(0.05, 1.0)
        : 0.6;
    final tempPct = ((stats.batteryTempC - 20.0) / 30.0).clamp(0.05, 1.0);

    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      mainAxisSize: MainAxisSize.min,
      children: [
        Row(
          crossAxisAlignment: CrossAxisAlignment.center,
          children: [
            Expanded(
              flex: 9,
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Text(
                    _timeString(cfg),
                    style: TextStyle(
                      fontSize: (cfg.showSeconds ? 28 : 36) * cfg.clockScale,
                      fontWeight: FontWeight.w800,
                      letterSpacing: -1,
                      color: textColor,
                      height: 1.02,
                    ),
                  ),
                  const SizedBox(height: 4),
                  Text(
                    '${info.weekdayVi}, ${_now.day} tháng ${_now.month}',
                    style: TextStyle(
                      fontSize: 12,
                      fontWeight: FontWeight.w700,
                      color: textColor,
                    ),
                  ),
                  if (cfg.showLunar)
                    Text(
                      'Âm lịch: ${info.lunar.shortLabel} · ${info.dayCanChi}',
                      style: TextStyle(fontSize: 11, color: subTextColor),
                    ),
                ],
              ),
            ),
            const SizedBox(width: 8),
            Expanded(
              flex: 11,
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.end,
                children: [
                  if (cfg.showWeather)
                    Row(
                      mainAxisAlignment: MainAxisAlignment.end,
                      children: [
                        Text(
                          weather?.emoji ?? '⛅',
                          style: const TextStyle(fontSize: 16),
                        ),
                        const SizedBox(width: 4),
                        Text(
                          weather != null ? '${weather.currentTemp.round()}°' : '--°',
                          style: TextStyle(
                            fontSize: 16,
                            fontWeight: FontWeight.w800,
                            color: textColor,
                          ),
                        ),
                        const SizedBox(width: 4),
                        Flexible(
                          child: Text(
                            weather?.locationName ?? 'Hà Nội',
                            style: TextStyle(fontSize: 10.5, color: subTextColor),
                            overflow: TextOverflow.ellipsis,
                          ),
                        ),
                      ],
                    ),
                  const SizedBox(height: 6),
                  Row(
                    children: [
                      if (cfg.showBattery)
                        Expanded(
                          child: _progressStatCard(
                            label: stats.isCharging ? 'PIN ⚡' : 'PIN',
                            value: '${stats.batteryLevel}%',
                            progress: stats.batteryLevel / 100.0,
                            barColor: const Color(0xFF22C55E),
                            textColor: textColor,
                            subTextColor: subTextColor,
                          ),
                        ),
                      if (cfg.showBattery && cfg.showTemp) const SizedBox(width: 5),
                      if (cfg.showTemp)
                        Expanded(
                          child: _progressStatCard(
                            label: 'NHIỆT ĐỘ',
                            value: '${stats.batteryTempC.toStringAsFixed(1)}°C',
                            progress: tempPct,
                            barColor: const Color(0xFFF59E0B),
                            textColor: textColor,
                            subTextColor: subTextColor,
                          ),
                        ),
                    ],
                  ),
                  if (cfg.showRam || cfg.showStorage) ...[
                    const SizedBox(height: 5),
                    Row(
                      children: [
                        if (cfg.showRam)
                          Expanded(
                            child: _progressStatCard(
                              label: 'RAM',
                              value: '${(ramPct * 100).round()}%',
                              progress: ramPct,
                              barColor: const Color(0xFFA855F7),
                              textColor: textColor,
                              subTextColor: subTextColor,
                            ),
                          ),
                        if (cfg.showRam && cfg.showStorage) const SizedBox(width: 5),
                        if (cfg.showStorage)
                          Expanded(
                            child: _progressStatCard(
                              label: 'TRỐNG',
                              value: '${stats.storageFreeGb.toStringAsFixed(0)} GB',
                              progress: freePct,
                              barColor: const Color(0xFF38BDF8),
                              textColor: textColor,
                              subTextColor: subTextColor,
                            ),
                          ),
                      ],
                    ),
                  ],
                ],
              ),
            ),
          ],
        ),
        const SizedBox(height: 10),
        _buildWeekStrip(cfg, weather, textColor, subTextColor, accentColor),
      ],
    );
  }

  Widget _progressStatCard({
    required String label,
    required String value,
    required double progress,
    required Color barColor,
    required Color textColor,
    required Color subTextColor,
  }) {
    return Container(
      padding: const EdgeInsets.fromLTRB(7, 5, 7, 5),
      decoration: BoxDecoration(
        color: textColor.withValues(alpha: 0.10),
        borderRadius: BorderRadius.circular(10),
        border: Border.all(color: textColor.withValues(alpha: 0.12)),
      ),
      child: Column(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          Row(
            children: [
              Container(
                width: 5,
                height: 5,
                decoration: BoxDecoration(color: barColor, shape: BoxShape.circle),
              ),
              const SizedBox(width: 4),
              Expanded(
                child: Text(
                  label,
                  style: TextStyle(fontSize: 8.5, fontWeight: FontWeight.w700, color: subTextColor),
                  overflow: TextOverflow.ellipsis,
                ),
              ),
            ],
          ),
          const SizedBox(height: 2),
          Text(
            value,
            style: TextStyle(fontSize: 11.5, fontWeight: FontWeight.w800, color: textColor),
          ),
          const SizedBox(height: 3),
          ClipRRect(
            borderRadius: BorderRadius.circular(4),
            child: LinearProgressIndicator(
              value: progress.clamp(0.05, 1.0),
              minHeight: 3,
              backgroundColor: textColor.withValues(alpha: 0.14),
              valueColor: AlwaysStoppedAnimation<Color>(barColor),
            ),
          ),
        ],
      ),
    );
  }

  Widget _buildClassicLayout(
    WidgetConfig cfg,
    DayDetailInfo info,
    WeatherData? weather,
    SystemStats stats,
    Color textColor,
    Color subTextColor,
    Color accentColor,
  ) {
    return Column(
      mainAxisSize: MainAxisSize.min,
      children: [
        Row(
          children: [
            Expanded(
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  if (cfg.showWeather)
                    Row(
                      children: [
                        Text(weather?.emoji ?? '⛅', style: const TextStyle(fontSize: 28)),
                        const SizedBox(width: 8),
                        Text(
                          weather != null ? '${weather.currentTemp.round()}°C' : '--°C',
                          style: TextStyle(
                            fontSize: 24,
                            fontWeight: FontWeight.w800,
                            color: textColor,
                          ),
                        ),
                      ],
                    ),
                  Text(
                    '${weather?.conditionText ?? 'Đang cập nhật'} • ${weather?.locationName ?? 'Hà Nội'}',
                    style: TextStyle(fontSize: 11.5, color: subTextColor),
                    maxLines: 1,
                    overflow: TextOverflow.ellipsis,
                  ),
                ],
              ),
            ),
            Column(
              crossAxisAlignment: CrossAxisAlignment.end,
              children: [
                Text(
                  _timeString(cfg),
                  style: TextStyle(
                    fontSize: 26 * cfg.clockScale,
                    fontWeight: FontWeight.w800,
                    color: textColor,
                  ),
                ),
                Text(
                  '${_now.day}/${_now.month} ${cfg.showLunar ? '· ÂL ${info.lunar.shortLabel}' : ''}',
                  style: TextStyle(fontSize: 11, color: subTextColor),
                ),
              ],
            ),
          ],
        ),
        const SizedBox(height: 10),
        Row(
          children: [
            if (cfg.showBattery)
              Expanded(
                child: _statChip(
                  stats.isCharging ? '⚡ Sạc' : '🔋 Pin',
                  '${stats.batteryLevel}%',
                  textColor,
                  subTextColor,
                ),
              ),
            if (cfg.showBattery && cfg.showTemp) const SizedBox(width: 8),
            if (cfg.showTemp)
              Expanded(
                child: _statChip(
                  '🌡️ Máy',
                  '${stats.batteryTempC.toStringAsFixed(1)}°C',
                  textColor,
                  subTextColor,
                ),
              ),
            if (cfg.showLunar) ...[
              const SizedBox(width: 8),
              Expanded(
                child: _statChip(
                  '📅 Can Chi',
                  info.dayCanChi,
                  textColor,
                  subTextColor,
                ),
              ),
            ],
          ],
        ),
      ],
    );
  }

  Widget _buildSimpleLayout(
    WidgetConfig cfg,
    DayDetailInfo info,
    WeatherData? weather,
    Color textColor,
    Color subTextColor,
    Color accentColor,
  ) {
    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      mainAxisSize: MainAxisSize.min,
      children: [
        Text(
          '${info.weekdayVi}, ${_now.day}/${_now.month}${cfg.showLunar ? ' • ÂL ${info.lunar.shortLabel}' : ''}',
          style: TextStyle(fontSize: 12, fontWeight: FontWeight.w600, color: subTextColor),
        ),
        const SizedBox(height: 8),
        Row(
          children: [
            Text(
              _timeString(cfg),
              style: TextStyle(
                fontSize: 32 * cfg.clockScale,
                fontWeight: FontWeight.w800,
                color: textColor,
              ),
            ),
            const Spacer(),
            if (cfg.showWeather)
              Row(
                children: [
                  Text(weather?.emoji ?? '⛅', style: const TextStyle(fontSize: 28)),
                  const SizedBox(width: 6),
                  Column(
                    crossAxisAlignment: CrossAxisAlignment.end,
                    children: [
                      Text(
                        weather != null ? '${weather.currentTemp.round()}°' : '--°',
                        style: TextStyle(
                          fontSize: 22,
                          fontWeight: FontWeight.w800,
                          color: textColor,
                        ),
                      ),
                      Text(
                        weather?.locationName ?? 'Hà Nội',
                        style: TextStyle(fontSize: 11, color: subTextColor),
                      ),
                    ],
                  ),
                ],
              ),
          ],
        ),
        if (cfg.showWeather && weather != null && weather.daily.isNotEmpty) ...[
          const SizedBox(height: 8),
          Row(
            mainAxisAlignment: MainAxisAlignment.spaceBetween,
            children: weather.daily.take(4).map((d) {
              return Text(
                '${VietnameseLunar.weekdayShort(d.date)} ${WeatherData.emojiForWmoCode(d.weatherCode)} ${d.tempMax.round()}°',
                style: TextStyle(fontSize: 11, color: subTextColor),
              );
            }).toList(),
          ),
        ],
      ],
    );
  }

  Widget _buildCombinedLayout(
    WidgetConfig cfg,
    DayDetailInfo info,
    WeatherData? weather,
    SystemStats stats,
    Color textColor,
    Color subTextColor,
    Color accentColor,
  ) {
    final hh = _now.hour.toString().padLeft(2, '0');
    final mm = _now.minute.toString().padLeft(2, '0');
    return Row(
      children: [
        Container(
          padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 8),
          decoration: BoxDecoration(
            color: textColor.withValues(alpha: 0.08),
            borderRadius: BorderRadius.circular(14),
          ),
          child: Column(
            mainAxisSize: MainAxisSize.min,
            children: [
              Text(
                hh,
                style: TextStyle(
                  fontSize: 28 * cfg.clockScale,
                  fontWeight: FontWeight.w900,
                  height: 0.98,
                  color: textColor,
                ),
              ),
              Text(
                mm,
                style: TextStyle(
                  fontSize: 28 * cfg.clockScale,
                  fontWeight: FontWeight.w900,
                  height: 0.98,
                  color: accentColor,
                ),
              ),
              if (cfg.showBattery) ...[
                const SizedBox(height: 4),
                Text(
                  '🔋 ${stats.batteryLevel}%',
                  style: TextStyle(fontSize: 10.5, color: subTextColor),
                ),
              ],
            ],
          ),
        ),
        const SizedBox(width: 12),
        Expanded(
          child: Column(
            crossAxisAlignment: CrossAxisAlignment.start,
            mainAxisSize: MainAxisSize.min,
            children: [
              Row(
                mainAxisAlignment: MainAxisAlignment.spaceBetween,
                children: [
                  Text(
                    '${info.weekdayVi}, ${_now.day}/${_now.month}',
                    style: TextStyle(
                      fontSize: 12.5,
                      fontWeight: FontWeight.w700,
                      color: textColor,
                    ),
                  ),
                  if (cfg.showWeather)
                    Text(
                      '${weather?.emoji ?? '⛅'} ${weather != null ? '${weather.currentTemp.round()}°' : '--°'}',
                      style: TextStyle(
                        fontSize: 13,
                        fontWeight: FontWeight.w700,
                        color: textColor,
                      ),
                    ),
                ],
              ),
              if (cfg.showLunar)
                Text(
                  'Âm lịch ${info.lunar.shortLabel} • ${info.dayCanChi}',
                  style: TextStyle(fontSize: 11, color: subTextColor),
                ),
              const SizedBox(height: 8),
              if (weather != null && weather.daily.isNotEmpty)
                Row(
                  mainAxisAlignment: MainAxisAlignment.spaceBetween,
                  children: weather.daily.take(4).map((d) {
                    return Column(
                      children: [
                        Text(
                          VietnameseLunar.weekdayShort(d.date),
                          style: TextStyle(fontSize: 10, color: subTextColor),
                        ),
                        Text(
                          WeatherData.emojiForWmoCode(d.weatherCode),
                          style: const TextStyle(fontSize: 14),
                        ),
                        Text(
                          '${d.tempMax.round()}°',
                          style: TextStyle(
                            fontSize: 10.5,
                            fontWeight: FontWeight.w700,
                            color: textColor,
                          ),
                        ),
                      ],
                    );
                  }).toList(),
                ),
            ],
          ),
        ),
      ],
    );
  }

  Widget _buildHtcProLayout(
    WidgetConfig cfg,
    DayDetailInfo info,
    WeatherData? weather,
    SystemStats stats,
    Color textColor,
    Color subTextColor,
    Color accentColor,
  ) {
    final hh = _now.hour.toString().padLeft(2, '0');
    final mm = _now.minute.toString().padLeft(2, '0');
    final ss = _now.second.toString().padLeft(2, '0');
    final scale = cfg.clockScale.clamp(0.8, 1.15);
    return Column(
      mainAxisSize: MainAxisSize.min,
      children: [
        SizedBox(
          height: 82 * scale,
          child: Row(
            crossAxisAlignment: CrossAxisAlignment.stretch,
            children: [
              Expanded(child: _AnimatedFlipCard(value: hh, scale: scale, textColor: textColor)),
              Center(
                child: Padding(
                  padding: const EdgeInsets.symmetric(horizontal: 4),
                  child: Text(
                    ':',
                    style: TextStyle(
                      fontSize: 28 * scale,
                      fontWeight: FontWeight.w900,
                      color: textColor,
                    ),
                  ),
                ),
              ),
              Expanded(
                child: _AnimatedFlipCard(
                  value: cfg.showSeconds ? ss : mm,
                  scale: scale,
                  textColor: textColor,
                ),
              ),
              if (cfg.showWeather) ...[
                const SizedBox(width: 8),
                Expanded(
                  flex: 2,
                  child: Container(
                    padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 6),
                    decoration: BoxDecoration(
                      color: textColor.withValues(alpha: 0.10),
                      borderRadius: BorderRadius.circular(14),
                      border: Border.all(color: textColor.withValues(alpha: 0.15)),
                    ),
                    child: Column(
                      mainAxisAlignment: MainAxisAlignment.center,
                      crossAxisAlignment: CrossAxisAlignment.start,
                      children: [
                        Row(
                          children: [
                            Text(weather?.emoji ?? '⛅', style: const TextStyle(fontSize: 26)),
                            const SizedBox(width: 4),
                            Text(
                              weather != null ? '${weather.currentTemp.round()}°' : '--°',
                              style: TextStyle(
                                fontSize: 22,
                                fontWeight: FontWeight.w800,
                                color: textColor,
                              ),
                            ),
                          ],
                        ),
                        const SizedBox(height: 2),
                        Text(
                          '${weather?.conditionText ?? 'Có mây'} · ${weather?.locationName ?? 'Hà Nội'}',
                          style: TextStyle(
                            fontSize: 10.5,
                            color: subTextColor,
                            fontWeight: FontWeight.w600,
                          ),
                          maxLines: 1,
                          overflow: TextOverflow.ellipsis,
                        ),
                      ],
                    ),
                  ),
                ),
              ],
            ],
          ),
        ),
        const SizedBox(height: 10),
        Row(
          mainAxisAlignment: MainAxisAlignment.spaceBetween,
          children: [
            Flexible(
              child: Text(
                '${info.weekdayVi}, ${_now.day}/${_now.month}${cfg.showLunar ? ' • ÂL ${info.lunar.shortLabel} (${info.dayCanChi})' : ''}',
                style: TextStyle(
                  fontSize: 11.5,
                  fontWeight: FontWeight.w600,
                  color: textColor,
                ),
                overflow: TextOverflow.ellipsis,
              ),
            ),
            if (cfg.showBattery) ...[
              const SizedBox(width: 8),
              Container(
                padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 3),
                decoration: BoxDecoration(
                  color: textColor.withValues(alpha: 0.12),
                  borderRadius: BorderRadius.circular(8),
                ),
                child: Text(
                  '${stats.isCharging ? '⚡' : '🔋'} ${stats.batteryLevel}% · ${stats.batteryTempC.toStringAsFixed(0)}°C',
                  style: TextStyle(
                    fontSize: 10.5,
                    fontWeight: FontWeight.w700,
                    color: textColor,
                  ),
                ),
              ),
            ],
          ],
        ),
      ],
    );
  }

  Widget _buildMaterialYouLayout(
    WidgetConfig cfg,
    DayDetailInfo info,
    WeatherData? weather,
    SystemStats stats,
    Color textColor,
    Color subTextColor,
    Color accentColor,
  ) {
    final pillBg = textColor.withValues(alpha: 0.11);
    return Column(
      crossAxisAlignment: CrossAxisAlignment.stretch,
      children: [
        Row(
          children: [
            Expanded(
              child: Text(
                _timeString(cfg),
                style: TextStyle(
                  fontSize: (cfg.showSeconds ? 32 : 40) * cfg.clockScale,
                  fontWeight: FontWeight.w900,
                  letterSpacing: -1.4,
                  color: textColor,
                  height: 1.0,
                ),
              ),
            ),
            if (cfg.showWeather)
              Container(
                padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 8),
                decoration: BoxDecoration(
                  color: pillBg,
                  borderRadius: BorderRadius.circular(999),
                  border: Border.all(color: textColor.withValues(alpha: 0.14)),
                ),
                child: Row(
                  mainAxisSize: MainAxisSize.min,
                  children: [
                    Text(
                      WeatherData.emojiForWmoCode(weather?.weatherCode ?? 2),
                      style: const TextStyle(fontSize: 18),
                    ),
                    const SizedBox(width: 6),
                    Column(
                      crossAxisAlignment: CrossAxisAlignment.start,
                      mainAxisSize: MainAxisSize.min,
                      children: [
                        Text(
                          weather != null ? '${weather.currentTemp.round()}°' : '25°',
                          style: TextStyle(
                            fontSize: 15,
                            fontWeight: FontWeight.w800,
                            color: textColor,
                            height: 1.0,
                          ),
                        ),
                        Text(
                          weather?.locationName ?? 'Hà Nội',
                          style: TextStyle(fontSize: 10, color: subTextColor),
                        ),
                      ],
                    ),
                  ],
                ),
              ),
          ],
        ),
        const SizedBox(height: 10),
        Container(
          padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 7),
          decoration: BoxDecoration(
            color: accentColor.withValues(alpha: 0.18),
            borderRadius: BorderRadius.circular(999),
          ),
          child: Row(
            children: [
              Expanded(
                child: Text(
                  '${info.weekdayVi}, ${_now.day}/${_now.month}'
                  '${cfg.showLunar ? ' • ÂL ${info.lunar.shortLabel} (${info.dayCanChi})' : ''}',
                  style: TextStyle(
                    fontSize: 11.5,
                    fontWeight: FontWeight.w700,
                    color: textColor,
                  ),
                  overflow: TextOverflow.ellipsis,
                ),
              ),
              if (cfg.showLunar)
                Text(
                  info.dayQuality,
                  style: TextStyle(
                    fontSize: 10.5,
                    fontWeight: FontWeight.w700,
                    color: accentColor,
                  ),
                ),
            ],
          ),
        ),
        if (cfg.showBattery || cfg.showTemp || cfg.showRam || cfg.showStorage) ...[
          const SizedBox(height: 10),
          Row(
            children: [
              if (cfg.showBattery)
                Expanded(
                  child: _pillMetric(
                    'PIN',
                    '${stats.batteryLevel}%',
                    const Color(0xFF22C55E),
                    pillBg,
                    textColor,
                    subTextColor,
                  ),
                ),
              if (cfg.showBattery && cfg.showTemp) const SizedBox(width: 6),
              if (cfg.showTemp)
                Expanded(
                  child: _pillMetric(
                    'NHIỆT',
                    '${stats.batteryTempC.toStringAsFixed(1)}°',
                    const Color(0xFFF59E0B),
                    pillBg,
                    textColor,
                    subTextColor,
                  ),
                ),
              if ((cfg.showBattery || cfg.showTemp) && cfg.showRam)
                const SizedBox(width: 6),
              if (cfg.showRam)
                Expanded(
                  child: _pillMetric(
                    'RAM',
                    '${stats.ramTotalGb > 0 ? ((stats.ramUsedGb / stats.ramTotalGb) * 100).round() : 50}%',
                    const Color(0xFFA855F7),
                    pillBg,
                    textColor,
                    subTextColor,
                  ),
                ),
            ],
          ),
        ],
      ],
    );
  }

  Widget _buildBentoGridLayout(
    WidgetConfig cfg,
    DayDetailInfo info,
    WeatherData? weather,
    SystemStats stats,
    Color textColor,
    Color subTextColor,
    Color accentColor,
  ) {
    final cardBg = textColor.withValues(alpha: 0.10);
    final ramPct = stats.ramTotalGb > 0
        ? ((stats.ramUsedGb / stats.ramTotalGb) * 100).round()
        : 50;
    return Column(
      children: [
        Row(
          children: [
            Expanded(
              flex: 11,
              child: Container(
                padding: const EdgeInsets.all(12),
                decoration: BoxDecoration(
                  color: cardBg,
                  borderRadius: BorderRadius.circular(18),
                  border: Border.all(color: textColor.withValues(alpha: 0.12)),
                ),
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    Container(
                      padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 3),
                      decoration: BoxDecoration(
                        color: accentColor.withValues(alpha: 0.25),
                        borderRadius: BorderRadius.circular(999),
                      ),
                      child: Text(
                        '${info.weekdayVi.toUpperCase()} · ${_now.day}/${_now.month}',
                        style: TextStyle(
                          fontSize: 9.5,
                          fontWeight: FontWeight.w800,
                          color: textColor,
                        ),
                      ),
                    ),
                    const SizedBox(height: 6),
                    Text(
                      _timeString(cfg),
                      style: TextStyle(
                        fontSize: (cfg.showSeconds ? 25 : 33) * cfg.clockScale,
                        fontWeight: FontWeight.w900,
                        letterSpacing: -1.1,
                        color: textColor,
                        height: 1.0,
                      ),
                    ),
                    if (cfg.showLunar) ...[
                      const SizedBox(height: 5),
                      Text(
                        'ÂL ${info.lunar.shortLabel} · ${info.dayCanChi}',
                        style: TextStyle(fontSize: 10.5, color: subTextColor),
                        maxLines: 1,
                        overflow: TextOverflow.ellipsis,
                      ),
                    ],
                  ],
                ),
              ),
            ),
            if (cfg.showWeather) ...[
              const SizedBox(width: 8),
              Expanded(
                flex: 10,
                child: Container(
                  padding: const EdgeInsets.all(12),
                  decoration: BoxDecoration(
                    color: cardBg,
                    borderRadius: BorderRadius.circular(18),
                    border: Border.all(color: textColor.withValues(alpha: 0.12)),
                  ),
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.end,
                    children: [
                      Row(
                        mainAxisAlignment: MainAxisAlignment.end,
                        children: [
                          Text(
                            WeatherData.emojiForWmoCode(weather?.weatherCode ?? 2),
                            style: const TextStyle(fontSize: 28),
                          ),
                          const SizedBox(width: 6),
                          Text(
                            weather != null ? '${weather.currentTemp.round()}°' : '25°',
                            style: TextStyle(
                              fontSize: 26,
                              fontWeight: FontWeight.w900,
                              color: textColor,
                              height: 1.0,
                            ),
                          ),
                        ],
                      ),
                      const SizedBox(height: 6),
                      Text(
                        weather?.conditionText ?? 'Có mây',
                        style: TextStyle(
                          fontSize: 11,
                          fontWeight: FontWeight.w700,
                          color: textColor,
                        ),
                        maxLines: 1,
                        overflow: TextOverflow.ellipsis,
                      ),
                      Text(
                        '📍 ${weather?.locationName ?? 'Hà Nội'}',
                        style: TextStyle(fontSize: 10, color: subTextColor),
                        maxLines: 1,
                        overflow: TextOverflow.ellipsis,
                      ),
                    ],
                  ),
                ),
              ),
            ],
          ],
        ),
        const SizedBox(height: 8),
        Row(
          children: [
            Expanded(
              child: Container(
                padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 8),
                decoration: BoxDecoration(
                  color: cardBg,
                  borderRadius: BorderRadius.circular(14),
                ),
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    if (cfg.showBattery || cfg.showTemp)
                      Text(
                        '${stats.isCharging ? '⚡' : '🔋'} ${stats.batteryLevel}% · ${stats.batteryTempC.toStringAsFixed(0)}°C',
                        style: TextStyle(
                          fontSize: 11,
                          fontWeight: FontWeight.w700,
                          color: textColor,
                        ),
                      ),
                    Text(
                      'RAM $ramPct% · Trống ${stats.storageFreeGb.round()}G',
                      style: TextStyle(fontSize: 10, color: subTextColor),
                    ),
                  ],
                ),
              ),
            ),
            const SizedBox(width: 8),
            Expanded(
              child: Container(
                padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 8),
                decoration: BoxDecoration(
                  color: cardBg,
                  borderRadius: BorderRadius.circular(14),
                ),
                child: Row(
                  mainAxisAlignment: MainAxisAlignment.spaceAround,
                  children: (weather?.daily.take(3).toList() ?? const [])
                      .map(
                        (d) => Column(
                          mainAxisSize: MainAxisSize.min,
                          children: [
                            Text(
                              VietnameseLunar.weekdayShort(d.date),
                              style: TextStyle(fontSize: 9.5, color: subTextColor),
                            ),
                            Text(
                              WeatherData.emojiForWmoCode(d.weatherCode),
                              style: const TextStyle(fontSize: 13),
                            ),
                            Text(
                              '${d.tempMax.round()}°',
                              style: TextStyle(
                                fontSize: 10.5,
                                fontWeight: FontWeight.w800,
                                color: textColor,
                              ),
                            ),
                          ],
                        ),
                      )
                      .toList(),
                ),
              ),
            ),
          ],
        ),
      ],
    );
  }

  Widget _buildMinimalZenLayout(
    WidgetConfig cfg,
    DayDetailInfo info,
    WeatherData? weather,
    SystemStats stats,
    Color textColor,
    Color subTextColor,
    Color accentColor,
  ) {
    final ramPct = stats.ramTotalGb > 0
        ? ((stats.ramUsedGb / stats.ramTotalGb) * 100).round()
        : 50;
    final parts = <String>[
      if (cfg.showBattery) '${stats.isCharging ? '⚡' : '🔋'} ${stats.batteryLevel}%',
      if (cfg.showTemp) '${stats.batteryTempC.toStringAsFixed(1)}°C',
      if (cfg.showRam) 'RAM $ramPct%',
      if (cfg.showStorage) '${stats.storageFreeGb.round()} GB',
    ];
    return Column(
      crossAxisAlignment: CrossAxisAlignment.center,
      children: [
        Row(
          mainAxisAlignment: MainAxisAlignment.spaceBetween,
          children: [
            Text(
              '${info.weekdayVi}, ${_now.day} tháng ${_now.month}',
              style: TextStyle(
                fontSize: 11.5,
                fontWeight: FontWeight.w700,
                color: subTextColor,
              ),
            ),
            if (cfg.showWeather)
              Text(
                '${WeatherData.emojiForWmoCode(weather?.weatherCode ?? 2)} '
                '${weather != null ? '${weather.currentTemp.round()}°' : '25°'} · '
                '${weather?.locationName ?? 'Hà Nội'}',
                style: TextStyle(
                  fontSize: 11.5,
                  fontWeight: FontWeight.w700,
                  color: textColor,
                ),
              ),
          ],
        ),
        const SizedBox(height: 8),
        Text(
          _timeString(cfg),
          style: TextStyle(
            fontSize: (cfg.showSeconds ? 36 : 46) * cfg.clockScale,
            fontWeight: FontWeight.w900,
            letterSpacing: -1.6,
            color: textColor,
            height: 1.0,
          ),
        ),
        if (cfg.showLunar) ...[
          const SizedBox(height: 8),
          Container(
            padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 4),
            decoration: BoxDecoration(
              color: textColor.withValues(alpha: 0.12),
              borderRadius: BorderRadius.circular(999),
            ),
            child: Text(
              'Âm lịch ${info.lunar.shortLabel} · ${info.dayCanChi} · ${info.dayQuality}',
              style: TextStyle(
                fontSize: 11,
                fontWeight: FontWeight.w700,
                color: accentColor,
              ),
              maxLines: 1,
              overflow: TextOverflow.ellipsis,
            ),
          ),
        ],
        if (parts.isNotEmpty) ...[
          const SizedBox(height: 10),
          Text(
            parts.join('  ·  '),
            style: TextStyle(
              fontSize: 11,
              fontWeight: FontWeight.w600,
              color: subTextColor,
            ),
            maxLines: 1,
            overflow: TextOverflow.ellipsis,
          ),
        ],
      ],
    );
  }

  Widget _pillMetric(
    String label,
    String value,
    Color dotColor,
    Color bg,
    Color textColor,
    Color subTextColor,
  ) {
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 7),
      decoration: BoxDecoration(
        color: bg,
        borderRadius: BorderRadius.circular(14),
      ),
      child: Row(
        mainAxisAlignment: MainAxisAlignment.center,
        children: [
          Container(
            width: 7,
            height: 7,
            decoration: BoxDecoration(color: dotColor, shape: BoxShape.circle),
          ),
          const SizedBox(width: 5),
          Flexible(
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              mainAxisSize: MainAxisSize.min,
              children: [
                Text(
                  label,
                  style: TextStyle(
                    fontSize: 8.5,
                    fontWeight: FontWeight.w700,
                    color: subTextColor,
                  ),
                ),
                Text(
                  value,
                  style: TextStyle(
                    fontSize: 12,
                    fontWeight: FontWeight.w800,
                    color: textColor,
                    height: 1.1,
                  ),
                  overflow: TextOverflow.ellipsis,
                ),
              ],
            ),
          ),
        ],
      ),
    );
  }

  Widget _statChip(String label, String value, Color textColor, Color subTextColor) {
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 9, vertical: 5),
      decoration: BoxDecoration(
        color: textColor.withValues(alpha: 0.08),
        borderRadius: BorderRadius.circular(10),
      ),
      child: Row(
        mainAxisSize: MainAxisSize.min,
        children: [
          Text(label, style: TextStyle(fontSize: 10, color: subTextColor)),
          const SizedBox(width: 5),
          Text(
            value,
            style: TextStyle(
              fontSize: 11.5,
              fontWeight: FontWeight.w700,
              color: textColor,
            ),
          ),
        ],
      ),
    );
  }

  Widget _buildWeekStrip(
    WidgetConfig cfg,
    WeatherData? weather,
    Color textColor,
    Color subTextColor,
    Color accentColor,
  ) {
    if (cfg.weekRowMode == WeekRowMode.forecast &&
        weather != null &&
        weather.daily.isNotEmpty) {
      return Row(
        mainAxisAlignment: MainAxisAlignment.spaceBetween,
        children: weather.daily.take(7).map((d) {
          final isToday = d.date.day == _now.day && d.date.month == _now.month;
          return Container(
            padding: const EdgeInsets.symmetric(horizontal: 5, vertical: 4),
            decoration: isToday
                ? BoxDecoration(
                    color: accentColor.withValues(alpha: 0.25),
                    borderRadius: BorderRadius.circular(8),
                  )
                : null,
            child: Column(
              children: [
                Text(
                  VietnameseLunar.weekdayShort(d.date),
                  style: TextStyle(fontSize: 9.5, color: subTextColor),
                ),
                Text(
                  WeatherData.emojiForWmoCode(d.weatherCode),
                  style: const TextStyle(fontSize: 13),
                ),
                Text(
                  '${d.tempMax.round()}°',
                  style: TextStyle(
                    fontSize: 10,
                    fontWeight: FontWeight.w700,
                    color: textColor,
                  ),
                ),
              ],
            ),
          );
        }).toList(),
      );
    }

    final monday = _now.subtract(Duration(days: _now.weekday - 1));
    return Row(
      mainAxisAlignment: MainAxisAlignment.spaceBetween,
      children: List.generate(7, (idx) {
        final d = monday.add(Duration(days: idx));
        final lunar = VietnameseLunar.solarToLunar(d);
        final isToday = d.day == _now.day && d.month == _now.month && d.year == _now.year;
        return Container(
          padding: const EdgeInsets.symmetric(horizontal: 6, vertical: 4),
          decoration: isToday
              ? BoxDecoration(
                  color: accentColor,
                  borderRadius: BorderRadius.circular(10),
                )
              : null,
          child: Column(
            children: [
              Text(
                VietnameseLunar.weekdayShort(d),
                style: TextStyle(
                  fontSize: 9.5,
                  color: isToday ? Colors.white : subTextColor,
                  fontWeight: FontWeight.w600,
                ),
              ),
              Text(
                '${d.day}',
                style: TextStyle(
                  fontSize: 12,
                  fontWeight: FontWeight.w800,
                  color: isToday ? Colors.white : textColor,
                ),
              ),
              if (cfg.showLunar)
                Text(
                  lunar.day == 1 ? '${lunar.day}/${lunar.month}' : '${lunar.day}',
                  style: TextStyle(
                    fontSize: 9,
                    color: isToday ? Colors.white70 : subTextColor,
                  ),
                ),
            ],
          ),
        );
      }),
    );
  }
}

class _AnimatedFlipCard extends StatefulWidget {
  final String value;
  final double scale;
  final Color textColor;

  const _AnimatedFlipCard({
    required this.value,
    required this.scale,
    required this.textColor,
  });

  @override
  State<_AnimatedFlipCard> createState() => _AnimatedFlipCardState();
}

class _AnimatedFlipCardState extends State<_AnimatedFlipCard>
    with SingleTickerProviderStateMixin {
  late AnimationController _ctrl;
  late String _prevValue;

  @override
  void initState() {
    super.initState();
    _prevValue = widget.value;
    _ctrl = AnimationController(
      vsync: this,
      duration: const Duration(milliseconds: 520),
    )..forward();
  }

  @override
  void didUpdateWidget(covariant _AnimatedFlipCard oldWidget) {
    super.didUpdateWidget(oldWidget);
    if (oldWidget.value != widget.value) {
      _prevValue = oldWidget.value;
      _ctrl.forward(from: 0);
    }
  }

  @override
  void dispose() {
    _ctrl.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final textColor = widget.textColor;
    final fontSize = 36 * widget.scale;

    return AnimatedBuilder(
      animation: _ctrl,
      builder: (context, _) {
        final t = Curves.easeInOut.transform(_ctrl.value);
        final angle = t < 0.5 ? t * math.pi : (1 - t) * math.pi;
        final showNewTop = t >= 0.5;

        return Container(
          decoration: BoxDecoration(
            gradient: LinearGradient(
              begin: Alignment.topCenter,
              end: Alignment.bottomCenter,
              colors: [
                textColor.withValues(alpha: 0.20),
                textColor.withValues(alpha: 0.08),
              ],
            ),
            borderRadius: BorderRadius.circular(14),
            border: Border.all(color: textColor.withValues(alpha: 0.22)),
          ),
          child: Stack(
            alignment: Alignment.center,
            children: [
              Transform(
                alignment: Alignment.center,
                transform: Matrix4.identity()
                  ..setEntry(3, 2, 0.002)
                  ..rotateX(showNewTop ? -angle * 0.45 : angle * 0.45),
                child: Text(
                  showNewTop ? widget.value : _prevValue,
                  style: TextStyle(
                    fontSize: fontSize,
                    fontWeight: FontWeight.w900,
                    color: textColor,
                    height: 1.0,
                  ),
                ),
              ),
              Container(
                height: 2,
                margin: const EdgeInsets.symmetric(horizontal: 4),
                color: Colors.black.withValues(alpha: 0.28),
              ),
              Positioned(
                left: 0,
                child: Container(
                  width: 4,
                  height: 10,
                  color: textColor.withValues(alpha: 0.35),
                ),
              ),
              Positioned(
                right: 0,
                child: Container(
                  width: 4,
                  height: 10,
                  color: textColor.withValues(alpha: 0.35),
                ),
              ),
            ],
          ),
        );
      },
    );
  }
}
