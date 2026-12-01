# Demo script (live demo and video)

Run `java -jar target/Team7_MedicalCenter.jar` and open http://localhost:8080/swagger-ui.html. To switch user, click **Authorize**, then **Logout**, then log in as the next user. The password is `demo123` for everyone.

| # | Who presents | Log in as | Request | What to say |
|---|---|---|---|---|
| 1 | Alejandro | `reception` | `POST /api/patients` with a new patient | Gets ID PAT-0004 automatically |
| 2 | Alejandro | `reception` | `POST /api/patients` with a blank first name and a bad email | **Handled error:** 400, and the body names each wrong field |
| 3 | Alejandro | `reception` | `GET /api/specialists`, then `POST /api/appointments` for specialist 1, tomorrow 11:00, 45 min | Booking works (APT-1007 already occupies tomorrow 10:00) |
| 4 | Alejandro | `reception` | `POST /api/appointments` for specialist 1 at tomorrow 10:00 (same as APT-1007) | **Handled error:** 409 conflict (works any time of day) |
| 5 | Alejandro | `reception` | `POST /api/appointments/{code}/reminder`, then `GET /api/appointments/reminders` | Mock reminder logged |
| 6 | Alesia | `dr.brown` | `POST /api/patients/PAT-0001/lock` | Dr. Brown now holds the edit lock until +15 min |
| 7 | Alesia | `dr.wilson` | `POST /api/patients/PAT-0001/lock` | **Handled error:** 409, being edited by dr.brown until hh:mm |
| 8 | Alesia | `dr.wilson` | `GET /api/patients/PAT-0001` | Read-only view still works (our policy) |
| 9 | Viktoriia | `dr.brown` | `POST /api/cases/dental` for PAT-0001, estimate 150 | Creates DEN-002 with dental fields (teeth) |
| 10 | Viktoriia | `dr.brown` | `DELETE /api/patients/PAT-0001/lock` | Lock released |
| 11 | Viktoriia | `dr.wilson` | `PUT /api/cases/DEN-001/dental-record` | **Handled error:** 403, a podiatrist cannot edit a dental case |
| 12 | Viktoriia | `reception` | `GET /api/cases/DEN-001` | `clinicalRecordHidden: true`, so reception can't see clinical notes |
| 13 | Kohana | `finance` | `GET /api/finance/patients/PAT-0001/summary` | Budget 500, actual 300, remaining 200, paid 250, outstanding 50 |
| 14 | Kohana | `dr.brown` | Lock PAT-0001, then `PUT /api/cases/DEN-002/estimate` with 900 | **Handled error:** 422, budget exceeded |
| 15 | Kohana | `finance` | `POST /api/specialist-payments/calculate` | 108 + 72 = 180 (DEN-002 not paid: not completed) |
| 16 | Kohana | `finance` | `PUT /api/specialist-payments/rule` with `{"type":"PERCENTAGE","value":150}` | **Handled error:** 400, invalid rule |
| 17 | Kohana | `finance` | `GET /api/audit` | Who changed which cost, budget or approval, and when |
| 18 | Kohana | `admin` | `GET /api/dashboard` | Appendix H dashboard |
| 19 | Kohana | `admin` | `GET /api/users`, then `POST /api/users` for `dr.new` | Admin manages accounts (BCrypt password) |
| 20 | Alejandro | `reception` | `GET /api/departments`, then `POST /api/specialists` for `dr.new` | Reception maintains specialists and departments |
| 21 | Alejandro | `admin` | `PUT /api/users/dr.brown/role` with `RECEPTIONIST` | **Handled error:** 422, user is linked to a specialist |
| 22 | Alesia | — | `mvn test` (or `mvn clean package`), open `target/site/jacoco/index.html` | **100 tests** green (88 unit + 12 integration), ~73% instruction coverage |

Sample request bodies:

```json
POST /api/patients
{"firstName":"Anna","lastName":"Lopez","dateOfBirth":"1992-04-01","phone":"+34 611 111 111","email":"anna@example.com","address":"Madrid","emergencyContact":"Luis Lopez"}

POST /api/appointments (free slot — tomorrow 11:00)
{"patientCode":"PAT-0004","specialistId":1,"startTime":"2026-12-02T11:00:00","durationMinutes":45,"type":"Initial consultation","confirmed":true}

POST /api/appointments (conflict with seeded APT-1007 — tomorrow 10:00)
{"patientCode":"PAT-0002","specialistId":1,"startTime":"2026-12-02T10:00:00","durationMinutes":45,"type":"Conflict demo","confirmed":true}

POST /api/users (as admin)
{"username":"dr.new","password":"demo123","fullName":"Dr. New Dentist","role":"DENTIST"}

PUT /api/users/dr.brown/role (as admin — expect 422 while linked to a specialist)
{"role":"RECEPTIONIST"}

POST /api/specialists (as reception, after creating the login)
{"name":"Dr. New Dentist","specialty":"DENTISTRY","username":"dr.new"}

PUT /api/specialists/1 (rename only — always allowed)
{"name":"Dr. Michael Brown","specialty":"DENTISTRY","username":"dr.brown"}

POST /api/cases/dental
{"patientCode":"PAT-0001","estimatedCost":150,"record":{"visitDate":"2026-12-01","diagnosis":"Dental caries","treatmentType":"Restoration","observations":"One cavity","treatmentPlan":"Restoration; follow-up","affectedTeeth":"26","xrayTaken":true}}
```

Change the dates so they're in the future (appointments) or today or earlier (visit dates) on the day you present.
