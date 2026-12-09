import 'dart:math' as math;

class LunarDate {
  final int day;
  final int month;
  final int year;
  final bool isLeap;
  final int julianDay;

  const LunarDate({
    required this.day,
    required this.month,
    required this.year,
    required this.isLeap,
    required this.julianDay,
  });

  String get shortLabel => isLeap ? '$day/$month N' : '$day/$month';
}

class DayDetailInfo {
  final DateTime solar;
  final LunarDate lunar;
  final String weekdayVi;
  final String yearCanChi;
  final String monthCanChi;
  final String dayCanChi;
  final String tyHourCanChi;
  final List<String> auspiciousHours;
  final String dayQuality; // Hoàng Đạo / Hắc Đạo
  final String starName12;
  final String trucName;
  final String hyThanDirection;
  final String taiThanDirection;
  final String? holidayName;

  const DayDetailInfo({
    required this.solar,
    required this.lunar,
    required this.weekdayVi,
    required this.yearCanChi,
    required this.monthCanChi,
    required this.dayCanChi,
    required this.tyHourCanChi,
    required this.auspiciousHours,
    required this.dayQuality,
    required this.starName12,
    required this.trucName,
    required this.hyThanDirection,
    required this.taiThanDirection,
    this.holidayName,
  });

  bool get isAuspiciousDay => dayQuality == 'Ngày Hoàng Đạo';
}

/// Thuật toán chuyển đổi Âm - Dương lịch Việt Nam (múi giờ UTC+7)
/// Dựa trên thuật toán thiên văn của tác giả Hồ Ngọc Đức.
class VietnameseLunar {
  VietnameseLunar._();

  static const double _pi = math.pi;
  static const int _vnTimeZone = 7;

  static const List<String> thienCan = [
    'Giáp',
    'Ất',
    'Bính',
    'Đinh',
    'Mậu',
    'Kỷ',
    'Canh',
    'Tân',
    'Nhâm',
    'Quý',
  ];

  static const List<String> diaChi = [
    'Tý',
    'Sửu',
    'Dần',
    'Mão',
    'Thìn',
    'Tỵ',
    'Ngọ',
    'Mùi',
    'Thân',
    'Dậu',
    'Tuất',
    'Hợi',
  ];

  static const List<String> hourRanges = [
    '23-01h',
    '01-03h',
    '03-05h',
    '05-07h',
    '07-09h',
    '09-11h',
    '11-13h',
    '13-15h',
    '15-17h',
    '17-19h',
    '19-21h',
    '21-23h',
  ];

  static const List<String> _weekdaysVi = [
    'Thứ Hai',
    'Thứ Ba',
    'Thứ Tư',
    'Thứ Năm',
    'Thứ Sáu',
    'Thứ Bảy',
    'Chủ Nhật',
  ];

  static const List<String> _weekdaysShortVi = [
    'T2',
    'T3',
    'T4',
    'T5',
    'T6',
    'T7',
    'CN',
  ];

  static const List<String> _stars12 = [
    'Thanh Long',
    'Minh Đường',
    'Thiên Hình',
    'Chu Tước',
    'Kim Quỹ',
    'Thiên Đức',
    'Bạch Hổ',
    'Ngọc Đường',
    'Thiên Lao',
    'Huyền Vũ',
    'Tư Mệnh',
    'Câu Trần',
  ];

  static const List<bool> _stars12Good = [
    true,
    true,
    false,
    false,
    true,
    true,
    false,
    true,
    false,
    false,
    true,
    false,
  ];

  static const List<String> _truc12 = [
    'Kiến',
    'Trừ',
    'Mãn',
    'Bình',
    'Định',
    'Chấp',
    'Phá',
    'Nguy',
    'Thành',
    'Thu',
    'Khai',
    'Bế',
  ];

  static String weekdayName(DateTime date) => _weekdaysVi[date.weekday - 1];
  static String weekdayShort(DateTime date) => _weekdaysShortVi[date.weekday - 1];

  static int jdFromDate(int dd, int mm, int yy) {
    final a = (14 - mm) ~/ 12;
    final y = yy + 4800 - a;
    final m = mm + 12 * a - 3;
    var jd = dd +
        ((153 * m + 2) ~/ 5) +
        365 * y +
        (y ~/ 4) -
        (y ~/ 100) +
        (y ~/ 400) -
        32045;
    if (jd < 2299161) {
      jd = dd + ((153 * m + 2) ~/ 5) + 365 * y + (y ~/ 4) - 32083;
    }
    return jd;
  }

  static List<int> jdToDate(int jd) {
    int a, b, c;
    if (jd > 2299160) {
      a = jd + 32044;
      b = (4 * a + 3) ~/ 146097;
      c = a - (b * 146097) ~/ 4;
    } else {
      b = 0;
      c = jd + 32082;
    }
    final d = (4 * c + 3) ~/ 1461;
    final e = c - (1461 * d) ~/ 4;
    final m = (5 * e + 2) ~/ 153;
    final day = e - (153 * m + 2) ~/ 5 + 1;
    final month = m + 3 - 12 * (m ~/ 10);
    final year = b * 100 + d - 4800 + (m ~/ 10);
    return [day, month, year];
  }

  static int _getNewMoonDay(int k, int timeZone) {
    final t = k / 1236.85;
    final t2 = t * t;
    final t3 = t2 * t;
    final dr = _pi / 180.0;
    var jd1 = 2415020.75933 + 29.53058868 * k + 0.0001178 * t2 - 0.000000155 * t3;
    jd1 += 0.00033 * math.sin((166.56 + 132.87 * t - 0.009173 * t2) * dr);
    final m = 359.2242 + 29.10535608 * k - 0.0000333 * t2 - 0.00000347 * t3;
    final mpr = 306.0253 + 385.81691806 * k + 0.0107306 * t2 + 0.00001236 * t3;
    final f = 21.2964 + 390.67050646 * k - 0.0016528 * t2 - 0.00000239 * t3;
    var c1 = (0.1734 - 0.000393 * t) * math.sin(m * dr) + 0.0021 * math.sin(2 * dr * m);
    c1 -= 0.4068 * math.sin(mpr * dr) + 0.0161 * math.sin(dr * 2 * mpr);
    c1 -= 0.0004 * math.sin(dr * 3 * mpr);
    c1 += 0.0104 * math.sin(dr * 2 * f) - 0.0051 * math.sin(dr * (m + mpr));
    c1 -= 0.0074 * math.sin(dr * (m - mpr)) + 0.0004 * math.sin(dr * (2 * f + m));
    c1 -= 0.0004 * math.sin(dr * (2 * f - m)) - 0.0006 * math.sin(dr * (2 * f + mpr));
    c1 += 0.0010 * math.sin(dr * (2 * f - mpr)) + 0.0005 * math.sin(dr * (2 * mpr + m));
    final deltat = t < -11
        ? 0.001 + 0.000839 * t + 0.0002261 * t2 - 0.00000845 * t3 - 0.000000081 * t * t3
        : -0.000278 + 0.000265 * t + 0.000262 * t2;
    final jdNew = jd1 + c1 - deltat;
    return (jdNew + 0.5 + timeZone / 24.0).floor();
  }

  static int _getSunLongitude(int jdn, int timeZone) {
    final t = (jdn - 2451545.5 - timeZone / 24.0) / 36525.0;
    final t2 = t * t;
    final dr = _pi / 180.0;
    final m = 357.52910 + 35999.05030 * t - 0.0001559 * t2 - 0.00000048 * t * t2;
    final l0 = 280.46645 + 36000.76983 * t + 0.0003032 * t2;
    var dl = (1.914600 - 0.004817 * t - 0.000014 * t2) * math.sin(dr * m);
    dl += (0.019993 - 0.000101 * t) * math.sin(dr * 2 * m) + 0.000290 * math.sin(dr * 3 * m);
    var l = l0 + dl;
    l = l * dr;
    l = l - _pi * 2 * (l / (_pi * 2)).floor();
    return (l / _pi * 6).floor();
  }

  static int _getLunarMonth11(int yy, int timeZone) {
    final off = jdFromDate(31, 12, yy) - 2415021;
    final k = (off / 29.530588853).floor();
    var nm = _getNewMoonDay(k, timeZone);
    final sunLong = _getSunLongitude(nm, timeZone);
    if (sunLong >= 9) {
      nm = _getNewMoonDay(k - 1, timeZone);
    }
    return nm;
  }

  static int _getLeapMonthOffset(int a11, int timeZone) {
    final k = ((a11 - 2415021.076998695) / 29.530588853 + 0.5).floor();
    var last = 0;
    var i = 1;
    var arc = _getSunLongitude(_getNewMoonDay(k + i, timeZone), timeZone);
    do {
      last = arc;
      i++;
      arc = _getSunLongitude(_getNewMoonDay(k + i, timeZone), timeZone);
    } while (arc != last && i < 14);
    return i - 1;
  }

  static LunarDate solarToLunar(DateTime date) {
    final dd = date.day;
    final mm = date.month;
    final yy = date.year;
    final dayNumber = jdFromDate(dd, mm, yy);
    final k = ((dayNumber - 2415021.076998695) / 29.530588853).floor();
    var monthStart = _getNewMoonDay(k + 1, _vnTimeZone);
    if (monthStart > dayNumber) {
      monthStart = _getNewMoonDay(k, _vnTimeZone);
    }
    var a11 = _getLunarMonth11(yy, _vnTimeZone);
    var b11 = a11;
    int lunarYear;
    if (a11 >= monthStart) {
      lunarYear = yy;
      a11 = _getLunarMonth11(yy - 1, _vnTimeZone);
    } else {
      lunarYear = yy + 1;
      b11 = _getLunarMonth11(yy + 1, _vnTimeZone);
    }
    final lunarDay = dayNumber - monthStart + 1;
    final diff = (monthStart - a11) ~/ 29;
    var lunarLeap = false;
    var lunarMonth = diff + 11;
    if (b11 - a11 > 365) {
      final leapMonthDiff = _getLeapMonthOffset(a11, _vnTimeZone);
      if (diff >= leapMonthDiff) {
        lunarMonth = diff + 10;
        if (diff == leapMonthDiff) {
          lunarLeap = true;
        }
      }
    }
    if (lunarMonth > 12) {
      lunarMonth -= 12;
    }
    if (lunarMonth >= 11 && diff < 4) {
      lunarYear -= 1;
    }
    return LunarDate(
      day: lunarDay,
      month: lunarMonth,
      year: lunarYear,
      isLeap: lunarLeap,
      julianDay: dayNumber,
    );
  }

  static DateTime lunarToSolar(int lunarDay, int lunarMonth, int lunarYear, bool isLeap) {
    int a11, b11;
    if (lunarMonth < 11) {
      a11 = _getLunarMonth11(lunarYear - 1, _vnTimeZone);
      b11 = _getLunarMonth11(lunarYear, _vnTimeZone);
    } else {
      a11 = _getLunarMonth11(lunarYear, _vnTimeZone);
      b11 = _getLunarMonth11(lunarYear + 1, _vnTimeZone);
    }
    var off = lunarMonth - 11;
    if (off < 0) {
      off += 12;
    }
    if (b11 - a11 > 365) {
      final leapOff = _getLeapMonthOffset(a11, _vnTimeZone);
      var leapMonth = leapOff - 2;
      if (leapMonth < 0) {
        leapMonth += 12;
      }
      if (isLeap && lunarMonth != leapMonth) {
        return DateTime(lunarYear, 1, 1);
      } else if (isLeap || off >= leapOff) {
        off += 1;
      }
    }
    final k = (0.5 + (a11 - 2415021.076998695) / 29.530588853).floor();
    final monthStart = _getNewMoonDay(k + off, _vnTimeZone);
    final dmy = jdToDate(monthStart + lunarDay - 1);
    return DateTime(dmy[2], dmy[1], dmy[0]);
  }

  static String getYearCanChi(int lunarYear) {
    final can = thienCan[(lunarYear + 6) % 10];
    final chi = diaChi[(lunarYear + 8) % 12];
    return '$can $chi';
  }

  static String getMonthCanChi(int lunarMonth, int lunarYear) {
    final canIndex = (lunarYear * 12 + lunarMonth + 3) % 10;
    final chiIndex = (lunarMonth + 1) % 12;
    return '${thienCan[canIndex]} ${diaChi[chiIndex]}';
  }

  static String getDayCanChi(int julianDay) {
    final can = thienCan[(julianDay + 9) % 10];
    final chi = diaChi[(julianDay + 1) % 12];
    return '$can $chi';
  }

  static String getTyHourCanChi(int julianDay) {
    final dayCanIndex = (julianDay + 9) % 10;
    final tyCanIndex = (dayCanIndex % 5) * 2;
    return '${thienCan[tyCanIndex]} Tý';
  }

  /// Danh sách giờ Hoàng Đạo theo Địa Chi của ngày (quy tắc Thanh Long - Ngọc Đường)
  static List<String> getAuspiciousHours(int julianDay) {
    final dayChiIndex = (julianDay + 1) % 12;
    const auspiciousIndicesByGroup = <List<int>>[
      [0, 1, 3, 6, 8, 9], // Tý, Ngọ -> Tý, Sửu, Mão, Ngọ, Thân, Dậu
      [2, 3, 5, 8, 10, 11], // Sửu, Mùi -> Dần, Mão, Tỵ, Thân, Tuất, Hợi
      [0, 1, 4, 5, 7, 10], // Dần, Thân -> Tý, Sửu, Thìn, Tỵ, Mùi, Tuất
      [0, 2, 3, 6, 7, 9], // Mão, Dậu -> Tý, Dần, Mão, Ngọ, Mùi, Dậu
      [2, 4, 5, 8, 9, 11], // Thìn, Tuất -> Dần, Thìn, Tỵ, Thân, Dậu, Hợi
      [1, 4, 6, 7, 10, 11], // Tỵ, Hợi -> Sửu, Thìn, Ngọ, Mùi, Tuất, Hợi
    ];
    final indices = auspiciousIndicesByGroup[dayChiIndex % 6];
    return indices.map((i) => '${diaChi[i]} (${hourRanges[i]})').toList();
  }

  /// Tính Ngày Hoàng Đạo / Hắc Đạo theo tháng Âm lịch và Địa Chi ngày
  static ({String quality, String star}) getDayQuality(int lunarMonth, int julianDay) {
    final dayChiIndex = (julianDay + 1) % 12;
    // Tháng 1,7 khởi Thanh Long tại Tý(0); tháng 2,8 tại Dần(2); ...
    const startChiByMonthGroup = [0, 2, 4, 6, 8, 10];
    final startChi = startChiByMonthGroup[(lunarMonth - 1) % 6];
    final starIdx = (dayChiIndex - startChi + 12) % 12;
    final isGood = _stars12Good[starIdx];
    return (
      quality: isGood ? 'Ngày Hoàng Đạo' : 'Ngày Hắc Đạo',
      star: _stars12[starIdx],
    );
  }

  static String getTruc(int lunarMonth, int julianDay) {
    final dayChiIndex = (julianDay + 1) % 12;
    final monthChiIndex = (lunarMonth + 1) % 12;
    final idx = (dayChiIndex - monthChiIndex + 12) % 12;
    return 'Trực ${_truc12[idx]}';
  }

  static ({String hyThan, String taiThan}) getTravelDirections(int julianDay) {
    final dayCanIndex = (julianDay + 9) % 10;
    const hyThanMap = [
      'Đông Bắc', // Giáp
      'Tây Bắc', // Ất
      'Tây Nam', // Bính
      'Chính Nam', // Đinh
      'Đông Nam', // Mậu
      'Đông Bắc', // Kỷ
      'Tây Bắc', // Canh
      'Tây Nam', // Tân
      'Chính Nam', // Nhâm
      'Đông Nam', // Quý
    ];
    const taiThanMap = [
      'Đông Nam', // Giáp
      'Đông Nam', // Ất
      'Chính Đông', // Bính
      'Chính Đông', // Đinh
      'Chính Bắc', // Mậu
      'Chính Nam', // Kỷ
      'Tây Nam', // Canh
      'Tây Nam', // Tân
      'Chính Tây', // Nhâm
      'Tây Bắc', // Quý
    ];
    return (hyThan: hyThanMap[dayCanIndex], taiThan: taiThanMap[dayCanIndex]);
  }

  static String? getHolidayName(DateTime solar, LunarDate lunar) {
    final solarHolidays = <String, String>{
      '1/1': 'Tết Dương lịch',
      '14/2': 'Lễ Tình nhân (14/2)',
      '27/2': 'Ngày Thầy thuốc Việt Nam',
      '8/3': 'Quốc tế Phụ nữ',
      '26/3': 'Ngày thành lập Đoàn TNCS HCM',
      '30/4': 'Ngày Giải phóng miền Nam',
      '1/5': 'Quốc tế Lao động',
      '19/5': 'Ngày sinh Chủ tịch Hồ Chí Minh',
      '1/6': 'Quốc tế Thiếu nhi',
      '28/6': 'Ngày Gia đình Việt Nam',
      '27/7': 'Ngày Thương binh - Liệt sĩ',
      '2/9': 'Quốc khánh Việt Nam',
      '20/10': 'Ngày Phụ nữ Việt Nam',
      '20/11': 'Ngày Nhà giáo Việt Nam',
      '22/12': 'Ngày thành lập QĐND Việt Nam',
      '25/12': 'Lễ Giáng sinh',
    };

    final lunarHolidays = <String, String>{
      '1/1': 'Mùng 1 Tết Nguyên Đán',
      '2/1': 'Mùng 2 Tết Nguyên Đán',
      '3/1': 'Mùng 3 Tết Nguyên Đán',
      '15/1': 'Rằm tháng Giêng (Tết Nguyên Tiêu)',
      '3/3': 'Tết Hàn Thực',
      '10/3': 'Giỗ Tổ Hùng Vương',
      '15/4': 'Lễ Phật Đản',
      '5/5': 'Tết Đoan Ngọ',
      '15/7': 'Lễ Vu Lan (Rằm tháng 7)',
      '15/8': 'Tết Trung Thu',
      '23/12': 'Ông Công Ông Táo chầu trời',
    };

    final parts = <String>[];
    final sk = '${solar.day}/${solar.month}';
    if (solarHolidays.containsKey(sk)) {
      parts.add(solarHolidays[sk]!);
    }
    if (!lunar.isLeap) {
      final lk = '${lunar.day}/${lunar.month}';
      if (lunarHolidays.containsKey(lk)) {
        parts.add(lunarHolidays[lk]!);
      } else {
        // Kiểm tra Giao thừa (ngày cuối tháng Chạp)
        final tomorrow = solar.add(const Duration(days: 1));
        final tomorrowLunar = solarToLunar(tomorrow);
        if (tomorrowLunar.day == 1 && tomorrowLunar.month == 1 && !tomorrowLunar.isLeap) {
          parts.add('Giao thừa (Tất niên)');
        }
      }
    }
    if (parts.isEmpty) return null;
    return parts.join(' • ');
  }

  static DayDetailInfo inspect(DateTime date) {
    final normalized = DateTime(date.year, date.month, date.day);
    final lunar = solarToLunar(normalized);
    final quality = getDayQuality(lunar.month, lunar.julianDay);
    final dirs = getTravelDirections(lunar.julianDay);
    return DayDetailInfo(
      solar: normalized,
      lunar: lunar,
      weekdayVi: weekdayName(normalized),
      yearCanChi: getYearCanChi(lunar.year),
      monthCanChi: getMonthCanChi(lunar.month, lunar.year),
      dayCanChi: getDayCanChi(lunar.julianDay),
      tyHourCanChi: getTyHourCanChi(lunar.julianDay),
      auspiciousHours: getAuspiciousHours(lunar.julianDay),
      dayQuality: quality.quality,
      starName12: quality.star,
      trucName: getTruc(lunar.month, lunar.julianDay),
      hyThanDirection: dirs.hyThan,
      taiThanDirection: dirs.taiThan,
      holidayName: getHolidayName(normalized, lunar),
    );
  }
}
