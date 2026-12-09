import 'package:flutter_test/flutter_test.dart';
import 'package:pml_widget/main.dart';

void main() {
  testWidgets('PmlWidgetApp renders navigation destinations', (WidgetTester tester) async {
    await tester.pumpWidget(const PmlWidgetApp());
    await tester.pump();

    expect(find.text('Widget'), findsOneWidget);
    expect(find.text('Thời tiết'), findsOneWidget);
    expect(find.text('Lịch Việt'), findsOneWidget);
    expect(find.text('Hệ thống'), findsOneWidget);
  });
}
