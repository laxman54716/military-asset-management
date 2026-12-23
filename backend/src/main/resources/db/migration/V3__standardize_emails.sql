-- ============================================================================
-- Standardize User Email Formats (V3)
-- Admin: admin@assetmanager.demo
-- Commander: commander.<base>@assetmanager.demo
-- Officer: officer-<name>.<base>@assetmanager.demo
-- ============================================================================

UPDATE users
SET email = 'commander.northern@assetmanager.demo'
WHERE id = 2 AND role = 'BASE_COMMANDER';

UPDATE users
SET email = 'officer-verma.northern@assetmanager.demo'
WHERE id = 3 AND role = 'LOGISTICS_OFFICER';

UPDATE users
SET email = 'commander.southern@assetmanager.demo'
WHERE id = 4 AND role = 'BASE_COMMANDER';
