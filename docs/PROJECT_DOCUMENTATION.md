# Military Asset Management System — Technical Documentation

## 1. Project Overview
`AssetCommand` is an administrative inventory, logistics, and accountability platform designed to track equipment balances, procurement purchases, inter-base transfers, personnel assignments, asset expenditures, and immutable audit logs across multiple fictional military bases.

## 2. Assumptions & Limitations
- Uses fictional base codes (`NLB-01`, `SLB-02`, `WLB-03`), fictional personnel names, and generic administrative equipment categories (`Vehicles`, `Weapons`, `Ammunition`, `Communication Equipment`, `General Equipment`).
- No operational military targeting, weapon deployment, or combat functionality is implemented.
- **Deployment Status:** Live cloud deployment verified on Vercel (Frontend: `https://military-asset-management-frontend-six.vercel.app`), Render (Backend: `https://military-asset-management-7a34.onrender.com`, Health: `/actuator/health`), and Aiven Managed MySQL 8. Also verified locally via Docker MySQL 8 (`localhost:3308`), Spring Boot (`localhost:8081`), and Vite React (`localhost:5175`).

## 3. Technology Stack & Justification
- **Java 17 + Spring Boot 3.2.5:** Strongly typed, transactionally reliable REST APIs with Spring Security, Data JPA, and Bean Validation.
- **MySQL 8.0 + Flyway:** ACID-compliant relational persistence with versioned migrations (`V1`–`V4`).
- **React 19 (JavaScript ES6+) + Vite + Tailwind CSS v4 + Recharts:** Responsive enterprise UI with fast HMR, clean data tables, and interactive dashboard charts.

## 4. System Architecture
```
[ React 19 SPA (:5175) ]  -- (Axios + Bearer JWT) -->  [ Spring Security JwtFilter ]
                                                                 |
                                                                 v
[ MySQL 8 (:3308) ]  <-- (Spring Data JPA / @Transactional) --  [ REST Controllers & Services ]
```

## 5. Database Schema & Relationships
10 normalized tables (`V1__init_schema.sql`, `V4__token_blacklist.sql`):
- `bases` (1) <--- (*) `users`
- `bases` + `equipment_types` ---> `inventory_balances` (`UNIQUE(base_id, equipment_type_id)`)
- `purchases`, `transfers` (`source_base_id`, `destination_base_id`), `assignments`, `expenditures`
- `audit_logs` referencing `users` and `bases`
- `token_blacklist` storing SHA-256 hashes of revoked JWTs on logout

## 6. Inventory Accounting Logic
For any reporting period `[startDate, endDate]`:
- **Opening Balance:** `initialOpening + priorPurchases + priorCompletedTransferIn - priorCompletedTransferOut - priorExpenditures`
- **Net Movement:** `periodPurchases + periodCompletedTransferIn - periodCompletedTransferOut`
- **Closing Balance:** `Opening Balance + Net Movement - periodExpenditures`
- **Assigned Assets:** Tracked separately (`status = ASSIGNED`) and NOT subtracted from physical Closing Balance.
- **Pending/Cancelled Transfers:** Excluded from inventory balances.

## 7. RBAC & Security
- `ADMIN` (1 max globally): Global access across all bases, approvals, audit logs, and user management.
- `BASE_COMMANDER` (1 max per base): Restricted strictly to their assigned `base_id`; manages assignments, expenditures, base personnel lookup, and base-scoped audit logs.
- `LOGISTICS_OFFICER`: Restricted to their assigned `base_id`; records purchases and initiates/completes base transfers; denied access to assignments, expenditures, audit logs, and user management.
- Enforced server-side via `JwtAuthenticationFilter` (with `TokenBlacklistService`), `AccessControlService`, and role checks in every service method.

## 8. API Endpoints Summary
- `POST /api/auth/login`, `POST /api/auth/logout`, `GET /api/auth/me`
- `GET /api/dashboard/summary`, `GET /api/dashboard/movements`, `GET /api/dashboard/recent-transactions`
- `GET/POST /api/bases`, `GET /api/bases/{id}`
- `GET/POST /api/equipment-types`
- `GET /api/inventory`, `GET /api/inventory/{baseId}`, `GET /api/inventory/balances`
- `GET/POST /api/purchases`
- `GET/POST /api/transfers`, `PUT /api/transfers/{id}/{approve,complete,cancel}`
- `GET/POST /api/assignments`, `PUT /api/assignments/{id}`
- `GET/POST /api/expenditures`
- `GET /api/audit-logs`
- `GET/POST /api/users`, `GET /api/users/by-base`, `PUT /api/users/{id}`
