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

Ghi các ca: phí 0, phí 15%, phí 30%, đổi quá 2 lần, ngày mới đủ chỗ, ngày mới sai, đơn đã qua ngày nhận chuồng, xem lịch sử.

```shell
(Lệnh hoặc thao tác đã chạy)
```

```text
(Kết quả)
```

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
