# PML Widget (Android APK)

Ứng dụng Home Screen Widget cho Android — **hoàn toàn miễn phí, không cần key kích hoạt**, tối ưu nhẹ RAM & tiết kiệm pin tối đa.

## Tải file APK trực tiếp cho Android
* **Hầu hết điện thoại Android đời mới (64-bit / ARM64 — khuyên dùng):**  
  👉 **[Tải PML Widget v1.0.17 ARM64 (21.9 MB)](https://github.com/luanpm2000/pml-widget/raw/main/downloads/pml-widget-v1.0.17-arm64.apk)**
* **Máy Android đời cũ (32-bit):**  
  👉 **[Tải PML Widget v1.0.17 ARM32 (19.4 MB)](https://github.com/luanpm2000/pml-widget/raw/main/downloads/pml-widget-v1.0.17-armeabi-v7a.apk)**

*(Trên điện thoại Android, chỉ cần bấm vào link bản 64-bit để tải về máy và mở để cài đặt).*

## Tính năng & Tối ưu
- **8 kiểu bố cục Widget**: Thông số hệ thống, Bento Đa khối, Viên thuốc Pill, Tối giản Zen, Cổ điển, Đơn giản, Kết hợp, Đồng hồ lật HTC.
- **Tự động lấy màu nền máy**: Xem trước widget ngay trên bảng màu trích xuất từ hình nền đang sử dụng trên điện thoại (không cần quyền bộ nhớ).
- **3 diện mạo**: Chuẩn sáng, Chuẩn tối, và **Liquid Glass** (kính lỏng tuỳ chỉnh độ trong suốt 0–100%, bo góc 8–36dp, bảng màu tự do HSV/HEX).
- **Lịch Âm Dương Việt Nam (múi giờ UTC+7)**: Thuật toán thiên văn Hồ Ngọc Đức chạy offline 100%, Can Chi ngày/tháng/năm, Giờ Hoàng Đạo, Ngày Hoàng Đạo/Hắc Đạo, 12 Trực, Hướng xuất hành, Ngày lễ Việt Nam, và **Ghi chú + Nhắc lịch thông báo**.
- **Thời tiết miễn phí (Open-Meteo API)**: Không cần API key, hỗ trợ định vị thô không tốn GPS hoặc chọn thủ công tỉnh/thành phố, dự báo theo giờ & 7 ngày.
- **Số liệu hệ thống & tiết kiệm pin tối đa**: Pin, nhiệt độ máy (°C), RAM, bộ nhớ trống; loại bỏ WorkManager/Play Services/GPS ngầm, tự bỏ qua cập nhật khi tắt màn hình và cache Bitmap bằng `LruCache`.

## Build file APK trên Windows
```bash
flutter build apk --release --split-per-abi
```
File APK đầu ra nằm tại `build/app/outputs/flutter-apk/`.
