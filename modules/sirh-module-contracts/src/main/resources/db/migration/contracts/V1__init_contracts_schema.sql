-- Schema: sirh_contracts (Module Contracts — Sprint 2)

CREATE TABLE IF NOT EXISTS contract_models (
    id CHAR(36) NOT NULL,
    company_id CHAR(36) NOT NULL,
    contract_type_id CHAR(36) NOT NULL,
    name VARCHAR(150) NOT NULL,
    slug VARCHAR(160) NOT NULL,
    description VARCHAR(500) NULL,
    template_content MEDIUMTEXT NOT NULL,
    active TINYINT(1) NOT NULL DEFAULT 1,
    created_at_utc DATETIME(6) NOT NULL,
    created_by VARCHAR(100) NOT NULL,
    updated_at_utc DATETIME(6) NOT NULL,
    updated_by VARCHAR(100) NOT NULL,
    row_version BIGINT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_contract_models_slug (slug),
    INDEX idx_contract_models_company (company_id),
    INDEX idx_contract_models_type (contract_type_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS employment_contracts (
    id CHAR(36) NOT NULL,
    position_id CHAR(36) NOT NULL,
    employee_id CHAR(36) NOT NULL,
    contract_type_id CHAR(36) NOT NULL,
    contract_model_id CHAR(36) NULL,
    title VARCHAR(200) NOT NULL,
    status VARCHAR(30) NOT NULL,
    signed_at DATE NULL,
    storage_key VARCHAR(500) NOT NULL,
    original_file_name VARCHAR(255) NOT NULL,
    content_type VARCHAR(100) NOT NULL,
    size_bytes BIGINT NOT NULL,
    sha256_hash CHAR(64) NOT NULL,
    generated TINYINT(1) NOT NULL DEFAULT 0,
    created_at_utc DATETIME(6) NOT NULL,
    created_by VARCHAR(100) NOT NULL,
    updated_at_utc DATETIME(6) NOT NULL,
    updated_by VARCHAR(100) NOT NULL,
    row_version BIGINT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_employment_contracts_position (position_id),
    INDEX idx_employment_contracts_employee (employee_id),
    INDEX idx_employment_contracts_status (status),
    CONSTRAINT fk_employment_contracts_model
        FOREIGN KEY (contract_model_id) REFERENCES contract_models (id)
        ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS job_sheets (
    id CHAR(36) NOT NULL,
    position_id CHAR(36) NOT NULL,
    employee_id CHAR(36) NOT NULL,
    title VARCHAR(200) NOT NULL,
    summary VARCHAR(1000) NULL,
    storage_key VARCHAR(500) NOT NULL,
    original_file_name VARCHAR(255) NOT NULL,
    content_type VARCHAR(100) NOT NULL,
    size_bytes BIGINT NOT NULL,
    sha256_hash CHAR(64) NOT NULL,
    created_at_utc DATETIME(6) NOT NULL,
    created_by VARCHAR(100) NOT NULL,
    updated_at_utc DATETIME(6) NOT NULL,
    updated_by VARCHAR(100) NOT NULL,
    row_version BIGINT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE KEY uk_job_sheets_position (position_id),
    INDEX idx_job_sheets_employee (employee_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
