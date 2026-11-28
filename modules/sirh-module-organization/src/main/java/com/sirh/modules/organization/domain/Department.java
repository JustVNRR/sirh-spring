package com.sirh.modules.organization.domain;

public enum Department {
    DEPT_HR("Ressources Humaines"),
    DEPT_ENGINEERING("Ingénierie & Tech"),
    DEPT_SALES("Commercial & Ventes"),
    DEPT_MARKETING("Marketing & Communication"),
    DEPT_FINANCE("Finance & Comptabilité"),
    DEPT_OPERATIONS("Opérations & Delivery"),
    DEPT_LEGAL("Juridique & Conformité"),
    DEPT_SUPPORT("Support & Relation Client"),
    DEPT_MANAGEMENT("Direction Générale");

    private final String label;

    Department(String label) {
        this.label = label;
    }

    public String getLabel() {
        return label;
    }
}
