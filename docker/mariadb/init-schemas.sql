-- SIRH Modular Monolith — Isolated MariaDB 11 Schemas (ADR-06)
-- Executed automatically on first MariaDB container startup.

CREATE DATABASE IF NOT EXISTS `sirh_identity`
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

CREATE DATABASE IF NOT EXISTS `sirh_organization`
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

CREATE DATABASE IF NOT EXISTS `sirh_hr`
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

CREATE DATABASE IF NOT EXISTS `sirh_contracts`
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

CREATE DATABASE IF NOT EXISTS `sirh_health`
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

CREATE DATABASE IF NOT EXISTS `sirh_notifications`
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

CREATE DATABASE IF NOT EXISTS `sirh_internal_life`
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

GRANT ALL PRIVILEGES ON `sirh_identity`.* TO 'sirh_app'@'%';
GRANT ALL PRIVILEGES ON `sirh_organization`.* TO 'sirh_app'@'%';
GRANT ALL PRIVILEGES ON `sirh_hr`.* TO 'sirh_app'@'%';
GRANT ALL PRIVILEGES ON `sirh_contracts`.* TO 'sirh_app'@'%';
GRANT ALL PRIVILEGES ON `sirh_health`.* TO 'sirh_app'@'%';
GRANT ALL PRIVILEGES ON `sirh_notifications`.* TO 'sirh_app'@'%';
GRANT ALL PRIVILEGES ON `sirh_internal_life`.* TO 'sirh_app'@'%';

FLUSH PRIVILEGES;
