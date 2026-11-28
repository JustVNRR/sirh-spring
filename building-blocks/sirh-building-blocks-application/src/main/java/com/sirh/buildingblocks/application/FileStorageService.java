package com.sirh.buildingblocks.application;

public interface FileStorageService {

    StoredFileMetadata store(
            StorageScope scope,
            String categoryFolder,
            String originalFileName,
            String contentType,
            byte[] content);

    byte[] retrieve(StorageScope scope, String storageKey);

    void delete(StorageScope scope, String storageKey);

    boolean isHealthy();
}
