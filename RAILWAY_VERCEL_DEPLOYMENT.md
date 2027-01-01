# Railway, Vercel, Cloudinary and Apps Script setup

## 1. Prepare Railway

1. Create a Railway project and add a **MySQL** service. Redis can be the Upstash database below; do not add a second Redis service unless you intend to use that instead.
2. Add the backend GitHub repository as a service. Select the backend repository root; its root `Dockerfile` builds the Spring Boot API.
3. In the API service Variables, set `SPRING_PROFILES_ACTIVE=prod`.
4. Add the MySQL references and the Upstash TCP/TLS URL. In Upstash, use the TCP connection password (not the REST token), and put the password directly in Railway Variables. Never commit the real password:

   ```text
   DB_URL=jdbc:mysql://${{MySQL.MYSQLHOST}}:${{MySQL.MYSQLPORT}}/${{MySQL.MYSQLDATABASE}}?sslMode=REQUIRED&serverTimezone=UTC&characterEncoding=UTF-8
   DB_USERNAME=${{MySQL.MYSQLUSER}}
   DB_PASSWORD=${{MySQL.MYSQLPASSWORD}}
   REDIS_URL=rediss://default:<UPSTASH_REDIS_PASSWORD>@innocent-flamingo-264377.upstash.io:6379
   ```

   Keep MySQL private to the Railway project. Upstash is external, so its TLS URL is used for Redis.

5. Set `JWT_SECRET` to a unique random value, `JWT_ACCESS_TTL=PT15M`, and `CORS_ALLOWED_ORIGINS` to the exact Vercel origin. Add the Cloudinary and Apps Script variables from `.env.production.example`.
6. Deploy. Generate a Railway public domain for the API. Confirm `/actuator/health` returns `UP` after the database schema has been imported.

### Keep the API warm and monitor availability

The public health endpoint is `https://<railway-api-domain>/actuator/health`. Add it to UptimeRobot as an **HTTP(s)** monitor and set the expected response to HTTP `200`. Use this endpoint instead of `/actuator/health/db` or `/actuator/health/redis`; only the top-level health route is exposed.

For a Railway service with Serverless enabled, an HTTP monitor can help keep it active because successful requests cause the app to send response traffic. UptimeRobot's Free plan checks every five minutes, which is right at Railway's documented five-minute outbound-idle threshold, so it may not reliably prevent sleep. Use a one-minute monitoring interval if the account plan allows it, or disable Railway Serverless for consistently warm service. If Serverless is disabled, keep the UptimeRobot monitor for outage alerts; it does not speed up SQL queries or reduce normal request latency.

In UptimeRobot, create an HTTP(s) monitor with the health URL, choose an alert contact, and save it. Configure Railway's own deployment healthcheck path as `/actuator/health` separately; Railway deployment healthchecks validate a new deployment and do not keep a Serverless service awake.

### Move the current MySQL data

The production profile uses Hibernate `validate`; it will not create tables. Import the current database schema and data before the first API deployment. From Ubuntu, export the local Compose database with `mysqldump -h 127.0.0.1 -P 3307 -u bashabondhu -p bashabondhu > bashabondhu.sql`. Create a temporary Railway MySQL public TCP connection only for the import, restore the dump with a MySQL client, then turn public access back off. Keep the dump out of Git and remove it from shared folders after import. The local database is unchanged.

## 2. Deploy the frontend to Vercel

1. Import the frontend GitHub repository in Vercel. Leave Root Directory as `./` for the standalone frontend repo; select `BashaBondhu_frontend` only if deploying from a monorepo.
2. The included `vercel.json` selects Vite, runs `npm ci` and `npm run build`, publishes `dist`, and supports React deep-link refreshes.
3. Add `VITE_API_BASE_URL=https://<railway-api-domain>/api/v1` in Vercel project Environment Variables. Add it to Production and Preview environments as needed.
4. Deploy, copy the production Vercel URL, and update Railway `CORS_ALLOWED_ORIGINS` with that exact origin. Redeploy the API after changing the variable.

## 3. Configure Cloudinary

1. Create a Cloudinary account and copy the cloud name, API key and API secret from the Console.
2. Set `CLOUDINARY_CLOUD_NAME`, `CLOUDINARY_API_KEY`, and `CLOUDINARY_API_SECRET` only on the Railway API service. Never add the API secret to Vercel or `VITE_*` variables.
3. Catalog images are public. Provider verification documents, booking evidence, and support/dispute/refund attachments use signed uploads with the Cloudinary `authenticated` delivery type and are fetched through authorized API routes. Cloudinary upload signatures are valid for one hour; request a fresh URL for each upload retry.

## 4. Configure Apps Script OTP email

1. Go to `script.google.com`, create a standalone project, and paste `apps-script-otp.gs` into `Code.gs`.
2. In **Project Settings → Script properties**, add `OTP_SHARED_SECRET` with a new long random secret. Put the same value in Railway as `APPS_SCRIPT_OTP_SECRET`.
3. Click **Deploy → New deployment → Web app**. Set **Execute as** to your account and access to **Anyone** so Railway can call it. The script checks the shared secret on every request; this URL and secret must stay backend-only.
4. Copy the deployed `/exec` URL into Railway `APPS_SCRIPT_OTP_URL`.
5. Add a random shared secret to Railway as `APPS_SCRIPT_OTP_SECRET`; it must match the Script property exactly. Keep both values private.
6. Password recovery codes are generated and bcrypt-hashed in the backend, expire after ten minutes, allow a 60-second resend cooldown, and have a five-attempt limit. Apps Script only sends the email. Test the flow after deployment from the login page's **Forgot password?** action.

## 5. Configure Google admin sign-in

Create a Google OAuth 2.0 **Web application** client in Google Cloud Console. Add the deployed frontend origin to its authorized JavaScript origins, then set the client ID as `VITE_GOOGLE_CLIENT_ID` in Vercel and `GOOGLE_CLIENT_ID` in Railway. Use the same client ID for both. Only an existing active account with the `ADMIN` role can sign in; provision that account through the controlled bootstrap procedure.

## Keep local development separate

Keep `.env` and `.env.local` on the developer machine. `application-local.yml` and local Compose remain for MySQL and Redis on Ubuntu. Do not copy production credentials into local files that are tracked, and do not set production `ddl-auto` to `update` to compensate for a missing database import.

## Official setup references

- [Railway Dockerfiles](https://docs.railway.com/builds/dockerfiles)
- [Railway MySQL variables](https://docs.railway.com/databases/mysql)
- [Vercel Vite deployment](https://vercel.com/docs/frameworks/frontend/vite)
- [Cloudinary Java SDK](https://cloudinary.com/documentation/java_integration)
- [Cloudinary authenticated assets](https://cloudinary.com/documentation/upload_parameters)
- [Apps Script web apps](https://developers.google.com/apps-script/guides/web)
