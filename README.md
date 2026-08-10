# Max Salon — Booking & Operations Platform

A full-stack appointment-booking and salon-operations prototype built around a **real local-business opportunity in Boralesgamuwa, Sri Lanka**.

The problem observed is simple: customers may walk in and wait, or arrange appointments through calls/WhatsApp. This project turns that manual workflow into a mobile-friendly booking experience for customers and a single appointment-management queue for salon staff.

> **Portfolio / sales prototype — not an official Max Salon website yet.** Business contact/location details and salon image assets in this repository come from the latest public-listing screenshots/photos supplied by the project author. Staff names, exact service durations, prices and closing times are demo configuration until confirmed by the owner. Image usage should also be confirmed with the business before a commercial launch.

## Real business assets used in the prototype

The refreshed customer UI uses the **Max Salon logo and salon interior photos supplied with the project research** instead of generic stock imagery. The latest supplied Google-listing snapshot is stored under `docs/reference/` for development reference only and is not rendered in the customer UI.

Before using this as an official commercial website, confirm the business owner approves the logo/photo usage and replace or expand the gallery with owner-approved high-resolution assets where possible.

## Why this project exists

Unlike a generic “salon landing page”, this system is designed around an actual operational problem:

```text
Walk-in / call / WhatsApp booking
            ↓
manual availability checking
            ↓
customer waiting + staff coordination
```

The prototype replaces that with:

```text
Customer chooses service
        ↓
backend calculates real available slots
        ↓
customer books a slot
        ↓
appointment stored in MySQL
        ↓
staff sees one operational queue
        ↓
BOOKED → CONFIRMED → IN_PROGRESS → COMPLETED
```

## Core features

### Customer website

- Responsive landing page for the salon
- Business contact, phone, WhatsApp and directions actions
- Service catalogue loaded from the backend
- Booking flow by service, professional, date and available time
- “Any available professional” option
- Availability generated from:
  - service duration
  - staff working hours
  - existing appointments
- Backend conflict check to prevent overlapping bookings
- Booking reference generation
- Booking lookup using reference + phone number
- Current appointment-status display
- Optional customer email and notes
- No mandatory customer account

### Salon administration

- Protected staff/admin login
- PBKDF2 password hashing
- Random expiring server-side session tokens
- Dashboard with appointment counts
- Upcoming appointment queue
- Appointment filtering by date/status
- Appointment lifecycle management:
  - `BOOKED`
  - `CONFIRMED`
  - `IN_PROGRESS`
  - `COMPLETED`
  - `CANCELLED`
  - `NO_SHOW`
- Service create/update/deactivate
- Ability to hide a service from public booking
- Optional service pricing
- Staff create/update/activate/deactivate
- Default schedule generation for new staff

## Technology stack

### Frontend

- React
- TypeScript
- React Router
- Vite
- Responsive CSS

### Backend

- Java 17+
- Spring Boot
- Spring Web
- Spring Data JPA
- Jakarta Validation
- PBKDF2 authentication

### Database

- MySQL 8+

### Development tools

- Git / GitHub
- Maven
- npm
- Postman (optional for API testing)

## Architecture

```text
┌───────────────────────────────────────┐
│ React + TypeScript SPA                │
│                                       │
│ Public routes                         │
│ • Home                                │
│ • Services                            │
│ • Book appointment                    │
│ • Booking lookup                      │
│                                       │
│ Protected admin routes                │
│ • Dashboard                           │
│ • Appointments                        │
│ • Services                            │
│ • Staff                               │
└───────────────────┬───────────────────┘
                    │ HTTP / JSON
                    ▼
┌───────────────────────────────────────┐
│ Spring Boot REST API                  │
│                                       │
│ PublicController                      │
│ AuthController                        │
│ AdminAppointmentController            │
│ AdminCatalogController                │
│                                       │
│ AppointmentService                    │
│ AdminAuthService                      │
└───────────────────┬───────────────────┘
                    │ Spring Data JPA
                    ▼
┌───────────────────────────────────────┐
│ MySQL                                 │
│                                       │
│ admin_users                           │
│ admin_sessions                        │
│ services                              │
│ staff_members                         │
│ staff_schedules                       │
│ appointments                          │
└───────────────────────────────────────┘
```

## Data model

```text
AdminUser
   │
   └──< AdminSession

StaffMember
   │
   ├──< StaffSchedule
   │
   └──< Appointment >── ServiceItem
```

An appointment also stores snapshots of the service name, price and duration so historic appointments do not silently change if the service catalogue is edited later.

## Availability engine

Availability is not a hard-coded list of buttons.

For a selected service/date, the backend:

1. Loads the service duration.
2. Finds one selected professional or all active staff.
3. Loads the relevant working schedule.
4. Loads existing appointments for that staff/date.
5. Generates candidate starts in 30-minute increments.
6. Removes candidates that would overlap an existing non-cancelled appointment.
7. Removes past times for the current date.
8. Returns only bookable slots.

When the customer finally submits the booking, the backend performs the conflict check **again** before saving. This protects against stale availability between viewing a slot and clicking Confirm. A production system under high concurrent load should add database locking or another concurrency-control strategy as an additional safeguard.

## Authentication and authorization

The administration area does not rely on a hard-coded frontend password.

```text
Admin credentials
      ↓
Spring Boot
      ↓
PBKDF2 password verification
      ↓
cryptographically random token
      ↓
server-side session saved with expiry
      ↓
Bearer token returned to React
      ↓
protected admin API calls
```

Admin credentials are seeded from environment variables and are never supposed to be committed to the repository.

## Public API

### Services and staff

```http
GET /api/public/services
GET /api/public/staff
```

### Availability

```http
GET /api/public/availability?serviceId=1&date=2026-08-15
GET /api/public/availability?serviceId=1&staffId=2&date=2026-08-15
```

### Appointments

```http
POST /api/public/appointments
GET  /api/public/appointments/lookup?reference=MAX-ABC123&phone=0771234567
```

## Admin API

### Authentication

```http
POST /api/auth/admin/login
POST /api/auth/admin/logout
```

### Appointments

```http
GET /api/admin/appointments
PUT /api/admin/appointments/{id}/status
```

### Services

```http
GET    /api/admin/services
POST   /api/admin/services
PUT    /api/admin/services/{id}
DELETE /api/admin/services/{id}  # soft-deactivates the service
```

### Staff

```http
GET  /api/admin/staff
POST /api/admin/staff
PUT  /api/admin/staff/{id}
```

Protected endpoints require:

```http
Authorization: Bearer <session-token>
```

## Running locally

### Requirements

- Java 17+
- MySQL 8+
- Node.js 18+
- npm

### 1. Configure backend secrets

PowerShell:

```powershell
$env:DB_USERNAME="root"
$env:DB_PASSWORD="YOUR_MYSQL_PASSWORD"

$env:MAXSALON_ADMIN_NAME="Max Salon Admin"
$env:MAXSALON_ADMIN_EMAIL="admin@maxsalon.local"
$env:MAXSALON_ADMIN_PASSWORD="ChooseAStrongLocalPassword"
```

Optional:

```powershell
$env:DB_URL="jdbc:mysql://localhost:3306/maxsalon?createDatabaseIfNotExist=true&serverTimezone=Asia/Colombo"
$env:APP_ORIGINS="http://localhost:5173"
```

### 2. Start the backend

```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

Backend: `http://localhost:8080`

### 3. Start the frontend

Open another terminal:

```powershell
cd frontend
npm install
npm run dev
```

Frontend: `http://localhost:5173`

Admin login: `http://localhost:5173/admin/login`

## Seed/demo data

On a new empty database, the backend seeds demo data so the workflow can be tested immediately.

Services:

- Haircut — 45 minutes *(demo duration)*
- Shampoo & Conditioning — 30 minutes *(service name grounded in supplied public review information; duration is demo)*
- Hair Threading — 30 minutes *(service name grounded in supplied public review information; duration is demo)*
- Massage — 60 minutes *(service name grounded in supplied public review information; duration is demo)*

Staff:

- Stylist 1 *(demo)*
- Stylist 2 *(demo)*

Demo staff schedules:

- 09:00–18:00 every day

Only the **9:00 AM opening** came from the supplied public listing. The closing time, exact staff capacity and schedules must be confirmed with the owner before any real launch.

## Business information currently used

- **Business:** Max Salon
- **Type:** Beauty salon
- **Address shown in latest supplied listing:** RWH7+579, Neelammahara Rd, Boralesgamuwa
- **Phone:** 077 287 6820
- **Opening time shown in supplied listing:** 9:00 AM
- **Google listing snapshot supplied:** 5.0 rating from 6 reviews
- **Observed current booking behaviour:** walk-in/waiting, call and WhatsApp

See [`BUSINESS_DISCOVERY.md`](BUSINESS_DISCOVERY.md) for the questions to ask before converting this prototype into a real client system.

## Project structure

```text
MaxSalon_Booking_Platform/
│
├── frontend/
│   ├── src/
│   │   ├── components/
│   │   ├── pages/
│   │   ├── api.ts
│   │   ├── business.ts
│   │   └── types.ts
│   └── package.json
│
├── backend/
│   ├── src/main/java/com/maxsalon/booking/
│   │   ├── config/
│   │   ├── controller/
│   │   ├── entity/
│   │   ├── repository/
│   │   └── service/
│   └── pom.xml
│
├── BUSINESS_DISCOVERY.md
├── PROJECT_DEFENSE.md
├── QUICK_TEST.md
├── README.md
└── .gitignore
```

## Current scope / limitations

This is deliberately an MVP for one local salon, not a generic enterprise salon SaaS.

Current limitations:

- No real WhatsApp API integration yet; WhatsApp is a direct contact link.
- No online payment gateway.
- No automated reminders yet.
- Staff schedules currently have backend support and seeded defaults, but no schedule-editor UI yet.
- No walk-in queue screen yet.
- No image/gallery CMS yet.
- No customer account system because it is unnecessary for the first booking flow.
- No production deployment configuration yet.
- The booking service rechecks conflicts before saving, but production-grade simultaneous booking protection should add database-level/concurrency locking.

## Best next features after speaking to the owner

Do **not** add these blindly. Confirm which problems actually matter first.

- WhatsApp booking confirmation/reminders
- Walk-in queue + estimated waiting time
- No-show tracking
- Per-staff service capability
- Per-day schedule editor and time-off blocks
- Gallery / hairstyle portfolio
- Promotions and packages
- Customer visit history
- Owner analytics
- Google Business Profile “Book” integration if feasible
- Production deployment and custom domain

## Why this is portfolio-worthy

This project demonstrates more than page design or CRUD:

- real stakeholder/problem framing
- requirements from an existing business workflow
- responsive frontend development
- React + TypeScript
- API integration
- relational data modelling
- authentication and authorization
- password hashing
- session management
- date/time handling
- scheduling logic
- interval-overlap detection
- server-side slot revalidation at booking time
- persistent business workflow states
- admin dashboard design
- environment-based secrets
- Git/GitHub-ready project structure

## Before selling it

The application should **not** be represented as the salon's official site until the business agrees.

Recommended next step:

1. Show the prototype privately to the owner.
2. Ask the questions in `BUSINESS_DISCOVERY.md`.
3. Replace demo prices/staff/schedules with real data.
4. Agree on scope and price.
5. Test with the owner/staff.
6. Deploy on a real domain only after approval.

## Author

**Nimthaka Perera**  
Software Engineering Undergraduate
