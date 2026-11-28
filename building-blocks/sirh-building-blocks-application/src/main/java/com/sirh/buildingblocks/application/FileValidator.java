package com.sirh.buildingblocks.application;

import java.util.Set;

public interface FileValidator {

    ValidatedFile validate(String originalFileName, byte[] content, Set<String> allowedExtensions);

    record ValidatedFile(String sanitizedFileName, String extension, String detectedMimeType, long sizeBytes) {}
}
