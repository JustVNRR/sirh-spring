-- Flyway V1: Organization Module Schema (sirh_organization) — MariaDB 11

CREATE TABLE IF NOT EXISTS sirh_organization.companies (
    id CHAR(36) NOT NULL,
    name VARCHAR(150) NOT NULL,
    slug VARCHAR(160) NOT NULL,
    siret VARCHAR(14) NOT NULL,
    collective_agreement VARCHAR(120) NOT NULL DEFAULT 'Syntec',
    address VARCHAR(255) NULL,
    postal_code VARCHAR(20) NULL,
    city VARCHAR(100) NULL,
    country VARCHAR(100) NOT NULL DEFAULT 'France',
    active BIT(1) NOT NULL DEFAULT b'1',
    created_at_utc DATETIME(6) NOT NULL,
    created_by VARCHAR(150) NOT NULL,
    updated_at_utc DATETIME(6) NOT NULL,
    updated_by VARCHAR(150) NOT NULL,
    row_version BIGINT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    CONSTRAINT uq_companies_siret UNIQUE (siret),
    CONSTRAINT uq_companies_slug UNIQUE (slug),
    INDEX idx_companies_active (active)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS sirh_organization.locations (
    id CHAR(36) NOT NULL,
    company_id CHAR(36) NOT NULL,
    name VARCHAR(150) NOT NULL,
    slug VARCHAR(160) NOT NULL,
    address VARCHAR(255) NULL,
    postal_code VARCHAR(20) NULL,
    city VARCHAR(100) NULL,
    country VARCHAR(100) NOT NULL DEFAULT 'France',
    color_code CHAR(7) NOT NULL DEFAULT '#2563EB',
    published BIT(1) NOT NULL DEFAULT b'1',
    created_at_utc DATETIME(6) NOT NULL,
    created_by VARCHAR(150) NOT NULL,
    updated_at_utc DATETIME(6) NOT NULL,
    updated_by VARCHAR(150) NOT NULL,
    row_version BIGINT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    CONSTRAINT uq_locations_slug UNIQUE (slug),
    CONSTRAINT fk_locations_company FOREIGN KEY (company_id)
        REFERENCES sirh_organization.companies (id) ON DELETE RESTRICT,
    INDEX idx_locations_company_published (company_id, published)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE IF NOT EXISTS sirh_organization.contract_types (
    id CHAR(36) NOT NULL,
    code VARCHAR(50) NOT NULL,
    label VARCHAR(120) NOT NULL,
    is_system BIT(1) NOT NULL DEFAULT b'0',
    active BIT(1) NOT NULL DEFAULT b'1',
    created_at_utc DATETIME(6) NOT NULL,
    created_by VARCHAR(150) NOT NULL,
    updated_at_utc DATETIME(6) NOT NULL,
    updated_by VARCHAR(150) NOT NULL,
    row_version BIGINT NOT NULL DEFAULT 0,
    PRIMARY KEY (id),
    CONSTRAINT uq_contract_types_code UNIQUE (code),
    INDEX idx_contract_types_active (active)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
