package com.sirh.buildingblocks.application;

public record StoredFileMetadata(
        String storageKey,
        StorageScope scope,
        String originalFileName,
        String contentType,
        long sizeBytes,
        boolean encrypted,
        String sha256Hash) {}
