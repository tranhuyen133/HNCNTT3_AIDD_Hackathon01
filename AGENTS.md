# PawCare Clinic - Project Conventions

## Tech Stack & Environment
- Backend: Java 17, Spring Boot 3, Gradle (`./gradlew bootRun`, `./gradlew test`), port `8080`.
- Database: MySQL 8 (`pawcare_db`).
- Frontend: React + Vite (`npm run dev`, `npm run build`), port `5173`.
- System date: `TODAY` is read from `PAWCARE_TODAY` in `.env` (default `2026-12-20`). Never hardcode `LocalDate.now()` in business logic.

## Coding & Naming Rules
- All new files, classes, methods, variables, database tables, and columns must use meaningful English names.
- Error responses must always use JSON format `{"error": "<message>"}` via `ApiException` and `GlobalExceptionHandler`:
  - `400 Bad Request`: invalid input, invalid date format/value, invalid status filter, invalid loyalty code.
  - `404 Not Found`: stay ID does not exist.
  - `409 Conflict`: invalid state transition, capacity exceeded, reschedule limit exceeded, past check-in date, or completing before check-in date.
- Preserve existing endpoints (`GET /api/health`, `GET /api/stays`, `POST /api/stays`) and existing UI features (stay list, status filter, create stay form).
- Do not modify `sample-agent.diff`.
- Do not commit `.env`, `backend/build/`, `backend/.gradle/`, `frontend/node_modules/`, or `frontend/dist/`.

## Verification Rules
- After backend changes: run `./gradlew test` and `./gradlew compileJava` in `pawcare-clinic/backend/`.
- After frontend changes: run `npm run build` in `pawcare-clinic/frontend/`.
- Verify each feature against live MySQL + Backend + Frontend or curl tests and record real outputs in `submission.md`.
