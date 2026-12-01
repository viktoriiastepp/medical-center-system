# Medical Center Management System

A Spring Boot 3 REST API for a medical center with dentistry and podiatry. It handles patients, appointments, specialty-specific clinical records, budgets, invoices and payments, specialist payouts, an edit lock on patient records, and an audit log.

**Git repository:** `https://github.com/viktoriiastepp/medical-center-system.git`

## Build and run

Requires Java 21 and Maven (IntelliJ includes Maven).

```bash
mvn clean package          # compiles, runs all tests, builds target/TeamName_MedicalCenter.jar
java -jar target/TeamName_MedicalCenter.jar
```

Then open **http://localhost:8080/swagger-ui.html**, click **Authorize**, and log in with one of the demo accounts below.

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
```

The coverage report is written to `target/site/jacoco/index.html`.

- 72 unit tests (JUnit 5 + Mockito) on the service layer, in `src/test/java/com/medicalcenter/service`
- 8 integration tests (`@SpringBootTest`), in `src/test/java/com/medicalcenter/integration`, including a two-thread record-lock test

## Architecture

```
controller  ->  service  ->  repository  ->  H2 (in memory)
   (thin)     (all rules)   (Spring Data JPA)
```

| Package | Contents |
|---|---|
| `controller` | REST endpoints. No business rules. |
| `service` | Every business rule: overlaps, budgets, payments, locking, access |
| `service.payment` | `PaymentRule` strategy: `PercentageRule`, `FixedFeeRule` |
| `service.notification` | `NotificationSender` interface and the mock `LoggingNotificationSender` |
| `repository` | Spring Data JPA repositories |
| `model` | Entities and enums. `ClinicalRecord` is abstract, with `DentalRecord` and `PodiatryRecord` subclasses |
| `dto` | Request and response records with Bean Validation |
| `exception` | `MedicalCenterException` hierarchy, `ErrorResponse`, `GlobalExceptionHandler` |
| `security` | HTTP Basic login, BCrypt, current-user lookup |
| `config` | Clock, Swagger and startup sample data |

## Key design decisions

- **Record locking.** We combine both accepted approaches. A `RecordLock` row is checked inside a `@Transactional` service method, with a 15-minute timeout. A unique constraint on `patientId` makes sure two simultaneous requests can never both get the lock. `@Version` on `Patient` and `MedicalCase` adds optimistic locking as a second safety net.
- **Read-only access while locked.** It is allowed. Anyone can view a locked record, but only the lock holder can change it. A receptionist may need contact details while a dentist is editing.
- **Money.** `BigDecimal` with 2 decimals, rounded half-up. Budget, invoice and payment are separate classes (Appendix E).
- **Payment eligibility.** Only cases that are both `COMPLETED` and `APPROVED` are paid.
- **Access control.** Enforced in the service layer (`AccessControlService`), not only in the API. A podiatrist cannot edit a dental case, and receptionists and finance staff never receive clinical notes.

## Sample data

This loads at startup and is all invented. It follows the John Smith scenario from the brief: two specialties, one patient with several cases, and the numbers from Appendices E and F (€300 charged, €250 paid, €200 budget remaining, €50 outstanding, and specialist payments of €108 + €72 = €180).
