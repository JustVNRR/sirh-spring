package com.sirh.modules.identity.domain;

import java.util.List;

/**
 * Exhaustive catalog of business permissions across all 6 SIRH modules (ADR-03).
 * No frontend routes or UI icons are stored in the database.
 */
public final class PermissionCode {

    public record Definition(String code, String module, String description) {}

    // Identity
    public static final String ROLES_READ = "roles:read";
    public static final String ROLES_MANAGE_PERMISSIONS = "roles:manage-permissions";

    // Organization
    public static final String COMPANIES_READ = "companies:read";
    public static final String COMPANIES_WRITE = "companies:write";
    public static final String LOCATIONS_READ = "locations:read";
    public static final String LOCATIONS_WRITE = "locations:write";
    public static final String CONTRACT_TYPES_READ = "contract-types:read";
    public static final String CONTRACT_TYPES_WRITE = "contract-types:write";

    // HumanResources
    public static final String EMPLOYEES_READ_SELF = "employees:read:self";
    public static final String EMPLOYEES_READ_TEAM = "employees:read:team";
    public static final String EMPLOYEES_READ_ALL = "employees:read:all";
    public static final String EMPLOYEES_WRITE = "employees:write";
    public static final String EMPLOYEES_MANAGE_PRIVILEGED = "employees:manage-privileged";
    public static final String POSITIONS_READ_SELF = "positions:read:self";
    public static final String POSITIONS_READ_TEAM = "positions:read:team";
    public static final String POSITIONS_READ_ALL = "positions:read:all";
    public static final String POSITIONS_WRITE = "positions:write";
    public static final String EMERGENCY_CONTACTS_READ_SELF = "emergency-contacts:read:self";
    public static final String EMERGENCY_CONTACTS_READ_ALL = "emergency-contacts:read:all";
    public static final String EMERGENCY_CONTACTS_WRITE_SELF = "emergency-contacts:write:self";
    public static final String EMERGENCY_CONTACTS_WRITE_ALL = "emergency-contacts:write:all";
    public static final String EMPLOYEE_DOCS_READ_SELF = "employee-docs:read:self";
    public static final String EMPLOYEE_DOCS_READ_TEAM = "employee-docs:read:team";
    public static final String EMPLOYEE_DOCS_READ_ALL = "employee-docs:read:all";
    public static final String EMPLOYEE_DOCS_READ_SENSITIVE = "employee-docs:read:sensitive";
    public static final String EMPLOYEE_DOCS_WRITE_SELF = "employee-docs:write:self";
    public static final String EMPLOYEE_DOCS_WRITE_ALL = "employee-docs:write:all";

    // Contracts
    public static final String CONTRACT_MODELS_READ = "contract-models:read";
    public static final String CONTRACT_MODELS_WRITE = "contract-models:write";
    public static final String CONTRACTS_READ_SELF = "contracts:read:self";
    public static final String CONTRACTS_READ_ALL = "contracts:read:all";
    public static final String CONTRACTS_WRITE = "contracts:write";
    public static final String JOBSHEETS_READ_SELF = "jobsheets:read:self";
    public static final String JOBSHEETS_READ_TEAM = "jobsheets:read:team";
    public static final String JOBSHEETS_READ_ALL = "jobsheets:read:all";
    public static final String JOBSHEETS_WRITE = "jobsheets:write";

    // Health
    public static final String MEDICAL_VISITS_READ_SELF = "medical-visits:read:self";
    public static final String MEDICAL_VISITS_READ_ALL = "medical-visits:read:all";
    public static final String MEDICAL_VISITS_WRITE = "medical-visits:write";

    // Notifications
    public static final String NOTIFICATIONS_READ_SELF = "notifications:read:self";
    public static final String NOTIFICATIONS_WRITE_SELF = "notifications:write:self";
    public static final String NOTIFICATIONS_MANAGE = "notifications:manage";

    // InternalLife
    public static final String COMMON_DOCS_READ = "common-docs:read";
    public static final String COMMON_DOCS_WRITE = "common-docs:write";
    public static final String COMMON_DOCS_WRITE_CSE = "common-docs:write:cse";
    public static final String WELCOME_KITS_READ = "welcome-kits:read";
    public static final String WELCOME_KITS_WRITE = "welcome-kits:write";
    public static final String STAFF_REPS_READ = "staff-reps:read";
    public static final String STAFF_REPS_WRITE = "staff-reps:write";
    public static final String RSE_READ_SELF = "rse:read:self";
    public static final String RSE_READ_ALL = "rse:read:all";
    public static final String RSE_WRITE = "rse:write";
    public static final String RSE_TREAT = "rse:treat";
    public static final String QUIZZES_READ = "quizzes:read";
    public static final String QUIZZES_WRITE = "quizzes:write";
    public static final String QUIZZES_TAKE = "quizzes:take";
    public static final String QUIZZES_RESULTS_ALL = "quizzes:results:all";

    private PermissionCode() {}

    public static List<Definition> allDefinitions() {
        return List.of(
                // Identity
                new Definition(ROLES_READ, "Identity", "Read system roles and permission catalog"),
                new Definition(ROLES_MANAGE_PERMISSIONS, "Identity", "Manage role permission assignments"),

                // Organization
                new Definition(COMPANIES_READ, "Organization", "Read companies"),
                new Definition(COMPANIES_WRITE, "Organization", "Create, update and toggle companies"),
                new Definition(LOCATIONS_READ, "Organization", "Read company locations"),
                new Definition(LOCATIONS_WRITE, "Organization", "Create, update and delete locations"),
                new Definition(CONTRACT_TYPES_READ, "Organization", "Read contract types"),
                new Definition(CONTRACT_TYPES_WRITE, "Organization", "Manage custom contract types"),

                // HumanResources
                new Definition(EMPLOYEES_READ_SELF, "HumanResources", "Read own employee profile"),
                new Definition(EMPLOYEES_READ_TEAM, "HumanResources", "Read direct reports profiles"),
                new Definition(EMPLOYEES_READ_ALL, "HumanResources", "Read all employee profiles"),
                new Definition(EMPLOYEES_WRITE, "HumanResources", "Create, update and activate/deactivate employees"),
                new Definition(
                        EMPLOYEES_MANAGE_PRIVILEGED, "HumanResources", "Assign or manage ADMIN/SUPER_ADMIN accounts"),
                new Definition(POSITIONS_READ_SELF, "HumanResources", "Read own position history"),
                new Definition(POSITIONS_READ_TEAM, "HumanResources", "Read direct reports positions"),
                new Definition(POSITIONS_READ_ALL, "HumanResources", "Read all employee positions"),
                new Definition(POSITIONS_WRITE, "HumanResources", "Create, update and delete positions"),
                new Definition(EMERGENCY_CONTACTS_READ_SELF, "HumanResources", "Read own emergency contacts"),
                new Definition(EMERGENCY_CONTACTS_READ_ALL, "HumanResources", "Read all emergency contacts"),
                new Definition(EMERGENCY_CONTACTS_WRITE_SELF, "HumanResources", "Manage own emergency contacts"),
                new Definition(EMERGENCY_CONTACTS_WRITE_ALL, "HumanResources", "Manage all emergency contacts"),
                new Definition(EMPLOYEE_DOCS_READ_SELF, "HumanResources", "Read own non-sensitive documents"),
                new Definition(
                        EMPLOYEE_DOCS_READ_TEAM, "HumanResources", "Read direct reports non-sensitive documents"),
                new Definition(EMPLOYEE_DOCS_READ_ALL, "HumanResources", "Read all employee documents"),
                new Definition(
                        EMPLOYEE_DOCS_READ_SENSITIVE,
                        "HumanResources",
                        "Read sensitive disciplinary and departure documents"),
                new Definition(EMPLOYEE_DOCS_WRITE_SELF, "HumanResources", "Upload own authorized documents"),
                new Definition(EMPLOYEE_DOCS_WRITE_ALL, "HumanResources", "Manage all employee documents"),

                // Contracts
                new Definition(CONTRACT_MODELS_READ, "Contracts", "Read contract templates and variable catalog"),
                new Definition(CONTRACT_MODELS_WRITE, "Contracts", "Create, update and delete contract templates"),
                new Definition(CONTRACTS_READ_SELF, "Contracts", "Read and download own employment contracts"),
                new Definition(CONTRACTS_READ_ALL, "Contracts", "Read and download all employment contracts"),
                new Definition(CONTRACTS_WRITE, "Contracts", "Generate, upload, update and delete contracts"),
                new Definition(JOBSHEETS_READ_SELF, "Contracts", "Read and download own job sheets"),
                new Definition(JOBSHEETS_READ_TEAM, "Contracts", "Read and download direct reports job sheets"),
                new Definition(JOBSHEETS_READ_ALL, "Contracts", "Read and download all job sheets"),
                new Definition(JOBSHEETS_WRITE, "Contracts", "Create, update and delete job sheets"),

                // Health
                new Definition(MEDICAL_VISITS_READ_SELF, "Health", "Read own occupational medical visits"),
                new Definition(MEDICAL_VISITS_READ_ALL, "Health", "Read all occupational medical visits"),
                new Definition(MEDICAL_VISITS_WRITE, "Health", "Schedule, update and delete medical visits"),

                // Notifications
                new Definition(NOTIFICATIONS_READ_SELF, "Notifications", "Read own notifications"),
                new Definition(NOTIFICATIONS_WRITE_SELF, "Notifications", "Mark read and delete own notifications"),
                new Definition(
                        NOTIFICATIONS_MANAGE,
                        "Notifications",
                        "Manage notification policies and trigger health reminders"),

                // InternalLife
                new Definition(COMMON_DOCS_READ, "InternalLife", "Read common intranet documents"),
                new Definition(COMMON_DOCS_WRITE, "InternalLife", "Manage all common intranet documents"),
                new Definition(COMMON_DOCS_WRITE_CSE, "InternalLife", "Manage CSE-category common documents"),
                new Definition(WELCOME_KITS_READ, "InternalLife", "Read welcome kits"),
                new Definition(WELCOME_KITS_WRITE, "InternalLife", "Manage welcome kits"),
                new Definition(STAFF_REPS_READ, "InternalLife", "Read CSE staff representatives directory"),
                new Definition(STAFF_REPS_WRITE, "InternalLife", "Manage CSE staff representatives directory"),
                new Definition(RSE_READ_SELF, "InternalLife", "Read own RSE ideas"),
                new Definition(RSE_READ_ALL, "InternalLife", "Read all RSE ideas"),
                new Definition(RSE_WRITE, "InternalLife", "Submit and edit own draft RSE ideas"),
                new Definition(RSE_TREAT, "InternalLife", "Review and update RSE ideas workflow status"),
                new Definition(QUIZZES_READ, "InternalLife", "Read published onboarding quizzes"),
                new Definition(QUIZZES_WRITE, "InternalLife", "Author and publish onboarding quizzes"),
                new Definition(QUIZZES_TAKE, "InternalLife", "Take published onboarding quizzes"),
                new Definition(QUIZZES_RESULTS_ALL, "InternalLife", "View all employee onboarding quiz results"));
    }
}
