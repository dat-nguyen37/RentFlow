-- ============================================================================
-- RentFlow V2: Composite & Sorting Performance Indexes
-- Eliminates full-table scans and sorts on high-frequency read & cron paths.
-- ============================================================================

-- 1. Meter readings: fast previous-index lookup & tenant room history
CREATE INDEX IF NOT EXISTS idx_meter_readings_room_service_month_desc
    ON meter_readings (room_id, service_config_id, billing_month DESC);

CREATE INDEX IF NOT EXISTS idx_meter_readings_room_month_desc
    ON meter_readings (room_id, billing_month DESC, recorded_at DESC);

-- 2. Invoices: fast building listing ordered by billing_month DESC, created_at DESC
CREATE INDEX IF NOT EXISTS idx_invoices_building_month_created
    ON invoices (building_id, billing_month DESC, created_at DESC);

CREATE INDEX IF NOT EXISTS idx_invoices_tenant_month_created
    ON invoices (tenant_user_id, billing_month DESC, created_at DESC);

-- 3. Contracts & Bookings: fast listing ordered by created_at DESC
CREATE INDEX IF NOT EXISTS idx_contracts_building_created
    ON contracts (building_id, created_at DESC);

CREATE INDEX IF NOT EXISTS idx_room_bookings_building_created
    ON room_bookings (building_id, created_at DESC);

-- 4. Maintenance tickets: fast listing ordered by created_at DESC
CREATE INDEX IF NOT EXISTS idx_maintenance_tickets_building_created
    ON maintenance_tickets (building_id, created_at DESC);
