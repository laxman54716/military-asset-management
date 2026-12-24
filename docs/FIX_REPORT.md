# Fix & Verification Report — Military Asset & Logistics Management System (AssetCommand)

## 1. Defects Identified
1. **Hardcoded JWT Signing Secret Fallback (`application.properties` / `JwtService.java`)**: `app.jwt.secret` defaulted to a hardcoded string in `application.properties`, allowing the application to boot with a known signing key if `JWT_SECRET` was omitted.
2. **Transfer Approval Bypass (`TransferService.java` / `TransfersPage.jsx`)**: `completeTransfer` allowed completing a transfer directly from `PENDING` status (bypassing `APPROVED`), and `TransfersPage.jsx` rendered the `Complete` action for `PENDING` transfers.
3. **Concurrent Inventory Overselling & MySQL `REPEATABLE READ` Snapshot Anomaly (`ExpenditureService.java`, `AssignmentService.java`, `TransferService.java`, `InventoryAccountingService.java`)**:
   - `AssignmentService.createAssignment` and `ExpenditureService.recordExpenditure` did not acquire a pessimistic row lock (`PESSIMISTIC_WRITE`) before reading available stock.
   - Under MySQL 8's default `REPEATABLE READ` isolation level, a concurrent transaction waiting on `SELECT ... FOR UPDATE` still read its pre-wait consistent snapshot on subsequent non-locking `SELECT SUM(...)` queries, allowing two simultaneous expenditures to both pass the stock check.
4. **In-Memory Full-Table Scans in Inventory Accounting (`InventoryAccountingService.java`)**: `getInventoryBalances`, `getCurrentPhysicalBalance`, and `getCurrentlyAssignedQuantity` loaded entire `purchases`, `transfers`, `expenditures`, and `assignments` tables via `findAll()` and aggregated them in Java.
5. **Weak Assignment Status Transition Validation (`AssignmentService.java`)**: `updateAssignment` did not explicitly enforce that only `ASSIGNED` assignments can transition to `RETURNED`, leaving room for invalid status updates or duplicate return handling.
6. **Demo Credentials Consistency**: Verified across `LoginPage.jsx`, `README.md`, `V2__seed_data.sql`, and `V3__standardize_emails.sql` (`admin@assetmanager.demo`, `commander.northern@assetmanager.demo`, `officer-verma.northern@assetmanager.demo`, `commander.southern@assetmanager.demo`, password `Demo@1234`)—all aligned and verified in tests.

## 2. Defects Fixed
- Removed hardcoded `JWT_SECRET` fallback and enforced startup validation (`>= 32` bytes).
- Enforced strict transfer lifecycle (`PENDING -> APPROVED -> COMPLETED`, or `PENDING -> CANCELLED`) on both backend and frontend.
- Added `PESSIMISTIC_WRITE` row locking (`ensureInventoryRowExists` / `findByIdForUpdate`) + `@Transactional(isolation = Isolation.READ_COMMITTED)` on stock-mutating workflows (`recordExpenditure`, `createAssignment`, `completeTransfer`).
- Replaced `findAll()` in-memory scans in `InventoryAccountingService` with database-level `SUM ... GROUP BY` aggregate queries.
- Enforced `ASSIGNED -> RETURNED` transition and `returnDate >= assignmentDate` validation in `AssignmentService.updateAssignment`.
- Updated `README.md` with `JWT_SECRET` environment variable instructions.

## 3. Files Modified
- `backend/src/main/resources/application.properties`
- `backend/src/main/java/com/assetmanagement/security/JwtService.java`
- `backend/src/main/java/com/assetmanagement/repository/TransferRepository.java`
- `backend/src/main/java/com/assetmanagement/repository/PurchaseRepository.java`
- `backend/src/main/java/com/assetmanagement/repository/ExpenditureRepository.java`
- `backend/src/main/java/com/assetmanagement/repository/AssignmentRepository.java`
- `backend/src/main/java/com/assetmanagement/service/TransferService.java`
- `backend/src/main/java/com/assetmanagement/service/AssignmentService.java`
- `backend/src/main/java/com/assetmanagement/service/ExpenditureService.java`
- `backend/src/main/java/com/assetmanagement/service/InventoryAccountingService.java`
- `frontend/src/pages/TransfersPage.jsx`
- `backend/src/test/java/com/assetmanagement/AuthAndSecurityTest.java`
- `backend/src/test/java/com/assetmanagement/BusinessAndAccountingTest.java`
- `backend/src/test/java/com/assetmanagement/MySqlSchemaIntegrationTest.java`
- `README.md`
- `docs/FIX_REPORT.md` (this report)

## 4. Explanation of Each Change
- **`application.properties` & `JwtService.java`**: Changed `app.jwt.secret=${JWT_SECRET}` with no default value and added `@PostConstruct validateSecret()` to reject blank or `< 32`-byte secrets at startup.
- **`TransferRepository.java` & `TransferService.java`**: Added `@Lock(LockModeType.PESSIMISTIC_WRITE) findByIdForUpdate` and required `transfer.getStatus() == TransferStatus.APPROVED` in `completeTransfer`. Updated `TransfersPage.jsx` so the `Complete` button only renders for `APPROVED` transfers.
- **`ExpenditureService.java`, `AssignmentService.java`, `TransferService.java`**: Acquired `PESSIMISTIC_WRITE` on `inventory_balances` (`ensureInventoryRowExists`) and set `@Transactional(isolation = Isolation.READ_COMMITTED)` so blocked transactions read committed inventory movements after acquiring the lock.
- **`InventoryAccountingService.java` & Repositories**: Added `SUM/GROUP BY` JPQL queries (`sumQuantitiesBefore`, `sumQuantitiesBetween`, `sumCompletedInBefore`, `sumCompletedInBetween`, `sumCompletedOutBefore`, `sumCompletedOutBetween`, `sumActiveAssignedUpTo`) and mapped results via `toKeyMap`.
- **`AssignmentService.java`**: Enforced `assignment.getStatus() != AssignmentStatus.RETURNED`, `req.getStatus() == AssignmentStatus.RETURNED`, and `!req.getReturnDate().isBefore(assignment.getAssignmentDate())`.

## 5. Security Improvements
- Eliminated default JWT signing secret fallback; application fails fast if `JWT_SECRET` is missing or weak (`< 32` bytes).
- Closed the transfer approval bypass so `LOGISTICS_OFFICER` cannot self-complete unapproved `PENDING` transfers.
- Preserved RBAC, base-level isolation, BCrypt password hashing, and token blacklist checks.

## 6. Inventory Improvements
- Prevented concurrent overselling in MySQL 8 using `PESSIMISTIC_WRITE` + `Isolation.READ_COMMITTED` + deterministic base-ID lock ordering (`Math.min`/`Math.max`) in `completeTransfer`.
- Moved inventory balance aggregations from Java memory (`findAll()`) to MySQL `SUM/GROUP BY` queries while keeping the exact documented formulas (`Opening Balance`, `Net Movement`, `Closing Balance`, `Available to Assign`).

## 7. Transfer Lifecycle Improvements
- Strict `PENDING -> APPROVED -> COMPLETED` (and `PENDING -> CANCELLED`) enforcement.
- Pessimistic locking on `Transfer` rows (`findByIdForUpdate`) prevents concurrent duplicate approvals, completions, or cancellations.

## 8. Assignment Validation Improvements
- Only `ASSIGNED` records can transition to `RETURNED`; returning twice or sending `ASSIGNED` on update is rejected with `400 Bad Request`.
- Return date cannot precede assignment date.

## 9. Database Changes
- No new Flyway migration was needed because `V1__init_schema.sql` through `V4__token_blacklist.sql` already define the `inventory_balances` unique key (`uq_inventory_base_equip`), foreign keys, and check constraints (`chk_purchase_qty`, etc.).
- Verified against MySQL 8 (`military_asset_test_db`) with Flyway migrations applied cleanly.

## 10. Tests Added / Updated
- `AuthAndSecurityTest.java`: Added unit verification for `JwtService.validateSecret()` rejecting secrets `< 32` bytes.
- `BusinessAndAccountingTest.java`: Updated transfer lifecycle tests to verify `PENDING` completion returns `400`, `APPROVED` completion returns `200`, and invalid assignment update (`status=ASSIGNED`) returns `400`.
- `MySqlSchemaIntegrationTest.java`: Added `concurrentExpendituresDoNotOversellInventoryInMySql` using two concurrent threads and a `CountDownLatch` against MySQL 8.

## 11. Tests Executed
- **MySQL 8 Integration Suite** (`mvn test -Dtest=MySqlSchemaIntegrationTest -DrunMysqlTests=true`): Executed against MySQL 8.0 on port `3308` (`military_asset_test_db`).
- **Backend H2 Test Suite** (`mvn test`): Executed all unit and MockMvc integration tests.
- **Frontend Test Suite & Production Build** (`npm test` & `npm run build` in `frontend/`): Executed Vitest + React Testing Library and Vite production build.

## 12. Tests Passed
- **MySQL 8 Integration Suite (`MySqlSchemaIntegrationTest`)**: **2/2 passed** (`flywaySeededDataAndMySqlConstraintsAreEnforced`, `concurrentExpendituresDoNotOversellInventoryInMySql`), 0 failures, 0 errors.
- **Backend H2 Test Suite (`mvn test`)**: **13/13 active tests passed** (`AuthAndSecurityTest`: 4/4, `BusinessAndAccountingTest`: 3/3, `FullApiAndEdgeCaseTest`: 2/2, `MilitaryAssetIntegrationTest`: 4/4; `MySqlSchemaIntegrationTest`: 2 skipped when `-DrunMysqlTests=true` is not set). Total reported: `Tests run: 15, Failures: 0, Errors: 0, Skipped: 2`.
- **Frontend Vitest (`npm test`)**: **10/10 passed** (`src/test/App.test.jsx`).
- **Frontend Production Build (`npm run build`)**: **Passed** (`vite v5.4.21`, built `dist/` cleanly).

## 13. Tests Failed
- None (0 failures across MySQL 8, H2, Vitest, and Vite build).

## 14. Remaining Issues
- None identified in the targeted scope. Note that `JWT_SECRET` must be provided in the environment (`>= 32` characters) whenever starting the backend.

## 15. Manual Verification Steps
1. Start MySQL 8 (`docker-compose up -d`).
2. Set `JWT_SECRET` (>= 32 chars) and start backend:
   ```powershell
   $env:JWT_SECRET = "ReplaceWithYourOwnSecure32PlusCharacterJwtSecretKey!"
   cd backend
   mvn spring-boot:run
   ```
3. Start frontend (`cd frontend; npm run dev`) and open `http://localhost:5175`.
4. Log in with demo accounts (`admin@assetmanager.demo`, `commander.northern@assetmanager.demo`, `officer-verma.northern@assetmanager.demo` / `Demo@1234`).
5. Create a transfer as Logistics Officer -> verify `Complete` is disabled/blocked while `PENDING` -> approve as Admin -> complete as Logistics Officer.
6. Verify Dashboard balances, Purchases, Assignments (`ASSIGNED -> RETURNED`), Expenditures, and Audit Logs.
