# Expense Tracker — Interview Guide & Technical Deep Dive

A complete end-to-end explanation of the project: architecture, flows, design patterns, security, scaling, and common interview questions.

---

## Table of Contents

1. [Elevator Pitch](#1-elevator-pitch)
2. [What the Project Does](#2-what-the-project-does)
3. [Tech Stack](#3-tech-stack)
4. [Architecture Overview](#4-architecture-overview)
5. [End-to-End Request Flow](#5-end-to-end-request-flow)
6. [Core Business Flows](#6-core-business-flows)
7. [Database Design](#7-database-design)
8. [API Surface](#8-api-surface)
9. [Frontend Architecture](#9-frontend-architecture)
10. [Design Patterns Used](#10-design-patterns-used)
11. [Security — How It Works Today](#11-security--how-it-works-today)
12. [Scaling to 1 Million Customers](#12-scaling-to-1-million-customers)
13. [Interview Q&A](#13-interview-qa)
14. [What You Would Improve Next](#14-what-you-would-improve-next)

---

## 1. Elevator Pitch

> **Expense Tracker** is a full-stack personal finance web application where users track expenses, set monthly budgets, borrow against a personal loan limit when they exceed budget, receive alerts (in-app, email, SMS), and get automated monthly reports with CSV export. It is built with **Spring Boot** (REST API + JWT security) and **React** (SPA), using **H2** for local dev and **PostgreSQL** for production.

**Differentiator for interviews:** The budget–loan integration — when you spend over budget, the app does not just warn you; it can auto-borrow from a configured loan credit line, link that loan to the expense, reverse it on delete/update, and deduct outstanding loan from next month’s budget via a scheduled job.

---

## 2. What the Project Does

| Feature | Description |
|---------|-------------|
| **Auth** | Register, login, JWT sessions, profile & password change |
| **Expenses** | CRUD with category, date, payment method, pagination |
| **Budgets** | Overall or per-category monthly limits |
| **Over-budget flow** | 409 conflict → user confirms → auto-loan if eligible |
| **Loans** | Credit limit, borrow/repay, transaction history |
| **Dashboard** | Monthly spend, budget status, loan summary, category breakdown |
| **Notifications** | In-app + email (+ SMS stub); deduped budget alerts |
| **Reports** | Manual or cron-generated monthly reports + CSV email attachment |
| **Admin** | List users, enable/disable accounts |

**Demo accounts** (seeded on first run):

- `user@expense.com` / `user123`
- `admin@expense.com` / `admin123`

**Currency:** INR (₹) in UI and notification emails.

---

## 3. Tech Stack

### Backend

| Component | Technology |
|-----------|------------|
| Language | Java 11 |
| Framework | Spring Boot 2.7.18 |
| Web | Spring MVC (REST) |
| Persistence | Spring Data JPA + Hibernate |
| Security | Spring Security + JWT (jjwt 0.11.5) |
| Validation | Bean Validation (`@Valid`) |
| Mail | JavaMail (SMTP) |
| API docs | springdoc-openapi (Swagger UI) |
| Dev DB | H2 (file mode) |
| Prod DB | PostgreSQL 15 |
| Build | Maven 3.9+ |
| Tests | JUnit 5 + Mockito |

### Frontend

| Component | Technology |
|-----------|------------|
| UI | React 18 |
| Build | Vite 5 |
| Routing | React Router 6 |
| HTTP | Axios |
| State | React Context (auth) |
| Dev proxy | Vite → `localhost:8080/api` |

### Infrastructure

| Component | Technology |
|-----------|------------|
| Containers | Docker Compose (PostgreSQL) |
| Profiles | `dev` (H2) / `prod` (PostgreSQL) |
| Secrets | `.env` + environment variables |

---

## 4. Architecture Overview

```
┌─────────────────────────────────────────────────────────────────┐
│                        CLIENT (Browser)                          │
│  React SPA — Login, Dashboard, Expenses, Budgets, Loans, etc. │
│  localStorage: JWT token + user JSON                             │
└────────────────────────────┬────────────────────────────────────┘
                             │ HTTPS / HTTP
                             │ Authorization: Bearer <JWT>
                             ▼
┌─────────────────────────────────────────────────────────────────┐
│                    SPRING BOOT API (:8080)                       │
│  ┌──────────────┐  ┌──────────────┐  ┌──────────────────────┐ │
│  │ Controllers  │→ │   Services   │→ │ Repositories (JPA)   │ │
│  │ (REST layer) │  │ (business)   │  │ (data access)        │ │
│  └──────────────┘  └──────────────┘  └──────────┬───────────┘ │
│  ┌──────────────┐  ┌──────────────┐             │              │
│  │ JWT Filter   │  │ Scheduler    │             ▼              │
│  │ SecurityConfig│ │ (cron jobs)  │    ┌──────────────┐       │
│  └──────────────┘  └──────────────┘    │  H2 / Postgres│       │
│  ┌──────────────┐                     └──────────────┘       │
│  │ MailService  │──→ SMTP (Gmail)                             │
│  │ SmsService   │──→ Twilio (stub / demo log)                 │
│  └──────────────┘                                             │
└─────────────────────────────────────────────────────────────────┘
```

### Layered structure (backend)

```
com.expensetracker/
├── controller/     # HTTP: parse request, return JSON, HTTP status codes
├── service/        # Business rules, transactions, orchestration
├── repository/     # Database queries (Spring Data JPA)
├── entity/         # JPA entities (tables)
├── dto/            # API request/response objects (not exposed to DB)
├── security/       # JWT, filter, UserPrincipal
├── config/         # Security, CORS, data seeding
├── exception/      # Custom exceptions + @RestControllerAdvice
├── scheduler/      # Monthly report + loan deduction cron
└── util/           # CurrencyConstants, etc.
```

**Why layers matter in interviews:** Controllers stay thin; services own business logic; repositories only talk to the DB. This makes testing and scaling easier.

---

## 5. End-to-End Request Flow

### Example: User adds an expense that exceeds budget

```
1. User fills form in Expenses.jsx
2. Frontend: POST /api/expenses { amount, categoryId, expenseDate, ... }
3. Axios interceptor adds: Authorization: Bearer <jwt>
4. JwtAuthenticationFilter:
   - Extract token → validate signature & expiry
   - Load UserPrincipal from email claim
   - Set SecurityContext
5. ExpenseController.create() → ExpenseService.create()
6. ExpenseService:
   a. Validate category belongs to user
   b. BudgetService.analyzeExceed() — check limits
   c. If over budget & !confirmExceed → throw BudgetExceededException
7. GlobalExceptionHandler → HTTP 409 + JSON { code, warnings, loanAvailable, ... }
8. Frontend BudgetConfirmModal shows warnings
9. User confirms → POST again with confirmExceed: true
10. ExpenseService:
    - LoanService.borrowForBudgetOverage()
    - Save expense with loanBorrowedAmount
    - BudgetService.checkBudgetsAfterExpense() → notification if first cross
11. HTTP 201 + ExpenseResponse
12. Frontend refreshes list, shows success message
```

### Authentication flow

```
Register/Login → AuthService
  → BCrypt hash (register) / AuthenticationManager (login)
  → JwtTokenProvider.generateToken(userId, email, role)
  → Frontend stores token in localStorage
  → All subsequent requests: Bearer token
  → On 401: clear storage, redirect to /login
```

---

## 6. Core Business Flows

### 6.1 Budget exceed + loan (most important flow)

**Problem:** User has budget ₹1000, already spent ₹1100, tries to add ₹200 more.

**Logic (`BudgetService.analyzeExceed`):**

- Computes **incremental** loan needed = how much *this* expense pushes further over budget
- Not total overage (that was a bug we fixed)
- Scenarios:
  - `LOAN_LIMIT_REQUIRED` — user never set a loan credit limit
  - `LOAN_INSUFFICIENT` — overage > available loan
  - `CONFIRM_WITH_LOAN` — user can confirm and auto-borrow

**On confirm:**

- `LoanService.borrowForBudgetOverage()` increases `user.loanOutstanding`
- Expense stores `loanBorrowedAmount` for reversal on edit/delete

### 6.2 Notifications

Every alert goes through `NotificationService.notifyUser()`:

1. Save row in `notifications` table (in-app)
2. `MailService.send()` — real SMTP if `MAIL_ENABLED=true`, else `[MAIL-DEMO]` log
3. `SmsService.send()` — demo log unless Twilio configured

**Deduping:** Budget exhausted alert fires **once per budget label per month** (`notifyBudgetExhaustedOnce`).

### 6.3 Monthly cron job

`MonthlyReportScheduler` — runs **8 AM on the 1st of every month**:

1. `ReportService.generateForAllUsers(previousMonth)` — report + email + CSV
2. `BudgetService.applyOutstandingLoanDeductionsForAllUsers(currentMonth)`:
   - If user has outstanding loan → reduce next month’s overall budget
   - Auto-repay loan from that deduction
   - Notify user (`LOAN_BUDGET_DEDUCTION`)

### 6.4 Reports

- **Manual:** User clicks "Generate & notify" → same pipeline as cron for one user/period
- **CSV export:** Direct download without saving report
- Email body: plain text summary + CSV attachment (no raw JSON in email)

---

## 7. Database Design

### Entities (logical relationships via `userId`, `categoryId` — no JPA `@ManyToOne`)

| Table | Purpose | Key columns |
|-------|---------|-------------|
| `users` | Accounts | email, password (BCrypt), role, loanCreditLimit, loanOutstanding |
| `categories` | Expense categories | name, userId (null = system default) |
| `expenses` | Transactions | userId, categoryId, amount, expenseDate, loanBorrowedAmount |
| `budgets` | Monthly limits | userId, year, month, categoryId (null = overall), limitAmount |
| `notifications` | In-app alerts | userId, message, type, readFlag |
| `loan_transactions` | Borrow/repay history | userId, amount, type, description |
| `monthly_reports` | Generated reports | userId, year, month, totalAmount, summaryJson |

### Design choice: no FK constraints in JPA

- Relationships are **application-enforced** (`ExpenseService.getOwned()` checks `userId`)
- Simpler schema evolution with `ddl-auto: update`
- Trade-off: no DB-level referential integrity

### Index

- `expenses`: `(userId, expenseDate)` for dashboard and report queries

---

## 8. API Surface

Base path: `/api`

| Area | Endpoints | Auth |
|------|-----------|------|
| Auth | `POST /auth/register`, `/login`, `GET /me` | Public (register/login) |
| Expenses | CRUD `/expenses` | User |
| Categories | `GET`, `POST /categories` | User |
| Budgets | `GET`, `POST`, `PUT /budgets` | User |
| Loans | `GET`, `PUT /limit`, `POST /borrow`, `/repay` | User |
| Dashboard | `GET /dashboard/summary` | User |
| Notifications | `GET`, `PATCH /{id}/read` | User |
| Reports | `GET`, `POST /generate`, CSV export | User |
| Profile | `GET`, `PUT /profile`, `PUT /password` | User |
| Admin | `GET /users`, `PATCH /users/{id}/enabled` | ADMIN only |

**Special HTTP status:** `409 Conflict` on budget exceed (frontend handles with modal).

---

## 9. Frontend Architecture

```
src/
├── App.jsx              # Routes
├── main.jsx             # Entry + AuthProvider
├── api/client.js        # Axios instance, JWT, 409 handling, CSV download
├── context/AuthContext.jsx   # login, register, logout, /me bootstrap
├── components/
│   ├── Layout.jsx       # Nav shell
│   ├── PrivateRoute.jsx # Auth + admin guard
│   └── BudgetConfirmModal.jsx  # 409 UX
├── pages/               # One page per feature
└── utils/currency.js    # ₹ formatting
```

**State management:** Local component state + `AuthContext` only (no Redux). Appropriate for this app size.

**API pattern:** Each page calls `api.get/post/put/delete` directly; no separate React Query layer.

---

## 10. Design Patterns Used

| Pattern | Where | Interview talking point |
|---------|-------|-------------------------|
| **Layered Architecture** | controller → service → repository | Separation of concerns |
| **MVC** | Spring MVC controllers + JPA models | Standard Spring pattern |
| **Repository** | `UserRepository`, `ExpenseRepository`, etc. | Spring Data JPA abstracts SQL |
| **DTO** | `ExpenseRequest`, `ExpenseResponse`, etc. | API contract ≠ DB schema |
| **Service Layer** | `ExpenseService`, `BudgetService` | Business logic not in controllers |
| **Dependency Injection** | Constructor injection everywhere | Spring IoC container |
| **Filter Chain** | `JwtAuthenticationFilter` | Cross-cutting auth before controllers |
| **Adapter** | `UserPrincipal` implements `UserDetails` | Bridge domain User to Spring Security |
| **Strategy-like** | `BudgetExceedAnalysis` scenarios | Different behavior per scenario enum |
| **Template Method** | `NotificationService.notifyUser()` | Same pipeline: DB → email → SMS |
| **Global Exception Handler** | `@RestControllerAdvice` | Centralized 400/401/404/409 mapping |
| **Command / Seeding** | `DataInitializer` (CommandLineRunner) | Bootstrap data on startup |
| **Scheduled Task** | `@Scheduled` cron | Background jobs |
| **Facade** | `api/client.js` | Single HTTP entry for frontend |
| **Guard / HOC** | `PrivateRoute` | Route protection |
| **Context Provider** | `AuthContext` | Shared auth state |

**Not used (and why that’s OK for this project):**

- **Factory / Builder** — entities are simple; not needed yet
- **Observer** — notifications are synchronous service calls, not event bus
- **CQRS** — reads and writes share same models (fine at this scale)
- **Microservices** — monolith is correct for current scope

---

## 11. Security — How It Works Today

### Authentication

- **JWT (HS256)**, 24-hour expiry
- Claims: `sub` (userId), `email`, `role`
- Secret: `JWT_SECRET` env var (default in dev — **must change in prod**)
- Passwords: **BCrypt** one-way hash

### Authorization

- **Stateless** — no server sessions
- **URL-based roles:** `/api/admin/**` requires `ROLE_ADMIN`
- **Row-level:** services check `entity.userId == currentUserId`
- Disabled users: cannot authenticate; filter rejects disabled accounts

### CORS

- Allowed origins from config (`localhost:5173`, etc.)
- Credentials-friendly setup for SPA

### Frontend token storage

- JWT in **localStorage**
- **Risk:** XSS could steal token
- **Production improvement:** httpOnly cookies + refresh tokens

### What is NOT implemented (be honest in interviews)

- Refresh tokens / token rotation
- Rate limiting / brute-force protection on login
- MFA / OAuth2 social login
- Field-level encryption for PII
- Audit logging of admin actions
- OWASP API security headers beyond Spring defaults
- `@PreAuthorize` on methods (only URL rules today)

---

## 12. Scaling to 1 Million Customers

**Honest answer:** The current app is a **well-structured monolith for thousands of users**, not millions out of the box. Here is how you would evolve it in an interview discussion.

### 12.1 Current bottlenecks

| Bottleneck | Why it breaks at scale |
|------------|------------------------|
| Single PostgreSQL | Write/read ceiling, no HA |
| `ddl-auto: update` | Unsafe for prod schema changes |
| In-process `@Scheduled` | Duplicate cron if multiple instances |
| `findAll()` users in cron | Memory + time linear in user count |
| No caching | Dashboard hits DB every page load |
| No CDN / static separation | Frontend served from Vite dev or basic hosting |
| Synchronous email/SMS | Blocks request thread on slow SMTP |
| No message queue | Cannot absorb notification spikes |

### 12.2 Scaling roadmap (what to say in interview)

#### Phase 1 — Vertical + hardening (0 → 50K users)

- Move to **managed PostgreSQL** (RDS, Cloud SQL)
- **Flyway/Liquibase** for migrations
- **Connection pooling** tuning (HikariCP max pool size)
- **Redis** cache for dashboard summary (TTL 1–5 min per user/month)
- **Secrets manager** for JWT, SMTP, DB passwords
- **HTTPS** everywhere, rotate JWT secret
- **Rate limiting** on `/api/auth/login` (e.g. Bucket4j or API gateway)

#### Phase 2 — Horizontal API (50K → 500K users)

```
                    ┌─────────────┐
                    │ Load Balancer│
                    └──────┬──────┘
           ┌───────────────┼───────────────┐
           ▼               ▼               ▼
      API Instance 1  API Instance 2  API Instance N
      (stateless)     (stateless)     (stateless)
           └───────────────┼───────────────┘
                           ▼
              ┌────────────────────────┐
              │ PostgreSQL Primary      │
              │ + Read Replicas         │
              └────────────────────────┘
                           │
              ┌────────────────────────┐
              │ Redis (cache + sessions)│
              └────────────────────────┘
```

- **Stateless API** — already JWT-based; scale instances behind ALB/nginx
- **Read replicas** for reports, dashboard, expense list
- **Partition-friendly queries** — always filter by `userId` + date range (already done)
- **Pagination** — already on expenses; extend everywhere

#### Phase 3 — Async & distributed jobs (500K → 1M+ users)

```
API ──publish──► RabbitMQ / SQS / Kafka
                      │
        ┌─────────────┼─────────────┐
        ▼             ▼             ▼
   Email Worker  Report Worker  SMS Worker
```

- **Outbox pattern** for notifications — don’t send email in HTTP request
- **Distributed scheduler** — Quartz cluster or AWS EventBridge + Lambda per job shard
- **Shard cron by userId % N** — 10 workers each process 1/10 of users
- **Idempotency keys** on report generation (avoid duplicate emails)

#### Phase 4 — Data growth

| Strategy | Application |
|----------|-------------|
| **Indexing** | `(userId, expenseDate)`, `(userId, year, month)` on budgets/reports |
| **Archival** | Move expenses older than 2 years to cold storage |
| **Table partitioning** | Partition `expenses` by month on PostgreSQL |
| **Search** | Elasticsearch for expense description search if needed |
| **CQRS (optional)** | Pre-aggregate monthly totals in `user_monthly_summary` table updated on write |

#### Phase 5 — Multi-region (if global)

- Geo-routed DNS
- DB: CockroachDB / Aurora Global / per-region with async replication
- Object storage (S3) for CSV report archives
- CDN for React static assets

### 12.3 Security at million-user scale

| Concern | Solution |
|---------|----------|
| Token theft | Short-lived access token + refresh in httpOnly cookie |
| Brute force | Rate limit + CAPTCHA + account lockout |
| Admin abuse | Audit log + MFA for admin |
| Data isolation | Strict `userId` in every query; integration tests for IDOR |
| DDoS | WAF + Cloudflare + API gateway throttling |
| Compliance | GDPR: export/delete user data endpoints |
| Secrets | Vault / AWS Secrets Manager, never in `.env` in prod |

### 12.4 Rough capacity math (for interview)

- 1M users, 10 expenses/month each = 10M expense rows/month → **partitioning** required within ~1 year
- Dashboard: 1M DAU × 2 loads/day = 2M reads/day → **cache** reduces DB to ~200K if 90% hit rate
- Monthly cron: 1M users × (report + email) → **must be async queue**, not synchronous loop

---

## 13. Interview Q&A

### "Walk me through the project."

> I built a full-stack expense tracker with Spring Boot and React. Users log in with JWT, track expenses by category, set monthly budgets, and when they exceed budget they can auto-borrow from a personal loan limit. The system sends in-app, email, and SMS notifications, generates monthly reports with CSV attachments, and runs a cron on the 1st of each month to generate reports and deduct outstanding loans from the next month’s budget. Admin can enable/disable users. I used a layered architecture with DTOs, service-layer business logic, and Spring Data repositories, with PostgreSQL for production and H2 for local dev.

### "What was the hardest problem?"

> Budget vs loan math. Initially loan eligibility used total over-budget amount instead of incremental overage for the current expense. I fixed `BudgetService.analyzeExceed()` to compute only the *additional* loan needed for this transaction, added `loanBorrowedAmount` on expenses for reversal on delete/update, and wrote unit tests for the scenarios.

### "How do you handle over-budget expenses?"

> POST expense → service analyzes budgets → if exceeded without `confirmExceed`, return **409** with analysis payload → frontend modal → user confirms → service auto-borrows and saves expense. This is a deliberate **optimistic conflict** pattern instead of silent failure.

### "What design patterns did you use?"

> Layered architecture, Repository, DTO, Service layer, JWT Filter chain, Adapter (`UserPrincipal`), Global exception handler, Scheduled task, and a Facade for the frontend API client. Notification pipeline is a simple Template Method: persist → email → SMS.

### "How is security implemented?"

> Stateless JWT auth with BCrypt passwords. `JwtAuthenticationFilter` validates every request. Admin routes are role-protected. Services enforce ownership by checking `userId` on every resource access. CORS is configured for the SPA origin.

### "How would you scale to a million users?"

> Today it’s a monolith suitable for small/medium load. I’d: (1) managed PostgreSQL with read replicas and Flyway migrations, (2) Redis caching for dashboard, (3) horizontal stateless API instances behind a load balancer, (4) async notification workers via a message queue, (5) distributed/sharded cron for monthly reports, (6) table partitioning on expenses by date, (7) refresh tokens and rate limiting for security. The code is already user-scoped in queries which helps sharding later.

### "Why monolith and not microservices?"

> For this domain and team size, a monolith gives faster development, simpler transactions (expense + loan + notification in one `@Transactional`), and easier debugging. I’d split only when bounded contexts grow — e.g. separate **Notification Service** and **Reporting Service** first, because they’re async and resource-heavy.

### "What about transactions?"

> `ExpenseService.create()` is `@Transactional` — expense save, loan borrow, and notification happen atomically where needed. Loan reversal on delete is also transactional. Cron jobs use per-user try/catch so one failure doesn’t roll back the whole batch.

### "How do you test?"

> `BudgetServiceLoanTest` — Mockito unit tests for incremental loan logic. I’d add integration tests with `@SpringBootTest` + Testcontainers PostgreSQL, MockMvc for 409 flow, and security tests for admin routes.

### "What would you do differently?"

> Flyway from day one, refresh tokens, async email via queue, Vitest for frontend, method-level `@PreAuthorize`, and never store JWT in localStorage in production.

---

## 14. What You Would Improve Next

Priority order for portfolio + production readiness:

1. **Flyway migrations** — replace `ddl-auto: update`
2. **`.env` + secrets** — document MAIL setup; use secrets manager in prod
3. **Async notifications** — Spring `@Async` or RabbitMQ
4. **Integration tests** — auth, expense 409, report generation
5. **Redis cache** — dashboard summary
6. **Refresh tokens** — security hardening
7. **Distributed scheduler** — ShedLock or external cron
8. **Observability** — Actuator, Prometheus, structured logs
9. **Frontend tests** — Vitest + React Testing Library
10. **CI/CD** — GitHub Actions: build, test, deploy

---

## Quick Reference — Run the Project

```powershell
# Backend (loads .env if present)
cd expense-tracker\backend
.\start-backend.ps1

# Frontend
cd expense-tracker\frontend
npm run dev

# Prod DB
cd expense-tracker
docker compose up -d
$env:SPRING_PROFILES_ACTIVE="prod"
# then start backend
```

**Swagger:** http://localhost:8080/swagger-ui.html  
**Frontend:** http://localhost:5173

---

*Document generated for interview preparation. Align answers with what you personally built and can defend in depth.*
