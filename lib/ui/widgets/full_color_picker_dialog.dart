import 'package:flutter/material.dart';

class FullColorPickerDialog extends StatefulWidget {
  final String title;
  final Color initialColor;

  const FullColorPickerDialog({
    super.key,
    required this.title,
    required this.initialColor,
  });

  static Future<Color?> show(
    BuildContext context, {
    required String title,
    required Color initialColor,
  }) {
    return showDialog<Color>(
      context: context,
      builder: (_) => FullColorPickerDialog(
        title: title,
        initialColor: initialColor,
      ),
    );
  }

  @override
  State<FullColorPickerDialog> createState() => _FullColorPickerDialogState();
}

class _FullColorPickerDialogState extends State<FullColorPickerDialog> {
  late HSVColor _hsv;
  late TextEditingController _hexCtrl;

  @override
  void initState() {
    super.initState();
    _hsv = HSVColor.fromColor(widget.initialColor);
    _hexCtrl = TextEditingController(text: _toHex(_hsv.toColor()));
  }

  @override
  void dispose() {
    _hexCtrl.dispose();
    super.dispose();
  }

  String _toHex(Color c) {
    final rgb = c.toARGB32() & 0xFFFFFF;
    return rgb.toRadixString(16).padLeft(6, '0').toUpperCase();
  }

  void _updateHsv(HSVColor next) {
    setState(() {
      _hsv = next;
      _hexCtrl.text = _toHex(next.toColor());
    });
  }

  void _onHexSubmitted(String raw) {
    final cleaned = raw.trim().replaceAll('#', '');
    if (cleaned.length == 6) {
      final parsed = int.tryParse(cleaned, radix: 16);
      if (parsed != null) {
        _updateHsv(HSVColor.fromColor(Color(0xFF000000 | parsed)));
      }
    }
  }

  @override
  Widget build(BuildContext context) {
    final currentColor = _hsv.toColor();
    return AlertDialog(
      title: Text(widget.title, style: const TextStyle(fontWeight: FontWeight.w700)),
      content: SizedBox(
        width: 300,
        child: Column(
          mainAxisSize: MainAxisSize.min,
          children: [
            // Bảng chọn Saturation x Value (triệu sắc độ)
            LayoutBuilder(
              builder: (context, constraints) {
                final boxW = constraints.maxWidth;
                const boxH = 190.0;
                return GestureDetector(
                  onPanDown: (d) => _pickSv(d.localPosition, boxW, boxH),
                  onPanUpdate: (d) => _pickSv(d.localPosition, boxW, boxH),
                  child: ClipRRect(
                    borderRadius: BorderRadius.circular(14),
                    child: SizedBox(
                      width: boxW,
                      height: boxH,
                      child: Stack(
                        children: [
                          CustomPaint(
                            size: Size(boxW, boxH),
                            painter: _SvPalettePainter(hue: _hsv.hue),
                          ),
                          Positioned(
                            left: (_hsv.saturation * boxW - 10).clamp(0, boxW - 20),
                            top: ((1 - _hsv.value) * boxH - 10).clamp(0, boxH - 20),
                            child: Container(
                              width: 20,
                              height: 20,
                              decoration: BoxDecoration(
                                shape: BoxShape.circle,
                                color: currentColor,
                                border: Border.all(color: Colors.white, width: 2.5),
                                boxShadow: const [
                                  BoxShadow(color: Colors.black38, blurRadius: 4),
                                ],
                              ),
                            ),
                          ),
                        ],
                      ),
                    ),
                  ),
                );
              },
            ),
            const SizedBox(height: 14),
            // Thanh Hue cầu vồng 0..360°
            LayoutBuilder(
              builder: (context, constraints) {
                final barW = constraints.maxWidth;
                const barH = 26.0;
                return GestureDetector(
                  onPanDown: (d) => _pickHue(d.localPosition.dx, barW),
                  onPanUpdate: (d) => _pickHue(d.localPosition.dx, barW),
                  child: ClipRRect(
                    borderRadius: BorderRadius.circular(13),
                    child: SizedBox(
                      width: barW,
                      height: barH,
                      child: Stack(
                        alignment: Alignment.centerLeft,
                        children: [
                          CustomPaint(
                            size: Size(barW, barH),
                            painter: _HueBarPainter(),
                          ),
                          Positioned(
                            left: ((_hsv.hue / 360.0) * barW - 10).clamp(0, barW - 20),
                            child: Container(
                              width: 20,
                              height: 20,
                              decoration: BoxDecoration(
                                shape: BoxShape.circle,
                                color: HSVColor.fromAHSV(1, _hsv.hue, 1, 1).toColor(),
                                border: Border.all(color: Colors.white, width: 2.5),
                                boxShadow: const [
                                  BoxShadow(color: Colors.black38, blurRadius: 3),
                                ],
                              ),
                            ),
                          ),
                        ],
                      ),
                    ),
                  ),
                );
              },
            ),
            const SizedBox(height: 14),
            Row(
              children: [
                Container(
                  width: 44,
                  height: 44,
                  decoration: BoxDecoration(
                    color: currentColor,
                    borderRadius: BorderRadius.circular(12),
                    border: Border.all(color: Colors.grey.withValues(alpha: 0.4)),
                  ),
                ),
                const SizedBox(width: 12),
                Expanded(
                  child: TextField(
                    controller: _hexCtrl,
                    decoration: InputDecoration(
                      prefixText: '#',
                      labelText: 'Mã màu HEX',
                      isDense: true,
                      border: OutlineInputBorder(
                        borderRadius: BorderRadius.circular(12),
                      ),
                    ),
                    onChanged: _onHexSubmitted,
                    onSubmitted: _onHexSubmitted,
                  ),
                ),
              ],
            ),
          ],
        ),
      ),
      actions: [
        TextButton(
          onPressed: () => Navigator.of(context).pop(),
          child: const Text('Hủy'),
        ),
        FilledButton(
          onPressed: () => Navigator.of(context).pop(currentColor),
          child: const Text('Chọn màu'),
        ),
      ],
    );
  }

  void _pickSv(Offset pos, double w, double h) {
    final s = (pos.dx / w).clamp(0.0, 1.0);
    final v = 1.0 - (pos.dy / h).clamp(0.0, 1.0);
    _updateHsv(_hsv.withSaturation(s).withValue(v));
  }

  void _pickHue(double dx, double w) {
    final hue = ((dx / w).clamp(0.0, 1.0)) * 360.0;
    _updateHsv(_hsv.withHue(hue));
  }
}

class _SvPalettePainter extends CustomPainter {
  final double hue;
  const _SvPalettePainter({required this.hue});

  @override
  void paint(Canvas canvas, Size size) {
    final rect = Offset.zero & size;
    final pureHue = HSVColor.fromAHSV(1, hue, 1, 1).toColor();

    final satShader = LinearGradient(
      colors: [Colors.white, pureHue],
    ).createShader(rect);
    canvas.drawRect(rect, Paint()..shader = satShader);

    final valShader = const LinearGradient(
      begin: Alignment.topCenter,
      end: Alignment.bottomCenter,
      colors: [Colors.transparent, Colors.black],
    ).createShader(rect);
    canvas.drawRect(rect, Paint()..shader = valShader);
  }

  @override
  bool shouldRepaint(covariant _SvPalettePainter old) => old.hue != hue;
}

class _HueBarPainter extends CustomPainter {
  @override
  void paint(Canvas canvas, Size size) {
    final rect = Offset.zero & size;
    const colors = [
      Color(0xFFFF0000),
      Color(0xFFFFFF00),
      Color(0xFF00FF00),
      Color(0xFF00FFFF),
      Color(0xFF0000FF),
      Color(0xFFFF00FF),
      Color(0xFFFF0000),
    ];
    final shader = const LinearGradient(colors: colors).createShader(rect);
    canvas.drawRect(rect, Paint()..shader = shader);
  }

  @override
  bool shouldRepaint(covariant CustomPainter oldDelegate) => false;
}
