import 'package:flutter/material.dart';
import '../../models/weather_data.dart';
import '../../models/widget_config.dart';
import '../widgets/widget_live_preview.dart';

class WidgetStudioTab extends StatefulWidget {
  final WidgetConfig config;
  final WeatherData? weather;
  final SystemStats stats;
  final ValueChanged<WidgetConfig> onConfigChanged;
  final VoidCallback onPinWidget;
  final VoidCallback onRefreshAll;

  const WidgetStudioTab({
    super.key,
    required this.config,
    required this.weather,
    required this.stats,
    required this.onConfigChanged,
    required this.onPinWidget,
    required this.onRefreshAll,
  });

  @override
  State<WidgetStudioTab> createState() => _WidgetStudioTabState();
}

class _WidgetStudioTabState extends State<WidgetStudioTab> {
  int _wallpaperIndex = 0;
  late TextEditingController _brandController;

  static const List<int?> _bgPresets = [
    null, // Mặc định theo diện mạo
    0xFF0F172A,
    0xFF1E1B4B,
    0xFF064E3B,
    0xFF7C2D12,
    0xFFFFFFFF,
  ];

  static const List<int?> _textPresets = [
    null, // Tự động
    0xFFFFFFFF,
    0xFF0F172A,
    0xFF38BDF8,
    0xFFFDE047,
    0xFFF472B6,
  ];

  @override
  void initState() {
    super.initState();
    _brandController = TextEditingController(text: widget.config.brandText);
  }

  @override
  void didUpdateWidget(covariant WidgetStudioTab oldWidget) {
    super.didUpdateWidget(oldWidget);
    if (oldWidget.config.brandText != widget.config.brandText &&
        _brandController.text != widget.config.brandText) {
      _brandController.text = widget.config.brandText;
    }
  }

  @override
  void dispose() {
    _brandController.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final cfg = widget.config;
    final cs = Theme.of(context).colorScheme;

    return ListView(
      padding: const EdgeInsets.fromLTRB(16, 12, 16, 28),
      children: [
        Row(
          children: [
            Expanded(
              child: Text(
                'Xem trước Widget trực tiếp',
                style: Theme.of(context).textTheme.titleMedium?.copyWith(
                      fontWeight: FontWeight.w700,
                    ),
              ),
            ),
            TextButton.icon(
              onPressed: () => setState(() => _wallpaperIndex = (_wallpaperIndex + 1) % 4),
              icon: const Icon(Icons.wallpaper, size: 18),
              label: const Text('Đổi nền thử'),
            ),
            IconButton(
              onPressed: widget.onRefreshAll,
              tooltip: 'Làm mới dữ liệu',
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
        ),
        const SizedBox(height: 14),
        FilledButton.icon(
          onPressed: widget.onPinWidget,
          style: FilledButton.styleFrom(
            padding: const EdgeInsets.symmetric(vertical: 14),
            shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(14)),
          ),
          icon: const Icon(Icons.add_to_home_screen),
          label: const Text(
            'Thêm Widget ra màn hình chính',
            style: TextStyle(fontWeight: FontWeight.w700, fontSize: 15),
          ),
        ),
        const SizedBox(height: 20),
        Text(
          '5 kiểu bố cục Widget',
          style: Theme.of(context).textTheme.titleMedium?.copyWith(fontWeight: FontWeight.w700),
        ),
        const SizedBox(height: 8),
        SizedBox(
          height: 106,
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
                  width: 185,
                  padding: const EdgeInsets.all(12),
                  decoration: BoxDecoration(
                    color: selected ? cs.primaryContainer : cs.surfaceContainerHighest,
                    borderRadius: BorderRadius.circular(16),
                    border: Border.all(
                      color: selected ? cs.primary : cs.outlineVariant,
                      width: selected ? 1.8 : 1,
                    ),
                  ),
                  child: Column(
                    crossAxisAlignment: CrossAxisAlignment.start,
                    children: [
                      Text(
                        WidgetConfig.layoutTitle(style),
                        style: TextStyle(
                          fontWeight: FontWeight.w700,
                          fontSize: 13.5,
                          color: selected ? cs.onPrimaryContainer : cs.onSurface,
                        ),
                      ),
                      const SizedBox(height: 4),
                      Expanded(
                        child: Text(
                          WidgetConfig.layoutSubtitle(style),
                          style: TextStyle(
                            fontSize: 11.5,
                            color: cs.onSurfaceVariant,
                          ),
                          maxLines: 3,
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
        const SizedBox(height: 20),
        Text(
          'Diện mạo & Kính lỏng (Liquid Glass)',
          style: Theme.of(context).textTheme.titleMedium?.copyWith(fontWeight: FontWeight.w700),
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
            label: 'Độ trong suốt nền kính',
            valueLabel: '${cfg.glassOpacity}%',
            value: cfg.glassOpacity.toDouble(),
            min: 0,
            max: 100,
            onChanged: (v) => widget.onConfigChanged(cfg.copyWith(glassOpacity: v.round())),
          ),
        ],
        _sliderTile(
          label: 'Bo góc Widget',
          valueLabel: '${cfg.cornerRadius} dp',
          value: cfg.cornerRadius.toDouble(),
          min: 8,
          max: 36,
          onChanged: (v) => widget.onConfigChanged(cfg.copyWith(cornerRadius: v.round())),
        ),
        _sliderTile(
          label: 'Cỡ chữ đồng hồ',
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
          title: 'Màu nền tuỳ chỉnh',
          presets: _bgPresets,
          selectedValue: cfg.customBgColor,
          onSelected: (val) => widget.onConfigChanged(
            val == null
                ? cfg.copyWith(clearCustomBgColor: true)
                : cfg.copyWith(customBgColor: val),
          ),
        ),
        const SizedBox(height: 10),
        _colorPickerRow(
          title: 'Màu chữ tuỳ chỉnh',
          presets: _textPresets,
          selectedValue: cfg.customTextColor,
          onSelected: (val) => widget.onConfigChanged(
            val == null
                ? cfg.copyWith(clearCustomTextColor: true)
                : cfg.copyWith(customTextColor: val),
          ),
        ),
        const SizedBox(height: 16),
        TextField(
          controller: _brandController,
          decoration: InputDecoration(
            labelText: 'Dòng tên cá nhân / thương hiệu (kiểu Đơn giản)',
            border: OutlineInputBorder(borderRadius: BorderRadius.circular(14)),
            suffixIcon: IconButton(
              icon: const Icon(Icons.check),
              onPressed: () {
                widget.onConfigChanged(cfg.copyWith(brandText: _brandController.text.trim()));
                FocusScope.of(context).unfocus();
              },
            ),
          ),
          onSubmitted: (value) =>
              widget.onConfigChanged(cfg.copyWith(brandText: value.trim())),
        ),
        const SizedBox(height: 16),
        Card(
          elevation: 0,
          color: cs.surfaceContainerLow,
          shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(16)),
          child: Column(
            children: [
              Padding(
                padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 12),
                child: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    const Text(
                      'Nội dung dải 7 ngày',
                      style: TextStyle(fontSize: 15, fontWeight: FontWeight.w600),
                    ),
                    const SizedBox(height: 8),
                    SizedBox(
                      width: double.infinity,
                      child: SegmentedButton<WeekRowMode>(
                        segments: const [
                          ButtonSegment(value: WeekRowMode.calendar, label: Text('Lịch tuần')),
                          ButtonSegment(value: WeekRowMode.forecast, label: Text('Thời tiết')),
                        ],
                        selected: {cfg.weekRowMode},
                        onSelectionChanged: (s) =>
                            widget.onConfigChanged(cfg.copyWith(weekRowMode: s.first)),
                      ),
                    ),
                  ],
                ),
              ),
              const Divider(height: 1),
              SwitchListTile(
                title: const Text('Hiện giây ở đồng hồ'),
                subtitle: const Text('Cập nhật từng giây khi dịch vụ nền đang bật'),
                value: cfg.showSeconds,
                onChanged: (v) => widget.onConfigChanged(cfg.copyWith(showSeconds: v)),
              ),
              SwitchListTile(
                title: const Text('Hiện Lịch Âm Việt Nam'),
                value: cfg.showLunar,
                onChanged: (v) => widget.onConfigChanged(cfg.copyWith(showLunar: v)),
              ),
              SwitchListTile(
                title: const Text('Hiện Thời tiết & địa danh'),
                value: cfg.showWeather,
                onChanged: (v) => widget.onConfigChanged(cfg.copyWith(showWeather: v)),
              ),
              SwitchListTile(
                title: const Text('Hiện Pin & trạng thái sạc'),
                value: cfg.showBattery,
                onChanged: (v) => widget.onConfigChanged(cfg.copyWith(showBattery: v)),
              ),
              SwitchListTile(
                title: const Text('Hiện Nhiệt độ máy'),
                value: cfg.showTemp,
                onChanged: (v) => widget.onConfigChanged(cfg.copyWith(showTemp: v)),
              ),
              SwitchListTile(
                title: const Text('Hiện RAM & Bộ nhớ trong'),
                value: cfg.showRam || cfg.showStorage,
                onChanged: (v) => widget.onConfigChanged(
                  cfg.copyWith(showRam: v, showStorage: v),
                ),
              ),
              const Divider(height: 1),
              SwitchListTile(
                title: const Text('Chạm vào widget để mở app'),
                subtitle: const Text(
                  'Tạm tắt nếu launcher khó nhấn giữ để kéo to nhỏ widget',
                ),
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
  }) {
    return Row(
      children: [
        SizedBox(
          width: 120,
          child: Text(title, style: const TextStyle(fontWeight: FontWeight.w600)),
        ),
        Expanded(
          child: SingleChildScrollView(
            scrollDirection: Axis.horizontal,
            child: Row(
              children: presets.map((c) {
                final isSelected = selectedValue == c;
                return Padding(
                  padding: const EdgeInsets.only(right: 8),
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
                              : Colors.grey.withValues(alpha: 0.5),
                          width: isSelected ? 2.5 : 1,
                        ),
                      ),
                      child: c == null
                          ? const Center(child: Icon(Icons.auto_fix_high, size: 16))
                          : null,
                    ),
                  ),
                );
              }).toList(),
            ),
          ),
        ),
      ],
    );
  }
}
