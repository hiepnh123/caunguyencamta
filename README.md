# Ứng dụng Android: Cầu Nguyện & Cảm Tạ

Mã nguồn Android Studio (Kotlin) cho ứng dụng lên lịch cầu nguyện và viết nhật ký cảm tạ hàng ngày.

## Tính năng chính
- **Lịch cầu nguyện tự chỉnh** (mặc định: **10:00**, **14:30**, **22:30**). Đã bỏ phần tự chuyển mùa hè / mùa đông theo yêu cầu.
- **Chọn 1 file âm thanh chung** từ bộ nhớ điện thoại (MP3, WAV, M4A...) để phát khi đến giờ nhắc.
- **Nhật ký cảm tạ hàng ngày** có lưu lịch sử, tìm kiếm, đếm chuỗi ngày (streak) và xuất sao lưu JSON.
- **Báo thức chính xác (`AlarmManager`)** và tự đặt lại lịch sau khi khởi động lại máy (`BootReceiver`).

## Cách xuất file APK bằng Android Studio
1. Mở **Android Studio** -> chọn **Open** -> chọn thư mục `PrayerGratitudeApp`.
2. Đợi Android Studio đồng bộ Gradle (cần kết nối mạng lần đầu).
3. Vào menu **Build** -> **Build Bundle(s) / APK(s)** -> **Build APK(s)**.
4. Sau khi build xong, file APK sẽ nằm tại:
   `app/build/outputs/apk/debug/app-debug.apk`
5. Chép file `app-debug.apk` vào điện thoại Android và cài đặt.
