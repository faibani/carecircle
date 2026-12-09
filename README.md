# CareCircle

A shared diabetes care platform for patients, doctors, nurses and caregivers.
Spring Boot (REST API + H2 database) and Vue 3 (browser app).

## What you need
- Java 17 or newer
- Maven (or open `backend` in IntelliJ / Eclipse / VS Code and run the main class)
- Node.js 18 or newer

## Run it (two terminals)

**1. Backend** (http://localhost:8080)
```
cd backend
mvn spring-boot:run
```
(or run `CareCircleApplication.java` from your IDE)

**2. Frontend** (http://localhost:5173)
```
cd frontend
npm install
npm run dev
```

Open **http://localhost:5173** in your browser.

The first start creates demo data. Delete the `backend/data` folder to reset everything.

## Demo logins
| Role | Email | Password |
|---|---|---|
| Patient | patient@demo.com | demo123 |
| Doctor | doctor@demo.com | demo123 |
| Nurse | nurse@demo.com | demo123 |
| Caregiver | caregiver@demo.com | demo123 |
| Admin | admin@carecircle.com | admin123 |

On the login page you pick **Patient / Doctor / Nurse / Caregiver / Admin** first.
The role must match the account. The demo nurse has a pending invite waiting from the patient.

## How it covers the proposal
| User story | Where |
|---|---|
| 1. Patient logs readings and meals | Patient > Blood sugar / Meals / Medication tabs. Bad or empty values show an error and nothing is saved. Newest first. |
| 2. Patient shares and controls access | Patient > Sharing & privacy. Invite by email (pending until accepted), tick readings / meals / medication separately, Revoke at any time, see who viewed. |
| 3. Doctor sees shared patients | Doctor > My patients > Open. Only shared data is sent by the server. |
| 4. Doctor writes health and diet plan | Doctor > patient page. Target range, daily carb limit, notes. Patient sees it on the dashboard with the date. Edits keep the old version in Plan history. |
| 5. Caregiver email alert | Saved in the Alerts box and printed in the backend console. Nothing for in-range readings. Only for linked patients. |

Extras from the proposal: 30-day summary, admin verification of doctors/nurses, auto refresh every 10 seconds.

## Try this flow
1. Log in as **nurse** and accept the invite from Sam, open the patient.
2. Log in as **patient**, add a reading of 13 (try typing `abc` or leaving it empty to see the error).
3. Log in as **caregiver**, see the new alert.
4. Log in as **patient**, Sharing tab, untick Meals for the doctor, then log in as **doctor** and see Meals is blocked. Revoke the doctor and the patient disappears from their list.
5. Register a new doctor, then log in as **admin** and press Verify.

## Real emails (optional)
Edit `backend/src/main/resources/application.properties`: set `app.mail.enabled=true` and fill in the `spring.mail.*` lines (for Gmail use an app password).

## Database viewer
http://localhost:8080/h2-console
JDBC URL: `jdbc:h2:file:./data/carecircle`, user `sa`, empty password.

## Folders
```
backend/src/main/java/com/carecircle/
  model/        database tables (User, Reading, Meal, Medication, Share, CarePlan, ViewLog, Alert)
  repo/         database queries
  service/      login tokens, alerts, 30-day summary, input checks
  controller/   REST API: AuthController, PatientController, CareController, AdminController
  config/       CORS and demo data
frontend/src/
  views/        pages (login, register, patient, care home, care patient, admin)
  components/   patient tabs
  router.js     pages and role protection
  api.js        axios setup, adds the login token
```

## Notes
- Passwords are hashed with BCrypt. Login uses a simple token kept in memory, so restarting the backend logs everyone out.
- Spring Security was left out on purpose to keep the code simple (the proposal says it is optional). Every controller method checks the role itself with `auth.getUser(request, "ROLE")`.
- Blood sugar is in mmol/L. This tool does not diagnose or replace medical advice.
