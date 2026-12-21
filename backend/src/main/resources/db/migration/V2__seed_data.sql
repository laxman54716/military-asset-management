-- ============================================================================
-- Military Asset Management System - Fictional Seed Data (V2)
-- Demo Password for all seeded accounts: Demo@1234
-- ============================================================================

INSERT INTO bases (id, base_code, base_name, location) VALUES
(1, 'NLB-01', 'Northern Logistics Base', 'Sector North, Highland Ridge'),
(2, 'SLB-02', 'Southern Logistics Base', 'Sector South, Coastal Depot'),
(3, 'WLB-03', 'Western Logistics Base', 'Sector West, Valley Outpost');

-- Demo Users (BCrypt hash for 'Demo@1234')
INSERT INTO users (id, full_name, email, password, role, base_id, active) VALUES
(1, 'System Administrator', 'admin@assetmanager.demo', '$2a$10$idCLJEOL7SuQ6DJoi8.aRuO92YT/LLv7glRH068lObPn9fajej24C', 'ADMIN', NULL, TRUE),
(2, 'Commander R. Sharma', 'commander@assetmanager.demo', '$2a$10$idCLJEOL7SuQ6DJoi8.aRuO92YT/LLv7glRH068lObPn9fajej24C', 'BASE_COMMANDER', 1, TRUE),
(3, 'Officer A. Verma', 'logistics@assetmanager.demo', '$2a$10$idCLJEOL7SuQ6DJoi8.aRuO92YT/LLv7glRH068lObPn9fajej24C', 'LOGISTICS_OFFICER', 1, TRUE),
(4, 'Commander M. Nair', 'commander.south@assetmanager.demo', '$2a$10$idCLJEOL7SuQ6DJoi8.aRuO92YT/LLv7glRH068lObPn9fajej24C', 'BASE_COMMANDER', 2, TRUE);

-- Fictional Administrative Equipment Types
INSERT INTO equipment_types (id, equipment_code, equipment_name, category, description, unit_of_measure) VALUES
(1, 'VEH-UTL-01', 'Utility Transport Vehicle', 'Vehicles', '4x4 all-terrain personnel and cargo utility vehicle', 'Vehicles'),
(2, 'COM-RAD-02', 'Tactical Field Radio Set', 'Communication Equipment', 'Encrypted multi-band portable communication unit', 'Units'),
(3, 'GEN-MED-03', 'Field Medical & Trauma Kit', 'General Equipment', 'Standardized emergency medical supply crate', 'Kits'),
(4, 'WPN-CAT-04', 'Standard Issue Rifle Case', 'Weapons', 'Serialized administrative small-arms storage unit', 'Units'),
(5, 'AMM-CAT-05', 'Training Ammunition Crate', 'Ammunition', 'Standardized training round logistics crate', 'Crates');

-- Opening Inventory Balances across Bases
INSERT INTO inventory_balances (base_id, equipment_type_id, opening_balance) VALUES
(1, 1, 25), (1, 2, 60), (1, 3, 80), (1, 4, 120), (1, 5, 200),
(2, 1, 18), (2, 2, 45), (2, 3, 65), (2, 4, 90),  (2, 5, 150),
(3, 1, 12), (3, 2, 30), (3, 3, 50), (3, 4, 60),  (3, 5, 100);

-- Sample Purchases
INSERT INTO purchases (purchase_reference, base_id, equipment_type_id, quantity, purchase_date, supplier_name, remarks, created_by) VALUES
('PUR-2026-0001', 1, 1, 5, DATE_SUB(CURDATE(), INTERVAL 18 DAY), 'Apex Fleet Systems', 'Quarterly utility fleet replenishment', 3),
('PUR-2026-0002', 1, 2, 20, DATE_SUB(CURDATE(), INTERVAL 14 DAY), 'SignalCore Corp', 'Field radio upgrade batch', 3),
('PUR-2026-0003', 2, 3, 25, DATE_SUB(CURDATE(), INTERVAL 10 DAY), 'MedSupply Logistics', 'Coastal depot medical restock', 1),
('PUR-2026-0004', 3, 5, 40, DATE_SUB(CURDATE(), INTERVAL 7 DAY), 'Ordnance Supply Co.', 'Annual training crate delivery', 1);

-- Sample Transfers (Completed, Approved, Pending)
INSERT INTO transfers (transfer_reference, source_base_id, destination_base_id, equipment_type_id, quantity, status, remarks, initiated_by, approved_by, created_at, updated_at) VALUES
('TRF-2026-0001', 1, 2, 2, 10, 'COMPLETED', 'Rebalancing radio units to Southern Base', 3, 1, DATE_SUB(NOW(), INTERVAL 12 DAY), DATE_SUB(NOW(), INTERVAL 11 DAY)),
('TRF-2026-0002', 2, 3, 1, 3, 'COMPLETED', 'Utility vehicle support for Western Outpost', 1, 1, DATE_SUB(NOW(), INTERVAL 8 DAY), DATE_SUB(NOW(), INTERVAL 7 DAY)),
('TRF-2026-0003', 1, 3, 3, 15, 'PENDING', 'Requested medical kit transfer awaiting approval', 3, NULL, DATE_SUB(NOW(), INTERVAL 2 DAY), DATE_SUB(NOW(), INTERVAL 2 DAY)),
('TRF-2026-0004', 2, 1, 4, 10, 'APPROVED', 'Approved rifle case reallocation ready for dispatch', 1, 1, DATE_SUB(NOW(), INTERVAL 1 DAY), DATE_SUB(NOW(), INTERVAL 1 DAY));

-- Sample Personnel Assignments
INSERT INTO assignments (assignment_reference, base_id, equipment_type_id, personnel_name, quantity, assignment_date, return_date, status, assigned_by) VALUES
('ASN-2026-0001', 1, 1, 'Capt. Vikram Rao', 4, DATE_SUB(CURDATE(), INTERVAL 9 DAY), NULL, 'ASSIGNED', 2),
('ASN-2026-0002', 1, 2, 'Lt. Priya Menon', 12, DATE_SUB(CURDATE(), INTERVAL 6 DAY), NULL, 'ASSIGNED', 2),
('ASN-2026-0003', 1, 3, 'Sgt. Kiran Patel', 10, DATE_SUB(CURDATE(), INTERVAL 15 DAY), DATE_SUB(CURDATE(), INTERVAL 4 DAY), 'RETURNED', 2),
('ASN-2026-0004', 2, 1, 'Maj. S. Iyer', 3, DATE_SUB(CURDATE(), INTERVAL 5 DAY), NULL, 'ASSIGNED', 4);

-- Sample Expenditures
INSERT INTO expenditures (expenditure_reference, base_id, equipment_type_id, quantity, expenditure_date, reason, recorded_by) VALUES
('EXP-2026-0001', 1, 5, 35, DATE_SUB(CURDATE(), INTERVAL 5 DAY), 'Scheduled quarterly readiness drill consumption', 2),
('EXP-2026-0002', 1, 3, 6, DATE_SUB(CURDATE(), INTERVAL 3 DAY), 'Field training first-aid kit utilization', 2),
('EXP-2026-0003', 2, 5, 20, DATE_SUB(CURDATE(), INTERVAL 4 DAY), 'Coastal sector certification exercise', 4);

-- Initial Audit Logs
INSERT INTO audit_logs (user_id, action, entity_type, entity_id, base_id, old_values, new_values, description, ip_address) VALUES
(1, 'SYSTEM_SEED', 'SYSTEM', NULL, NULL, NULL, 'Seeded 3 bases, 5 equipment types, 4 demo users', 'Initial baseline dataset loaded via Flyway V2', '127.0.0.1'),
(3, 'PURCHASE_CREATED', 'PURCHASE', 1, 1, NULL, '{"ref":"PUR-2026-0001","qty":5}', 'Recorded purchase PUR-2026-0001 at Northern Logistics Base', '127.0.0.1'),
(1, 'TRANSFER_COMPLETED', 'TRANSFER', 1, 1, '{"status":"APPROVED"}', '{"status":"COMPLETED","qty":10}', 'Completed transfer TRF-2026-0001 from Northern to Southern Base', '127.0.0.1');
