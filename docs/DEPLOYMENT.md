# DuePing Deployment Guide

## 1. Database — Managed MySQL 8

Provision a MySQL 8 database on Railway, Aiven, PlanetScale-compatible host, AWS RDS, or DigitalOcean Managed Databases.

Collect:
- Host & port
- Database name (`dueping`)
- Username & password
- JDBC URL: `jdbc:mysql://<HOST>:<PORT>/<DB>?useSSL=true&requireSSL=true&serverTimezone=Asia/Kolkata`

Flyway automatically creates tables (`V1__init_schema.sql`) and seeds subscription plans (`V2__seed_plans.sql`) when the backend starts.

## 2. Backend — Render (Docker)

1. Connect the Git repository to Render and use the included `render.yaml` Blueprint (or create a Web Service using `backend/Dockerfile`).
2. Set required environment variables:
   - `SPRING_PROFILES_ACTIVE=prod`
   - `DB_URL`
   - `DB_USERNAME`
   - `DB_PASSWORD`
   - `JWT_SECRET` (minimum 32-byte cryptographically random string; Render can auto-generate)
   - `CORS_ALLOWED_ORIGINS=https://your-vercel-app.vercel.app`
   - `FRONTEND_URL=https://your-vercel-app.vercel.app`
3. Verify health check at `https://<your-render-service>/actuator/health`.

## 3. Frontend — Vercel

1. Import the repository into Vercel and set **Root Directory** to `frontend`.
2. `frontend/vercel.json` is preconfigured for SPA routing (`rewrites` → `/index.html`).
3. Set environment variable:
   - `VITE_API_BASE_URL=https://<your-render-service>/api`
4. Deploy. Update backend `CORS_ALLOWED_ORIGINS` to include the final Vercel domain.

## 4. Production Checklist

- Confirm `SPRING_PROFILES_ACTIVE=prod` (`app.password-reset.expose-dev-token` is `false`).
- Use HTTPS everywhere.
- Store all secrets in hosting provider environment variables (never commit `.env`).
- Configure Razorpay webhook URL (`https://<backend>/api/subscriptions/webhook`) only when live billing is enabled.
