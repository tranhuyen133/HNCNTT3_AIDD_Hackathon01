# PawCare Clinic - Feature Specification

## System Constants
- `TODAY`: `2026-12-20` (from `PAWCARE_TODAY`).
- Kennel pricing: `SMALL` = 200,000 VND/night, `LARGE` = 250,000 VND/night.
- Kennel capacity: max 4 `BOOKED` stays per `checkInDate` per `kennelType` (`SMALL` and `LARGE` counted separately).

## 4.1. Filter by Pet Name & Cancel Stay
- **Filter by pet name**: `GET /api/stays?status=...&petName=...`
  - Case-insensitive substring match, trimming leading/trailing whitespace (e.g. `" milo "` matches `"Milo"`).
  - Works together with `status` filter.
  - Invalid `status` value (e.g. `UNKNOWN`) must return `400` with `{"error": "..."}` (not `500`).
- **Cancel stay**: `POST /api/stays/{id}/cancel`
  - Only `BOOKED` stays can be cancelled.
  - `CANCELLED` or `COMPLETED` -> `409`.
  - Non-existent ID -> `404`.
  - Does not delete the row in MySQL; sets `status = CANCELLED` and returns `200` with updated stay.
- **UI**: Add pet name search input and Cancel button on `BOOKED` rows.

## 4.2. Reschedule Check-in Date & History
- **Endpoint**: `POST /api/stays/{id}/reschedule` with `{"newCheckInDate": "YYYY-MM-DD"}`
- **History endpoint**: `GET /api/stays/{id}/reschedules`
- **Validation**:
  - Stay not found -> `404`.
  - Stay status != `BOOKED` -> `409`.
  - `newCheckInDate`: valid `YYYY-MM-DD` real calendar date (e.g. `2026-02-31` -> `400`), different from current `checkInDate`, and `>= TODAY`. Otherwise -> `400`.
  - `rescheduleCount >= 2` -> `409`.
  - `noticeDays = ChronoUnit.DAYS.between(TODAY, currentCheckInDate)`:
    - `< 0` (already past check-in date) -> `409`.
    - `>= 3` -> fee = `0`.
    - `1` or `2` -> fee = `Math.round(totalPrice * 0.15)`.
    - `0` -> fee = `Math.round(totalPrice * 0.30)`.
  - Capacity check on `newCheckInDate` for same `kennelType` (`BOOKED` count >= 4) -> `409`.
- **Persistence**:
  - Update `checkInDate`, increment `rescheduleCount`, add `fee` to `totalFee`.
  - Insert record into `stay_reschedules` (`stay_id`, `old_check_in_date`, `new_check_in_date`, `notice_days`, `fee`, `rescheduled_date`).
  - Return `200` with `{ stay, fee, history }`.
- **UI**: Reschedule button/modal and expandable/viewable reschedule history per stay.

## 4.3. Complete Stay & Daily Report
- **Complete stay**: `POST /api/stays/{id}/complete` with optional `{"loyaltyCode": "PAW10"}`
  - Stay not found -> `404`.
  - Stay status != `BOOKED` -> `409`.
  - `checkInDate > TODAY` -> `409`.
  - `loyaltyCode`:
    - Blank/null -> `discount = 0`.
    - `"PAW10"` and `nights >= 2` -> `discount = Math.min(100000, Math.round(totalPrice * 0.10))`.
    - `"PAW10"` and `nights < 2`, or any other code -> `400`.
  - `finalAmount = totalPrice + totalFee - discount`.
  - Set `discount`, `finalAmount`, `status = COMPLETED`, `completedDate = TODAY`.
  - Return `200` with updated stay.
- **Daily report**: `GET /api/reports/daily?date=YYYY-MM-DD`
  - Missing or invalid date -> `400`.
  - Capacity: `BOOKED` stays with `checkInDate == D`, separated by `SMALL` and `LARGE` (booked count and remaining slots out of 4).
  - Revenue: `COMPLETED` stays with `completedDate == D`: `completedCount`, `totalPrice`, `totalFee`, `totalDiscount`, `totalFinalAmount`.
- **UI**: Complete button/modal with optional `loyaltyCode`, and Daily Report panel.

## Out of Scope
- Authentication/login, user roles, deleting stays, editing `PAWCARE_TODAY`, or modifying `sample-agent.diff`.
