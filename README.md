# Medical Center Management System

A Spring Boot 3 REST API for a medical center with dentistry and podiatry. It handles patients, appointments, specialty-specific clinical records, budgets, invoices and payments, specialist payouts, an edit lock on patient records, an audit log, and admin/reception account and specialist maintenance.

**Git repository:** `https://github.com/viktoriiastepp/medical-center-system.git`

## Build and run

Requires Java 21 and Maven (IntelliJ includes Maven).

```bash
mvn clean package          # compiles, runs all tests, builds target/Team7_MedicalCenter.jar
java -jar target/Team7_MedicalCenter.jar
```

Then open the form UI at **http://localhost:8080/** (type fields like a desk app), or Swagger at **http://localhost:8080/swagger-ui.html**.

Data is stored in an **in-memory H2 relational database** inside the process (`jdbc:h2:mem:medicalcenter`). While the app is running, **administrators** can open **http://localhost:8080/h2-console** (sign in as `admin` / `demo123` when the browser asks; then JDBC URL `jdbc:h2:mem:medicalcenter`, user `sa`, blank password) to browse the tables.

| Role | Username | Password |
|---|---|---|
| Receptionist | `reception` | `demo123` |
| Dentist (Dr. Michael Brown) | `dr.brown` | `demo123` |
| Podiatrist (Dr. Sarah Wilson) | `dr.wilson` | `demo123` |
| Finance | `finance` | `demo123` |
| System administrator | `admin` | `demo123` |

The demo password comes from `app.demo-password` and can be changed with the `DEMO_PASSWORD` environment variable. Passwords are stored only as BCrypt hashes.

## Tests and coverage

```bash
mvn test
# or a full build with the JAR:
mvn clean package
```

The coverage report is written to `target/site/jacoco/index.html`.

- **88 unit tests** (JUnit 5 + Mockito) on the service layer, in `src/test/java/com/medicalcenter/service` (counts toward the required unit-test total; above the required 25)
- **12 integration tests** (`@SpringBootTest`), in `src/test/java/com/medicalcenter/integration`, including two-thread record-lock races (fresh lock and expired-lock takeover)
- **101 tests in total**; JaCoCo **line coverage of `com.medicalcenter.service`: 82.3%** (required ≥70%; see `target/site/jacoco/index.html`)

## Main API areas

| Area | Base path | Notes |
|---|---|---|
| Auth | `GET /api/me` | Who is logged in |
| Patients | `/api/patients` | Register, search, update (update needs a record lock) |
| Record lock | `/api/patients/{code}/lock` | Acquire / status / release (Appendix G) |
| Appointments | `/api/appointments` | Book, reschedule, status, mock reminders |
| Specialists & departments | `/api/specialists`, `/api/departments` | List for everyone; create/update for reception/admin |
| Cases | `/api/cases` | Dental and podiatry cases and clinical records |
| Finance | `/api/finance` | Patient budget, payments, invoices, summary |
| Specialist payments | `/api/specialist-payments` | Payment rule and payouts |
| Audit | `/api/audit` | Cost/budget/approval changes |
| Dashboard | `/api/dashboard` | Admin overview (Appendix H) |
| Users | `/api/users` | Admin only: list, create (BCrypt), change role |

Unsupported HTTP methods return **405** with the standard JSON error body. Business conflicts (lock, duplicate, appointment overlap) return **409**. Illegal operations (budget exceeded, bad specialty/login change) return **422**.

## Architecture

```
controller  ->  service  ->  repository  ->  H2 (in memory)
   (thin)     (all rules)   (Spring Data JPA)
```

| Package | Contents |
|---|---|
| `controller` | REST endpoints. No business rules. |
| `service` | Every business rule: overlaps, budgets, payments, locking, access, user/specialist admin |
| `service.payment` | `PaymentRule` strategy: `PercentageRule`, `FixedFeeRule` |
| `service.notification` | `NotificationSender` interface and the mock `LoggingNotificationSender` |
| `repository` | Spring Data JPA repositories |
| `model` | Entities and enums. `ClinicalRecord` is abstract, with `DentalRecord` and `PodiatryRecord` subclasses |
| `dto` | Request and response records with Bean Validation |
| `exception` | `MedicalCenterException` hierarchy, `ErrorResponse`, `GlobalExceptionHandler` |
| `security` | HTTP Basic login, BCrypt, current-user lookup |
| `config` | Clock, Swagger and startup sample data |

## Key design decisions

- **Record locking.** A `RecordLock` row is checked inside a `@Transactional` service method, with a 15-minute timeout. A unique constraint on `patientId` stops two simultaneous *creates*. `@Version` on `RecordLock` stops two users both taking over an *expired* lock at once (optimistic locking → HTTP 409). `@Version` on `Patient` and `MedicalCase` adds a second safety net for edits.
- **Read-only access while locked.** It is allowed. Anyone can view a locked record, but only the lock holder can change it. A receptionist may need contact details while a dentist is editing.
- **Money.** `BigDecimal` with 2 decimals, rounded half-up. Budget, invoice and payment are separate classes (Appendix E).
- **Budgets are per patient, not per case.** Appendix E shows one patient budget that all of that patient's cases share. Case estimates must fit the remaining patient budget; a patient with no budget set is not limited (finance can set one later with `PUT /api/finance/patients/{code}/budget`). Per-case approved budgets from Appendix D are represented as the case estimate after approval, not as a separate budget entity.
- **No image or file uploads.** Dental and podiatry records use an `xrayTaken` flag and text fields. Uploads were skipped to avoid the extra attack surface (content-type allow-lists, size limits, safe storage names) within the project timeframe; clinical content stays structured fields in the database.
- **Payment eligibility.** Only cases that are both `COMPLETED` and `APPROVED` are paid.
- **Access control.** Enforced in the service layer (`AccessControlService`), not only in the API. A podiatrist cannot edit a dental case, and receptionists and finance staff never receive clinical notes.
- **Admin and reception maintenance.** `ADMIN` manages accounts via `/api/users` (list, create with BCrypt password, change role). Usernames are trimmed before the duplicate check. A role change is refused (422) if the user is linked to a specialist. Reception maintains specialists and departments via `/api/specialists` and `/api/departments` (departments are the specialty types). Renaming a specialist is always allowed; changing specialty or linked login is refused (422) if they already have cases or appointments, so existing cases stay editable.

## Sample data

This loads at startup and is all invented. It follows the John Smith scenario from the brief: two specialties, one patient with several cases, and the numbers from Appendices E and F (€300 charged, €250 paid, €200 budget remaining, €50 outstanding, and specialist payments of €108 + €72 = €180).

Appointments include **APT-1007**: Dr. Brown tomorrow at 10:00, so the conflict demo returns **409** at any time of day (not 400 "must be in the future").
