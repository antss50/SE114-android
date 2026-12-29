# Nearby Frontend

Nearby là ứng dụng mua bán đồ cũ quanh các khu vực đã xác minh. Repo này chứa ứng dụng **Android** cho người mua và người bán, cùng **Admin Web** cho nhân viên xử lý báo cáo, khiếu nại và thanh toán. Cả hai kết nối tới [SE114-Backend](https://github.com/baotrinh9707-coder/SE114-Backend).

## Cấu trúc thư mục

```text
SE114-android/
├── README.md                              # Cách chạy và kiểm thử hai ứng dụng
├── app/                                   # Android, Kotlin và Jetpack Compose
│   ├── build.gradle.kts                    # Cấu hình build Android
│   └── src/
│       ├── main/
│       │   ├── java/vn/edu/uit/nearby/
│       │   │   ├── core/                  # Mạng, lưu trữ và thành phần UI dùng chung
│       │   │   ├── data/                  # API, DTO và repository
│       │   │   ├── di/                    # Cấu hình Hilt
│       │   │   ├── domain/                # Mô hình, use case và hợp đồng repository
│       │   │   ├── fcm/                   # Thông báo Firebase
│       │   │   └── ui/                    # Màn hình Compose và điều hướng
│       │   ├── openapi/                   # Đặc tả API dùng khi sinh client Android
│       │   └── res/                       # Tài nguyên Android
│       ├── debug/                         # Cấu hình riêng cho bản debug
│       ├── test/                          # Unit test Android
│       └── androidTest/                   # Test chạy trên máy thật hoặc máy ảo
├── admin-web/                             # React, TypeScript và Vite
│   ├── README.md                          # Đăng nhập, cấu hình và triển khai
│   ├── package.json                       # Thư viện và lệnh npm
│   ├── public/                            # Tài nguyên tĩnh
│   └── src/
│       ├── api/                           # HTTP client và kiểu dữ liệu API
│       ├── app/                           # Router và khung giao diện quản trị
│       ├── auth/                          # Phiên đăng nhập và phân quyền
│       ├── components/                    # Thành phần UI dùng chung
│       ├── features/                      # Dashboard, báo cáo, khiếu nại và tài chính
│       ├── i18n/                          # Nội dung tiếng Việt
│       └── test/                          # Unit test và test luồng màn hình
├── docs/
│   ├── api/                               # Đặc tả REST, STOMP và OpenAPI
│   ├── design/                            # Thiết kế và ảnh tham chiếu
│   ├── plans/                             # Kế hoạch triển khai từng tính năng
│   ├── postman/                           # Bộ request kiểm thử API
│   └── qa/                                # Kịch bản kiểm thử thủ công
├── gradle/                                # Gradle Wrapper, JDK và phiên bản thư viện
└── .github/workflows/                     # CI cho Android và Admin Web
```

## Chạy trên máy

### Backend

Khởi động backend theo [README của SE114-Backend](https://github.com/baotrinh9707-coder/SE114-Backend#quick-start). Kiểm tra [trạng thái backend](http://localhost:8080/actuator/health) trước khi mở Android hoặc Admin Web.

### Android

1. Mở repo bằng Android Studio với **JDK 25** và **Android SDK 37**. App chạy từ Android 8.0 (API 26).
2. Chọn cấu hình `app` và chạy bản `debug`. Máy ảo Android dùng `http://10.0.2.2:8080/` để truy cập backend trên máy tính.
3. Khi chạy trên điện thoại thật, đặt `API_BASE_URL` trong `local.properties` thành địa chỉ backend mà điện thoại truy cập được. Xem [cách kết nối và tải ảnh](docs/setup-local.md).

### Admin Web

Dùng **Node.js 22.12 trở lên**. Chạy các lệnh sau bằng PowerShell.

```powershell
cd admin-web
npm ci
Copy-Item .env.example .env
npm run dev
```

Mở [Admin Web](http://localhost:5173). Thiết lập tài khoản quản trị và TOTP ở backend trước khi đăng nhập. Xem [hướng dẫn Admin Web](admin-web/README.md) và [các biến môi trường FE](docs/env-config.md).

## Kiểm thử

**Android** · Kiểm tra APK debug, unit test và lint ở thư mục gốc.

```powershell
.\gradlew.bat :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
```

Trên macOS hoặc Linux, dùng `./gradlew`. APK nằm ở `app/build/outputs/apk/debug/app-debug.apk`.

**Admin Web** · Chạy trong `admin-web/` sau khi cài dependencies.

```sh
npm run lint
npm test
npm run build
```

Xem [CI của FE](docs/setup-ci.md) và [kịch bản kiểm thử giao dịch](docs/qa/w07-w12-transactions.md).
