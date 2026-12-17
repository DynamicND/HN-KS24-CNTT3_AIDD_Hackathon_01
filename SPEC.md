# Đặc tả PawCare · Đề 01

## Nền hệ thống

- Backend Java 17 và Spring Boot chạy cổng 8080. Frontend React và Vite chạy cổng 5173. MySQL 8 lưu dữ liệu. Ngày nghiệp vụ lấy từ `PAWCARE_TODAY`, bằng `2026-12-20` theo đề.
- Giá mỗi đêm là 200.000 VND cho `SMALL` và 250.000 VND cho `LARGE`. Sức chứa tối đa 4 đơn `BOOKED` trên mỗi cặp ngày nhận và loại chuồng.
- Giữ hợp đồng của `GET /api/stays` và `POST /api/stays` hiện có. Lỗi nghiệp vụ dùng JSON `{"error":"..."}`. Dữ liệu sai trả 400, ID đơn không tồn tại trả 404, vi phạm trạng thái hoặc giới hạn nghiệp vụ trả 409.
- Đường dẫn và tên tham số dưới đây là lựa chọn thiết kế cho bài. Mỗi ca lỗi trong kế hoạch dùng một điều kiện sai riêng để kiểm tra đúng quy tắc.

## 4.1 · Lọc theo tên và huỷ đơn

- `GET /api/stays?petName=...&status=...` lọc theo chuỗi con của tên thú cưng, bỏ khoảng trắng hai đầu và không phân biệt hoa thường. Tên trống sau khi chuẩn hoá tương đương bỏ lọc tên. Hai bộ lọc kết hợp theo điều kiện AND, kết quả tăng dần theo ID và giữ cấu trúc `{stays}`.
- `status` vắng hoặc rỗng giữ hành vi xem tất cả. Giá trị hợp lệ là `BOOKED`, `CANCELLED`, `COMPLETED`. Giá trị khác, ví dụ `UNKNOWN`, trả 400.
- `POST /api/stays/{id}/cancel` đổi đơn `BOOKED` sang `CANCELLED`, giữ dòng trong MySQL và trả 200 với `{stay}`. Đơn đã huỷ hoặc hoàn tất trả 409. ID không tồn tại trả 404.
- React có ô lọc tên dùng cùng bộ lọc trạng thái, nút Huỷ cho đơn `BOOKED` và thông báo lỗi từ API. Làm mới danh sách theo các bộ lọc đang dùng sau khi huỷ.

## 4.2 · Đổi ngày và lưu lịch sử

- `POST /api/stays/{id}/reschedule` nhận `{newDate}`. Thiếu ngày, sai định dạng `YYYY-MM-DD`, ngày không có thật, trùng ngày cũ hoặc trước TODAY đều trả 400. Ngày mới bằng TODAY được phép nếu thoả các điều kiện còn lại.
- ID không tồn tại trả 404. Đơn khác `BOOKED`, đã đổi đủ hai lần, có ngày nhận cũ trước TODAY hoặc ngày mới đầy chỗ cùng loại chuồng đều trả 409.
- Số ngày báo trước là khoảng cách từ TODAY tới ngày nhận **cũ**. Từ 3 ngày trở lên phí 0, 1–2 ngày phí 15% `totalPrice`, đúng ngày nhận phí 30% `totalPrice`. Làm tròn phí đến đồng.
- Trong cùng transaction, cập nhật ngày nhận, tăng `rescheduleCount`, cộng phí vào `totalFee` và ghi một dòng lịch sử. Bảng `reschedule_logs` dự kiến có ID, tham chiếu đơn, ngày cũ, ngày mới, số ngày báo trước, phí và ngày thực hiện bằng TODAY.
- Trả 200 với `{stay, fee, history}`. `GET /api/stays/{id}/reschedule-history` trả `{history}` theo thứ tự ghi, danh sách rỗng khi đơn có thật và chưa có dòng lịch sử, 404 khi ID không tồn tại. Seed có sẵn số lần đổi và tổng phí trên một số đơn. Giữ các giá trị đó, xét giới hạn theo `rescheduleCount` và hiển thị lịch sử đã lưu thực tế.
- React có nút Đổi ngày cho đơn `BOOKED`, hiển thị phí của lần đổi vừa thực hiện và cho xem lịch sử từng đơn sau khi tải lại trang.

## 4.3 · Hoàn tất và báo cáo

- `POST /api/stays/{id}/complete` nhận `{loyaltyCode}` với mã tuỳ chọn. Thiếu mã, null hoặc chuỗi trắng được xử lý như không nhập. Sau khi bỏ khoảng trắng hai đầu, mã phân biệt hoa thường.
- ID không tồn tại trả 404. Đơn khác `BOOKED` hoặc có ngày nhận sau TODAY trả 409. Đơn đến hạn hoặc quá ngày nhận có thể hoàn tất nếu còn `BOOKED`.
- Không nhập mã thì giảm 0. Mã `PAW10` áp dụng từ 2 đêm, giảm 10% `totalPrice`, làm tròn đến đồng và giới hạn 100.000 VND. Mã khác hoặc dùng `PAW10` cho đơn 1 đêm trả 400.
- Lưu `discount`, `finalAmount = totalPrice + totalFee - discount`, `completedDate = TODAY` và trạng thái `COMPLETED`. Trả 200 với `{stay}`. Huỷ hoặc đổi ngày sau khi hoàn tất trả 409.
- `GET /api/stays/report?date=YYYY-MM-DD` trả 400 khi thiếu ngày hoặc ngày sai. Ngày hợp lệ có thể ở quá khứ, hiện tại hoặc tương lai. Công suất đếm đơn `BOOKED` theo ngày nhận, tách `SMALL` và `LARGE`, số chỗ trống bằng 4 trừ số đã đặt. Doanh thu lọc đơn `COMPLETED` theo ngày hoàn tất và trả số đơn, tổng `totalPrice`, `totalFee`, `discount`, `finalAmount`. Ngày không có đơn phù hợp trả các số đếm và tổng bằng 0, mỗi loại còn 4 chỗ nếu không có đơn đặt.
- React cho nhập mã khi hoàn tất, hiển thị lỗi và cập nhật danh sách. Màn báo cáo có ô chọn ngày, công suất theo loại chuồng và các tổng doanh thu.

## Ngoài phạm vi

Đăng nhập và phân quyền, thanh toán thật, quản lý khách hàng hoặc chuồng riêng lẻ, công suất theo toàn bộ các đêm lưu trú, sửa thông tin đơn ngoài đổi ngày, bổ sung lịch sử giả cho dữ liệu seed, báo cáo nhiều ngày và thay đổi ngăn xếp công nghệ.
