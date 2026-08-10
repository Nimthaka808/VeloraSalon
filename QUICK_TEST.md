# Max Salon — Quick Test Checklist

Use this checklist before publishing the repository or showing the prototype to the salon.

## 1. Start MySQL

Make sure MySQL 8+ is running.

## 2. Confirm the refreshed business details

Once the frontend is running, confirm that:

- the real Max Salon logo loads in the header
- the supplied salon interior photo loads in the hero section
- the address reads `RWH7+579, Neelammahara Rd, Boralesgamuwa`
- the phone number reads `077 287 6820`
- the opening note shows `9:00 AM`
- the directions link opens a Google Maps search for the updated location


## 3. Set backend environment variables (PowerShell)

```powershell
$env:DB_USERNAME="root"
$env:DB_PASSWORD="YOUR_MYSQL_PASSWORD"
$env:MAXSALON_ADMIN_NAME="Max Salon Admin"
$env:MAXSALON_ADMIN_EMAIL="admin@maxsalon.local"
$env:MAXSALON_ADMIN_PASSWORD="ChangeThisForLocalTesting123!"
```

Important: the admin is seeded only on the **first run** when that email does not already exist. If you change the environment password later, the existing database user does not automatically change.

## 4. Start backend

```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

Expected backend: `http://localhost:8080`

## 5. Start frontend

Open another terminal:

```powershell
cd frontend
npm install
npm run dev
```

Expected frontend: `http://localhost:5173`

## 6. Public customer flow

- Home page loads.
- Services page loads seeded services.
- Open **Book**.
- Select a service.
- Choose a future/current date with an available time.
- Book as **Any available professional** or choose a specific person.
- Enter name and phone.
- Confirm appointment.
- A reference such as `MAX-ABC123` appears.
- Open **My booking**.
- Enter the reference + the same phone number.
- Appointment details load.

## 7. Double-booking check

- Start another booking for the same service/date/professional.
- The exact occupied time should no longer be offered if it overlaps the existing appointment.

## 8. Admin flow

Open `http://localhost:5173/admin/login`.

Log in with the admin email/password you seeded.

Verify:

- Dashboard shows appointment counts.
- Appointment appears in the appointment table.
- Change status: `BOOKED -> CONFIRMED -> IN_PROGRESS -> COMPLETED`.
- Customer lookup reflects the changed status.
- Add a service.
- Edit the service.
- Hide a service by switching `active` off.
- Add a staff member.
- New staff member appears in booking options.

## 9. Final GitHub safety check

Before `git add .`, confirm Git is NOT tracking:

- `.env`
- `node_modules/`
- `frontend/dist/`
- `backend/target/`
- any real production passwords

Run:

```powershell
git status --ignored
```
