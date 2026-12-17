# PHIẾU NỘP BÀI – HACKATHON 01

- **Mã đề:** 01
- **Họ và tên:**
- **Lớp:**
- **Link repository GitHub:**
- **Hệ điều hành:** (Windows / macOS)
- **Phiên bản Java, Node.js:**

---

## 1. Tài liệu chuẩn bị trước khi giao việc cho agent (mục 4.5)

Ghi đường dẫn các tệp quy ước dự án, đặc tả và kế hoạch trong repository (giảng viên chấm trực tiếp trên các tệp này):

```text
AGENTS.md
SPEC.md
PLAN.md
```

---

## 2. Bằng chứng chạy thật – mục 4.1 (Lọc theo tên, huỷ đơn)

Môi trường kiểm thử dùng Java 17, MySQL 8.0.44 và dữ liệu từ `database/init.sql`. Nạp 22 đơn vào MySQL thử nghiệm cổng 13316. Backend chạy bằng `gradlew.bat --offline --no-daemon bootRun` và `GET /api/health` trả `today: "2026-12-20"`.

| Yêu cầu HTTP đã gửi đến backend | Kết quả quan sát |
|---|---|
| `GET /api/stays?petName=%20milo%20&status=BOOKED` | 200, chỉ có Milo #1 |
| `GET /api/stays?petName=IL` | 200, chỉ có Milo #1 |
| `GET /api/stays?petName=milo&status=CANCELLED` | 200, `stays: []` |
| `GET /api/stays?petName=%20%20&status=COMPLETED` | 200, ID `[5, 18, 19]` theo thứ tự tăng dần |
| `GET /api/stays?status=UNKNOWN` | 400, `{"error":"status must be BOOKED, CANCELLED or COMPLETED"}` |
| `POST /api/stays/17/cancel` từ giao diện | 200, đơn trong `stay` có `id: 17` và `status: "CANCELLED"` |
| `POST /api/stays/17/cancel` lần hai | 409, `{"error":"Only BOOKED stays can be cancelled"}` |
| `POST /api/stays/5/cancel` (Max đã hoàn tất) | 409, `{"error":"Only BOOKED stays can be cancelled"}` |
| `POST /api/stays/999999/cancel` | 404, `{"error":"Stay not found"}` |
| `GET /api/stays?petName=ben&status=CANCELLED` | 200, chỉ có Ben #17 |

Trên Edge tại `http://localhost:5173`, lọc tên `" milo "` cùng `BOOKED` chỉ hiện Milo #1. Lọc Ben cùng `BOOKED` và bấm **Huỷ**. Ben biến mất khỏi danh sách đang lọc. Tải lại trang rồi lọc Ben cùng `CANCELLED` thì thấy Ben #17 ở trạng thái `CANCELLED` và không có nút Huỷ trên dòng đó.

Đối chiếu MySQL sau khi huỷ bằng `SELECT id, pet_name, status FROM pawcare_db.stays WHERE id=17` thu được `17 | Ben | CANCELLED`. `SELECT COUNT(*) FROM pawcare_db.stays` vẫn trả 22.

`npm run build` trong frontend thành công, Vite chuyển đổi 32 module. Console ở địa chỉ kiểm thử `localhost:5173` ghi nhận 404 cho `favicon.ico`.

---

## 3. Bằng chứng chạy thật – mục 4.2 (Đổi lịch và lịch sử)

Nạp `database/init.sql` gốc vào MySQL 8.0.44 thử nghiệm cổng 13326. Trước khi bật backend bằng `gradlew.bat --offline --no-daemon bootRun`, MySQL có 22 đơn và bảng `stays`. Sau khi bật backend, MySQL có thêm `reschedule_logs` và `GET /api/health` trả 200 với `today: "2026-12-20"`.

**Đổi thành công.** Gửi `POST /api/stays/{id}/reschedule` với thân JSON `{"newDate":"YYYY-MM-DD"}`. Phản hồi 200 gồm đơn đã cập nhật, phí lần đổi và lịch sử.

| Đơn | Ngày cũ → ngày mới | Báo trước | Phí lần này (VND) | Số lần đổi / Tổng phí (VND) |
|---|---|---:|---:|---:|
| Milo #1 | 2026-12-25 → 2026-12-27 | 5 ngày | 0 | 1 / 0 |
| Bong #2 | 2026-12-22 → 2026-12-27 | 2 ngày | 90.000 | 1 / 90.000 |
| Lu #15, lần 1 | 2026-12-21 → 2026-12-20 | 1 ngày | 60.000 | 1 / 60.000 |
| Lu #15, lần 2 | 2026-12-20 → 2026-12-29 | 0 ngày | 120.000 | 2 / 180.000 |
| Mun #11 | 2026-12-23 → 2026-12-27 | 3 ngày | 0 | 1 / 0 |
| Lucky #3, từ giao diện | 2026-12-20 → 2026-12-26 | 0 ngày | 150.000 | 1 / 150.000 |

**Ca lỗi HTTP.** Các phản hồi dưới đây có thân JSON `{"error":"..."}`.

| Đơn / `newDate` | HTTP | Nội dung `error` |
|---|---:|---|
| Lu #15 / `2026-12-31` và Tom #10 / `2026-12-28` | 409 | Maximum reschedule limit (2) reached |
| Milo #1 (SMALL) / `2026-12-26` | 409 | No available kennels for this date |
| Gau #12 / `2026-12-28` | 409 | Cannot reschedule after the check-in date |
| Kiki #4 (đã huỷ) và Max #5 (đã hoàn tất) / `2026-12-27` | 409 | Only BOOKED stays can be rescheduled |
| Milo #1 / `2026-12-19` | 400 | newDate cannot be before TODAY |
| Milo #1 / `2026-12-27` (ngày đang giữ) | 400 | newDate must differ from checkInDate |
| Milo #1 / `2026/12/28` hoặc thân `{}` | 400 | newDate must be a valid YYYY-MM-DD date |
| Milo #1 / `2026-02-31` | 400 | newDate is not a valid calendar date |
| ID #999999 / `2026-12-28` | 404 | Stay not found |

**Lịch sử và MySQL.** Sau lần đổi thứ ba bị từ chối, `GET /api/stays/15/reschedule-history` trả 200 với đúng hai bản ghi theo thứ tự, phí 60.000 rồi 120.000 và cùng ngày thực hiện 2026-12-20. Truy vấn `SELECT stay_id, old_date, new_date, days_before, fee, created_at FROM pawcare_db.reschedule_logs ORDER BY id` xác nhận hai dòng này và các lần đổi thành công khác. Đơn Lu trong bảng `stays` có ngày nhận 2026-12-29, số lần đổi 2 và tổng phí 180.000. Lịch sử Tom #10 trả 200 với `{"history":[]}`, trong khi dòng seed vẫn có 2 lần đổi và tổng phí 60.000. Lịch sử ID #999999 trả 404.

**Giao diện và sức chứa.** Trên Edge tại `http://localhost:5173`, bấm **Đổi ngày** của Lucky #3, nhập 2026-12-26 và lưu. Giao diện hiển thị phí 150.000 VND và ngày nhận mới. Tải lại trang, mở **Lịch sử**, thấy lần đổi từ 2026-12-20 sang 2026-12-26. Truy vấn đếm theo ngày nhận, loại chuồng và trạng thái BOOKED cho thấy ngày 26/12 có 4 SMALL và 1 LARGE. Gửi đồng thời lệnh đổi Ben #17 và tạo một đơn SMALL vào chỗ cuối ngày 27/12. Lệnh đổi trả 200, lệnh tạo trả 409 và MySQL ghi nhận đúng 4 SMALL đã đặt.

Trên giao diện, đổi Milo #1 sang 2026-12-26 trả 409, hiện lỗi hết chỗ và giữ ngày nhận 2026-12-27. Kiểm tra hồi quy bằng `POST /api/stays` với một đơn SMALL một đêm ngày 2026-12-31, nhận 201 với đơn #23 ở trạng thái BOOKED và giá 200.000 VND.

`npm run build` trong frontend thành công, Vite chuyển đổi 33 module.

---

## 4. Bằng chứng chạy thật – mục 4.3 (Hoàn tất đơn và báo cáo)

Ghi các ca: hoàn tất có `PAW10`, giảm chạm mức 100.000, không nhập mã, mã sai hoặc đơn 1 đêm, đơn chưa tới ngày nhận chuồng, đổi/huỷ sau khi hoàn tất, báo cáo một ngày, báo cáo thiếu ngày.

```shell
(Lệnh hoặc thao tác đã chạy)
```

```text
(Kết quả)
```

---

## 5. Phản biện mã agent – mục 4.4 (`sample-agent.diff`)

| STT | Đoạn mã lỗi | Hậu quả khi chạy thật (ví dụ bằng dữ liệu mẫu) | Cách sửa đúng |
|---|---|---|---|
| 1 | | | |
| 2 | | | |
| 3 | | | |

---

## 6. Git, phạm vi sửa và build (mục 4.5)

Dán kết quả `git log --oneline`, `git diff --stat <commit đầu> HEAD`, `git status` và `npm run build` (trong `frontend/`). Ghi 1–2 câu nhận xét: có tệp nào bị sửa ngoài phạm vi không.

```text
(Dán kết quả tại đây)
```
