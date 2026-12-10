import 'package:flutter/material.dart';
import 'package:intl/intl.dart';
import '../../core/vietnamese_lunar.dart';
import '../../models/weather_data.dart';

class WeatherTab extends StatelessWidget {
  final WeatherData? weather;
  final bool isLoading;
  final Future<void> Function() onRefresh;

  const WeatherTab({
    super.key,
    required this.weather,
    required this.isLoading,
    required this.onRefresh,
  });

  @override
  Widget build(BuildContext context) {
    final w = weather;
    final cs = Theme.of(context).colorScheme;

    return RefreshIndicator(
      onRefresh: onRefresh,
      child: ListView(
        padding: const EdgeInsets.fromLTRB(16, 12, 16, 28),
        children: [
          Card(
            elevation: 0,
            color: cs.primaryContainer.withValues(alpha: 0.55),
            shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(24)),
            child: Padding(
              padding: const EdgeInsets.all(20),
              child: Column(
                crossAxisAlignment: CrossAxisAlignment.start,
                children: [
                  Row(
                    children: [
                      const Icon(Icons.location_on, size: 20),
                      const SizedBox(width: 6),
                      Expanded(
                        child: Text(
                          w?.locationName ?? 'Đang xác định vị trí...',
                          style: const TextStyle(
                            fontSize: 18,
                            fontWeight: FontWeight.w700,
                          ),
                        ),
                      ),
                      if (isLoading)
                        const SizedBox(
                          width: 20,
                          height: 20,
                          child: CircularProgressIndicator(strokeWidth: 2),
                        )
                      else
                        IconButton(
                          onPressed: onRefresh,
                          icon: const Icon(Icons.refresh),
                          tooltip: 'Cập nhật thời tiết',
                        ),
                    ],
                  ),
                  const SizedBox(height: 12),
                  Row(
                    crossAxisAlignment: CrossAxisAlignment.center,
                    children: [
                      Text(w?.emoji ?? '⛅', style: const TextStyle(fontSize: 54)),
                      const SizedBox(width: 16),
                      Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          Text(
                            w != null ? '${w.currentTemp.round()}°C' : '--°C',
                            style: const TextStyle(
                              fontSize: 44,
                              fontWeight: FontWeight.w800,
                              height: 1.0,
                            ),
                          ),
                          const SizedBox(height: 4),
                          Text(
                            w?.conditionText ?? 'Kéo xuống để tải dữ liệu',
                            style: TextStyle(
                              fontSize: 15,
                              color: cs.onSurfaceVariant,
                              fontWeight: FontWeight.w600,
                            ),
                          ),
                        ],
                      ),
                    ],
                  ),
                  const SizedBox(height: 16),
                  Row(
                    mainAxisAlignment: MainAxisAlignment.spaceBetween,
                    children: [
                      _infoPill(
                        'Cảm nhận',
                        w != null ? '${w.apparentTemp.round()}°C' : '--',
                      ),
                      _infoPill(
                        'Độ ẩm',
                        w != null ? '${w.humidity}%' : '--',
                      ),
                      _infoPill(
                        'Gió',
                        w != null ? '${w.windSpeed.round()} km/h' : '--',
                      ),
                    ],
                  ),
                  if (w != null) ...[
                    const SizedBox(height: 12),
                    Text(
                      'Cập nhật lúc ${DateFormat('HH:mm dd/MM').format(w.updatedAt)} (Open-Meteo miễn phí)',
                      style: TextStyle(fontSize: 11.5, color: cs.onSurfaceVariant),
                    ),
                  ],
                ],
              ),
            ),
          ),
          if (w != null && w.hourly.isNotEmpty) ...[
            const SizedBox(height: 20),
            Text(
              'Theo giờ',
              style: Theme.of(context).textTheme.titleMedium?.copyWith(fontWeight: FontWeight.w700),
            ),
            const SizedBox(height: 8),
            SizedBox(
              height: 108,
              child: ListView.separated(
                scrollDirection: Axis.horizontal,
                itemCount: w.hourly.length,
                separatorBuilder: (_, _) => const SizedBox(width: 8),
                itemBuilder: (_, idx) {
                  final h = w.hourly[idx];
                  return Container(
                    width: 68,
                    padding: const EdgeInsets.symmetric(vertical: 10, horizontal: 6),
                    decoration: BoxDecoration(
                      color: cs.surfaceContainerHighest,
                      borderRadius: BorderRadius.circular(16),
                    ),
                    child: Column(
                      mainAxisAlignment: MainAxisAlignment.spaceBetween,
                      children: [
                        Text(
                          '${h.time.hour.toString().padLeft(2, '0')}h',
                          style: TextStyle(fontSize: 12, color: cs.onSurfaceVariant),
                        ),
                        Text(
                          WeatherData.emojiForWmoCode(
                            h.weatherCode,
                            isDay: h.time.hour >= 6 && h.time.hour <= 18,
                          ),
                          style: const TextStyle(fontSize: 22),
                        ),
                        Text(
                          '${h.temperature.round()}°',
                          style: const TextStyle(fontWeight: FontWeight.w700, fontSize: 14),
                        ),
                      ],
                    ),
                  );
                },
              ),
            ),
          ],
          if (w != null && w.daily.isNotEmpty) ...[
            const SizedBox(height: 20),
            Text(
              '7 ngày tới',
              style: Theme.of(context).textTheme.titleMedium?.copyWith(fontWeight: FontWeight.w700),
            ),
            const SizedBox(height: 8),
            Card(
              elevation: 0,
              color: cs.surfaceContainerLow,
              shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(18)),
              child: Column(
                children: w.daily.map((d) {
                  final isToday = d.date.day == DateTime.now().day &&
                      d.date.month == DateTime.now().month;
                  return ListTile(
                    leading: Text(
                      WeatherData.emojiForWmoCode(d.weatherCode),
                      style: const TextStyle(fontSize: 26),
                    ),
                    title: Text(
                      isToday
                          ? 'Hôm nay (${d.date.day}/${d.date.month})'
                          : '${VietnameseLunar.weekdayName(d.date)} (${d.date.day}/${d.date.month})',
                      style: TextStyle(
                        fontWeight: isToday ? FontWeight.w700 : FontWeight.w500,
                      ),
                    ),
                    subtitle: Text(WeatherData.describeWmoCode(d.weatherCode)),
                    trailing: Text(
                      '${d.tempMin.round()}° / ${d.tempMax.round()}°',
                      style: const TextStyle(fontWeight: FontWeight.w700, fontSize: 15),
                    ),
                  );
                }).toList(),
              ),
            ),
          ],
        ],
      ),
    );
  }

  Widget _infoPill(String label, String value) {
    return Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Text(label, style: const TextStyle(fontSize: 12)),
        Text(
          value,
          style: const TextStyle(fontSize: 16, fontWeight: FontWeight.w700),
        ),
      ],
    );
  }
}
