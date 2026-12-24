# BashaBondhu Backend

Java 21 / Spring Boot modular-monolith API. Current implementation is the initial platform foundation and customer account authentication slice.

## Run locally

1. Copy `.env.example` to `.env`, then replace `JWT_SECRET` with the output of `openssl rand -base64 32`. The app imports `.env` from its working directory.
2. Use either local XAMPP MariaDB (port 3306, defaults in `.env.example) or the Compose MySQL service (port 3307; set `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` to the Compose values).
3. Start Redis with `docker compose up -d redis` if it is not already running.
4. Run `mvn spring-boot:run` from this directory.

Hibernate creates or updates tables from mapped JPA entities (`JPA_DDL_AUTO`, default `update`). This is for local development; set `JPA_DDL_AUTO=validate` in deployed environments after applying a reviewed database schema change process. Never use the sample local passwords in a deployed environment.

## Implemented endpoints

| Method | Path | Access | Purpose |
|---|---|---|---|
| POST | `/api/v1/auth/register` | Public | Create a customer account |
| POST | `/api/v1/auth/login` | Public | Issue a short-lived access JWT |
| GET | `/api/v1/auth/me` | Authenticated | Read the current account |
| GET | `/api/v1/admin/overview` | ADMIN | Read account and active catalogue totals |
| GET | `/api/v1/admin/users` | ADMIN | Search, filter and paginate accounts |
| PATCH | `/api/v1/admin/users/{id}/status` | ADMIN | Change eligible account status with a reason |
| PATCH | `/api/v1/admin/provider-verification/{providerId}/decision` | ADMIN | Approve, reject or suspend provider verification with a reason |
| GET | `/api/v1/admin/managers` | ADMIN | Search, filter and paginate manager accounts with assignments |
| GET | `/api/v1/admin/managers/options` | ADMIN | Read active categories, Bangladesh divisions and manager permission options |
| POST | `/api/v1/admin/managers` | ADMIN | Create an inactive manager account and assign access |
| PUT | `/api/v1/admin/managers/{id}` | ADMIN | Replace a manager's categories, regions and permissions |
| GET | `/api/v1/admin/locations` | ADMIN | Read the stored nationwide location hierarchy |
| GET | `/api/v1/admin/locations/children` | ADMIN | Read root locations or children of a selected parent |
| POST | `/api/v1/admin/locations` | ADMIN | Add a location at a validated hierarchy level |
| PUT | `/api/v1/admin/locations/{id}` | ADMIN | Update name, code, service availability or operator assignment |
| PATCH | `/api/v1/admin/locations/{id}/status` | ADMIN | Activate/deactivate a location with an audit reason |
| POST | `/api/v1/admin/locations/import` | ADMIN | Import validated location rows in parent-first order |
| GET | `/api/v1/admin/services` | ADMIN | Search, filter and paginate service catalogue entries |
| POST | `/api/v1/admin/services` | ADMIN | Create an inactive service catalogue entry |
| PUT | `/api/v1/admin/services/{id}` | ADMIN | Update service catalogue details and pricing |
| PATCH | `/api/v1/admin/services/{id}/status` | ADMIN | Activate/deactivate a service with an audit reason |
| GET | `/api/v1/admin/service-categories` | ADMIN | List categories and subcategories, including inactive records |
| GET | `/api/v1/admin/service-categories/{parentId}/subcategories` | ADMIN | List a main category's subcategories |
| POST | `/api/v1/admin/service-categories` | ADMIN | Create an inactive main category or subcategory |
| PUT | `/api/v1/admin/service-categories/{id}` | ADMIN | Update category name, description, icon, image URL and display order |
| PATCH | `/api/v1/admin/service-categories/{id}/status` | ADMIN | Activate/deactivate a category with an audit reason |
| POST | `/api/v1/admin/service-categories/images` | ADMIN | Validate and upload a PNG/JPEG/WebP category image (max 5 MB) |
| GET | `/api/v1/categories` | Public | Browse active categories and subcategories |
| GET | `/api/v1/admin/audit-logs` | ADMIN | Read paginated admin audit records |
| GET | `/api/v1/services` | Public | Browse active catalogue services |
| GET | `/api/v1/services/{id}` | Public | Read active service details |
| GET | `/actuator/health` | Public | Health probe |
| GET | `/swagger-ui/index.html` | Public | OpenAPI UI |

Registration intentionally only creates `CUSTOMER` accounts. Privileged roles must not be selectable in a public request; provider onboarding and staff role assignment will be separate controlled flows.

Category images use a separate S3-compatible bucket from provider verification documents. Set `CATALOG_S3_BUCKET`, `CATALOG_S3_ACCESS_KEY`, `CATALOG_S3_SECRET_KEY`, and `CATALOG_S3_PUBLIC_BASE_URL` in `.env`; set the endpoint, region and path-style option for the chosen S3-compatible provider. The public base URL must serve the bucket's uploaded objects through a public-read policy or CDN. Upload credentials stay server-side. Category create/update and image upload actions are recorded in admin audit history. Main categories cannot be deactivated while they have subcategories, and a subcategory can only be created under an active main category.

For a local admin dashboard, set `BOOTSTRAP_ADMIN_ENABLED=true`, `BOOTSTRAP_ADMIN_EMAIL`, and `BOOTSTRAP_ADMIN_PASSWORD` in the ignored `.env` file. The password must be at least 8 characters. On first startup, the app hashes the password with BCrypt and creates the administrator only if that email is unused. The bootstrap does not change an existing account's role or password. Keep this option disabled outside local development.

## Current implementation boundary

The API foundation includes validation, BCrypt password hashing, role claims, stateless bearer-token authentication, CORS configuration, common errors and JPA-managed account, catalogue, manager, provider-verification, location and admin-audit tables. Service catalogue records persist ordered included tasks, excluded tasks, customer requirements and warranty eligibility. Manager category, division, permission assignments and account status changes are stored and audited. Manager accounts are created inactive and need to be activated separately. Manager permission records are available to the admin workflow; enforcement of those fine-grained permissions in future manager-facing APIs still needs to be added alongside those modules. Location records use database-provided names and codes, parent references, service availability and regional operator assignments. The import endpoint accepts a JSON batch with rows ordered parent-first; the admin UI parses CSV into this request. Booking/quotation, payment/commission/payout/refunds, reports, promotions, notifications and support operations still need their respective modules and admin APIs.

Email OTP, refresh-token rotation/revocation and login throttling are not implemented. Email verification is recorded but not enforced, so this slice is not ready for public production launch. Admin endpoints require a `ROLE_ADMIN` account; create the initial administrator through a controlled deployment procedure, not through public registration.

Secrets belong in environment variables or a secret manager. Do not commit `.env` files or real credentials.
