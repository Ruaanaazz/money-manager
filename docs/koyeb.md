# Deploy with Koyeb, Netlify, Neon and Brevo

Deploy the existing Java 21 Dockerfile on Koyeb. Koyeb builds the image from GitHub, so Docker does not have to run on your computer. Review account verification requirements and select the Free instance if available. It has 512 MB RAM and can sleep. Provider quotas and terms can change.

1. Follow the README to run the app locally and push the extracted folder to GitHub.
2. Create a Neon PostgreSQL database. Copy its direct host, database, username and password. Format the JDBC URL as `jdbc:postgresql://HOST:5432/DATABASE?sslmode=require`.
3. Verify your sender in Brevo, revoke any exposed keys, and generate a new API key for HTTPS mail.
4. Import the GitHub repository in Netlify. Use the included `netlify.toml` and copy the resulting HTTPS origin.
5. In Koyeb, create a Web Service from the same repository, branch `main`. Set the work directory to `backend`, builder to Dockerfile, and Dockerfile location to `Dockerfile` relative to that directory. Select the Free instance if available. Expose HTTP port 8080 and path `/`. Set its HTTP health check path to `/api/v1.0/actuator/health`. Copy the service's public HTTPS origin from the Overview.
6. Add the variables below in Koyeb. Keep secrets in Koyeb, and use origins without trailing slashes. Generate the JWT value with `openssl rand -base64 32`.

| Variable | Value |
| --- | --- |
| `PORT` | `8080` |
| `SPRING_PROFILES_ACTIVE` | `prod` |
| `DB_URL` | Neon JDBC URL |
| `DB_USERNAME` | Neon database username |
| `DB_PASSWORD` | Neon database password |
| `JWT_SECRET` | Random Base64 string from the command above |
| `FRONTEND_URL` | Netlify HTTPS origin |
| `BACKEND_URL` | Koyeb HTTPS origin |
| `MAIL_MODE` | `brevo-api` |
| `MAIL_FROM` | Verified Brevo sender |
| `BREVO_API_KEY` | New Brevo API key |

7. Deploy. Open the Koyeb origin plus `/api/v1.0/actuator/health` and check for `{"status":"UP"}`. Flyway creates the schema on first startup. In Neon SQL Editor, run `select version, success from flyway_schema_history;` to verify that migration 1 succeeded.
8. In Netlify, set `VITE_API_URL` to the Koyeb origin plus `/api/v1.0`. Trigger a fresh production deploy because Vite reads this setting at build time.
9. Open Netlify in a private browser window. Register, activate via the Brevo email, sign in, create categories, and try a transaction and the Excel export. Share the Netlify HTTPS URL after these checks.

[Koyeb Spring Boot deployment](https://www.koyeb.com/docs/deploy/spring-boot) · [Koyeb Free instance specifications](https://www.koyeb.com/docs/reference/instances#free-instances)
