# Expense Tracker — Complete Learning Guide (Teacher Style)

Use this document to **understand every piece** of the project: high-level ideas first, then low-level code. Read in order, or jump to a section and ask the AI to explain deeper.

**Companion doc:** [BACKEND_GUIDE.md](./BACKEND_GUIDE.md) has more backend class detail and API list.

---

## Table of contents

1. [How to learn this project](#1-how-to-learn-this-project)
2. [The big picture (30 seconds)](#2-the-big-picture-30-seconds)
3. [Architecture (high level)](#3-architecture-high-level)
4. [Frontend — every file](#4-frontend--every-file)
5. [Backend layers — why they exist](#5-backend-layers--why-they-exist)
6. [Every service explained](#6-every-service-explained)
7. [Key flows step-by-step](#7-key-flows-step-by-step)
8. [Config, security, scheduler](#8-config-security-scheduler)
9. [Database & profiles](#9-database--profiles)
10. [Study plan (recommended order)](#10-study-plan-recommended-order)
11. [Self-test questions](#11-self-test-questions)
12. [Ask the AI to go deeper](#12-ask-the-ai-to-go-deeper)

---

## 1. How to learn this project

### Three levels (always use this order)

| Level | Question you ask | Example |
|-------|------------------|---------|
| **High** | What does the app do? | "User adds expense → budget checked → maybe loan" |
| **Mid** | Which files talk to each other? | `Expenses.jsx` → `ExpenseController` → `ExpenseService` |
| **Low** | What does this line do? | `@Transactional` on `create()` — all DB steps succeed or rollback |

### Best way to study

1. **Run the app** — login, add expense, exceed budget, check loans, generate report.
2. **Pick one flow** from [Section 7](#7-key-flows-step-by-step) and trace it in code.
3. **Read the service** for that flow in [Section 6](#6-every-service-explained).
4. **Ask AI:** "Explain `ExpenseService.create()` line by line" or "Why `@Transactional` here?"

Do **not** try to memorize all 77 Java files at once. Learn **flows**, then **services**, then **details**.

---

## 2. The big picture (30 seconds)

**Expense Tracker** = a web app where users:

- Log in (JWT)
- Record expenses by category
- Set monthly budgets
- Get alerts when budget is exhausted
- Borrow from a personal "loan" when spending over budget
- View dashboard, reports (CSV), profile, loans
- Admin manages users

**Two apps:**

- **React** (browser) — UI on port 5173/5174
- **Spring Boot** (server) — REST API on port 8080 + database

---

## 3. Architecture (high level)

```
┌─────────────────────────────────────────────────────────────┐
│  REACT FRONTEND                                              │
│  pages/ (screens)  +  components/  +  api/client.js (HTTP)   │
│  context/AuthContext (login state, JWT in localStorage)      │
└───────────────────────────┬─────────────────────────────────┘
                            │  JSON + Bearer token
                            ▼
┌─────────────────────────────────────────────────────────────┐
│  SPRING BOOT BACKEND                                         │
│  JwtAuthenticationFilter → Controller → Service → Repository │
└───────────────────────────┬─────────────────────────────────┘
                            ▼
                    H2 (dev) or PostgreSQL (prod)
```

### Why layers?

| Layer | Job | Analogy |
|-------|-----|---------|
| **Controller** | HTTP in/out | Waiter |
| **Service** | Business rules | Chef |
| **Repository** | Database | Pantry |
| **Entity** | Table shape | Recipe card |
| **DTO** | API JSON shape | Order slip (not full recipe) |

**Rule:** Controller never contains "if budget exceeded borrow loan" — that's in **Service**.

---

## 4. Frontend — every file

| File | Purpose | Key idea |
|------|---------|----------|
| `main.jsx` | App entry | Renders `<App />` into DOM |
| `App.jsx` | Routes | `/login`, `/expenses`, `/dashboard`, etc. |
| `context/AuthContext.jsx` | Login state | Saves JWT + user in `localStorage` |
| `api/client.js` | HTTP client | Axios + JWT header + budget error handling + CSV download |
| `components/Layout.jsx` | Nav bar | Links to all pages |
| `components/PrivateRoute.jsx` | Guard | Redirect to login if no token |
| `components/BudgetConfirmModal.jsx` | Budget popup | Loan limit / confirm / not eligible |
| `pages/Login.jsx` | Login form | Calls `AuthContext.login()` |
| `pages/Register.jsx` | Sign up | POST `/api/auth/register` |
| `pages/Dashboard.jsx` | Summary cards | Spent, budget, loan outstanding |
| `pages/Expenses.jsx` | Add/list expenses | Budget modal, `submitting` lock, loan column |
| `pages/Budgets.jsx` | Set monthly limits | Overall or per category |
| `pages/Loans.jsx` | Loan limit, borrow, repay | Shows outstanding / available |
| `pages/Reports.jsx` | Generate report + CSV download | |
| `pages/Notifications.jsx` | In-app alerts | |
| `pages/Profile.jsx` | Name, phone, password | |
| `pages/Admin.jsx` | User list (ADMIN role) | |

### Frontend pattern (repeat everywhere)

```javascript
// 1. Load data on mount
useEffect(() => { api.get('/expenses').then(...) }, []);

// 2. User action → API call
await api.post('/expenses', body);

// 3. Show success/error
setError / setSuccess
```

### Auth flow (frontend)

1. Login → POST `/api/auth/login` → receive `{ token, user }`
2. Save to `localStorage`
3. `client.js` adds `Authorization: Bearer <token>` on every request
4. 401 → clear storage → redirect to login

---

## 5. Backend layers — why they exist

### Package map (~77 Java files)

```
com.expensetracker/
├── ExpenseTrackerApplication.java   ← starts app, @EnableScheduling
├── config/          SecurityConfig, WebConfig, DataInitializer
├── security/        JWT filter, token provider, UserPrincipal
├── entity/          User, Expense, Budget, LoanTransaction, ...
├── repository/      JPA interfaces (auto SQL)
├── dto/             Request/Response JSON objects
├── service/         ALL business logic (most important for learning)
├── controller/      REST endpoints
├── exception/       Errors → HTTP status codes
└── scheduler/       MonthlyReportScheduler (cron)
```

### Controllers (thin — only HTTP)

| Controller | Base URL | Does |
|------------|----------|------|
| `AuthController` | `/api/auth` | register, login |
| `ExpenseController` | `/api/expenses` | CRUD + pagination |
| `BudgetController` | `/api/budgets` | CRUD budgets |
| `LoanController` | `/api/loans` | limit, borrow, repay |
| `DashboardController` | `/api/dashboard` | summary |
| `ReportController` | `/api/reports` | list, generate, CSV export |
| `NotificationController` | `/api/notifications` | list, mark read |
| `ProfileController` | `/api/profile` | update profile, password |
| `CategoryController` | `/api/categories` | list categories |
| `AdminController` | `/api/admin` | users, enable/disable |

---

## 6. Every service explained

### `AuthService`

**Why:** Register and login — hash passwords, issue JWT.

| Method | What |
|--------|------|
| `register()` | Check email unique → BCrypt password → save User |
| `login()` | Spring Security authenticates → JWT from `JwtTokenProvider` |

**Why BCrypt?** Never store plain passwords.

---

### `ExpenseService` ⭐ (core)

**Why:** Expense CRUD + budget check + loan link.

| Method | What |
|--------|------|
| `search()` | Paginated list (Pageable) |
| `create()` | Validate category → `handleBudgetAndLoan()` → save expense → budget alert |
| `update()` | Reverse old loan → recalculate → save |
| `delete()` | Reverse linked loan → delete expense |
| `handleBudgetAndLoan()` | If over budget: throw 409 OR borrow loan if confirmed |
| `saveExpense()` | Sets `loanBorrowedAmount` on entity |

**Why `@Transactional` on create/update/delete?**  
Expense + loan + notification must all succeed or all rollback.

**Why `loanBorrowedAmount` on Expense?**  
So when you delete the expense, we know how much loan to reverse.

---

### `BudgetService` ⭐ (core)

**Why:** Budget CRUD + "will this expense exceed budget?" + loan eligibility.

| Method | What |
|--------|------|
| `create()` / `update()` | Save budget limits |
| `analyzeExceed()` | **Incremental** loan needed (this expense only, not total overage) |
| `checkBudgetsAfterExpense()` | Notify **once** when first crossing budget line |
| `applyOutstandingLoanDeductionForUser()` | Cron: deduct loan from new month budget |
| `spentForBudget()` | Sum expenses for overall or category |

**Why incremental loan?**  
If already ₹200 over budget, adding ₹300 needs ₹300 loan, not ₹500 total overage.

---

### `LoanService` ⭐

**Why:** Credit limit, borrow, repay, auto-loan for budget.

| Method | What |
|--------|------|
| `setCreditLimit()` | Max borrow amount |
| `borrow()` | Manual borrow + notification |
| `borrowForBudgetOverage()` | Silent borrow + over-budget notification |
| `reverseAutoLoan()` | When expense deleted/edited |
| `repay()` | User repays on Loans page |
| `repayFromBudgetDeduction()` | Cron settles loan from budget |

**Why separate `borrowForBudgetOverage`?**  
No duplicate "loan borrowed" notification; sends special over-budget message instead.

---

### `NotificationService`

**Why:** In-app + email + SMS (demo) in one place.

| Method | What |
|--------|------|
| `notifyUser()` | Save notification + email + SMS |
| `notifyUserWithEmailAttachment()` | Report email + CSV file |
| `notifyBudgetExhaustedOnce()` | Dedupe: one alert per budget per month |
| `notifyOverBudgetLoan()` | Loan used for over-budget expense |
| `notifyLoanDeductedFromBudget()` | After cron deduction |

**Why dedupe with `messageStartingWith`?**  
Prevent 10 identical "budget exhausted" alerts.

---

### `MailService`

**Why:** Real SMTP or console demo.

| Method | What |
|--------|------|
| `send()` | Plain text email |
| `sendWithAttachment()` | Email + CSV (reports) |

**Enable real mail:** `MAIL_ENABLED=true` + Gmail app password.

---

### `SmsService`

**Why:** Placeholder — logs to console unless Twilio wired.

---

### `ReportService`

**Why:** Monthly reports + CSV export.

| Method | What |
|--------|------|
| `buildReport()` | Aggregate expenses → JSON summary in DB |
| `generateForUser()` | Save report + email (plain text + CSV attach) |
| `generateForAllUsers()` | Cron path for all users |
| `exportCsvForPeriod()` | CSV bytes for download |
| `buildPlainTextReportEmail()` | Human-readable email (no JSON) |

---

### `DashboardService`

**Why:** One call for dashboard cards — spent, budget, categories, **loan outstanding**.

---

### `CategoryService`

**Why:** Validate category exists for user (global or user-owned).

---

### `ProfileService`

**Why:** Update name/phone; change password with current password check.

---

### `AdminService`

**Why:** List users; enable/disable accounts.

---

## 7. Key flows step-by-step

### Flow A: Login

```
Login.jsx → POST /api/auth/login
  → AuthController → AuthService.login()
  → JwtTokenProvider.createToken()
  → returns { token, user }
  → AuthContext saves localStorage
```

---

### Flow B: Add expense (under budget)

```
Expenses.jsx → POST /api/expenses { amount, categoryId, ... }
  → ExpenseController → ExpenseService.create()
  → BudgetService.analyzeExceed() → not exceeded
  → save expense
  → 200 OK
```

---

### Flow C: Add expense (over budget) ⭐ most important

```
1. POST /api/expenses (confirmExceed: false)
2. ExpenseService → analyzeExceed() → exceeded
3. throw BudgetExceededException → 409 + scenario (LOAN_LIMIT_REQUIRED / INSUFFICIENT / CONFIRM_WITH_LOAN)
4. client.js puts err.budgetInfo → BudgetConfirmModal shows
5. User confirms → POST again with confirmExceed: true
6. handleBudgetAndLoan() → borrowForBudgetOverage()
7. save expense with loanBorrowedAmount
8. checkBudgetsAfterExpense() → maybe budget exhausted notification (once)
```

**Frontend fix:** `submitting` state stops double-click creating duplicate expenses.

---

### Flow D: Delete expense with loan

```
DELETE /api/expenses/{id}
  → reverseLinkedLoan() → LoanService.reverseAutoLoan()
  → delete expense
```

---

### Flow E: Monthly cron (1st of month, 8 AM)

```
MonthlyReportScheduler
  1. generateForAllUsers(previous month) → reports + email + CSV
  2. applyOutstandingLoanDeductionsForAllUsers(current month)
       → reduce overall budget by outstanding loan
       → repayFromBudgetDeduction()
       → notify user
```

---

### Flow F: Pagination (expenses list)

```
GET /api/expenses?page=0&size=50
  → PageRequest.of(0, 50)
  → ExpenseRepository.search(..., Pageable)
  → Spring adds LIMIT/OFFSET
  → returns { content: [...], totalElements, totalPages }
```

---

## 8. Config, security, scheduler

### `config/SecurityConfig`

- JWT filter on every request
- `/api/auth/login`, `/register` = public
- `/api/admin/**` = ADMIN only
- Stateless (no server session)

### `config/WebConfig`

- CORS: React port allowed to call API

### `config/DataInitializer`

- First startup: demo users + default categories

### `security/JwtAuthenticationFilter`

- Reads `Authorization: Bearer ...`
- Validates token → loads user → SecurityContext

### `scheduler/MonthlyReportScheduler`

- `@Scheduled(cron = "0 0 8 1 * *")` = 8 AM on day 1 each month

---

## 9. Database & profiles

| Profile | File | Database |
|---------|------|----------|
| `dev` (default) | `application-dev.yml` | H2 file in `backend/data/` |
| `prod` | `application-prod.yml` | PostgreSQL (Docker) |

**Entities = tables:** User, Expense, Budget, Category, Notification, MonthlyReport, LoanTransaction

**JPA `ddl-auto: update`** — Hibernate creates/updates tables from entities (no Flyway yet).

---

## 10. Study plan (recommended order)

### Week 1 — Foundation

| Day | Topic | Files to open |
|-----|-------|---------------|
| 1 | Run app, demo accounts, Swagger | `application.yml`, Swagger UI |
| 2 | Login flow | `Login.jsx`, `AuthContext`, `AuthService`, `SecurityConfig` |
| 3 | Expenses CRUD | `Expenses.jsx`, `ExpenseController`, `ExpenseService` |
| 4 | Entities + JPA | `Expense.java`, `ExpenseRepository` |
| 5 | Budgets | `Budgets.jsx`, `BudgetService` |

### Week 2 — Business logic

| Day | Topic | Files to open |
|-----|-------|---------------|
| 6 | Budget exceed + modal | `BudgetConfirmModal`, `analyzeExceed()`, `BudgetExceededException` |
| 7 | Loans | `Loans.jsx`, `LoanService`, `ExpenseService.handleBudgetAndLoan` |
| 8 | Notifications + email | `NotificationService`, `MailService` |
| 9 | Reports + CSV | `ReportService`, `Reports.jsx`, `downloadFile()` |
| 10 | Dashboard + cron | `DashboardService`, `MonthlyReportScheduler`, loan deduction |

### Week 3 — Deep dive

- Trace one request with breakpoints (or logs)
- Read `GlobalExceptionHandler`
- Read `@Transactional` cases
- Try PostgreSQL prod profile
- Write 2–3 sentences explaining each service without looking

---

## 11. Self-test questions

Answer without looking at code, then verify:

1. What happens if you add an expense over budget without clicking Confirm?
2. Why is loan amount **incremental**, not total over-budget?
3. What does `@Transactional` on `ExpenseService.create()` protect?
4. Where is JWT stored on the frontend?
5. What runs on the 1st of each month at 8 AM?
6. What happens to loan when you delete an expense that had auto-loan?
7. Difference between `dev` and `prod` profile?
8. Why do we use DTOs instead of returning Entity directly?
9. What HTTP status is budget exceed without confirm?
10. How does pagination know how many pages exist?

---

## 12. Ask the AI to go deeper

Copy-paste these prompts while coding:

- "Explain `BudgetService.analyzeExceed()` line by line with my numbers: budget 1000, spent 1200, add 300."
- "Draw the sequence diagram for confirm over-budget expense."
- "Why did we put `@Transactional` on NotificationService.notifyUser?"
- "Quiz me on ExpenseService — ask 5 questions."
- "Compare Controller vs Service with examples from our project."
- "What would break if we removed `loanBorrowedAmount` from Expense?"

**Best learning:** Pick **one method**, ask for line-by-line, then **run the app** and watch it happen.

---

## Quick reference — notification types

| Type | When |
|------|------|
| `BUDGET_EXCEEDED` | First time budget exhausted in a month |
| `LOAN_OVER_BUDGET` | Auto-loan used for over-budget expense |
| `LOAN_BUDGET_DEDUCTION` | Cron deducted loan from new month budget |
| `MONTHLY_REPORT` | Report generated |
| `SYSTEM` | Manual loan borrow, etc. |

---

*You built a real full-stack app. Learn it flow-by-flow, not file-by-file all at once. You've got this.*
