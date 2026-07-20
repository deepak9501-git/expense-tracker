# Foundations — Before You Read the Full Project

**For you if:** You know a little Spring Boot (controller, service, entity, repository, `@Transactional`) but **React is new** and **JWT is new**.

Read this first, then [LEARNING_GUIDE.md](./LEARNING_GUIDE.md).

---

## Part 1 — Spring Boot refresh (what you already partly know)

Think of a **restaurant**:

| Spring piece | Job | In our project |
|--------------|-----|----------------|
| **Controller** | Takes the order (HTTP request), returns the plate (JSON response) | `ExpenseController` — `POST /api/expenses` |
| **Service** | Chef — all the rules | `ExpenseService` — budget check, loan logic |
| **Repository** | Pantry — get/save data | `ExpenseRepository` — `save()`, `findById()` |
| **Entity** | What one row in DB looks like in Java | `Expense.java` — amount, date, categoryId |
| **DTO** | What we send over the wire (not the whole entity) | `ExpenseRequest`, `ExpenseResponse` |

**Why not put everything in Controller?**  
So you can test rules, reuse them, and keep HTTP separate from business logic.

### `@Transactional` (you said you know a little — quick refresh)

One business action = several DB writes. **All succeed or all fail.**

Example: save expense + borrow loan + save notification.

```java
@Transactional
public ExpenseResponse create(...) {
    loanService.borrow(...);      // write 1
    expenseRepository.save(...);  // write 2
    // if write 2 fails → write 1 is rolled back
}
```

---

## Part 2 — JWT (JSON Web Token) — from zero

### Problem JWT solves

After login, how does the server know **who you are** on the next 100 requests?

**Old way:** Server stores session in memory ("session id cookie").  
**Our way (JWT):** Server gives user a **signed token**. User sends it back every time. Server verifies signature — no session stored.

### Analogy: concert wristband

1. You show ID at entrance → **login**
2. They give you a wristband → **JWT token**
3. Every time you buy a drink, you show wristband → **Authorization header**
4. Security checks wristband is real → **JwtAuthenticationFilter**
5. Wristband expires at midnight → **token expiry (24h)**

### What is inside a JWT?

Three parts (dots): `header.payload.signature`

Payload might contain:

```json
{ "email": "user@expense.com", "role": "USER", "exp": 1735689600 }
```

**Signature** = server secret key proves token wasn't forged.

### Flow in OUR app

```
1. POST /api/auth/login { email, password }
2. AuthService checks password (BCrypt)
3. JwtTokenProvider creates token string
4. Frontend saves token in localStorage
5. Every API call:
   Header: Authorization: Bearer eyJhbGciOiJIUzI1NiIs...
6. JwtAuthenticationFilter (runs BEFORE controller):
   - read token
   - validate
   - load user
   - "this request is from user@expense.com"
7. Controller runs as that user
```

### Files to open when learning JWT

| File | Role |
|------|------|
| `AuthService.java` | login → create token |
| `JwtTokenProvider.java` | build & validate token |
| `JwtAuthenticationFilter.java` | read token on every request |
| `SecurityConfig.java` | which URLs need token |
| `frontend/api/client.js` | attach token to requests |
| `frontend/context/AuthContext.jsx` | save token after login |

### What to remember (interview size)

- JWT = **stateless** auth (server doesn't store session)
- Sent as `Authorization: Bearer <token>`
- **Secret key** in `application.yml` signs tokens
- **Never** put password inside JWT
- Logout = delete token from browser (localStorage)

---

## Part 3 — React — from zero (only what you need for THIS project)

React = **JavaScript library to build UI with components**.

You don't need to master all of React. For this project you need **5 ideas**.

### Idea 1: Component = one piece of UI

A `.jsx` file is a **function that returns HTML-like syntax (JSX)**.

```jsx
export default function Login() {
  return (
    <div>
      <h2>Login</h2>
      <input type="email" />
    </div>
  );
}
```

Our pages: `Login.jsx`, `Expenses.jsx`, `Dashboard.jsx` — each is one screen.

### Idea 2: `useState` — data that can change

```jsx
const [amount, setAmount] = useState('');

<input value={amount} onChange={(e) => setAmount(e.target.value)} />
```

When user types, `amount` updates → React **re-draws** that part of screen.

**In Expenses.jsx:** `form`, `expenses`, `error`, `budgetInfo`, `submitting` — all `useState`.

### Idea 3: `useEffect` — do something when page loads

```jsx
useEffect(() => {
  api.get('/expenses').then(r => setExpenses(r.data));
}, []);
```

`[]` = run once when page opens → **load data from backend**.

### Idea 4: Event → call API

```jsx
const handleSubmit = async (e) => {
  e.preventDefault();
  await api.post('/expenses', { amount: Number(amount), ... });
  load(); // refresh list
};
```

User clicks **Add** → JavaScript calls Spring Boot → updates screen.

### Idea 5: Routing — different URLs = different pages

In `App.jsx`:

```jsx
<Route path="/expenses" element={<Expenses />} />
<Route path="/login" element={<Login />} />
```

React Router shows the right component for the URL.

### Frontend folder map (simple)

```
src/
  main.jsx          → starts React app
  App.jsx           → routes (which page for which URL)
  context/
    AuthContext.jsx → who is logged in, login/logout functions
  api/
    client.js       → axios: calls http://localhost:8080/api/...
  pages/
    Login.jsx       → one screen each
    Expenses.jsx
    ...
  components/
    Layout.jsx      → navbar shared by all pages
    BudgetConfirmModal.jsx  → popup
```

### How React talks to Spring Boot

```
Expenses.jsx
  api.post('/expenses', body)     ← client.js adds JWT header
       ↓
  Vite proxy /api → localhost:8080
       ↓
  ExpenseController.create()
       ↓
  ExpenseService.create()
       ↓
  JSON response back
       ↓
  React updates list on screen
```

**You don't write SQL in React.** You only call REST APIs.

---

## Part 4 — How the two worlds connect

```
┌─────────────────────────────────────┐
│  REACT (browser)                     │
│  - Shows forms and tables            │
│  - useState, useEffect               │
│  - Stores JWT in localStorage        │
└──────────────┬──────────────────────┘
               │  HTTP + JSON
               │  Authorization: Bearer ...
               ▼
┌─────────────────────────────────────┐
│  SPRING BOOT (server)                │
│  JWT Filter → Controller → Service   │
│  → Repository → Database             │
└─────────────────────────────────────┘
```

**Your strength:** bottom half (Spring layers).  
**Your gap:** top half (React) + the **token bridge** (JWT).

---

## Part 5 — Modified study plan FOR YOU

### Phase A — JWT only (1–2 days)

1. Read Part 2 above  
2. Login in the app with F12 → Network → see `/api/auth/login` response with `token`  
3. Open next request → see `Authorization` header  
4. Read `JwtAuthenticationFilter.java` (don't memorize — follow the flow)  
5. Ask AI: "Explain JWT in our project step by step"

### Phase B — Spring flows you know (2–3 days)

1. Trace **one simple API**: GET `/api/categories`  
   `CategoryController` → `CategoryService` → `CategoryRepository`  
2. Trace **expense create** without budget exceed  
3. Read `ExpenseService`, `BudgetService`, `LoanService` summaries in LEARNING_GUIDE Section 6  

### Phase C — React basics (2–3 days)

1. Read Part 3 above  
2. Open only **`Login.jsx`** — find `useState`, `onSubmit`, `login()`  
3. Open **`AuthContext.jsx`** — where token is saved  
4. Open **`client.js`** — where token is attached  
5. Open **`Expenses.jsx`** — form + `api.post` + list  
6. Ignore CSS and styling at first  

### Phase D — Full project (use LEARNING_GUIDE)

Follow the 3-week plan in LEARNING_GUIDE, but **skip frontend depth** until Phase C is done.

---

## Part 6 — Mini glossary

| Term | Meaning |
|------|---------|
| **API** | Backend URLs that return JSON |
| **REST** | GET = read, POST = create, PUT = update, DELETE = delete |
| **JSON** | `{ "amount": 100, "categoryId": 1 }` |
| **axios** | Library in `client.js` to call APIs |
| **localStorage** | Browser storage for JWT (persists after refresh) |
| **JSX** | HTML-like syntax inside JavaScript (`.jsx` files) |
| **Hook** | `useState`, `useEffect` — React functions for state and side effects |
| **props** | Data passed from parent to child component |
| **CORS** | Browser rule; WebConfig allows React port to call API port |

---

## Part 7 — What you can skip for now

- Advanced React (Redux, custom hooks everywhere, performance)
- All 77 Java files at once
- Email/SMS provider setup details
- Docker/PostgreSQL until dev profile works
- CSS in `index.css`

---

## Part 8 — Prompts to ask the AI (copy-paste)

**JWT:**
- "Explain JWT in our expense tracker like I'm new — login to next API call."
- "What does JwtAuthenticationFilter do in simple words?"

**React:**
- "Explain Login.jsx line by line — I don't know React."
- "What is useState in Expenses.jsx?"
- "How does BudgetConfirmModal get shown?"

**Spring (deeper):**
- "Explain ExpenseService.create() flow with controller and repository."

**Combined:**
- "User clicks Add expense — trace from Expenses.jsx to database."

---

*You already understand the backend shape. JWT is just "who is calling." React is just "screens that call APIs." Learn those two bridges and the rest of the project will click.*
