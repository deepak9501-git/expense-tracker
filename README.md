# Expense Tracker

Production-ready full-stack Expense Tracker built with React, Spring Boot, Spring Security, JWT, PostgreSQL, Docker, and REST APIs featuring secure authentication, budgeting, expense analytics, notifications, reports, and role-based access control.

## Features

- JWT authentication (register / login)
- Roles: **USER** and **ADMIN**
- Add / edit / delete expenses with categories
- Monthly budgets (overall or per category) with **alerts** when exceeded
- Dashboard with spending by category
- Expense history (paginated API)
- Monthly reports (manual generate + scheduled job on 1st of month)
- Email & SMS notifications (demo mode logs to console; configure SMTP/Twilio for real delivery)
- Admin panel: list users, enable/disable accounts
- Swagger UI: http://localhost:8080/swagger-ui.html
- H2 console: http://localhost:8080/h2-console (JDBC: `jdbc:h2:mem:expensetracker`, user `sa`, no password)

## Demo accounts

| Role  | Email              | Password  |
|-------|--------------------|-----------|
| User  | user@expense.com   | user123   |
| Admin | admin@expense.com  | admin123  |

## Prerequisites

- **Java 11+**
- **Maven 3.6+** (or open `backend` in IntelliJ IDEA and run from IDE)
- **Node.js 18+**

## Quick start

### 1. Backend (port 8080)

```bash
cd backend
mvn spring-boot:run
```

Or in IntelliJ: open `backend/pom.xml` → run `ExpenseTrackerApplication`.

### 2. Frontend (port 5173)

```bash
cd frontend
npm install
npm run dev
```

Open http://localhost:5173

## Enable real email (optional)

Set environment variables before starting backend:

```
MAIL_ENABLED=true
MAIL_USERNAME=your@gmail.com
MAIL_PASSWORD=your-app-password
MAIL_FROM=your@gmail.com
```

## Enable SMS via Twilio (optional)

```
SMS_ENABLED=true
TWILIO_ACCOUNT_SID=...
TWILIO_AUTH_TOKEN=...
TWILIO_FROM_NUMBER=+1...
```

## Project structure

```
expense-tracker/
├── backend/     Spring Boot API
├── frontend/    React + Vite UI
└── README.md
```

## API overview

- `POST /api/auth/register` | `POST /api/auth/login` | `GET /api/auth/me`
- `GET/POST/PUT/DELETE /api/expenses`
- `GET/POST /api/categories`
- `GET/POST/PUT /api/budgets`
- `GET /api/dashboard/summary?year=&month=`
- `GET /api/notifications` | `PATCH /api/notifications/{id}/read`
- `GET /api/reports` | `POST /api/reports/generate?year=&month=`
- `GET /api/admin/users` | `PATCH /api/admin/users/{id}/enabled` (ADMIN only)

## Interview talking points

- Layered architecture: Controller → Service → Repository
- JWT stateless security + `@PreAuthorize` for admin routes
- Ownership checks so users only access their own expenses
- Scheduled `@Scheduled` job for monthly reports
- Budget validation triggers notifications + email/SMS integration points

## Zip & share

Zip the `expense-tracker` folder (exclude `backend/target` and `frontend/node_modules` to keep size small).
