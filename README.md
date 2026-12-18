# Smart Roster Management System

A full-stack **Java 17 · Spring Boot 3 · MySQL · Hibernate (JPA) · React · Tailwind CSS** roster management application built for the **Datastraw Tech Internship Assessment**. It packages cleanly into **one executable JAR** (`target/smart-roster.jar`) that serves both the REST API and the React dashboard for straightforward AWS deployment.

> **Live Demo URL:** `<add your deployed public URL here>`  
> **GitHub Repository:** https://github.com/Talib3102/SmartRosterManagement-  
> **Login Credentials:** None required (zero-login Ops Manager demo mode so reviewers can test all workflows immediately).

> **Core design principle:** Rosters are generated and validated by a **deterministic constraint engine** (unit- and integration-tested with JUnit 5). Scheduling never silently produces an invalid roster—every uncovered day, understaffed slot, shift mismatch, multi-brand impact, and overridden preference is explicitly flagged with actionable backup recommendations.

---

## Approach Note (Architecture & Key Decisions)

This system models multi-brand D2C operations with a normalized relational schema that **decouples each brand's operating calendar from each employee's personal schedule**. Instead of using a fragile calendar UI or an unpredictable black-box generator, a **deterministic Spring Boot scheduling and validation engine** builds monthly rosters in one transaction—handling leaves/comp-offs first, then per-employee public holiday eligibility, staggered weekly offs for shared teams, and mandatory solo-brand coverage—followed immediately by exhaustive conflict validation. Hard SLA violations (`NO_COVERAGE`, `UNDERSTAFFED`, `SINGLE_RESOURCE_RISK`, `SHIFT_MISMATCH`) are explicitly separated from soft trade-off notices (`PREFERENCE_VIOLATED`, `MULTI_BRAND_IMPACT`), and every manual edit, leave approval, or backup assignment triggers real-time re-validation with an audit trail. Packaging the React/Vite frontend inside a single Spring Boot JAR with both MySQL and zero-setup H2 profiles keeps deployment simple and reliable.

---

## Key Features

- **Central Operational Database (No code changes needed):** Full CRUD UI & REST API for Pods, Pod Leads, Employees, Brands, Process Types, Brand Operating Rules, Assignments, Public Holidays, and Leave/Comp-Off Requests.
- **Realistic Pre-Seeded Sample Data:**
  - **34 active employees** across **4 operational pods** (each overseen by a Pod Lead), plus dedicated QA/backup floaters.
  - **20 D2C brands** matching the **80% / 20% staffing split**:
    - **16 solo-resource brands (80%)** — 1 dedicated employee handles all processes for the brand.
    - **4 multi-employee brands (20%)** — 2 to 3 employees handling both separate and overlapping processes (e.g., 2 agents sharing 365-day CS with staggered weekly offs).
  - **Multi-brand specialist (`EMP-032` Kunal Sinha)** assigned across *BrewCraft Coffee* and *UrbanPaw Pet Care* to demonstrate cross-brand impact detection.
  - **Public holidays** for 2026 & 2027 (e.g., Christmas Day Dec 25, New Year's Day Jan 1, Republic Day Jan 26).
  - **Pre-seeded leave scenarios** in December 2026 so reviewers immediately see solo-brand conflicts, multi-employee absorption, and multi-brand notices on first load.
- **Client-Specific Operating Calendars (Decoupled from Employee Schedules):**
  - `ALWAYS_365` (including Sundays & public holidays)
  - `DAILY_NO_HOLIDAYS` (every day except public holidays)
  - `MON_TO_SAT_NO_HOLIDAYS` (Sundays & public holidays off)
  - `MON_TO_FRI_NO_HOLIDAYS` (weekends & public holidays off)
  - Independent minimum staffing thresholds for **Weekday / Sunday / Public Holiday**.
- **5 Stakeholder Roster Views + Manual Editing:**
  - **Company-wide**, **Pod-wise**, **Brand-wise** (daily `available/required` coverage matrix), **Process-wise**, and **Employee-wise** (personal monthly calendar).
  - Click any day cell to override status/shift/note and trigger **immediate re-validation**.
- **Conflict Detection & Resolution:**
  - Distinguishes **Mandatory** violations (`NO_COVERAGE`, `UNDERSTAFFED`, `SINGLE_RESOURCE_RISK`, `SHIFT_MISMATCH`) from **Preference / Notice** flags (`MULTI_BRAND_IMPACT`, `PREFERENCE_VIOLATED`).
  - Ranks **backup candidates** by same pod, process skill match, availability status, and current brand load — with **one-click cover assignment**.
- **Change Impact Simulator (Handling Post-Generation Changes):**
  - Preview the exact brand/process impact of any leave request **before** approving it, with one-click demo buttons (*Solo Brand Leave*, *1-of-3 Team Leave*, *Multi-Brand Leave*).
  - Full audit log (`roster_change_logs`) tracking generations, manual edits, leave changes, backup assignments, and publishes.
- **Bonus:** One-click **CSV export** (`/api/rosters/{id}/export/csv`) and optional zero-setup H2 mode (`--spring.profiles.active=h2`).

---

## Tech Stack

| Layer | Technology |
|---|---|
| Backend | Java 17, Spring Boot 3.3.5, Spring Web, Spring Data JPA |
| Database / ORM | MySQL 8, Hibernate (optional `h2` profile for zero-setup demos) |
| Frontend | React 18, Vite, Tailwind CSS, Lucide Icons |
| Build & Packaging | Apache Maven — single fat JAR (`target/smart-roster.jar`) bundling static React build |
| Tests | JUnit 5, Spring Boot Test (H2 MySQL-mode integration tests) |

---

## Local Setup & Run

### Prerequisites
- Java 17+
- Apache Maven 3.9+
- Node.js 18+ & npm
- MySQL 8 (running locally on port `3306`)

### 1. Configure Environment Variables
Copy `.env.example` values into your shell environment (or pass via `-D` / OS env vars):
```bash
export DB_URL="jdbc:mysql://localhost:3306/smart_roster?createDatabaseIfNotExist=true&useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC"
export DB_USERNAME="root"
export DB_PASSWORD="your_mysql_password"
```
> The database `smart_roster` is created automatically if it does not exist, Hibernate creates/updates the schema, and `DataSeeder` populates realistic sample data once on first startup.

### 2. Build Single JAR (Compiles React UI + Java + Runs Tests)
```bash
mvn clean package
```
Output: `target/smart-roster.jar`

### 3. Run the Application
**With MySQL (default):**
```bash
java -jar target/smart-roster.jar
```
**Quick zero-DB demo (in-memory H2 in MySQL mode):**
```bash
java -jar target/smart-roster.jar --spring.profiles.active=h2
```
Open: `http://localhost:8080`

### Run Frontend Separately in Dev Mode (Optional)
If you want hot-reload UI development while the backend runs on `http://localhost:8080`:
```bash
# Terminal 1 — Backend (zero-setup H2 or default MySQL)
mvn spring-boot:run -DskipFrontend=true -Dspring-boot.run.profiles=h2

# Terminal 2 — Frontend (proxies /api -> http://localhost:8080)
cd frontend
npm install
npm run dev
```
Open: `http://localhost:5173`

### Run Tests Only
```bash
mvn test -DskipFrontend=true
```

---

## How to Use This Project

When you open the app, it loads **December 2026** pre-seeded with **34 employees**, **4 pods**, **20 D2C brands** (16 solo / 4 multi-employee), public holidays, and sample leave scenarios so every workflow is immediately visible.

### 1. Overview Dashboard
- Check **Coverage Health %**, **Mandatory Conflicts**, **Active Team**, and **Brand Split (80/20)** KPIs at a glance.
- Inspect **Operational Pod Health** cards (lead name, coverage progress bar, solo-brand count, and conflict count).
- Use the **Action Required** panel to jump directly to conflicts or assign the top-ranked backup candidate in one click.

### 2. Top Bar Controls
- Switch **Month** and **Year** (`2026` / `2027`) to view or auto-generate any month's roster.
- Click **Generate Roster** to rebuild the selected month's schedule while preserving manual overrides.
- Click **Publish** to mark the roster as `PUBLISHED` and log it in the audit trail.
- Click **CSV** to download the full monthly roster (`smart-roster-YYYY-MM.csv`).

### 3. Roster Views (5 Stakeholder Perspectives)
Open **Roster Views** in the sidebar and switch between:
- **Company-wide:** Complete monthly employee grid across all pods (with pod filter and search).
- **Pod-wise:** Grouped by operational pod and pod lead.
- **Brand-wise:** Daily `available / required` coverage matrix for every brand × process × operating calendar. Red cells highlight uncovered or understaffed days.
- **Process-wise:** Aggregate daily staffing vs. demand across `CS`, `ACC`, `RET`, `NDR`, `CAT`, and `QA`.
- **Employee-wise:** Individual monthly calendar showing working days, weekly offs, public holidays, leaves, and personal alerts.

**Manual Editing:** Click any day cell in Company-wide, Pod-wise, or Employee-wise view to override the **Day Status**, **Shift Type**, and **Override Note**, then click **Save & Re-validate**. Conflicts update immediately.

### 4. Conflicts & Fix
- Filter issues by **Mandatory** (red — SLA/coverage violations or incompatible shifts) vs. **Preferences & Notices** (amber — overridden preferred off days or multi-brand leave impact), and by conflict type.
- Review each conflict's explanation and **Recommended Backup Employees**, ranked by skill match (`+40`), same pod (`+35`), availability (`+15` on shift / `+5` swappable weekly off), and light brand load (`+10`).
- Click **Assign Cover** on any candidate to assign them as backup cover for that brand/process/day and clear the conflict immediately.

### 5. Change Impact Lab (Post-Generation Changes)
- Use the **Change Impact Simulator** before approving any leave or availability change.
- Try the three one-click preset buttons:
  - **Demo: Solo Brand Leave** — shows `SINGLE_RESOURCE_RISK` gaps and backup options for a solo 365-day brand manager.
  - **Demo: 1-of-3 Team Leave** — shows how remaining teammates maintain required coverage safely.
  - **Demo: Multi-Brand Leave** — shows cross-brand impact for a specialist serving multiple brands.
- Click **Simulate Impact** to preview affected brand/process slots, then **Approve & Update Roster** to apply the leave and re-validate immediately.
- Below the simulator, approve/reject/delete leave requests and inspect the **Audit Log** of all generations, edits, leave updates, backup assignments, and publishes.

### 6. Manage Data (No Code Changes Needed)
Use the tabs under **Manage Data** to maintain:
- **Employees** (add or deactivate employees, set pod, role, shift, and preferred weekly off)
- **Brands & Rules** (create brands, attach/remove process operating rules with independent Weekday/Sunday/Holiday minimum staffing)
- **Assignments** (link/remove employees across brands, processes, and shifts; rosters re-validate automatically)
- **Pods & Leads** (create pods and assign pod leads)
- **Public Holidays** (add/remove holidays; rosters re-validate automatically)

---

## AWS Single-JAR Deployment Guide (EC2 + MySQL / RDS)

1. **Provision database:** Create an **RDS MySQL 8** instance (or install MySQL 8 on the EC2 instance; keep port `3306` closed to the public).
2. **Launch EC2 (Ubuntu 22.04/24.04):** Open ports `80` / `443` publicly and restrict `22` (SSH) to your IP. If using `t2.micro` / `t3.micro` (1 GB RAM), add a 2 GB swap file if running MySQL on the same host.
3. **Upload the JAR:**
   ```bash
   scp -i your-key.pem target/smart-roster.jar ubuntu@<EC2_PUBLIC_IP>:/home/ubuntu/app/
   ```
4. **Run as a `systemd` service** (`/etc/systemd/system/smart-roster.service`):
   ```ini
   [Unit]
   Description=Smart Roster Management System
   After=network.target

   [Service]
   User=ubuntu
   WorkingDirectory=/home/ubuntu/app
   Environment="DB_URL=jdbc:mysql://<RDS_HOST>:3306/smart_roster?createDatabaseIfNotExist=true&serverTimezone=UTC"
   Environment="DB_USERNAME=admin"
   Environment="DB_PASSWORD=<STRONG_PASSWORD>"
   ExecStart=/usr/bin/java -Xmx512m -jar /home/ubuntu/app/smart-roster.jar
   Restart=always
   RestartSec=5

   [Install]
   WantedBy=multi-user.target
   ```
   Enable and start:
   ```bash
   sudo systemctl daemon-reload && sudo systemctl enable --now smart-roster
   ```
5. **Put Nginx on port 80** proxying to `http://127.0.0.1:8080` (and optionally Certbot for HTTPS).
6. **Verify:** `curl http://localhost:8080/api/rosters/health` → `{"status":"UP","service":"smart-roster"}`.

---

## Tell Us How You Think (Assessment Questions)

### 1. How did you model employees, brands, processes, pods, and their relationships?
I used a normalized relational schema in MySQL/Hibernate:
- **`Pod`** groups both `Employee`s and `Brand`s and references a `leadEmployeeId` (avoiding circular FK insert issues).
- **`ProcessType`** defines reusable operational processes (`CS`, `ACC`, `RET`, `NDR`, `CAT`, `QA`).
- **`BrandProcessRule`** joins `Brand` × `ProcessType` with its own **operating calendar** (`ALWAYS_365`, `DAILY_NO_HOLIDAYS`, `MON_TO_SAT_NO_HOLIDAYS`, `MON_TO_FRI_NO_HOLIDAYS`) and independent minimum staffing (`minStaffWeekday`, `minStaffSunday`, `minStaffHoliday`). This cleanly decouples a *brand's operating calendar* from an *employee's personal schedule*.
- **`Assignment`** joins `Employee` × `Brand` × `ProcessType` with `shiftType` and `primaryAssignment`, allowing 1-to-many solo ownership, many-to-many shared processes, and multi-brand specialists without schema changes.
- **`LeaveRequest`**, **`PublicHoliday`**, **`Roster`**, **`RosterEntry`**, **`RosterConflict`**, and **`RosterChangeLog`** store availability, generated/overridden schedules, computed validation issues, and full audit history.

### 2. How does your system generate a roster and determine whether it satisfies the required constraints?
`RosterSchedulingService.generateRoster(year, month, preserveOverrides)` executes deterministically inside a single `@Transactional` boundary:
1. Evaluates approved leaves and comp-offs first (highest precedence for employee unavailability).
2. Determines **public holiday eligibility per employee**: if *any* brand/process assigned to that employee requires coverage on that holiday, they are scheduled to work; otherwise they receive `PUBLIC_HOLIDAY`.
3. Computes a **staggered weekly-off plan** for multi-employee teams sharing a `(brand, process)` pair, preferring each employee's `preferredWeeklyOff` whenever minimum staffing permits.
4. Optionally preserves prior manual overrides (`manualOverride = true`).
5. Immediately runs `validateRosterInternal(...)`, which checks **every `(brand, process, date)` rule** against actual working employees and assigned backup covers, plus incompatible cross-brand shifts, multi-brand leave impacts, and unmet preferences.

### 3. How did you handle the difference between single-resource brands and brands with multiple employees?
There is no hardcoded flag separating them—whether a brand is **Single-Resource** or **Multi-Employee** is derived dynamically from the count of distinct active employees assigned to that brand.
- **Multi-employee brands** stagger weekly offs across teammates sharing the same process so coverage never dips below `minStaff`. When one team member takes leave, the validator checks whether the remaining teammate(s) still satisfy required staffing.
- **Single-resource brands** cannot stagger internally: if their brand operates 365 days/year, the generator marks mandatory coverage days as `WORKING` (flagging an unmet weekly-off preference notice) rather than silently leaving the brand uncovered. If the sole owner goes on approved leave, the validator immediately raises a `SINGLE_RESOURCE_RISK` mandatory conflict with ranked backup candidates.

### 4. What happens when an employee manages all processes for a brand but is unavailable on a required working day?
The engine flags every affected `(brand, process, date)` slot as a **`MANDATORY` · `SINGLE_RESOURCE_RISK`** conflict showing `0/required` coverage and who is unavailable (and why). Alongside the alert, `findBackupCandidates(...)` ranks eligible replacement employees (excluding anyone on leave/sick leave or already assigned to that brand) using a transparent score:
- **+40** process skill match
- **+35** same operational pod
- **+15** already on shift that day (`+5` if on weekly off and swappable)
- **+10** light active brand load (e.g., pod backup floaters)

The Ops Manager can click **Assign Cover** on any candidate to record a manual backup cover entry (`coveringForBrandId`, `coveringForProcessId`), which immediately clears the conflict on re-validation.

### 5. How does your system handle conflicting requirements or insufficient staffing?
It **never silently produces an invalid roster** and explicitly separates **hard vs. soft constraints**:
- **Mandatory conflicts** (`NO_COVERAGE`, `UNDERSTAFFED`, `SINGLE_RESOURCE_RISK`, `SHIFT_MISMATCH`) block clean status and appear in red across Overview, Roster Grids, Brand Coverage Matrix, and the Conflicts tab.
- **Preference / awareness notices** (`PREFERENCE_VIOLATED`, `MULTI_BRAND_IMPACT`) appear in amber so managers see the human trade-off (e.g., a preferred weekly off overridden to protect client SLA) without conflating it with an uncovered client.
- If a conflict cannot be resolved automatically (e.g., solo brand owner on approved leave), the system highlights the gap clearly and surfaces ranked human-assignable resolution options.

### 6. Which parts of the process did you automate, and which did you leave under human control? Why?
- **Automated:** Monthly roster generation, staggered weekly-off allocation across shared teams, holiday applicability evaluation per employee, exhaustive coverage & shift-conflict validation, leave impact simulation, and ranked backup candidate discovery.
- **Left under human control:** Final leave approval/rejection, choosing *which* backup employee covers a gap, overriding individual roster cells (with required context/notes), publishing a roster with acknowledged conflicts, and editing brand SLA rules. Operational context—such as client sensitivity, employee fatigue, or informal team swaps—requires human judgment, while computers excel at guaranteeing zero missed constraint checks.

### 7. If the company doubled its team and brand count, what would you change about your solution?
1. **Constraint Solver Upgrade:** Introduce a pluggable solver (e.g., **Timefold/OptaPlanner** in Java or Google OR-Tools) to optimize fairness of weekly-off rotations, consecutive working-day caps, and cross-pod load balancing globally.
2. **Performance & Caching:** Batch-fetch DTO projections instead of loading full graphs per request, add server-side pagination/virtualization to the Company-wide grid, and add Flyway migrations for strict schema versioning.
3. **Auth & Multi-Role Workflow:** Add Spring Security / JWT with role-based access (Ops Manager vs. Pod Lead approval queue vs. Employee read-only self-service) and event-driven notifications (email/Slack) when published rosters change.
4. **Dedicated Backup Coverage Table:** Normalize `RosterBackupAssignment` as a first-class join table so one backup floater can explicitly cover multiple small processes on the same day with full hour/capacity tracking.

### 8. If you had one additional week to work on this, what would you improve first?
1. **Automated Fairness Metrics & Rotation:** Track monthly count of Sunday offs, holiday shifts, and consecutive working days per employee so the generator rotates weekend work fairly instead of repeating fixed weekly offs.
2. **Side-by-Side Scenario Comparison:** Allow Ops Managers to generate 2–3 draft roster options (e.g., *Strict Preferences* vs. *Max Coverage*) and compare conflict counts & fairness scores before publishing.
3. **Optional AI Explanation Layer:** Add a small LLM endpoint (strictly read-only, never generating schedules!) to summarize monthly risks in plain English for pod-lead standups.
4. **Automated E2E & Load Tests:** Add Playwright UI tests covering the Leave Impact Simulator and manual-edit re-validation flows.

---

## Assumptions
- Every active employee works **1 weekly off per week** by default (configurable `1` or `2` in the DB/API).
- Morning (`7 AM – 4 PM`) and Evening (`1 PM – 10 PM`) shifts on the same employee across brands are flagged as incompatible (`SHIFT_MISMATCH`); `DAY` and `ROTATIONAL` are compatible.
- No login wall is enabled so reviewers can test all workflows immediately as an Ops Manager.
