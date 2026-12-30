# CI của frontend

[Workflow CI](../.github/workflows/ci.yml) chạy khi push vào `main`, `dev` hoặc khi có PR vào một trong hai nhánh đó. Bạn cũng có thể chạy workflow từ tab **Actions**.

| Job | Công cụ | Kiểm tra |
| --- | --- | --- |
| Android | JDK 25 và Gradle Wrapper | `:app:assembleDebug`, `:app:testDebugUnitTest`, `:app:lintDebug` |
| Admin Web | Node.js 22 và npm | `npm ci`, `npm run lint`, `npm test`, `npm run build` |

Khi job Android lỗi, CI tải báo cáo từ `app/build/reports/` lên artifact `android-reports`. Dùng [các lệnh trong README](../README.md#kiểm-thử) để kiểm tra lại trên máy. CI, Testcontainers và coverage cho server được mô tả trong [hướng dẫn CI của SE114-Backend](https://github.com/baotrinh9707-coder/SE114-Backend/blob/main/docs/setup-ci.md).
