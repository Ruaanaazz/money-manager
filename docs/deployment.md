# Deploy Money Manager

## Hosting choice

For a personal project, use a free Render web service for Spring Boot, Neon Free for PostgreSQL, Netlify Free for React, and Brevo Free for transactional email. These are quota-limited provider plans with terms that can change. A Render free web service can sleep after inactivity and wake slowly. Free Neon compute can scale to zero. Netlify meters usage. Check the current terms before enabling paid usage.

Render’s free PostgreSQL database expires after 30 days. Render’s free web services also block outbound SMTP ports 25, 465 and 587. Use Brevo’s HTTPS API from the free Render service. The same application supports Brevo SMTP on hosts that permit port 587. If you choose paid Render PostgreSQL, the PostgreSQL driver, migrations and application code stay the same.

[Render free limits](https://render.com/docs/free) · [Neon plans](https://neon.com/docs/introduction/plans) · [Netlify pricing](https://www.netlify.com/pricing/) · [Brevo pricing](https://www.brevo.com/pricing/)

## 1. Push and verify your repository

Follow the GitHub instructions in the [README](../README.md). Check that GitHub Actions can compile and test the backend with Java 21 and build the frontend. If you are migrating another project, save a database backup and design a data migration separately before pointing the new application at any existing database.

## 2. Create PostgreSQL and configure Brevo

1. In Neon, create a Free project. Open **Connect** and copy the direct PostgreSQL connection details. Use the same database and user for startup migrations and initial verification. Choose a nearby region for the backend where possible.
2. Convert the provider’s connection information to a JDBC URL of the form `jdbc:postgresql://HOST:5432/DATABASE?sslmode=require`. Put the username and password into their own variables. Copy host and database exactly from the provider. Select the provider’s documented TLS settings if your connection requires additional parameters.
3. In Brevo, verify your sender and complete any sender-domain requirements. In the free Render setup, create a new **API key** under SMTP & API rather than an SMTP key. For a host that supports SMTP, use the SMTP login and generate a new SMTP key. Revoke any credential that has appeared in chat or Git.

## 3. Create the Netlify and Render services

1. In Netlify, select **Add new project → Import an existing project** and select your GitHub repository. The repository’s `netlify.toml` sets the base directory to `frontend`, build command to `npm run build`, and publish directory to `dist` relative to the base. The SPA rewrite ensures refreshing `/activate` and private client routes loads React. Copy the assigned `https://…netlify.app` origin.
2. In Render, create a **Web Service** from the repository. Select **Docker** and **Free**. Keep the root at the repository root, set **Dockerfile Path** to `./backend/Dockerfile`, **Docker Build Context** to `./backend`, and **Health Check Path** to `/api/v1.0/actuator/health`. Alternatively connect the repository as a Blueprint to use `render.yaml`. Render assigns the API origin when the service is created. If you need it before the first build, create the service, copy its origin, then save any missing environment variables and redeploy.
3. In the Render environment settings, add the variables below. Render sets `PORT`. Spring Boot uses that port and binds to the container.
4. In Netlify, set `VITE_API_URL` to the Render origin plus `/api/v1.0`, and trigger a fresh build. Set `VITE_CURRENCY` only if you want to change the default INR. Vite embeds these public values at build time. Keep backend secrets in Render.

## Render environment values

| Variable | Example or value |
| --- | --- |
| `SPRING_PROFILES_ACTIVE` | `prod` |
| `DB_URL` | `jdbc:postgresql://HOST:5432/DATABASE?sslmode=require` |
| `DB_USERNAME` | PostgreSQL username from the provider |
| `DB_PASSWORD` | PostgreSQL password from the provider |
| `JWT_SECRET` | Generate with `openssl rand -base64 32` and copy the result |
| `FRONTEND_URL` | `https://your-app.netlify.app` |
| `BACKEND_URL` | `https://your-api.onrender.com` |
| `MAIL_FROM` | The sender address verified in your Brevo account |
| `MAIL_MODE` | `brevo-api` on Render Free |
| `BREVO_API_KEY` | The new Brevo API key for HTTPS delivery |

Enter both URLs as origins with no trailing slash. The frontend origin controls CORS and activation links, and the backend origin is the JWT issuer. Changing the issuer or signing secret invalidates existing sessions.

### SMTP-capable hosts

Set `MAIL_MODE=smtp` and add the following values. Use port 587 with STARTTLS. The production settings require TLS and verify the mail server identity.

| Variable | Value |
| --- | --- |
| `SMTP_HOST` | `smtp-relay.brevo.com` |
| `SMTP_PORT` | `587` |
| `SMTP_USERNAME` | The SMTP login listed in Brevo |
| `SMTP_PASSWORD` | A newly generated Brevo SMTP key |
| `MAIL_FROM` | Your verified Brevo sender address |

## 4. Verify the database and the live app

From Neon’s SQL Editor or from `psql`, run:

```sql
select table_name
from information_schema.tables
where table_schema = 'public'
order by table_name;

select version, description, success
from flyway_schema_history
order by installed_rank;
```

Expect `accounts`, `categories`, `entries` and `flyway_schema_history`. Migration `1` should show success. For future schema changes, add numbered migrations and keep previously deployed migrations unchanged.

With `psql`, a terminal command looks like the example below. Enter the password when prompted.

```sh
psql "host=HOST port=5432 dbname=DATABASE user=USER sslmode=require"
```

DBeaver is optional. If you use it, create a **PostgreSQL** connection and fill in the same host, port, database and user. Enable SSL as required by your provider. For a Render database accessed from your computer, use its external connection details.

1. Check `https://your-api.onrender.com/api/v1.0/actuator/health` for `{"status":"UP"}`.
2. Visit the Netlify URL and register with an email you can check. Verify that the activation email opens the correct deployment, then activate with the original password and sign in.
3. Create one income and one expense category, add a transaction in each, and verify the dashboard. Filter the transaction page, download the spreadsheet, and confirm it includes the expected rows.
4. Select **Email Excel**, check your inbox, and test the profile upload. Test with a second account to confirm the first account’s data is private.

## When something fails

| Symptom | What to check |
| --- | --- |
| Maven says release version 21 is unsupported | Check `mvn -version`, `javac -version`, and `JAVA_HOME`. Maven must run with Java 21 and compile with a JDK. The Docker build pins Java 21. |
| JAR reports a missing main manifest or dependencies | Run `mvn clean package` in `backend/` and launch `target/money-manager-1.0.0.jar`. Check for Spring Boot’s `repackage` step. |
| Render says there is no open port | Confirm the container command starts the JAR, inspect the first startup error, and check the built-in `PORT` and health path. |
| Initialization fails on database login | Check JDBC syntax, name, user, password, provider SSL requirements and whether your free database has expired or hit a quota. |
| The production frontend receives CORS or 404 errors | Check the exact Netlify origin in `FRONTEND_URL` and confirm the rebuilt frontend embeds the full API base path. |
| Registration reports delivery unavailable | Check the provider’s allowed sender, authentication and quota. Use `brevo-api` on Render Free and inspect the Brevo delivery log. Retry registration with the same email and password if needed. |
| Refreshing a Netlify route gives 404 | Verify that `netlify.toml` is at the repository root and that Netlify applies the SPA redirect. |
| First request takes time | Check Render for a cold start. Wait for health to report UP and retry. |

This starter has single-instance deployment configuration and basic onboarding notices. For a larger public launch, add a provider-side rate limit for authentication and report-email actions, monitor delivery and database backups, and revisit plan limits and data retention to match your use case.
