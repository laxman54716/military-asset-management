# Video Walkthrough Script (3–5 Minutes)

- **0:00–0:30 — Project Introduction:** Introduce `AssetCommand`, an administrative military asset accounting and logistics system built with React, Spring Boot 3, and MySQL 8.
- **0:30–1:00 — Architecture & Tech Stack:** Show project structure (`frontend/`, `backend/`, `database/`, `docs/`), Flyway migrations (`V1`–`V2`), and Spring Security JWT architecture.
- **1:00–1:40 — Login & RBAC:** Log in as `admin@assetmanager.demo`, show global sidebar items (`User Management`, `Audit Logs`), then log in as `commander@assetmanager.demo` and `logistics@assetmanager.demo` to demonstrate role-scoped navigation and base isolation.
- **1:40–2:30 — Dashboard & Inventory Calculations:** Filter dashboard by Base, Equipment Type, and Date Range. Click **Net Movement** to open the breakdown modal (`Purchases + Transfer In - Transfer Out`) and verify Closing Balance math.
- **2:30–3:15 — Purchase & Transfer Workflows:** Record a purchase as Logistics Officer, initiate an inter-base transfer (`PENDING`), approve and complete it as Admin, and verify both source and destination balances update atomically.
- **3:15–4:00 — Assignments, Expenditures & Audit Logs:** Assign equipment to personnel (`ASSIGNED` tracked separately), record an expenditure (reducing Closing Balance), and inspect the Audit Logs ledger.
- **4:00–4:40 — Backend APIs, Database & Security:** Show Swagger UI (`/swagger-ui.html`), Postman collection, and `MilitaryAssetIntegrationTest` + Vitest results.
- **4:40–5:00 — Final Overview:** Summarize key engineering guarantees (ACID transactions, server-side RBAC, period-accurate accounting).
