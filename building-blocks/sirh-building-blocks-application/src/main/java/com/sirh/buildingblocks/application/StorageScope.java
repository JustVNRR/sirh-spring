package com.sirh.buildingblocks.application;

public enum StorageScope {
    EMPLOYEE_SENSITIVE("employees-documents", true),
    COMMON_PUBLIC("common-documents", false);

    private final String containerName;
    private final boolean encrypted;

    StorageScope(String containerName, boolean encrypted) {
        this.containerName = containerName;
        this.encrypted = encrypted;
    }

    public String getContainerName() {
        return containerName;
    }

    public boolean isEncrypted() {
        return encrypted;
    }
}
