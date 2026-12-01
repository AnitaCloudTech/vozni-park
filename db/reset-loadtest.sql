-- Puts the load-test vehicle (id 10) back into a clean state before each run.
DELETE FROM reservations WHERE vehicle_id = 10;
UPDATE vehicles SET status = 'AVAILABLE', version = 0, last_reserved_at = NULL WHERE id = 10;
