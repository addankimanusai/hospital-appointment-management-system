# Interview guide

## 60-second introduction

I built CareConnect, a hospital appointment scheduling project with Java, Spring Boot, React and MySQL. A patient can find a doctor and request an open time. Doctors publish their availability and handle requests, while administrators manage departments and see appointment activity. The API uses JWT authentication and checks ownership in the service layer. The most important part is preventing two patients from taking the same time. The backend locks the availability row inside a transaction, and MySQL also enforces a unique reservation constraint. Flyway manages the schema and MockMvc integration tests exercise booking, access control and concurrent requests.

## Five-minute walkthrough

1. **0:00–1:00** Explain the scheduling problem and walk through the patient, doctor and administrator dashboards.
2. **1:00–2:00** Trace doctor search from React and Axios through ClinicController and ClinicService to the doctor repository.
3. **2:00–3:00** Walk through login, BCrypt, JWT issuance and verification, and the account ownership check.
4. **3:00–4:00** Draw the appointment and availability relationship. Explain the pessimistic lock, reservation constraint and cancellation.
5. **4:00–5:00** Show the migration, concurrent booking test, Dockerfile and provider environment settings. Describe current verification and deployment status accurately.

## Project questions

### 1. Why Java?

Java provides strong typing for domain objects such as Appointment and has a mature tooling ecosystem.

### 2. Why Spring Boot?

Starters and auto-configuration wire the web, persistence and security layers around the application.

### 3. How do Spring and Spring Boot relate?

Spring supplies capabilities such as dependency injection and transaction management. Spring Boot configures and packages those capabilities with conventions.

### 4. How do Spring Data JPA and Hibernate relate?

Spring Data JPA provides repository interfaces. Hibernate implements the JPA persistence API behind those repositories.

### 5. What is inversion of control?

Spring creates and manages application objects such as ClinicService and its repositories.

### 6. What is dependency injection?

ClinicService declares its constructor dependencies, and Spring supplies those objects when it creates the service.

### 7. What makes the API RESTful?

Routes identify resources such as appointments and use HTTP methods such as GET to read and PATCH to change status.

### 8. What does the controller do?

ClinicController binds URLs and JSON, validates DTOs and delegates operations to ClinicService.

### 9. What does the service do?

ClinicService applies business rules and owns transaction boundaries.

### 10. What does the repository do?

Repositories provide persistence operations and custom queries, including the pessimistic slot lock.

### 11. Why use DTOs?

Requests defines allowed inputs and Views defines outgoing fields, which keeps password hashes out of the response.

### 12. What is a JWT?

A signed token holds the account ID, issuer and expiration. The client supplies it on protected requests.

### 13. How are JWTs verified?

Spring Security’s resource server validates the HS256 signature, issuer and token timestamps.

### 14. Where are roles checked?

ClinicService reloads the account and checks its persisted role before role-specific operations.

### 15. How are passwords protected?

BCrypt hashes passwords before storage. Login compares the incoming password against the stored hash.

### 16. Can a visitor register as a doctor or admin?

The registration service assigns PATIENT. Administrator bootstrap uses environment variables. Only an administrator can create doctors.

### 17. How are validation errors handled?

Jakarta annotations validate inputs, and ApiErrors maps invalid fields to an HTTP 400 response.

### 18. Why use @Transactional?

A transaction groups related entity changes. A booking or reschedule rolls back when reservation fails.

### 19. How is double-booking prevented?

The transaction locks the availability slot and checks for current reservations. A unique constraint protects the reserved slot column.

### 20. Why store both slot and reserved slot?

Slot preserves the historical appointment time. Reserved slot tracks whether the booking occupies that time.

### 21. What happens during rescheduling?

The service locks the appointment, validates ownership and time, then replaces the reservation and resets status to PENDING.

### 22. What happens when a patient cancels?

The service changes status to CANCELLED and clears the reservation so another patient can use the time.

### 23. How does an appointment become completed?

Its assigned doctor can mark it completed after it is confirmed and the slot start time has passed.

### 24. How is patient history protected?

The service checks the patient account ID and scopes paginated queries to the signed-in patient.

### 25. How do frontend and backend communicate?

Axios sends JSON over HTTP and attaches the bearer token after authentication.

### 26. How is the database connected?

Spring Boot configures the JDBC datasource with DB_URL, DB_USER and DB_PASSWORD.

### 27. How is the schema reproduced?

Flyway applies versioned SQL migrations. Hibernate validates the expected schema at startup.

### 28. Why use H2 in tests?

H2 gives integration tests an in-memory database without provisioning an external service.

### 29. How is concurrency tested?

Two MockMvc booking requests share a start latch and target the same slot. The test expects one 201 and one 409.

### 30. How does deployment work?

A multi-stage Docker build packages Spring Boot. Vercel serves the Vite build, and environment variables connect the API to MySQL.

### 31. What was a design challenge?

Keeping historical appointments and independently tracking whether a time slot can be reused. The separate reservation foreign key serves that purpose.

### 32. How are demo administrative actions controlled?

Seeded administrator accounts carry a persisted read-only flag. Service methods check it before administrative writes.


