# Campus Resource Allocation System with Conflict Prevention and SLA Escalation

An enterprise-grade, university syllabus-compliant Java application designed to eliminate double-bookings, paper forms, and ignored requests in academic institutions.

The application combines a high-performance **Spring Boot 3.2 (Java 21) REST backend** with an interactive **JavaFX Desktop Client**, backed by **MySQL / JDBC with row-level pessimistic locking** and **automated background SLA escalation**.

---

## 🌐 Live Demo (Backend)

The Spring Boot backend is deployed on Render (free tier, Docker):

**https://campusflow-backend-lv6j.onrender.com**

- Health check: `GET /api/auth/health` returns `{"status":"UP"}`.
- The free instance sleeps when idle, so the **first request can take about a minute** to wake it.
- The demo uses in-memory H2, so **data resets whenever the service restarts**.
- This is a demo deployment: `DEMO_MODE=true` keeps the plain-text seed passwords and the `password123` shortcut (see credentials below). Do not use real passwords.
- To point the JavaFX desktop client at it, start it with `-Dcampus.server=https://campusflow-backend-lv6j.onrender.com` (or set the env var `CAMPUS_SERVER`). The default is `http://localhost:8080`.
- Deployment config: `backend/Dockerfile` and `render.yaml`. Env vars: `JWT_SECRET`, `DEMO_MODE`, `CORS_ORIGINS`.

---

## 🌟 Key Engineering Features

1. **Four Role-Based Access Portals:**
   - **Student:** Real-time resource discovery, slot booking, request status tracking, and cancellation.
   - **Faculty:** Laboratory and research slot approvals, academic advisory consultation slots.
   - **HOD:** Department-wide resource oversight, executive analytics, and SLA escalation resolution desk.
   - **Admin:** Master resource management, CSV catalog import/export, and security audit logs.
2. **Atomic Conflict Prevention (Double-Booking Blocker):**
   - Employs database row locking (`SELECT ... FOR UPDATE`) and atomic time-window overlap validation `(start_time < new_end AND end_time > new_start)` within serializable transactions.
3. **Automated SLA Escalation Daemon:**
   - A background Spring Scheduler scans pending approval tasks every 30 seconds.
   - Unanswered requests past their SLA threshold (12h - 48h) automatically escalate directly to the HOD queue with duplicate escalation prevention.
4. **Full Security Audit Trail:**
   - Every login, reservation attempt, conflict clash, approval decision, and SLA breach is recorded in an immutable audit log.
5. **Demonstration of All 13 Java Syllabus Topics:**
   - Built to demonstrate every topic in code. See [JAVA_SYLLABUS_MAPPING.md](JAVA_SYLLABUS_MAPPING.md) and [JAVA_CONCEPT_DEMOS.md](JAVA_CONCEPT_DEMOS.md).

📄 **Project report:** [docs/CampusFlow_Mini_Project_Report.pdf](docs/CampusFlow_Mini_Project_Report.pdf) (UCS553 mini project, Thapar Institute).

---

## 🏗 Architecture & Technologies

- **Language:** Java 21 LTS
- **Build System:** Apache Maven (Multi-Module)
- **Backend:** Spring Boot, Spring Web, Spring Security (JWT), Spring Scheduling, Spring JDBC (`JdbcTemplate`)
- **Database:** MySQL 8.0+ / H2 In-Memory mode for instant zero-configuration demo
- **Frontend:** JavaFX 21, FXML, CSS, Asynchronous HTTP Client (`java.net.http.HttpClient`)
- **Logging:** SLF4J + Logback

---

## 🚀 Getting Started & Execution Instructions

### Prerequisites
- **JDK 21** or later installed and configured on your `PATH`.
- **Apache Maven 3.9+** installed.
- *(Optional)* **MySQL Server 8.0+** (if running against a live MySQL instance; otherwise embedded H2 is configured out-of-the-box).

---

### Step 1: Run the Spring Boot Backend

The backend server runs on `http://localhost:8080` and exposes stateless REST APIs with JWT security.

1. Open a terminal in the `backend` directory:
   ```powershell
   cd backend
   ```

2. *(Optional: Using Live MySQL)*:
   If you have a local MySQL running, create database `campusdb`:
   ```sql
   CREATE DATABASE campusdb;
   ```
   Set environment variables (or let it run with default H2 in-memory mode which automatically loads `schema.sql` and `data.sql`):
   ```powershell
   $env:DB_URL="jdbc:mysql://localhost:3306/campusdb?useSSL=false&serverTimezone=UTC"
   $env:DB_USER="root"
   $env:DB_PASSWORD="yourpassword"
   $env:DB_DRIVER="com.mysql.cj.jdbc.Driver"
   ```

3. Build and launch the Spring Boot application:
   ```powershell
   mvn spring-boot:run
   ```
   *Expected Output:*
   ```
   CAMPUS RESOURCE ALLOCATION & CONFLICT PREVENTION SYSTEM STARTED
   Spring Boot REST Backend is active on port: 8080
   SLA Escalation daemon active. Audit Trail ready.
   ```

---

### Step 2: Run the JavaFX Desktop Client

1. Open a **second terminal** in the `frontend` directory:
   ```powershell
   cd frontend
   ```

2. Run the JavaFX desktop application using the JavaFX Maven plugin:
   ```powershell
   mvn javafx:run
   ```
   The desktop window titled **"Campus Resource Allocation System - Login"** will open.

---

## 🔑 Demo User Credentials

The database comes pre-seeded with accounts across all 4 roles (default password for all accounts is `password123`):

| Role | Username | Password | Purpose & Capabilities |
|---|---|---|---|
| **Student** | `student1` | `password123` | Search resources, submit booking requests, view notifications. |
| **Student** | `student2` | `password123` | Second student to test concurrent bookings / conflicts. |
| **Faculty** | `faculty1` | `password123` | Review & approve department lab requests before SLA expires. |
| **HOD** | `hod1` | `password123` | Executive desk handling SLA-escalated tasks & department analytics. |
| **Admin** | `admin1` | `password123` | Master control console, resource management, audit logs, CSV import/export. |

---

## 🧪 Testing the Engineering Highlights

### Test A: Atomic Conflict Prevention (Double Booking Attempt)
1. Log in as `student1`.
2. Go to **"Search & Book Resources"**, choose **"Advanced AI & Robotics Lab"**, and book tomorrow from `09:00` to `11:00`.
3. Log out and log in as `student2`.
4. Attempt to book the exact same lab for an overlapping slot tomorrow (e.g., `10:00` to `12:00`).
5. **Result:** The system triggers an atomic database row check, blocks the request, raises a `BookingConflictException`, returns HTTP 409 Conflict, displays an alert dialog explaining the overlap, and records the conflict attempt in the security audit log.

### Test B: Automatic SLA Escalation
1. Create a reservation as `student1` for a resource requiring approval (e.g., `Dr. A.P.J. Abdul Kalam Auditorium`).
2. The initial task is routed to the faculty approver with an SLA deadline.
3. The background daemon (`SlaEscalationScheduler`) monitors deadlines every 30 seconds.
4. When the deadline expires without action, the system escalates the task to the **HOD** queue, marks the task as escalated, logs an audit entry `SLA_BREACH_ESCALATED`, and notifies the student.

### Test C: Object Serialization & Binary Snapshot (Topic 9)
1. Log in as `admin1` or `hod1`.
2. Navigate to **"Analytics & Snapshots"**.
3. Click **"Serialize Snapshot (.ser) [Topic 9]"**.
4. The system serializes the full state using `ObjectOutputStream` into `./snapshots/snapshot_*.ser`.

### Test D: CSV Export & Import (Topic 8)
1. Go to **"Compliance Audit Trail"** and click **"Export Audit CSV"**.
2. The system streams the audit records using `BufferedWriter` and `FileWriter` into `./reports/audit_logs.csv`.

---

## 📁 Project Structure

```
campus-resource-allocation-system/
├── pom.xml                                -> Root Maven configuration
├── JAVA_SYLLABUS_MAPPING.md               -> Detailed 13-topic curriculum mapping
├── JAVA_CONCEPT_DEMOS.md                  -> Extracted Java source code snippets
├── README.md                              -> User and execution guide
├── backend/
│   ├── pom.xml                            -> Spring Boot Maven configuration
│   └── src/main/
│       ├── java/com/campus/
│       │   ├── CampusApplication.java     -> Spring Boot application entry point
│       │   ├── config/                    -> Security & Scheduling configuration
│       │   ├── controller/                -> RESTful API controllers
│       │   ├── exception/                 -> Custom exceptions & centralized handler
│       │   ├── model/                     -> Domain models & polymorphic hierarchy
│       │   ├── repository/                -> Parameterized JDBC repositories
│       │   ├── scheduler/                 -> Automated SLA background daemon
│       │   ├── security/                  -> JWT authentication & UserDetailsService
│       │   ├── service/                   -> Core business logic & AllocationEngine
│       │   └── utility/                   -> File I/O & Date-Time utilities
│       └── resources/
│           ├── application.yml            -> App properties (MySQL/H2, JWT, SLA)
│           ├── logback-spring.xml         -> Logback rolling file configuration
│           ├── schema.sql                 -> Database tables DDL
│           └── data.sql                   -> Demo seed accounts & resources
└── frontend/
    ├── pom.xml                            -> JavaFX Maven configuration
    └── src/main/
        ├── java/com/campus/client/
        │   ├── CampusApp.java             -> JavaFX application entry point
        │   ├── api/                       -> Asynchronous REST API Client
        │   ├── controller/                -> JavaFX FXML screen controllers
        │   ├── model/                     -> Client-side data models
        │   └── util/                      -> Dialog & UI helper utilities
        └── resources/
            ├── css/style.css              -> Modern stylesheet
            └── fxml/                      -> 10 FXML GUI screen layouts
```
