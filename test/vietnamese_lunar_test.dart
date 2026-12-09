import 'package:flutter_test/flutter_test.dart';
import 'package:pml_widget/core/vietnamese_lunar.dart';

void main() {
  group('VietnameseLunar UTC+7 conversion', () {
    test('Tet Nguyen Dan 2024: 10/02/2024 -> 1/1/2024 (Giap Thin)', () {
      final lunar = VietnameseLunar.solarToLunar(DateTime(2024, 2, 10));
      expect(lunar.day, 1);
      expect(lunar.month, 1);
      expect(lunar.year, 2024);
      expect(lunar.isLeap, false);
      expect(VietnameseLunar.getYearCanChi(lunar.year), 'Giáp Thìn');
    });

    test('Tet Nguyen Dan 2025: 29/01/2025 -> 1/1/2025 (At Ty)', () {
      final lunar = VietnameseLunar.solarToLunar(DateTime(2025, 1, 29));
      expect(lunar.day, 1);
      expect(lunar.month, 1);
      expect(lunar.year, 2025);
      expect(VietnameseLunar.getYearCanChi(lunar.year), 'Ất Tỵ');
    });

    test('Tet Nguyen Dan 2026: 17/02/2026 -> 1/1/2026 (Binh Ngo)', () {
      final lunar = VietnameseLunar.solarToLunar(DateTime(2026, 2, 17));
      expect(lunar.day, 1);
      expect(lunar.month, 1);
      expect(lunar.year, 2026);
      expect(VietnameseLunar.getYearCanChi(lunar.year), 'Bính Ngọ');
    });

    test('Round-trip solar -> lunar -> solar consistency', () {
      final dates = [
        DateTime(2026, 12, 9),
        DateTime(2025, 4, 7),
        DateTime(2023, 3, 22), // Tháng 2 nhuận năm 2023
      ];
      for (final d in dates) {
        final l = VietnameseLunar.solarToLunar(d);
        final back = VietnameseLunar.lunarToSolar(l.day, l.month, l.year, l.isLeap);
        expect(back, d);
      }
    });
  });
}
