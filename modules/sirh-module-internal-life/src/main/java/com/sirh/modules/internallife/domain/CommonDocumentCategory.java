package com.sirh.modules.internallife.domain;

public enum CommonDocumentCategory {
    INTERNAL_REGULATION(false),
    COLLECTIVE_AGREEMENT(false),
    CHARTER(false),
    WELCOME_KIT(false),
    HR_PROCESS(false),
    CSE_PV(true),
    CSE_BDE(true),
    HARASSMENT_BEST_PRACTICES(true),
    OTHER(false);

    private final boolean cseCategory;

    CommonDocumentCategory(boolean cseCategory) {
        this.cseCategory = cseCategory;
    }

    public boolean isCseCategory() {
        return cseCategory;
    }
}
