# BashaBondhu Backend

Java 21 / Spring Boot modular-monolith API. Current implementation is the initial platform foundation and customer account authentication slice.

## Run locally

1. Copy `.env.example` to `.env`, then replace `JWT_SECRET` with the output of `openssl rand -base64 32`. The app imports `.env` from its working directory.
2. Use either local XAMPP MariaDB (port 3306, defaults in `.env.example) or the Compose MySQL service (port 3307; set `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` to the Compose values).
3. Start Redis with `docker compose up -d redis` if it is not already running.
4. Run `mvn spring-boot:run` from this directory.

Flyway creates the schema; Hibernate validates it. Never use the sample local passwords in a deployed environment.

## Implemented endpoints

| Method | Path | Access | Purpose |
|---|---|---|---|
| POST | `/api/v1/auth/register` | Public | Create a customer account |
| POST | `/api/v1/auth/login` | Public | Issue a short-lived access JWT |
| GET | `/api/v1/auth/me` | Authenticated | Read the current account |
| GET | `/api/v1/admin/overview` | ADMIN | Read account and active catalogue totals |
| GET | `/api/v1/admin/users` | ADMIN | Search, filter and paginate accounts |
| PATCH | `/api/v1/admin/users/{id}/status` | ADMIN | Change eligible account status with a reason |
| GET | `/api/v1/admin/audit-logs` | ADMIN | Read paginated admin audit records |
| GET | `/api/v1/services` | Public | Browse active catalogue services |
| GET | `/api/v1/services/{id}` | Public | Read active service details |
| GET | `/actuator/health` | Public | Health probe |
| GET | `/swagger-ui/index.html` | Public | OpenAPI UI |

Registration intentionally only creates `CUSTOMER` accounts. Privileged roles must not be selectable in a public request; provider onboarding and staff role assignment will be separate controlled flows.

For a local admin dashboard, set `BOOTSTRAP_ADMIN_ENABLED=true`, `BOOTSTRAP_ADMIN_EMAIL`, and `BOOTSTRAP_ADMIN_PASSWORD` in the ignored `.env` file. The password must be at least 8 characters. On first startup, the app hashes the password with BCrypt and creates the administrator only if that email is unused. The bootstrap does not change an existing account's role or password. Keep this option disabled outside local development.

## Current implementation boundary

The API foundation includes validation, BCrypt password hashing, role claims, stateless bearer-token authentication, CORS configuration, common errors and Flyway-managed account, catalogue and admin-audit tables. The initial admin slice includes overview metrics available from current modules, account search/status actions and audit reads. Provider verification, configurable RBAC permission records, location/coverage, booking/quotation, payment/commission/payout/refunds, reports, promotions, notifications and support operations still need their respective modules and admin APIs.

Email OTP, refresh-token rotation/revocation and login throttling are not implemented. Email verification is recorded but not enforced, so this slice is not ready for public production launch. Admin endpoints require a `ROLE_ADMIN` account; create the initial administrator through a controlled deployment procedure, not through public registration.

Secrets belong in environment variables or a secret manager. Do not commit `.env` files or real credentials.
