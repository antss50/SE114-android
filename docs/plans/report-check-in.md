# Đoạn sửa mô tả check-in và hoàn tất trong báo cáo

Theo quyết định D1 (27/12/2026) trong [kế hoạch hoàn thiện](completion-plan.md). Proposal đã nộp giữ nguyên; báo cáo dùng các đoạn dưới đây và nêu rõ thay đổi.

## 1. Bảng chức năng, mục "Check-in và hoàn tất"

Proposal ghi:

> Chỉ cho hoàn tất sau khi check-in của cả hai bên đạt điều kiện về vị trí và giờ hẹn.

Báo cáo ghi:

> Hai bên check-in bằng GPS tại điểm hẹn, hệ thống cho biết cả hai có ở gần điểm hẹn trong khung giờ hẹn hay không. Giao dịch hoàn tất bằng xác nhận giao hàng của người bán và nhận hàng của người mua; check-in không phải điều kiện bắt buộc.

## 2. Mô tả luồng giao dịch

> Khi gặp, mỗi bên check-in bằng vị trí của điện thoại, trong khoảng từ 30 phút trước đến 30 phút sau giờ hẹn. Hệ thống ghi nhận hai bên đã ở gần điểm hẹn khi mỗi người cách điểm hẹn không quá 100 m và hai người cách nhau không quá 100 m. Mỗi bên chỉ thấy trạng thái chung, không thấy tọa độ hay khoảng cách của bên kia.
>
> Sau khi trao đổi, người bán xác nhận đã giao và người mua xác nhận đã nhận. Giao dịch hoàn tất khi có đủ hai xác nhận. Nếu chỉ một bên xác nhận, hệ thống tự hoàn tất sau 72 giờ. Khi giao dịch hoàn tất, mỗi bên được gửi một đánh giá.

## 3. Thay đổi so với proposal

> Proposal dự kiến chỉ cho hoàn tất khi check-in của cả hai bên đạt điều kiện về vị trí và giờ hẹn. Nhóm đã bỏ điều kiện này, check-in chỉ còn là thông tin tham khảo. Trong nhà hoặc giữa các tòa nhà cao, sai số GPS có thể vượt 100 m, nên hai người đã gặp nhau vẫn có thể không check-in được hoặc bị báo ở xa điểm hẹn. Nếu bắt buộc check-in, những giao dịch có thật này sẽ không hoàn tất được.
>
> Đổi lại, một giao dịch hoàn tất không chứng minh rằng hai bên đã gặp nhau tại điểm hẹn. Hai tài khoản thông đồng có thể xác nhận một giao dịch không có thật để đánh giá lẫn nhau. Hệ thống giảm bớt ảnh hưởng này khi tính điểm uy tín: đánh giá lặp lại giữa cùng hai người trong 30 ngày chỉ tính 50% trọng số, và giao dịch do hệ thống tự hoàn tất tính 80%. Đây vẫn là hạn chế của phiên bản hiện tại.

## Căn cứ (không đưa vào báo cáo)

Đối chiếu trên `origin/main` của repo backend:

- `CompletionService.confirm` không đọc trạng thái check-in.
- `docs/api/transaction-api.md`: khung giờ, ngưỡng 100 m, tự hoàn tất sau 72 giờ (`trade.auto_confirm_hours`).
- `docs/api/reputation-api.md`: trọng số đánh giá (FR-RP-06).
- `docs/qa/w10-check-in.md`: giới hạn của GPS và ca `completesWithoutBothCheckIns`.
