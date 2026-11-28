-- Schema: sirh_hr (Module Human Resources — Sprint 2: Employee Documents + RQTH & Resident Permit Details)

CREATE TABLE IF NOT EXISTS employee_documents (
    id CHAR(36) NOT NULL,
    employee_id CHAR(36) NOT NULL,
    category VARCHAR(40) NOT NULL,
    document_type VARCHAR(50) NOT NULL,
    title VARCHAR(200) NOT NULL,
    description VARCHAR(500) NULL,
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
    INDEX idx_emp_docs_employee (employee_id),
    INDEX idx_emp_docs_category (category),
    INDEX idx_emp_docs_type (document_type),
    CONSTRAINT fk_emp_docs_employee
        FOREIGN KEY (employee_id) REFERENCES employees (id)
        ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS rqth_certificate_details (
    employee_document_id CHAR(36) NOT NULL,
    expiry_date DATE NOT NULL,
    workplace_accommodation VARCHAR(1000) NULL,
    expiry_reminder_30_sent_at DATETIME(6) NULL,
    expiry_reminder_7_sent_at DATETIME(6) NULL,
    PRIMARY KEY (employee_document_id),
    INDEX idx_rqth_expiry (expiry_date),
    CONSTRAINT fk_rqth_document
        FOREIGN KEY (employee_document_id) REFERENCES employee_documents (id)
        ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS resident_permit_details (
    employee_document_id CHAR(36) NOT NULL,
    permit_number VARCHAR(512) NOT NULL,
    expiry_date DATE NOT NULL,
    expiry_reminder_30_sent_at DATETIME(6) NULL,
    expiry_reminder_7_sent_at DATETIME(6) NULL,
    PRIMARY KEY (employee_document_id),
    INDEX idx_resident_permit_expiry (expiry_date),
    CONSTRAINT fk_resident_permit_document
        FOREIGN KEY (employee_document_id) REFERENCES employee_documents (id)
        ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
