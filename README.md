# TrustPay Guardian: Fraud-Aware Digital Banking Platform

[![Java 25](https://img.shields.io/badge/Java-25%20LTS-orange.svg)](https://www.oracle.com/java/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.1.1-brightgreen.svg)](https://spring.io/projects/spring-boot)
[![SQLite](https://img.shields.io/badge/SQLite-3.49-003B57.svg)](https://www.sqlite.org/)
[![MySQL](https://img.shields.io/badge/MySQL-8.4%20LTS-blue.svg)](https://dev.mysql.com/downloads/)
[![React](https://img.shields.io/badge/React-19-61dafb.svg)](https://react.dev/)
[![TypeScript](https://img.shields.io/badge/TypeScript-5.7-blue.svg)](https://www.typescriptlang.org/)
[![License](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)

### Live Deployments
- **Frontend (Vercel):** https://trust-pay-guardian.vercel.app/
- **Backend API (Render):** https://trustpay-guardian.onrender.com/

> [!IMPORTANT]
> **Educational Simulation & Regulatory Disclaimer:**  
> TrustPay Guardian is an educational digital banking simulation designed to showcase secure full-stack engineering and explainable fraud-risk management workflows.  
> **It is NOT a real bank, payment processor, or financial institution, and is NOT certified against PCI-DSS, ISO 27001, or any banking regulation.** It does NOT connect to real bank accounts, move real money, or collect real personal identity documents.

---

## 1. System Architecture Overview

```mermaid
flowchart TB
    subgraph Client ["Client Layer (React 19 + TypeScript + Vite on Vercel)"]
        UI["Web Browser (SPA)"]
        RTK["Redux Toolkit (Notifications Polling)"]
        Axios["Axios Client (In-Memory JWT & Auto-Refresh)"]
        UI --> RTK
        UI --> Axios
    end

    subgraph EdgeProxy ["Vercel Rewrites & Proxy"]
        Vercel["Vercel Edge (/api/* -> Render, /* -> index.html)"]
        Axios -->|/api/*| Vercel
        UI -->|/*| Vercel
    end

    subgraph Backend ["Backend Layer (Spring Boot 4.1.1 & Java 25 on Render)"]
        Security["Spring Security (Stateless JWT Filter, Bucket4j Rate Limiter)"]
        API["REST Controllers (Auth, Accounts, Transfers, Fraud, Admin)"]
        Engine["Fraud Strategy Engine (Rules R1 - R7)"]
        Services["Core Services (TransferService, AuditService)"]

        Vercel --> Security
        Security --> API
        API --> Engine
        API --> Services
    end

    subgraph Persistence ["Persistence Infrastructure"]
        SQLite[("SQLite 3.49 (DBeaver-Ready Local & Render DB)")]
        MySQL[("MySQL 8.4 LTS / XAMPP MariaDB (Optional Profile)")]

        Services --> SQLite
        Engine --> SQLite
        Services -.-> MySQL
    end
```

---

## 2. Core Capabilities & Feature Highlights

- **Real User Registration & Account Provisioning:**
  - Customers register directly at `/register`, creating persistent user and `SAVINGS` account records in the database (`users` and `accounts` tables) with an automatic opening simulation balance.
  - All registered users, accounts, transactions, alerts, and audit logs can be inspected live in **DBeaver** (`backend/data/trustpay_guardian.db`) or in the **Admin Dashboard → User Governance**.
- **Fraud Strategy Engine (100% Deterministic & Explainable):**
  - **R1 (High Amount):** Flags transactions ≥ ₹50,000 (+30 points).
  - **R2 (Velocity):** Flags ≥ 4 transfers within 10 minutes (+25 points).
  - **R3 (Unusual Hour):** Flags transfers initiated between 00:00 and 04:59 Asia/Kolkata (+15 points).
  - **R4 (New Beneficiary Large):** Flags transfers ≥ ₹20,000 to a beneficiary added < 24 hours ago (+30 points).
  - **R5 (Amount Spike):** Flags transfers exceeding 5× the 30-day historical average (+20 points).
  - **R6 (Daily Limit Proximity):** Flags transfers causing daily cumulative volume to reach ≥ 90% of the daily limit (+10 points).
  - **R7 (Recent Failed Logins):** Flags users with ≥ 3 failed logins in the last 30 minutes (+15 points).
  - **Dynamic Score Bands:** `0–39` (Low Risk / Auto-Approved), `40–69` (Medium Risk / Held for Analyst Review), `70–100` (High Risk / Auto-Blocked).
- **Financial Integrity & Concurrency Controls:**
  - Exact monetary precision via Java `BigDecimal` and `DECIMAL(19,2)`.
  - Ascending-ID row-level locking (`PESSIMISTIC_WRITE`) and mandatory UUID `Idempotency-Key` headers prevent deadlocks and double debits.
  - Dynamic available balance checks: Available Balance = Ledger Balance − Pending Holds.
- **Stateless JWT Security Architecture:**
  - **In-Memory JWT Access Tokens:** Signed with HMAC-SHA (`JJWT 0.12.6`), never persisted in `localStorage` or `sessionStorage`.
  - **Refresh Token Rotation:** SHA-256 hashed 256-bit refresh tokens stored in the database and delivered via `HttpOnly` cookies with reuse-theft detection.
  - **Rate Limiting & Lockout:** Bucket4j IP/user rate limits and 5-strike account lockout.
  - **Strict RBAC:** Segregation across `CUSTOMER`, `FRAUD_ANALYST`, and `ADMIN`.

---

## 3. Technology Stack

| Layer | Technologies & Libraries |
|---|---|
| **Backend** | Java 25 (LTS), Spring Boot 4.1.1, Spring Security 7, Spring Data JPA (Hibernate 7.4), Flyway 12.4, JJWT 0.12.6, Bucket4j 8.10, SpringDoc OpenAPI 2.8.5, JaCoCo 0.8.13 |
| **Frontend** | React 19, TypeScript 5.7, Vite 6, Bootstrap 5.3, Redux Toolkit 2.5, React Router 6.28, React Hook Form + Zod, Axios 1.7, Recharts 2.15 |
| **Database** | SQLite 3.49 (`sqlite-jdbc` + WAL mode, DBeaver-compatible), MySQL 8.4 LTS / XAMPP MariaDB (optional `dev`/`xampp` profiles), H2 (isolated test profile) |
| **Testing** | JUnit 5, Mockito, AssertJ, MockMvc, Vitest 3, React Testing Library, Playwright |
| **Deployment & DevOps** | Vercel (Frontend SPA + `/api` proxy), Render (Dockerized Spring Boot Backend), Docker & Docker Compose, Nginx 1.27 Alpine, GitHub Actions, Jenkins |

---

## 4. Running Locally

### Option A: Local Mode with SQLite + DBeaver (Recommended)
1. **Start Spring Boot Backend (creates persistent `backend/data/trustpay_guardian.db`):**
   ```bash
   cd backend
   ./mvnw spring-boot:run
   # Windows: .\mvnw.cmd spring-boot:run
   ```
   - Open **DBeaver → New Connection → SQLite** and select `backend/data/trustpay_guardian.db` to inspect registered users, accounts, transactions, and fraud alerts live.
2. **Start React Frontend:**
   ```bash
   cd frontend
   npm install
   npm run dev
   ```
3. Access the local app:
   - **Frontend UI:** `http://localhost:5173`
   - **Backend REST API:** `http://localhost:8080/api/v1`
   - **Swagger OpenAPI Docs:** `http://localhost:8080/swagger-ui.html`

### Option B: Local Mode with XAMPP MySQL
If running MySQL via XAMPP Control Panel on port `3306`:
```bash
cd backend
.\mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=xampp
```

### Option C: Full Docker Stack (Optional)
```bash
docker compose up --build
```

---

## 5. Cloud Deployment (Vercel + Render)
- **Frontend (Vercel — `https://trust-pay-guardian.vercel.app/`):**
  - [`vercel.json`](vercel.json) and [`frontend/vercel.json`](frontend/vercel.json) configure Vite build + SPA fallback and proxy `/api/:path*` to `https://trustpay-guardian.onrender.com/api/:path*` so API requests and `HttpOnly` refresh cookies work same-origin without 405 or CORS errors.
- **Backend (Render — `https://trustpay-guardian.onrender.com/`):**
  - [`render.yaml`](render.yaml) deploys [`backend/Dockerfile`](backend/Dockerfile) with `SPRING_PROFILES_ACTIVE=render`, auto-generated `APP_SECURITY_JWT_SECRET`, and `FRONTEND_ORIGIN=https://trust-pay-guardian.vercel.app,http://localhost:5173`.
  - **Persistence Note on Render:** Render's free web service container disk resets on restarts/redeploys. To persist registered user data across Render restarts, attach a Render Persistent Disk mounted at `/app/data` (or configure `SPRING_DATASOURCE_URL` to an external MySQL database).

---

## 6. Staff Console Bootstrap Credentials
Customer accounts are created strictly when real users register via `/register`. For demonstrating the Fraud Analyst triage desk and Admin User Governance, initial staff accounts are bootstrapped on startup (password configured via `DEV_SEED_PASSWORD`, defaulting locally to `DemoSeedPassword123!`):

| Role | Email | Access Scope |
|---|---|---|
| **FRAUD_ANALYST** | `analyst@trustpay.internal` | Fraud alert queue, forensic breakdown, release/block decisions |
| **ADMIN** | `admin@trustpay.internal` | Executive analytics, registered user governance, account freeze, rule tuning, audit trail |

---

## 7. Verification & Test Commands

### Backend Verification
```bash
cd backend
./mvnw clean verify
```

### Frontend Verification
```bash
cd frontend
npm run lint
npm test -- --run
npm run build
npm run e2e
```

---

## 8. Documentation Suite

| Document | Purpose & Contents |
|---|---|
| [System Architecture](docs/ARCHITECTURE.md) | High-level component interactions, state machine, and fraud engine pipeline |
| [Requirements Traceability](docs/REQUIREMENTS_TRACEABILITY.md) | Bidirectional mapping of specifications to code implementation and tests |
| [Database Schema Design](docs/DATABASE_DESIGN.md) | Entity relational model, indexes, balance check constraints, and Flyway migrations |
| [Security Review](docs/SECURITY_REVIEW.md) | OWASP Top 10 assessment, cryptographic controls, and token security analysis |
| [Decisions Log (ADR)](docs/DECISIONS.md) | Architectural Decision Records explaining key design trade-offs |
| [Interactive Demo Walkthrough](docs/DEMO_WALKTHROUGH.md) | Step-by-step guide to executing low-risk, held, and blocked transfer scenarios |
| [Threat Model](docs/THREAT_MODEL.md) | STRIDE threat classification, attack vectors, and mitigations |
| [Runbook](docs/RUNBOOK.md) | Operational playbooks for production deployment, backups, and disaster recovery |

---

## 9. License
Developed under the **MIT License**.
