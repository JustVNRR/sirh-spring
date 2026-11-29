package com.sirh.integration;

import static org.assertj.core.api.Assertions.assertThat;

import com.azure.storage.blob.BlobServiceClient;
import com.azure.storage.blob.BlobServiceClientBuilder;
import com.sirh.buildingblocks.application.StorageScope;
import com.sirh.buildingblocks.application.StoredFileMetadata;
import com.sirh.buildingblocks.infrastructure.crypto.AesGcmCryptoService;
import com.sirh.buildingblocks.infrastructure.storage.AzureBlobFileStorageService;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;
import java.util.Base64;
import org.junit.jupiter.api.Test;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

/**
 * Integration test against a real Azurite container verifying pre-upload AES-256-GCM encryption (US-033).
 */
@Testcontainers
class AzureBlobStorageAzuriteIT {

    private static final String ACCOUNT_NAME = "sirhazuritetest";
    private static final String ACCOUNT_KEY = generateEphemeralBase64Key();

    @Container
    static final GenericContainer<?> AZURITE = new GenericContainer<>("mcr.microsoft.com/azure-storage/azurite:latest")
            .withExposedPorts(10000)
            .withEnv("AZURITE_ACCOUNTS", ACCOUNT_NAME + ":" + ACCOUNT_KEY)
            .withCommand("azurite-blob", "--blobHost", "0.0.0.0", "--blobPort", "10000");

    @Test
    void uploadsEncryptedSensitiveBlobsAndCleartextPublicBlobsToAzurite() {
        String blobEndpoint = "http://" + AZURITE.getHost() + ":" + AZURITE.getMappedPort(10000) + "/" + ACCOUNT_NAME;
        String connectionString = "DefaultEndpointsProtocol=http;AccountName="
                + ACCOUNT_NAME
                + ";AccountKey="
                + ACCOUNT_KEY
                + ";BlobEndpoint="
                + blobEndpoint
                + ";";

        BlobServiceClient rawClient = new BlobServiceClientBuilder()
                .connectionString(connectionString)
                .buildClient();
        AesGcmCryptoService crypto = new AesGcmCryptoService("azurite-it-distinct-aes256-master-key-32-chars!");
        AzureBlobFileStorageService storage = new AzureBlobFileStorageService(rawClient, crypto, true);

        assertThat(storage.isHealthy()).isTrue();

        // 1. EMPLOYEE_SENSITIVE -> encrypted BEFORE upload to Azurite
        byte[] medicalPdf = "%PDF-1.7 Medical Visit Convocation — Secret".getBytes(StandardCharsets.UTF_8);
        StoredFileMetadata meta = storage.store(
                StorageScope.EMPLOYEE_SENSITIVE, "medical-visits", "convocation.pdf", "application/pdf", medicalPdf);

        assertThat(meta.encrypted()).isTrue();
        byte[] rawBlobInAzurite = rawClient
                .getBlobContainerClient(StorageScope.EMPLOYEE_SENSITIVE.getContainerName())
                .getBlobClient(meta.storageKey())
                .downloadContent()
                .toBytes();
        assertThat(rawBlobInAzurite).isNotEqualTo(medicalPdf);
        assertThat(new String(rawBlobInAzurite, StandardCharsets.UTF_8)).doesNotContain("Medical Visit Convocation");

        // Decryption roundtrip
        assertThat(storage.retrieve(StorageScope.EMPLOYEE_SENSITIVE, meta.storageKey()))
                .isEqualTo(medicalPdf);

        // 2. COMMON_PUBLIC -> stored in cleartext
        byte[] welcomePdf = "%PDF-1.7 Welcome Kit Public".getBytes(StandardCharsets.UTF_8);
        StoredFileMetadata publicMeta =
                storage.store(StorageScope.COMMON_PUBLIC, "welcome-kits", "kit.pdf", "application/pdf", welcomePdf);

        byte[] rawPublicBlob = rawClient
                .getBlobContainerClient(StorageScope.COMMON_PUBLIC.getContainerName())
                .getBlobClient(publicMeta.storageKey())
                .downloadContent()
                .toBytes();
        assertThat(rawPublicBlob).isEqualTo(welcomePdf);

        // Cleanup
        storage.delete(StorageScope.EMPLOYEE_SENSITIVE, meta.storageKey());
        storage.delete(StorageScope.COMMON_PUBLIC, publicMeta.storageKey());
    }

    private static String generateEphemeralBase64Key() {
        byte[] key = new byte[64];
        new SecureRandom().nextBytes(key);
        return Base64.getEncoder().encodeToString(key);
    }
}
