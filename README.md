# PML Widget (Android Kotlin thuần · Siêu nhẹ 689 KB)

Ứng dụng Home Screen Widget cho Android viết bằng **Android Kotlin thuần 100%** (bỏ hoàn toàn engine đa nền tảng), **dung lượng chỉ ~689 KB (0.67 MB)**, hoàn toàn miễn phí và tối ưu RAM/pin tối đa.

## Tải file APK trực tiếp cho Android
* **Bản chuẩn cho mọi máy Android 8.0+ (32-bit & 64-bit):**  
  👉 **[Tải PML Widget v1.0.28 APK (689 KB)](https://github.com/luanpm2000/pml-widget/raw/main/downloads/pml-widget-v1.0.28.apk)**

## Tính năng & Tối ưu
- **17 kiểu bố cục Widget + Icon Lịch 1×1**: Lịch Tháng 7×6 Âm Dương, Lịch Tổng hợp (tờ lịch đỏ + bản đồ VN + 3 buổi thời tiết), Đếm ngược sự kiện, 4 mẫu Đồng hồ Kim (`AnalogClock`), Theo giờ Pro, Lịch Vạn Niên, Thông số máy, Bento iOS, Viên thuốc Pill, Tối giản Zen, Đồng hồ lật HTC, Cổ điển, Đơn giản, Kết hợp.
- **Tự động lấy màu nền máy**: Xem trước widget trực tiếp trên bảng màu trích xuất từ hình nền đang sử dụng trên điện thoại (không cần quyền bộ nhớ).
- **3 diện mạo**: Chuẩn sáng, Chuẩn tối, và **Liquid Glass** (kính lỏng tuỳ chỉnh độ trong suốt 0–100%, bo góc 8–36dp, bảng màu tự do HSV/HEX).
- **Lịch Âm Dương Việt Nam (múi giờ UTC+7)**: Thuật toán thiên văn Hồ Ngọc Đức chạy offline 100%, Can Chi ngày/tháng/năm/giờ, Giờ Hoàng Đạo, Ngày Hoàng Đạo/Hắc Đạo, 12 Trực, Hướng xuất hành, Ngày lễ Việt Nam, và **Ghi chú + Nhắc lịch thông báo**.
- **Thời tiết miễn phí (Open-Meteo API)**: Không cần API key, tự động lấy vị trí theo máy, dự báo theo giờ & 7 ngày.
- **Siêu nhẹ RAM & Pin**: Chỉ dùng Android SDK thuần (`0` thư viện `.so`), `Code` memory chỉ ~1.1 MB khi mở app, đồng hồ dùng `TextClock` hệ thống, tự dừng tick khi tắt màn hình và cache Bitmap bằng `LruCache`.

## Build file APK bằng Gradle
```bash
cd android
./gradlew assembleRelease
```
File APK đầu ra nằm tại `android/app/build/outputs/apk/release/app-release.apk`.
