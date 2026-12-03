# Architecture and implementation walkthrough

## System design

```mermaid
flowchart LR
    User["Browser"] --> Web["React and Vite on Netlify"]
    Web -->|"HTTPS plus bearer JWT"| API["Spring Boot on Render · /api/v1.0"]
    API --> Security["Spring Security · JWT issuer and expiry"]
    Security --> Controllers["Controllers · validation and HTTP"]
    Controllers --> Services["Services · business rules and transactions"]
    Services --> Data["Spring Data JPA · scoped queries"]
    Data --> Postgres[("PostgreSQL · Flyway migrations")]
    Services --> Mail["Brevo · HTTPS on Render or STARTTLS SMTP"]
    Mail -->|"Activation and Excel export"| User
```

- **React** renders public routes and the authenticated workspace. Vite proxies local API calls. A production build calls Render directly and attaches a short-lived bearer token from session storage.
- **Security** checks the signature, issuer and expiry before protected controllers run. The token subject is the account ID used for repository lookups.
- **Controllers and DTOs** bind typed input, validate fields and return a public response shape. Entities and password hashes stay behind the service boundary.
- **Services** enforce activation, ownership, positive amounts, matching transaction and category types, and export limits. Account activation requires the emailed token and the original registration password. Passwords use BCrypt and activation tokens are stored as hashes.
- **PostgreSQL and Flyway** own persisted data and schema history. Hibernate validates the installed schema at startup. H2 runs the same first migration for fast local development and tests.

## Data model

```mermaid
erDiagram
    ACCOUNTS ||--o{ CATEGORIES : owns
    ACCOUNTS ||--o{ ENTRIES : owns
    CATEGORIES ||--o{ ENTRIES : classifies
```

A category name is unique within an account and type after normalization. A composite foreign key prevents a transaction from referencing a category belonging to another account or of a different type. Amounts use SQL `numeric(15,2)` and Java `BigDecimal`. Dates are calendar dates. The database indexes owner and date for list and reporting queries.

The dashboard calculates the historical balance from all recorded transactions. The selected month controls monthly income and expenses, the comparison to the previous calendar month, the six-month cash-flow chart, and expense breakdown. The savings rate is undefined for months with zero income. The recent list spans all dates.

## Implementation sequence

| Step | What to build and verify | Where to read the working code |
| --- | --- | --- |
| 1 | Define the core ledger, its user actions, API prefix, and storage rules. Sketch landing, sign-in, dashboard, tables and drawers before coding them. | This guide and the [API reference](api.md) |
| 2 | Create the Maven project and an executable JAR. Add a health check and split default settings from the production profile. | `backend/pom.xml`, `MoneyManager.java`, `application*.yml` |
| 3 | Write the migration, entities and repositories. Start on an empty database and verify the tables and constraints. | `db/migration/V1__initial_schema.sql`, `entity/`, `repository/` |
| 4 | Build registration, activation, login, JWT verification, and profile updates. Confirm that an inactive account cannot sign in. | `service/Identity.java`, `security/Security.java`, `controller/AccountsController.java` |
| 5 | Add category and transaction CRUD, server-side filters and ownership checks. Test with two accounts and deliberately cross their IDs. | `service/Ledger.java`, `controller/LedgerController.java`, `ApiTest.java` |
| 6 | Add reporting, onboarding notices, exports and mail. Keep Excel rows tied to the same filters as the table. Handle delivery failure without leaking provider details. | `repository/Entries.java`, `service/Spreadsheet.java`, `service/MailDelivery.java` |
| 7 | Build the frontend shell and API client. Connect activation and login, then add the dashboard, data views, editors and profile upload. | `frontend/src/api.js`, `main.jsx`, `Auth.jsx`, `Overview.jsx`, `Ledger.jsx`, `Editors.jsx`, `Profile.jsx` |
| 8 | Run the integration test, build both artifacts, then deploy the database, backend and frontend. Exercise the live registration email and a real XLSX download with disposable data. | [Deployment guide](deployment.md), `render.yaml`, `netlify.toml`, `.github/workflows/ci.yml` |

## Visual system

Use a warm off-white canvas, white surfaces, fine borders and a restrained forest accent. Keep the semantic income and expense colors confined to badges and charts. Inter uses tabular numerals throughout. The sidebar collapses to a modal navigation drawer on mobile. Editors use native dialogs, with field labels and visible focus. Data screens combine skeletons, inline error recovery, task-specific empty states and brief action toasts.
