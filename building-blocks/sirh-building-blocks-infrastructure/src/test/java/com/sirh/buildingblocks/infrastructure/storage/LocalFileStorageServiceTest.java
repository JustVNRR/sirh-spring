package com.sirh.buildingblocks.infrastructure.storage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sirh.buildingblocks.application.DomainException;
import com.sirh.buildingblocks.application.StorageScope;
import com.sirh.buildingblocks.application.StoredFileMetadata;
import com.sirh.buildingblocks.infrastructure.crypto.AesGcmCryptoService;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LocalFileStorageServiceTest {

    @TempDir
    Path tempDir;

    @Test
    void shouldEncryptSensitiveFilesAtRestAndStorePublicFilesInCleartext() throws IOException {
        AesGcmCryptoService crypto = new AesGcmCryptoService("unit-test-storage-master-key-32-chars-minimum!");
        LocalFileStorageService storage = new LocalFileStorageService(tempDir, crypto);

        byte[] pdfBytes = "%PDF-1.7 sensitive medical report".getBytes(StandardCharsets.UTF_8);
        StoredFileMetadata sensitiveMeta = storage.store(
                StorageScope.EMPLOYEE_SENSITIVE, "medical-visits", "report.pdf", "application/pdf", pdfBytes);

        assertThat(sensitiveMeta.encrypted()).isTrue();
        assertThat(sensitiveMeta.sha256Hash()).matches("^[0-9a-f]{64}$");
        Path diskSensitive = tempDir.resolve(StorageScope.EMPLOYEE_SENSITIVE.getContainerName())
                .resolve(sensitiveMeta.storageKey());
        byte[] rawDiskBytes = Files.readAllBytes(diskSensitive);
        assertThat(rawDiskBytes).isNotEqualTo(pdfBytes);
        assertThat(new String(rawDiskBytes, StandardCharsets.UTF_8)).doesNotContain("sensitive medical report");
        assertThat(storage.retrieve(StorageScope.EMPLOYEE_SENSITIVE, sensitiveMeta.storageKey()))
                .isEqualTo(pdfBytes);

        byte[] publicBytes = "%PDF-1.7 welcome booklet".getBytes(StandardCharsets.UTF_8);
        StoredFileMetadata publicMeta = storage.store(
                StorageScope.COMMON_PUBLIC, "welcome-kits", "welcome.pdf", "application/pdf", publicBytes);

        assertThat(publicMeta.encrypted()).isFalse();
        assertThat(publicMeta.sha256Hash()).matches("^[0-9a-f]{64}$");
        Path diskPublic =
                tempDir.resolve(StorageScope.COMMON_PUBLIC.getContainerName()).resolve(publicMeta.storageKey());
        assertThat(Files.readAllBytes(diskPublic)).isEqualTo(publicBytes);
        assertThat(storage.retrieve(StorageScope.COMMON_PUBLIC, publicMeta.storageKey()))
                .isEqualTo(publicBytes);
    }

    @Test
    void shouldBlockPathTraversalAttempts() {
        AesGcmCryptoService crypto = new AesGcmCryptoService("unit-test-storage-master-key-32-chars-minimum!");
        LocalFileStorageService storage = new LocalFileStorageService(tempDir, crypto);

        assertThatThrownBy(() -> storage.retrieve(StorageScope.EMPLOYEE_SENSITIVE, "../../etc/passwd"))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("Invalid storage path");
    }
}
