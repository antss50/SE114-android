# Kế hoạch hoàn thiện Nearby (Android + admin web)

Ngày lập: 27/12/2026. Mốc so sánh:

| Repo | Nhánh | Commit |
|---|---|---|
| Backend `SE114-Introduction-to-Mobile-Applications` | `origin/main` | `66d656e` |
| `SE114-android` (gồm `app/` và `admin-web/`) | `origin/dev` | `4204725` |

Cỡ việc: S (một phiên nhỏ), M (một nhánh/PR), L (nên tách nhiều PR).

## 1. Hiện trạng

| Phần | Độ phủ API | Kiểm chứng ngày 27/12/2026 |
|---|---|---|
| Backend | 100 % (là bên cung cấp) | Chỉ đọc mã và tài liệu, chưa chạy lại test |
| Android | 74/125 endpoint dành cho người dùng (59 %) | `assembleDebug` đạt, 83/83 unit test đạt, lint 0 lỗi |
| Admin web | 47/47 endpoint admin, đủ 11 trang | typecheck, lint, build đạt; 78 test, có test chập chờn (mục 3, việc 0.2) |

Độ phủ API chỉ đếm endpoint được gọi trong mã, không chứng minh từng luồng chạy đúng. Chưa chạy app hay admin web với backend thật trong lần rà soát này.

### Android theo màn hình

| Màn | Trạng thái | Còn thiếu |
|---|---|---|
| A01–A05 Đăng nhập, đăng ký, quên mật khẩu | Xong | |
| A06–A09 Bảng tin, tìm kiếm, bản đồ | Gần xong | Khách không chọn được khu vực: không có GPS thì app luôn dùng một tọa độ cố định gần UIT |
| A10 Chi tiết tin | Gần xong | Nút nhắn tin chỉ báo "đang được phát triển"; không có Báo cáo |
| A11 Hồ sơ công khai | Một phần | Không có danh sách đánh giá, không có Báo cáo |
| A12–A15 Đăng/sửa tin, tin của tôi, yêu thích | Xong | Số tin trên Hồ sơ đang ghi cứng "0" (đã có bản sửa, chưa vào `dev`) |
| A17, A18, A13 Danh sách chat, chat, chia sẻ điểm hẹn | **Chưa có** | Toàn bộ. `StompClientManager` có sẵn nhưng không nơi nào gọi `connect`, chưa gửi token |
| A19–A22 Đề nghị, lịch hẹn, check-in, hoàn tất | Xong luồng chính | Báo vắng mặt, hủy riêng lịch hẹn, giữ chỗ/đánh dấu đã bán cho người mua, từ chối giao dịch đánh dấu bán |
| A23–A25 Thanh toán, tài khoản nhận tiền, lịch sử | **Chưa có** | Toàn bộ |
| A26 Đánh giá | Gần xong | Sửa đánh giá khi còn PENDING |
| A27, A28 Khu vực | Xong | |
| A29, A30 Thông báo, cài đặt thông báo | **Chưa có** | Toàn bộ. FCM token không được gửi lên backend |
| A31–A33 Hồ sơ, cài đặt | Gần xong | "Điều cần cải thiện" (`GET /users/me/reputation`) |
| A34, A35 Báo cáo, khiếu nại | Có (giai đoạn 3) | Chưa thử với backend thật |
| A36 Thông báo xử phạt | Có (giai đoạn 3) | Chưa thử với backend thật |

### Phạm vi đã đăng ký

Proposal (nhánh backend `docs/project-proposal`) chia rõ:

- **MVP bắt buộc:** tài khoản, tin đăng, tìm gần, xác minh khu vực, đề nghị và hẹn gặp, check-in và hoàn tất, đánh giá.
- **Mở rộng, không bắt buộc:** chat và thông báo đẩy, bản đồ và yêu thích, trang quản trị.
- **Ngoài phạm vi:** thanh toán trong app ("hai bên tự thanh toán khi gặp").

Vì vậy thanh toán xếp cuối, dù backend đã có sẵn.

## 2. Quyết định cần nhóm chốt

**D1. Hoàn tất có bắt buộc check-in không?** Proposal ghi chỉ cho hoàn tất khi check-in của cả hai bên đạt điều kiện vị trí và giờ hẹn. Backend hiện không kiểm tra: `CompletionService.confirm` cho xác nhận bất kể check-in, và `transaction-api.md` nói rõ đây là hai việc riêng.

- **Đã chốt (27/12/2026): giữ backend hiện tại, không bắt buộc check-in, và sửa mô tả trong báo cáo.**
- Lý do: GPS trong nhà hoặc giữa các tòa cao có thể sai quá 100 m, nên chặn cứng sẽ làm kẹt giao dịch thật. Backend đã có test cho hành vi này (`CheckInEdgeCaseIntegrationTests.completesWithoutBothCheckIns`).
- Đánh đổi: khác tiêu chí trong proposal, nên báo cáo phải nêu rõ thay đổi. Đoạn soạn sẵn: [report-check-in.md](report-check-in.md).

**D2. Có làm thanh toán không?** Đề xuất: không, trừ khi xong giai đoạn 0–3 và 5.

**D3. Bản admin web nào là chính?** Hai bản (`SE114-android/dev` và backend `feature/admin-web`) chỉ khác README. Đề xuất: giữ bản trong `SE114-android/dev`, không merge nhánh ở backend.

## 3. Giai đoạn

### Giai đoạn 0: Dọn nền (làm trước)

| # | Việc | Cỡ | Xong khi |
|---|---|---|---|
| 0.1 | Merge `fix/profile-my-listings` vào `dev`. PR #8 merge nhầm đích `feat/transactions` sau khi nhánh đó đã vào `dev` (PR #7). Merge thử không xung đột | S | Hồ sơ hiện đúng số tin |
| 0.2 | Sửa test chập chờn của admin web. Chạy song song với Gradle: hỏng 3/78. Chạy riêng ba lần: một lần hỏng 1, hai lần đạt hết. Ca thấy rõ là `session.test.tsx`, "ADMIN_SESSION_EXPIRED"; nghi do `findByText` hết giờ khi trang còn đang lazy-load | S | 10 lần chạy liên tiếp đều đạt |
| 0.3 | Thêm GitHub Actions cho `SE114-android` (hiện chưa có): Android build + test + lint; admin web typecheck + lint + test + build | S | PR vào `dev` có kết quả CI |
| 0.4 | Bỏ mã chết: `BackendApiService` gọi `POST /rendezvous` và `POST /devices/fcm-token`, cả hai không có trong OpenAPI. Mục "Điểm hẹn trao đổi an toàn" trên Hồ sơ mở màn demo; ẩn đi | S | Mọi lời gọi API đều có trong hợp đồng |
| 0.5 | Tách `ProfileStubScreen` (1 594 dòng), `ListingDetailScreen` (1 208 dòng); đổi tên các lớp `*Stub*` đã là màn thật | M | Không đổi hành vi, test vẫn đạt |

**Trạng thái (27/12/2026):** đã làm 0.1–0.5 trên nhánh `demo`, chưa vào `dev`.

- 0.2: nguyên nhân là trang lazy tải lâu hơn hạn chờ mặc định 1 s của Testing Library. Đã nâng hạn chờ lên 5 s.
- 0.3: workflow ở `.github/workflows/ci.yml`, chưa chạy lần nào trên GitHub. `gradlew` đã được cấp quyền thực thi trong Git, nếu không runner Linux sẽ báo `Permission denied`.
- 0.4: `RendezvousMapScreen` và `MapViewModel` từng được giữ lại cho việc 2.4 (A13). Giai đoạn 2 đã thay bằng `MeetingPlacePicker` và xóa hai file này.
- 0.5: `Home*` và `Profile*` thay cho `HomeStub*` và `ProfileStub*`.

### Giai đoạn 1: Đóng MVP

| # | Việc | API | Cỡ |
|---|---|---|---|
| 1.1 | Khách và người từ chối GPS tự chọn khu vực trên bản đồ; nhớ lựa chọn | `GET /feed`, `/search` với `lat`, `lon` (đã có) | M |
| 1.2 | Thực hiện D1: sửa mô tả check-in và hoàn tất trong báo cáo; không đổi backend | | S |
| 1.3 | Danh sách đánh giá ở hồ sơ công khai | `GET /users/{id}/reviews` | S |
| 1.4 | Sửa đánh giá PENDING; "Điều cần cải thiện" | `PATCH /reviews/{id}`, `GET /users/me/reputation` | S |
| 1.5 | Hủy riêng lịch hẹn, báo vắng mặt | `/appointments/{id}/cancel`, `/report-no-show` | S |
| 1.6 | Giữ chỗ, đánh dấu đã bán, từ chối giao dịch đánh dấu bán. Việc giữ chỗ cần người mua đã chat, nên nút đặt trong màn chat (sau 2.3) | `/transactions/reservations`, `/mark-sold`, `/{id}/deny-sale` | M |
| 1.7 | Test ViewModel cho giao dịch: hiện chỉ có 5 test hàm hiển thị, chưa có test cho `TransactionDetailViewModel` | | M |

**Xong khi:** kịch bản 9 bước trong `docs/demo/demo-guide.md` (repo backend) chạy hết bằng app trên hai máy, không cần Swagger hay Postman.

**Trạng thái (27/12/2026):** đã làm phần app của 1.1, 1.3, 1.4, 1.5, 1.7 và một phần 1.6, trên nhánh `demo`, chưa vào `dev`. Chưa chạy kịch bản 9 bước với backend thật.

- 1.1: thứ tự ưu tiên là khu vực đã xác minh, khu vực tự chọn, GPS, rồi mặc định quanh UIT. Lựa chọn chỉ lưu trên máy, làm tròn khoảng 100 m.
- 1.2: D1 đã chốt nên không còn việc code. Đã soạn đoạn mô tả trong [report-check-in.md](report-check-in.md), chưa đưa vào báo cáo.
- 1.5: bên bị báo vắng mặt thấy hạn khiếu nại; nút khiếu nại đã có từ giai đoạn 3.
- 1.6: đã có đánh dấu đã bán và từ chối bán trong màn chi tiết giao dịch. Giữ chỗ, và đánh dấu đã bán khi chưa có giao dịch, đã làm cùng giai đoạn 2 trong menu của màn chat.

### Giai đoạn 2: Chat và thông báo

| # | Việc | Luồng | Cỡ |
|---|---|---|---|
| 2.1 | Tầng dữ liệu chat qua REST: hội thoại, tin nhắn, đã đọc | FC1, FC2, FC5 | M |
| 2.2 | A17, A18 chạy được chỉ với REST; nối nút nhắn tin ở A10 | FC1, FC2 | L |
| 2.3 | STOMP: `CONNECT` kèm Bearer token, heartbeat, 5 kênh, backoff 1–30 s, làm mới token, đồng bộ `/conversations/sync`, gửi lại cùng `clientMsgId`. Thêm `WS_STOMP_URL` cho bản debug (đang trỏ `api.example.com`) | FC2, `chat-stomp.md` | L |
| 2.4 | Gửi ảnh (dùng lại `PresignedUploader`), chia sẻ điểm hẹn | FC3, FC4 | M |
| 2.5 | Thanh điều hướng đủ mục, có số chưa đọc (hiện chỉ có Khám phá và Hồ sơ) | FC5 | S |
| 2.6 | Màn thông báo A29, cài đặt A30 | FC6, FC7 | M |
| 2.7 | FCM: gửi token qua `PUT /devices/{deviceId}` sau đăng nhập và khi token đổi; mở đúng màn theo `data.deepLink`. Backend dùng dạng `app://...`, app mới nhận `nearby://` | FC8 | M |

2.7 cần nhóm tạo dự án Firebase, đặt `google-services.json` ở app và `FCM_CREDENTIALS` ở backend. Không commit hai thứ này. Chưa có Firebase thì 2.1–2.6 vẫn làm được.

**Xong khi:** hai máy nhắn tin tức thời; tắt mạng rồi bật lại không mất, không trùng tin; bấm thông báo mở đúng màn.

**Trạng thái (27/12/2026):** đã viết xong phần app của 2.1–2.7, có unit test. Chưa kiểm tra tiêu chí "Xong khi": chưa chạy với backend thật, chưa thử trên máy, chưa có dự án Firebase.

- 2.3: tin nhắn gửi qua REST, còn STOMP chỉ nhận (`messages`, `read-receipts`, `badges`). Nhờ vậy chỉ có một đường gửi, không cần kênh `acks` và `errors`. Tin chưa gửi được mã hóa và lưu trên máy, gửi lại với cùng `clientMsgId`, và bị xóa khi đăng xuất.
- 2.3: socket đóng khi app xuống nền, vì backend không gửi push cho người đang kết nối. Khi mất socket mà màn chat đang mở, app tải lại tin mỗi 10 giây.
- 2.3: `WS_STOMP_URL` của bản debug lấy theo `API_BASE_URL`. Bản release vẫn trỏ `api.example.com`, cần đặt địa chỉ thật ở giai đoạn 5.
- 2.5: bốn mục Khám phá, Trò chuyện, Thông báo, Hồ sơ. Đăng tin vẫn là nút nổi ở Khám phá.
- 2.7: cần `google-services.json` ở app và `FCM_CREDENTIALS` ở backend thì push mới chạy. Link `app://disputes/{id}` mở chi tiết khiếu nại từ giai đoạn 3.

### Giai đoạn 3: Báo cáo, khiếu nại, kháng nghị

Admin web đã có màn xử lý, nhưng app chưa có chỗ tạo dữ liệu. Giai đoạn này nối hai đầu.

| # | Việc | Luồng | Cỡ |
|---|---|---|---|
| 3.1 | Tải ảnh bằng chứng, dùng chung cho 3.2 và 3.3 | FM1 | S |
| 3.2 | A34 Báo cáo tin, người dùng, đánh giá, tin nhắn; "Báo cáo của tôi" | FM1 | M |
| 3.3 | A35 Khiếu nại giao dịch, đánh giá, vắng mặt; bổ sung bằng chứng; rút | FM2 | M |
| 3.4 | A36 Kháng nghị bằng `appealToken`; xem cảnh cáo | FM3 | S |

**Xong khi:** báo cáo từ app hiện ở admin web, xử lý xong thì app nhận kết quả. Tương tự với khiếu nại và kháng nghị.

**Trạng thái (27/12/2026):** đã viết xong phần app của 3.1–3.4, có unit test. Chưa kiểm tra tiêu chí "Xong khi": chưa chạy với backend và admin web thật, chưa thử trên máy.

- 3.2: báo cáo từ chi tiết tin, hồ sơ công khai, từng đánh giá, và nhấn giữ tin nhắn của người kia. "Báo cáo của tôi" ở Hồ sơ chỉ hiện trạng thái, vì API không trả biện pháp xử lý.
- 3.3: khiếu nại từ chi tiết giao dịch, nút "Tôi không vắng mặt", và "Đánh giá về tôi" ở Hồ sơ. Backend nhận `reasonCode` tự do, nên danh sách mã lý do do app đặt trong `ModerationUi.kt`; admin web hiện nguyên mã.
- 3.3: khiếu nại loại `PAYMENT` chưa có chỗ tạo, chờ quyết định D2. App vẫn hiển thị được loại này.
- 3.4: `appealToken` chỉ giữ trong bộ nhớ và chỉ gắn vào hai API xử phạt. Mở lại app hoặc hết 30 phút thì phải đăng nhập lại để lấy token mới.

### Giai đoạn 4: Thanh toán (tùy chọn, theo D2)

| # | Việc | Luồng | Cỡ |
|---|---|---|---|
| 4.1 | A24 Tài khoản nhận tiền | FP2 | S |
| 4.2 | A23 Chọn cách trả, VietQR, người bán xác nhận đã nhận | FP1, FP3 | M |
| 4.3 | A25 Lịch sử và biên nhận | FP9 | S |
| 4.4 | Safe Payment qua VNPAY sandbox, deep link `nearby://payment-result` | FP4 | L |

4.4 cần tài khoản VNPAY sandbox và địa chỉ công khai để nhận callback.

### Giai đoạn 5: Kiểm thử và phát hành

| # | Việc | Cỡ |
|---|---|---|
| 5.1 | Admin web với backend thật: đăng nhập TOTP lần đầu, từng vai trò, duyệt tiền hai người. 78 test hiện dùng server giả; Playwright trong kế hoạch UI chưa có | M |
| 5.2 | Hai điện thoại thật, GPS ngoài trời, mất mạng, từ chối quyền | M |
| 5.3 | Bản release: `API_BASE_URL` và `WS_STOMP_URL` thật, ký APK, bật R8 (đang tắt), icon ứng dụng (đang thiếu), xem lại `allowBackup="true"` | M |
| 5.4 | Tạo lại dữ liệu demo nếu trình bày sau **21/01/2027** (khu vực xác minh hết hạn) | S |
| 5.5 | Build lại APK demo: bản trên GitHub Release từ commit `d1d0829`, chưa có phần giao dịch. Sửa `demo-guide.md` vì bước 3–9 giờ đã có màn hình | S |
| 5.6 | Merge `dev` vào `main` ở repo Android (`main` mới có khung dự án); cập nhật báo cáo và slide | S |

## 4. Thứ tự và phân công

```
GĐ0 ─► GĐ1 ─► GĐ2 ─► GĐ3 ─► GĐ5 ─► (GĐ4 nếu còn thời gian)
         └── 1.6 chờ 2.3        └── 3.2 phần báo cáo tin nhắn chờ 2.2
```

Gợi ý theo vai trò trong proposal:

| Thành viên | Việc |
|---|---|
| Ngọc Ân (Android, thiết bị thật) | 0.5, 1.1, 1.3–1.7, 2.2, 2.5, 5.2, 5.3 |
| Trịnh Hòa (backend giao dịch, tài khoản) | 1.2 (đưa đoạn soạn sẵn vào báo cáo), hỗ trợ 2.3 và 2.7 phía backend, 3.3, 3.4 |
| Bảo Trình (dữ liệu, tích hợp, admin web) | 0.1–0.4, 2.1, 2.3, 2.6, 3.1, 3.2, 5.1, 5.4, 5.5 |

**Nếu thiếu thời gian**, bỏ theo thứ tự: GĐ4, 2.4, 1.6, 3.3, 2.7. Không bỏ GĐ0, 1.1, 1.2, 5.2, 5.5.

## 5. Quy tắc cho mỗi PR

- Đích luôn là `dev`. Kiểm tra đích trước khi merge để tránh lặp lại lỗi 0.1.
- Model lấy từ `docs/api/openapi.yml`. Backend đổi hợp đồng thì cập nhật cả `app/src/main/openapi/openapi.yaml` và chạy `npm run api:types`.
- Rẽ nhánh lỗi theo `code`, không theo `detail`.
- Có test ViewModel cho trạng thái tải, thành công và từng mã lỗi trong bảng luồng.
- Không log token, OTP, mật khẩu hay tọa độ chính xác.


## Sửa hiển thị check-in và hoàn tiền khiếu nại

- Chi tiết giao dịch đọc giờ check-in của chính người dùng từ API. Dữ liệu lưu trên máy vẫn hỗ trợ backend cũ.
- Android và Admin Web hiển thị yêu cầu người bán hoàn tiền mặt hoặc VietQR, có hạn trả, chứng từ và trạng thái riêng.
  Admin xử lý yêu cầu quá hạn hoặc bị người mua báo chưa nhận. Lịch sử VietQR có dấu mốc người bán đã hoàn tiền.
