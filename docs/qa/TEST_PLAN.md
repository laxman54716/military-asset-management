# QA Test Plan — Military Asset & Logistics Management System (AssetCommand)

## 1. Scope & Objectives
Perform end-to-end functional, integration, regression, database, API, frontend, and security validation of **AssetCommand** (`Java 17 / Spring Boot 3.2.5 / MySQL 8 / Flyway / React 19 / Vite / Tailwind CSS v4`).

## 2. Test Environments
| Environment | Purpose | Database | Isolation |
| :--- | :--- | :--- | :--- |
| **Backend Unit/MockMvc (`test` profile)** | Auth, RBAC, Business Rules, Accounting, API Edge Cases | H2 in-memory (`MODE=MySQL`) | Ephemeral per run |
| **Backend MySQL 8 Integration (`mysqltest` profile)** | Flyway `V1`–`V3` migrations, SQL constraints (`CHECK`, `FK`, `UNIQUE`, `NOT NULL`), transactions | `jdbc:mysql://localhost:3308/military_asset_test_db` | Dedicated isolated DB (never touches `military_asset_db`) |
| **Frontend (`Vitest + React Testing Library`)** | Component rendering, routing, RBAC nav, forms, modals, mocked API error/loading states | Mocked Axios (`vi.mock`) | In-memory JSDOM |
| **Frontend Production Build** | Bundle & asset verification | N/A | `vite build` |

## 3. Module-Wise Source Code Analysis Summary
1. **Authentication & Security (`SecurityConfig`, `JwtService`, `JwtAuthenticationFilter`, `CustomUserDetailsService`, `AuthService`, `AuthController`)**
   - Stateless JWT (`jjwt 0.12.5`), BCrypt password hashing, `CustomUserDetailsService` loads `active` flag and `ROLE_` from DB per request.
   - *Potential Defect Check*: No server-side logout blacklist endpoint; malformed JSON hits `GlobalExceptionHandler.handleGeneral` (500 instead of 400).
2. **RBAC & Base Isolation (`AccessControlService`, `UserService`, `BaseService`, `AuditService`)**
   - 3 roles: `ADMIN`, `BASE_COMMANDER`, `LOGISTICS_OFFICER`.
   - Enforces max 1 `ADMIN` globally, max 1 `BASE_COMMANDER` per base, `@assetmanager.demo` email patterns, and base-ID scoping.
3. **Inventory Accounting (`InventoryAccountingService`, `DashboardService`)**
   - Formulas: `Opening + Prior(Purchases + CompletedIn - CompletedOut - Exp)`, `NetMovement = Purchases + CompletedIn - CompletedOut`, `Closing = Opening + NetMovement - Exp`, `Assignable = Closing - ActiveAssigned`.
4. **Transactions (`PurchaseService`, `TransferService`, `AssignmentService`, `ExpenditureService`)**
   - Transfers use `PESSIMISTIC_WRITE` (`findForUpdate`) in deterministic base-ID order (`min`, `max`).
   - *Potential Defect Check*: `AssignmentUpdateRequest` does not block updating an already `RETURNED` assignment or validating `returnDate < assignmentDate`.
5. **Frontend (`App.jsx`, `AuthContext.jsx`, `ProtectedRoute.jsx`, `AppLayout.jsx`, Pages & Modals)**
   - Role-filtered sidebar, `DashboardPage` (no chart `<Tooltip />`), `AuditLogsPage` (no IP column), `AssignmentsPage` (base personnel dropdown), `LoginPage` (updated `@assetmanager.demo` accounts).

## 4. Entry & Exit Criteria
- **Entry**: Backend compiles cleanly; Docker MySQL 8 container (`military-asset-mysql`) is running.
- **Exit**: All automated backend (`H2` + `MySQL 8`), frontend (`Vitest`), and `vite build` suites executed; all passes, failures, and security findings documented in `TEST_EXECUTION_REPORT.md`, `DEFECT_REPORT.md`, and `SECURITY_TEST_REPORT.md`.
