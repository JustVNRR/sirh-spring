package com.sirh.buildingblocks.infrastructure.storage;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.azure.core.util.BinaryData;
import com.azure.storage.blob.BlobClient;
import com.azure.storage.blob.BlobContainerClient;
import com.azure.storage.blob.BlobServiceClient;
import com.azure.storage.blob.models.StorageAccountInfo;
import com.azure.storage.blob.options.BlobParallelUploadOptions;
import com.sirh.buildingblocks.application.DomainException;
import com.sirh.buildingblocks.application.StorageScope;
import com.sirh.buildingblocks.application.StoredFileMetadata;
import com.sirh.buildingblocks.infrastructure.crypto.AesGcmCryptoService;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class AzureBlobFileStorageServiceTest {

    @Test
    void encryptsSensitiveBlobsBeforeUploadAndStoresPublicBlobsInCleartext() {
        BlobServiceClient serviceClient = mock(BlobServiceClient.class);
        BlobContainerClient sensitiveContainer = mock(BlobContainerClient.class);
        BlobContainerClient publicContainer = mock(BlobContainerClient.class);
        Map<String, byte[]> uploadedBlobs = new HashMap<>();

        when(serviceClient.getBlobContainerClient(StorageScope.EMPLOYEE_SENSITIVE.getContainerName()))
                .thenReturn(sensitiveContainer);
        when(serviceClient.getBlobContainerClient(StorageScope.COMMON_PUBLIC.getContainerName()))
                .thenReturn(publicContainer);
        when(serviceClient.getAccountInfo()).thenReturn(mock(StorageAccountInfo.class));

        stubContainer(sensitiveContainer, uploadedBlobs);
        stubContainer(publicContainer, uploadedBlobs);

        AesGcmCryptoService crypto = new AesGcmCryptoService("unit-test-azure-master-key-minimum-32-chars!!");
        AzureBlobFileStorageService storage = new AzureBlobFileStorageService(serviceClient, crypto, true);

        byte[] sensitivePlain = "%PDF-1.7 confidential contract".getBytes(StandardCharsets.UTF_8);
        StoredFileMetadata sensitiveMeta = storage.store(
                StorageScope.EMPLOYEE_SENSITIVE, "contracts", "cdi.pdf", "application/pdf", sensitivePlain);

        assertThat(sensitiveMeta.encrypted()).isTrue();
        assertThat(sensitiveMeta.sha256Hash()).matches("^[0-9a-f]{64}$");
        assertThat(sensitiveMeta.storageKey()).endsWith(".enc");
        byte[] rawUploadedSensitive = uploadedBlobs.get(sensitiveMeta.storageKey());
        assertThat(rawUploadedSensitive).isNotNull().isNotEqualTo(sensitivePlain);
        assertThat(new String(rawUploadedSensitive, StandardCharsets.UTF_8)).doesNotContain("confidential contract");
        assertThat(storage.retrieve(StorageScope.EMPLOYEE_SENSITIVE, sensitiveMeta.storageKey()))
                .isEqualTo(sensitivePlain);

        byte[] publicPlain = "%PDF-1.7 welcome booklet".getBytes(StandardCharsets.UTF_8);
        StoredFileMetadata publicMeta =
                storage.store(StorageScope.COMMON_PUBLIC, "welcome-kits", "kit.pdf", "application/pdf", publicPlain);

        assertThat(publicMeta.encrypted()).isFalse();
        assertThat(publicMeta.sha256Hash()).matches("^[0-9a-f]{64}$");
        assertThat(uploadedBlobs.get(publicMeta.storageKey())).isEqualTo(publicPlain);
        assertThat(storage.retrieve(StorageScope.COMMON_PUBLIC, publicMeta.storageKey()))
                .isEqualTo(publicPlain);
        assertThat(storage.isHealthy()).isTrue();

        storage.delete(StorageScope.COMMON_PUBLIC, publicMeta.storageKey());
        assertThat(uploadedBlobs).doesNotContainKey(publicMeta.storageKey());
    }

    @Test
    void rejectsTraversalKeysAndMissingBlobs() {
        BlobServiceClient serviceClient = mock(BlobServiceClient.class);
        BlobContainerClient container = mock(BlobContainerClient.class);
        BlobClient missingBlob = mock(BlobClient.class);
        when(serviceClient.getBlobContainerClient(anyString())).thenReturn(container);
        when(container.getBlobClient("missing/doc.pdf.enc")).thenReturn(missingBlob);
        when(missingBlob.exists()).thenReturn(false);

        AesGcmCryptoService crypto = new AesGcmCryptoService("unit-test-azure-master-key-minimum-32-chars!!");
        AzureBlobFileStorageService storage = new AzureBlobFileStorageService(serviceClient, crypto, false);

        assertThatThrownBy(() -> storage.retrieve(StorageScope.EMPLOYEE_SENSITIVE, "../../etc/passwd"))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("Invalid storage path");

        assertThatThrownBy(() -> storage.retrieve(StorageScope.EMPLOYEE_SENSITIVE, "missing/doc.pdf.enc"))
                .isInstanceOf(DomainException.class)
                .hasMessageContaining("not found");
    }

    private static void stubContainer(BlobContainerClient container, Map<String, byte[]> store) {
        when(container.getBlobClient(anyString())).thenAnswer(inv -> {
            String key = inv.getArgument(0);
            BlobClient blob = mock(BlobClient.class);
            when(blob.uploadWithResponse(any(BlobParallelUploadOptions.class), isNull(), isNull()))
                    .thenAnswer(u -> {
                        BlobParallelUploadOptions opts = u.getArgument(0);
                        store.put(key, opts.getDataStream().readAllBytes());
                        return null;
                    });
            when(blob.exists()).thenAnswer(e -> store.containsKey(key));
            when(blob.downloadContent()).thenAnswer(d -> BinaryData.fromBytes(store.get(key)));
            when(blob.deleteIfExists()).thenAnswer(del -> store.remove(key) != null);
            return blob;
        });
    }
}
