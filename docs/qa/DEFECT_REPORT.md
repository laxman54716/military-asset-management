# Defect Report — Military Asset Management System (AssetCommand)

> **Resolution Update:** All 6 defects below (`DEF-01` through `DEF-06`) were **FIXED** following authorization and verified via regression tests (`11/11` Backend H2, `1/1` MySQL 8, `7/7` Frontend Vitest).

| Defect ID | Severity | Status | Module | Summary | Root Cause & Source File | Resolution Implemented |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| **DEF-01** | **High** | **FIXED** | Base & Audit (`BaseService`) | `POST /api/bases` failed with HTTP `500 DataIntegrityViolationException` (`fk_audit_base`). | `AuditService.record` used `Propagation.REQUIRES_NEW` while `BaseService.createBase` had not yet committed `Base`. | Changed `AuditService.record` to `Propagation.REQUIRED` (`AuditService.java`). |
| **DEF-02** | **Medium** | **FIXED** | Authentication (`GlobalExceptionHandler`) | Inactive user login returned HTTP `500` instead of `403`. | `DisabledException` was not handled in `GlobalExceptionHandler.java`. | Added `@ExceptionHandler(DisabledException.class)` returning HTTP `403`. |
| **DEF-03** | **Medium** | **FIXED** | API Error Handling (`GlobalExceptionHandler`) | Malformed JSON returned HTTP `500` instead of `400`. | `HttpMessageNotReadableException` was not handled in `GlobalExceptionHandler.java`. | Added `@ExceptionHandler(HttpMessageNotReadableException.class)` returning HTTP `400`. |
| **DEF-04** | **Medium** | **FIXED** | RBAC (`AssignmentService`, `ExpenditureService`) | `LOGISTICS_OFFICER` could read `GET /api/assignments` and `/api/expenditures`. | `getAssignments` and `getExpenditures` lacked role checks. | Restricted both read methods to `ADMIN` and `BASE_COMMANDER`. |
| **DEF-05** | **Low** | **FIXED** | JWT Session Lifecycle (`AuthController`) | No server-side token invalidation on logout. | Only client-side `localStorage` was cleared. | Added `V4__token_blacklist.sql`, `TokenBlacklistService`, `POST /api/auth/logout`, and check in `JwtAuthenticationFilter`. |
| **DEF-06** | **Low** | **FIXED** | Assignments (`AssignmentService`) | Updating a `RETURNED` assignment or setting `returnDate < assignmentDate` was allowed. | Missing state and date validation in `AssignmentService.updateAssignment`. | Added terminal state and `returnDate >= assignmentDate` validation. |
