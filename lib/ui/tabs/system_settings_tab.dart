import 'package:flutter/material.dart';
import '../../models/weather_data.dart';
import '../../models/widget_config.dart';

class SystemSettingsTab extends StatelessWidget {
  final SystemStats stats;
  final WidgetConfig config;
  final bool isBatteryUnrestricted;
  final ValueChanged<WidgetConfig> onConfigChanged;
  final VoidCallback onRequestBatteryUnrestricted;
  final VoidCallback onRequestNotificationPermission;

  const SystemSettingsTab({
    super.key,
    required this.stats,
    required this.config,
    required this.isBatteryUnrestricted,
    required this.onConfigChanged,
    required this.onRequestBatteryUnrestricted,
    required this.onRequestNotificationPermission,
  });

  @override
  Widget build(BuildContext context) {
    final cs = Theme.of(context).colorScheme;

    return ListView(
      padding: const EdgeInsets.fromLTRB(16, 12, 16, 28),
      children: [
        Text(
          'Số liệu hệ thống realtime',
          style: Theme.of(context).textTheme.titleMedium?.copyWith(fontWeight: FontWeight.w700),
        ),
        const SizedBox(height: 10),
        GridView.count(
          crossAxisCount: 2,
          shrinkWrap: true,
          physics: const NeverScrollableScrollPhysics(),
          crossAxisSpacing: 10,
          mainAxisSpacing: 10,
          childAspectRatio: 1.55,
          children: [
            _metricCard(
              context,
              icon: stats.isCharging ? Icons.battery_charging_full : Icons.battery_std,
              title: 'Pin máy',
              value: '${stats.batteryLevel}%',
              subtitle: stats.isCharging
                  ? 'Đang sạc'
                  : (stats.batteryLevel <= 20 ? 'Pin yếu!' : 'Đang dùng pin'),
              accent: stats.batteryLevel <= 20 ? cs.error : Colors.green,
            ),
            _metricCard(
              context,
              icon: Icons.thermostat,
              title: 'Nhiệt độ pin/máy',
              value: '${stats.batteryTempC.toStringAsFixed(1)}°C',
              subtitle: stats.batteryTempC >= 41 ? 'Máy đang nóng' : 'Bình thường',
              accent: stats.batteryTempC >= 41 ? cs.error : Colors.orange,
            ),
            _metricCard(
              context,
              icon: Icons.memory,
              title: 'RAM',
              value: '${stats.ramUsedGb.toStringAsFixed(1)} GB',
              subtitle: 'Tổng ${stats.ramTotalGb.toStringAsFixed(1)} GB',
              accent: cs.primary,
            ),
            _metricCard(
              context,
              icon: Icons.storage,
              title: 'Bộ nhớ trống',
              value: '${stats.storageFreeGb.toStringAsFixed(0)} GB',
              subtitle: 'Tổng ${stats.storageTotalGb.toStringAsFixed(0)} GB',
              accent: cs.tertiary,
            ),
          ],
        ),
        const SizedBox(height: 18),
        Text(
          'Cấu hình chạy nền & Pin (Android)',
          style: Theme.of(context).textTheme.titleMedium?.copyWith(fontWeight: FontWeight.w700),
        ),
        const SizedBox(height: 8),
        Card(
          elevation: 0,
          color: cs.surfaceContainerLow,
          shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(18)),
          child: Column(
            children: [
              SwitchListTile(
                title: const Text('Dịch vụ chạy nền liên tục (tốn thêm RAM)'),
                subtitle: const Text(
                  'Tắt (khuyên dùng): Đồng hồ vẫn nhảy chuẩn 0 MB RAM nhờ hệ thống, pin/RAM/thời tiết cập nhật nhẹ mỗi 15 phút. Chỉ bật nếu cần cập nhật pin từng giây.',
                ),
                value: config.realtimeServiceEnabled,
                onChanged: (v) =>
                    onConfigChanged(config.copyWith(realtimeServiceEnabled: v)),
              ),
              const Divider(height: 1),
              ListTile(
                leading: Icon(
                  isBatteryUnrestricted ? Icons.verified_user : Icons.battery_alert,
                  color: isBatteryUnrestricted ? Colors.green : Colors.orange,
                ),
                title: const Text('Bỏ qua tối ưu pin cho app'),
                subtitle: Text(
                  isBatteryUnrestricted
                      ? 'Đã cho phép chạy nền không giới hạn.'
                      : 'Nên bật để Xiaomi/OPPO/Samsung không đóng Widget ngầm.',
                ),
                trailing: FilledButton.tonal(
                  onPressed: onRequestBatteryUnrestricted,
                  child: Text(isBatteryUnrestricted ? 'Kiểm tra' : 'Cho phép'),
                ),
              ),
              const Divider(height: 1),
              ListTile(
                leading: const Icon(Icons.notifications_outlined),
                title: const Text('Quyền thông báo'),
                subtitle: const Text('Dùng cho dịch vụ nền và nhắc lịch ghi chú'),
                trailing: TextButton(
                  onPressed: onRequestNotificationPermission,
                  child: const Text('Cấp quyền'),
                ),
              ),
            ],
          ),
        ),
        const SizedBox(height: 16),
        Card(
          elevation: 0,
          color: cs.secondaryContainer.withValues(alpha: 0.45),
          shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(18)),
          child: const Padding(
            padding: EdgeInsets.all(16),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(
                  'PML Widget · Miễn phí & Không cần Key',
                  style: TextStyle(fontWeight: FontWeight.w800, fontSize: 15),
                ),
                SizedBox(height: 6),
                Text(
                  '• Toàn bộ tính năng mở khóa sẵn, không giới hạn ngày dùng thử và không yêu cầu key.\n'
                  '• Lịch Âm Dương tính chuẩn theo múi giờ Việt Nam (UTC+7) hoàn toàn offline.\n'
                  '• Kiến trúc Flutter + home_widget sẵn sàng cho Android APK và có thể mở Xcode trên macOS để xuất bản sang iOS WidgetKit.',
                  style: TextStyle(height: 1.5, fontSize: 13),
                ),
              ],
            ),
          ),
        ),
      ],
    );
  }

  Widget _metricCard(
    BuildContext context, {
    required IconData icon,
    required String title,
    required String value,
    required String subtitle,
    required Color accent,
  }) {
    final cs = Theme.of(context).colorScheme;
    return Card(
      elevation: 0,
      color: cs.surfaceContainerHighest.withValues(alpha: 0.7),
      shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(18)),
      child: Padding(
        padding: const EdgeInsets.all(12),
        child: Column(
          crossAxisAlignment: CrossAxisAlignment.start,
          mainAxisAlignment: MainAxisAlignment.spaceBetween,
          children: [
            Row(
              children: [
                Icon(icon, size: 18, color: accent),
                const SizedBox(width: 6),
                Text(
                  title,
                  style: TextStyle(
                    fontSize: 12.5,
                    fontWeight: FontWeight.w600,
                    color: cs.onSurfaceVariant,
                  ),
                ),
              ],
            ),
            Text(
              value,
              style: const TextStyle(fontSize: 22, fontWeight: FontWeight.w800),
            ),
            Text(
              subtitle,
              style: TextStyle(fontSize: 11.5, color: cs.onSurfaceVariant),
              maxLines: 1,
              overflow: TextOverflow.ellipsis,
            ),
          ],
        ),
      ),
    );
  }
}
