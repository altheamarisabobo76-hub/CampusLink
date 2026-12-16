# CampusLink

**Integrated Student and Campus Management System**

CampusLink is a full-stack campus information system for students, instructors, administrators, and system administrators. It manages student and instructor records, subjects, classrooms, class schedules, enrollments, attendance, grades, announcements, notifications, reports, user accounts, activity logs, system settings, and RabbitMQ integration monitoring.

The application is a single deployable Spring Boot service that exposes a JWT-secured REST API and serves a Bootstrap 5 single-page-style frontend. All data is stored in MySQL. RabbitMQ is used for domain events; **the application continues to work when RabbitMQ is not running** by processing notifications through a built-in local fallback.

---

## Table of contents

1. [Features](#features)
2. [Technology stack](#technology-stack)
3. [Project structure](#project-structure)
4. [Prerequisites](#prerequisites)
5. [Quick start (Windows)](#quick-start-windows)
6. [Test accounts](#test-accounts)
7. [Configuration reference](#configuration-reference)
8. [RabbitMQ setup and fallback](#rabbitmq-setup-and-fallback)
9. [Using the system by role](#using-the-system-by-role)
10. [REST API reference](#rest-api-reference)
11. [Domain events](#domain-events)
12. [Database schema](#database-schema)
13. [Security implementation](#security-implementation)
14. [Reports and exports](#reports-and-exports)
15. [Running the tests](#running-the-tests)
16. [Deploy to Render (free)](#deploy-to-render-free)
17. [Troubleshooting](#troubleshooting)
18. [Resetting the demo data](#resetting-the-demo-data)
19. [Production notes](#production-notes)

---

## Features

### Academic management

- Student profiles with student number, program, year level, section, guardian details, and enrollment status.
- Instructor profiles with employee number, department, specialization, and employment status.
- Subject catalog with codes, units, program, and semester.
- Classroom registry with room type and capacity.
- Class schedules with subject, instructor, classroom, day, time, section, semester, and academic year.
- Enrollment management with duplicate, capacity, and schedule-conflict checks.
- Multi-subject enrollment wizard for administrators: search an existing student or register a new one, assign several subjects and class sections for one term, review totals and conflicts, then confirm atomically. Students immediately see the new classes on their dashboard and timetable and receive a notification.
- Attendance recording (individual and bulk) with present, absent, late, and excused statuses.
- Grade recording with automatic weighted final rating and pass/fail remarks.
- Special grades: instructors can mark a subject **INC** (incomplete) or **DRP** (dropped). These carry no numeric rating, notify the student, and a DRP grade also moves the matching enrollment to `DROPPED`.
- Profile photos for students, instructors, administrators, and system administrators, uploaded from **My Profile** and shown in the sidebar, top bar, and profile card.

### Communication

- Announcements targeted to all users, students, instructors, or administrators.
- Priority levels and draft/published/archived states.
- In-app notifications with unread counts, mark-as-read, and read-all.
- Notifications generated from domain events (grades, attendance, announcements, schedules, registration).

### Reporting and analytics

- Live dashboard for each role with Chart.js charts.
- Report tabs for overview, attendance, grades, schedules, and academic records.
- Search, filters, semester, academic year, subject, and date-range query parameters.
- CSV and PDF export generated from real MySQL data.

### Administration

- Role-based access control for `STUDENT`, `INSTRUCTOR`, `ADMIN`, and `SYSTEM_ADMIN`.
- User account management, status changes, password resets, and role assignment.
- Activity log of security-relevant and data-changing operations.
- System settings editable by the system administrator only.
- Integration monitor showing broker status, MySQL health, event log, retry, and system information.

### Security

- BCrypt password hashing.
- Stateless JWT authentication with revocation on logout.
- Method-level and record-level authorization.
- Bean validation on all request bodies.
- Parameterized JPA queries (no string-concatenated SQL).
- CORS allow-list.
- Safe, generic error responses that do not leak stack traces.
- Account lockout after repeated failed logins.

---

## Technology stack

| Layer | Technology |
|---|---|
| Frontend | HTML5, CSS3, JavaScript (ES2020), Bootstrap 5.3.3, Chart.js 4.4.7, Fetch API |
| Backend | Java 25, Spring Boot 3.5.6, Spring Web, Spring Data JPA, Spring Security, Bean Validation |
| Authentication | JWT (jjwt 0.12.6), BCrypt |
| Database | MySQL 8.x / XAMPP MySQL (local), Hibernate/JPA |
| Messaging | RabbitMQ (topic exchange, queue, dead-letter queue), Spring AMQP |
| Reporting | OpenPDF 2.0.3 (PDF), native CSV writer |
| Build | Maven, Maven Wrapper (3.9.9) |
| Testing | JUnit 5, Spring Boot Test, AssertJ |

All frontend dependencies are vendored locally under `frontend/assets/vendor`; the application does **not** require a CDN or an internet connection at runtime.

---

## Project structure

```text
CampusLink/
├── backend/
│   ├── .mvn/wrapper/maven-wrapper.properties
│   ├── mvnw
│   ├── mvnw.cmd
│   ├── pom.xml
│   └── src/
│       ├── main/
│       │   ├── java/com/campuslink/
│       │   │   ├── CampusLinkApplication.java
│       │   │   ├── config/          # SecurityConfig, DataInitializer
│       │   │   ├── controller/      # REST controllers
│       │   │   ├── dto/             # Request/response records per module
│       │   │   ├── entity/          # JPA entities and enums
│       │   │   ├── exception/       # Custom exceptions and global handler
│       │   │   ├── messaging/       # RabbitMQ config, publisher, consumer, fallback
│       │   │   ├── repository/      # Spring Data JPA repositories
│       │   │   ├── security/        # JWT filter, user details, current-user service
│       │   │   └── service/         # Business logic
│       │   └── resources/
│       │       ├── application.properties
│       │       └── demo-data.sql     # Demo accounts/data loaded into an empty hosted DB
│       └── test/java/com/campuslink/
│           ├── entity/GradeTest.java
│           └── security/DemoPasswordEncodingTest.java
├── database/
│   └── campuslink_db.sql            # Schema + demo data (source of truth)
├── frontend/
│   ├── index.html                   # Login
│   ├── register.html
│   ├── forgot-password.html
│   ├── reset-password.html
│   ├── assets/vendor/               # Bootstrap and Chart.js
│   ├── css/styles.css
│   ├── js/
│   │   ├── config.js                # API client, session, shared helpers
│   │   ├── ui.js                    # Formatting, toasts, modals, charts, icons
│   │   ├── app.js                   # Auth guard, shell, navigation
│   │   ├── auth.js                  # Login/register/reset flows
│   │   └── pages/                   # One script per page
│   └── pages/                       # Authenticated HTML pages
├── .dockerignore
├── .gitignore
├── Dockerfile                       # Production image (Render/Docker)
├── render.yaml                      # Render Blueprint (free web service)
└── README.md
```

---

## Prerequisites

Install these before starting:

1. **Java Development Kit 25 or newer**
   - Verify: `java -version`
   - Download: <https://adoptium.net/> (Temurin 25 is recommended)

2. **MySQL** (recommended locally: **XAMPP** → start MySQL from the XAMPP Control Panel)
   - Verify from XAMPP: run `C:\xampp\mysql\bin\mysql.exe --version` (or use phpMyAdmin).
   - Or install MySQL 8.x Community Server: <https://dev.mysql.com/downloads/mysql/> (remember your `root` password if you set one).

3. **Maven** (optional)
   - The project includes the Maven Wrapper (`mvnw.cmd`), so a separate Maven install is not required.
   - The wrapper downloads Maven 3.9.9 on first run, so an internet connection is needed only for that first build.
   - If you prefer an installed Maven, use `mvn` instead of `mvnw.cmd`.

4. **RabbitMQ** (optional)
   - Required only if you want to exercise the live message broker path.
   - The application runs normally with RabbitMQ stopped.
   - Download: <https://www.rabbitmq.com/download.html> (Erlang is required on Windows).

5. A modern browser (Chrome, Edge, or Firefox).

---

## Quick start (Windows)

### Step 1 — Open the project (VS Code or terminal)

**In VS Code (recommended for development):**

1. Open VS Code → **File → Open Folder** → select the `CampusLink` folder.
2. Start **XAMPP Control Panel** and click **Start** next to **MySQL** (keep Apache off unless you want phpMyAdmin; MySQL is enough). Verify MySQL is running (green in XAMPP).
3. Open the integrated terminal in VS Code (**Terminal → New Terminal**) and continue with Step 2.

**Or in a terminal (PowerShell/CMD):**

```powershell
cd "C:\path\to\CampusLink"
```

### Step 2 — Create the database and load the demo data

Use **XAMPP** for MySQL locally (the app expects MySQL/MariaDB-compatible MySQL on `localhost:3306` by default). Start **MySQL** from the XAMPP Control Panel, then load the demo schema.

The SQL script drops and recreates `campuslink_db`, creates all 17 tables, inserts the demo accounts and academic data, then leaves the database ready to use.

**Option A — Command Prompt (recommended):**

```bat
"C:\xampp\mysql\bin\mysql.exe" -u root < database\campuslink_db.sql
```

If your XAMPP MySQL has a root password set, add `-p` and enter it when prompted:

```bat
"C:\xampp\mysql\bin\mysql.exe" -u root -p < database\campuslink_db.sql
```

**Option B — PowerShell:**

PowerShell does not support `<`, so wrap with `cmd /c`:

```powershell
cmd /c '"C:\xampp\mysql\bin\mysql.exe" -u root < database\campuslink_db.sql'
```

Add `-p` inside the quoted command if root has a password (you will be prompted in the console).

**Option C — phpMyAdmin:**

1. Open `http://localhost/phpmyadmin` (after starting Apache/MySQL in XAMPP if desired, or just MySQL is enough).
2. Go to the **Import** tab, choose `database/campuslink_db.sql`, click **Go**.

**Option D — MySQL Workbench:** connect to `localhost:3306` (user `root`), then open and run `database/campuslink_db.sql`.

> **Warning:** the script begins with `DROP DATABASE IF EXISTS campuslink_db;`. Any existing `campuslink_db` database will be erased.

Verify the import:

```sql
USE campuslink_db;
SELECT COUNT(*) FROM users;      -- 15
SELECT COUNT(*) FROM students;   -- 8
SELECT COUNT(*) FROM schedules;  -- 10
```

### Step 3 — Configure the database connection (XAMPP)

Start **MySQL** in XAMPP (Control Panel). The defaults in `backend/src/main/resources/application.properties` are:

```properties
spring.datasource.url=jdbc:mysql://localhost:3306/campuslink_db?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&connectionTimeZone=LOCAL&characterEncoding=UTF-8
spring.datasource.username=root
spring.datasource.password=
```

XAMPP MySQL uses port **3306** with user **root** and **no password** by default, so you usually do not need to change anything.

If your XAMPP MySQL root has a password, set it by either:

- Editing `backend/src/main/resources/application.properties` (`spring.datasource.password=`), or
- Setting `CAMPUSLINK_DB_PASSWORD` before starting the app (recommended).

PowerShell example:

```powershell
$env:CAMPUSLINK_DB_PASSWORD = "your-mysql-root-password"
```

If MySQL is not on port `3306`, also set `CAMPUSLINK_DB_URL` (see [Configuration reference](#configuration-reference)).

### Step 4 — Start the backend

```powershell
cd backend
.\mvnw.cmd spring-boot:run
```

Or with an installed Maven:

```powershell
mvn spring-boot:run
```

Wait for the log line that contains:

```text
Tomcat started on port 8080 (http)
Started CampusLinkApplication
```

To build a runnable JAR instead:

```powershell
.\mvnw.cmd clean package
java -jar target\campuslink-backend-1.0.0.jar
```

### Step 5 — Open the application

Browse to:

**<http://localhost:8080>**

The login page is served by Spring Boot from the sibling `frontend` folder. Do not open `frontend/index.html` directly from disk; use `http://localhost:8080`.

### Step 6 — Sign in

Use one of the demo accounts below. The login page also has one-click demo account buttons.

---

## Test accounts

All demo passwords are BCrypt-hashed in `database/campuslink_db.sql`. There are no plaintext passwords stored in the database.

| Role | Username | Password | Name |
|---|---|---|---|
| System Administrator | `sysadmin01` | `SysAdmin@123` | Maria Santos |
| Administrator | `admin01` | `Admin@123` | Elena Cruz |
| Administrator | `admin02` | `Admin@123` | Mark Villanueva |
| Instructor | `instructor01` | `Instructor@123` | Andrea Lim |
| Instructor | `instructor02` | `Instructor@123` | Daniel Reyes |
| Instructor | `instructor03` | `Instructor@123` | Grace Tan |
| Instructor | `instructor04` | `Instructor@123` | Miguel Flores |
| Student | `student01` | `Student@123` | Juan Dela Cruz |
| Student | `student02` | `Student@123` | Ana Garcia |
| Student | `student03` | `Student@123` | Liam Mendoza |
| Student | `student04` | `Student@123` | Sofia Ramos |
| Student | `student05` | `Student@123` | Noah Bautista |
| Student | `student06` | `Student@123` | Isabella Aquino |
| Student | `student07` | `Student@123` | Ethan Navarro |
| Student | `student08` | `Student@123` | Mia Villanueva |

> Change these passwords before deploying to a real environment.

---

## Configuration reference

All runtime configuration is read from environment variables with safe defaults. Set variables in the same terminal session that starts the application.

### Application

| Variable | Default | Meaning |
|---|---|---|
| `CAMPUSLINK_PORT` | `8080` | HTTP port (`PORT`, set automatically by Render, takes priority) |
| `CAMPUSLINK_FRONTEND_DIR` | `../frontend` | Absolute or relative path to the frontend folder |
| `CAMPUSLINK_SEED_ENABLED` | `true` | Seed roles and default settings on startup |
| `CAMPUSLINK_DEMO_SEED` | `false` | Load demo accounts/academic data when the database is empty (hosted first boot) |
| `CAMPUSLINK_EXPOSE_RESET_TOKEN` | `true` | Return password-reset tokens in the API response (development only) |

### Database

| Variable | Default | Meaning |
|---|---|---|
| `CAMPUSLINK_DB_URL` | `jdbc:mysql://localhost:3306/campuslink_db?...` | JDBC URL |
| `CAMPUSLINK_DB_USERNAME` | `root` | MySQL username |
| `CAMPUSLINK_DB_PASSWORD` | *(empty)* | MySQL password |
| `CAMPUSLINK_DDL_AUTO` | `update` | Hibernate schema mode (`validate` after importing the SQL) |

Recommended for normal use after importing `campuslink_db.sql`:

```powershell
$env:CAMPUSLINK_DDL_AUTO = "validate"
```

`validate` makes the application refuse to start if the database schema does not match the entities, which surfaces configuration mistakes early. If you intentionally let Hibernate create missing tables/columns, use `update`.

### Security

| Variable | Default | Meaning |
|---|---|---|
| `CAMPUSLINK_JWT_SECRET` | Demo key in `application.properties` | JWT signing secret — **replace in production** |
| `CAMPUSLINK_JWT_EXPIRATION_MS` | `86400000` (24 h) | Access token lifetime |
| `CAMPUSLINK_CORS_ORIGINS` | localhost/127.0.0.1 ports 8080, 5500, 3000 | Comma-separated allowed origins |

### RabbitMQ

| Variable | Default | Meaning |
|---|---|---|
| `CAMPUSLINK_RABBIT_ENABLED` | `true` | Enable broker publishing/consuming |
| `CAMPUSLINK_RABBIT_URL` | _(empty)_ | Full AMQP URL for a hosted broker, e.g. `amqps://user:password@host/vhost` |
| `RABBITMQ_HOST` | `localhost` | Broker host (used when no URL is set) |
| `RABBITMQ_PORT` | `5672` | Broker AMQP port (used when no URL is set) |
| `RABBITMQ_USERNAME` | `guest` | Broker username (used when no URL is set) |
| `RABBITMQ_PASSWORD` | `guest` | Broker password (used when no URL is set) |
| `RABBITMQ_VHOST` | `/` | Virtual host (used when no URL is set) |
| `RABBITMQ_SSL_ENABLED` | `false` | TLS for host/port mode; `amqps://` enables TLS automatically in URL mode |

### Example (PowerShell) — run from VS Code terminal or CMD

XAMPP MySQL typically has **no root password**; set one only if you changed it in XAMPP/phpMyAdmin.

```powershell
# Optional: only if you set a MySQL root password in XAMPP
$env:CAMPUSLINK_DB_PASSWORD = "your-mysql-password"
$env:CAMPUSLINK_DDL_AUTO = "validate"
$env:CAMPUSLINK_RABBIT_ENABLED = "false"
cd backend
.\mvnw.cmd spring-boot:run
```

In VS Code: open the folder, start MySQL in XAMPP, then run the commands above in the integrated terminal (`backend` folder). You can also run `mvnw.cmd spring-boot:run` from the `backend` directory in any terminal.

---

## RabbitMQ setup and fallback

### How messaging is wired

- **Exchange:** `campuslink.events` (topic, durable)
- **Queue:** `campuslink.notification.queue` (durable)
- **Dead-letter exchange:** `campuslink.events.dlx`
- **Dead-letter queue:** `campuslink.notification.dlq`

Every domain event is first written to the `event_logs` table with a generated event ID. If the broker is reachable, the event is published to the topic exchange and consumed by `NotificationConsumer`. If the broker is unavailable, disabled, or publishing fails, the same event is processed immediately by the local fallback and marked `FALLBACK_PROCESSED`. Notifications are still created; nothing is lost from the user's perspective.

Event statuses shown in the Integration Monitor:

| Status | Meaning |
|---|---|
| `PENDING` | Written but not yet handled |
| `PUBLISHED` | Sent to RabbitMQ successfully |
| `CONSUMED` | Handled by the queue consumer |
| `FALLBACK_PROCESSED` | Handled locally because the broker was unavailable or disabled |
| `FAILED` | Processing failed after retries |

### Optional: run RabbitMQ locally

1. Install Erlang, then RabbitMQ for Windows.
2. Enable the management UI (one-time):

   ```powershell
   rabbitmq-plugins enable rabbitmq_management
   ```

3. Start the broker (if it is not already running as a Windows service):

   ```powershell
   rabbitmq-server
   ```

4. Open the management UI at **<http://localhost:15672>** and log in with `guest` / `guest`.

5. Start CampusLink with `CAMPUSLINK_RABBIT_ENABLED=true` (the default).

### Test the fallback path

Stop RabbitMQ, or start the application with:

```powershell
$env:CAMPUSLINK_RABBIT_ENABLED = "false"
```

Then post an announcement or record a grade. The app still creates notifications, and the event appears in **Administration → Integration** with status `FALLBACK_PROCESSED`. The event log also keeps the error text from the failed broker attempt.

---

## Using the system by role

### Student

- Dashboard with enrolled subjects, attendance rate, GPA, and recent announcements.
- **Schedules:** only the student's own class schedule.
- **Enrollments:** own enrollment history.
- **Attendance:** own attendance records and summary.
- **Grades:** own grades, final rating, and remarks, including INC and DRP.
- **Announcements:** announcements visible to students.
- **Notifications:** event-driven notifications, mark read / read all.
- **Profile:** upload or change a profile photo, update contact details, and change password.

### Instructor

- Dashboard with assigned classes, student counts, and pending grade work.
- **Schedules:** only classes assigned to the instructor.
- **Attendance:** record individual or bulk attendance for assigned schedules.
- **Grades:** create and update grades only for assigned schedules and enrolled students, including INC and DRP with automatic student notifications.
- **Students:** view students in the instructor's classes.
- **Announcements:** create announcements for classes or the wider audience.
- **Profile:** upload or change a profile photo, update contact details, and change password.

### Administrator (`ADMIN`)

- Full academic management: students, instructors, subjects, classrooms, schedules, enrollments, attendance, grades.
- Announcement management.
- Reports and CSV/PDF exports.
- Activity logs.
- User account management, except administrator accounts.
- System settings are read-only.

### System Administrator (`SYSTEM_ADMIN`)

- Everything an administrator can do.
- Full user-account management, including `ADMIN` and `SYSTEM_ADMIN` accounts.
- Editable system settings.
- Integration monitor: broker status, event log, event detail, retry, dead-letter information, and system info.
- System dashboard.

### Record-level rules (summary)

| Resource | Student | Instructor | Admin | System Admin |
|---|---|---|---|---|
| Own profile | Read/update | Read/update | Read/update | Read/update |
| Students | Own record only | Read assigned classes | Full CRUD | Full CRUD |
| Instructors | Read own | Read own | Full CRUD | Full CRUD |
| Schedules | Own enrollments | Own assignments | Full CRUD | Full CRUD |
| Attendance | Own records | Assigned schedules | Full CRUD | Full CRUD |
| Grades | Own grades | Assigned schedules | Full CRUD | Full CRUD |
| Announcements | Visible only | Create for classes | Full CRUD | Full CRUD |
| Reports | No | No | Read/export | Read/export |
| Users | No | No | Manage non-admin | Manage all |
| Settings | No | No | Read-only | Read/write |
| Integration | No | No | No | Read/retry |

---

## REST API reference

Base URL: `http://localhost:8080/api`

Authenticated requests must include:

```http
Authorization: Bearer <jwt-token>
```

Error responses use a consistent JSON shape:

```json
{
  "timestamp": "2026-12-06T15:00:00",
  "status": 403,
  "error": "Forbidden",
  "message": "You do not have permission to perform this action.",
  "path": "/api/users"
}
```

### Authentication and public endpoints

| Method | Path | Description |
|---|---|---|
| `POST` | `/auth/login` | Sign in and receive a JWT + user profile |
| `POST` | `/auth/register` | Student self-registration (if enabled) |
| `POST` | `/auth/forgot-password` | Create a password-reset token |
| `POST` | `/auth/reset-password` | Reset a password with a token |
| `GET` | `/auth/me` | Current user profile |
| `PUT` | `/auth/profile` | Update own name, email, phone, and profile photo |
| `POST` | `/auth/change-password` | Change own password |
| `POST` | `/auth/logout` | Revoke the current JWT |
| `GET` | `/public/settings` | Non-sensitive public settings |
| `GET` | `/public/health` | Health check and database connectivity |

### Dashboards

| Method | Path | Description |
|---|---|---|
| `GET` | `/dashboard` | Dashboard for the current role |
| `GET` | `/dashboard/student` | Student dashboard |
| `GET` | `/dashboard/instructor` | Instructor dashboard |
| `GET` | `/dashboard/admin` | Admin dashboard |
| `GET` | `/dashboard/system` | System administrator dashboard |

### Students

| Method | Path | Description |
|---|---|---|
| `GET` | `/students` | List/search (`q`, `program`, `yearLevel`) |
| `POST` | `/students` | Create student (also creates a user account) |
| `GET` | `/students/options` | Lightweight list for dropdowns |
| `GET` | `/students/me` | Current student's own profile |
| `GET` | `/students/{id}` | Student detail |
| `PUT` | `/students/{id}` | Update student |
| `DELETE` | `/students/{id}` | Delete student and academic records |

### Instructors

| Method | Path | Description |
|---|---|---|
| `GET` | `/instructors` | List/search (`q`, `department`) |
| `POST` | `/instructors` | Create instructor |
| `GET` | `/instructors/options` | Lightweight list for dropdowns |
| `GET` | `/instructors/{id}` | Instructor detail |
| `PUT` | `/instructors/{id}` | Update instructor |
| `DELETE` | `/instructors/{id}` | Delete instructor (blocked if assigned) |

### Subjects, classrooms, schedules, enrollments

| Method | Path | Description |
|---|---|---|
| `GET/POST` | `/subjects` | List/search or create subjects |
| `GET` | `/subjects/options` | Dropdown list |
| `GET/PUT/DELETE` | `/subjects/{id}` | Subject detail/update/delete |
| `GET/POST` | `/classrooms` | List/search or create classrooms |
| `GET` | `/classrooms/all` | Dropdown list |
| `GET/PUT/DELETE` | `/classrooms/{id}` | Classroom detail/update/delete |
| `GET/POST` | `/schedules` | List/search or create schedules |
| `GET` | `/schedules/my` | Current student's or instructor's schedules |
| `GET` | `/schedules/today` | Today's schedules for the current user |
| `GET` | `/schedules/{id}/students` | Enrolled students for a schedule |
| `GET/PUT/DELETE` | `/schedules/{id}` | Schedule detail/update/delete |
| `GET/POST` | `/enrollments` | List/search or create enrollments |
| `POST` | `/enrollments/bulk` | Atomically enroll one student in several class schedules (administrators) |
| `GET` | `/enrollments/my` | Current student's enrollments |
| `PUT/DELETE` | `/enrollments/{id}` | Update or remove an enrollment |

#### Enrollment wizard

Administrators and system administrators open **Enroll student** from the Enrollments page or **Add student** on the admin dashboard (`/pages/enrollments.html?enroll=1`). The flow is:

1. **Student** – search by student ID, name, email, or username, or register a new student account without leaving the wizard.
2. **Subjects & schedules** – choose the academic year and semester, then select one class section per subject. Cards show the subject code and name, units, instructor, day, time, room, section, term, and enrolled/capacity counts.
3. **Review** – confirm student details, subjects, instructors, schedules, classrooms, total units, and term before saving.

`POST /enrollments/bulk` saves every selected schedule in one transaction. It rejects the batch with a clear message when the student is already enrolled in a subject for that term, a schedule duplicates an existing enrollment, two selected sections overlap, sections belong to different terms, the class is full, or the instructor/classroom is double-booked. Rejected attempts create an `enrollment.conflict` notification and activity log entry. Successful batches notify the student and publish `enrollment.bulk-created`. Editing an enrollment publishes `enrollment.updated`; deleting one publishes `enrollment.removed`.

### Attendance and grades

| Method | Path | Description |
|---|---|---|
| `GET` | `/attendance` | List (`scheduleId`, `studentId`, `from`, `to`, `status`) |
| `GET` | `/attendance/my` | Current student's attendance |
| `GET` | `/attendance/summary` | Aggregate attendance statistics |
| `POST` | `/attendance` | Record one attendance entry |
| `POST` | `/attendance/bulk` | Record attendance for a whole class |
| `PUT/DELETE` | `/attendance/{id}` | Update or delete an entry |
| `GET` | `/grades` | List (`studentId`, `scheduleId`, `subjectId`, `semester`, `academicYear`, `remarks`) |
| `GET` | `/grades/my` | Current student's grades |
| `GET` | `/grades/summary` | Per-student grade summary |
| `POST` | `/grades` | Create a grade |
| `PUT/DELETE` | `/grades/{id}` | Update or delete a grade |

Bulk attendance body:

```json
{
  "scheduleId": 1,
  "attendanceDate": "2026-12-04",
  "records": [
    { "studentId": 7, "status": "PRESENT", "remarks": "On time" },
    { "studentId": 8, "status": "LATE", "remarks": "Traffic" }
  ]
}
```

Grade body:

```json
{
  "scheduleId": 1,
  "studentId": 7,
  "term": "Final",
  "academicYear": "2026-2027",
  "semester": "First Semester",
  "midtermGrade": 2.00,
  "finalGrade": 2.33
}
```

For an INC or DRP grade, omit the numeric fields and send the special status instead:

```json
{
  "scheduleId": 1,
  "studentId": 7,
  "term": "Final",
  "academicYear": "2026-2027",
  "semester": "First Semester",
  "remarks": "INCOMPLETE"
}
```

Use `"remarks": "DROPPED"` for DRP. Both produce `gradeLabel` values of `INC` / `DRP` and null numeric fields; a DRP grade also sets the student's enrollment in that class to `DROPPED`, and changing or deleting the grade restores `ENROLLED`.

The final rating is `midterm × 0.40 + final × 0.60`, rounded half-up to two decimals. A rating of `3.00` or better is `PASSED`; otherwise `FAILED`; missing components yield `INCOMPLETE`.

### Announcements and notifications

| Method | Path | Description |
|---|---|---|
| `GET/POST` | `/announcements` | List/search or create announcements |
| `GET` | `/announcements/visible` | Announcements visible to the current user |
| `GET/PUT/DELETE` | `/announcements/{id}` | Detail/update/delete |
| `GET` | `/notifications` | Current user's notifications |
| `GET` | `/notifications/unread-count` | Unread badge count |
| `PUT` | `/notifications/{id}/read` | Mark one notification read |
| `PUT` | `/notifications/read-all` | Mark all notifications read |
| `DELETE` | `/notifications/{id}` | Delete a notification |

### Reports and exports

| Method | Path | Description |
|---|---|---|
| `GET` | `/reports/overview` | Totals and chart series |
| `GET` | `/reports/attendance` | Attendance report (`from`, `to`, `scheduleId`) |
| `GET` | `/reports/grades` | Grade report (`semester`, `academicYear`, `subjectId`) |
| `GET` | `/reports/schedules` | Schedule report (`semester`, `academicYear`, `section`) |
| `GET` | `/reports/academic-records` | Academic records (`studentId`) |
| `GET` | `/reports/students` | Student roster |
| `GET` | `/reports/export/attendance` | CSV/PDF (`format=csv|pdf`) |
| `GET` | `/reports/export/grades` | CSV/PDF |
| `GET` | `/reports/export/schedules` | CSV/PDF |
| `GET` | `/reports/export/academic-records` | CSV/PDF |

Example:

```text
GET /api/reports/export/attendance?from=2026-01-01&to=2026-12-31&format=pdf
```

### Administration and integration

| Method | Path | Description |
|---|---|---|
| `GET` | `/activity-logs` | Paginated/searchable activity log |
| `GET` | `/activity-logs/recent` | Recent entries for the dashboard |
| `GET` | `/settings` | All system settings |
| `PUT` | `/settings` | Update one setting (system admin only) |
| `PUT` | `/settings/bulk` | Update several settings (system admin only) |
| `GET/POST` | `/users` | List/search or create users |
| `GET` | `/users/roles` | Roles with account counts |
| `GET/PUT/DELETE` | `/users/{id}` | User detail/update/delete |
| `PUT` | `/users/{id}/status` | Activate, deactivate, or lock an account |
| `PUT` | `/users/{id}/reset-password` | Reset another user's password |
| `GET` | `/integration/status` | Broker, queue, and database status |
| `GET` | `/integration/events` | Event log (`q`, `status`, `limit`) |
| `GET` | `/integration/events/{id}` | Event detail |
| `POST` | `/integration/events/{id}/retry` | Retry event processing |
| `GET` | `/integration/system-info` | Runtime and environment information |

Bulk settings body:

```json
{
  "settings": [
    { "settingKey": "institution.name", "settingValue": "CampusLink University" },
    { "settingKey": "academic.current_semester", "settingValue": "First Semester" }
  ]
}
```

---

## Domain events

Events are published through `EventPublisher` and recorded in `event_logs`.

| Event type | Trigger | Notification audience |
|---|---|---|
| `grade.posted` | A grade is created | Student and instructor |
| `grade.updated` | A grade is changed | Student and instructor |
| `announcement.created` | Announcement published | Target audience |
| `announcement.updated` | Announcement edited | Target audience |
| `student.registered` | Student account/profile created | Administrators and student |
| `attendance.submitted` | Attendance recorded | Student |
| `attendance.updated` | Attendance changed | Student |
| `schedule.updated` | Schedule changed | Affected students and instructor |
| `enrollment.created` | Student enrolled | Student |
| `enrollment.bulk-created` | Several subjects assigned at once | Student |
| `enrollment.updated` | Enrollment or class schedule reassigned | Student |
| `enrollment.removed` | Enrollment removed | Student |
| `user.login` | Successful login | Audit only |

---

## Database schema

`database/campuslink_db.sql` creates 17 tables:

| Table | Purpose |
|---|---|
| `roles` | Role lookup (`STUDENT`, `INSTRUCTOR`, `ADMIN`, `SYSTEM_ADMIN`) |
| `users` | Accounts, BCrypt hashes, status, lockout state |
| `students` | Student academic profile |
| `instructors` | Instructor employment profile |
| `subjects` | Subject catalog |
| `classrooms` | Room inventory |
| `schedules` | Class meetings |
| `enrollments` | Student-to-schedule links |
| `attendance` | Per-student attendance records |
| `grades` | Per-student grade records |
| `announcements` | Targeted announcements |
| `notifications` | In-app notifications |
| `activity_logs` | Audit trail |
| `password_reset_tokens` | Single-use reset tokens |
| `revoked_tokens` | JWT logout blacklist |
| `event_logs` | RabbitMQ/fallback event audit |
| `system_settings` | Editable system configuration |

Demo data includes 15 users, 8 students, 4 instructors, 10 schedules, 22 enrollments, 55 attendance records, and 22 grades, plus announcements, notifications, activity logs, event logs, and settings.

---

## Security implementation

- **Passwords:** BCrypt with strength 10. Demo hashes are included in the SQL and verified by `DemoPasswordEncodingTest`.
- **JWT:** HS512 tokens contain user ID, username, role, issue time, expiry, and a unique `jti`. Expired or malformed tokens are rejected by `JwtAuthenticationFilter`.
- **Logout:** the token's `jti` is stored in `revoked_tokens` until expiry.
- **Lockout:** failed logins increment `failed_login_attempts`; after the configured threshold the account is locked until `locked_until`.
- **Authorization:** `@PreAuthorize` on controllers plus explicit ownership checks in services (for example, instructors may only grade their own schedules).
- **Validation:** Jakarta Bean Validation on request records; field errors are returned in a safe shape.
- **SQL injection:** all data access uses Spring Data JPA repositories and parameterized queries.
- **CORS:** explicit origin allow-list from `CAMPUSLINK_CORS_ORIGINS`.
- **Errors:** `GlobalExceptionHandler` maps exceptions to safe messages and never returns stack traces to clients.
- **Activity logging:** logins, user changes, academic changes, exports, and settings updates are recorded in `activity_logs`.

---

## Reports and exports

The **Reports** page loads live data from MySQL:

- Overview cards and charts (students by program, grade distribution, attendance trend).
- Attendance report with date range and schedule filter.
- Grade report with semester, academic year, and subject filters.
- Schedule report with semester, academic year, and section filters.
- Academic records per student.
- CSV and PDF export buttons for every report tab.

PDF files are generated with OpenPDF; CSV files are plain UTF-8. Exports are gated to `ADMIN` and `SYSTEM_ADMIN`.

---

## Running the tests

From the `backend` folder:

```powershell
.\mvnw.cmd test
```

Included tests:

- `GradeTest` — weighted rating, rounding, missing-component behavior, and pass/fail remarks.
- `DemoPasswordEncodingTest` — confirms every demo BCrypt hash matches the documented password.

Build without tests:

```powershell
.\mvnw.cmd -DskipTests package
```

---

## Deploy to Render (free)

The application is a long-running Spring Boot process with a MySQL database, so **Vercel cannot host it** (Vercel runs static/serverless JavaScript, not a Java server or MySQL). Render is a good fit, and this repository already contains everything Render needs:

- `Dockerfile` — builds the Spring Boot JAR and bundles the frontend
- `render.yaml` — Render Blueprint defining the free web service, health check, and environment variables
- `CAMPUSLINK_DEMO_SEED=true` — loads the demo accounts into an empty hosted database on first boot

The recommended free stack is:

| Component | Service | Free plan |
|---|---|---|
| Application + frontend | Render Web Service (Docker) | Free (sleeps after 15 minutes idle) |
| Database | TiDB Cloud Starter (MySQL-compatible) | 5 GiB, no credit card |

### Step 1 — Create the free MySQL-compatible database (TiDB Cloud)

1. Sign up at <https://tidbcloud.com> (GitHub or Google login works).
2. Create a **Starter** cluster in the **Singapore** region (closest to the Philippines).
3. Wait until the cluster status is **Active**, then click **Connect** → **Connection Type: Public**.
4. Note the connection details:
   - Host: something like `gateway01.ap-southeast-1.prod.aws.tidbcloud.com`
   - Port: `4000`
   - Username: something like `2xAbC123.root`
   - Password: click **Generate Password** (or **Reset Password**) and copy it
5. Open the cluster's **SQL Editor** and run:

   ```sql
   CREATE DATABASE IF NOT EXISTS campuslink_db;
   ```

6. Keep the public endpoint enabled. Starter allows all IPs by default; if you restricted it, allow `0.0.0.0/0` so Render can connect.

### Step 2 — Deploy from GitHub with the Render Blueprint

1. Sign in at <https://render.com> with GitHub.
2. Open the Blueprint link for this repository:

   **<https://render.com/deploy?repo=https://github.com/altheamarisabobo76-hub/CampusLink>**

3. Choose a name (for example `campuslink`), keep the **Free** instance type, and click **Apply**.
4. Render asks for the three database variables. Paste:

   | Variable | Value |
   |---|---|
   | `CAMPUSLINK_DB_URL` | `jdbc:mysql://<host>:4000/campuslink_db?sslMode=REQUIRED&characterEncoding=UTF-8&connectionTimeZone=UTC&allowPublicKeyRetrieval=true` |
   | `CAMPUSLINK_DB_USERNAME` | the TiDB username, e.g. `2xAbC123.root` |
   | `CAMPUSLINK_DB_PASSWORD` | the TiDB password |

   `CAMPUSLINK_JWT_SECRET` is generated automatically by Render; the other values come from `render.yaml`.
5. Click **Create Web Service**. Render builds the Docker image (a few minutes) and starts the app.
6. Watch **Logs → Deploy** until you see `Started CampusLinkApplication`, and confirm the health check passes.

On the first boot the database is empty, so the application:

1. creates the tables (`CAMPUSLINK_DDL_AUTO=update`),
2. seeds the four roles and default settings,
3. loads the demo accounts and academic data from `demo-data.sql` because `CAMPUSLINK_DEMO_SEED=true`.

Later restarts skip the demo seed because users already exist, so your data is preserved.

### Step 3 — Open and test the live site

1. Open the service URL shown at the top of the Render dashboard, e.g. `https://campuslink-xxxx.onrender.com`.
2. Sign in with `sysadmin01` / `SysAdmin@123` (or any account from [Test accounts](#test-accounts)).
3. Check **Reports**, **Integration**, and the role dashboards.

> **Free-tier behavior:** the service sleeps after 15 minutes without traffic. The first request after that takes about a minute to wake it. This is normal for Render's free plan. Upgrade the plan later to keep it always on.

### Updating the deployment

Because `render.yaml` sets `autoDeployTrigger: commit`, every push to `main` triggers a new build and deploy:

```powershell
git add -A
git commit -m "Describe your change"
git push
```

### Deployment troubleshooting

| Symptom | Cause / fix |
|---|---|
| Build fails at `mvn package` | Open **Logs → Build** and read the Maven error; the project builds locally with `.\\mvnw.cmd -DskipTests package` |
| `Communications link failure` | Wrong host/port, or the cluster is paused. Use port `4000` and the public endpoint. |
| `Access denied` | Wrong TiDB username (it includes the cluster prefix) or password |
| `SSL/TLS` error | Keep `sslMode=REQUIRED` in the JDBC URL |
| Health check never turns green | Open **Logs → Deploy**; the app prints the database error at startup |
| Demo logins fail | The database already contained users when `CAMPUSLINK_DEMO_SEED` ran; drop `campuslink_db`, recreate it, and restart the service |
| Hibernate cannot create the TiDB schema | Import `database/campuslink_db.sql` in the TiDB SQL Editor, then set `CAMPUSLINK_DDL_AUTO=validate` and `CAMPUSLINK_DEMO_SEED=false` |
| Out of memory on free plan | Keep `JAVA_TOOL_OPTIONS=-XX:MaxRAMPercentage=75.0` and `CAMPUSLINK_DB_POOL_SIZE=5` (already set) |

### Important security notes for a public URL

This deployment is a **public demo** with well-known passwords. Before treating it as a real system:

- Change every demo password, or delete the demo accounts.
- Set `CAMPUSLINK_DEMO_SEED=false` after the first boot (or remove the variable) so a wiped database does not re-create demo logins.
- Keep `CAMPUSLINK_JWT_SECRET` secret (Render generates it).
- Consider Render's paid plan and a dedicated TiDB instance for production.
- RabbitMQ is enabled on Render by default; set `CAMPUSLINK_RABBIT_URL` to a hosted broker URL such as `amqps://user:password@host/vhost` (CloudAMQP and similar). Until a broker is configured, events are processed by the local fallback and remain visible in **Integration**. You can also map `RABBITMQ_HOST`, `RABBITMQ_PORT`, `RABBITMQ_USERNAME`, `RABBITMQ_PASSWORD`, and `RABBITMQ_SSL_ENABLED` instead of a URL.

## Troubleshooting

### The app cannot connect to MySQL

**Symptoms:** startup fails with `Communications link failure` or `Access denied for user 'root'@'localhost'`.

Check:

1. MySQL is running:
   ```powershell
   Get-Service -Name MySQL*
   ```
2. The port matches (`3306` by default). If you use another port, set `CAMPUSLINK_DB_URL`.
3. The password matches. Set `CAMPUSLINK_DB_PASSWORD`.
4. The database exists. Run `SHOW DATABASES;` and confirm `campuslink_db`.

### `Table 'campuslink_db.users' doesn't exist`

The SQL file was not imported, or it was imported into a different MySQL instance. Re-run the import and check `CAMPUSLINK_DB_URL`.

### `Schema-validation: missing table` when using `validate`

The database schema and entities are out of sync. Re-import `database/campuslink_db.sql`, or start once with `CAMPUSLINK_DDL_AUTO=update`, then return to `validate`.

### Port 8080 is already in use

Set another port:

```powershell
$env:CAMPUSLINK_PORT = "8081"
.\mvnw.cmd spring-boot:run
```

Then browse to `http://localhost:8081`.

Find the process using the port:

```powershell
Get-NetTCPConnection -LocalPort 8080 -State Listen |
  Select-Object LocalAddress, LocalPort, OwningProcess
```

### The page loads but API calls fail with 401

- The JWT may have expired (24 hours by default). Sign out and sign in again.
- Local storage may contain a stale token. In the browser console:
  ```js
  localStorage.removeItem("campuslink.token");
  localStorage.removeItem("campuslink.user");
  location.href = "/index.html";
  ```
- Confirm the system clock is correct; JWT validation is time-sensitive.

### The login page shows but there are no styles

The frontend is not being served from the expected folder. Set `CAMPUSLINK_FRONTEND_DIR` to the absolute path of the `frontend` directory:

```powershell
$env:CAMPUSLINK_FRONTEND_DIR = "C:\path\to\CampusLink\frontend"
```

### RabbitMQ connection refused

This is expected when RabbitMQ is not installed. The application logs a warning and uses the local fallback. To silence broker attempts entirely:

```powershell
$env:CAMPUSLINK_RABBIT_ENABLED = "false"
```

To use RabbitMQ, confirm it is running on `localhost:5672` and the management plugin is enabled on `15672`.

### PowerShell blocks `mvnw`

Use the batch wrapper `.\mvnw.cmd` (not `.\mvnw`) on Windows. If your execution policy blocks scripts, run `cmd /c mvnw.cmd ...` or use an installed `mvn`.

### CSV opens with garbled characters in Excel

The CSV is UTF-8. In Excel choose **Data → From Text/CSV** and select UTF-8, or open the file in a UTF-8-aware editor.

### Password reset token is not shown

Token exposure is controlled by `CAMPUSLINK_EXPOSE_RESET_TOKEN`. In production this should be `false`, and the token should be delivered by email instead.

---

## Resetting the demo data

To return to a clean demo state:

1. Stop the application.
2. Re-run the SQL import (XAMPP):
   ```bat
   "C:\xampp\mysql\bin\mysql.exe" -u root < database\campuslink_db.sql
   ``` (add `-p` if your root password is set)
3. Start the application again.

This erases all changes made since the import, including new users, grades, and announcements.

---

## Production notes

Before deploying publicly:

1. Change the JWT secret and set `CAMPUSLINK_JWT_SECRET` to a long random value.
2. Change or remove all demo accounts and passwords.
3. Set `CAMPUSLINK_DDL_AUTO=validate` and manage schema changes with migrations.
4. Set `CAMPUSLINK_EXPOSE_RESET_TOKEN=false`; integrate a real email provider.
5. Serve the site over HTTPS and restrict `CAMPUSLINK_CORS_ORIGINS` to the real domain.
6. Use a dedicated MySQL user with limited privileges instead of `root`.
7. Run RabbitMQ with a non-guest user and a virtual host.
8. Put the application behind a reverse proxy (IIS, Nginx, or Apache) and enable secure headers.
9. Configure log rotation and monitoring for `event_logs`, `activity_logs`, and application logs.
10. Back up the MySQL database on a schedule.

---

## Verified behavior

The delivered build was exercised against MySQL 8 with RabbitMQ disabled:

- Login and `/auth/me` for all four roles.
- Role-specific dashboards and all authenticated pages (zero browser console errors and zero failed API requests).
- Student, instructor, subject, classroom, schedule, enrollment, attendance, and grade CRUD.
- User account create/status/reset-password/delete.
- Announcement create/update/delete.
- Notification listing, unread count, and mark-as-read.
- Report overview, attendance, grades, schedules, and academic-records endpoints.
- CSV and PDF exports for attendance, grades, schedules, and academic records.
- RabbitMQ-off fallback: event recorded as `FALLBACK_PROCESSED` and notifications created.
- Access control: students blocked from reports, instructors blocked from user management, administrators blocked from settings writes.
- Schema validation with `ddl-auto=validate`.
- Fresh-database bootstrap used by hosted deployments: empty MySQL database, `ddl-auto=update`, automatic creation of 17 tables, demo seeding (15 users), and successful login for all four roles.
- Unit tests for grade computation and demo password hashes.

---

**CampusLink** — Integrated Student and Campus Management System.
