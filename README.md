# DuePing — SaaS Invoice, Payment & Reminder Platform

> **"Create invoices, track payments and never miss a pending payment."**

DuePing is a full-stack, multi-tenant SaaS application built for small businesses, freelancers, repair shops, electricians, plumbers, computer service centres, printing shops, and local service providers.

- **Primary Currency**: INR (`₹`)
- **Date Format**: `DD/MM/YYYY`
- **Timezone**: `Asia/Kolkata`

---

## Tech Stack

| Layer | Technologies |
| --- | --- |
| **Frontend** | React 18, TypeScript, Vite, Tailwind CSS, React Router, TanStack Query, Axios, React Hook Form, Zod, Recharts, Lucide React, Sonner |
| **Backend** | Java 21, Spring Boot 3.4, Spring Web, Spring Data JPA, Spring Security (JWT + BCrypt), Bean Validation, Flyway, OpenPDF, Lombok |
| **Database** | MySQL 8 (H2 MySQL-mode for automated tests) |
| **Testing** | JUnit 5, Spring Boot MockMvc, Vitest, React Testing Library |
| **Deployment** | Docker Compose (local), Render (backend), Vercel (frontend), Managed MySQL 8 |

---

## Project Structure

```text
dueping/
├── backend/                  # Java 21 + Spring Boot 3.4 REST API
│   ├── src/main/java/com/dueping/
│   │   ├── config/           # Security, CORS, Razorpay props, DataSeeder
│   │   ├── controller/       # REST controllers
│   │   ├── dto/              # Request / response DTOs (no raw JPA entities exposed)
│   │   ├── entity/           # JPA entities + enums
│   │   ├── exception/        # Centralized @RestControllerAdvice handler
│   │   ├── repository/       # Spring Data JPA repositories
│   │   ├── security/         # JWT service, filters, rate limiting, SecurityUtils
│   │   ├── service/          # Business logic, BigDecimal invoice math, OpenPDF
│   │   └── util/             # Date, phone, token hash, CSV helpers
│   ├── src/main/resources/
│   │   ├── application*.yml
│   │   └── db/migration/     # Flyway MySQL 8 migrations (V1 schema, V2 plans)
│   ├── src/test/             # JUnit 5 unit & MockMvc integration tests
│   ├── Dockerfile
│   └── pom.xml
├── frontend/                 # React + TypeScript + Vite SaaS UI
│   ├── src/
│   │   ├── components/       # Reusable UI kit + feature modals
│   │   ├── context/          # AuthContext (JWT + refresh), ThemeContext (light/dark)
│   │   ├── layouts/          # AppLayout (sidebar/drawer), AuthLayout
│   │   ├── pages/            # Public & protected pages
│   │   ├── services/         # Axios client + typed API modules
│   │   ├── test/             # Vitest + React Testing Library tests
│   │   ├── types/            # API TypeScript definitions
│   │   └── utils/            # INR, DD/MM/YYYY, error & blob helpers
│   ├── vercel.json
│   └── package.json
├── docs/DEPLOYMENT.md
├── docker-compose.yml
├── render.yaml
└── .env.example
```

---

## Prerequisites

- **Java 21** (JDK)
- **Maven 3.9+**
- **Node.js 20+** and **npm 10+**
- **MySQL 8.0** (or **Docker Desktop** to run MySQL via `docker-compose.yml`)

---

## Local Development Setup

### 1. Start MySQL 8

Using Docker Compose:

```bash
cp .env.example .env
docker compose up -d mysql
```

Or use a local MySQL 8 instance and create a database named `dueping`.

### 2. Configure & Run Backend

```bash
cd backend
cp .env.example .env
```

Set environment variables (or pass them directly in your shell / IDE run config):

```powershell
# PowerShell example
$env:SPRING_PROFILES_ACTIVE="dev"
$env:DB_URL="jdbc:mysql://localhost:3306/dueping?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=Asia/Kolkata&createDatabaseIfNotExist=true"
$env:DB_USERNAME="dueping"
$env:DB_PASSWORD="your_mysql_password"
$env:JWT_SECRET="replace-with-a-random-secret-at-least-32-bytes-long"

mvn spring-boot:run
```

Flyway runs `V1__init_schema.sql` and `V2__seed_plans.sql` automatically on startup.  
API runs at `http://localhost:8080`. Health check: `http://localhost:8080/actuator/health`.

### 3. Configure & Run Frontend

```bash
cd frontend
cp .env.example .env
npm install
npm run dev
```

Frontend runs at `http://localhost:5173`. Vite proxies `/api` requests to `http://localhost:8080` during development.

---

## Running Tests & Builds

### Backend

```bash
cd backend
mvn test            # Runs JUnit 5 unit & MockMvc integration tests (H2 MySQL mode)
mvn package         # Produces backend/target/dueping-backend-1.0.0.jar
```

### Frontend

```bash
cd frontend
npm test            # Runs Vitest + React Testing Library tests
npm run build       # Type-checks (tsc) and builds production bundle to dist/
```

---

## Key Features & Security Highlights

- **Multi-Tenant Isolation**: Every database record is scoped to the authenticated user's `businessId` resolved from the server-side security context (never from frontend-supplied IDs).
- **JWT Authentication + Refresh Token Rotation**: Short-lived access tokens + SHA-256 hashed refresh tokens stored in MySQL, BCrypt password hashing, forgot/reset password flow, and in-memory IP rate limiting on sensitive auth endpoints.
- **Server-Side Financial Calculations**: All invoice subtotals, discounts, taxes, grand totals, and outstanding balances are recalculated in `BigDecimal` (`RoundingMode.HALF_UP`) on the backend.
- **Safe Payment Tracking**: Pessimistic row locking on invoices prevents race-condition overpayments; voided payments keep a full audit trail with `voidReason` and `voidedAt`.
- **OpenPDF Invoice Generation**: Server-generated navy/blue PDF invoices with optional business logo, GSTIN, line items, payment instructions, and balance summary.
- **WhatsApp Click-to-Chat Reminders**: Generates editable prefilled `wa.me` links using normalized phone numbers and logs attempts honestly as `INITIATED` (never claims automated delivery).
- **Subscription Enforcement**: FREE plan enforces `10 invoices/month` on the backend; CSV exports are gated on the BUSINESS plan (`403 SUBSCRIPTION_LIMIT_REACHED`). Paid plans cannot be activated from frontend-only state — a `RazorpayGateway` adapter with HMAC-SHA256 webhook verification is ready for live credentials.

---

## External Credentials Required for Optional Integrations

- **Razorpay (Paid Subscriptions)**: Set `RAZORPAY_ENABLED=true`, `RAZORPAY_KEY_ID`, `RAZORPAY_KEY_SECRET`, and `RAZORPAY_WEBHOOK_SECRET` on the backend, and complete the official Razorpay Orders API call inside `RazorpayGateway`.
- **Transactional Email (Password Reset)**: `application-dev.yml` exposes the reset token in the response (`app.password-reset.expose-dev-token: true`) for local testing. In production (`application-prod.yml`), connect an SMTP/email provider (e.g. Resend, SES, SendGrid) to email reset links securely.

---

## Deployment

See [docs/DEPLOYMENT.md](docs/DEPLOYMENT.md) for Vercel (frontend), Render (backend Docker), and Managed MySQL 8 instructions.
