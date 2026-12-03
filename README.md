# Money Manager

Money Manager is a single-currency personal ledger for tracking income, expenses and savings. It includes a public landing page, email activation, a private dashboard, transaction and category management, profile pictures, onboarding notices, and filtered Excel download and email.

## Run it locally

Install a **Java 21 JDK** (including `javac`), Maven 3.9+, and Node.js 22.12+.

In one terminal, from the project root:

```sh
cd backend
java -version
javac -version
mvn -version
mvn clean package
java -jar target/money-manager-1.0.0.jar
```

In a second terminal:

```sh
cd frontend
npm ci
npm run dev
```

Open [Money Manager locally](http://localhost:5173). Register with a disposable development address such as `you@example.test`, follow **Open activation link**, enter the registration password, and sign in. Create a category before adding your first transaction. Add both an income and an expense to see the chart, then filter the transaction list and export it.

The default backend profile uses H2 in memory and a signing key generated at startup. Restarting it clears accounts and transactions and invalidates existing sessions. It returns a development activation link to the browser. The production profile requires a real mail provider and delivers activation links through email. Local Excel download works without email credentials.

The frontend displays INR by default. Set `VITE_CURRENCY` before building to choose another ISO currency code for the whole deployment. Existing amounts are displayed in the chosen currency without conversion.

## Project walkthrough

- [Architecture and implementation order](docs/architecture.md)
- [Deploy without Render using Koyeb and Netlify](docs/koyeb.md)
- [Deploy on Render and Netlify, connect PostgreSQL and Brevo, and troubleshoot](docs/deployment.md)
- [REST API examples and endpoint reference](docs/api.md)

## Verify the build

```sh
(cd backend && mvn test && mvn clean package)
(cd frontend && npm ci && npm run build)
```

Spring Boot packages an executable JAR at `backend/target/money-manager-1.0.0.jar`. Maven may also leave a `.jar.original` file containing the unbundled artifact. The deployment uses the executable JAR. CI repeats the backend and frontend builds on pushes and pull requests.

## Publish the source to GitHub

Create an empty `money-manager` repository in your GitHub account. Choose private or public according to how you want to share the source. From the extracted project root, review the tracked files and push:

```sh
git init -b main
git add .
git status --short
git commit -m "Build Money Manager"
git remote add origin https://github.com/YOUR_USERNAME/money-manager.git
git push -u origin main
```

The example environment files contain placeholder values. Put real credentials in provider settings. The source repository and each deployment have separate URLs.
