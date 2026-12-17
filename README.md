# FinMate – Trợ lý tài chính cá nhân

Ứng dụng Android quản lý tài chính cá nhân được xây dựng bằng Kotlin, XML Layout và Room Database (SQLite).

## Mở project

1. Giải nén thư mục `FinMate`.
2. Trên Windows, mở Terminal tại thư mục project và chạy `gradlew.bat wrapper` một lần. Script sẽ tải Gradle 8.13, sau đó tạo Gradle Wrapper chuẩn cho project. Trên macOS/Linux, chạy `./gradlew wrapper`.
3. Mở Android Studio và chọn **Open** rồi chọn thư mục `FinMate` (thư mục có `settings.gradle.kts`).
4. Cài Android SDK Platform 36 và sử dụng JDK 17 nếu Android Studio yêu cầu.
5. Chờ Gradle Sync hoàn tất, sau đó chạy cấu hình `app` trên máy ảo hoặc thiết bị Android.

Project sử dụng Gradle Kotlin DSL. Lần đầu tải Gradle và đồng bộ thư viện cần kết nối Internet.

## Chức năng hiện có

- Tổng quan: tổng số dư, thu nhập/chi tiêu trong tháng, giao dịch gần đây và danh sách ví.
- Giao dịch: tạo, chỉnh sửa, xóa, tìm kiếm và lọc theo thu nhập/chi tiêu.
- Ví tiền: tạo, chỉnh sửa và xóa ví; số dư được tính tự động từ số dư ban đầu và các giao dịch.
- Danh mục: danh mục thu nhập/chi tiêu mặc định và khả năng thêm, sửa, xóa.
- Ngân sách: thiết lập hạn mức theo danh mục cho tháng hiện tại và theo dõi tiến độ.
- Mục tiêu tiết kiệm: tạo mục tiêu, ghi nhận số tiền đã tiết kiệm và xem tiến độ.
- Nợ và cho vay: theo dõi khoản cần trả/khoản cần thu hồi và cập nhật số tiền còn lại.
- Báo cáo: tổng hợp thu nhập, chi tiêu, dòng tiền ròng và chi tiêu theo danh mục trong tháng.
- Hồ sơ: lưu tên hiển thị trên thiết bị.
- Sao lưu: xuất ví, danh mục, giao dịch, ngân sách, mục tiêu và khoản nợ thành tệp JSON thông qua trình chọn vị trí lưu của Android.

## Công nghệ

- Kotlin
- Android Views + XML Layout
- Room 2.8.5 / SQLite
- Kotlin Coroutines
- Material Components for Android

## Cấu trúc chính

```text
FinMate/
├── app/
│   └── src/main/
│       ├── java/com/example/finmate/
│       │   ├── MainActivity.kt
│       │   └── data/
│       │       ├── Entities.kt
│       │       ├── FinanceDao.kt
│       │       └── FinMateDatabase.kt
│       ├── res/
│       └── AndroidManifest.xml
├── build.gradle.kts
├── settings.gradle.kts
└── gradle.properties
```

## Ghi chú

- Package name: `com.example.finmate`.
- Database được lưu cục bộ trên thiết bị với tên `finmate_database`.
- Các dữ liệu ví/giao dịch/ngân sách/mục tiêu/nợ được lưu trong Room. Tên hiển thị được lưu bằng SharedPreferences.
- Bản sao lưu hiện hỗ trợ **xuất JSON**; chức năng nhập/khôi phục từ tệp sao lưu chưa được triển khai.
- Đây là phiên bản nền tảng phục vụ đồ án học tập. Các giao dịch mẫu không được tự động tạo; ứng dụng bắt đầu với một ví tiền mặt có số dư 0 và các danh mục mặc định.
