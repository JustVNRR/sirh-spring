-- Schema: sirh_hr (Module Human Resources — Sprint 1)

CREATE TABLE IF NOT EXISTS employees (
    id CHAR(36) NOT NULL,
    user_id CHAR(36) NOT NULL,
    company_id CHAR(36) NOT NULL,
    first_name VARCHAR(100) NOT NULL,
    last_name VARCHAR(100) NOT NULL,
    slug VARCHAR(160) NOT NULL,
    professional_email VARCHAR(255) NOT NULL,
    personal_email VARCHAR(255) NULL,
    personal_phone VARCHAR(30) NULL,
    address VARCHAR(255) NULL,
    birth_date DATE NULL,
    national_id VARCHAR(512) NULL,
    active TINYINT(1) NOT NULL DEFAULT 1,
    created_at_utc DATETIME(6) NOT NULL,
    created_by VARCHAR(100) NOT NULL,
    updated_at_utc DATETIME(6) NOT NULL,
    updated_by VARCHAR(100) NOT NULL,
    row_version BIGINT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_employees_user_id (user_id),
    UNIQUE KEY uk_employees_slug (slug),
    UNIQUE KEY uk_employees_pro_email (professional_email),
    INDEX idx_employees_company_id (company_id),
    INDEX idx_employees_active (active)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS emergency_contacts (
    id CHAR(36) NOT NULL,
    employee_id CHAR(36) NOT NULL,
    first_name VARCHAR(512) NOT NULL,
    last_name VARCHAR(512) NOT NULL,
    relationship VARCHAR(512) NOT NULL,
    phone_number VARCHAR(512) NOT NULL,
    secondary_phone VARCHAR(512) NULL,
    email VARCHAR(512) NULL,
    created_at_utc DATETIME(6) NOT NULL,
    created_by VARCHAR(100) NOT NULL,
    updated_at_utc DATETIME(6) NOT NULL,
    updated_by VARCHAR(100) NOT NULL,
    row_version BIGINT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    INDEX idx_emergency_contacts_employee_id (employee_id),
    CONSTRAINT fk_emergency_contacts_employee
        FOREIGN KEY (employee_id) REFERENCES employees (id)
        ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS positions (
    id CHAR(36) NOT NULL,
    employee_id CHAR(36) NOT NULL,
    company_id CHAR(36) NOT NULL,
    location_id CHAR(36) NOT NULL,
    contract_type_id CHAR(36) NOT NULL,
    manager_id CHAR(36) NULL,
    job_title VARCHAR(120) NOT NULL,
    department VARCHAR(100) NOT NULL,
    slug VARCHAR(160) NOT NULL,
    start_at DATE NOT NULL,
    end_at DATE NULL,
    annual_gross_salary DECIMAL(12, 2) NULL,
    created_at_utc DATETIME(6) NOT NULL,
    created_by VARCHAR(100) NOT NULL,
    updated_at_utc DATETIME(6) NOT NULL,
    updated_by VARCHAR(100) NOT NULL,
    row_version BIGINT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_positions_slug (slug),
    INDEX idx_positions_employee_dates (employee_id, start_at, end_at),
    INDEX idx_positions_manager_id (manager_id),
    INDEX idx_positions_location_id (location_id),
    INDEX idx_positions_contract_type_id (contract_type_id),
    CONSTRAINT fk_positions_employee
        FOREIGN KEY (employee_id) REFERENCES employees (id)
        ON DELETE RESTRICT,
    CONSTRAINT fk_positions_manager
        FOREIGN KEY (manager_id) REFERENCES employees (id)
        ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
