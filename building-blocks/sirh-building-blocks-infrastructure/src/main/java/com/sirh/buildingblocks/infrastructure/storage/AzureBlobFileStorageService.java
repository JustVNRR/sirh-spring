package com.sirh.buildingblocks.infrastructure.storage;

import com.azure.identity.DefaultAzureCredentialBuilder;
import com.azure.storage.blob.BlobClient;
import com.azure.storage.blob.BlobContainerClient;
import com.azure.storage.blob.BlobServiceClient;
import com.azure.storage.blob.BlobServiceClientBuilder;
import com.azure.storage.blob.models.BlobHttpHeaders;
import com.azure.storage.blob.models.BlobStorageException;
import com.azure.storage.blob.options.BlobParallelUploadOptions;
import com.sirh.buildingblocks.application.DataProtectorService;
import com.sirh.buildingblocks.application.DomainException;
import com.sirh.buildingblocks.application.FileStorageService;
import com.sirh.buildingblocks.application.StorageScope;
import com.sirh.buildingblocks.application.StoredFileMetadata;
import com.sirh.buildingblocks.domain.DomainError;
import com.sirh.buildingblocks.domain.UuidV7Generator;
import java.io.ByteArrayInputStream;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Azure Blob Storage / Azurite implementation of FileStorageService (ADR-05, US-033).
 * Supports both connection-string (Azurite / key) and DefaultAzureCredential (Managed Identity / Entra ID).
 * Encrypts EMPLOYEE_SENSITIVE payloads with AES-256-GCM BEFORE uploading to the blob container.
 */
public final class AzureBlobFileStorageService implements FileStorageService {

    private static final Pattern SAFE_SEGMENT = Pattern.compile("[^a-zA-Z0-9_-]");

    private final BlobServiceClient blobServiceClient;
    private final DataProtectorService dataProtectorService;
    private final boolean createContainersIfMissing;

    public AzureBlobFileStorageService(
            BlobServiceClient blobServiceClient,
            DataProtectorService dataProtectorService,
            boolean createContainersIfMissing) {
        this.blobServiceClient = Objects.requireNonNull(blobServiceClient, "blobServiceClient must not be null");
        this.dataProtectorService =
                Objects.requireNonNull(dataProtectorService, "dataProtectorService must not be null");
        this.createContainersIfMissing = createContainersIfMissing;
    }

    public static AzureBlobFileStorageService fromProperties(
            StorageProperties.AzureProperties azure, DataProtectorService dataProtectorService) {
        if (azure == null) {
            throw new IllegalStateException("sirh.storage.azure configuration is required for provider=azure-blob.");
        }
        BlobServiceClientBuilder builder = new BlobServiceClientBuilder();
        if (azure.connectionString() != null && !azure.connectionString().isBlank()) {
            builder.connectionString(azure.connectionString().trim());
        } else if (azure.accountEndpoint() != null && !azure.accountEndpoint().isBlank()) {
            builder.endpoint(azure.accountEndpoint().trim()).credential(new DefaultAzureCredentialBuilder().build());
        } else {
            throw new IllegalStateException(
                    "Either sirh.storage.azure.connection-string or sirh.storage.azure.account-endpoint must be configured.");
        }
        return new AzureBlobFileStorageService(
                builder.buildClient(), dataProtectorService, Boolean.TRUE.equals(azure.createContainersIfMissing()));
    }

    @Override
    public StoredFileMetadata store(
            StorageScope scope, String categoryFolder, String originalFileName, String contentType, byte[] content) {
        String safeCategory = SAFE_SEGMENT
                .matcher(categoryFolder == null ? "general" : categoryFolder)
                .replaceAll("_");
        String extension = extractExtension(originalFileName);
        String uniqueName = UuidV7Generator.nextId() + (extension.isEmpty() ? "" : "." + extension);
        String storageKey = safeCategory + "/" + uniqueName + (scope.isEncrypted() ? ".enc" : "");

        BlobContainerClient container = resolveContainer(scope, true);
        BlobClient blobClient = container.getBlobClient(storageKey);

        byte[] payload = scope.isEncrypted() ? dataProtectorService.encryptBytes(content) : content;
        BlobHttpHeaders headers =
                new BlobHttpHeaders().setContentType(scope.isEncrypted() ? "application/octet-stream" : contentType);
        BlobParallelUploadOptions options =
                new BlobParallelUploadOptions(new ByteArrayInputStream(payload)).setHeaders(headers);

        blobClient.uploadWithResponse(options, null, null);
        return new StoredFileMetadata(
                storageKey,
                scope,
                originalFileName,
                contentType,
                content.length,
                scope.isEncrypted(),
                LocalFileStorageService.sha256Hex(content));
    }

    @Override
    public byte[] retrieve(StorageScope scope, String storageKey) {
        String safeKey = validateStorageKey(storageKey);
        BlobContainerClient container = resolveContainer(scope, false);
        BlobClient blobClient = container.getBlobClient(safeKey);
        try {
            if (!blobClient.exists()) {
                throw new DomainException(DomainError.notFound("file.not_found", "Requested file was not found."));
            }
            byte[] raw = blobClient.downloadContent().toBytes();
            return scope.isEncrypted() ? dataProtectorService.decryptBytes(raw) : raw;
        } catch (BlobStorageException e) {
            if (e.getStatusCode() == 404) {
                throw new DomainException(DomainError.notFound("file.not_found", "Requested file was not found."));
            }
            throw new IllegalStateException("Failed to download blob from Azure Storage: " + safeKey, e);
        }
    }

    @Override
    public void delete(StorageScope scope, String storageKey) {
        String safeKey = validateStorageKey(storageKey);
        BlobContainerClient container = resolveContainer(scope, false);
        container.getBlobClient(safeKey).deleteIfExists();
    }

    @Override
    public boolean isHealthy() {
        try {
            blobServiceClient.getAccountInfo();
            return true;
        } catch (RuntimeException e) {
            return false;
        }
    }

    private BlobContainerClient resolveContainer(StorageScope scope, boolean allowCreate) {
        BlobContainerClient container = blobServiceClient.getBlobContainerClient(scope.getContainerName());
        if (allowCreate && createContainersIfMissing) {
            container.createIfNotExists();
        }
        return container;
    }

    private static String validateStorageKey(String storageKey) {
        if (storageKey == null || storageKey.isBlank()) {
            throw new DomainException(DomainError.validation("file.key.invalid", "Storage key must not be blank."));
        }
        if (storageKey.contains("..") || storageKey.contains("\\") || storageKey.startsWith("/")) {
            throw new DomainException(DomainError.validation("file.key.invalid", "Invalid storage path."));
        }
        return storageKey;
    }

    private static String extractExtension(String fileName) {
        if (fileName == null) {
            return "";
        }
        int dot = fileName.lastIndexOf('.');
        if (dot <= 0 || dot == fileName.length() - 1) {
            return "";
        }
        return SAFE_SEGMENT
                .matcher(fileName.substring(dot + 1).toLowerCase(Locale.ROOT))
                .replaceAll("");
    }
}
