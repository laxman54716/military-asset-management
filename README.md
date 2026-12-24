# Military Asset Management System (`AssetCommand`)

An administrative inventory, logistics, and accountability platform for managing equipment balances, purchases, inter-base transfers, personnel assignments, expenditures, and audit logs across fictional military bases.

## Technology Stack
- **Frontend:** React 19 (JavaScript ES6+), Vite, React Router DOM, Axios, Tailwind CSS v4, Lucide React, Recharts, Vitest, React Testing Library
- **Backend:** Java 17, Spring Boot 3.2.5 (Web, Data JPA, Security, Validation, Actuator), JJWT 0.12.5, SpringDoc OpenAPI, Lombok, JUnit 5, MockMvc
- **Database:** MySQL 8.0 with Flyway schema & seed migrations (`V1`–`V4`)

## Inventory Accounting Formula
For any reporting period `[startDate, endDate]`, base, and equipment type:
- **Opening Balance:** Baseline opening balance plus all purchases and completed transfers in, minus completed transfers out and expenditures prior to `startDate`.
- **Net Movement:** `Purchases + Completed Transfer In - Completed Transfer Out`
- **Closing Balance:** `Opening Balance + Net Movement - Expenditures`
- **Assigned Assets:** Tracked separately (`status = ASSIGNED`) and not subtracted from physical closing balance.

## Demo Login Credentials (Local Seed)
All seeded accounts share the demo password: `Demo@1234`

| Role | Email | Scope |
| :--- | :--- | :--- |
| `ADMIN` | `admin@assetmanager.demo` | Full global access across all bases, approvals, audit logs & users (1 admin max) |
| `BASE_COMMANDER` | `commander.northern@assetmanager.demo` | Northern Logistics Base (`NLB-01`) — inventory, assignments, expenditures, base audit logs |
| `LOGISTICS_OFFICER` | `officer-verma.northern@assetmanager.demo` | Northern Logistics Base (`NLB-01`) — inventory, purchases, transfers |
| `BASE_COMMANDER` | `commander.southern@assetmanager.demo` | Southern Logistics Base (`SLB-02`) |

## Local Setup & Run Instructions
1. **Start MySQL 8:**
   ```bash
   docker-compose up -d
   ```
2. **Set Required Environment Variables & Start Spring Boot Backend (port 8081):**
   `JWT_SECRET` is required (minimum 32 characters / 256 bits; there is no insecure default fallback):
   ```powershell
   # PowerShell
   $env:JWT_SECRET = "ReplaceWithYourOwnSecure32PlusCharacterJwtSecretKey!"
   cd backend
   mvn spring-boot:run
   ```
   ```bash
   # Bash / Linux / macOS
   export JWT_SECRET="ReplaceWithYourOwnSecure32PlusCharacterJwtSecretKey!"
   cd backend && mvn spring-boot:run
   ```
   Flyway automatically executes `V1__init_schema.sql` through `V4__token_blacklist.sql`.
   - Health check: `http://localhost:8081/actuator/health`
   - Swagger UI: `http://localhost:8081/swagger-ui.html`
3. **Start React Frontend (port 5175):**
   ```bash
   cd frontend
   npm install
   npm run dev
   ```
   Open `http://localhost:5175` in your browser.

## Running Automated Tests
- **Backend (JUnit 5 + MockMvc + H2):**
  ```bash
  cd backend
  mvn test
  ```
- **Backend MySQL 8 Integration (isolated `military_asset_test_db`):**
  ```bash
  cd backend
  mvn test -Dtest=MySqlSchemaIntegrationTest -DrunMysqlTests=true
  ```
- **Frontend (Vitest + React Testing Library):**
  ```bash
  cd frontend
  npm test
  ```
