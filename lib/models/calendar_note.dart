import 'dart:convert';

class CalendarNote {
  final String id;
  final String dateKey; // yyyy-MM-dd
  final String title;
  final String detail;
  final int? reminderHour;
  final int? reminderMinute;
  final bool reminderEnabled;

  const CalendarNote({
    required this.id,
    required this.dateKey,
    required this.title,
    this.detail = '',
    this.reminderHour,
    this.reminderMinute,
    this.reminderEnabled = false,
  });

  Map<String, dynamic> toJson() => {
        'id': id,
        'dateKey': dateKey,
        'title': title,
        'detail': detail,
        'reminderHour': reminderHour,
        'reminderMinute': reminderMinute,
        'reminderEnabled': reminderEnabled,
      };

  factory CalendarNote.fromJson(Map<String, dynamic> json) => CalendarNote(
        id: json['id'] as String,
        dateKey: json['dateKey'] as String,
        title: json['title'] as String,
        detail: json['detail'] as String? ?? '',
        reminderHour: (json['reminderHour'] as num?)?.toInt(),
        reminderMinute: (json['reminderMinute'] as num?)?.toInt(),
        reminderEnabled: json['reminderEnabled'] as bool? ?? false,
      );

  static String encodeList(List<CalendarNote> list) =>
      jsonEncode(list.map((e) => e.toJson()).toList());

  static List<CalendarNote> decodeList(String raw) {
    final decoded = jsonDecode(raw) as List<dynamic>;
    return decoded
        .map((e) => CalendarNote.fromJson(e as Map<String, dynamic>))
        .toList();
  }
}
