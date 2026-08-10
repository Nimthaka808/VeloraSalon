# Max Salon — Project Defense Notes

Use this after you have worked through the code. Do not memorize answers you do not understand.

## One-sentence description

A full-stack salon booking and operations platform that converts phone/WhatsApp/walk-in appointment handling into an availability-aware booking workflow and a staff administration dashboard.

## Core architecture

```text
React + TypeScript SPA
        |
        | HTTP / JSON
        v
Spring Boot REST API
        |
        | Spring Data JPA
        v
MySQL
```

## Important engineering decisions

### Why no customer account?
For a small salon, forcing account creation creates unnecessary friction. A customer books using contact details and receives a reference code; lookup requires the reference plus the same phone number.

### Why store appointment snapshots?
The appointment stores the service name, price and duration at booking time. If the salon later edits the service catalogue, old appointment records still reflect what was booked then.

### How is double booking prevented?
The backend generates available slots from a staff member's working schedule, service duration and existing non-cancelled appointments. On final booking it checks again before saving, so a stale frontend slot is rejected. Under genuinely simultaneous production traffic, I would add database locking or another concurrency-control mechanism because a check-then-save sequence alone is not a perfect distributed lock.

### Why calculate availability on the backend?
The backend is the source of truth for schedules and appointments. Frontend-only checks can become stale or be bypassed.

### How does admin authentication work?
The admin password is hashed using PBKDF2. Successful login creates a random expiring server-side session token. Protected endpoints validate that token before returning or modifying operational data.

### Why is this different from FoodDel?
FoodDel centres on menu/cart/order flows. Max Salon centres on scheduling: durations, staff capacity, time-slot conflict detection, appointment state transitions and a business operations dashboard.

## End-to-end flow to be able to explain

```text
Customer chooses service
        ↓
React requests availability
        ↓
Spring loads service duration
        ↓
Spring loads staff schedule
        ↓
Spring loads existing appointments
        ↓
Available slots calculated
        ↓
Customer chooses one
        ↓
POST /api/public/appointments
        ↓
Backend re-validates the slot
        ↓
Appointment persisted in MySQL
        ↓
Reference returned to React
        ↓
Admin can confirm / progress / complete it
```
