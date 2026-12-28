# Velora Salon - Booking & Operations Platform

A full-stack salon appointment-booking and operations system built as a portfolio project. It models a real local-salon workflow: customers book online, and staff manage a single appointment queue from an admin dashboard.

> **Portfolio concept demo.** The name, contact details, images, prices, staff, and schedules are fictional. The workflow is based on common local salon operations.

## What it solves

Many local salons handle bookings through walk-ins, calls, and messages. That creates double-bookings, waiting, and manual schedule juggling.

This project replaces that with:
- customers picking a service, professional (or "any available"), date, and a real available time slot;
- backend slot generation + conflict checks before saving;
- a staff/admin queue with a clear appointment lifecycle.

## Screenshots

![Home](docs/screenshots/01-home.png)
![Booking slots](docs/screenshots/02-booking-slots.png)
![Booking confirmed](docs/screenshots/03-booking-confirmed.png)
![Email confirmation](docs/screenshots/04-email-confirmation.png)
![Admin appointments](docs/screenshots/05-admin-appointments.png)
![My booking](docs/screenshots/06-booking-lookup.png)

## Features

**Customer**
- Browse services (loaded from the backend)
- See real availability based on service duration, staff schedules, and existing appointments
- Book an appointment (no customer account required)
- Receive a booking reference (`VEL-...`)
- Look up a booking with **reference + email**
- Cancel a booking online while it is `BOOKED` or `CONFIRMED`
- Email confirmation on booking and cancellation (via Brevo HTTPS API)

**Admin**
- Secure admin login (PBKDF2 password hashing + expiring server-side session tokens)
- Dashboard counts and upcoming appointment queue
- Filter appointments by date/status and update status: `BOOKED -> CONFIRMED -> IN_PROGRESS -> COMPLETED` (or `CANCELLED` / `NO_SHOW`)
- Manage services (create/edit/deactivate/hide from public booking)
- Manage staff (create/edit/activate/deactivate, with default schedule)

## Tech stack

- **Frontend:** React 18, TypeScript, Vite, React Router
- **Backend:** Java 17, Spring Boot 3 (Web, Data JPA, Validation, Mail)
- **Database:** MySQL 8 (runtime), H2 (tests)
- **Email:** Brevo transactional email API (HTTPS)
- **Dev/ops:** Docker Compose, Nginx (frontend container), Maven wrapper, GitHub Actions CI

## How it works (key engineering points)

- **Real availability:** slots are generated in 30-minute steps from staff working hours, service duration, and existing non-cancelled appointments; past times are excluded.
- **Double-booking protection:** the backend re-checks conflicts on submit and locks the staff schedule row (`SELECT ... FOR UPDATE`) during booking creation to serialize concurrent requests for the same staff/day.
- **Auth:** admin credentials are seeded from environment variables (never committed). Passwords are PBKDF2-hashed; sessions are random tokens stored server-side with expiry.
- **Rate limiting:** in-memory sliding-window limits on login/booking/lookup/cancel (suitable for a single-instance demo; a shared store like Redis would be used for multi-instance production).
- **Safe snapshots:** appointments store service name/price/duration so history doesnâ€™t change when catalogue items are edited.

## Run locally

### Option A â€” Docker Compose (recommended)

Prerequisites: Docker Desktop.

1. Create your env file:
   ```powershell
   Copy-Item .env.example .env
   ```
2. Edit `.env` and set:
   - `DB_PASSWORD` (any strong local password)
   - `VELORA_ADMIN_EMAIL`
   - `VELORA_ADMIN_PASSWORD` (use a strong password)
   - Brevo values (`MAIL_API_KEY`, `MAIL_FROM`) â€” see **Email confirmations** below
3. Start the app:
   ```powershell
   docker compose up --build
   ```
4. Open:
   - App: http://localhost:3000
   - Admin: http://localhost:3000/admin/login
   - API: http://localhost:8080/api/public/services

Stop with `docker compose down` (add `-v` to also remove the MySQL volume).

Published ports are bound to `127.0.0.1` by design; expose the app publicly through a TLS reverse proxy in front of the frontend container.

The same `backend/Dockerfile` and `frontend/Dockerfile` can be deployed to a container platform (e.g. Railway) without Docker Compose: provision MySQL, build both Dockerfiles as separate services, set `PORT` (injected by the host), `BACKEND_UPSTREAM` on the frontend (the backend service's internal host:port), and `APP_ORIGINS`, `DB_*`, `VELORA_ADMIN_*`, `MAIL_*` on the backend. The frontend's Nginx templates substitute `PORT` and `BACKEND_UPSTREAM` at container startup, so `/api/**` is reverse-proxied to the backend internally.

### Option B â€” Run without Docker

Prerequisites: Java 17+, Node.js 18+, MySQL 8+ running locally.

1. Set backend environment variables (PowerShell):
   ```powershell
   $env:DB_USERNAME="root"
   $env:DB_PASSWORD="YOUR_MYSQL_PASSWORD"
   $env:DB_URL="jdbc:mysql://localhost:3306/velora?createDatabaseIfNotExist=true&serverTimezone=Asia/Colombo"
   $env:APP_ORIGINS="http://localhost:5173"
   $env:VELORA_ADMIN_NAME="Velora Salon Admin"
   $env:VELORA_ADMIN_EMAIL="admin@velora.local"
   $env:VELORA_ADMIN_PASSWORD="ChangeThisForLocalTesting123!"
   ```
2. Start backend:
   ```powershell
   cd backend
   .\mvnw.cmd spring-boot:run
   ```
3. Start frontend (new terminal):
   ```powershell
   cd frontend
   npm install
   npm run dev
   ```

- Frontend: http://localhost:5173
- Admin: http://localhost:5173/admin/login

> The admin account is seeded only the first time that email does not exist in the database. Changing the password env var later does not update an existing DB user.

## Email confirmations (Brevo API, required for the demo)

Booking confirmation and cancellation emails are part of the booking flow. The backend sends them via Brevo's transactional HTTPS API (port 443), which works on hosts that block outbound SMTP.

1. Create a free [Brevo](https://www.brevo.com/) account.
2. In Brevo, go to **SMTP & API â†’ API Keys** and generate a new API key (copy it once).
3. Verify a sender address in Brevo (**Senders â†’ verify a single sender**).
4. Set these values in `.env` (Docker) or your shell env (manual run):

```env
MAIL_ENABLED=true
MAIL_API_KEY=your-brevo-api-key
MAIL_FROM=your-verified-sender@example.com
MAIL_FROM_NAME=Velora Salon
```

Notes:
- `MAIL_API_KEY` is a Brevo **API key** (not the SMTP key / not your account password).
- `MAIL_FROM` must be a sender/address youâ€™ve verified in Brevo.
- The backend fails fast on startup if `MAIL_ENABLED=true` but `MAIL_API_KEY` is missing, so you wonâ€™t silently run without confirmations.
- Set `MAIL_ENABLED=false` only if you deliberately want to run without emails (e.g. offline testing); tests disable mail automatically.

## Tests / verification

Backend tests (uses H2, no MySQL needed):
```powershell
cd backend
.\mvnw.cmd test
```

Frontend production build:
```powershell
cd frontend
npm run build
```

Manual smoke test checklist: see [`quick-test.md`](quick-test.md).

## API (summary)

Public:
```http
GET  /api/public/services
GET  /api/public/staff
GET  /api/public/availability?serviceId=1&date=2026-08-15&staffId=2
POST /api/public/appointments
GET  /api/public/appointments/lookup?reference=VEL-ABC123&email=customer@example.com
POST /api/public/appointments/cancel   # { "reference": "VEL-ABC123", "email": "customer@example.com" }
```

Admin (Bearer token):
```http
POST /api/auth/admin/login
POST /api/auth/admin/logout
GET  /api/admin/appointments
PUT  /api/admin/appointments/{id}/status
GET/POST/PUT/DELETE /api/admin/services
GET/POST/PUT        /api/admin/staff
```

## Project structure

```text
backend/    Spring Boot API, JPA entities, services, tests
frontend/   React + TypeScript SPA (public site + admin pages)
```

## Notes

- This is a portfolio demo, not a production deployment for a real business.
- For a real multi-instance deployment, rate limiting/session storage should move to a shared store (e.g. Redis) and provider credentials should be managed as secrets.



