# CareConnect

CareConnect is a Java full-stack portfolio project for scheduling fictional hospital appointments. It brings doctor availability, booking and appointment status into a shared system for patients, doctors and administrators.

| Role | Capabilities |
| --- | --- |
| Patient | Register, search by doctor or department, book an available slot, reschedule or cancel an upcoming appointment, and edit the profile |
| Doctor | Create availability, see assigned appointments, confirm or reject requests and complete appointments once their start time has passed |
| Administrator | Manage doctors, patients and departments, filter appointments and see counts by status |

**Stack** Java 17, Spring Boot, Spring Data JPA, Hibernate, Spring Security, JWT, BCrypt, Flyway, MySQL, H2, Maven, React, Vite, Tailwind CSS, React Router, Axios, Lucide, Recharts, Swagger UI, Docker and GitHub Actions.

## Architecture

See [architecture](docs/architecture.md), [database design](docs/database-design.md), [API documentation](docs/api-documentation.md) and the [interview guide](docs/interview-guide.md).

```mermaid
flowchart LR
    React["React UI"] -->|JSON and bearer JWT| Spring["Spring Boot REST API"]
    Spring --> JPA["Spring Data JPA"]
    JPA --> MySQL["MySQL 8"]
    Flyway --> MySQL
```

## Local setup

1. Copy `.env.example` to `.env`. Set database and root passwords and a random JWT secret of at least 32 bytes. Set `ADMIN_EMAIL` and `ADMIN_PASSWORD` to provision a private administrator at startup.
2. Run `docker compose up --build` at the repository root.
3. Copy `frontend/.env.example` to `frontend/.env`. From `frontend`, run `npm install` and `npm run dev`.
4. Open [CareConnect](http://localhost:5173) or [Swagger UI](http://localhost:8080/swagger-ui/index.html).
5. To use local Maven and MySQL instead of Docker, create the `careconnect` database, export the backend environment variables, then run `.\mvnw.cmd spring-boot:run` on Windows or `sh mvnw spring-boot:run` inside `backend`.

## Demo access

Set `DEMO_PASSWORD` in the backend environment before the first startup against a fresh demo database. Use a password dedicated to that demonstration. Docker Compose reads it from the project `.env`. It seeds five departments, ten doctors, twenty patients and thirty appointments with additional open slots. The accounts use the chosen demo password.

| Role | Demo email |
| --- | --- |
| Read-only administrator | `admin@careconnect.example` |
| Doctor | `doctor1@careconnect.example` |
| Patient | `patient1@careconnect.example` |

Public sign-ups create patient accounts only. Demo accounts and app workflows are for fictional data. Demo time slots use offsets from initial seeding and eventually expire.

## Tests

From `backend`, run `.\mvnw.cmd verify` on Windows or `sh mvnw verify` on Linux. The integration tests exercise the real authentication filter, Flyway migrations, H2 database and appointment APIs through MockMvc. From `frontend`, run `npm run build` after installing dependencies.

## Deployment configuration

The backend Dockerfile can be deployed on Railway or Render. Use a managed MySQL 8 instance and set `DB_URL`, `DB_USER`, `DB_PASSWORD`, `JWT_SECRET` and `FRONTEND_ORIGIN`. Use the provider's HTTPS frontend origin, and follow its database TLS configuration. Set the frontend project root to `frontend` in Vercel and give it `VITE_API_URL=https://<backend-domain>/api`. The Vercel rewrite handles direct links to React Router routes. Configure Git integration on both providers for automatic deployment from `main`.

Live URLs and screenshots are pending verification.

## Known limitations

Sessions are held in browser memory and require sign-in after a reload. The application stores scheduling information only and has no reminders, medical-record functionality or appointment duration management. Browser times are displayed locally, while the appointment date filter uses UTC. Features for a future release include reminders and a provider-specific deployment smoke test.

Developed by Addanki Manu Sai.

