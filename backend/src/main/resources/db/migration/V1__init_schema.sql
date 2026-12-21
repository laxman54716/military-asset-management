-- ============================================================================
-- Military Asset Management System - Initial Schema (V1)
-- ============================================================================

CREATE TABLE IF NOT EXISTS bases (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    base_code VARCHAR(30) NOT NULL UNIQUE,
    base_name VARCHAR(150) NOT NULL,
    location VARCHAR(200) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(150) NOT NULL,
    email VARCHAR(150) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    role VARCHAR(30) NOT NULL,
    base_id BIGINT NULL,
    active BOOLEAN NOT NULL DEFAULT TRUE,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_users_base FOREIGN KEY (base_id) REFERENCES bases(id) ON DELETE SET NULL,
    CONSTRAINT chk_users_role CHECK (role IN ('ADMIN', 'BASE_COMMANDER', 'LOGISTICS_OFFICER'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS equipment_types (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    equipment_code VARCHAR(50) NOT NULL UNIQUE,
    equipment_name VARCHAR(150) NOT NULL,
    category VARCHAR(80) NOT NULL,
    description TEXT,
    unit_of_measure VARCHAR(40) NOT NULL DEFAULT 'Units',
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS inventory_balances (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    base_id BIGINT NOT NULL,
    equipment_type_id BIGINT NOT NULL,
    opening_balance INT NOT NULL DEFAULT 0,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT uq_inventory_base_equip UNIQUE (base_id, equipment_type_id),
    CONSTRAINT fk_inv_base FOREIGN KEY (base_id) REFERENCES bases(id) ON DELETE CASCADE,
    CONSTRAINT fk_inv_equip FOREIGN KEY (equipment_type_id) REFERENCES equipment_types(id) ON DELETE CASCADE,
    CONSTRAINT chk_inv_opening CHECK (opening_balance >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS purchases (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    purchase_reference VARCHAR(60) NOT NULL UNIQUE,
    base_id BIGINT NOT NULL,
    equipment_type_id BIGINT NOT NULL,
    quantity INT NOT NULL,
    purchase_date DATE NOT NULL,
    supplier_name VARCHAR(150) NOT NULL,
    remarks TEXT,
    created_by BIGINT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_purchase_base FOREIGN KEY (base_id) REFERENCES bases(id),
    CONSTRAINT fk_purchase_equip FOREIGN KEY (equipment_type_id) REFERENCES equipment_types(id),
    CONSTRAINT fk_purchase_user FOREIGN KEY (created_by) REFERENCES users(id),
    CONSTRAINT chk_purchase_qty CHECK (quantity > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS transfers (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    transfer_reference VARCHAR(60) NOT NULL UNIQUE,
    source_base_id BIGINT NOT NULL,
    destination_base_id BIGINT NOT NULL,
    equipment_type_id BIGINT NOT NULL,
    quantity INT NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    remarks TEXT,
    initiated_by BIGINT NOT NULL,
    approved_by BIGINT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_transfer_src FOREIGN KEY (source_base_id) REFERENCES bases(id),
    CONSTRAINT fk_transfer_dst FOREIGN KEY (destination_base_id) REFERENCES bases(id),
    CONSTRAINT fk_transfer_equip FOREIGN KEY (equipment_type_id) REFERENCES equipment_types(id),
    CONSTRAINT fk_transfer_init_user FOREIGN KEY (initiated_by) REFERENCES users(id),
    CONSTRAINT fk_transfer_appr_user FOREIGN KEY (approved_by) REFERENCES users(id),
    CONSTRAINT chk_transfer_qty CHECK (quantity > 0),
    CONSTRAINT chk_transfer_bases CHECK (source_base_id <> destination_base_id),
    CONSTRAINT chk_transfer_status CHECK (status IN ('PENDING', 'APPROVED', 'COMPLETED', 'CANCELLED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS assignments (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    assignment_reference VARCHAR(60) NOT NULL UNIQUE,
    base_id BIGINT NOT NULL,
    equipment_type_id BIGINT NOT NULL,
    personnel_name VARCHAR(150) NOT NULL,
    quantity INT NOT NULL,
    assignment_date DATE NOT NULL,
    return_date DATE NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ASSIGNED',
    assigned_by BIGINT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_assign_base FOREIGN KEY (base_id) REFERENCES bases(id),
    CONSTRAINT fk_assign_equip FOREIGN KEY (equipment_type_id) REFERENCES equipment_types(id),
    CONSTRAINT fk_assign_user FOREIGN KEY (assigned_by) REFERENCES users(id),
    CONSTRAINT chk_assign_qty CHECK (quantity > 0),
    CONSTRAINT chk_assign_status CHECK (status IN ('ASSIGNED', 'RETURNED'))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS expenditures (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    expenditure_reference VARCHAR(60) NOT NULL UNIQUE,
    base_id BIGINT NOT NULL,
    equipment_type_id BIGINT NOT NULL,
    quantity INT NOT NULL,
    expenditure_date DATE NOT NULL,
    reason VARCHAR(255) NOT NULL,
    recorded_by BIGINT NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_exp_base FOREIGN KEY (base_id) REFERENCES bases(id),
    CONSTRAINT fk_exp_equip FOREIGN KEY (equipment_type_id) REFERENCES equipment_types(id),
    CONSTRAINT fk_exp_user FOREIGN KEY (recorded_by) REFERENCES users(id),
    CONSTRAINT chk_exp_qty CHECK (quantity > 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS audit_logs (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NULL,
    action VARCHAR(80) NOT NULL,
    entity_type VARCHAR(80) NOT NULL,
    entity_id BIGINT NULL,
    base_id BIGINT NULL,
    old_values TEXT,
    new_values TEXT,
    description VARCHAR(500),
    ip_address VARCHAR(64),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT fk_audit_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE SET NULL,
    CONSTRAINT fk_audit_base FOREIGN KEY (base_id) REFERENCES bases(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- Performance Indexes
CREATE INDEX idx_users_email ON users(email);
CREATE INDEX idx_users_base ON users(base_id);
CREATE INDEX idx_purchases_base_date ON purchases(base_id, purchase_date);
CREATE INDEX idx_purchases_equip ON purchases(equipment_type_id);
CREATE INDEX idx_transfers_src_status ON transfers(source_base_id, status);
CREATE INDEX idx_transfers_dst_status ON transfers(destination_base_id, status);
CREATE INDEX idx_transfers_equip ON transfers(equipment_type_id);
CREATE INDEX idx_assignments_base_status ON assignments(base_id, status);
CREATE INDEX idx_expenditures_base_date ON expenditures(base_id, expenditure_date);
CREATE INDEX idx_audit_created ON audit_logs(created_at);
CREATE INDEX idx_audit_base ON audit_logs(base_id);
