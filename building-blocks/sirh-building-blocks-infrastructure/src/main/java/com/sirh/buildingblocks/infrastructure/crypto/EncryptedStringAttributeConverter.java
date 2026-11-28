package com.sirh.buildingblocks.infrastructure.crypto;

import com.sirh.buildingblocks.application.DataProtectorService;
import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;

/**
 * Reusable JPA AttributeConverter encrypting sensitive PII database columns with AES-256-GCM.
 */
@Converter
public class EncryptedStringAttributeConverter implements AttributeConverter<String, String> {

    private static volatile DataProtectorService protector;

    public static void registerProtector(DataProtectorService dataProtectorService) {
        protector = dataProtectorService;
    }

    @Override
    public String convertToDatabaseColumn(String attribute) {
        if (attribute == null) {
            return null;
        }
        return requireProtector().encryptString(attribute);
    }

    @Override
    public String convertToEntityAttribute(String dbData) {
        if (dbData == null) {
            return null;
        }
        return requireProtector().decryptString(dbData);
    }

    private static DataProtectorService requireProtector() {
        DataProtectorService instance = protector;
        if (instance == null) {
            throw new IllegalStateException("DataProtectorService is not initialized for JPA AttributeConverter");
        }
        return instance;
    }
}
