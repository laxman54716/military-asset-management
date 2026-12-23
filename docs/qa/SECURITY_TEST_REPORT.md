# Security Test Report — Military Asset Management System (AssetCommand)

## 1. Security Controls Verified
| Control | Verification Method | Result | Evidence |
| :--- | :--- | :--- | :--- |
| **Password Storage** | Inspected `V2__seed_data.sql`, `UserService.java`, `AuthAndSecurityTest` | **PASS** | All passwords hashed with `BCryptPasswordEncoder` (`$2a$10$...`). Password field omitted from `UserDto`. |
| **JWT Signature & Expiry** | `AuthAndSecurityTest.authValidationNegativeAndJwtIntegrityTests` | **PASS** | Missing, malformed, expired, and wrong-key HMAC-SHA JWTs are rejected with HTTP `403`. |
| **Inactive Account & Role Downgrade** | `AuthAndSecurityTest.inactiveUserAndRoleChangeRestrictExistingJwtImmediately` | **PASS** | `JwtAuthenticationFilter` calls `CustomUserDetailsService.loadUserByUsername` on every request. Deactivating or downgrading a user restricts their existing JWT **immediately**. |
| **IDOR / Cross-Base Isolation** | `AuthAndSecurityTest.fullRbacMatrixAndIdorCrossBaseIsolation` | **PASS** | `BASE_COMMANDER` and `LOGISTICS_OFFICER` manipulating `baseId` on `/api/inventory/{id}`, `/api/bases/{id}`, `/api/audit-logs`, and `/api/purchases` receive HTTP `403`. |
| **SQL Injection** | `AuthAndSecurityTest.sqlInjectionXssAndErrorSanitizationCheck` + JPA parameterized queries | **PASS** | Spring Data JPA uses bound parameters; SQLi payloads in email fields are rejected by `@Email` validation (`400`). |
| **Sensitive Data Exposure** | `AuthAndSecurityTest` response body inspection | **PASS** | Error responses return `ApiResponse` without stack traces, SQL statements, or JWT secrets. |
| **CORS Configuration** | `SecurityConfig.java` | **PASS** | Restricted to configured origins (`localhost:5175`, `5173`, `3000`, `*.vercel.app`, `*.netlify.app`). |

## 2. Security Findings Requiring Attention
- **SEC-01 (Medium — DEF-04):** `GET /api/assignments` is accessible to `LOGISTICS_OFFICER` (for their own base only) despite frontend hiding the Assignments tab.
- **SEC-02 (Low — DEF-05):** Logout is client-side only (`localStorage.removeItem`); no server-side JWT revocation list exists prior to token expiry.
- **SEC-03 (Low):** No rate limiting on `/api/auth/login` (unlike brute-force Bucket4j filters).
