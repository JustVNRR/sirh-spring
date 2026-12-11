package com.sirh.buildingblocks.infrastructure.config;

import com.sirh.buildingblocks.application.CurrentUser;
import com.sirh.buildingblocks.application.CurrentUserProvider;
import com.sirh.buildingblocks.application.DataProtectorService;
import com.sirh.buildingblocks.application.DistributedJobLock;
import com.sirh.buildingblocks.application.EmailService;
import com.sirh.buildingblocks.application.FileStorageService;
import com.sirh.buildingblocks.application.FileValidator;
import com.sirh.buildingblocks.infrastructure.concurrency.MariaDbDistributedJobLock;
import com.sirh.buildingblocks.infrastructure.crypto.AesGcmCryptoService;
import com.sirh.buildingblocks.infrastructure.crypto.EncryptedStringAttributeConverter;
import com.sirh.buildingblocks.infrastructure.crypto.EncryptionProperties;
import com.sirh.buildingblocks.infrastructure.mail.SmtpEmailService;
import com.sirh.buildingblocks.infrastructure.storage.AzureBlobFileStorageService;
import com.sirh.buildingblocks.infrastructure.storage.LocalFileStorageService;
import com.sirh.buildingblocks.infrastructure.storage.MagicBytesFileValidator;
import com.sirh.buildingblocks.infrastructure.storage.StorageProperties;
import java.nio.file.Path;
import java.util.Optional;
import javax.sql.DataSource;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.data.domain.AuditorAware;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.mail.javamail.JavaMailSender;

@Configuration
@EnableJpaAuditing(auditorAwareRef = "sirhAuditorAware")
@EnableConfigurationProperties({EncryptionProperties.class, StorageProperties.class})
public class BuildingBlocksConfiguration {

    @Bean
    public DataProtectorService dataProtectorService(
            EncryptionProperties encryptionProperties, @Value("${sirh.jwt.signing-key:}") String jwtSigningKey) {
        if (jwtSigningKey != null
                && !jwtSigningKey.isBlank()
                && encryptionProperties.masterKey().equals(jwtSigningKey)) {
            throw new IllegalStateException(
                    "sirh.encryption.master-key must be strictly distinct from sirh.jwt.signing-key (ADR-05).");
        }
        AesGcmCryptoService cryptoService = new AesGcmCryptoService(encryptionProperties.masterKey());
        EncryptedStringAttributeConverter.registerProtector(cryptoService);
        return cryptoService;
    }

    @Bean
    public FileValidator fileValidator(StorageProperties storageProperties) {
        return new MagicBytesFileValidator(storageProperties.maxFileSizeBytes());
    }

    @Bean
    @ConditionalOnProperty(prefix = "sirh.storage", name = "provider", havingValue = "local", matchIfMissing = true)
    public FileStorageService localFileStorageService(
            StorageProperties storageProperties, DataProtectorService dataProtectorService) {
        return new LocalFileStorageService(Path.of(storageProperties.localRootPath()), dataProtectorService);
    }

    @Bean
    @ConditionalOnProperty(prefix = "sirh.storage", name = "provider", havingValue = "azure-blob")
    public FileStorageService azureBlobFileStorageService(
            StorageProperties storageProperties, DataProtectorService dataProtectorService) {
        return AzureBlobFileStorageService.fromProperties(storageProperties.azure(), dataProtectorService);
    }

    @Bean
    @ConditionalOnMissingBean(EmailService.class)
    public EmailService smtpEmailService(
            JavaMailSender mailSender, @Value("${sirh.mail.from:no-reply@sirh.local}") String fromAddress) {
        return new SmtpEmailService(mailSender, fromAddress);
    }

    @Bean
    @ConditionalOnMissingBean(DistributedJobLock.class)
    public DistributedJobLock distributedJobLock(DataSource dataSource) {
        return new MariaDbDistributedJobLock(dataSource);
    }

    @Bean
    public AuditorAware<String> sirhAuditorAware(Optional<CurrentUserProvider> currentUserProvider) {
        return () -> currentUserProvider
                .flatMap(CurrentUserProvider::getCurrentUser)
                .map(CurrentUser::email)
                .or(() -> Optional.of("system"));
    }
}
