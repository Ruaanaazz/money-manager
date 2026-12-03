# Money Manager

Money Manager is a full-stack personal finance app for tracking income, expenses, and savings. Create a private workspace, organize transactions by category, review your cash flow, and export filtered records to Excel.

**[Live Demo](https://money-manager-hjue.netlify.app/)** · [Architecture](docs/architecture.md) · [API Reference](docs/api.md) · [Deployment Guide](docs/deployment.md)

![Money Manager dashboard showing monthly totals, cash flow, and spending by category](docs/images/dashboard.png)

## Try the live app

1. Create an account with an email address you can check.
2. Open the activation email and enter the password you registered with.
3. Create an income or expense category, then add a transaction.
4. Open **Overview** to see your balance and cash flow, or go to **Transactions** to filter and export your records.

The first request after a period of inactivity may take longer while the free Render service starts up.

## Features

| Feature | What you can do |
| --- | --- |
| **Account and profile** | Register, activate your account by email, sign in, update your display name, and upload a profile picture |
| **Dashboard** | See your total balance, monthly income and expenses, net savings rate, six-month cash flow, and spending by category |
| **Transactions** | Add, view, edit, and delete income and expenses with an amount, date, category, description, and optional note |
| **Categories** | Organize income and expenses into your own categories |
| **Search, filters, and sorting** | Search descriptions and notes, filter by type, category, or date range, and sort or page through results |
| **Excel reports** | Download an `.xlsx` file or email it to yourself using the current transaction filters |
| **Responsive workspace** | Use the dashboard and editing forms on desktop or mobile, with feedback for loading, empty, and error states |

The live app uses INR. Each deployment uses one currency, and transactions are entered manually.

## Tech stack

| Layer | Technology |
| --- | --- |
| Frontend | React, Vite, Tailwind CSS, Recharts, and Lucide |
| Backend | Java 21, Spring Boot, Spring Security, Spring Data JPA, and Maven |
| Database | PostgreSQL on Neon, Flyway migrations, and H2 for local development |
| Email and reports | Brevo Transactional Email API and Apache POI |
| Deployment | Netlify for the frontend, Render for the Dockerized backend, and GitHub Actions for build checks |

## How it works

```mermaid
flowchart LR
    U["Browser"] --> F["React frontend on Netlify"]
    F -->|"HTTPS and JWT"| B["Spring Boot API on Render"]
    B -->|"JPA and SQL"| D[("PostgreSQL on Neon")]
    B -->|"HTTPS"| M["Brevo email"]
```

The backend separates HTTP handling, business rules, and database queries into controllers, services, and repositories. For example, creating a transaction starts with a form in React. The API checks the signed-in account, verifies that the category belongs to that account and matches the transaction type, then saves the record. PostgreSQL constraints also enforce the category relationship.

Passwords are hashed with BCrypt. Spring Security verifies signed JWTs on protected API requests. The backend uses the authenticated account ID when looking up private records. Flyway applies versioned database migrations on startup.


## Run locally

Install **Java 21 JDK**, **Maven 3.9+**, and **Node.js 22.12+**.

### 1. Start the backend

From the project root, open a terminal and run:

```bash
cd backend
mvn clean package
java -jar target/money-manager-1.0.0.jar
```

Check [the local backend health endpoint](http://localhost:8080/api/v1.0/actuator/health) for `{"status":"UP"}`.

### 2. Start the frontend

Open a second terminal at the project root and run:

```bash
cd frontend
npm ci
npm run dev
```

On Windows PowerShell, use `npm.cmd` if `npm` is blocked by the script execution policy.

Open [http://localhost:5173](http://localhost:5173/). Register with a development address such as `you@example.test`. Click **Open activation link**, enter your registration password, and sign in.

Local mode uses an in-memory H2 database and shows the activation link in the browser. Restarting the local backend clears local accounts and transactions. The hosted app stores its data separately in PostgreSQL.

## Project structure

```text
money-manager/
├── backend/
│   ├── src/main/java/com/moneymanager/
│   │   ├── controller/   # HTTP routes
│   │   ├── service/      # Business rules, email, and Excel reports
│   │   ├── repository/   # Database queries
│   │   ├── entity/       # Database-mapped models
│   │   ├── dto/          # API request and response models
│   │   ├── security/     # JWT and access configuration
│   │   └── exception/    # API error responses
│   ├── src/main/resources/ # Config and Flyway SQL migrations
│   ├── src/test/         # Backend integration tests
│   └── Dockerfile
├── frontend/src/         # React pages, forms, API client, and styles
├── docs/                # Architecture, API, and deployment guides
├── .github/workflows/   # Automated build checks
├── netlify.toml
└── render.yaml
```

## Verify the build

From the project root, run the backend tests and package the executable JAR:

```bash
cd backend
mvn clean verify
```

From the project root in a separate terminal, build the frontend:

```bash
cd frontend
npm ci
npm run build
```

The backend integration test covers account activation, sign-in, transaction filtering, dashboard totals, Excel export, and isolation between users. GitHub Actions checks the backend and frontend on pushes and pull requests.

## Further reading

- [Architecture and implementation walkthrough](docs/architecture.md)
- [REST API endpoints and examples](docs/api.md)
- [Deploy on Render and Netlify with Neon and Brevo](docs/deployment.md)
