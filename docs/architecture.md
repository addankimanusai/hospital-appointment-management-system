# Architecture

The Vite client calls JSON endpoints with Axios. React Router controls navigation based on the signed-in profile. Spring Security verifies bearer JWTs and the service reloads each account for active status, role and ownership checks. The controller validates request DTOs, and the service maps entities to response DTOs before leaving the transaction.

A booking locks its availability row, checks active reservations, then writes an appointment referencing that row. A unique reservation constraint provides a second guard. Cancellation and rejection clear the reservation. Rescheduling replaces the reservation in one transaction and moves the appointment back to pending. Appointment updates lock the appointment row to serialize changes to its state.

MySQL stores deployed data, Flyway manages migrations, and H2 in MySQL compatibility mode backs the automated integration tests.

