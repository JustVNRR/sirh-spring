package com.sirh.modules.humanresources.domain;

import java.util.Locale;

public enum EmployeeDocumentType {
    ID_CARD(false),
    RIB(true),
    VITAL_CARD(false),
    RESIDENCE_PROOF(false),
    DIPLOMA(false),
    RQTH_CERTIFICATE(true),
    RESIDENT_PERMIT(true),
    DRIVING_LICENSE(false),
    MEDICAL_NOTE(true),
    AMENDMENT(false),
    DISCIPLINARY_NOTICE(true),
    DEPARTURE_FORM(true),
    ONBOARDING_DOC(false),
    OTHER(false);

    private final boolean hiddenFromManager;

    EmployeeDocumentType(boolean hiddenFromManager) {
        this.hiddenFromManager = hiddenFromManager;
    }

    public boolean isHiddenFromManager() {
        return hiddenFromManager;
    }

    public static EmployeeDocumentType fromString(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new IllegalArgumentException("Document type must not be blank");
        }
        String normalized = raw.trim().replace('-', '_').replace(' ', '_').toUpperCase(Locale.ROOT);
        return switch (normalized) {
            case "ID_CARD", "IDCARD" -> ID_CARD;
            case "RIB" -> RIB;
            case "VITAL_CARD", "VITALCARD" -> VITAL_CARD;
            case "RESIDENCE_PROOF", "RESIDENCEPROOF" -> RESIDENCE_PROOF;
            case "DIPLOMA" -> DIPLOMA;
            case "RQTH_CERTIFICATE", "RQTHCERTIFICATE", "RQTH" -> RQTH_CERTIFICATE;
            case "RESIDENT_PERMIT", "RESIDENTPERMIT" -> RESIDENT_PERMIT;
            case "DRIVING_LICENSE", "DRIVINGLICENSE" -> DRIVING_LICENSE;
            case "MEDICAL_NOTE", "MEDICALNOTE" -> MEDICAL_NOTE;
            case "AMENDMENT" -> AMENDMENT;
            case "DISCIPLINARY_NOTICE", "DISCIPLINARYNOTICE" -> DISCIPLINARY_NOTICE;
            case "DEPARTURE_FORM", "DEPARTUREFORM" -> DEPARTURE_FORM;
            case "ONBOARDING_DOC", "ONBOARDINGDOC" -> ONBOARDING_DOC;
            case "OTHER" -> OTHER;
            default -> throw new IllegalArgumentException("Unknown employee document type: " + raw);
        };
    }
}
