# PHIẾU NỘP BÀI – HACKATHON 01

- **Mã đề:** 01
- **Họ và tên:** Nguyễn Duy Mạnh
- **Lớp:** HN-KS24-CNTT3
- **Link repository GitHub:** [HN-KS24-CNTT3_AIDD_Hackathon_01](https://github.com/DynamicND/HN-KS24-CNTT3_AIDD_Hackathon_01)
- **Hệ điều hành:** Windows
- **Phiên bản Java, Node.js:** Java 17.0.17, Node.js 24.8.0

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

Nạp 22 đơn bằng `database/init.sql` vào MySQL 8.0.44 thử nghiệm cổng 13336. Chạy backend bằng `gradlew.bat --offline --no-daemon bootRun` và frontend bằng `npm run dev`. `GET /api/health` trả 200 với `today: "2026-12-20"`. Các khoản tiền trong bảng tính bằng VND.

**Hoàn tất thành công.** `POST /api/stays/{id}/complete` trả 200 với `stay.status = "COMPLETED"` và `stay.completedDate = "2026-12-20"` cho các ca sau.

| Đơn | Đầu vào | Giá gốc | Phí đổi | Giảm | Thực thu |
|---|---|---:|---:|---:|---:|
| Lucky #3, từ Edge, đúng ngày nhận | `{"loyaltyCode":"PAW10"}` | 500.000 | 0 | 50.000 | 450.000 |
| Rex #14, đã qua ngày nhận | `{"loyaltyCode":" PAW10 "}` | 1.250.000 | 0 | 100.000 | 1.150.000 |
| Pi #16, có phí đổi cũ | Không gửi thân yêu cầu | 400.000 | 60.000 | 0 | 460.000 |
| Coco #13, đơn một đêm | `{"loyaltyCode":"  "}` | 200.000 | 0 | 0 | 200.000 |
| Kem #21 | `{"loyaltyCode":null}` | 400.000 | 0 | 0 | 400.000 |

Đối chiếu bằng `SELECT id,status,check_in_date,completed_date,total_price,total_fee,discount,final_amount FROM pawcare_db.stays WHERE id IN (3,13,14,16,21) ORDER BY id`. MySQL trả đúng số tiền như các phản hồi HTTP và cả năm dòng có `completed_date = 2026-12-20`.

**Ca lỗi.** Các phản hồi có thân JSON `{"error":"..."}`.

| Yêu cầu đã gửi | HTTP | Nội dung `error` |
|---|---:|---|
| Hoàn tất Lucky #3 với `PAW20` và Kem #21 với `paw10` | 400 | loyaltyCode must be PAW10 |
| Hoàn tất Coco #13 với `PAW10` | 400 | PAW10 requires at least 2 nights |
| Hoàn tất Milo #1 trước ngày nhận, thân `{}` | 409 | Cannot complete before the check-in date |
| Hoàn tất Kiki #4 đã huỷ, Max #5 đã hoàn tất và Lucky #3 lần hai, thân `{}` | 409 | Only BOOKED stays can be completed |
| Hoàn tất ID #999999, thân `{}` | 404 | Stay not found |
| `POST /api/stays/3/cancel` sau khi hoàn tất | 409 | Only BOOKED stays can be cancelled |
| `POST /api/stays/3/reschedule` với `{"newDate":"2026-12-27"}` sau khi hoàn tất | 409 | Only BOOKED stays can be rescheduled |
| `GET /api/stays/report` và `GET /api/stays/report?date=2026%2F12%2F20` | 400 | date must be a valid YYYY-MM-DD date |
| `GET /api/stays/report?date=2026-02-31` | 400 | date is not a valid calendar date |

**Báo cáo theo ngày.** Các yêu cầu `GET /api/stays/report?date=...` dưới đây đều trả 200. Công suất ghi theo thứ tự đã đặt / còn trống.

| Ngày và thời điểm chạy | SMALL | LARGE | Số đơn hoàn tất | Tổng giá | Tổng phí đổi | Tổng giảm | Tổng thực thu |
|---|---:|---:|---:|---:|---:|---:|---:|
| 2026-12-19 trên seed | 1 / 3 | 1 / 3 | 2 | 650.000 | 60.000 | 40.000 | 670.000 |
| 2026-12-20 trước khi hoàn tất Lucky | 0 / 4 | 1 / 3 | 0 | 0 | 0 | 0 | 0 |
| 2026-12-20 ngay sau khi hoàn tất Lucky | 0 / 4 | 0 / 4 | 1 | 500.000 | 0 | 50.000 | 450.000 |
| 2026-12-20 sau cả năm ca hoàn tất | 0 / 4 | 0 / 4 | 5 | 2.750.000 | 60.000 | 150.000 | 2.660.000 |
| 2026-12-19 sau cả năm ca hoàn tất | 0 / 4 | 1 / 3 | 2 | 650.000 | 60.000 | 40.000 | 670.000 |
| 2030-01-01 không có dữ liệu | 0 / 4 | 0 / 4 | 0 | 0 | 0 | 0 | 0 |

Truy vấn MySQL lọc `status = 'COMPLETED'`, nhóm theo `completed_date` và tính `COUNT(*)`, `SUM(total_price)`, `SUM(total_fee)`, `SUM(discount)`, `SUM(final_amount)`. Kết quả cuối của 19/12 và 20/12 khớp bảng trên. Sau khi hoàn tất Kem ngày 20/12, công suất SMALL ngày nhận 19/12 giảm một đơn, còn doanh thu 19/12 giữ nguyên.

Trên Edge tại `http://localhost:5173`, mở báo cáo 19/12 và thấy thực thu 670.000 VND. Với Lucky #3, nhập `PAW20` thấy lỗi tại biểu mẫu. Sau đó nhập `PAW10` và xác nhận thấy giảm 50.000 VND, thực thu 450.000 VND. Mở lại báo cáo 20/12 thấy một đơn hoàn tất và bốn chỗ LARGE trống. Tải lại trang, Lucky vẫn là `COMPLETED` và không có nút Huỷ, Đổi ngày hoặc Hoàn tất.

`npm run build` trong frontend thành công, Vite chuyển đổi 35 module.

---

## 5. Phản biện mã agent – mục 4.4 (`sample-agent.diff`)

| STT | Đoạn mã lỗi | Hậu quả khi chạy thật (ví dụ bằng dữ liệu mẫu) | Cách sửa đúng |
|---|---|---|---|
| 1 | `cancelStay` bỏ điều kiện `stay.getStatus() != StayStatus.BOOKED`, rồi gán `CANCELLED` cho mọi đơn tìm thấy. | Max #5 trong dữ liệu mẫu đã `COMPLETED` ngày 2026-12-17 và có thực thu 500.000 VND. Nếu gọi huỷ, đoạn diff sẽ lưu Max thành `CANCELLED`, khiến báo cáo lọc theo `COMPLETED` bỏ sót khoản thu này. Theo đề, yêu cầu huỷ phải trả 409. | Khôi phục kiểm tra trạng thái trước khi cập nhật. Chỉ cho đơn `BOOKED` chuyển sang `CANCELLED`. Với `CANCELLED` hoặc `COMPLETED`, trả 409 và giữ nguyên bản ghi. |
| 2 | `ChronoUnit.DAYS.between(stay.getCheckInDate(), newDate)` dùng khoảng cách từ ngày nhận cũ đến ngày nhận mới làm số ngày báo trước. | Đổi Bong #2 từ 2026-12-22 sang 2026-12-27 sẽ tính 5 ngày và thu 0 VND. Từ TODAY 2026-12-20 đến ngày nhận cũ chỉ có 2 ngày, nên phí đúng là 15% × 600.000 = 90.000 VND. | Dùng `ChronoUnit.DAYS.between(today, stay.getCheckInDate())`. Nếu kết quả âm thì trả 409 vì đã quá ngày nhận. Áp phí 30% cho 0 ngày, 15% cho 1–2 ngày và 0% từ 3 ngày trở lên. |
| 3 | `countByCheckInDateAndStatus(newDate, StayStatus.BOOKED)` đếm đơn theo ngày và trạng thái, bỏ qua loại chuồng. | Ngày 2026-12-26 có bốn đơn `SMALL` ở trạng thái `BOOKED` (Su #6, Bi #7, Na #8, Xoai #9) và chưa có đơn `LARGE` nào. Đổi Lucky #3, loại `LARGE`, sang ngày đó sẽ bị trả 409 dù còn đủ bốn chỗ `LARGE`. | Dùng `countByCheckInDateAndKennelTypeAndStatus(newDate, stay.getKennelType(), StayStatus.BOOKED)`. Chỉ trả 409 khi ngày mới đã có ít nhất bốn đơn `BOOKED` cùng loại chuồng. |

---

## 6. Git, phạm vi sửa và build (mục 4.5)

Kết quả kiểm tra tại commit `a9a87bb`, sau khi commit phần phản biện và trước khi ghi mục này.

```text
$ git log --oneline
a9a87bb Document sample agent review findings
ccfc342 Implement stay completion and daily reporting
2694540 Implement stay rescheduling and history
326a4ae Implement stay name filtering and cancellation
b220276 Initial Commit

$ git diff --stat b220276 HEAD
 AGENTS.md                                          |  16 ++
 PLAN.md                                            |  42 +++++
 SPEC.md                                            |  37 +++++
 .../com/pawcare/controller/StayController.java     |  38 +++-
 .../java/com/pawcare/dto/CompleteStayRequest.java  |   3 +
 .../main/java/com/pawcare/dto/DailyStayReport.java |  11 ++
 .../java/com/pawcare/dto/RescheduleStayRequest.java |   3 +
 .../com/pawcare/dto/RescheduleStayResponse.java    |   7 +
 .../pawcare/exception/GlobalExceptionHandler.java  |   7 +
 .../main/java/com/pawcare/model/RescheduleLog.java |  52 ++++++
 .../repository/RescheduleLogRepository.java        |   9 +
 .../com/pawcare/repository/StayRepository.java     |   8 +
 .../main/java/com/pawcare/service/StayService.java | 183 +++++++++++++++++++--
 pawcare-clinic/frontend/src/App.jsx                | 140 +++++++++++++---
 pawcare-clinic/frontend/src/CompleteStayPanel.jsx  |  38 +++++
 pawcare-clinic/frontend/src/DailyReport.jsx        |  65 ++++++++
 pawcare-clinic/frontend/src/ReschedulePanel.jsx    |  83 ++++++++++
 pawcare-clinic/frontend/src/api/staysApi.js        |  38 ++++-
 submission.md                                      | 123 +++++++++++---
 19 files changed, 838 insertions(+), 65 deletions(-)

$ git status
On branch master
nothing to commit, working tree clean
```

Chạy `npm.cmd run build` trong `pawcare-clinic/frontend/` trên Windows. Tiến trình kết thúc với mã 0.

```text
> pawcare-frontend@1.0.0 build
> vite build

vite v5.4.21 building for production...
transforming...
✓ 35 modules transformed.
rendering chunks...
computing gzip size...
dist/index.html                   0.42 kB │ gzip:  0.29 kB
dist/assets/index-CpeTF0i0.css    0.97 kB │ gzip:  0.47 kB
dist/assets/index-DSlKb3S2.js   152.73 kB │ gzip: 48.88 kB
✓ built in 1.01s
```

Phạm vi thay đổi gồm ba tài liệu chuẩn bị, mã backend và frontend cho mục 4.1–4.3, cùng phiếu nộp bài. Lịch sử có ba commit triển khai riêng sau commit gốc, và kiểm tra tên tệp trong toàn bộ lịch sử không thấy `.env`, `build/`, `.gradle/`, `node_modules/` hay `dist/`.
