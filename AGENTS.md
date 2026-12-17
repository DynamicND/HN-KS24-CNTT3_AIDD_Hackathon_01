# Quy ước làm việc với agent

## Phạm vi mỗi lần giao việc

- Đọc [SPEC.md](SPEC.md), [PLAN.md](PLAN.md) và mã gốc liên quan trước khi sửa. Chỉ thực hiện bước được giao. Khi hoàn thành, liệt kê tệp đã sửa, lệnh đã chạy, kết quả và phần chưa kiểm chứng.
- Đặt tên mới bằng tiếng Anh có nghĩa. Dùng cấu trúc Controller, Service, Repository, DTO và các thành phần React hiện có. Tái sử dụng kiểm tra ngày, ngày hệ thống, cách xử lý lỗi và truy vấn sức chứa khi phù hợp.
- Giữ hành vi của tạo đơn, lọc trạng thái và sắp xếp theo ID. Giữ Java 17, Spring Boot, MySQL 8 và React/Vite. Mọi lỗi API nghiệp vụ dùng đúng mã 400, 404 hoặc 409 và thân JSON `{"error":"..."}`.
- Dùng `PAWCARE_TODAY` đang được cấu hình, cố định ở `2026-12-20` khi chấm. Mọi khoản tiền tính theo đồng. Số chỗ được đếm riêng cho từng loại chuồng theo ngày nhận và trạng thái `BOOKED`.
- Giữ `pawcare-clinic/database/init.sql` gốc để chấm và giữ nguyên `sample-agent.diff` để phản biện. Phần lược đồ mới phải có thể khởi tạo sau khi chạy seed gốc và bật backend bằng Gradle Wrapper.

## Kiểm tra và bàn giao

- Mỗi mục nghiệp vụ phải chạy được qua API, MySQL và React. Kiểm tra ca thành công, ca lỗi và tải lại trang đối với dữ liệu ghi xuống MySQL.
- Ghi đầu vào, mã HTTP, phản hồi hoặc kết quả UI quan sát được vào đúng mục của [submission.md](submission.md). Phân biệt rõ kết quả mong đợi và kết quả đã chạy. Sinh viên tự đối chiếu bằng chứng trước khi nộp.
- Kiểm tra `git diff --stat` và `git status --short` sau mỗi mục. Dùng commit riêng theo tiến độ. Giữ `.env`, `backend/build/`, `backend/.gradle/`, `frontend/node_modules/` và `frontend/dist/` ngoài Git. Khi cần mẫu cấu hình, dùng `.env.example`.
- Chỉ nạp lại seed khi cần tạo lại dữ liệu thử của bài. Xác nhận đúng CSDL thử nghiệm `pawcare_db` và dừng backend trước khi nạp vì script xoá toàn bộ CSDL.
