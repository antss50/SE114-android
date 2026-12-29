# Cấu hình frontend

## Android

| Cấu hình | Tệp | Giá trị hoặc mục đích |
| --- | --- | --- |
| `sdk.dir` | `local.properties` | Thư mục Android SDK. Android Studio điền khi mở project. |
| `API_BASE_URL` | `local.properties` | Địa chỉ backend cho bản debug. Mặc định `http://10.0.2.2:8080/` trên máy ảo. |
| Firebase | `app/google-services.json` | Cấu hình FCM tùy chọn. Dùng [tệp mẫu của app](../app/google-services.json.example) để xem cấu trúc. |

## Admin Web

Sao chép [`admin-web/.env.example`](../admin-web/.env.example) sang `admin-web/.env`.

| Biến | Giá trị trong tệp mẫu | Mục đích |
| --- | --- | --- |
| `VITE_API_BASE_URL` | `http://localhost:8080` | Origin của backend. Client tự thêm `/api/v1`. |
| `VITE_APP_ENV` | `LOCAL` | Nhãn môi trường. Dùng `LOCAL`, `STAGING` hoặc `PRODUCTION`. |
| `VITE_IDLE_TIMEOUT_MINUTES` | `30` | Hạn không hoạt động của phiên quản trị. Đồng bộ với `ADMIN_IDLE_TIMEOUT` ở backend. |

Đặt `ADMIN_EMAIL`, `ADMIN_PASSWORD`, `ADMIN_TOTP_AES_KEY`, `CORS_ALLOWED_ORIGINS` và các biến hạ tầng trong môi trường server. Xem [cấu hình của SE114-Backend](https://github.com/baotrinh9707-coder/SE114-Backend/blob/main/docs/env-config.md).
