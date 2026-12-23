# W07–W12 · Giao dịch trên Android: đề nghị, hẹn gặp, check-in, hoàn tất, đánh giá

Áp dụng cho các màn A20 (đề nghị mua), A21 (giao dịch của tôi) và A22 (chi tiết giao dịch), cùng thẻ uy tín trên hồ sơ. Đường dẫn API bên dưới có tiền tố `/api/v1`. Hợp đồng nằm ở `docs/api/transaction-api.md` và `docs/api/reputation-api.md` của repo backend.

## Chỗ vào trong ứng dụng

- **Chi tiết tin → nút "Trả giá"/"Mua"**: mở hộp thoại đề nghị. Nếu tin nhận trả giá thì người mua sửa được giá. Nếu không, giá cố định bằng giá đăng. Gửi xong, ứng dụng mở chi tiết giao dịch. Nếu đã có đề nghị đang mở (`OFFER_ALREADY_OPEN`), ứng dụng mở giao dịch đó.
- **Chi tiết tin của chính mình → nút "Đề nghị"**: mở danh sách giao dịch.
- **Hồ sơ → "Lịch sử giao dịch & đánh giá"**: danh sách có hai tab **Đang mua** và **Đang bán**.
- **Chi tiết giao dịch**: tự tải lại mỗi 8 giây. Khi máy bên kia đổi trạng thái hoặc lịch hẹn, màn hình hiện thông báo ngắn ở cuối, ví dụ "Lịch hẹn: Đã chốt" hoặc "Có lịch hẹn mới: …".

## Kịch bản hai tài khoản

Dùng backend demo và hai tài khoản demo (xem `docs/demo/demo-guide.md` của repo backend). Khôi phục dữ liệu sạch bằng `python scripts/demo/nearby_demo.py restore`.

| Bước | Máy | Thao tác | Kết quả cần thấy |
|---|---|---|---|
| 1 | Người mua | Mở "Ghế xoay văn phòng", bấm **Trả giá**, nhập 550 000, gửi. | Chi tiết giao dịch hiện "Đang chờ trả lời", có hạn trả lời và nút **Rút đề nghị**. |
| 2 | Người bán | Hồ sơ → Lịch sử giao dịch → tab **Đang bán** → mở giao dịch. | Thấy giá đề nghị, nút **Chấp nhận** và **Từ chối**. |
| 3 | Người bán | Bấm **Chấp nhận**. | Trạng thái "Đã chấp nhận". Tin chuyển sang `RESERVED`. Trong 8 giây, máy người mua cũng chuyển trạng thái. |
| 4 | Một bên | **Đề xuất lịch hẹn**: chọn giờ, nhập tên địa điểm, chọn tọa độ là vị trí hiện tại hoặc vị trí tin. | Lịch "Chờ xác nhận". Máy kia báo "Có lịch hẹn mới" và hiện **Đồng ý lịch hẹn** / **Từ chối lịch hẹn**. Người đề xuất không thấy hai nút này. |
| 5 | Bên kia | Bấm **Đồng ý lịch hẹn**. | Hai máy cùng thấy "Đã chốt", cùng giờ, cùng tọa độ. Thẻ **Check-in tại điểm hẹn** hiện ra. |
| 6 | Mỗi bên | Tới nơi, bấm **Tôi đã đến**. | Ứng dụng xin quyền vị trí chính xác, lấy vị trí mới, rồi gửi nonce, tọa độ, độ chính xác và thời điểm đo. Hiện "Bạn: đã check-in lúc …". |
| 7 | Cả hai | Đợi vài giây. | Cả hai gần điểm hẹn (≤ 100 m): "Cả hai bên đã check-in gần điểm hẹn". Một bên ở xa: "Có người check-in ở xa điểm hẹn hơn 100 m". |
| 8 | Người bán, rồi người mua | **Tôi đã giao hàng**, rồi **Tôi đã nhận hàng**. | Giao dịch "Hoàn tất". Tin chuyển sang `SOLD`. Form đánh giá hiện ra. |
| 9 | Mỗi bên | Chọn sao, nhãn, "Sẽ giao dịch lại", nhận xét, rồi gửi. | Đánh giá của mình hiện "(hiện khi bên kia cũng đánh giá)". Khi cả hai đã gửi, mỗi bên thấy đánh giá của bên kia. |
| 10 | Mỗi bên | Mở Hồ sơ. | Thẻ uy tín hiện điểm, hạng, số giao dịch hoàn tất và số đánh giá. Dưới 3 đánh giá thì hạng là "Thành viên mới". Không có vị trí check-in nào hiện trên hồ sơ. |

## Lỗi và trường hợp biên

| Trường hợp | Ứng dụng làm gì |
|---|---|
| Từ chối quyền vị trí | Không gửi gì. Báo cần quyền vị trí chính xác, hiện nút **Thử lại** và **Mở cài đặt quyền vị trí**. |
| GPS yếu (sai số trên 100 m) hoặc không lấy được vị trí | Không gửi lên máy chủ. Báo sai số đo được, gợi ý ra chỗ thoáng, hiện **Thử lại**. |
| Mất mạng | Báo "Không kết nối được Nearby…", nút **Thử lại** vẫn dùng được. |
| Chưa tới giờ hoặc quá giờ check-in (`CHECK_IN_WINDOW_CLOSED`) | Báo khung giờ mở check-in. |
| Vị trí cũ hoặc nonce hết hạn | Báo lỗi và gợi ý bấm thử lại. Lần thử lại lấy vị trí mới và nonce mới. |
| Máy kia vừa thay đổi (`VERSION_CONFLICT`, 409) | Báo lỗi và tải lại giao dịch. |
| Mua tin của chính mình, tin đã ẩn hoặc đã bán | Báo lỗi bằng tiếng Việt trong hộp thoại đề nghị. |
| Nhãn đánh giá | Chỉ hiện nhãn hợp với số sao và vai trò bên kia: nhãn tốt từ 3 sao trở lên, nhãn xấu từ 3 sao trở xuống. Nhãn "Đúng mô tả", "Giá hợp lý" chỉ dùng khi đánh giá người bán. |
| Xoay màn hình | Giữ nguyên giao dịch, lịch hẹn, và giá trị đang nhập trong hộp thoại và form đánh giá. |

Check-in chỉ cho biết hai máy ở gần điểm hẹn trong khung giờ hẹn. Nó **không chứng minh** đã trao hàng. Giao dịch chỉ hoàn tất khi hai bên bấm xác nhận, hoặc khi hệ thống tự hoàn tất sau hạn.

## Kết quả chạy thử ngày 23/12/2026

Chạy trên emulator Android (API 37) với backend demo. Một vai thao tác trong ứng dụng, vai còn lại gọi API (tương đương máy thứ hai). Hai giao dịch được thử:

1. **Người bán dùng ứng dụng**: nhận đề nghị 550 000 ₫, chấp nhận, đề xuất lịch, từ chối rồi cấp quyền vị trí, check-in, giao hàng, đánh giá 5 sao, xem đánh giá 4 sao của người mua.
2. **Người mua dùng ứng dụng**: gửi đề nghị, thấy màn tự chuyển "Đã chấp nhận", đồng ý lịch do người bán đề xuất, xoay màn hình, check-in lúc mất mạng (báo lỗi), check-in ở xa 220 m ("ở xa"), lại gần rồi check-in lại ("cả hai gần"), xác nhận nhận hàng, đánh giá 4 sao.

Bộ unit test `TransactionUiTest` kiểm tra ngưỡng GPS 100 m, luật nhãn theo số sao và các câu báo lỗi.

| | | |
|---|---|---|
| ![Trả giá](images/transactions/01-tra-gia.jpg) | ![Người bán nhận đề nghị](images/transactions/02-nguoi-ban-nhan-de-nghi.jpg) | ![Đã chấp nhận](images/transactions/03-da-chap-nhan.jpg) |
| 1. Người mua trả giá | 2. Người bán thấy đề nghị | 3. Đã chấp nhận |
| ![Đề xuất lịch hẹn](images/transactions/04-de-xuat-lich-hen.jpg) | ![Lịch đã chốt](images/transactions/05-lich-da-chot.jpg) | ![Từ chối quyền vị trí](images/transactions/06-tu-choi-quyen-vi-tri.jpg) |
| 4. Đề xuất lịch hẹn | 5. Bên kia đồng ý, máy này tự cập nhật | 6. Từ chối quyền vị trí |
| ![Mất mạng](images/transactions/07-mat-mang-thu-lai.jpg) | ![Check-in ở xa](images/transactions/08-check-in-o-xa.jpg) | ![Cả hai gần điểm hẹn](images/transactions/09-ca-hai-gan-diem-hen.jpg) |
| 7. Mất mạng, có nút thử lại | 8. Một bên ở xa hơn 100 m | 9. Cả hai gần điểm hẹn |
| ![Form đánh giá](images/transactions/10-form-danh-gia.jpg) | ![Đánh giá hai bên](images/transactions/11-danh-gia-hai-ben.jpg) | ![Uy tín trên hồ sơ](images/transactions/12-uy-tin-ho-so.jpg) |
| 10. Form đánh giá | 11. Đánh giá của hai bên | 12. Uy tín trên hồ sơ |

## Chưa kiểm tra

- Hai **điện thoại thật** cùng lúc, và thông báo đẩy khi ứng dụng ở nền. Màn chi tiết đang tự tải lại khi mở, chưa nghe sự kiện thời gian thực.
- GPS yếu thật ngoài trời. Emulator luôn cho sai số nhỏ, nên ngưỡng 100 m chỉ được kiểm bằng unit test.
- Báo vắng mặt (`report-no-show`), khiếu nại và thanh toán trong ứng dụng chưa có màn hình.
