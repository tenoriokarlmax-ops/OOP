# MediCord — Government Health Center (Java Swing + MySQL)

Project type: **plain Eclipse Java Project** (no Maven, no Gradle). Driver: `mysql-connector-j-8.4.0.jar` (any 8.x/9.x works).
Java: 11 or newer (17 recommended).

---------------------------------------------------------------------

## 1. File tree

```
medicord/                          <- Eclipse project root
├── README.md
├── TESTING.md
├── lib/                           <- you create this; put mysql-connector-j-8.4.0.jar here
└── src/                           <- Eclipse source folder
    ├── db.properties              LAYER: Database config (edit user / password here)
    ├── Main.java                  (default package) entry point + composition root
    ├── Theme.java                 (default package) *** UNCHANGED, byte-identical ***
    ├── LoginFrame.java            (default package) UI; authenticates via AuthService
    ├── DashboardPanel.java        (default package) abstract base; only a comment line added
    ├── AdminDashboard.java        (default package) UI; uses UserRepository
    ├── DoctorDashboard.java       (default package) UI; uses Appointment/ConsultationRepository
    ├── ReceptionistDashboard.java (default package) UI; uses Patient/AppointmentRepository
    ├── Formats.java               (default package) non-visual date/time text helper
    ├── model/                     PILLAR: Encapsulation + Inheritance
    │   ├── Person.java            abstract parent
    │   ├── User.java              extends Person
    │   ├── Patient.java           extends Person
    │   ├── Appointment.java
    │   ├── Consultation.java
    │   └── Validators.java        package-private validation rules
    ├── abstraction/               PILLAR: Abstraction (contracts)
    │   ├── AuthService.java
    │   ├── UserRepository.java
    │   ├── PatientRepository.java
    │   ├── AppointmentRepository.java
    │   └── ConsultationRepository.java
    ├── service/                   PILLAR: Polymorphism (implementations)
    │   ├── AuthServiceImpl.java
    │   └── PasswordHasher.java
    ├── exception/                 Exception handling (RULE 5)
    │   ├── DatabaseException.java
    │   ├── AuthException.java
    │   └── ValidationException.java
    └── database/                  LAYER: the ONLY place with SQL
        ├── DBConnection.java
        ├── UserRepositoryMySQL.java
        ├── PatientRepositoryMySQL.java
        ├── AppointmentRepositoryMySQL.java
        ├── ConsultationRepositoryMySQL.java
        └── schema.sql
```

### Why the UI classes are in the default package (not `ui/`)
`Theme.java` has no `package` line. A class in a named package **cannot** import a default-package class, so
putting the UI in a `ui` package would force a `package ui;` line into `Theme.java` and break RULE 0
("byte-for-byte identical"). I chose RULE 0. The UI files are therefore at the root of `src/`, each tagged
`// LAYER: UI`. If your teacher insists on a `ui/` folder, the only change needed is adding `package ui;` to the
UI files (including `Theme.java`) and `import ui.*;` to `Main.java`.

---------------------------------------------------------------------

## 2. Eclipse setup

1. **Create the project:** `File → New → Java Project`. Name: `medicord`. Untick "Use default location" only if
   you want it elsewhere; choose JRE 11+. Click **Finish** (do not create `module-info.java`).
2. **Add the sources:** copy the contents of this `src/` folder into the project's `src` folder
   (drag-and-drop in Package Explorer, or copy in your file manager and press **F5** on the project).
   `db.properties` must sit directly in `src/`.
3. **Add the MySQL driver:** download `mysql-connector-j-8.4.0.jar` from <https://dev.mysql.com/downloads/connector/j/>
   (Platform Independent → ZIP). Create a `lib` folder in the project, copy the JAR into it, then
   `Right-click project → Build Path → Configure Build Path → Libraries → Classpath → Add JARs…` (or
   *Add External JARs…* if the JAR is elsewhere) → pick the JAR → **Apply and Close**.
4. **Run:** open `Main.java` → `Right-click → Run As → Java Application`.
   Logs (`java.util.logging`) appear in the Eclipse **Console** view.

## 3. MySQL setup

1. Install MySQL 8.x and make sure it is running (port 3306).
2. Open MySQL Workbench (or phpMyAdmin → *Import*/*SQL* tab) and run all of `src/database/schema.sql`.
   It creates the `medicord` database, 4 tables and the seed rows.
3. Edit `src/db.properties` if your MySQL user/password differ from `root` / empty:
   ```
   db.url=jdbc:mysql://localhost:3306/medicord?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC
   db.user=root
   db.password=YOUR_PASSWORD
   ```
4. If MySQL is unreachable at startup, the app shows **one** `JOptionPane` error and exits.
5. Appointments are seeded with `CURDATE()`. Before a demo on a later day run:
   `UPDATE appointments SET appt_date = CURDATE();`

Demo logins (unchanged): `admin / admin123`, `reception / reception123`, `doctor / doctor123`.
New staff created with "+ Add user" get the initial password `medicord123` (the existing form has no password field).

---------------------------------------------------------------------

## 4. The 4 OOP pillars — where to find them

| Pillar | Where | Evidence |
|---|---|---|
| Encapsulation | `model/` | private fields, validating setters, getters, no public fields; no-arg + parameterized constructors that call `this.setX(...)` |
| Abstraction | `abstraction/`, `DashboardPanel` | repository + `AuthService` interfaces, abstract `Person`, abstract `DashboardPanel` |
| Inheritance | `Person → User / Patient`, `DashboardPanel → Admin/Doctor/ReceptionistDashboard` | `extends`, `super(...)`, overridden `getType()` |
| Polymorphism | `service/`, `database/`, `Main` | UI holds `PatientRepository`, `AuthService` etc.; `Main` is the only class that names `*RepositoryMySQL` |

## 5. CRUD matrix

| Entity | Create | Read | Update | Archive / Delete |
|---|---|---|---|---|
| User (staff) | Admin “+ Add user” → `UserRepository.save` | Admin table (`findAll`), Login (`findByUsername`) | `UserRepository.update` (repository level) | **Archive only**: `UserRepository.archive` sets `is_archived = 1` |
| Patient | Receptionist “Save patient” → `PatientRepository.save` | Receptionist table (`findAll`) | `PatientRepository.update` (repository level) | none |
| Appointment | `AppointmentRepository.save` (seed data in UI) | Receptionist + Doctor (`findByDate`) | `AppointmentRepository.update` (repository level) | none |
| Consultation | Doctor “Save consultation” → `ConsultationRepository.save` | Doctor “Patient Records” (`findAll`, newest first) | `ConsultationRepository.update` (repository level) | none |

“Repository level” = implemented and callable, but not exposed in the UI because RULE 0 forbids new buttons.

### Why no delete for Patients / Appointments / Consultations
They are medical records. Health-center records must be retained for audit and continuity of care, so the system
only supports Create / Read / Update for them. Staff accounts are *archived* (logical delete) so historical
appointments and consultations that reference them stay valid.

## 6. Archive flow (Admin only, no UI change)

1. `AdminDashboard.archiveUser(String username)` shows a `JOptionPane.showConfirmDialog` (same pattern as “Add user”).
2. On OK it calls `UserRepository.archive(username)` → `UPDATE users SET is_archived = 1 WHERE username = ?`.
3. The table refreshes; that row's **Status** now reads **Archived**. The row stays visible.
4. `AuthServiceImpl` rejects archived users with the normal “Invalid username or password for the <role> role.” text.
5. An Admin cannot archive their own account.

The method is intentionally **not attached to any control** (RULE 0). To demonstrate it, call
`archiveUser("mvillanue")` from a temporary line, or run `UPDATE users SET is_archived = 1 WHERE username='mvillanue';`.
*Open question for you:* if you want it reachable from the UI (e.g., double-click a row), tell me and I will add it.

---------------------------------------------------------------------

## 7. Text ERD (3NF)

```
USERS (PK id) ──────────────┐ username is UNIQUE
  id, username, full_name, password_hash, role, status, is_archived, created_at
                            │ 1
                            │
                            │ N                    N                 1
APPOINTMENTS (PK id) ───────┴─ doctor_username (FK → users.username)
  id, patient_id (FK → patients.id), doctor_username (FK), appt_date, appt_time, reason, status

CONSULTATIONS (PK id)
  id, patient_id (FK → patients.id), doctor_username (FK → users.username), consult_date, diagnosis, prescription

PATIENTS (PK id 'P-XXXX')
  id, full_name, sex, birth_date, contact_number, address, guardian, registered_date
```

| Relationship | Cardinality |
|---|---|
| patients 1 — N appointments | a patient has many appointments; each appointment has exactly one patient |
| patients 1 — N consultations | a patient has many consultations |
| users (Doctor) 1 — N appointments | a doctor handles many appointments |
| users (Doctor) 1 — N consultations | a doctor writes many consultations |

Normalization: 1NF (atomic columns, no repeating groups) → 2NF (every table has a single-column PK, so no partial
dependency) → 3NF (names come from FKs by JOIN, age is never stored, role is a plain value). Details are in the
header of `schema.sql`.

## 8. Design diagrams (text form)

### Use Case Diagram (actor × use case)

| Use case | Admin | Receptionist | Doctor |
|---|:-:|:-:|:-:|
| Log in / log out | ✔ | ✔ | ✔ |
| View overview & reports | ✔ | | |
| Add / list staff accounts | ✔ | | |
| Archive staff account | ✔ | | |
| Register patient | | ✔ | |
| Search / list patients | | ✔ | |
| View today's appointments | | ✔ | ✔ (queue) |
| Save consultation | | | ✔ |
| View patient records | | | ✔ |

### Context Diagram

```
 Admin ───────── staff data, reports request ───────►┐
 Receptionist ── patient data, appointment queries ──►│   ┌────────────────────┐   ┌───────────┐
 Doctor ──────── consultation data, record queries ──►├──►│  MediCord System   │◄─►│  MySQL DB │
        ◄─────── tables, confirmations, errors ───────┘   │ (Swing UI+services)│   │ (medicord)│
                                                          └────────────────────┘   └───────────┘
```

### Level-0 DFD

| Process | Input | Output | Data store |
|---|---|---|---|
| P1 Authenticate | role, username, password | session user / error | D1 users |
| P2 Manage staff | new user data, archive request | staff list | D1 users |
| P3 Register & list patients | patient form | patient list, new P-ID | D2 patients |
| P4 View appointments | date / doctor filter | schedule / queue | D3 appointments (+D2, D1) |
| P5 Record consultation | diagnosis, prescription | records list | D4 consultations (+D2) |

---------------------------------------------------------------------

## 9. Approved Scope Matrix (role × module)

| Module | Admin | Receptionist | Doctor |
|---|:-:|:-:|:-:|
| Login | ✔ | ✔ | ✔ |
| Overview | ✔ | – | – |
| Staff Accounts | ✔ (add, archive) | – | – |
| Reports | ✔ | – | – |
| Patients (list) | – | ✔ | – |
| Register Patient | – | ✔ | – |
| Appointments | – | ✔ | – |
| Today's Queue | – | – | ✔ |
| Consultation | – | – | ✔ |
| Patient Records | – | – | ✔ |

Out of scope: billing, inventory, patient self-service portal, hard deletion of any record.

## 10. Team roles (fill in names)

| Role | Name | Responsibility |
|---|---|---|
| Project Manager | ______ | schedule, documentation, defense lead |
| Database Designer | ______ | ERD, 3NF, `schema.sql` |
| Backend Developer | ______ | models, repositories, services |
| UI Developer | ______ | Swing screens (`Theme`, dashboards) |
| QA / Tester | ______ | `TESTING.md`, screenshots |

## 11. Screenshot checklist (Week 17)

- [ ] **Login screen** – Branding panel and login card with role, username, password and demo hint. Shows the unchanged UI.
- [ ] **Login error** – Wrong password, red inline message “Invalid username or password for the Admin role.” Demonstrates AuthException handling.
- [ ] **Admin › Overview** – Four stat boxes and the activity table. Proves the Admin dashboard renders after the refactor.
- [ ] **Admin › Staff Accounts** – Five staff rows loaded from MySQL. Shows DB-backed data with the same columns.
- [ ] **Admin › Add user dialog + new row** – The “Add user” dialog, then the table with the new account. Demonstrates Create.
- [ ] **Archived status** – A staff row whose Status reads “Archived” after `archiveUser`. Demonstrates the soft delete.
- [ ] **Receptionist › Register Patient** – Filled form just before saving. Shows the input fields and validation.
- [ ] **Receptionist › Patients** – Table including the newly generated P-XXXX ID. Demonstrates Create + Read.
- [ ] **Receptionist › Appointments** – Today's schedule. Shows the join of patients, doctors and appointments.
- [ ] **Doctor › Today's Queue** – Queue table excluding “Done” visits. Shows role-specific data.
- [ ] **Doctor › Consultation + Patient Records** – Saved consultation appearing on top of the records table. Proves Create and newest-first order.
- [ ] **MySQL Workbench** – `SELECT * FROM users` result with `is_archived`, plus the ERD diagram. Proves the database layer and 3NF.
- [ ] **DB-down dialog** – The single error dialog shown when MySQL is stopped. Demonstrates startup safety.

## 12. Defense Q&A crib sheet

1. **Where is encapsulation?** `model/`: private fields, validating setters that throw `ValidationException`, and constructors that call `this.setX(...)` so validation can't be bypassed.
2. **Why a no-arg constructor?** The repositories create an empty object and fill it with setters while mapping a `ResultSet` row.
3. **Abstraction example?** `PatientRepository` declares *what* can be done; the UI never knows it is MySQL. `Person` and `DashboardPanel` are abstract classes.
4. **Inheritance example?** `User` and `Patient` extend `Person` (reuse `fullName` and its validation); the three dashboards extend `DashboardPanel` (reuse the sidebar and page switching).
5. **Polymorphism example?** `LoginFrame` calls `AuthService.authenticate`; `Main` plugs in `AuthServiceImpl`. Swapping MySQL for another store only changes `Main`.
6. **Why no delete?** Patients, appointments and consultations are medical records and must be retained. Staff are archived via `is_archived` so history that references them stays valid.
7. **How do you prevent SQL injection?** Only `PreparedStatement` with `?` parameters; no string concatenation of user input.
8. **How are errors handled?** `SQLException` is caught in `database/`, logged with `java.util.logging`, and rethrown as `DatabaseException`. The UI is the only layer that shows `JOptionPane` messages.
9. **Why is the DB code separated?** One place for SQL means the UI can change without touching queries and vice-versa (separation of concerns / layered design).
10. **Is your schema in 3NF?** Yes: atomic columns, single-column PKs, and no stored derived data (names come from FKs by JOIN; age is computed from `birth_date`).
11. **How are passwords stored?** As SHA-256 hashes (never plain text). For production we would use a salted algorithm such as bcrypt/Argon2.

---------------------------------------------------------------------

## 13. What changed / What did NOT change

**Did NOT change**
- `Theme.java` — byte-identical (verified with `cmp`).
- `DashboardPanel.java` — code identical; one leading `// PILLAR` comment line was added.
- Every label, column header, button, layout, font, color, spacing, `showPage(...)` call and popup text. The messages
  “Name and contact number are required.”, “Name and username are required.”, “Please enter a diagnosis or notes.”,
  “Please enter your username and password.”, “Invalid username or password for the <role> role.”,
  “Consultation saved.” and “Patient registered with ID …” are verbatim.
- Demo-login hint label text; no new buttons, columns, menus or dialog designs.

**Changed (data source only)**
- `LoginFrame` → authenticates through `AuthService` instead of the `CREDENTIALS` array.
- `AdminDashboard` / `ReceptionistDashboard` / `DoctorDashboard` → tables load from repositories; Add user / Save patient / Save consultation persist to MySQL.
- `Main` → wires the repositories and shows one error dialog + exits if MySQL is down at startup.

**Known, intentional differences — please read**
1. **Elena Torres** is seeded as patient P-1025 (the old Doctor queue listed her but the old Patients table did not),
   so Patients and Receptionist › Appointments each show one extra row compared with the old dummy data.
2. The stat boxes, Admin activity log and Admin monthly report are still static text — the specification defines no
   repository for them, and Rule 0 forbids changing them.
3. Today's schedule uses `findByDate(today)`; see MySQL step 5 for refreshing seed dates.
4. Doctor › Patient Records is ordered newest-first (Rule 6d), so the three seed rows now appear reversed.
5. Inactive accounts (e.g. `mvillanue`) cannot log in either, with the same error text.

---------------------------------------------------------------------

## 14. Update: new patients in the queue + End-of-day close

**Why new patients did not appear:** saving a patient only wrote to `patients`; the Appointments page and the Doctor queue
read `appointments`, and those pages loaded only once at login. Fixed by:
1. Register Patient now has **Doctor** and **Reason for visit** fields and creates a *Waiting* appointment for today.
   (Reason left blank → “New patient”.) Returning patients: Appointments › **+ Book appointment**.
2. Every page reloads its data each time it is opened (`showPage` override).
3. When a doctor saves a consultation, that appointment becomes *Done* and leaves the queue.

**End of day:** Receptionist (Appointments page) or Doctor (Today's Queue page) clicks **Close day**.
- `clinic_days` gets a row for today with status `Closed`, who closed it, and when.
- The active schedule/queue is empty for the rest of that day and new bookings are blocked; the next date starts clean automatically
  because every active list is filtered by `appt_date = today`.
- **Nothing is deleted or changed**: unfinished visits stay as they were. Appointments › **History** shows every day;
  Doctor › Patient Records shows all past consultations.
- No scheduler: a button is safer than a 4 PM timer (the app may be closed, and someone must confirm nobody is mid-consultation).
- Existing database? Run `src/database/migration_clinic_days.sql` once (or re-run the new `schema.sql`, which resets data).
- To reopen a closed day (mistake): `UPDATE clinic_days SET status='Open' WHERE day_date = CURDATE();`

---------------------------------------------------------------------

## 15. Update: registration vs. booking, and a live Admin Overview

- **Register Patient** now only saves the patient (the Doctor and Reason fields were removed again).
- **Appointments › + Book appointment**: the receptionist must choose the **patient** and the **doctor** (both start on a
  “Select …” placeholder; skipping either shows “Please choose a patient.” / “Please choose a doctor.”).
- **Admin › Overview** is now live: Patients (all registered), Today (today's appointments), Doctors (active, not archived),
  Staff (accounts that are not archived), plus a Recent activity table fed by the new `activity_log` table.
  Add user, Register patient, Book appointment, Save consultation, Archive and Close day all write a line to it.
- New files: `model/Activity`, `abstraction/ActivityRepository`, `abstraction/StatsRepository`,
  `database/ActivityRepositoryMySQL`, `database/StatsRepositoryMySQL`, `database/migration_activity_log.sql`.
- Database: run `migration_activity_log.sql` (keeps data; also creates `clinic_days` if missing) **or** the full `schema.sql` (resets data).
- Admin › Reports is still static text.
