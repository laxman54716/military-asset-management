# Master Test Cases — Military Asset Management System

| ID | Module | Scenario | Expected Result | Type |
| :--- | :--- | :--- | :--- | :--- |
| **AUTH-01** | Auth | Valid Admin, Commander, Logistics Officer logins | HTTP 200, JWT + UserDto returned | Automated |
| **AUTH-02** | Auth | Invalid password / nonexistent email | HTTP 401 `"Invalid email or password."` | Automated |
| **AUTH-03** | Auth | Empty or malformed email / empty password | HTTP 400 validation errors | Automated |
| **AUTH-04** | Auth | Inactive user login & inactive user with existing JWT | Login blocked (401/403); existing JWT rejected (403) | Automated |
| **AUTH-05** | Auth | Role downgrade takes effect on existing JWT | Existing JWT immediately loses Admin privileges (403) | Automated |
| **AUTH-06** | Auth | Missing, malformed, expired, or wrong-signature JWT | Protected endpoints reject with HTTP 403 | Automated |
| **AUTH-07** | Auth | `GET /api/auth/me` with valid token | Returns current `UserDto` without password | Automated |
| **RBAC-01** | RBAC | Endpoint matrix across Admin, Commander, Logistics, No Token, Invalid Token | Exact role & base isolation enforced | Automated |
| **RBAC-02** | RBAC | IDOR cross-base access (`GET /api/inventory/{otherBaseId}`, `GET /api/bases/{otherBaseId}`, `GET /api/audit-logs?baseId={other}`) | HTTP 403 Forbidden | Automated |
| **RBAC-03** | RBAC | Cross-base mutation (`POST /api/purchases`, `/transfers`, `/assignments`, `/expenditures` for other base) | HTTP 403 Forbidden | Automated |
| **USR-01** | Users | Enforce max 1 `ADMIN` & max 1 `BASE_COMMANDER` per base (create & update) | HTTP 400 Bad Request | Automated |
| **USR-02** | Users | Enforce `@assetmanager.demo` role-specific email formats & duplicate email check | HTTP 400 Bad Request | Automated |
| **USR-03** | Users | User activation/deactivation & `GET /api/users/by-base` | Updates status; returns active base personnel | Automated |
| **BASE-01** | Bases | Create base, duplicate baseCode rejection, non-admin rejection | 201 for valid Admin; 400 duplicate; 403 non-admin | Automated |
| **EQP-01** | Equipment | Create equipment type, duplicate code rejection, non-admin rejection | 201 for valid Admin; 400 duplicate; 403 non-admin | Automated |
| **PUR-01** | Purchases | Valid purchase, zero/negative qty, missing supplier, date filter, pagination | 201 valid; 400 invalid; pagination/filter accurate | Automated |
| **TRF-01** | Transfers | Initiate, same-base rejection, insufficient stock, approve, complete, cancel | Lifecycle rules & atomic inventory update enforced | Automated |
| **TRF-02** | Transfers | Duplicate approve/complete, complete cancelled, cancel completed | HTTP 400 Bad Request | Automated |
| **ASN-01** | Assignments | Create assignment, exceed assignable stock, mark returned, verify assignable stock restored | Physical balance unchanged; assignable updates | Automated |
| **EXP-01** | Expenditures | Record expenditure, exceed physical balance, missing reason/date | 201 valid; 400 invalid; closing balance reduced | Automated |
| **ACC-01** | Accounting | Multi-period & multi-base formula verification (`Opening`, `NetMovement`, `Closing`, `AvailableToAssign`) | Exact match with independent calculation | Automated |
| **ACC-02** | Accounting | Pending, Approved, Cancelled transfers excluded; Returned assignments excluded | Zero impact from non-completed transfers | Automated |
| **DB-01** | MySQL 8 | Flyway `V1`–`V3` execution on isolated `military_asset_test_db` | All 9 tables, constraints & seed data applied | Automated |
| **DB-02** | MySQL 8 | `UNIQUE`, `FK`, `CHECK (qty > 0, src <> dst)` constraints & transaction rollback | Constraint violations throw DataIntegrityViolationException | Automated |
| **API-01** | API/Error | Malformed JSON payload & nonexistent resource IDs | Safe error response without stack trace or secrets | Automated |
| **SEC-01** | Security | SQLi payloads in search/email, XSS strings, password hash verification (`$2a$`) | Parameterized queries safe; BCrypt verified; no secrets leaked | Automated |
| **FE-01** | Frontend | Login form validation, demo account fill, role-based sidebar & route guards | Rendered & verified via Vitest + RTL | Automated |
| **FE-02** | Frontend | Dashboard filters, NetMovementModal, no chart tooltips, AuditLogs without IP, Assignments dropdown, Transfers ConfirmModal, Pagination, Error/Empty states | Rendered & verified via Vitest + RTL | Automated |
