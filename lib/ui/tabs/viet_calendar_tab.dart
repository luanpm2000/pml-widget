import 'package:flutter/material.dart';
import '../../core/vietnamese_lunar.dart';
import '../../models/calendar_note.dart';
import '../../services/notes_service.dart';

class VietCalendarTab extends StatefulWidget {
  final NotesService notesService;

  const VietCalendarTab({super.key, required this.notesService});

  @override
  State<VietCalendarTab> createState() => _VietCalendarTabState();
}

class _VietCalendarTabState extends State<VietCalendarTab> {
  late DateTime _focusedMonth;
  late DateTime _selectedDate;
  List<CalendarNote> _notes = [];

  @override
  void initState() {
    super.initState();
    final now = DateTime.now();
    _focusedMonth = DateTime(now.year, now.month, 1);
    _selectedDate = DateTime(now.year, now.month, now.day);
    _loadNotes();
  }

  Future<void> _loadNotes() async {
    final loaded = await widget.notesService.loadAll();
    if (mounted) setState(() => _notes = loaded);
  }

  Future<void> _addNoteDialog() async {
    final titleCtrl = TextEditingController();
    final detailCtrl = TextEditingController();
    bool enableReminder = false;
    TimeOfDay reminderTime = const TimeOfDay(hour: 7, minute: 30);

    final created = await showDialog<CalendarNote>(
      context: context,
      builder: (ctx) {
        return StatefulBuilder(
          builder: (ctx, setDialogState) {
            return AlertDialog(
              title: Text(
                'Ghi chú ngày ${_selectedDate.day}/${_selectedDate.month}/${_selectedDate.year}',
              ),
              content: SingleChildScrollView(
                child: Column(
                  mainAxisSize: MainAxisSize.min,
                  children: [
                    TextField(
                      controller: titleCtrl,
                      decoration: const InputDecoration(
                        labelText: 'Tiêu đề ghi chú / sự kiện',
                        border: OutlineInputBorder(),
                      ),
                    ),
                    const SizedBox(height: 10),
                    TextField(
                      controller: detailCtrl,
                      maxLines: 2,
                      decoration: const InputDecoration(
                        labelText: 'Chi tiết (tuỳ chọn)',
                        border: OutlineInputBorder(),
                      ),
                    ),
                    const SizedBox(height: 10),
                    SwitchListTile(
                      contentPadding: EdgeInsets.zero,
                      title: const Text('Nhắc bằng thông báo'),
                      value: enableReminder,
                      onChanged: (v) => setDialogState(() => enableReminder = v),
                    ),
                    if (enableReminder)
                      ListTile(
                        contentPadding: EdgeInsets.zero,
                        leading: const Icon(Icons.alarm),
                        title: Text('Giờ nhắc: ${reminderTime.format(ctx)}'),
                        trailing: TextButton(
                          onPressed: () async {
                            final picked = await showTimePicker(
                              context: ctx,
                              initialTime: reminderTime,
                            );
                            if (picked != null) {
                              setDialogState(() => reminderTime = picked);
                            }
                          },
                          child: const Text('Đổi giờ'),
                        ),
                      ),
                  ],
                ),
              ),
              actions: [
                TextButton(
                  onPressed: () => Navigator.of(ctx).pop(),
                  child: const Text('Hủy'),
                ),
                FilledButton(
                  onPressed: () {
                    final title = titleCtrl.text.trim();
                    if (title.isEmpty) return;
                    Navigator.of(ctx).pop(
                      CalendarNote(
                        id: DateTime.now().microsecondsSinceEpoch.toString(),
                        dateKey: NotesService.formatDateKey(_selectedDate),
                        title: title,
                        detail: detailCtrl.text.trim(),
                        reminderHour: enableReminder ? reminderTime.hour : null,
                        reminderMinute: enableReminder ? reminderTime.minute : null,
                        reminderEnabled: enableReminder,
                      ),
                    );
                  },
                  child: const Text('Lưu'),
                ),
              ],
            );
          },
        );
      },
    );

    if (created != null) {
      final updated = await widget.notesService.addNote(created);
      if (mounted) setState(() => _notes = updated);
    }
  }

  @override
  Widget build(BuildContext context) {
    final cs = Theme.of(context).colorScheme;
    final detail = VietnameseLunar.inspect(_selectedDate);
    final selectedKey = NotesService.formatDateKey(_selectedDate);
    final dayNotes = _notes.where((n) => n.dateKey == selectedKey).toList();
    final noteDates = _notes.map((e) => e.dateKey).toSet();

    final firstDay = DateTime(_focusedMonth.year, _focusedMonth.month, 1);
    final daysInMonth = DateUtils.getDaysInMonth(_focusedMonth.year, _focusedMonth.month);
    final leadingEmpty = firstDay.weekday - 1; // T2 = 0
    final totalCells = ((leadingEmpty + daysInMonth + 6) ~/ 7) * 7;

    return ListView(
      padding: const EdgeInsets.fromLTRB(16, 12, 16, 28),
      children: [
        Row(
          mainAxisAlignment: MainAxisAlignment.spaceBetween,
          children: [
            IconButton(
              icon: const Icon(Icons.chevron_left),
              onPressed: () => setState(() {
                _focusedMonth = DateTime(_focusedMonth.year, _focusedMonth.month - 1, 1);
              }),
            ),
            TextButton(
              onPressed: () {
                final now = DateTime.now();
                setState(() {
                  _focusedMonth = DateTime(now.year, now.month, 1);
                  _selectedDate = DateTime(now.year, now.month, now.day);
                });
              },
              child: Text(
                'Tháng ${_focusedMonth.month} / ${_focusedMonth.year}',
                style: const TextStyle(fontSize: 17, fontWeight: FontWeight.w800),
              ),
            ),
            IconButton(
              icon: const Icon(Icons.chevron_right),
              onPressed: () => setState(() {
                _focusedMonth = DateTime(_focusedMonth.year, _focusedMonth.month + 1, 1);
              }),
            ),
          ],
        ),
        const SizedBox(height: 6),
        Row(
          children: ['T2', 'T3', 'T4', 'T5', 'T6', 'T7', 'CN']
              .map(
                (label) => Expanded(
                  child: Center(
                    child: Text(
                      label,
                      style: TextStyle(
                        fontWeight: FontWeight.w700,
                        fontSize: 12,
                        color: label == 'CN' ? cs.error : cs.onSurfaceVariant,
                      ),
                    ),
                  ),
                ),
              )
              .toList(),
        ),
        const SizedBox(height: 6),
        GridView.builder(
          shrinkWrap: true,
          physics: const NeverScrollableScrollPhysics(),
          itemCount: totalCells,
          gridDelegate: const SliverGridDelegateWithFixedCrossAxisCount(
            crossAxisCount: 7,
            childAspectRatio: 0.9,
          ),
          itemBuilder: (context, index) {
            final dayNum = index - leadingEmpty + 1;
            if (dayNum < 1 || dayNum > daysInMonth) {
              return const SizedBox.shrink();
            }
            final cellDate = DateTime(_focusedMonth.year, _focusedMonth.month, dayNum);
            final lunar = VietnameseLunar.solarToLunar(cellDate);
            final isSelected = cellDate.year == _selectedDate.year &&
                cellDate.month == _selectedDate.month &&
                cellDate.day == _selectedDate.day;
            final now = DateTime.now();
            final isToday = cellDate.year == now.year &&
                cellDate.month == now.month &&
                cellDate.day == now.day;
            final hasNote = noteDates.contains(NotesService.formatDateKey(cellDate));
            final isSpecialLunar = lunar.day == 1 || lunar.day == 15;

            return InkWell(
              borderRadius: BorderRadius.circular(12),
              onTap: () => setState(() => _selectedDate = cellDate),
              child: Container(
                margin: const EdgeInsets.all(2),
                decoration: BoxDecoration(
                  color: isSelected
                      ? cs.primary
                      : (isToday ? cs.primaryContainer : Colors.transparent),
                  borderRadius: BorderRadius.circular(12),
                  border: isToday && !isSelected
                      ? Border.all(color: cs.primary, width: 1.3)
                      : null,
                ),
                child: Column(
                  mainAxisAlignment: MainAxisAlignment.center,
                  children: [
                    Text(
                      '$dayNum',
                      style: TextStyle(
                        fontSize: 14,
                        fontWeight: FontWeight.w700,
                        color: isSelected
                            ? cs.onPrimary
                            : (cellDate.weekday == DateTime.sunday
                                ? cs.error
                                : cs.onSurface),
                      ),
                    ),
                    Text(
                      lunar.day == 1 ? '${lunar.day}/${lunar.month}' : '${lunar.day}',
                      style: TextStyle(
                        fontSize: 10,
                        fontWeight: isSpecialLunar ? FontWeight.w700 : FontWeight.w400,
                        color: isSelected
                            ? cs.onPrimary.withValues(alpha: 0.9)
                            : (isSpecialLunar ? cs.tertiary : cs.onSurfaceVariant),
                      ),
                    ),
                    if (hasNote)
                      Container(
                        margin: const EdgeInsets.only(top: 1),
                        width: 5,
                        height: 5,
                        decoration: BoxDecoration(
                          shape: BoxShape.circle,
                          color: isSelected ? cs.onPrimary : cs.primary,
                        ),
                      ),
                  ],
                ),
              ),
            );
          },
        ),
        const SizedBox(height: 16),
        Card(
          elevation: 0,
          color: cs.surfaceContainerLow,
          shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(20)),
          child: Padding(
            padding: const EdgeInsets.all(16),
            child: Column(
              crossAxisAlignment: CrossAxisAlignment.start,
              children: [
                Row(
                  children: [
                    Expanded(
                      child: Column(
                        crossAxisAlignment: CrossAxisAlignment.start,
                        children: [
                          Text(
                            '${detail.weekdayVi}, ${_selectedDate.day}/${_selectedDate.month}/${_selectedDate.year}',
                            style: const TextStyle(
                              fontSize: 17,
                              fontWeight: FontWeight.w800,
                            ),
                          ),
                          const SizedBox(height: 2),
                          Text(
                            'Âm lịch: Ngày ${detail.lunar.day} tháng ${detail.lunar.month}${detail.lunar.isLeap ? ' (Nhuận)' : ''} năm ${detail.yearCanChi}',
                            style: TextStyle(
                              color: cs.primary,
                              fontWeight: FontWeight.w600,
                            ),
                          ),
                        ],
                      ),
                    ),
                    Chip(
                      label: Text(
                        detail.dayQuality,
                        style: TextStyle(
                          fontWeight: FontWeight.w700,
                          color: detail.isAuspiciousDay
                              ? Colors.green.shade800
                              : Colors.orange.shade900,
                        ),
                      ),
                      backgroundColor: detail.isAuspiciousDay
                          ? Colors.green.withValues(alpha: 0.16)
                          : Colors.orange.withValues(alpha: 0.16),
                    ),
                  ],
                ),
                if (detail.holidayName != null) ...[
                  const SizedBox(height: 10),
                  Container(
                    width: double.infinity,
                    padding: const EdgeInsets.all(10),
                    decoration: BoxDecoration(
                      color: cs.tertiaryContainer,
                      borderRadius: BorderRadius.circular(12),
                    ),
                    child: Text(
                      '🎉 ${detail.holidayName}',
                      style: TextStyle(
                        fontWeight: FontWeight.w700,
                        color: cs.onTertiaryContainer,
                      ),
                    ),
                  ),
                ],
                const Divider(height: 22),
                _detailRow('Can Chi', 'Ngày ${detail.dayCanChi} · Tháng ${detail.monthCanChi} · Giờ đầu ${detail.tyHourCanChi}'),
                _detailRow('Sao & Trực', 'Sao ${detail.starName12} · ${detail.trucName}'),
                _detailRow('Hướng xuất hành', 'Hỷ Thần: ${detail.hyThanDirection} · Tài Thần: ${detail.taiThanDirection}'),
                const SizedBox(height: 8),
                const Text('Giờ Hoàng Đạo:', style: TextStyle(fontWeight: FontWeight.w700)),
                const SizedBox(height: 6),
                Wrap(
                  spacing: 6,
                  runSpacing: 6,
                  children: detail.auspiciousHours
                      .map(
                        (h) => Container(
                          padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 5),
                          decoration: BoxDecoration(
                            color: cs.surfaceContainerHighest,
                            borderRadius: BorderRadius.circular(10),
                          ),
                          child: Text(h, style: const TextStyle(fontSize: 12)),
                        ),
                      )
                      .toList(),
                ),
              ],
            ),
          ),
        ),
        const SizedBox(height: 16),
        Row(
          mainAxisAlignment: MainAxisAlignment.spaceBetween,
          children: [
            Text(
              'Ghi chú & Nhắc lịch (${dayNotes.length})',
              style: Theme.of(context).textTheme.titleMedium?.copyWith(fontWeight: FontWeight.w700),
            ),
            FilledButton.tonalIcon(
              onPressed: _addNoteDialog,
              icon: const Icon(Icons.add),
              label: const Text('Thêm ghi chú'),
            ),
          ],
        ),
        const SizedBox(height: 8),
        if (dayNotes.isEmpty)
          Card(
            elevation: 0,
            color: cs.surfaceContainerLow,
            child: const Padding(
              padding: EdgeInsets.all(16),
              child: Text('Chưa có ghi chú nào cho ngày này.'),
            ),
          )
        else
          ...dayNotes.map(
            (n) => Card(
              elevation: 0,
              color: cs.surfaceContainerLow,
              child: ListTile(
                leading: Icon(
                  n.reminderEnabled ? Icons.notifications_active : Icons.note_outlined,
                  color: cs.primary,
                ),
                title: Text(n.title, style: const TextStyle(fontWeight: FontWeight.w700)),
                subtitle: Column(
                  crossAxisAlignment: CrossAxisAlignment.start,
                  children: [
                    if (n.detail.isNotEmpty) Text(n.detail),
                    if (n.reminderEnabled && n.reminderHour != null)
                      Text(
                        'Nhắc lúc ${n.reminderHour!.toString().padLeft(2, '0')}:${(n.reminderMinute ?? 0).toString().padLeft(2, '0')} (tự khôi phục sau reboot)',
                        style: TextStyle(fontSize: 12, color: cs.primary),
                      ),
                  ],
                ),
                trailing: IconButton(
                  icon: const Icon(Icons.delete_outline),
                  onPressed: () async {
                    final updated = await widget.notesService.deleteNote(n.id);
                    if (mounted) setState(() => _notes = updated);
                  },
                ),
              ),
            ),
          ),
      ],
    );
  }

  Widget _detailRow(String label, String value) {
    return Padding(
      padding: const EdgeInsets.only(bottom: 6),
      child: Row(
        crossAxisAlignment: CrossAxisAlignment.start,
        children: [
          SizedBox(
            width: 115,
            child: Text(label, style: const TextStyle(fontWeight: FontWeight.w700)),
          ),
          Expanded(child: Text(value)),
        ],
      ),
    );
  }
}
