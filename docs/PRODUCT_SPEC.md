# Product Spec — Max Salon Booking & Operations Prototype

## 1. Business problem

Known current behaviour is a mixture of walk-in waiting, phone calls and WhatsApp appointment handling. The prototype tests whether a simple online booking layer can reduce customer waiting and give staff one operational view of appointments.

## 2. Users

### Customer
Wants to understand available services and reserve a suitable time without waiting for a reply to a message or arriving blindly.

### Salon staff / owner
Wants to see appointments, avoid overlapping bookings, confirm customers, manage service information and control which staff can receive bookings.

## 3. MVP functional requirements

### Public
- Display salon identity, address, phone, WhatsApp and directions.
- Display active services from the database.
- Choose service, optional professional, date and available time.
- Never offer a slot that overlaps a known active appointment for that professional.
- Recheck availability when the booking is submitted.
- Save the appointment and issue a human-readable reference.
- Let a customer retrieve a booking using reference + phone.
- Show current appointment status.

### Admin
- Authenticate using backend-verified credentials.
- View all appointments.
- Filter appointments by date and status.
- Change appointment lifecycle status.
- Manage services and public visibility.
- Manage staff and whether they accept bookings.

## 4. Non-functional requirements

- Mobile-friendly public UI.
- No secrets committed to Git.
- Server-side authorization for admin operations.
- Passwords stored as PBKDF2 hashes, not plaintext.
- Validation on public booking inputs.
- Backend remains the source of truth for availability.
- Clear separation between real business facts and prototype assumptions.

## 5. Primary user flow

```text
Home
  ↓
Services
  ↓
Choose service
  ↓
Choose professional (or any)
  ↓
Choose date
  ↓
GET calculated availability
  ↓
Choose slot
  ↓
Enter name + phone
  ↓
POST appointment
  ↓
Backend rechecks conflict
  ↓
Save
  ↓
Booking reference
```

## 6. Admin flow

```text
Admin login
   ↓
Dashboard
   ├── appointments
   │      ↓
   │  update status
   │
   ├── services
   │      ↓
   │  add/edit/deactivate
   │
   └── staff
          ↓
      add/edit/activate
```

## 7. Text wireframes

### Public home

```text
┌──────────────────────────────────────────────┐
│ MAX SALON       Services Book My booking    │
├──────────────────────────────────────────────┤
│                                              │
│ Skip the waiting room.                      │
│ Book before you arrive.                     │
│                                              │
│ [Book appointment] [WhatsApp]               │
│                              ┌────────────┐  │
│                              │ Visit us   │  │
│                              │ address    │  │
│                              │ phone      │  │
│                              └────────────┘  │
├──────────────────────────────────────────────┤
│ Browse services | Pick a slot | Staff queue │
└──────────────────────────────────────────────┘
```

### Booking

```text
┌──────────────────┬───────────────────────────┐
│ Booking context  │ 1 Service / Professional  │
│                  │ 2 Date / available slots │
│ selected service │ 3 Name / phone / notes   │
│ duration         │                           │
│                  │ [Confirm appointment]     │
└──────────────────┴───────────────────────────┘
```

### Admin

```text
┌────────────┬─────────────────────────────────┐
│ Dashboard  │ Today's bookings       8        │
│ Appointments│ Confirmed             4        │
│ Services   │ Upcoming              12        │
│ Staff      │                                 │
│            │ Next appointments...            │
└────────────┴─────────────────────────────────┘
```

## 8. Data model

```text
AdminUser 1 ─── * AdminSession

StaffMember 1 ─── * StaffSchedule
StaffMember 1 ─── * Appointment * ─── 1 ServiceItem
```

Appointment snapshots service name, price and duration at booking time.

## 9. API design

Public reads/writes live under `/api/public`. Operational writes live under `/api/admin` and require a Bearer session token. Authentication is isolated under `/api/auth/admin`.

See the root README for the endpoint list.

## 10. Deliberate MVP exclusions

- payment gateway
- automatic WhatsApp messaging
- customer accounts
- loyalty points
- analytics beyond basic dashboard counts
- gallery CMS
- complex per-service staff qualification
- production deployment

These are excluded until owner discovery shows they solve a real problem.


## Current business grounding

The latest supplied public-listing snapshot identifies Max Salon as a beauty salon at **RWH7+579, Neelammahara Rd, Boralesgamuwa**, phone **077 287 6820**, with an opening time shown as **9:00 AM**. The supplied snapshot also shows **5.0 from 6 reviews**. The project author additionally observed walk-in/waiting plus call/WhatsApp booking behaviour.

Staff names/count, exact closing time, prices, service durations and working schedules remain demo assumptions until validated with the owner. Supplied logo/interior images are prototype assets and should be owner-approved before commercial launch.
