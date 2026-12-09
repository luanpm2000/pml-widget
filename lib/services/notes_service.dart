import 'package:flutter/services.dart';
import 'package:shared_preferences/shared_preferences.dart';
import '../models/calendar_note.dart';

class NotesService {
  static const String _storageKey = 'calendar_notes_v1';
  static const MethodChannel _channel = MethodChannel('vn.pml.widget/system');

  Future<List<CalendarNote>> loadAll() async {
    final prefs = await SharedPreferences.getInstance();
    final raw = prefs.getString(_storageKey);
    if (raw == null || raw.isEmpty) return [];
    try {
      return CalendarNote.decodeList(raw);
    } catch (_) {
      return [];
    }
  }

  Future<void> saveAll(List<CalendarNote> notes) async {
    final prefs = await SharedPreferences.getInstance();
    final encoded = CalendarNote.encodeList(notes);
    await prefs.setString(_storageKey, encoded);
    try {
      await _channel.invokeMethod('syncReminders', {'notesJson': encoded});
    } catch (_) {
      // Bỏ qua trên các nền tảng chưa cài đặt reminder native (web/desktop)
    }
  }

  Future<List<CalendarNote>> addNote(CalendarNote note) async {
    final list = await loadAll();
    list.add(note);
    await saveAll(list);
    return list;
  }

  Future<List<CalendarNote>> deleteNote(String id) async {
    final list = await loadAll();
    list.removeWhere((n) => n.id == id);
    await saveAll(list);
    return list;
  }

  static String formatDateKey(DateTime date) {
    final y = date.year.toString().padLeft(4, '0');
    final m = date.month.toString().padLeft(2, '0');
    final d = date.day.toString().padLeft(2, '0');
    return '$y-$m-$d';
  }
}
