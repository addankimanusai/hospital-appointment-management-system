# REST API

Swagger UI is available at `/swagger-ui/index.html`. OpenAPI JSON is at `/v3/api-docs`. Send the token from login or registration as `Authorization: Bearer <token>` for protected endpoints. Paginated lists accept `page`, `size` and `sort`. Dates used for filtering are UTC dates.

| Method | Endpoint | Access |
| --- | --- | --- |
| POST | /api/auth/register | Public, creates patient |
| POST | /api/auth/login | Public |
| GET, PUT | /api/profile | Signed-in owner |
| GET | /api/doctors, /api/doctors/{id} | Signed in |
| POST | /api/doctors | Administrator |
| PUT, DELETE | /api/doctors/{id} | Administrator, DELETE deactivates |
| GET | /api/patients | Administrator |
| GET, PUT | /api/patients/{id} | Administrator or owning patient |
| GET | /api/doctors/{id}/availability | Signed in |
| POST | /api/doctors/{id}/availability | Owning doctor |
| DELETE | /api/doctors/{id}/availability/{slotId} | Owning doctor, open slots |
| GET | /api/departments | Signed in |
| POST, PUT | /api/departments, /api/departments/{id} | Administrator |
| GET | /api/appointments, /api/appointments/{id} | Scoped by role and ownership |
| POST | /api/appointments | Patient |
| PUT | /api/appointments/{id}/reschedule | Owning patient |
| PATCH | /api/appointments/{id}/cancel | Owning patient |
| PATCH | /api/appointments/{id}/status | Assigned doctor |
| GET | /api/dashboard/{role} | Matching role |

Send a numeric `slotId` when booking or rescheduling. A doctor uses `status` with a permitted transition. Valid slot start strings use the ISO local date-time format and are interpreted as UTC. Errors from the service use a JSON `message` field.

