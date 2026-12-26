# AWS deployment

## Target architecture

- **Frontend:** AWS Amplify Hosting from the `BashaBondhu_frontend` GitHub repository.
- **API:** Amazon ECS on AWS Fargate, behind an HTTPS Application Load Balancer.
- **Database:** Amazon RDS for MySQL 8.4, private to the VPC after initial data import.
- **Cache:** Amazon ElastiCache for Redis OSS or Valkey with TLS and authentication, private to the VPC.
- **Uploads:** private S3 buckets for provider verification and catalogue images. Serve catalogue images through CloudFront; keep verification documents private.
- **Secrets and access:** AWS Secrets Manager for application secrets, and a least-privilege ECS task role for S3. Do not put AWS access keys in ECS environment variables.
- **Logs:** CloudWatch Logs.

Use one AWS region for the API, RDS and cache. The examples below use Singapore (`ap-southeast-1`). This setup creates billable AWS resources; create a billing budget before provisioning them.

## Required before the first production deploy

1. Back up the current MySQL database and restore it into RDS. The application uses Hibernate `validate` in production and expects the existing MySQL schema.
2. Review imported accounts. Production bootstrap accounts are disabled; reset any demo passwords before public access.
3. Push both repositories to GitHub. This backend repo contains the API Dockerfile; the frontend repo contains the Amplify build spec.

## Provision AWS resources

1. In AWS Console, select `ap-southeast-1` and set a budget alert under **Billing and Cost Management → Budgets**.
2. Create a VPC with public subnets for the load balancer and private subnets for ECS, RDS and ElastiCache. Keep RDS and ElastiCache inaccessible from the public internet. Give private ECS tasks outbound access to ECR, CloudWatch Logs, Secrets Manager and S3 through a NAT gateway or the matching VPC endpoints.
3. Create an RDS for MySQL 8.4 instance and the `bashabondhu` database. Create a dedicated app user. For the initial import from Ubuntu, use a secure VPC tunnel/bastion or temporarily allow public connection on port 3306 from **My IP only**. Never use `0.0.0.0/0`. After import, disable public access and allow port 3306 only from the ECS task security group.
4. Create an ElastiCache Redis OSS/Valkey deployment in the same VPC. Enable in-transit encryption and authentication. Allow its cache port only from the ECS task security group.
5. Create two private S3 buckets: one for private verification files and one for catalogue images. Keep S3 Block Public Access enabled. For catalogue images, create a CloudFront distribution using Origin Access Control (OAC); set `CATALOG_S3_PUBLIC_BASE_URL` to that distribution URL. Add a bucket CORS rule allowing the Amplify site to PUT verification uploads using presigned URLs.
6. Create an ECS task role scoped to these two buckets. Give it only the object actions required by the app (`s3:PutObject` and `s3:GetObject`) on those bucket object ARNs. The AWS SDK uses this task role when the S3 access-key variables are empty.
7. Create Secrets Manager entries for database password, Redis auth, JWT secret, and any other sensitive values. Generate the JWT secret with `openssl rand -base64 32` on Ubuntu; save it directly to Secrets Manager.

## Build and run the backend on ECS Fargate

1. Create an Amazon ECR repository named `bashabondhu-api`.
2. Build the image from the backend repo root, tag it with the ECR URI, and push it to ECR. Example (replace the account ID):

   ```bash
   cd /path/to/BashaBondhu_Backend
   aws ecr get-login-password --region ap-southeast-1 | docker login --username AWS --password-stdin <ACCOUNT_ID>.dkr.ecr.ap-southeast-1.amazonaws.com
   docker build -t bashabondhu-api .
   docker tag bashabondhu-api:latest <ACCOUNT_ID>.dkr.ecr.ap-southeast-1.amazonaws.com/bashabondhu-api:latest
   docker push <ACCOUNT_ID>.dkr.ecr.ap-southeast-1.amazonaws.com/bashabondhu-api:latest
   ```

   Configure AWS CLI credentials on your machine before these commands. Do not save credentials in this repository.
3. In **ECS → Task definitions**, create a Fargate task definition using the pushed image. Set container port `8080`, a CloudWatch log group, and the ECS task role from the previous section.
4. Add these non-secret environment variables to the container:

   ```text
   SPRING_PROFILES_ACTIVE=prod
   PORT=8080
   AWS_REGION=ap-southeast-1
   DB_URL=jdbc:mysql://<RDS-endpoint>:3306/bashabondhu?sslMode=REQUIRED&serverTimezone=UTC&characterEncoding=UTF-8
   DB_USERNAME=<app database user>
   REDIS_URL=rediss://:<cache-auth-token>@<ElastiCache-TLS-endpoint>:<port>
   CORS_ALLOWED_ORIGINS=https://<Amplify-hostname>
   JWT_ACCESS_TTL=PT15M
   VERIFICATION_S3_REGION=ap-southeast-1
   VERIFICATION_S3_BUCKET=<private-verification-bucket>
   VERIFICATION_S3_PATH_STYLE=false
   CATALOG_S3_REGION=ap-southeast-1
   CATALOG_S3_BUCKET=<catalog-bucket>
   CATALOG_S3_PUBLIC_BASE_URL=https://<catalog-cloudfront-hostname>
   CATALOG_S3_PATH_STYLE=false
   ```

   Add `DB_PASSWORD` and `JWT_SECRET` as Secrets Manager references in the task definition. Set `REDIS_URL` as a Secrets Manager reference too, because it contains the Redis auth token. For the exact ElastiCache URI form, match its configured Redis/Valkey authentication mode.
5. Create an internet-facing Application Load Balancer with an HTTPS listener and an ACM certificate. Forward to an ECS target group on port 8080. Configure the target health check path as `/actuator/health`.
6. Create an ECS service on Fargate in private subnets, attach the target group, and use the ECS task security group. Allow inbound task traffic on 8080 only from the load balancer security group.
7. Wait for the target health check to pass, then open `https://<api-domain>/actuator/health`.

## Copy the existing MySQL database to RDS

Do this after RDS is created and before the API starts. Keep the dump outside both Git repositories.

1. Confirm the local database is running:

   ```bash
   cd /mnt/H/BashaBondhu/BashaBondhu_Backend
   docker compose ps mysql
   ```

2. Export the current `bashabondhu` database to your Ubuntu home directory:

   ```bash
   docker compose exec -T mysql sh -c 'exec mysqldump -u"$MYSQL_USER" -p"$MYSQL_PASSWORD" --single-transaction --no-tablespaces --set-gtid-purged=OFF --routines --triggers "$MYSQL_DATABASE"' > "$HOME/bashabondhu-mysql.sql"
   ```

3. Install the MySQL client if needed:

   ```bash
   sudo apt update
   sudo apt install mysql-client
   ```

4. Import into RDS. Replace the endpoint and username; MySQL prompts for the password:

   ```bash
   mysql --host=<RDS-endpoint> --port=3306 --user=<RDS-app-user> --password --ssl-mode=REQUIRED bashabondhu < "$HOME/bashabondhu-mysql.sql"
   ```

   If RDS was temporarily public for this import, disable public access and remove the temporary home-IP security-group rule now. Keep the ECS-to-RDS rule.

5. Check the restored tables/data in RDS before deploying. Keep `DB_URL`, `DB_USERNAME`, and `DB_PASSWORD` aligned with that RDS database in the ECS task configuration.

## Publish the frontend with Amplify Hosting

1. In AWS Console, open **AWS Amplify → Create new app → Host web app** and connect the GitHub account.
2. Select the `BashaBondhu_frontend` repository and `main` branch. Amplify reads `amplify.yml`; it runs `npm ci`, `npm run build`, and publishes `dist`.
3. In **App settings → Environment variables**, add `VITE_API_BASE_URL=https://<api-domain>/api/v1`. `VITE_` values are included in the public browser bundle. Never put passwords, tokens, or other secrets in Amplify frontend variables.
4. In **App settings → Rewrites and redirects**, add the AWS documented SPA rewrite to `/index.html` with status `200`, excluding built asset file extensions. This allows refreshes on React routes.
5. Deploy the `main` branch. Add the resulting Amplify hostname to `CORS_ALLOWED_ORIGINS` in ECS task configuration, then force a new ECS deployment.

## Verify

- `/actuator/health` reports healthy.
- Browser DevTools shows API calls to the HTTPS API domain, never `localhost`.
- Login and authorized role routes work, and refreshing nested frontend URLs returns the app.
- Presigned verification uploads reach the private S3 bucket; catalogue images load through CloudFront.
- Database and cache security groups accept traffic only from the app network.

## AWS references

- [ECS task IAM roles](https://docs.aws.amazon.com/AmazonECS/latest/developerguide/task-iam-roles.html)
- [Secrets Manager values in ECS tasks](https://docs.aws.amazon.com/AmazonECS/latest/developerguide/secrets-envvar-secrets-manager.html)
- [RDS MySQL connectivity](https://docs.aws.amazon.com/AmazonRDS/latest/UserGuide/CHAP_GettingStarted.CreatingConnecting.MySQL.html)
- [Import existing MySQL data into RDS](https://docs.aws.amazon.com/us_en/AmazonRDS/latest/UserGuide/mysql-importing-data-external-database.html)
- [ElastiCache in-transit encryption](https://docs.aws.amazon.com/AmazonElastiCache/latest/dg/in-transit-encryption.html)
- [CloudFront private S3 origin with OAC](https://docs.aws.amazon.com/AmazonCloudFront/latest/DeveloperGuide/private-content-restricting-access-to-s3.html)
- [Amplify SPA rewrites](https://docs.aws.amazon.com/amplify/hosting/userguide/redirect-rewrite-examples.html)
