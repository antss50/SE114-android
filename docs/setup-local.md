# Chạy FE trên máy

Các bước cài JDK, Android SDK và Node.js nằm trong [README FE](../README.md#chạy-trên-máy). Cài và khởi động backend theo [hướng dẫn local của SE114-Backend](https://github.com/baotrinh9707-coder/SE114-Backend/blob/main/docs/setup-local.md).

## Kết nối Android với backend

| Thiết bị | Địa chỉ backend |
| --- | --- |
| Máy ảo Android Studio | `http://10.0.2.2:8080/` mặc định trên bản debug |
| Điện thoại thật | IP hoặc tên miền backend mà điện thoại truy cập được, ví dụ `http://192.168.1.20:8080/` |

Nếu cần đổi địa chỉ, thêm `API_BASE_URL=http://192.168.1.20:8080/` vào `local.properties` rồi build lại. Bản debug lấy địa chỉ WebSocket từ cùng cấu hình này. Khi thử ảnh trên thiết bị, trỏ `MINIO_PUBLIC_ENDPOINT` ở backend tới địa chỉ MinIO mà thiết bị truy cập được.

## Admin Web

Chạy [Admin Web](../admin-web/README.md#run-locally) sau khi backend đã sẵn sàng. Cấu hình backend để cho phép origin `http://localhost:5173` và thiết lập [tài khoản quản trị cùng TOTP](https://github.com/baotrinh9707-coder/SE114-Backend/blob/main/docs/setup-local.md#11-admin-console-second-factor-fr-ad-01-nfr-30).

## Tài liệu backend

- [RabbitMQ, WebSocket và Firebase Cloud Messaging](https://github.com/baotrinh9707-coder/SE114-Backend/blob/main/docs/setup-local.md#9-rabbitmq-chat-relay-and-firebase-push)
- [Thanh toán sandbox và VietQR](https://github.com/baotrinh9707-coder/SE114-Backend/blob/main/docs/setup-local.md#10-payment-account-number-key-vnpay-sandbox-local-callbacks)
- [Demo hai tài khoản](https://github.com/baotrinh9707-coder/SE114-Backend/blob/main/docs/demo/demo-guide.md)
