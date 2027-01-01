# BashaBondhu Backend

Java 21 / Spring Boot modular-monolith API for the BashaBondhu marketplace and Admin workspace.

## Run locally

1. Copy `.env.example` to `.env`, then replace `JWT_SECRET` with the output of `openssl rand -base64 32`. The app imports `.env` from its working directory.
2. Start the project database and Redis with `docker compose up -d mysql redis`. The `.env.example` values match this Compose setup (MySQL host port 3307). If using XAMPP MariaDB instead, change `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` for that local server.
3. Run IntelliJ with this backend directory as its working directory so Spring loads `.env`.
4. Or run `mvn spring-boot:run` from this directory. When building through Docker on the shared NTFS workspace, use `./build-backend.sh clean package -DskipTests`. The script uses a persistent Docker Maven cache and makes generated `target/` files writable by IntelliJ, even when Docker maps its build user to `nobody`.

Hibernate updates local tables from mapped JPA entities. This behavior belongs to the `local` profile; production uses `validate` after the production schema has been applied.

## Runtime profiles

`local` is the default profile. It alone imports the ignored root `.env`, uses the local MySQL/Redis defaults, allows Hibernate `update`, and supports optional local bootstrap accounts. Keep real development passwords and JWT material in `.env`; do not put them in tracked files.

For production, deploy this service on Railway with `SPRING_PROFILES_ACTIVE=prod`, Railway MySQL and Redis, and service variables described in `.env.production.example`. `application-prod.yml` disables bootstrap accounts and sets Hibernate to `validate`. Import the existing MySQL data before first production start. Keep Cloudinary and Apps Script credentials in Railway Variables, never in Git.

Build the API artifact with `./build-backend.sh clean package -DskipTests`, then run the resulting JAR with `SPRING_PROFILES_ACTIVE=prod`. Keep production secrets outside the repository and inject them at runtime.

## Deploy on Railway

Connect the backend repository to Railway from the `BashaBondhu_Backend` repository root; Railway detects the root `Dockerfile`. Add Railway MySQL and Redis services, reference their variables in the API variables, and add `JWT_SECRET`, `CORS_ALLOWED_ORIGINS`, Cloudinary credentials, and Apps Script OTP settings. See [`RAILWAY_VERCEL_DEPLOYMENT.md`](RAILWAY_VERCEL_DEPLOYMENT.md) for setup and migration steps.

## Implemented endpoints

| Method | Path | Access | Purpose |
|---|---|---|---|
| POST | `/api/v1/auth/register` | Public | Create a customer account |
| POST | `/api/v1/auth/login` | Public | Issue a short-lived access JWT |
| POST | `/api/v1/auth/admin/google` | Public | Verify a Google ID token and issue a session only for an existing active admin |
| POST | `/api/v1/auth/password-reset/request` | Public | Send a recovery OTP through the Apps Script mail relay |
| POST | `/api/v1/auth/password-reset/confirm` | Public | Verify OTP and update the password |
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
| PUT | `/api/v1/admin/locations/{id}` | ADMIN | Update location name, code or regional operator assignment |
| PATCH | `/api/v1/admin/locations/{id}/status` | ADMIN | Activate/deactivate a location with an audit reason |
| POST | `/api/v1/admin/locations/import` | ADMIN | Import validated location rows in parent-first order |
| GET | `/api/v1/admin/services` | ADMIN | Search, filter and paginate service catalogue entries |
| POST | `/api/v1/admin/services` | ADMIN | Create an inactive service catalogue entry |
| PUT | `/api/v1/admin/services/{id}` | ADMIN | Update service catalogue details; use pricing versions to change prices |
| PATCH | `/api/v1/admin/services/{id}/status` | ADMIN | Activate/deactivate a service with an audit reason |
| GET | `/api/v1/admin/service-categories` | ADMIN | List categories and subcategories, including inactive records |
| GET | `/api/v1/admin/service-categories/{parentId}/subcategories` | ADMIN | List a main category's subcategories |
| POST | `/api/v1/admin/service-categories` | ADMIN | Create an inactive main category or subcategory |
| PUT | `/api/v1/admin/service-categories/{id}` | ADMIN | Update category name, description, icon, image URL and display order |
| PATCH | `/api/v1/admin/service-categories/{id}/status` | ADMIN | Activate/deactivate a category with an audit reason |
| GET | `/api/v1/admin/pricing` | ADMIN | Search and paginate service pricing summaries |
| GET | `/api/v1/admin/pricing/{serviceId}/history` | ADMIN | Read effective-dated pricing versions |
| POST | `/api/v1/admin/pricing/{serviceId}/versions` | ADMIN | Schedule a validated price version with regional rules and an audit reason |
| GET | `/api/v1/admin/service-areas` | ADMIN | Review effective location coverage and provider availability |
| PUT | `/api/v1/admin/service-areas/{locationId}` | ADMIN | Activate/deactivate coverage and assign service staff |
| GET | `/api/v1/admin/bookings` | ADMIN | Search and filter bookings by reference, people, service, location and status |
| GET | `/api/v1/admin/bookings/summary` | ADMIN | Read booking lifecycle and delayed-booking totals |
| GET | `/api/v1/admin/bookings/{id}` | ADMIN | Read booking details and cancellation/dispute information |
| GET | `/api/v1/admin/bookings/{id}/status-history` | ADMIN | Read booking lifecycle history |
| GET | `/api/v1/admin/bookings/{id}/evidence` | ADMIN | Review before/after evidence metadata; access is audited |
| GET | `/api/v1/admin/bookings/evidence/{evidenceId}/preview` | ADMIN | Preview private booking evidence; access is audited |
| PATCH | `/api/v1/admin/bookings/{id}/status` | ADMIN | Apply a reasoned, audited administrative status override |
| GET/POST | `/api/v1/admin/bookings/{id}/notes` | ADMIN | Read or add audited booking investigation notes |
| GET | `/api/v1/admin/quotations` | ADMIN | Search quotation references and filter expiry, complaints, status and price flags |
| GET | `/api/v1/admin/quotations/summary` | ADMIN | Read response, acceptance, expiry, complaint and price-review totals |
| GET/PUT | `/api/v1/admin/quotations/policy` | ADMIN | Read or update quote validity and price review rules; updates require an audited reason |
| GET | `/api/v1/admin/quotations/{id}` | ADMIN | Review booking, parties, itemized price, work scope, duration and terms |
| GET | `/api/v1/admin/quotations/{id}/history` | ADMIN | Read administrative quotation status history |
| PATCH | `/api/v1/admin/quotations/{id}/status` | ADMIN | Reject or withdraw a submitted quote with an audited reason; acceptance stays customer-controlled |
| POST | `/api/v1/provider/quotations` | PROVIDER | Create a validated quote draft against an eligible pending booking |
| GET | `/api/v1/provider/quotations` | PROVIDER | Read the signed-in provider's own quotations |
| POST | `/api/v1/provider/quotations/{id}/submit` | PROVIDER | Submit a draft with policy-defined validity |
| GET | `/api/v1/customer/bookings/{bookingId}/quotations` | CUSTOMER | Compare quotes for the signed-in customer's booking |
| PATCH | `/api/v1/customer/quotations/{id}/decision` | CUSTOMER | Accept or reject a submitted quote; acceptance assigns the provider and saves the agreed booking price |
| GET | `/api/v1/admin/payments` | ADMIN | Search transaction or gateway references and filter failed/unreconciled payments |
| GET | `/api/v1/admin/payments/summary` | ADMIN | Read payment states, callback duplicates and reconciliation queue totals |
| GET | `/api/v1/admin/payments/{id}` | ADMIN | Read payment transaction details without changing the ledger record |
| GET | `/api/v1/admin/payments/{id}/callbacks` | ADMIN | Review recorded gateway callback deliveries and duplicate markers |
| GET | `/api/v1/admin/payments/{id}/history` | ADMIN | Read append-only payment status history |
| GET/POST | `/api/v1/admin/payments/{id}/reconciliations` | ADMIN | Read or append an audited reconciliation review; payment row remains unchanged |
| POST | `/api/v1/provider/bookings/{bookingId}/cash-payment` | PROVIDER | Record cash due after service completion |
| POST | `/api/v1/customer/payments/{paymentId}/confirm-cash` | CUSTOMER | Confirm cash received, close the booking and record the commission snapshot |
| GET | `/api/v1/admin/commissions/rules` | ADMIN | Review versioned platform, service and provider commission rules |
| POST | `/api/v1/admin/commissions/rules` | ADMIN | Append a validated rule version with target, rate, effective date and reason |
| GET | `/api/v1/admin/commissions/report` | ADMIN | Report gross processed value, platform earnings and provider earnings by period and currency |
| GET | `/api/v1/admin/commissions/ledger` | ADMIN | Review immutable commission snapshots for a report period |
| GET | `/api/v1/admin/payouts` | ADMIN | Search and filter provider payout requests |
| GET | `/api/v1/admin/payouts/summary` | ADMIN | Read payout lifecycle totals |
| GET | `/api/v1/admin/payouts/{id}` | ADMIN | View request and masked payout information |
| GET | `/api/v1/admin/payouts/providers/{providerId}/balance` | ADMIN | Read commission earnings, paid, reserved and available balance by currency |
| GET | `/api/v1/admin/payouts/{id}/history` | ADMIN | Read the payout status history |
| PATCH | `/api/v1/admin/payouts/{id}/payout-information` | ADMIN | Verify payout details or request an update, with an audit reason |
| PATCH | `/api/v1/admin/payouts/{id}/decision` | ADMIN | Approve/reject, start processing or confirm completion with a reason |
| GET | `/api/v1/admin/refunds` | ADMIN | Search and filter refund requests by requester and status |
| GET | `/api/v1/admin/refunds/summary` | ADMIN | Review refund lifecycle totals |
| GET | `/api/v1/admin/refunds/{id}/evidence` | ADMIN | Read evidence metadata; access is audited |
| GET | `/api/v1/admin/refunds/evidence/{evidenceId}/preview` | ADMIN | Preview private evidence; document access is audited |
| GET/POST | `/api/v1/admin/refunds/{id}/notes` | ADMIN | Read/add evidence, dispute or general review notes |
| GET | `/api/v1/admin/refunds/{id}/history` | ADMIN | Review refund decision and execution history |
| PATCH | `/api/v1/admin/refunds/{id}/decision` | ADMIN | Record review, approval, rejection and gateway/finance execution result |
| GET | `/api/v1/admin/reviews/summary` | ADMIN | Read review visibility, open report, pending response and activity-signal totals |
| GET | `/api/v1/admin/reviews` | ADMIN | Search and filter reviews by visibility, rating, open reports and recent review activity |
| GET | `/api/v1/admin/reviews/{id}` | ADMIN | Read immutable customer rating/text, provider response, reports, notes and moderation history |
| PATCH | `/api/v1/admin/reviews/{id}/decision` | ADMIN | Hide or restore a review with a reason and published policy reference |
| PATCH | `/api/v1/admin/reviews/responses/{responseId}/decision` | ADMIN | Approve or hide a provider response with a reason and policy reference |
| PATCH | `/api/v1/admin/reviews/reports/{reportId}/decision` | ADMIN | Investigate, resolve or reject a reported review with a recorded reason |
| POST | `/api/v1/admin/reviews/{id}/notes` | ADMIN | Add an internal general, evidence or policy investigation note |
| GET | `/api/v1/admin/disputes/summary` | ADMIN | Read open, review, awaiting-evidence and refund-authorization totals |
| GET | `/api/v1/admin/disputes` | ADMIN | Search and filter complaint/dispute cases by kind and status |
| GET | `/api/v1/admin/disputes/{id}` | ADMIN | Review case evidence, booking timeline, payment history and final decision |
| PATCH | `/api/v1/admin/disputes/{id}/handler` | ADMIN | Assign an active service manager or support agent with a reason |
| PATCH | `/api/v1/admin/disputes/{id}/status` | ADMIN | Advance investigation status with a recorded reason |
| PATCH | `/api/v1/admin/disputes/{id}/decision` | ADMIN | Record a final resolution and optionally authorize a bounded refund |
| GET | `/api/v1/admin/disputes/evidence/{evidenceId}/preview` | ADMIN | Preview private customer/provider evidence; access is audited |
| POST | `/api/v1/disputes` | CUSTOMER/PROVIDER | Open a case for a booking in which the caller is a participant |
| POST | `/api/v1/disputes/{id}/evidence/upload-url` | CUSTOMER/PROVIDER | Request a signed Cloudinary upload URL for private case evidence |
| GET | `/api/v1/admin/promotions/summary` | ADMIN | Read current campaign, scheduled, expired and usage totals |
| GET | `/api/v1/admin/promotions` | ADMIN | Search and filter coupon campaigns by lifecycle state |
| GET | `/api/v1/admin/promotions/options/services` | ADMIN | Read active service options for campaign eligibility |
| GET | `/api/v1/admin/promotions/options/locations` | ADMIN | Read active location options for campaign eligibility |
| POST | `/api/v1/admin/promotions` | ADMIN | Create a coupon with validated discount, limits, dates and eligibility |
| PUT | `/api/v1/admin/promotions/{id}` | ADMIN | Update campaign settings while keeping coupon code stable |
| PATCH | `/api/v1/admin/promotions/{id}/status` | ADMIN | Activate/deactivate a coupon with an audit reason |
| GET | `/api/v1/admin/warranty/summary` | ADMIN | Read active policy and claim outcome totals |
| GET/POST | `/api/v1/admin/warranty/policies` | ADMIN | Review or create service-specific warranty terms and durations |
| PUT | `/api/v1/admin/warranty/policies/{id}` | ADMIN | Update policy duration, effective date, terms and publication state |
| GET | `/api/v1/admin/warranty/claims` | ADMIN | Search and filter customer warranty claims |
| GET | `/api/v1/admin/warranty/claims/{id}` | ADMIN | Read warranty claim details and applied policy snapshot |
| PATCH | `/api/v1/admin/warranty/claims/{id}/review` | ADMIN | Record the start of a claim review with a reason |
| PATCH | `/api/v1/admin/warranty/claims/{id}/decision` | ADMIN | Approve or reject a claim with a decision reason |
| POST | `/api/v1/warranty/claims` | CUSTOMER | Submit a claim for an owned completed booking within an active warranty |
| GET | `/api/v1/admin/notifications/summary` | ADMIN | Read announcement, rule and delivery totals |
| GET | `/api/v1/admin/notifications/capabilities` | ADMIN | Read connected-channel capability and integration state |
| GET/PUT | `/api/v1/admin/notifications/rules` | ADMIN | Review or configure event/channel notification rules |
| GET | `/api/v1/admin/notifications/templates` | ADMIN | Review message templates by event and channel |
| POST | `/api/v1/admin/notifications/templates` | ADMIN | Create a validated channel-specific template |
| PUT | `/api/v1/admin/notifications/templates/{id}` | ADMIN | Update a template while preserving its event/channel identity |
| GET | `/api/v1/admin/notifications/announcements` | ADMIN | Search and filter platform announcements |
| POST | `/api/v1/admin/notifications/announcements` | ADMIN | Create an announcement draft with channels and schedule |
| PUT | `/api/v1/admin/notifications/announcements/{id}` | ADMIN | Update an unarchived announcement |
| PATCH | `/api/v1/admin/notifications/announcements/{id}/publish` | ADMIN | Publish now or schedule an announcement |
| PATCH | `/api/v1/admin/notifications/announcements/{id}/archive` | ADMIN | Archive an announcement with an audit reason |
| GET | `/api/v1/admin/notifications/deliveries` | ADMIN | Inspect recorded notification delivery states |
| POST | `/api/v1/admin/service-categories/images` | ADMIN | Validate and upload a PNG/JPEG/WebP category image (max 5 MB) |
| GET | `/api/v1/categories` | Public | Browse active categories and subcategories |
| GET | `/api/v1/admin/audit-logs` | ADMIN | Read paginated admin audit records |
| GET / PUT | `/api/v1/admin/system-settings` | ADMIN | Read or update platform identity, locale, policies, legal text and maintenance flag |
| GET | `/api/v1/services` | Public | Browse active catalogue services |
| GET | `/api/v1/services/{id}` | Public | Read active service details |
| GET | `/actuator/health` | Public | Health probe |
| GET | `/swagger-ui/index.html` | Public | OpenAPI UI |

Registration intentionally only creates `CUSTOMER` accounts. Privileged roles must not be selectable in a public request; provider onboarding and staff role assignment will be separate controlled flows.

Category images are uploaded to Cloudinary as public images. Verification documents, booking evidence, disputes, refunds and support attachments use authenticated Cloudinary uploads; their bytes are fetched only through authorized API endpoints. Set `CLOUDINARY_CLOUD_NAME`, `CLOUDINARY_API_KEY`, and `CLOUDINARY_API_SECRET` on the backend. Category create/update and image upload actions are recorded in admin audit history. Main categories cannot be deactivated while they have subcategories, and a subcategory can only be created under an active main category.

For a local admin dashboard, set `BOOTSTRAP_ADMIN_ENABLED=true`, `BOOTSTRAP_ADMIN_EMAIL`, and `BOOTSTRAP_ADMIN_PASSWORD` in the ignored `.env` file. The password must be at least 8 characters. On first startup, the app hashes the password with BCrypt and creates the administrator only if that email is unused. The bootstrap does not change an existing account's role or password. Keep this option disabled outside local development.

For a local provider dashboard, set `BOOTSTRAP_PROVIDER_ENABLED=true`, `BOOTSTRAP_PROVIDER_EMAIL`, and `BOOTSTRAP_PROVIDER_PASSWORD` in the ignored `.env` file. Use a password of 12–72 characters. On first startup, the app hashes the password with BCrypt and creates an active, email-verified `PROVIDER` account only if that email is unused. An existing account is never promoted or has its password changed by the bootstrap. Keep this option disabled outside local development.

For the local Service Manager dashboard, set `BOOTSTRAP_SERVICE_MANAGER_ENABLED=true`, `BOOTSTRAP_SERVICE_MANAGER_EMAIL`, and `BOOTSTRAP_SERVICE_MANAGER_PASSWORD` in the ignored `.env` file. Use a password of 12–72 characters. On first startup, the app hashes it with BCrypt and creates an active, email-verified manager with the current active category and division assignments. It does not reset or change an existing account. Keep this option disabled outside local development.

## Current implementation boundary

The API foundation includes validation, BCrypt password hashing, role claims, stateless bearer-token authentication, CORS configuration, common errors and JPA-managed account, catalogue, manager, provider-verification, location, pricing, booking, quotation, payment, commission, payout, refund and admin-audit tables. Service catalogue records persist ordered included tasks, excluded tasks, customer requirements and warranty eligibility. Pricing changes are stored as effective-dated versions; regional adjustments, additional charges and administrator reasons are retained in version history. Manager category, division, permission assignments and account status changes are stored and audited. Manager accounts are created inactive and need to be activated separately. Manager profiles retain their category, region and legacy permission assignments; those legacy permission grants are mapped into the same backend authorities used by role-based access control. Location names and codes come from database records; service coverage is stored separately and may inherit from parent locations. The location import endpoint accepts rows ordered parent-first; the Admin UI parses CSV into this request. The booking API currently provides Admin review, override history and investigation notes. It does not yet create bookings from the customer workflow. The quotation module stores provider drafts with booking ID, labor, materials, additional charges, total, work scope, duration, terms, submission time and validity. Providers can quote only active quotation-priced services for pending bookings in their available location; customers can compare their booking quotes and accept one. Acceptance updates the booking agreed value, assigns the provider, records booking history, and rejects competing submitted quotes. Accepted quote terms cannot be edited through ordinary quote operations; a future change process must be separately approved. Admin can review full quote details and status history, inspect price deviations and complaints, configure validity rules, and reject or withdraw submitted quotes with an audit reason. Legacy SENT/DECLINED records remain readable as SUBMITTED/REJECTED. The payment module provides read-only transaction review, failed/unreconciled filters, callback receipt inspection and append-only reconciliation notes. Gateway adapters, payment creation and verified callback ingestion still need to be connected before live payment activity can populate these tables. Commission rules are append-only versions by platform, service or provider scope, with effective dates and required reasons. Calculation precedence is provider, service, then platform; commission is gross service value multiplied by the effective rate and rounded to two decimals, with provider earnings as the remainder. The immutable commission ledger is written by `CommissionCalculationService` for succeeded payments when the service workflow calls it. As the payment/booking completion workflow is not connected yet, live commission records are not produced by this admin module alone. Payout admin supports masked destination review, provider balance calculations, verified-information gating, reasoned status transitions and payout history. It does not yet receive requests from a provider-facing payout submission workflow. Refund admin provides request review, status history, dispute/evidence notes and audited private evidence preview through the authenticated Cloudinary storage. Status progression requires a reason; processing/completion/failure also require a gateway or controlled-finance execution reference. Refund request intake and evidence upload are not connected to customer/provider workflows yet, so these tables remain empty until those flows are added. Refund execution is recorded after the external gateway or finance process; this module does not directly issue gateway transfers. Promotions, notifications and support operations still need their respective modules and admin APIs.

Password recovery OTP uses Redis for hashed codes, expiry, resend cooldowns, and a five-attempt limit. Google Apps Script only delivers the code; the API verifies the OTP and changes the password. Configure `APPS_SCRIPT_OTP_URL` and `APPS_SCRIPT_OTP_SECRET` to enable recovery. Admin Google sign-in requires the same `GOOGLE_CLIENT_ID` on the backend and `VITE_GOOGLE_CLIENT_ID` on the frontend. Google sign-in accepts only verified Google emails that already belong to an active `ADMIN` account; it never creates or upgrades an account. Create the initial administrator through a controlled deployment procedure, not through public registration.

Complaint/dispute intake is limited to an authenticated customer or provider participating in the referenced booking. Evidence upload URLs use signed Cloudinary authenticated uploads. Admin metadata reads and file previews are audit logged. Final decisions and handler/status changes require reasons. A refund authorization is a bounded, audited approval record tied to a successful payment; it does not initiate a gateway refund or create a refund payout. Finance must review/execute it through the refund workflow. The cases workspace is `/admin/complaints-disputes`.

Review admin stores customer ratings and review text as immutable fields: moderation can change visibility but cannot edit the submitted rating or text. Hide/restore and provider response decisions require a reason and published policy reference; reports have an explicit investigation/resolve/reject lifecycle, with internal notes and moderation history. The recent-activity signal identifies customers with at least four reviews in a rolling 24-hour window and is only a prompt for human investigation. Customer review/report submission and provider response submission are not connected yet, so review data will remain empty until those user flows are implemented.

Warranty policies are service-specific and only active policies effective today appear in the public service catalogue. Warranty eligibility can no longer be published by setting a service boolean; the Admin policy record is the source of the warranty duration and terms. Claims require an owned completed booking with a recorded completion event and must be filed before the policy duration expires. Each claim stores a snapshot of the policy terms and duration so later policy edits do not rewrite an existing claim. Coupon administration validates discount bounds, date windows, usage caps and active service/location scopes. Redemption counting and applying a coupon to a booking are not connected yet; `usageCount` remains unchanged until booking checkout uses the promotion workflow.

Notification administration stores announcement drafts/schedules, event/channel rules, validated templates and delivery records. Email, SMS and in-app sender/feed adapters are not connected, so the capability endpoint reports each channel as not connected and no delivery is reported as successful without an actual sender record. SMS rules cannot be enabled until an SMS provider is integrated. Announcement publication currently records the requested state; recipient fan-out and delivery attempts require the notification dispatcher and channel integrations.

Secrets belong in environment variables or a secret manager. Do not commit `.env` files or real credentials.

Admin audit records are append-only through the application: the repository exposes save/read operations only, and entity updates/removals are rejected. New records store the authenticated actor role and request User-Agent when available, alongside actor, action, entity, before/after values, timestamp and the request remote address already supplied by admin controllers. Older rows are kept; role or User-Agent values that were not recorded at the time remain unavailable rather than inferred. The audit endpoint supports actor, role, action, entity and UTC date filters.

System settings persist non-secret platform identity, locale, cancellation/verification policy, maintenance flag and legal text. Updates require a reason and create an audit record. Commission rules and notification preferences remain in their dedicated admin modules. Payment gateway secrets are not accepted or returned by this endpoint; configure them through deployment environment variables or a secret manager. The maintenance flag is stored for operations, but public-request blocking is not yet wired to the flag.

## Roles and permissions

Role management is available under `/api/v1/admin/access` and is restricted to `ROLE_ADMIN`. `GET /permissions` returns the permission catalogue; `GET/POST /roles`, `PUT/DELETE /roles/{id}` manage custom roles; `GET/PUT /users/{userId}/roles` reads and changes user assignments; and `GET /roles/{id}/history` returns audited changes. Create, update, delete and assignment actions require a reason and append an admin audit record. Assigned-role permissions are loaded by the bearer filter on each authenticated request, so permission changes apply without rebuilding the JWT. `ADMIN` keeps full access. Administrative controller methods enforce the matching permission on the backend; menu filtering is only a navigation aid. Existing manager-profile permissions are also translated to the corresponding access authorities for compatibility.

Default catalogue/demo seeding is disabled unless `CATALOG_SEED_ENABLED=true` is explicitly set. Admin-managed categories and services are read from MySQL and images uploaded from `/admin/categories` are stored in Cloudinary. Existing catalogue rows are preserved when the seeder is disabled.

To hide the exact starter categories/services created by older seeder versions, run `ops/remove-default-homepage-catalog.sql` once against the target MySQL database. It marks those known seeded rows inactive and clears their old local image paths; it does not delete records or booking history. The current workspace MySQL was not running when this change was prepared, so the cleanup script still needs to be applied to the local database.

## Support management

The admin workspace exposes `/api/v1/admin/support` for paginated ticket search and filtering, ticket detail/history, assignment to active `SUPPORT_AGENT` accounts, status changes, manual escalation, category and priority configuration, response-target monitoring, and agent performance. Every admin mutation writes both an immutable ticket history entry and an admin audit record. Priority response targets are configured in minutes. Average resolution time is measured from ticket creation to resolution; no synthetic ticket or performance data is generated. The support request intake/customer-facing ticket creation flow is not connected yet, so the queue remains empty until an authorized ticket source writes support tickets.

## Reports and analytics

`GET /api/v1/admin/reports?fromDate=YYYY-MM-DD&toDate=YYYY-MM-DD&locationId=...&serviceId=...` returns account registrations, booking status and completion time, completed financial totals, payment failures, category and location demand, unserved service locations and provider performance. Date ranges are UTC calendar dates and limited to 366 days. Location filters include descendant locations. Monetary totals are BDT and refunds/payouts count completed records only. Metrics without matching source records return zero or an empty list; no sample data is added. The admin page exports the displayed report data as CSV; PDF export is not included.
