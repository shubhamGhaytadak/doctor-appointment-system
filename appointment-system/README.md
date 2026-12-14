# Doctor Appointment Booking System

Java 21 · Spring Boot 3 · Hibernate (JPA) · PostgreSQL · JWT (servlet filter) · React + Vite

## Structure
```
appointment-system/
  appointment-backend/    Spring Boot API (port 8080)
  appointment-frontend/   React app (port 3000)
```

## Run the backend (Eclipse)
1. In PostgreSQL create a database:  `CREATE DATABASE appointments;`
2. Edit `appointment-backend/src/main/resources/application.properties` (DB password, JWT secret).
3. Eclipse: File -> Import -> Maven -> Existing Maven Projects -> select `appointment-backend`.
4. Right-click project -> Maven -> Update Project (Force Update). Make sure the project JRE is Java 21.
5. Run `AppointmentApplication.java` as a Java Application. Hibernate creates the tables.
6. A default admin is created: `admin@app.com` / `Admin@123` (change it).

## Run the frontend
```
cd appointment-frontend
npm install
npm run dev
```
Open http://localhost:3000

## Try it
1. Login as admin -> add a doctor.
2. Login as that doctor -> add slots.
3. Register a patient -> search doctors -> book a slot -> cancel it from "My appointments".

## API
| Method | URL | Role |
|---|---|---|
| POST | /api/auth/register, /api/auth/login | public |
| GET | /api/doctors?specialization= | logged in |
| GET | /api/doctors/{id}/slots?date=YYYY-MM-DD | logged in |
| POST/GET/DELETE | /api/slots, /api/slots/me, /api/slots/{id} | DOCTOR |
| POST | /api/appointments | PATIENT |
| PUT | /api/appointments/{id}/cancel | PATIENT |
| PUT | /api/appointments/{id}/complete | DOCTOR |
| GET | /api/appointments/me | PATIENT, DOCTOR |
| POST | /api/admin/doctors | ADMIN |
| GET | /api/admin/reports | ADMIN |

## Design notes
- Double booking is prevented by `@Version` on `Slot` (optimistic locking) plus a `booked` check inside one `@Transactional` method. The losing request gets HTTP 409.
- `JwtAuthFilter` is a servlet filter (`OncePerRequestFilter`) that reads the Bearer token.
- Passwords are hashed with BCrypt; entities are never returned directly, only DTOs (records).

## Tests
```
cd appointment-backend
mvn test
```
In Eclipse: right-click `src/test/java` -> Run As -> JUnit Test.

| Test class | What it proves |
|---|---|
| `AppointmentServiceTest` | booking, cancel, reschedule and complete rules (conflicts, ownership, past slots) |
| `AuthServiceTest` | patient vs doctor registration, doctor approval gate, admin cannot self-register |
| `PatientServiceTest` | a doctor sees a patient's record only through their own appointment |
| `JwtUtilTest` | tokens carry email and role; tampered, expired and foreign-signed tokens are rejected |
| `SlotOptimisticLockingTest` | two concurrent bookings of one slot: only one commit succeeds (H2 in-memory DB) |
