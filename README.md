# PML Widget (Android APK & sẵn sàng cho iOS)

Ứng dụng Home Screen Widget cho Android — **hoàn toàn miễn phí, không cần key kích hoạt**, đóng gói sẵn file `.apk` và chia sẻ code lõi Flutter để mở rộng sang iOS.

## Tải file APK trực tiếp cho Android
* **Hầu hết điện thoại Android đời mới (64-bit / ARM64 — khuyên dùng):**  
  👉 **[Tải PML Widget v1.0.10 ARM64 (24.0 MB)](https://github.com/luanpm2000/pml-widget/raw/main/downloads/pml-widget-v1.0.10-arm64.apk)**
* **Máy Android đời cũ (32-bit):**  
  👉 **[Tải PML Widget v1.0.10 ARM32 (21.6 MB)](https://github.com/luanpm2000/pml-widget/raw/main/downloads/pml-widget-v1.0.10-armeabi-v7a.apk)**

*(Trên điện thoại Android, chỉ cần bấm vào link bản 64-bit để tải về máy và mở để cài đặt).*

## Tính năng đã tích hợp
- **5 kiểu bố cục Widget**: Thông số hệ thống, Cổ điển, Đơn giản, Kết hợp, HTC Pro (đồng hồ lật).
- **3 diện mạo**: Chuẩn sáng, Chuẩn tối, và **Liquid Glass** (kính lỏng tuỳ chỉnh độ trong suốt 0–100%, bo góc 8–36dp, màu nền/chữ tuỳ chỉnh).
- **Lịch Âm Dương Việt Nam (múi giờ UTC+7)**: Thuật toán thiên văn Hồ Ngọc Đức chạy offline 100%, Can Chi ngày/tháng/năm, Giờ Hoàng Đạo, Ngày Hoàng Đạo/Hắc Đạo, 12 Trực, Hướng xuất hành, Ngày lễ Việt Nam, và **Ghi chú + Nhắc lịch thông báo** (tự khôi phục sau khởi động lại máy trên Android).
- **Thời tiết miễn phí (Open-Meteo API)**: Không cần API key, hỗ trợ định vị GPS + mạng hoặc chọn thủ công tỉnh/thành phố, dự báo theo giờ & 7 ngày.
- **Số liệu hệ thống realtime (Android)**: Pin + trạng thái sạc, nhiệt độ máy (°C), RAM đang dùng/tổng, bộ nhớ trống, cập nhật qua dịch vụ nền im lặng.

## Build file APK trên Windows
```bash
flutter build apk --release
```
File APK đầu ra nằm tại `build/app/outputs/flutter-apk/app-release.apk`.

## Mang sang iOS (trên máy Mac / Xcode)
Toàn bộ phần app Flutter (UI tuỳ chỉnh, Lịch Việt, Thời tiết, Ghi chú) chạy trực tiếp trên iOS. Trên máy Mac:
1. Chạy `flutter build ios` hoặc mở `ios/Runner.xcworkspace` bằng Xcode.
2. Thêm **Widget Extension** (`File -> New -> Target -> Widget Extension`) tên `PmlHomeWidget`.
3. Bật **App Groups** (`group.vn.pml.widget`) cho cả target `Runner` và `PmlHomeWidget`.
4. Tham khảo file mẫu tại `ios/WidgetExtensionTemplate/PmlHomeWidget.swift`.
*(Lưu ý: Do giới hạn bảo mật của iOS, Widget trên iOS sẽ hiển thị đồng hồ, lịch âm dương, thời tiết và pin/bộ nhớ được Apple cấp phép; thông số nhiệt độ máy và RAM chi tiết chỉ khả dụng trên Android).*
