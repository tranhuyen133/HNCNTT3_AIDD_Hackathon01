# PHIẾU NỘP BÀI – HACKATHON 01

- **Mã đề:** 01
- **Họ và tên:** (Điền họ tên sinh viên)
- **Lớp:** HNCNTT3
- **Link repository GitHub:** https://github.com/tranhuyen133/HNCNTT3_AIDD_Hackathon01.git
- **Hệ điều hành:** macOS
- **Phiên bản Java, Node.js:** Java 17+, Node.js 18+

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

Ghi đầu vào và kết quả chạy thật: ca thành công và ca lỗi (VD: lọc `" milo "`, trạng thái `UNKNOWN`, huỷ đơn đã huỷ, huỷ đơn không tồn tại).

```shell
(Lệnh hoặc thao tác đã chạy)
```

```text
(Kết quả)
```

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
| 1 | `StayService.cancelStay`: xoá kiểm tra `if (stay.getStatus() != StayStatus.BOOKED)` | Cho phép huỷ cả đơn `COMPLETED` hoặc `CANCELLED` thay vì trả về `409`. VD: huỷ đơn `#5` (Max, `COMPLETED`) bị ghi đè thành `CANCELLED`. | Khôi phục kiểm tra `if (stay.getStatus() != StayStatus.BOOKED) throw new ApiException(HttpStatus.CONFLICT, "Only BOOKED stays can be cancelled");` |
| 2 | `StayService.rescheduleStay`: `long daysBefore = ChronoUnit.DAYS.between(stay.getCheckInDate(), newDate);` | Tính số ngày báo trước từ `checkInDate` đến `newDate` thay vì từ `TODAY` đến `checkInDate`. VD: đơn `#3` (Lucky, `checkInDate = 2026-12-20`, `TODAY = 2026-12-20`, `totalPrice = 500000`) đổi sang `2026-12-25` bị tính `daysBefore = 5` (phí `0`) thay vì `daysBefore = 0` (phí `30% = 150000`); đơn quá hạn `#14` (Rex, `2026-12-16`) cũng không bị chặn `409`. | Sửa thành `ChronoUnit.DAYS.between(today, stay.getCheckInDate())` |
| 3 | `StayService.rescheduleStay`: `long usedCapacity = stayRepository.countByCheckInDateAndStatus(newDate, StayStatus.BOOKED);` | Đếm gộp cả chuồng `SMALL` và `LARGE` thay vì đếm riêng từng loại. VD: ngày `2026-12-26` đã có 4 đơn `SMALL` (`#6-#9`) và 0 đơn `LARGE`, nhưng đổi đơn `LARGE` (`#3` Lucky) sang `2026-12-26` lại bị chặn `409`. | Sửa thành `stayRepository.countByCheckInDateAndKennelTypeAndStatus(newDate, stay.getKennelType(), StayStatus.BOOKED)` |

---

## 6. Git, phạm vi sửa và build (mục 4.5)

Dán kết quả `git log --oneline`, `git diff --stat <commit đầu> HEAD`, `git status` và `npm run build` (trong `frontend/`). Ghi 1–2 câu nhận xét: có tệp nào bị sửa ngoài phạm vi không.

```text
$ git log --oneline
265c4a5 Implement 4.3: complete stay with loyalty code and daily report
890583b Implement 4.2: reschedule check-in date and history
96ca67e Implement 4.1: filter by pet name and cancel stay
b51c3c4 Add project conventions, spec, and plan
9bef152 Initial starter-kit

$ git diff --stat 9bef152 HEAD
 AGENTS.md                                          |  22 +++
 PLAN.md                                            |  22 +++
 SPEC.md                                            |  59 +++++++
 pawcare-clinic/backend/gradlew                     |   0
 .../com/pawcare/controller/ReportController.java   |  23 +++
 .../com/pawcare/controller/StayController.java     |  33 +++-
 .../java/com/pawcare/dto/CompleteStayRequest.java  |  13 ++
 .../java/com/pawcare/dto/RescheduleRequest.java    |  13 ++
 .../java/com/pawcare/model/StayReschedule.java     |  86 ++++++++++
 .../repository/StayRescheduleRepository.java       |   9 +
 .../main/java/com/pawcare/service/StayService.java | 178 +++++++++++++++++++-
 pawcare-clinic/frontend/src/App.jsx                | 182 ++++++++++++++++++++-
 pawcare-clinic/frontend/src/api/staysApi.js        |  43 ++++-
 13 files changed, 672 insertions(+), 11 deletions(-)

$ npm run build (in pawcare-clinic/frontend/)
vite v5.4.21 building for production...
✓ 32 modules transformed.
dist/index.html                   0.42 kB │ gzip:  0.28 kB
dist/assets/index-CpeTF0i0.css    0.97 kB │ gzip:  0.47 kB
dist/assets/index-DpFiPby7.js   150.24 kB │ gzip: 48.19 kB
✓ built in 283ms

Nhận xét: Chỉ sửa các tệp trong phạm vi backend (`controller`, `dto`, `model`, `repository`, `service`), frontend (`src/App.jsx`, `src/api/staysApi.js`) và tài liệu (`AGENTS.md`, `SPEC.md`, `PLAN.md`, `submission.md`). Không sửa `sample-agent.diff`, không commit `.env`, `build/`, `.gradle/`, `node_modules/`.
```
