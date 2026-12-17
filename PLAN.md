# Kế hoạch triển khai và kiểm chứng · Đề 01

## 0. Xác nhận nền trước khi giao việc

- [x] Có commit gốc từ starter kit (`b220276`).
- [x] Có quy ước agent, đặc tả và kế hoạch tại gốc repository.
- [ ] Kiểm tra Java 17, MySQL 8, Node.js 18+. Cấu hình `.env` tại `pawcare-clinic/`. Nạp seed trên CSDL thử, chạy `.\gradlew.bat bootRun` trong `backend/` và `npm install` rồi `npm run dev` trong `frontend/`.
- [ ] Gọi `/api/health` để xác nhận ngày `2026-12-20`. Xem danh sách, lọc trạng thái và thử tạo đơn trên UI để ghi nhận hành vi gốc. Ghi ba đường dẫn tài liệu vào mục 1 của `submission.md` khi điền phiếu.

Giao agent từng mục theo thứ tự dưới đây. Sau mỗi mục, kiểm tra API, dữ liệu và UI rồi ghi lệnh hoặc thao tác cùng kết quả thực tế vào phiếu. Các giá trị trong kế hoạch là kết quả kỳ vọng trên seed gốc.

## 1. Lọc theo tên và huỷ đơn · mục 4.1

- [ ] Mở rộng lọc danh sách, ánh xạ lỗi trạng thái, thêm API huỷ. Nối ô lọc tên và nút Huỷ vào React.
- [ ] Thử `petName= milo ` kết hợp `BOOKED` tìm thấy Milo #1. Thử tên con với kiểu chữ khác, tên rỗng, kết hợp với trạng thái không khớp và `status=UNKNOWN` trả 400.
- [ ] Dùng Ben #17 để kiểm tra huỷ thành công, dòng vẫn tồn tại trong MySQL và tải lại UI vẫn thấy `CANCELLED` khi lọc phù hợp. Huỷ lần nữa và thử Max #5 để thấy 409. Thử ID không tồn tại để thấy 404.
- [ ] Ghi mục 2 của phiếu. Kiểm tra phạm vi diff và tạo commit cho 4.1.

## 2. Đổi ngày và lịch sử · mục 4.2

- [ ] Thêm bảng và truy vấn lịch sử, thực hiện cập nhật đơn và ghi log cùng transaction. Nối form đổi ngày, phí và lịch sử vào React.
- [ ] Từ seed, đổi Milo #1 sang 27/12 để kiểm tra phí 0. Đổi Bong #2 sang 27/12 để kiểm tra phí 90.000. Đổi Lucky #3 sang 26/12 để kiểm tra phí 150.000 và xác nhận bốn đơn SMALL cùng ngày vẫn cho phép một đơn LARGE. Kiểm tra thêm mốc báo trước 1 ngày với Lu #15 và 3 ngày với Mun #11.
- [ ] Kiểm tra 409 cho Tom #10 đã đổi hai lần, một đơn SMALL muốn chuyển sang 26/12, Gau #12 đã quá ngày nhận, Kiki #4 đã huỷ và Max #5 đã hoàn tất. Thử ngày quá khứ, trùng ngày cũ, sai định dạng, ngày giả `2026-02-31` và thiếu ngày để thấy 400. Thử ID không tồn tại với ngày hợp lệ để thấy 404.
- [ ] Đổi thành công hai lần trên một đơn rồi thử lần ba. Đối chiếu bộ đếm, phí tích luỹ, nội dung và thứ tự lịch sử, kiểm tra lỗi không tạo thêm bản ghi. Tải lại trang để xác nhận lịch sử đọc từ MySQL.
- [ ] Ghi mục 3 của phiếu. Kiểm tra phạm vi diff và tạo commit cho 4.2.

## 3. Hoàn tất và báo cáo · mục 4.3

- [ ] Hoàn tất đơn, tính giảm giá và thực thu, xây dựng truy vấn báo cáo và nối cả hai luồng vào React.
- [ ] Dùng seed chưa thay đổi Lucky #3 để kiểm tra `PAW10` giảm 50.000, thực thu 450.000. Dùng Rex #14 để kiểm tra trần giảm 100.000 và Pi #16 không nhập mã để kiểm tra thực thu 460.000, gồm 60.000 phí có sẵn. Kiểm tra ngày hoàn tất và trạng thái lưu trong MySQL.
- [ ] Thử mã sai và dùng `PAW10` cho Coco #13 để thấy 400. Thử một đơn chưa đến ngày nhận, đơn đã huỷ, đơn đã hoàn tất để thấy 409. Thử ID không tồn tại để thấy 404. Sau khi hoàn tất, thử đổi ngày hợp lệ và huỷ cùng đơn để thấy 409.
- [ ] Trên seed, báo cáo 19/12 có SMALL 1 đặt và 3 trống, LARGE 1 đặt và 3 trống. Doanh thu gồm 2 đơn, tổng giá 650.000, phí 60.000, giảm 40.000 và thực thu 670.000. Thử ngày không có dữ liệu, thiếu ngày và ngày không hợp lệ. Mở báo cáo trên UI và kiểm tra cập nhật sau khi hoàn tất một đơn.
- [ ] Ghi mục 4 của phiếu. Kiểm tra phạm vi diff và tạo commit cho 4.3.

## 4. Phản biện và bàn giao

- [ ] Đọc `sample-agent.diff`, ghi đúng ba lỗi vào mục 5 của phiếu. Với mỗi lỗi, ghi đoạn mã, hậu quả có ví dụ seed và cách sửa. Giữ nguyên tệp diff.
- [ ] Chạy lại luồng UI 4.1–4.3, kiểm tra tải lại trang, tạo đơn và lọc trạng thái. Quan sát Console, chạy `npm run build` trong `frontend/` và kiểm tra backend khởi động bằng Gradle Wrapper sau khi nạp `init.sql` gốc.
- [ ] Ghi kết quả `git log --oneline`, `git diff --stat b220276 HEAD`, `git status` và build vào mục 6. Nhận xét phạm vi sửa, kiểm tra ít nhất ba commit sau commit gốc và xác nhận không có tệp bị cấm trong lịch sử. Hoàn thiện phiếu, commit và kiểm tra lại working tree sạch.
- [ ] Đẩy mã nguồn và phiếu lên GitHub với tên repository `[Tên Lớp]_AIDD_Hackathon01`, rồi nộp link lên Portal.

Khi cần seed lại giữa các nhóm ca làm thay đổi cùng một đơn, lưu kết quả đã quan sát trước. Dừng backend, chạy `Get-Content database/init.sql | mysql -u root -p` trong `pawcare-clinic/` trên CSDL thử, rồi khởi động lại backend.
