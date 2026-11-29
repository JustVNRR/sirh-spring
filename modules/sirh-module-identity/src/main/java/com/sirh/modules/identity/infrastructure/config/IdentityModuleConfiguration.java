package com.sirh.modules.identity.infrastructure.config;

import com.sirh.buildingblocks.application.EmailService;
import com.sirh.buildingblocks.application.ports.HumanResourcesLookup;
import com.sirh.buildingblocks.application.ports.IdentityUserProvisioningService;
import com.sirh.buildingblocks.application.ports.NotificationLookup;
import com.sirh.modules.identity.application.ports.IdentityUserRepository;
import com.sirh.modules.identity.application.ports.JwtTokenProvider;
import com.sirh.modules.identity.application.ports.PasswordHasher;
import com.sirh.modules.identity.application.ports.PasswordResetTokenRepository;
import com.sirh.modules.identity.application.ports.PermissionRepository;
import com.sirh.modules.identity.application.ports.RefreshTokenRepository;
import com.sirh.modules.identity.application.ports.RoleRepository;
import com.sirh.modules.identity.application.ports.TokenHasher;
import com.sirh.modules.identity.application.service.AuthService;
import com.sirh.modules.identity.application.service.IdentityUserProvisioningUseCase;
import com.sirh.modules.identity.application.service.PasswordService;
import com.sirh.modules.identity.application.service.RolePermissionService;
import com.sirh.modules.identity.infrastructure.persistence.JpaIdentityUserRepositoryAdapter;
import com.sirh.modules.identity.infrastructure.persistence.JpaPasswordResetTokenRepositoryAdapter;
import com.sirh.modules.identity.infrastructure.persistence.JpaPermissionRepositoryAdapter;
import com.sirh.modules.identity.infrastructure.persistence.JpaRefreshTokenRepositoryAdapter;
import com.sirh.modules.identity.infrastructure.persistence.JpaRoleRepositoryAdapter;
import com.sirh.modules.identity.infrastructure.persistence.SpringDataPasswordResetTokenRepository;
import com.sirh.modules.identity.infrastructure.persistence.SpringDataPermissionRepository;
import com.sirh.modules.identity.infrastructure.persistence.SpringDataRefreshTokenRepository;
import com.sirh.modules.identity.infrastructure.persistence.SpringDataRoleRepository;
import com.sirh.modules.identity.infrastructure.persistence.SpringDataUserRepository;
import com.sirh.modules.identity.infrastructure.security.BCryptPasswordHasher;
import com.sirh.modules.identity.infrastructure.security.JwtProperties;
import com.sirh.modules.identity.infrastructure.security.NimbusJwtTokenProvider;
import com.sirh.modules.identity.infrastructure.security.Sha256TokenHasher;
import java.time.Clock;
import java.time.Duration;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties({JwtProperties.class, IdentitySeedProperties.class})
public class IdentityModuleConfiguration {

    @Bean
    public Clock identityClock() {
        return Clock.systemUTC();
    }

    @Bean
    public PasswordHasher passwordHasher() {
        return new BCryptPasswordHasher();
    }

    @Bean
    public TokenHasher tokenHasher() {
        return new Sha256TokenHasher();
    }

    @Bean
    public JwtTokenProvider jwtTokenProvider(JwtProperties jwtProperties) {
        return new NimbusJwtTokenProvider(jwtProperties);
    }

    @Bean
    public IdentityUserRepository identityUserRepository(SpringDataUserRepository jpaRepository) {
        return new JpaIdentityUserRepositoryAdapter(jpaRepository);
    }

    @Bean
    public RoleRepository roleRepository(SpringDataRoleRepository jpaRepository) {
        return new JpaRoleRepositoryAdapter(jpaRepository);
    }

    @Bean
    public PermissionRepository permissionRepository(SpringDataPermissionRepository jpaRepository) {
        return new JpaPermissionRepositoryAdapter(jpaRepository);
    }

    @Bean
    public RefreshTokenRepository refreshTokenRepository(SpringDataRefreshTokenRepository jpaRepository) {
        return new JpaRefreshTokenRepositoryAdapter(jpaRepository);
    }

    @Bean
    public PasswordResetTokenRepository passwordResetTokenRepository(
            SpringDataPasswordResetTokenRepository jpaRepository) {
        return new JpaPasswordResetTokenRepositoryAdapter(jpaRepository);
    }

    @Bean
    public AuthService authService(
            IdentityUserRepository userRepository,
            RoleRepository roleRepository,
            RefreshTokenRepository refreshTokenRepository,
            PasswordHasher passwordHasher,
            TokenHasher tokenHasher,
            JwtTokenProvider jwtTokenProvider,
            HumanResourcesLookup humanResourcesLookup,
            NotificationLookup notificationLookup,
            JwtProperties jwtProperties,
            Clock identityClock) {
        return new AuthService(
                userRepository,
                roleRepository,
                refreshTokenRepository,
                passwordHasher,
                tokenHasher,
                jwtTokenProvider,
                humanResourcesLookup,
                notificationLookup,
                Duration.ofDays(jwtProperties.refreshTokenDays()),
                identityClock);
    }

    @Bean
    public PasswordService passwordService(
            IdentityUserRepository userRepository,
            RefreshTokenRepository refreshTokenRepository,
            PasswordResetTokenRepository passwordResetTokenRepository,
            PasswordHasher passwordHasher,
            TokenHasher tokenHasher,
            EmailService emailService,
            Clock identityClock) {
        return new PasswordService(
                userRepository,
                refreshTokenRepository,
                passwordResetTokenRepository,
                passwordHasher,
                tokenHasher,
                emailService,
                identityClock);
    }

    @Bean
    public RolePermissionService rolePermissionService(
            RoleRepository roleRepository, PermissionRepository permissionRepository) {
        return new RolePermissionService(roleRepository, permissionRepository);
    }

    @Bean
    public IdentityUserProvisioningService identityUserProvisioningService(
            IdentityUserRepository userRepository,
            RefreshTokenRepository refreshTokenRepository,
            PasswordHasher passwordHasher,
            Clock identityClock) {
        return new IdentityUserProvisioningUseCase(
                userRepository, refreshTokenRepository, passwordHasher, identityClock);
    }

    @Bean
    public IdentityDataSeeder identityDataSeeder(
            SpringDataPermissionRepository permissionRepository,
            RoleRepository roleRepository,
            IdentityUserRepository userRepository,
            PasswordHasher passwordHasher,
            IdentitySeedProperties seedProperties) {
        return new IdentityDataSeeder(
                permissionRepository, roleRepository, userRepository, passwordHasher, seedProperties);
    }
}
