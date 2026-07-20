# Expense Tracker — End-to-End Guide & Backend Documentation

This document explains **what works today**, **how data flows end-to-end**, and **every major backend class** (why it exists, key annotations, and how pieces connect).

---

## Table of contents

1. [What is working end-to-end](#1-what-is-working-end-to-end)
2. [System architecture diagram](#2-system-architecture-diagram)
3. [Request lifecycle (one API call)](#3-request-lifecycle-one-api-call)
4. [Layered architecture (why we use it)](#4-layered-architecture-why-we-use-it)
5. [Configuration](#5-configuration)
6. [Security (JWT) — full explanation](#6-security-jwt--full-explanation)
7. [Entities (database tables)](#7-entities-database-tables)
8. [Repositories](#8-repositories)
9. [DTOs (Data Transfer Objects)](#9-dtos-data-transfer-objects)
10. [Services (business logic)](#10-services-business-logic)
11. [Controllers (REST API)](#11-controllers-rest-api)
12. [Exceptions & error handling](#12-exceptions--error-handling)
13. [Scheduler](#13-scheduler)
14. [Annotations glossary](#14-annotations-glossary)
15. [All API endpoints](#15-all-api-endpoints)
16. [Is this enough for the real world?](#16-is-this-enough-for-the-real-world)

---

## 1. What is working end-to-end

### Full user journey (frontend + backend)

| Step | What happens | Works? |
|------|----------------|--------|
| 1 | Open React app → Login / Register | ✅ |
| 2 | JWT stored in browser → sent on every API call | ✅ |
| 3 | Dashboard shows monthly spend + by category | ✅ |
| 4 | Add / edit / delete expenses | ✅ |
| 5 | Budget exceed → popup → confirm or cancel | ✅ |
| 6 | Set monthly budgets (overall or per category) | ✅ |
| 7 | Notifications list (in-app) when budget exceeded | ✅ |
| 8 | Generate monthly report (manual) | ✅ |
| 9 | Scheduled report job (1st of month, 8 AM) | ✅ (runs while backend is up) |
| 10 | Profile: name, last name, phone, password | ✅ |
| 11 | Loans: set limit, borrow, repay, eligibility check | ✅ |
| 12 | Admin: list users, enable/disable | ✅ |
| 13 | Swagger API docs | ✅ |
| 14 | Real email to inbox | ✅ Set `MAIL_ENABLED=true` + SMTP credentials |
| 15 | Real SMS to phone | ❌ Demo (console log); Twilio API not wired |
| 16 | Data survives server restart | ✅ `dev` = H2 file; `prod` = PostgreSQL |
| 17 | Download monthly report as CSV | ✅ Reports page or API |

### Demo accounts (created on first startup)

- **User:** `user@expense.com` / `user123`
- **Admin:** `admin@expense.com` / `admin123`

---

## 2. System architecture diagram

```
┌─────────────────────────────────────────────────────────────────┐
│  React Frontend (localhost:5173)                                 │
│  Login, Dashboard, Expenses, Budgets, Reports, Profile, Loans   │
└────────────────────────────┬────────────────────────────────────┘
                             │ HTTP + Authorization: Bearer <JWT>
                             ▼
┌─────────────────────────────────────────────────────────────────┐
│  Spring Boot Backend (localhost:8080)                            │
│  ┌──────────────┐  ┌──────────────┐  ┌────────────────────────┐ │
│  │ Security     │→ │ Controllers  │→ │ Services               │ │
│  │ JWT Filter   │  │ REST /api/*  │  │ Business rules         │ │
│  └──────────────┘  └──────────────┘  └───────────┬────────────┘ │
│                                                   ▼              │
│                                        ┌────────────────────────┐ │
│                                        │ Repositories (JPA)     │ │
│                                        └───────────┬────────────┘ │
└────────────────────────────────────────────────────┼────────────┘
                                                     ▼
                                          ┌─────────────────────┐
                                          │ Database             │
                                          │ dev: H2 (file)       │
                                          │ prod: PostgreSQL     │
                                          └─────────────────────┘
```

---

## 3. Request lifecycle (one API call)

Example: **POST /api/expenses** (add expense)

1. **Browser** sends JSON + `Authorization: Bearer eyJhbG...`
2. **Tomcat** receives HTTP request on port 8080
3. **JwtAuthenticationFilter** runs first:
   - Reads token from header
   - Validates signature & expiry
   - Loads user from DB by email in token
   - Puts user in `SecurityContext` (so we know who is logged in)
4. **Spring Security** checks: is `/api/expenses` allowed for this user? → must be authenticated
5. **ExpenseController** receives body → validates with `@Valid`
6. **ExpenseService**:
   - Checks category belongs to user
   - Calls `BudgetService.previewExceed()` — if over budget and no `confirmExceed`, throws `BudgetExceededException`
   - Saves expense to DB
   - Calls `checkBudgetsAfterExpense()` → may create notification + log email/SMS
7. **Response** returns `ExpenseResponse` JSON (200 OK)
8. If budget exceeded without confirm → **409 Conflict** with `BUDGET_EXCEEDED` code → frontend shows popup

---

## 4. Layered architecture (why we use it)

| Layer | Package | Responsibility | Why separate? |
|-------|---------|----------------|---------------|
| **Controller** | `controller` | HTTP: URLs, status codes, JSON in/out | Thin — no business rules |
| **Service** | `service` | Rules: budgets, loans, ownership | Testable, reusable |
| **Repository** | `repository` | Database queries | Spring Data generates SQL |
| **Entity** | `entity` | Table structure | JPA maps objects ↔ rows |
| **DTO** | `dto` | API request/response shapes | Don't expose passwords/entities |
| **Security** | `security` | JWT, login identity | Cross-cutting concern |
| **Config** | `config` | Beans, CORS, seed data | Startup wiring |
| **Exception** | `exception` | Errors → HTTP status | Consistent API errors |

**Rule:** Controller never talks to DB directly. Service never knows about HTTP headers.

---

## 5. Configuration

### `ExpenseTrackerApplication.java`

```java
@SpringBootApplication
@EnableScheduling
public class ExpenseTrackerApplication { ... }
```

| Annotation | Meaning |
|------------|---------|
| `@SpringBootApplication` | Enables auto-config: web server, JPA, security, etc. |
| `@EnableScheduling` | Allows `@Scheduled` methods (monthly report cron job) |

`main()` starts embedded Tomcat and loads all beans.

---

### `application.yml` (shared)

All profiles share JWT, CORS, mail/SMS flags, and JPA `ddl-auto: update` (Hibernate creates/updates tables from entities — no Flyway yet).

| Property | Purpose |
|----------|---------|
| `server.port: 8080` | API port |
| `spring.profiles.active` | Active profile (`dev` default, or `prod` via env) |
| `spring.jpa.hibernate.ddl-auto: update` | Auto-create/update tables from entities |
| `app.jwt.secret` | Key to sign JWT tokens |
| `app.jwt.expiration-ms` | Token lifetime (24 hours) |
| `app.cors.allowed-origins` | React dev server allowed to call API |
| `app.mail.enabled` | `false` = log only; `true` = real SMTP |
| `app.sms.enabled` | `false` = log only |

Database connection settings live in **profile-specific** files (below), not in the main `application.yml`.

---

### Spring profiles & database

The backend uses two profiles. Switch with `SPRING_PROFILES_ACTIVE` or Maven `-Dspring-boot.run.profiles=...`.

| Profile | File | Database | Data persists? | When to use |
|---------|------|----------|----------------|-------------|
| **`dev`** (default) | `application-dev.yml` | H2 **file** at `backend/data/` | ✅ Yes | Local coding, quick start |
| **`prod`** | `application-prod.yml` | PostgreSQL | ✅ Yes | GitHub demo, deployment, real data |

#### `dev` profile — H2 file

```yaml
spring:
  datasource:
    url: jdbc:h2:file:./data/expensetracker;DB_CLOSE_ON_EXIT=FALSE
    username: sa
    password:   # empty
  h2:
    console:
      enabled: true
      path: /h2-console
```

- Data file: `backend/data/expensetracker.mv.db` (gitignored)
- **H2 console:** http://localhost:8080/h2-console  
  - JDBC URL: `jdbc:h2:file:./data/expensetracker`  
  - User: `sa`, Password: *(leave empty)*

**Run (default — no flag needed):**

```powershell
cd backend
mvn spring-boot:run
```

#### `prod` profile — PostgreSQL

```yaml
spring:
  datasource:
    url: jdbc:postgresql://${DB_HOST:localhost}:${DB_PORT:5432}/${DB_NAME:expensetracker}
    username: ${DB_USERNAME:expense}
    password: ${DB_PASSWORD:expense123}
```

**1. Start PostgreSQL (Docker, from project root):**

```powershell
docker compose up -d
```

This uses `docker-compose.yml` (Postgres 15, database `expensetracker`, user/password `expense` / `expense123`). Data is stored in a Docker volume `postgres_data`.

**2. Run the API with `prod` profile:**

```powershell
cd backend
mvn spring-boot:run -Dspring-boot.run.profiles=prod
```

Or set env vars (see `.env.example` in project root):

```powershell
$env:SPRING_PROFILES_ACTIVE="prod"
mvn spring-boot:run
```

**Environment variables (prod):**

| Variable | Default | Purpose |
|----------|---------|---------|
| `DB_HOST` | `localhost` | PostgreSQL host |
| `DB_PORT` | `5432` | PostgreSQL port |
| `DB_NAME` | `expensetracker` | Database name |
| `DB_USERNAME` | `expense` | DB user |
| `DB_PASSWORD` | `expense123` | DB password |
| `JWT_SECRET` | *(dev default in yml)* | Change in real deployments |

**Maven dependency:** `org.postgresql:postgresql` (runtime) in `pom.xml`. H2 remains for the `dev` profile only.

**Schema:** Hibernate `ddl-auto: update` creates tables on first startup (same entities work on H2 and PostgreSQL). Column names like `budget_month` / `budget_year` avoid reserved words on both databases.

**Demo users:** `DataInitializer` seeds admin + demo user only when the DB is **empty** (first run on a fresh database).

---

### `SecurityConfig.java`

```java
@Configuration
@EnableWebSecurity
@EnableGlobalMethodSecurity(prePostEnabled = true)
public class SecurityConfig extends WebSecurityConfigurerAdapter
```

| Part | Why |
|------|-----|
| `csrf().disable()` | REST API uses JWT, not cookies — CSRF not needed |
| `STATELESS` session | No server session; every request needs JWT |
| `permitAll` on `/api/auth/**` | Register/login without token |
| `hasRole("ADMIN")` on `/api/admin/**` | Only admins |
| `anyRequest().authenticated()` | Everything else needs login |
| `JwtAuthenticationFilter` before username/password filter | Custom JWT runs first |

`PasswordEncoder` bean → **BCrypt** hashes passwords (never store plain text).

---

### `WebConfig.java`

```java
@Configuration
public class WebConfig implements WebMvcConfigurer {
    public void addCorsMappings(CorsRegistry registry) { ... }
}
```

**CORS** = browser security. React on `localhost:5173` calling API on `localhost:8080` is cross-origin. Without CORS headers, browser blocks the call.

---

### `DataInitializer.java`

```java
@Configuration
public class DataInitializer {
    @Bean
    CommandLineRunner seed(...) { ... }
}
```

| Annotation | Meaning |
|------------|---------|
| `@Bean CommandLineRunner` | Runs once after app starts |
| Logic | If DB empty → create admin, demo user, default categories |

---

## 6. Security (JWT) — full explanation

### Flow: Login → Token → Protected API

```
Register/Login → AuthService → JwtTokenProvider.generateToken()
     → Frontend stores token in localStorage
     → Every request: Header "Authorization: Bearer <token>"
     → JwtAuthenticationFilter validates → SecurityContext has UserPrincipal
```

### `UserPrincipal.java`

Implements Spring's `UserDetails` — wraps `User` entity for security framework.

- `getAuthorities()` → `ROLE_USER` or `ROLE_ADMIN`
- `isEnabled()` → disabled users cannot login

### `CustomUserDetailsService.java`

```java
@Service
public class CustomUserDetailsService implements UserDetailsService {
    public UserDetails loadUserByUsername(String email) { ... }
}
```

Spring Security calls this when you login with email/password.

### `JwtTokenProvider.java`

| Method | Purpose |
|--------|---------|
| `generateToken(UserPrincipal)` | Creates signed JWT with user id, email, role |
| `validateToken(token)` | Checks signature + not expired |
| `getEmailFromToken(token)` | Who is this request from? |
| `getUserIdFromToken(token)` | User id in `sub` claim |

Uses **HMAC-SHA256** with secret from `application.yml`.

### `JwtAuthenticationFilter.java`

```java
@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter
```

- Extends `OncePerRequestFilter` → runs **once per HTTP request**
- If valid JWT → sets `Authentication` in `SecurityContextHolder`
- If no/invalid token → SecurityContext empty → protected endpoints return 401

### `SecurityUtils.java`

Helper to get current logged-in user in services/controllers:

```java
SecurityUtils.currentUserId()  // from SecurityContext
SecurityUtils.isAdmin()
```

### Why JWT (not sessions)?

- Frontend is a SPA (React) on different port
- Stateless: server doesn't store sessions — scales better
- Standard for mobile/SPA apps

---

## 7. Entities (database tables)

JPA (`javax.persistence`) maps Java classes to SQL tables.

### Common entity annotations

| Annotation | Meaning |
|------------|---------|
| `@Entity` | This class is a database table |
| `@Table(name = "users")` | Table name (optional) |
| `@Id` | Primary key |
| `@GeneratedValue(strategy = IDENTITY)` | Auto-increment id |
| `@Column(nullable = false)` | NOT NULL in SQL |
| `@Enumerated(STRING)` | Store enum as text ("USER", not 0/1) |
| `@Column(name = "budget_year")` | Column name (we avoid H2 reserved words `month`, `year`) |

### `User.java`

| Field | Purpose |
|-------|---------|
| email, password | Login (password is BCrypt hash) |
| name, lastName | Profile |
| phone | SMS alerts target |
| role | USER / ADMIN |
| enabled | Admin can disable account |
| loanCreditLimit, loanOutstanding | Loan feature |

### `Expense.java`

One row = one expense. `userId` links to owner (multi-tenant: each user sees only their data).

### `Category.java`

`userId = null` → system default (Food, Transport…). `userId = 5` → custom category for user 5.

### `Budget.java`

Monthly limit per user. `categoryId = null` → overall budget; else per-category.

### `Notification.java`

In-app messages. `readFlag` for unread count on dashboard.

### `MonthlyReport.java`

Stored report with JSON summary. `summaryJson` = CLOB (large text).

### `LoanTransaction.java`

BORROW or REPAY history.

---

## 8. Repositories

```java
public interface ExpenseRepository extends JpaRepository<Expense, Long> { ... }
```

| Concept | Explanation |
|---------|-------------|
| `JpaRepository` | Spring provides `save`, `findById`, `delete`, `findAll` free |
| Method names | `findByUserIdAndYearAndMonth` → Spring generates SQL automatically |
| `@Query` | Custom JPQL when method naming isn't enough |

**Example:** `ExpenseRepository.search(...)` — dynamic filters for date range and category.

---

## 9. DTOs (Data Transfer Objects)

**Why not return `User` entity from API?**  
Entity contains `password` hash — must never leak to JSON.

| DTO | Direction | Purpose |
|-----|-----------|---------|
| `RegisterRequest` | In | Registration form |
| `AuthRequest` | In | Login email/password |
| `AuthResponse` | Out | token + user info |
| `ExpenseRequest` | In | Create/update expense (+ `confirmExceed`) |
| `ExpenseResponse` | Out | Expense + categoryName |
| `UserResponse` | Out | Safe user fields only |
| `BudgetExceededError` | Out | 409 with warnings list |

### Validation annotations on DTOs

| Annotation | Meaning |
|------------|---------|
| `@NotNull` | Required field |
| `@NotBlank` | String not empty |
| `@Email` | Valid email format |
| `@Size(min=6)` | Password length |
| `@DecimalMin("0.01")` | Amount must be positive |
| `@Valid` on controller param | Triggers validation; failures → 400 |

---

## 10. Services (business logic)

### `AuthService`

- `register()` — check duplicate email, BCrypt password, save user, return JWT
- `login()` — `AuthenticationManager` verifies password, return JWT
- `me()` — return current user profile

### `ExpenseService`

- `create()` / `update()` — validate category, **budget preview**, save, notify
- `delete()` — only if `expense.userId == currentUserId`
- `enforceBudgetConfirmation()` — throws `BudgetExceededException` if needed

### `BudgetService`

- `list()` — budgets with spent vs limit
- `previewExceed()` — simulate: current spent + new amount > limit?
- `checkBudgetsAfterExpense()` — after save, if exceeded → notification + mail/SMS

### `CategoryService`

- Lists system + user categories
- `validateCategoryForUser()` — can't use another user's private category

### `DashboardService`

- Sum expenses for month
- Group by category
- Overall budget exceeded flag
- Unread notification count

### `ReportService`

- `buildReport()` — aggregate expenses, JSON summary
- `generateForUser()` — save report, notify user (short in-app message + detailed email body)
- `generateForAllUsers()` — used by scheduler
- `exportCsvForPeriod()` — CSV bytes for a month (summary + all expense rows)
- `getOwnedReport()` — load report only if it belongs to the logged-in user

### `NotificationService`

- `create()` — save in DB
- `notifyUser()` — in-app + `MailService` + `SmsService` (can pass a longer `emailBody` for reports)

### `MailService` / `SmsService`

By default emails are **logged only** (`[MAIL-DEMO]` in the backend console). See [Email setup (real SMTP)](#email-setup-real-smtp) below.

If disabled → `log.info("[MAIL-DEMO]...")` — safe for development.

### Email setup (real SMTP)

The app already includes `spring-boot-starter-mail` and `MailService`. **No code changes needed** — only configuration.

**Flow:** `NotificationService.notifyUser()` → `MailService.send()` → SMTP (if enabled) or console log.

**Enable with environment variables** (do not commit passwords):

```powershell
$env:MAIL_ENABLED="true"
$env:MAIL_USERNAME="your@gmail.com"
$env:MAIL_PASSWORD="your-16-char-app-password"
$env:MAIL_FROM="your@gmail.com"
cd backend
mvn spring-boot:run
```

See `.env.example` in the project root for all variables.

**Gmail steps:**

1. Enable [2-Step Verification](https://myaccount.google.com/security)
2. Create an [App Password](https://myaccount.google.com/apppasswords)
3. Use that password as `MAIL_PASSWORD` (not your normal Gmail password)

| Variable | Default | Purpose |
|----------|---------|---------|
| `MAIL_ENABLED` | `false` | Set `true` to send real email |
| `MAIL_HOST` | `smtp.gmail.com` | SMTP server |
| `MAIL_PORT` | `587` | TLS port |
| `MAIL_USERNAME` | *(empty)* | SMTP login |
| `MAIL_PASSWORD` | *(empty)* | SMTP password / app password |
| `MAIL_FROM` | `expense-tracker@localhost` | From address |

**What sends email:** budget alerts, monthly reports, loan borrow/repay notifications.

**Verify:** Reports page → Generate → inbox should receive mail; backend log shows `Email sent to ...`.

### ProfileService

- Update name, phone
- Change password (verify current password first)

### `LoanService`

- `setCreditLimit()` — can't set below outstanding
- `borrow()` — reject if amount > available credit
- `repay()` — can't repay more than outstanding

### `AdminService`

- List all users
- Enable/disable accounts

### `@Transactional` on service methods

| Why | Meaning |
|-----|---------|
| All DB operations in one method succeed or all roll back | If borrow saves transaction but fails to update user balance, rollback everything |

---

## 11. Controllers (REST API)

```java
@RestController
@RequestMapping("/api/expenses")
public class ExpenseController { ... }
```

| Annotation | Meaning |
|------------|---------|
| `@RestController` | Return JSON (not HTML views) |
| `@RequestMapping` | Base URL prefix |
| `@GetMapping` | HTTP GET |
| `@PostMapping` | HTTP POST |
| `@PutMapping("/{id}")` | HTTP PUT, `{id}` from URL |
| `@DeleteMapping` | HTTP DELETE |
| `@PathVariable Long id` | `/api/expenses/5` → id=5 |
| `@RequestParam` | Query string `?year=2026&month=6` |
| `@RequestBody` | JSON body → Java object |
| `ResponseEntity.ok(...)` | HTTP 200 with body |

Controllers call `SecurityUtils.currentUserId()` — never trust user id from client JSON.

---

## 12. Exceptions & error handling

### Custom exceptions

| Class | HTTP | When |
|-------|------|------|
| `ResourceNotFoundException` | 404 | Expense/budget not found |
| `BadRequestException` | 400 | Duplicate email, invalid loan |
| `ForbiddenException` | 403 | Not allowed |
| `BudgetExceededException` | 409 | Need user confirmation |

### `GlobalExceptionHandler.java`

```java
@RestControllerAdvice
public class GlobalExceptionHandler {
    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ApiError> notFound(...) { ... }
}
```

| Annotation | Meaning |
|------------|---------|
| `@RestControllerAdvice` | Catches exceptions from ALL controllers |
| `@ExceptionHandler` | Maps exception type → HTTP response |

Returns consistent JSON: `{ "status": 404, "message": "...", "timestamp": "..." }`

---

## 13. Scheduler

### `MonthlyReportScheduler.java`

```java
@Scheduled(cron = "0 0 8 1 * *")  // 8:00 AM on day 1 of every month
public void generateMonthlyReports() {
    reportService.generateForAllUsers(previousYear, previousMonth);
}
```

**Note:** Only runs while backend is running. Production often uses external scheduler (Kubernetes CronJob) or Quartz.

---

## 14. Annotations glossary

| Annotation | Layer | Purpose |
|------------|-------|---------|
| `@Service` | Class | Spring bean — business logic |
| `@Repository` | Interface | Spring Data JPA repository |
| `@Component` | Class | Generic Spring bean (e.g. filter) |
| `@Autowired` / constructor inject | Field/Constructor | Dependency injection |
| `@PreAuthorize("hasRole('ADMIN')")` | Method | Role check (admin endpoints) |
| `@EnableScheduling` | App | Enable cron jobs |
| `@PostConstruct` | Method | Run after bean created (JWT key init) |

---

## 15. All API endpoints

### Public (no JWT)

| Method | URL | Purpose |
|--------|-----|---------|
| POST | `/api/auth/register` | Sign up |
| POST | `/api/auth/login` | Get JWT |

### Authenticated (USER + ADMIN)

| Method | URL | Purpose |
|--------|-----|---------|
| GET | `/api/auth/me` | Current user |
| GET/PUT | `/api/profile` | Profile |
| PUT | `/api/profile/password` | Change password |
| GET/POST/PUT/DELETE | `/api/expenses` | Expenses |
| GET/POST | `/api/categories` | Categories |
| GET/POST/PUT | `/api/budgets` | Budgets |
| GET | `/api/dashboard/summary` | Dashboard |
| GET | `/api/notifications` | Notifications |
| PATCH | `/api/notifications/{id}/read` | Mark read |
| GET | `/api/reports` | Report history |
| POST | `/api/reports/generate?year=&month=` | Generate report + notify |
| GET | `/api/reports/export/csv?year=&month=` | Download CSV (no save/notify) |
| GET | `/api/reports/{id}/export/csv` | Download CSV for saved report |
| GET | `/api/loans` | Loan summary |
| PUT | `/api/loans/limit` | Set loan limit |
| POST | `/api/loans/borrow` | Borrow |
| POST | `/api/loans/repay` | Repay |

### Admin only

| Method | URL | Purpose |
|--------|-----|---------|
| GET | `/api/admin/users` | List users |
| PATCH | `/api/admin/users/{id}/enabled` | Enable/disable |

---

## 16. Is this enough for the real world?

### What you already have (strong for learning + interviews)

- Full-stack SPA + REST API
- JWT + roles
- CRUD + pagination
- Business rules (budget, loans, ownership)
- Scheduled jobs
- Integration points (mail/SMS)
- Exception handling
- Layered architecture

### What real production apps usually add

| Gap | Why it matters | Priority |
|-----|----------------|----------|
| **Flyway / Liquibase migrations** | Versioned schema instead of `ddl-auto: update` | Medium (for teams) |
| **Real email + SMS** | User actually gets alerts | Medium |
| **Refresh tokens** | Better security for long sessions | Medium |
| **Unit + integration tests** | Prevent regressions | High for teams |
| **Docker + CI/CD** | Deploy reliably | Medium |
| **Rate limiting** | Prevent abuse | Medium |
| **Audit log** | Who changed what | Low |
| **Receipt upload (S3)** | Real expense apps | Low |
| **Multi-currency** | International users | Low |
| **Password reset via email** | Users forget passwords | High for public apps |
| **Email verification** | Reduce fake accounts | Medium |

### Verdict

| Use case | Enough? |
|----------|---------|
| **Learning Spring Boot** | ✅ Yes |
| **GitHub / interview demo** | ✅ Yes (use `prod` + Docker PostgreSQL) |
| **College mini project** | ✅ Yes |
| **Production fintech app** | ❌ Needs migrations, tests, compliance, real notifications |
| **Startup MVP** | ⚠️ Add real email + password reset + tests next |

**Recommendation:** Your current feature set is **solid for portfolio and interviews**. PostgreSQL via the `prod` profile is ready for GitHub. Next steps for deployable MVP: **real email**, **password reset**, and **a few tests** — optionally **Flyway** when the schema stabilizes.

---

## Quick file map (76 Java files → packages)

```
com.expensetracker/
├── ExpenseTrackerApplication.java    ← Start here
├── config/          SecurityConfig, WebConfig, DataInitializer
├── resources/       application.yml, application-dev.yml, application-prod.yml
├── security/        JWT filter, token provider, UserPrincipal
├── entity/          User, Expense, Budget, Category, ...
├── repository/      JPA interfaces
├── dto/             Request/Response objects
├── service/         Business logic
├── controller/      REST endpoints
├── exception/       Errors + GlobalExceptionHandler
└── scheduler/       Monthly report cron
```

---

## How to study this codebase (suggested order)

1. `ExpenseTrackerApplication` + `application.yml` + profiles (`dev` / `prod`)
2. `SecurityConfig` → `JwtAuthenticationFilter` → `JwtTokenProvider`
3. `AuthController` → `AuthService` → `User` entity
4. `ExpenseController` → `ExpenseService` → `BudgetService`
5. `GlobalExceptionHandler` + `BudgetExceededException`
6. `NotificationService` → `MailService` / `SmsService`
7. `ProfileController`, `LoanController`, `ReportService`, `MonthlyReportScheduler`

Read one HTTP flow completely (login → add expense → budget alert) before jumping between files.

---

*Expense Tracker — Spring Boot 2.7, Java 11, H2 (dev) / PostgreSQL (prod), JWT.*
