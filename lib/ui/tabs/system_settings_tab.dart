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
          'Thông số máy',
          style: Theme.of(context).textTheme.titleMedium?.copyWith(fontWeight: FontWeight.w700),
        ),
        const SizedBox(height: 10),
        GridView.count(
          crossAxisCount: 2,
          shrinkWrap: true,
          physics: const NeverScrollableScrollPhysics(),
          crossAxisSpacing: 10,
          mainAxisSpacing: 10,
          childAspectRatio: 1.65,
          children: [
            _metricCard(
              context,
              icon: stats.isCharging ? Icons.battery_charging_full : Icons.battery_std,
              title: 'Pin',
              value: '${stats.batteryLevel}%',
              subtitle: stats.isCharging
                  ? 'Đang sạc'
                  : (stats.batteryLevel <= 20 ? 'Pin yếu' : 'Ổn định'),
              accent: stats.batteryLevel <= 20 ? cs.error : Colors.green,
            ),
            _metricCard(
              context,
              icon: Icons.thermostat,
              title: 'Nhiệt độ',
              value: '${stats.batteryTempC.toStringAsFixed(1)}°C',
              subtitle: stats.batteryTempC >= 41 ? 'Máy nóng' : 'Bình thường',
              accent: stats.batteryTempC >= 41 ? cs.error : Colors.orange,
            ),
            _metricCard(
              context,
              icon: Icons.memory,
              title: 'RAM',
              value: '${stats.ramUsedGb.toStringAsFixed(1)} GB',
              subtitle: 'Tổng ${stats.ramTotalGb.toStringAsFixed(0)} GB',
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
          'Chạy nền & Pin',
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
                title: const Text('Cập nhật liên tục'),
                subtitle: const Text(
                  'Tắt để tiết kiệm RAM. Đồng hồ vẫn tự nhảy, số liệu cập nhật mỗi 15 phút.',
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
                title: const Text('Không giới hạn pin'),
                subtitle: Text(
                  isBatteryUnrestricted
                      ? 'Đã cho phép chạy nền.'
                      : 'Giúp Widget không bị hệ thống đóng.',
                ),
                trailing: FilledButton.tonal(
                  onPressed: onRequestBatteryUnrestricted,
                  child: Text(isBatteryUnrestricted ? 'Kiểm tra' : 'Bật'),
                ),
              ),
              const Divider(height: 1),
              ListTile(
                leading: const Icon(Icons.notifications_outlined),
                title: const Text('Thông báo'),
                subtitle: const Text('Dùng cho nhắc lịch ghi chú'),
                trailing: TextButton(
                  onPressed: onRequestNotificationPermission,
                  child: const Text('Cấp quyền'),
                ),
              ),
            ],
          ),
        ),
        const SizedBox(height: 14),
        Card(
          elevation: 0,
          color: cs.secondaryContainer.withValues(alpha: 0.45),
          shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(18)),
          child: const Padding(
            padding: EdgeInsets.all(14),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Text(
                  'PML Widget · Miễn phí',
                  style: TextStyle(fontWeight: FontWeight.w800, fontSize: 15),
                ),
                SizedBox(height: 4),
                Text(
                  '• Mở khoá sẵn toàn bộ tính năng, không cần key.\n'
                  '• Lịch Việt chuẩn UTC+7 chạy offline.\n'
                  '• Hỗ trợ Android APK & sẵn sàng cho iOS.',
                  style: TextStyle(height: 1.45, fontSize: 13),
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
