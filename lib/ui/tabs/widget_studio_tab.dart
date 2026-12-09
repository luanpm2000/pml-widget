import 'package:flutter/material.dart';
import '../../models/weather_data.dart';
import '../../models/widget_config.dart';
import '../widgets/full_color_picker_dialog.dart';
import '../widgets/widget_live_preview.dart';

class WidgetStudioTab extends StatefulWidget {
  final WidgetConfig config;
  final WeatherData? weather;
  final SystemStats stats;
  final List<int> systemWallpaperColors;
  final bool hasPinnedWidget;
  final bool isVisible;
  final ValueChanged<WidgetConfig> onConfigChanged;
  final VoidCallback onPinWidget;
  final VoidCallback onRefreshAll;

  const WidgetStudioTab({
    super.key,
    required this.config,
    required this.weather,
    required this.stats,
    this.systemWallpaperColors = const [],
    this.hasPinnedWidget = false,
    this.isVisible = true,
    required this.onConfigChanged,
    required this.onPinWidget,
    required this.onRefreshAll,
  });

  @override
  State<WidgetStudioTab> createState() => _WidgetStudioTabState();
}

class _WidgetStudioTabState extends State<WidgetStudioTab> {
  int _wallpaperIndex = 0;

  static const List<int?> _bgPresets = [
    null,
    0xFF0F172A,
    0xFF1E1B4B,
    0xFF064E3B,
    0xFF0EA5E9,
    0xFF7C2D12,
    0xFFFFFFFF,
  ];

  static const List<int?> _textPresets = [
    null,
    0xFFFFFFFF,
    0xFF0F172A,
    0xFF38BDF8,
    0xFFFDE047,
    0xFFF472B6,
    0xFF34D399,
  ];

  Future<void> _openFullColorPicker({
    required String title,
    required int? currentValue,
    required Color fallback,
    required ValueChanged<int> onPicked,
  }) async {
    final picked = await FullColorPickerDialog.show(
      context,
      title: title,
      initialColor: currentValue != null ? Color(currentValue) : fallback,
    );
    if (picked != null) {
      onPicked(picked.toARGB32());
    }
  }

  @override
  Widget build(BuildContext context) {
    final cfg = widget.config;
    final cs = Theme.of(context).colorScheme;

    return ListView(
      padding: const EdgeInsets.fromLTRB(16, 8, 16, 28),
      children: [
        Row(
          children: [
            Expanded(
              child: Text(
                'Xem trước',
                style: Theme.of(context).textTheme.titleMedium?.copyWith(
                      fontWeight: FontWeight.w800,
                    ),
              ),
            ),
            TextButton.icon(
              onPressed: () => setState(() => _wallpaperIndex = (_wallpaperIndex + 1) % 5),
              icon: _wallpaperIndex == 0 && widget.systemWallpaperColors.isNotEmpty
                  ? Row(
                      mainAxisSize: MainAxisSize.min,
                      children: widget.systemWallpaperColors.take(3).map((argb) {
                        return Container(
                          width: 10,
                          height: 10,
                          margin: const EdgeInsets.only(right: 2),
                          decoration: BoxDecoration(
                            color: Color(argb),
                            shape: BoxShape.circle,
                            border: Border.all(color: Colors.white, width: 1),
                          ),
                        );
                      }).toList(),
                    )
                  : const Icon(Icons.wallpaper, size: 18),
              label: Text(
                _wallpaperIndex == 0
                    ? (widget.systemWallpaperColors.isNotEmpty ? 'Nền máy' : 'Đổi nền')
                    : 'Nền $_wallpaperIndex',
              ),
            ),
            IconButton(
              onPressed: widget.onRefreshAll,
              tooltip: 'Làm mới',
              icon: const Icon(Icons.refresh),
            ),
          ],
        ),
        const SizedBox(height: 6),
        WidgetLivePreview(
          config: cfg,
          weather: widget.weather,
          stats: widget.stats,
          wallpaperIndex: _wallpaperIndex,
          systemWallpaperColors: widget.systemWallpaperColors,
          isVisible: widget.isVisible,
        ),
        const SizedBox(height: 14),
        DecoratedBox(
          decoration: BoxDecoration(
            gradient: const LinearGradient(
              colors: [Color(0xFF0EA5E9), Color(0xFF6366F1)],
            ),
            borderRadius: BorderRadius.circular(16),
            boxShadow: [
              BoxShadow(
                color: const Color(0xFF0EA5E9).withValues(alpha: 0.32),
                blurRadius: 14,
                offset: const Offset(0, 6),
              ),
            ],
          ),
          child: ElevatedButton.icon(
            onPressed: widget.onPinWidget,
            style: ElevatedButton.styleFrom(
              backgroundColor: Colors.transparent,
              shadowColor: Colors.transparent,
              foregroundColor: Colors.white,
              padding: const EdgeInsets.symmetric(vertical: 14),
              shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(16)),
            ),
            icon: Icon(widget.hasPinnedWidget ? Icons.sync : Icons.add_to_home_screen),
            label: Text(
              widget.hasPinnedWidget ? 'Thay thế Widget hiện có' : 'Thêm Widget',
              style: const TextStyle(fontWeight: FontWeight.w800, fontSize: 15.5),
            ),
          ),
        ),
        const SizedBox(height: 20),
        Text(
          'Kiểu Widget',
          style: Theme.of(context).textTheme.titleMedium?.copyWith(fontWeight: FontWeight.w800),
        ),
        const SizedBox(height: 8),
        SizedBox(
          height: 88,
          child: ListView.separated(
            scrollDirection: Axis.horizontal,
            itemCount: WidgetLayoutStyle.values.length,
            separatorBuilder: (_, _) => const SizedBox(width: 10),
            itemBuilder: (context, idx) {
              final style = WidgetLayoutStyle.values[idx];
              final selected = cfg.layoutStyle == style;
              return InkWell(
                borderRadius: BorderRadius.circular(16),
                onTap: () => widget.onConfigChanged(cfg.copyWith(layoutStyle: style)),
                child: Container(
                  width: 162,
                  padding: const EdgeInsets.all(11),
                  decoration: BoxDecoration(
                    color: selected
                        ? cs.primaryContainer
                        : cs.surface.withValues(alpha: 0.85),
                    borderRadius: BorderRadius.circular(16),
                    border: Border.all(
                      color: selected ? cs.primary : cs.outlineVariant.withValues(alpha: 0.6),
                      width: selected ? 2 : 1,
                    ),
                  ),
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Text(
                        WidgetConfig.layoutTitle(style),
                        style: TextStyle(
                          fontWeight: FontWeight.w800,
                          fontSize: 13.5,
                          color: selected ? cs.onPrimaryContainer : cs.onSurface,
                        ),
                      ),
                      const SizedBox(height: 4),
                      Expanded(
                        child: Text(
                          WidgetConfig.layoutSubtitle(style),
                          style: TextStyle(
                            fontSize: 11,
                            color: cs.onSurfaceVariant,
                          ),
                          maxLines: 2,
                          overflow: TextOverflow.ellipsis,
                        ),
                      ),
                    ],
                  ),
                ),
              );
            },
          ),
        ),
        const SizedBox(height: 18),
        Text(
          'Diện mạo',
          style: Theme.of(context).textTheme.titleMedium?.copyWith(fontWeight: FontWeight.w800),
        ),
        const SizedBox(height: 8),
        SegmentedButton<WidgetAppearance>(
          segments: WidgetAppearance.values
              .map(
                (a) => ButtonSegment<WidgetAppearance>(
                  value: a,
                  label: Text(WidgetConfig.appearanceTitle(a)),
                ),
              )
              .toList(),
          selected: {cfg.appearance},
          onSelectionChanged: (set) {
            widget.onConfigChanged(cfg.copyWith(appearance: set.first));
          },
        ),
        const SizedBox(height: 12),
        if (cfg.appearance == WidgetAppearance.liquidGlass) ...[
          _sliderTile(
            label: 'Độ mờ kính',
            valueLabel: '${cfg.glassOpacity}%',
            value: cfg.glassOpacity.toDouble(),
            min: 0,
            max: 100,
            onChanged: (v) => widget.onConfigChanged(cfg.copyWith(glassOpacity: v.round())),
          ),
        ],
        _sliderTile(
          label: 'Bo góc',
          valueLabel: '${cfg.cornerRadius} dp',
          value: cfg.cornerRadius.toDouble(),
          min: 8,
          max: 36,
          onChanged: (v) => widget.onConfigChanged(cfg.copyWith(cornerRadius: v.round())),
        ),
        _sliderTile(
          label: 'Cỡ đồng hồ',
          valueLabel: '${(cfg.clockScale * 100).round()}%',
          value: cfg.clockScale,
          min: 0.8,
          max: 1.3,
          onChanged: (v) => widget.onConfigChanged(
            cfg.copyWith(clockScale: double.parse(v.toStringAsFixed(2))),
          ),
        ),
        const SizedBox(height: 10),
        _colorPickerRow(
          title: 'Màu nền',
          presets: _bgPresets,
          selectedValue: cfg.customBgColor,
          onSelected: (val) => widget.onConfigChanged(
            val == null
                ? cfg.copyWith(clearCustomBgColor: true)
                : cfg.copyWith(customBgColor: val),
          ),
          onOpenPalette: () => _openFullColorPicker(
            title: 'Chọn màu nền',
            currentValue: cfg.customBgColor,
            fallback: const Color(0xFF0EA5E9),
            onPicked: (val) => widget.onConfigChanged(cfg.copyWith(customBgColor: val)),
          ),
        ),
        const SizedBox(height: 12),
        _colorPickerRow(
          title: 'Màu chữ',
          presets: _textPresets,
          selectedValue: cfg.customTextColor,
          onSelected: (val) => widget.onConfigChanged(
            val == null
                ? cfg.copyWith(clearCustomTextColor: true)
                : cfg.copyWith(customTextColor: val),
          ),
          onOpenPalette: () => _openFullColorPicker(
            title: 'Chọn màu chữ',
            currentValue: cfg.customTextColor,
            fallback: Colors.white,
            onPicked: (val) => widget.onConfigChanged(cfg.copyWith(customTextColor: val)),
          ),
        ),
        const SizedBox(height: 16),
        Card(
          elevation: 0,
          color: cs.surface.withValues(alpha: 0.86),
          shape: RoundedRectangleBorder(
            borderRadius: BorderRadius.circular(18),
            side: BorderSide(color: cs.outlineVariant.withValues(alpha: 0.45)),
          ),
          child: Column(
            children: [
              Padding(
                padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 10),
                child: Row(
                  children: [
                    const Text(
                      'Dải 7 ngày',
                      style: TextStyle(fontSize: 15, fontWeight: FontWeight.w600),
                    ),
                    const Spacer(),
                    SegmentedButton<WeekRowMode>(
                      segments: const [
                        ButtonSegment(value: WeekRowMode.calendar, label: Text('Lịch')),
                        ButtonSegment(value: WeekRowMode.forecast, label: Text('Thời tiết')),
                      ],
                      selected: {cfg.weekRowMode},
                      onSelectionChanged: (s) =>
                          widget.onConfigChanged(cfg.copyWith(weekRowMode: s.first)),
                    ),
                  ],
                ),
              ),
              const Divider(height: 1),
              SwitchListTile(
                title: const Text('Hiện giây'),
                value: cfg.showSeconds,
                onChanged: (v) => widget.onConfigChanged(cfg.copyWith(showSeconds: v)),
              ),
              SwitchListTile(
                title: const Text('Lịch Âm'),
                value: cfg.showLunar,
                onChanged: (v) => widget.onConfigChanged(cfg.copyWith(showLunar: v)),
              ),
              SwitchListTile(
                title: const Text('Thời tiết'),
                value: cfg.showWeather,
                onChanged: (v) => widget.onConfigChanged(cfg.copyWith(showWeather: v)),
              ),
              SwitchListTile(
                title: const Text('Pin & sạc'),
                value: cfg.showBattery,
                onChanged: (v) => widget.onConfigChanged(cfg.copyWith(showBattery: v)),
              ),
              SwitchListTile(
                title: const Text('Nhiệt độ máy'),
                value: cfg.showTemp,
                onChanged: (v) => widget.onConfigChanged(cfg.copyWith(showTemp: v)),
              ),
              SwitchListTile(
                title: const Text('RAM & Bộ nhớ'),
                value: cfg.showRam || cfg.showStorage,
                onChanged: (v) => widget.onConfigChanged(
                  cfg.copyWith(showRam: v, showStorage: v),
                ),
              ),
              const Divider(height: 1),
              SwitchListTile(
                title: const Text('Chạm để mở app'),
                subtitle: const Text('Tắt tạm khi cần kéo cỡ'),
                value: cfg.tapToOpen,
                onChanged: (v) => widget.onConfigChanged(cfg.copyWith(tapToOpen: v)),
              ),
            ],
          ),
        ),
      ],
    );
  }

  Widget _sliderTile({
    required String label,
    required String valueLabel,
    required double value,
    required double min,
    required double max,
    required ValueChanged<double> onChanged,
  }) {
    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Row(
          mainAxisAlignment: MainAxisAlignment.spaceBetween,
          children: [
            Text(label, style: const TextStyle(fontWeight: FontWeight.w600)),
            Text(valueLabel, style: const TextStyle(fontWeight: FontWeight.w700)),
          ],
        ),
        Slider(value: value.clamp(min, max), min: min, max: max, onChanged: onChanged),
      ],
    );
  }

  Widget _colorPickerRow({
    required String title,
    required List<int?> presets,
    required int? selectedValue,
    required ValueChanged<int?> onSelected,
    required VoidCallback onOpenPalette,
  }) {
    final isCustomSelected = selectedValue != null && !presets.contains(selectedValue);

    return Row(
      children: [
        SizedBox(
          width: 72,
          child: Text(title, style: const TextStyle(fontWeight: FontWeight.w700)),
        ),
        Expanded(
          child: SingleChildScrollView(
            scrollDirection: Axis.horizontal,
            child: Row(
              children: presets.map((c) {
                final isSelected = selectedValue == c;
                return Padding(
                  padding: const EdgeInsets.only(right: 7),
                  child: InkWell(
                    borderRadius: BorderRadius.circular(20),
                    onTap: () => onSelected(c),
                    child: Container(
                      width: 30,
                      height: 30,
                      decoration: BoxDecoration(
                        shape: BoxShape.circle,
                        color: c == null ? Colors.transparent : Color(c),
                        border: Border.all(
                          color: isSelected
                              ? Theme.of(context).colorScheme.primary
                              : Colors.grey.withValues(alpha: 0.45),
                          width: isSelected ? 2.6 : 1.1,
                        ),
                      ),
                      child: c == null
                          ? const Center(child: Icon(Icons.auto_fix_high, size: 15))
                          : null,
                    ),
                  ),
                );
              }).toList(),
            ),
          ),
        ),
        const SizedBox(width: 8),
        InkWell(
          borderRadius: BorderRadius.circular(20),
          onTap: onOpenPalette,
          child: Tooltip(
            message: 'Chọn từ bảng màu',
            child: Container(
              width: 32,
              height: 32,
              decoration: BoxDecoration(
                shape: BoxShape.circle,
                gradient: const SweepGradient(
                  colors: [
                    Color(0xFFFF3B30),
                    Color(0xFFFF9500),
                    Color(0xFFFFCC00),
                    Color(0xFF34C759),
                    Color(0xFF00C7BE),
                    Color(0xFF007AFF),
                    Color(0xFFAF52DE),
                    Color(0xFFFF3B30),
                  ],
                ),
                border: Border.all(
                  color: isCustomSelected
                      ? Theme.of(context).colorScheme.primary
                      : Colors.white,
                  width: isCustomSelected ? 2.6 : 1.5,
                ),
                boxShadow: [
                  BoxShadow(
                    color: Colors.black.withValues(alpha: 0.14),
                    blurRadius: 4,
                    offset: const Offset(0, 1),
                  ),
                ],
              ),
              child: isCustomSelected
                  ? Center(
                      child: Container(
                        width: 14,
                        height: 14,
                        decoration: BoxDecoration(
                          shape: BoxShape.circle,
                          color: Color(selectedValue),
                          border: Border.all(color: Colors.white, width: 1.8),
                        ),
                      ),
                    )
                  : const Center(
                      child: Icon(
                        Icons.add,
                        size: 16,
                        color: Colors.white,
                        shadows: [Shadow(color: Colors.black45, blurRadius: 2)],
                      ),
                    ),
            ),
          ),
        ),
      ],
    );
  }
}
