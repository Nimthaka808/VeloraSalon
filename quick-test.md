# Velora Salon — Quick Test Checklist

Use this before pushing or demoing the project.

## 1. Run the app

**Option A — Docker Compose (recommended)**
```powershell
Copy-Item .env.example .env
# Edit .env: set DB_PASSWORD, VELORA_ADMIN_EMAIL, VELORA_ADMIN_PASSWORD,
# and Brevo SMTP values (MAIL_USERNAME, MAIL_PASSWORD, MAIL_FROM)
docker compose up --build
```
- App: http://localhost:3000
- Admin: http://localhost:3000/admin/login

**Option B — Manual (local MySQL + Java + Node)**
```powershell
# terminal 1 (backend)
$env:DB_USERNAME="root"
$env:DB_PASSWORD="YOUR_MYSQL_PASSWORD"
$env:DB_URL="jdbc:mysql://localhost:3306/velora?createDatabaseIfNotExist=true&serverTimezone=Asia/Colombo"
$env:APP_ORIGINS="http://localhost:5173"
$env:VELORA_ADMIN_NAME="Velora Salon Admin"
$env:VELORA_ADMIN_EMAIL="admin@velora.local"
$env:VELORA_ADMIN_PASSWORD="ChangeThisForLocalTesting123!"
cd backend
.\mvnw.cmd spring-boot:run

# terminal 2 (frontend)
cd frontend
npm install
npm run dev
```
- App: http://localhost:5173
- Admin: http://localhost:5173/admin/login

> Admin is seeded only on the first run for that email. Changing the env password later does not update the existing DB user.

## 2. Public booking flow

- Home page loads.
- Services page loads services from the backend.
- Open **Book**.
- Select a service, choose a future date, and pick an available time.
- Book as **Any available professional** or a specific person.
- Enter name + **email** (example: `customer@example.com`) and confirm.
- A reference like `VEL-ABC123` is shown.
- Open **My booking**.
- Enter the reference + the same **email**.
- Booking details load.
- Click **Cancel this appointment** and confirm; status becomes `CANCELLED` and the slot becomes available again.

## 3. Conflict / availability check

- Try to book the same service/date/staff/time as an existing non-cancelled appointment.
- The taken slot should not be offered; a direct conflicting request should be rejected.

## 4. Admin flow

Log in with the admin email/password you configured.

- Dashboard shows appointment counts.
- The new appointment appears in the appointments table.
- Change status: `BOOKED -> CONFIRMED -> IN_PROGRESS -> COMPLETED`.
- The customer lookup page reflects the updated status.
- Create/edit a service; hide a service by setting it inactive (it should disappear from public booking).
- Add a staff member; the new staff member appears in booking options.

## 5. Email confirmation (required for the full demo)

The backend sends a confirmation email on booking and a cancellation email when a booking is cancelled. Brevo SMTP must be configured before starting:

1. Create a Brevo account and an SMTP key (Brevo dashboard -> SMTP & API).
2. Verify a sender address in Brevo (Senders -> verify a single sender).
3. In `.env` set:
   - `MAIL_ENABLED=true`
   - `MAIL_HOST=smtp-relay.brevo.com`
   - `MAIL_PORT=587`
   - `MAIL_USERNAME=<your Brevo SMTP login>`
   - `MAIL_PASSWORD=<your Brevo SMTP key>`
   - `MAIL_FROM=<a sender you verified in Brevo>`
   - `MAIL_FROM_NAME=Velora Salon`
4. Start / restart the app. If credentials are missing, the backend refuses to start with a clear error.
5. Make a booking with your own email and confirm the confirmation email arrives (also check spam). Cancel it and confirm the cancellation email arrives too.

## 6. Automated checks

```powershell
cd backend
.\mvnw.cmd test
```

```powershell
cd frontend
npm run build
```

Note: the backend targets Java 17. If you run tests on a newer JDK (e.g. 24), the Mockito-based `AppointmentServiceTest` may fail due to inline-mock/Byte Buddy compatibility; the integration and rate-limiter tests should still pass. Use JDK 17 for a clean test run.

## 7. Before pushing

```powershell
git status --ignored
```

Confirm these are not tracked/committed: `.env`, `node_modules/`, `frontend/dist/`, `backend/target/`, real passwords.