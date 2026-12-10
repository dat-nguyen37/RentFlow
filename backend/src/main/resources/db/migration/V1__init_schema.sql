-- ============================================================================
-- RentFlow Phase 1: Complete Business Schema (PostgreSQL 16)
-- All monetary amounts use NUMERIC(15,2) to pair with Java BigDecimal.
-- Optimistic locking via `version BIGINT NOT NULL DEFAULT 0` on concurrent entities.
-- ============================================================================

CREATE EXTENSION IF NOT EXISTS "pgcrypto";

-- ----------------------------------------------------------------------------
-- 1. USERS
-- ----------------------------------------------------------------------------
CREATE TABLE users (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    full_name       VARCHAR(150) NOT NULL,
    email           VARCHAR(255) NOT NULL,
    phone           VARCHAR(20)  NOT NULL,
    password_hash   VARCHAR(255) NOT NULL,
    role            VARCHAR(20)  NOT NULL,
    status          VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE',
    avatar_url      VARCHAR(500),
    identity_number VARCHAR(20),
    address         VARCHAR(500),
    created_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ  NOT NULL DEFAULT NOW(),

    CONSTRAINT uq_users_email UNIQUE (email),
    CONSTRAINT uq_users_phone UNIQUE (phone),
    CONSTRAINT chk_users_role CHECK (role IN ('OWNER', 'MANAGER', 'TENANT')),
    CONSTRAINT chk_users_status CHECK (status IN ('ACTIVE', 'INACTIVE', 'LOCKED'))
);

CREATE INDEX idx_users_role_status ON users (role, status);

-- ----------------------------------------------------------------------------
-- 2. BUILDINGS
-- ----------------------------------------------------------------------------
CREATE TABLE buildings (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    owner_id            UUID         NOT NULL REFERENCES users (id) ON DELETE RESTRICT,
    name                VARCHAR(200) NOT NULL,
    code                VARCHAR(50)  NOT NULL,
    address             VARCHAR(500) NOT NULL,
    ward                VARCHAR(100),
    district            VARCHAR(100) NOT NULL,
    city                VARCHAR(100) NOT NULL,
    total_floors        INTEGER      NOT NULL DEFAULT 1,
    description         TEXT,
    bank_code           VARCHAR(20),
    bank_account_number VARCHAR(50),
    bank_account_name   VARCHAR(150),
    billing_day         INTEGER      NOT NULL DEFAULT 1,
    payment_due_days    INTEGER      NOT NULL DEFAULT 5,
    is_active           BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ  NOT NULL DEFAULT NOW(),

    CONSTRAINT uq_buildings_owner_code UNIQUE (owner_id, code),
    CONSTRAINT chk_buildings_total_floors CHECK (total_floors >= 1),
    CONSTRAINT chk_buildings_billing_day CHECK (billing_day BETWEEN 1 AND 28),
    CONSTRAINT chk_buildings_payment_due_days CHECK (payment_due_days BETWEEN 1 AND 30)
);

CREATE INDEX idx_buildings_owner_id ON buildings (owner_id);
CREATE INDEX idx_buildings_city_district ON buildings (city, district);

-- ----------------------------------------------------------------------------
-- 3. BUILDING_STAFF (Multi-tenant Manager Assignment)
-- ----------------------------------------------------------------------------
CREATE TABLE building_staff (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    building_id UUID        NOT NULL REFERENCES buildings (id) ON DELETE CASCADE,
    user_id     UUID        NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    role        VARCHAR(20) NOT NULL DEFAULT 'MANAGER',
    permissions JSONB       NOT NULL DEFAULT '{}'::jsonb,
    assigned_by UUID        REFERENCES users (id) ON DELETE SET NULL,
    created_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    updated_at  TIMESTAMPTZ NOT NULL DEFAULT NOW(),

    CONSTRAINT uq_building_staff_building_user UNIQUE (building_id, user_id),
    CONSTRAINT chk_building_staff_role CHECK (role IN ('MANAGER'))
);

CREATE INDEX idx_building_staff_user_id ON building_staff (user_id);

-- ----------------------------------------------------------------------------
-- 4. ROOMS (Optimistic Locking via version)
-- ----------------------------------------------------------------------------
CREATE TABLE rooms (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    building_id     UUID           NOT NULL REFERENCES buildings (id) ON DELETE CASCADE,
    room_number     VARCHAR(50)    NOT NULL,
    floor           INTEGER        NOT NULL DEFAULT 1,
    area_sqm        NUMERIC(8, 2)  NOT NULL,
    base_rent       NUMERIC(15, 2) NOT NULL,
    default_deposit NUMERIC(15, 2) NOT NULL DEFAULT 0,
    max_occupants   INTEGER        NOT NULL DEFAULT 2,
    status          VARCHAR(20)    NOT NULL DEFAULT 'AVAILABLE',
    is_listed       BOOLEAN        NOT NULL DEFAULT FALSE,
    listing_title   VARCHAR(255),
    description     TEXT,
    amenities       JSONB          NOT NULL DEFAULT '[]'::jsonb,
    photos          JSONB          NOT NULL DEFAULT '[]'::jsonb,
    version         BIGINT         NOT NULL DEFAULT 0,
    created_at      TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ    NOT NULL DEFAULT NOW(),

    CONSTRAINT uq_rooms_building_number UNIQUE (building_id, room_number),
    CONSTRAINT chk_rooms_area_sqm CHECK (area_sqm > 0),
    CONSTRAINT chk_rooms_base_rent CHECK (base_rent >= 0),
    CONSTRAINT chk_rooms_default_deposit CHECK (default_deposit >= 0),
    CONSTRAINT chk_rooms_max_occupants CHECK (max_occupants >= 1),
    CONSTRAINT chk_rooms_status CHECK (status IN ('AVAILABLE', 'HOLDING', 'OCCUPIED', 'MAINTENANCE'))
);

CREATE INDEX idx_rooms_building_status ON rooms (building_id, status);
CREATE INDEX idx_rooms_marketplace_filter ON rooms (is_listed, status, base_rent) WHERE is_listed = TRUE;

-- ----------------------------------------------------------------------------
-- 5. ROOM_ASSETS (Handover Inventory per Room)
-- ----------------------------------------------------------------------------
CREATE TABLE room_assets (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    room_id            UUID           NOT NULL REFERENCES rooms (id) ON DELETE CASCADE,
    name               VARCHAR(150)   NOT NULL,
    category           VARCHAR(50)    NOT NULL DEFAULT 'FURNITURE',
    quantity           INTEGER        NOT NULL DEFAULT 1,
    condition          VARCHAR(20)    NOT NULL DEFAULT 'GOOD',
    purchase_value     NUMERIC(15, 2) NOT NULL DEFAULT 0,
    compensation_value NUMERIC(15, 2) NOT NULL DEFAULT 0,
    notes              TEXT,
    created_at         TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at         TIMESTAMPTZ    NOT NULL DEFAULT NOW(),

    CONSTRAINT chk_room_assets_quantity CHECK (quantity >= 1),
    CONSTRAINT chk_room_assets_condition CHECK (condition IN ('NEW', 'GOOD', 'FAIR', 'DAMAGED', 'MISSING')),
    CONSTRAINT chk_room_assets_purchase_value CHECK (purchase_value >= 0),
    CONSTRAINT chk_room_assets_compensation_value CHECK (compensation_value >= 0)
);

CREATE INDEX idx_room_assets_room_id ON room_assets (room_id);

-- ----------------------------------------------------------------------------
-- 6. ROOM_BOOKINGS (Viewing Appointments & Hold Deposits)
-- ----------------------------------------------------------------------------
CREATE TABLE room_bookings (
    id                   UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    building_id          UUID           NOT NULL REFERENCES buildings (id) ON DELETE CASCADE,
    room_id              UUID           NOT NULL REFERENCES rooms (id) ON DELETE CASCADE,
    booking_type         VARCHAR(20)    NOT NULL,
    status               VARCHAR(30)    NOT NULL DEFAULT 'PENDING',
    guest_name           VARCHAR(150)   NOT NULL,
    guest_phone          VARCHAR(20)    NOT NULL,
    guest_email          VARCHAR(255),
    guest_note           TEXT,
    viewing_scheduled_at TIMESTAMPTZ,
    hold_deposit_amount  NUMERIC(15, 2) NOT NULL DEFAULT 0,
    hold_deposit_paid    NUMERIC(15, 2) NOT NULL DEFAULT 0,
    hold_expires_at      TIMESTAMPTZ,
    confirmed_by         UUID           REFERENCES users (id) ON DELETE SET NULL,
    confirmed_at         TIMESTAMPTZ,
    cancelled_reason     TEXT,
    version              BIGINT         NOT NULL DEFAULT 0,
    created_at           TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at           TIMESTAMPTZ    NOT NULL DEFAULT NOW(),

    CONSTRAINT chk_room_bookings_type CHECK (booking_type IN ('VIEWING', 'HOLD_DEPOSIT')),
    CONSTRAINT chk_room_bookings_status CHECK (
        status IN ('PENDING', 'CONFIRMED', 'CANCELLED', 'EXPIRED', 'CONVERTED_TO_CONTRACT')
    ),
    CONSTRAINT chk_room_bookings_hold_amount CHECK (hold_deposit_amount >= 0),
    CONSTRAINT chk_room_bookings_hold_paid CHECK (hold_deposit_paid >= 0)
);

CREATE INDEX idx_room_bookings_building_status ON room_bookings (building_id, status);
CREATE INDEX idx_room_bookings_room_status ON room_bookings (room_id, status);
CREATE INDEX idx_room_bookings_hold_expires ON room_bookings (hold_expires_at)
    WHERE booking_type = 'HOLD_DEPOSIT' AND status IN ('PENDING', 'CONFIRMED');

-- ----------------------------------------------------------------------------
-- 7. CONTRACTS (E-Contract, Signatures & Checkout Settlement)
-- ----------------------------------------------------------------------------
CREATE TABLE contracts (
    id                      UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    contract_code           VARCHAR(50)    NOT NULL,
    building_id             UUID           NOT NULL REFERENCES buildings (id) ON DELETE RESTRICT,
    room_id                 UUID           NOT NULL REFERENCES rooms (id) ON DELETE RESTRICT,
    booking_id              UUID           REFERENCES room_bookings (id) ON DELETE SET NULL,
    tenant_user_id          UUID           NOT NULL REFERENCES users (id) ON DELETE RESTRICT,
    landlord_user_id        UUID           NOT NULL REFERENCES users (id) ON DELETE RESTRICT,
    status                  VARCHAR(30)    NOT NULL DEFAULT 'DRAFT',
    start_date              DATE           NOT NULL,
    end_date                DATE           NOT NULL,
    monthly_rent            NUMERIC(15, 2) NOT NULL,
    deposit_amount          NUMERIC(15, 2) NOT NULL,
    hold_deposit_deducted   NUMERIC(15, 2) NOT NULL DEFAULT 0,
    deposit_remaining_due   NUMERIC(15, 2) NOT NULL DEFAULT 0,
    payment_day             INTEGER        NOT NULL DEFAULT 5,
    terms_notes             TEXT,
    landlord_signature_key  VARCHAR(500),
    landlord_signed_at      TIMESTAMPTZ,
    landlord_signed_ip      VARCHAR(64),
    tenant_signature_key    VARCHAR(500),
    tenant_signed_at        TIMESTAMPTZ,
    tenant_signed_ip        VARCHAR(64),
    contract_pdf_key        VARCHAR(500),
    terminated_at           TIMESTAMPTZ,
    termination_reason      TEXT,
    asset_damage_deduction  NUMERIC(15, 2) NOT NULL DEFAULT 0,
    final_utility_deduction NUMERIC(15, 2) NOT NULL DEFAULT 0,
    deposit_refund_amount   NUMERIC(15, 2) NOT NULL DEFAULT 0,
    termination_pdf_key     VARCHAR(500),
    version                 BIGINT         NOT NULL DEFAULT 0,
    created_at              TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at              TIMESTAMPTZ    NOT NULL DEFAULT NOW(),

    CONSTRAINT uq_contracts_code UNIQUE (contract_code),
    CONSTRAINT chk_contracts_status CHECK (
        status IN ('DRAFT', 'PENDING_SIGNATURES', 'ACTIVE', 'EXPIRED', 'TERMINATED', 'CANCELLED')
    ),
    CONSTRAINT chk_contracts_dates CHECK (end_date > start_date),
    CONSTRAINT chk_contracts_monthly_rent CHECK (monthly_rent >= 0),
    CONSTRAINT chk_contracts_deposit_amount CHECK (deposit_amount >= 0),
    CONSTRAINT chk_contracts_hold_deducted CHECK (hold_deposit_deducted >= 0),
    CONSTRAINT chk_contracts_payment_day CHECK (payment_day BETWEEN 1 AND 28)
);

CREATE INDEX idx_contracts_building_status ON contracts (building_id, status);
CREATE INDEX idx_contracts_room_status ON contracts (room_id, status);
CREATE INDEX idx_contracts_tenant_status ON contracts (tenant_user_id, status);
CREATE INDEX idx_contracts_end_date_active ON contracts (end_date) WHERE status = 'ACTIVE';

-- ----------------------------------------------------------------------------
-- 8. CONTRACT_MEMBERS (Occupants & ID Card KYC)
-- ----------------------------------------------------------------------------
CREATE TABLE contract_members (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    contract_id       UUID         NOT NULL REFERENCES contracts (id) ON DELETE CASCADE,
    full_name         VARCHAR(150) NOT NULL,
    phone             VARCHAR(20),
    identity_number   VARCHAR(20),
    date_of_birth     DATE,
    is_primary_tenant BOOLEAN      NOT NULL DEFAULT FALSE,
    id_card_front_key VARCHAR(500),
    id_card_back_key  VARCHAR(500),
    move_in_date      DATE         NOT NULL,
    move_out_date     DATE,
    is_active         BOOLEAN      NOT NULL DEFAULT TRUE,
    created_at        TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ  NOT NULL DEFAULT NOW(),

    CONSTRAINT chk_contract_members_dates CHECK (move_out_date IS NULL OR move_out_date >= move_in_date)
);

CREATE INDEX idx_contract_members_contract_active ON contract_members (contract_id, is_active);

-- ----------------------------------------------------------------------------
-- 9. SERVICE_CONFIGS (Flexible Pricing Models per Building)
-- ----------------------------------------------------------------------------
CREATE TABLE service_configs (
    id            UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    building_id   UUID           NOT NULL REFERENCES buildings (id) ON DELETE CASCADE,
    service_type  VARCHAR(30)    NOT NULL,
    name          VARCHAR(150)   NOT NULL,
    pricing_model VARCHAR(30)    NOT NULL,
    unit_price    NUMERIC(15, 2) NOT NULL DEFAULT 0,
    unit_label    VARCHAR(30)    NOT NULL,
    tier_rules    JSONB,
    is_mandatory  BOOLEAN        NOT NULL DEFAULT TRUE,
    is_active     BOOLEAN        NOT NULL DEFAULT TRUE,
    created_at    TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at    TIMESTAMPTZ    NOT NULL DEFAULT NOW(),

    CONSTRAINT chk_service_configs_type CHECK (
        service_type IN ('ELECTRICITY', 'WATER', 'INTERNET', 'PARKING', 'TRASH', 'MANAGEMENT', 'OTHER')
    ),
    CONSTRAINT chk_service_configs_pricing_model CHECK (
        pricing_model IN ('METER', 'TIERED', 'PER_PERSON', 'FIXED_ROOM', 'PRORATED_RENT')
    ),
    CONSTRAINT chk_service_configs_unit_price CHECK (unit_price >= 0)
);

CREATE INDEX idx_service_configs_building_active ON service_configs (building_id, is_active);

-- ----------------------------------------------------------------------------
-- 10. METER_READINGS (Monthly Utility Readings with Mandatory Photo)
-- ----------------------------------------------------------------------------
CREATE TABLE meter_readings (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    building_id       UUID           NOT NULL REFERENCES buildings (id) ON DELETE CASCADE,
    room_id           UUID           NOT NULL REFERENCES rooms (id) ON DELETE CASCADE,
    service_config_id UUID           NOT NULL REFERENCES service_configs (id) ON DELETE RESTRICT,
    billing_month     VARCHAR(7)     NOT NULL,
    previous_index    NUMERIC(12, 2) NOT NULL,
    current_index     NUMERIC(12, 2) NOT NULL,
    usage_amount      NUMERIC(12, 2) NOT NULL,
    photo_key         VARCHAR(500)   NOT NULL,
    recorded_by       UUID           NOT NULL REFERENCES users (id) ON DELETE RESTRICT,
    recorded_at       TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    notes             TEXT,
    created_at        TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ    NOT NULL DEFAULT NOW(),

    CONSTRAINT uq_meter_readings_room_service_month UNIQUE (room_id, service_config_id, billing_month),
    CONSTRAINT chk_meter_readings_month_fmt CHECK (billing_month ~ '^[0-9]{4}-(0[1-9]|1[0-2])$'),
    CONSTRAINT chk_meter_readings_non_negative CHECK (previous_index >= 0 AND current_index >= 0 AND usage_amount >= 0),
    CONSTRAINT chk_meter_readings_increasing CHECK (current_index >= previous_index)
);

CREATE INDEX idx_meter_readings_building_month ON meter_readings (building_id, billing_month);

-- ----------------------------------------------------------------------------
-- 11. INVOICES (Optimistic Locking via version)
-- ----------------------------------------------------------------------------
CREATE TABLE invoices (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    invoice_code      VARCHAR(50)    NOT NULL,
    building_id       UUID           NOT NULL REFERENCES buildings (id) ON DELETE RESTRICT,
    room_id           UUID           NOT NULL REFERENCES rooms (id) ON DELETE RESTRICT,
    contract_id       UUID           NOT NULL REFERENCES contracts (id) ON DELETE RESTRICT,
    tenant_user_id    UUID           NOT NULL REFERENCES users (id) ON DELETE RESTRICT,
    billing_month     VARCHAR(7)     NOT NULL,
    issue_date        DATE           NOT NULL,
    due_date          DATE           NOT NULL,
    subtotal_amount   NUMERIC(15, 2) NOT NULL DEFAULT 0,
    adjustment_amount NUMERIC(15, 2) NOT NULL DEFAULT 0,
    total_amount      NUMERIC(15, 2) NOT NULL DEFAULT 0,
    paid_amount       NUMERIC(15, 2) NOT NULL DEFAULT 0,
    status            VARCHAR(20)    NOT NULL DEFAULT 'DRAFT',
    pdf_key           VARCHAR(500),
    vietqr_content    TEXT,
    notes             TEXT,
    issued_at         TIMESTAMPTZ,
    paid_at           TIMESTAMPTZ,
    version           BIGINT         NOT NULL DEFAULT 0,
    created_at        TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ    NOT NULL DEFAULT NOW(),

    CONSTRAINT uq_invoices_code UNIQUE (invoice_code),
    CONSTRAINT uq_invoices_contract_month UNIQUE (contract_id, billing_month),
    CONSTRAINT chk_invoices_month_fmt CHECK (billing_month ~ '^[0-9]{4}-(0[1-9]|1[0-2])$'),
    CONSTRAINT chk_invoices_dates CHECK (due_date >= issue_date),
    CONSTRAINT chk_invoices_amounts CHECK (total_amount >= 0 AND paid_amount >= 0),
    CONSTRAINT chk_invoices_status CHECK (
        status IN ('DRAFT', 'ISSUED', 'PARTIALLY_PAID', 'PAID', 'OVERDUE', 'VOID')
    )
);

CREATE INDEX idx_invoices_building_month_status ON invoices (building_id, billing_month, status);
CREATE INDEX idx_invoices_tenant_status ON invoices (tenant_user_id, status);
CREATE INDEX idx_invoices_due_date_unpaid ON invoices (due_date)
    WHERE status IN ('ISSUED', 'PARTIALLY_PAID', 'OVERDUE');

-- ----------------------------------------------------------------------------
-- 12. INVOICE_ITEMS (Price Snapshot Pattern)
-- ----------------------------------------------------------------------------
CREATE TABLE invoice_items (
    id                  UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    invoice_id          UUID           NOT NULL REFERENCES invoices (id) ON DELETE CASCADE,
    item_type           VARCHAR(30)    NOT NULL,
    description         VARCHAR(255)   NOT NULL,
    quantity            NUMERIC(12, 2) NOT NULL DEFAULT 1,
    unit_label          VARCHAR(30),
    unit_price_snapshot NUMERIC(15, 2) NOT NULL,
    amount              NUMERIC(15, 2) NOT NULL,
    meter_reading_id    UUID           REFERENCES meter_readings (id) ON DELETE SET NULL,
    metadata            JSONB,
    created_at          TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at          TIMESTAMPTZ    NOT NULL DEFAULT NOW(),

    CONSTRAINT chk_invoice_items_type CHECK (
        item_type IN ('RENT', 'PRORATED_RENT', 'ELECTRICITY', 'WATER', 'SERVICE', 'ADJUSTMENT', 'DEPOSIT')
    ),
    CONSTRAINT chk_invoice_items_quantity CHECK (quantity >= 0)
);

CREATE INDEX idx_invoice_items_invoice_id ON invoice_items (invoice_id);

-- ----------------------------------------------------------------------------
-- 13. PAYMENT_TRANSACTIONS
-- ----------------------------------------------------------------------------
CREATE TABLE payment_transactions (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    invoice_id      UUID           NOT NULL REFERENCES invoices (id) ON DELETE RESTRICT,
    building_id     UUID           NOT NULL REFERENCES buildings (id) ON DELETE RESTRICT,
    amount          NUMERIC(15, 2) NOT NULL,
    payment_method  VARCHAR(30)    NOT NULL,
    transaction_ref VARCHAR(150),
    paid_at         TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    recorded_by     UUID           NOT NULL REFERENCES users (id) ON DELETE RESTRICT,
    proof_image_key VARCHAR(500),
    notes           TEXT,
    created_at      TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at      TIMESTAMPTZ    NOT NULL DEFAULT NOW(),

    CONSTRAINT chk_payment_transactions_amount CHECK (amount > 0),
    CONSTRAINT chk_payment_transactions_method CHECK (
        payment_method IN ('BANK_TRANSFER', 'VIETQR', 'CASH', 'MOMO', 'OTHER')
    )
);

CREATE INDEX idx_payment_transactions_invoice_id ON payment_transactions (invoice_id);
CREATE INDEX idx_payment_transactions_building_paid_at ON payment_transactions (building_id, paid_at);

-- ----------------------------------------------------------------------------
-- 14. BUILDING_EXPENSES (Operating Costs for Net Profit Reporting)
-- ----------------------------------------------------------------------------
CREATE TABLE building_expenses (
    id                UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    building_id       UUID           NOT NULL REFERENCES buildings (id) ON DELETE CASCADE,
    room_id           UUID           REFERENCES rooms (id) ON DELETE SET NULL,
    category          VARCHAR(30)    NOT NULL,
    title             VARCHAR(255)   NOT NULL,
    amount            NUMERIC(15, 2) NOT NULL,
    expense_date      DATE           NOT NULL,
    receipt_image_key VARCHAR(500),
    recorded_by       UUID           NOT NULL REFERENCES users (id) ON DELETE RESTRICT,
    notes             TEXT,
    created_at        TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at        TIMESTAMPTZ    NOT NULL DEFAULT NOW(),

    CONSTRAINT chk_building_expenses_category CHECK (
        category IN (
            'ELECTRICITY_MAIN', 'WATER_MAIN', 'INTERNET_MAIN',
            'REPAIR', 'MAINTENANCE', 'CLEANING', 'STAFF_SALARY', 'TAX_FEE', 'OTHER'
        )
    ),
    CONSTRAINT chk_building_expenses_amount CHECK (amount > 0)
);

CREATE INDEX idx_building_expenses_building_date ON building_expenses (building_id, expense_date);

-- ----------------------------------------------------------------------------
-- 15. MAINTENANCE_TICKETS
-- ----------------------------------------------------------------------------
CREATE TABLE maintenance_tickets (
    id               UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    building_id      UUID           NOT NULL REFERENCES buildings (id) ON DELETE CASCADE,
    room_id          UUID           NOT NULL REFERENCES rooms (id) ON DELETE CASCADE,
    contract_id      UUID           REFERENCES contracts (id) ON DELETE SET NULL,
    reported_by      UUID           NOT NULL REFERENCES users (id) ON DELETE RESTRICT,
    assigned_to      UUID           REFERENCES users (id) ON DELETE SET NULL,
    title            VARCHAR(255)   NOT NULL,
    description      TEXT           NOT NULL,
    category         VARCHAR(30)    NOT NULL DEFAULT 'OTHER',
    priority         VARCHAR(20)    NOT NULL DEFAULT 'MEDIUM',
    status           VARCHAR(20)    NOT NULL DEFAULT 'OPEN',
    photos           JSONB          NOT NULL DEFAULT '[]'::jsonb,
    resolution_notes TEXT,
    resolved_at      TIMESTAMPTZ,
    estimated_cost   NUMERIC(15, 2) NOT NULL DEFAULT 0,
    actual_cost      NUMERIC(15, 2) NOT NULL DEFAULT 0,
    created_at       TIMESTAMPTZ    NOT NULL DEFAULT NOW(),
    updated_at       TIMESTAMPTZ    NOT NULL DEFAULT NOW(),

    CONSTRAINT chk_maintenance_tickets_category CHECK (
        category IN ('ELECTRICAL', 'PLUMBING', 'APPLIANCE', 'STRUCTURAL', 'INTERNET', 'OTHER')
    ),
    CONSTRAINT chk_maintenance_tickets_priority CHECK (priority IN ('LOW', 'MEDIUM', 'HIGH', 'URGENT')),
    CONSTRAINT chk_maintenance_tickets_status CHECK (
        status IN ('OPEN', 'IN_PROGRESS', 'RESOLVED', 'CLOSED', 'CANCELLED')
    ),
    CONSTRAINT chk_maintenance_tickets_costs CHECK (estimated_cost >= 0 AND actual_cost >= 0)
);

CREATE INDEX idx_maintenance_tickets_building_status ON maintenance_tickets (building_id, status);
CREATE INDEX idx_maintenance_tickets_reported_by ON maintenance_tickets (reported_by, status);

-- ----------------------------------------------------------------------------
-- 16. IN_APP_NOTIFICATIONS
-- ----------------------------------------------------------------------------
CREATE TABLE in_app_notifications (
    id             UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    user_id        UUID         NOT NULL REFERENCES users (id) ON DELETE CASCADE,
    type           VARCHAR(40)  NOT NULL,
    title          VARCHAR(255) NOT NULL,
    content        TEXT         NOT NULL,
    reference_type VARCHAR(50),
    reference_id   UUID,
    is_read        BOOLEAN      NOT NULL DEFAULT FALSE,
    read_at        TIMESTAMPTZ,
    created_at     TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
    updated_at     TIMESTAMPTZ  NOT NULL DEFAULT NOW(),

    CONSTRAINT chk_notifications_type CHECK (
        type IN (
            'INVOICE_ISSUED', 'PAYMENT_RECEIVED', 'PAYMENT_REMINDER',
            'CONTRACT_SIGNED', 'CONTRACT_EXPIRING', 'BOOKING_CREATED',
            'BOOKING_CONFIRMED', 'MAINTENANCE_UPDATED', 'SYSTEM'
        )
    )
);

CREATE INDEX idx_notifications_user_unread ON in_app_notifications (user_id, is_read, created_at DESC);
