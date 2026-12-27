# Performance and scalability status

## Implemented

- Redis API caching with per-domain TTLs for public categories, locations, homepage metadata, and featured providers, plus admin overview. Cache keys use a versioned namespace; malformed entries are evicted and cache faults fall back to source data. Paginated service catalog results are not cached because Spring `Page` values are not safe with the generic Redis serializer.
- Bounded async executor (`@EnableAsync`, 2–4 workers, bounded queue) for suitable future background work. Existing quotation expiry already runs as a scheduled job. Do not move ordinary database reads to `@Async` and expect lower query latency.
- Redis atomic-window rate limit for login (10 per email/IP per 15 minutes), registration (5 per IP per hour), and password-reset requests (5 per IP per hour; existing per-email cooldown still applies).
- Production Hikari pool is configurable and defaults to 8 max / 2 idle connections.
- Admin overview aggregates (users, registrations, services, categories, bookings) now run concurrently on a bounded six-thread pool; the overview cache lasts one minute and write paths evict it where data changes.
- Catalog service cards now batch booking counts, review summaries, pricing versions, and warranties instead of loading all booking/review rows and querying price/warranty once per service.
- Existing JPA entities define many composite indexes and paginated admin endpoints. New production indexes must be based on `EXPLAIN` and deployed through a reviewed migration; production `ddl-auto` stays `validate`.
- Vercel delivers static Vite assets on its CDN; routes are split/lazy-loaded. Service search already debounces text input and several pages memoize derived state.
- Category images use Cloudinary `f_auto,q_auto,w_1600,c_limit`; below-fold catalog/portfolio images use browser lazy loading.

## Remaining limits

- Full reporting and public-provider search still load broad datasets and need query-plan review/batched projections before high-volume use. This change does not claim all N+1 or full-table scans are removed.
- No TanStack Query, virtual scrolling, or general frontend query cache is installed. Existing pagination and backend Redis caching cover current needs without a broad UI rewrite.
- MySQL slow-query logging, replicas, and connection ceilings depend on the Railway database plan. Check Railway query insights and `EXPLAIN`; do not raise Hikari above the service connection budget.
- Vite SPA does not support Next.js SSG/ISR without migration. AWS services are excluded from the Railway/Vercel deployment.
- Apps Script sends one OTP email per request; batch jobs/triggers are not appropriate for this flow. It should stay quota-aware and must not retry in a way that sends duplicate codes.
- Run controlled k6/JMeter load tests against staging before increasing concurrency. No replica or load-test infrastructure is provisioned by this code.
