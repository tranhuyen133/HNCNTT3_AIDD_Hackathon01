# PawCare Clinic - Implementation Plan

1. **Step 1: Conventions, Spec, Plan & Initial Commit**
   - Commit `starter-kit` untouched first.
   - Add `AGENTS.md`, `SPEC.md`, `PLAN.md`.
2. **Step 2: 4.1 Filter by Name & Cancel Stay**
   - Backend: update `StayController` / `StayService` / `StayRepository` for `petName` filter, `400` on invalid `status`, and `POST /api/stays/{id}/cancel`.
   - Frontend: add pet name search input and Cancel button.
   - Verify: `./gradlew compileJava` and `npm run build`. Commit.
3. **Step 3: 4.2 Reschedule Check-in Date & History**
   - Database/Model: add `stay_reschedules` table in `init.sql` (and JPA entity `StayReschedule` with `ddl-auto=update` support).
   - Backend: `POST /api/stays/{id}/reschedule` and `GET /api/stays/{id}/reschedules`.
   - Frontend: Reschedule action and history viewer.
   - Verify: `./gradlew compileJava` and `npm run build`. Commit.
4. **Step 4: 4.3 Complete Stay & Daily Report**
   - Backend: `POST /api/stays/{id}/complete` and `GET /api/reports/daily?date=YYYY-MM-DD`.
   - Frontend: Complete action (with `loyaltyCode`) and Daily Report section.
   - Verify: `./gradlew compileJava` and `npm run build`. Commit.
5. **Step 5: Review `sample-agent.diff`, Live Verification & Submission**
   - Analyze 3 bugs in `sample-agent.diff` and fill `submission.md`.
   - Run live tests / record real evidence and `git diff --stat` in `submission.md`.
   - Commit and push to GitHub.
