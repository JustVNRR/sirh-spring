-- SIRH Module Notifications — Configurable policies, dynamic reminder dispatches, and email-only visibility
ALTER TABLE notifications
    ADD COLUMN is_visible_in_app BOOLEAN NOT NULL DEFAULT TRUE AFTER read_at_utc,
    ADD INDEX idx_notif_recipient_visible_read_created (recipient_employee_id, is_visible_in_app, is_read, created_at_utc);

CREATE TABLE notification_policies (
    id CHAR(36) NOT NULL,
    event_type VARCHAR(100) NOT NULL,
    category VARCHAR(50) NOT NULL,
    display_name VARCHAR(200) NOT NULL,
    is_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    in_app_enabled BOOLEAN NOT NULL DEFAULT TRUE,
    email_enabled BOOLEAN NOT NULL DEFAULT FALSE,
    lead_days_csv VARCHAR(200) NOT NULL DEFAULT '',
    notify_subject_employee BOOLEAN NOT NULL DEFAULT TRUE,
    target_role_codes_csv VARCHAR(500) NOT NULL DEFAULT '',
    supports_lead_days BOOLEAN NOT NULL DEFAULT FALSE,
    supports_target_roles BOOLEAN NOT NULL DEFAULT TRUE,
    created_at_utc DATETIME(6) NOT NULL,
    created_by VARCHAR(150) NOT NULL,
    updated_at_utc DATETIME(6) NOT NULL,
    updated_by VARCHAR(150) NOT NULL,
    row_version BIGINT NOT NULL DEFAULT 0,
    CONSTRAINT pk_notification_policies PRIMARY KEY (id),
    CONSTRAINT uq_notification_policies_event_type UNIQUE (event_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE TABLE reminder_dispatches (
    id CHAR(36) NOT NULL,
    event_type VARCHAR(100) NOT NULL,
    reference_entity VARCHAR(100) NOT NULL,
    reference_id CHAR(36) NOT NULL,
    threshold_days INT NOT NULL,
    target_date_utc DATETIME(6) NOT NULL,
    dispatched_at_utc DATETIME(6) NOT NULL,
    CONSTRAINT pk_reminder_dispatches PRIMARY KEY (id),
    CONSTRAINT uq_reminder_dispatches_key UNIQUE (event_type, reference_entity, reference_id, threshold_days, target_date_utc),
    INDEX idx_reminder_dispatches_lookup (event_type, reference_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
