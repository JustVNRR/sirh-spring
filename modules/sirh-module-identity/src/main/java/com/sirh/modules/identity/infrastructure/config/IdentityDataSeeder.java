package com.sirh.modules.identity.infrastructure.config;

import com.sirh.buildingblocks.domain.UuidV7Generator;
import com.sirh.modules.identity.application.ports.IdentityUserRepository;
import com.sirh.modules.identity.application.ports.PasswordHasher;
import com.sirh.modules.identity.application.ports.RoleRepository;
import com.sirh.modules.identity.domain.IdentityUser;
import com.sirh.modules.identity.domain.PermissionCode;
import com.sirh.modules.identity.domain.Role;
import com.sirh.modules.identity.domain.RoleCode;
import com.sirh.modules.identity.infrastructure.persistence.SpringDataPermissionRepository;
import com.sirh.modules.identity.infrastructure.persistence.entity.PermissionJpaEntity;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.transaction.annotation.Transactional;

/**
 * Idempotently seeds the 8 system roles, full business permission catalog, default role-permission matrix,
 * and (when sirh.identity.seed-demo-data=true in dev) the 3 Nova Conseil demo accounts.
 */
@Order(10)
public class IdentityDataSeeder implements ApplicationRunner {

    private static final Logger LOGGER = LoggerFactory.getLogger(IdentityDataSeeder.class);

    public static final UUID DEMO_ADMIN_EMPLOYEE_ID = UUID.fromString("01900000-0000-7000-8000-000000000001");
    public static final UUID DEMO_MANAGER_EMPLOYEE_ID = UUID.fromString("01900000-0000-7000-8000-000000000002");
    public static final UUID DEMO_EMPLOYEE_ID = UUID.fromString("01900000-0000-7000-8000-000000000003");

    private final SpringDataPermissionRepository permissionRepository;
    private final RoleRepository roleRepository;
    private final IdentityUserRepository userRepository;
    private final PasswordHasher passwordHasher;
    private final IdentitySeedProperties seedProperties;

    public IdentityDataSeeder(
            SpringDataPermissionRepository permissionRepository,
            RoleRepository roleRepository,
            IdentityUserRepository userRepository,
            PasswordHasher passwordHasher,
            IdentitySeedProperties seedProperties) {
        this.permissionRepository = permissionRepository;
        this.roleRepository = roleRepository;
        this.userRepository = userRepository;
        this.passwordHasher = passwordHasher;
        this.seedProperties = seedProperties;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        seedPermissions();
        seedRolesAndDefaultMatrix();
        if (seedProperties.seedDemoData()) {
            seedDemoUsers();
        }
    }

    private void seedPermissions() {
        for (PermissionCode.Definition def : PermissionCode.allDefinitions()) {
            PermissionJpaEntity existing =
                    permissionRepository.findByCode(def.code()).orElse(null);
            if (existing == null) {
                permissionRepository.save(
                        new PermissionJpaEntity(UuidV7Generator.nextId(), def.code(), def.module(), def.description()));
            } else if (!def.module().equals(existing.getModule())
                    || !def.description().equals(existing.getDescription())) {
                existing.setModule(def.module());
                existing.setDescription(def.description());
                permissionRepository.save(existing);
            }
        }
    }

    private void seedRolesAndDefaultMatrix() {
        Map<RoleCode, Set<String>> matrix = buildDefaultPermissionMatrix();
        Set<RoleCode> manageNotificationRoles = Set.of(RoleCode.HR, RoleCode.ADMIN, RoleCode.SUPER_ADMIN);
        for (RoleCode roleCode : RoleCode.values()) {
            Role existing = roleRepository.findByCode(roleCode).orElse(null);
            if (existing == null) {
                roleRepository.save(Role.create(roleCode, matrix.getOrDefault(roleCode, Set.of())));
            } else if (manageNotificationRoles.contains(roleCode)
                    && !existing.getPermissionCodes().contains(PermissionCode.NOTIFICATIONS_MANAGE)) {
                Set<String> updated = new HashSet<>(existing.getPermissionCodes());
                updated.add(PermissionCode.NOTIFICATIONS_MANAGE);
                existing.replacePermissions(updated);
                roleRepository.save(existing);
            }
        }
    }

    private void seedDemoUsers() {
        String encodedDemoPassword = passwordHasher.hash(seedProperties.demoPassword());

        seedUserIfMissing(
                DEMO_ADMIN_EMPLOYEE_ID,
                "admin.rh@nova-conseil.fr",
                encodedDemoPassword,
                Set.of(RoleCode.HR, RoleCode.ADMIN));
        seedUserIfMissing(
                DEMO_MANAGER_EMPLOYEE_ID, "manager.rh@nova-conseil.fr", encodedDemoPassword, Set.of(RoleCode.MANAGER));
        seedUserIfMissing(
                DEMO_EMPLOYEE_ID, "employe.rh@nova-conseil.fr", encodedDemoPassword, Set.of(RoleCode.EMPLOYEE));
        LOGGER.info("Dev identity demo accounts verified (Nova Conseil)");
    }

    private void seedUserIfMissing(UUID employeeId, String email, String encodedPassword, Set<RoleCode> roles) {
        if (!userRepository.existsByEmail(email)) {
            userRepository.save(IdentityUser.create(employeeId, email, encodedPassword, roles));
        }
    }

    private static Map<RoleCode, Set<String>> buildDefaultPermissionMatrix() {
        Set<String> allPermissions = PermissionCode.allDefinitions().stream()
                .map(PermissionCode.Definition::code)
                .collect(Collectors.toSet());

        Set<String> baseEmployee = Set.of(
                PermissionCode.EMPLOYEES_READ_SELF,
                PermissionCode.POSITIONS_READ_SELF,
                PermissionCode.EMERGENCY_CONTACTS_READ_SELF,
                PermissionCode.EMERGENCY_CONTACTS_WRITE_SELF,
                PermissionCode.EMPLOYEE_DOCS_READ_SELF,
                PermissionCode.EMPLOYEE_DOCS_WRITE_SELF,
                PermissionCode.CONTRACTS_READ_SELF,
                PermissionCode.JOBSHEETS_READ_SELF,
                PermissionCode.MEDICAL_VISITS_READ_SELF,
                PermissionCode.NOTIFICATIONS_READ_SELF,
                PermissionCode.NOTIFICATIONS_WRITE_SELF,
                PermissionCode.COMMON_DOCS_READ,
                PermissionCode.WELCOME_KITS_READ,
                PermissionCode.STAFF_REPS_READ,
                PermissionCode.RSE_READ_SELF,
                PermissionCode.RSE_WRITE,
                PermissionCode.QUIZZES_READ,
                PermissionCode.QUIZZES_TAKE);

        Set<String> manager = new HashSet<>(baseEmployee);
        manager.addAll(Set.of(
                PermissionCode.EMPLOYEES_READ_TEAM,
                PermissionCode.POSITIONS_READ_TEAM,
                PermissionCode.EMPLOYEE_DOCS_READ_TEAM,
                PermissionCode.JOBSHEETS_READ_TEAM));

        Set<String> cse = new HashSet<>(baseEmployee);
        cse.addAll(Set.of(PermissionCode.COMMON_DOCS_WRITE_CSE, PermissionCode.STAFF_REPS_WRITE));

        Set<String> hr = new HashSet<>(allPermissions);
        hr.remove(PermissionCode.EMPLOYEES_MANAGE_PRIVILEGED);
        hr.remove(PermissionCode.ROLES_MANAGE_PERMISSIONS);

        Map<RoleCode, Set<String>> matrix = new EnumMap<>(RoleCode.class);
        matrix.put(RoleCode.UNKNOWN, Set.of());
        matrix.put(RoleCode.APPRENTICE, baseEmployee);
        matrix.put(RoleCode.EMPLOYEE, baseEmployee);
        matrix.put(RoleCode.MANAGER, manager);
        matrix.put(RoleCode.CSE, cse);
        matrix.put(RoleCode.HR, hr);
        matrix.put(RoleCode.ADMIN, allPermissions);
        matrix.put(RoleCode.SUPER_ADMIN, allPermissions);
        return matrix;
    }
}
