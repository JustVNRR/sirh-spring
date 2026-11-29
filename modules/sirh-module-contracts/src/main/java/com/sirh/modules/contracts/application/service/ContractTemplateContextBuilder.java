package com.sirh.modules.contracts.application.service;

import com.sirh.buildingblocks.application.ports.HumanResourcesLookup.EmployeeContractProfile;
import com.sirh.buildingblocks.application.ports.HumanResourcesLookup.PositionDetailSummary;
import com.sirh.buildingblocks.application.ports.OrganizationLookup.CompanySummary;
import com.sirh.buildingblocks.application.ports.OrganizationLookup.ContractTypeSummary;
import com.sirh.buildingblocks.application.ports.OrganizationLookup.LocationSummary;
import com.sirh.modules.contracts.application.dto.ContractsDtos.TemplateVariableSpec;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class ContractTemplateContextBuilder {

    private static final List<TemplateVariableSpec> CATALOG = List.of(
            new TemplateVariableSpec("employee.full_name", "employee", "Prénom et nom complets", "Camille Dubois"),
            new TemplateVariableSpec("employee.first_name", "employee", "Prénom du collaborateur", "Camille"),
            new TemplateVariableSpec("employee.last_name", "employee", "Nom du collaborateur", "Dubois"),
            new TemplateVariableSpec(
                    "employee.professional_email", "employee", "Email professionnel", "cdubois@nova-conseil.fr"),
            new TemplateVariableSpec("employee.personal_email", "employee", "Email personnel", "camille@example.com"),
            new TemplateVariableSpec("employee.address", "employee", "Adresse postale", "25 Rue de Charonne, Paris"),
            new TemplateVariableSpec("employee.birth_date", "employee", "Date de naissance (ISO)", "1994-03-10"),
            new TemplateVariableSpec("company.name", "company", "Raison sociale de l'entreprise", "Nova Conseil"),
            new TemplateVariableSpec("company.siret", "company", "Numéro SIRET (14 chiffres)", "73282932000074"),
            new TemplateVariableSpec("company.collective_agreement", "company", "Convention collective", "Syntec"),
            new TemplateVariableSpec("position.job_title", "position", "Intitulé du poste", "Développeuse Full-Stack"),
            new TemplateVariableSpec("position.department", "position", "Département", "Technique"),
            new TemplateVariableSpec("position.start_at", "position", "Date de début (ISO)", "2026-01-15"),
            new TemplateVariableSpec("position.end_at", "position", "Date de fin (ISO, vide si CDI)", ""),
            new TemplateVariableSpec("position.annual_gross_salary", "position", "Salaire brut annuel (€)", "52000.00"),
            new TemplateVariableSpec("position.contract_type", "position", "Libellé du type de contrat", "CDI"),
            new TemplateVariableSpec("position.location_name", "position", "Nom du site de travail", "Siège Paris"),
            new TemplateVariableSpec("position.location_city", "position", "Ville du site", "Paris"),
            new TemplateVariableSpec("generated_date", "meta", "Date de génération (ISO)", "2026-01-15"));

    private ContractTemplateContextBuilder() {}

    public static List<TemplateVariableSpec> variableCatalog() {
        return CATALOG;
    }

    public static Map<String, Object> buildFromRealData(
            EmployeeContractProfile employee,
            CompanySummary company,
            PositionDetailSummary position,
            LocationSummary location,
            ContractTypeSummary contractType) {
        Map<String, Object> empMap = new LinkedHashMap<>();
        empMap.put("first_name", nullToEmpty(employee.firstName()));
        empMap.put("last_name", nullToEmpty(employee.lastName()));
        empMap.put("full_name", (nullToEmpty(employee.firstName()) + " " + nullToEmpty(employee.lastName())).trim());
        empMap.put("professional_email", nullToEmpty(employee.professionalEmail()));
        empMap.put("personal_email", nullToEmpty(employee.personalEmail()));
        empMap.put("address", nullToEmpty(employee.address()));
        empMap.put(
                "birth_date",
                employee.birthDate() == null ? "" : employee.birthDate().toString());

        Map<String, Object> compMap = new LinkedHashMap<>();
        compMap.put("name", nullToEmpty(company.name()));
        compMap.put("siret", nullToEmpty(company.siret()));
        compMap.put("collective_agreement", nullToEmpty(company.collectiveAgreement()));

        Map<String, Object> posMap = new LinkedHashMap<>();
        posMap.put("job_title", nullToEmpty(position.jobTitle()));
        posMap.put("department", nullToEmpty(position.department()));
        posMap.put(
                "start_at", position.startAt() == null ? "" : position.startAt().toString());
        posMap.put("end_at", position.endAt() == null ? "" : position.endAt().toString());
        posMap.put(
                "annual_gross_salary",
                position.annualGrossSalary() == null
                        ? ""
                        : position.annualGrossSalary().toPlainString());
        posMap.put("contract_type", contractType == null ? "" : nullToEmpty(contractType.label()));
        posMap.put("location_name", location == null ? "" : nullToEmpty(location.name()));
        posMap.put("location_city", location == null ? "" : nullToEmpty(location.city()));

        Map<String, Object> root = new LinkedHashMap<>();
        root.put("employee", empMap);
        root.put("company", compMap);
        root.put("position", posMap);
        root.put("generated_date", LocalDate.now().toString());
        return root;
    }

    public static Map<String, Object> buildSamplePreview(CompanySummary company, ContractTypeSummary contractType) {
        Map<String, Object> empMap = new LinkedHashMap<>();
        empMap.put("first_name", "Camille");
        empMap.put("last_name", "Dubois");
        empMap.put("full_name", "Camille Dubois");
        empMap.put("professional_email", "cdubois@nova-conseil.fr");
        empMap.put("personal_email", "camille.dubois@example.com");
        empMap.put("address", "25 Rue de Charonne, 75011 Paris");
        empMap.put("birth_date", "1994-03-10");

        Map<String, Object> compMap = new LinkedHashMap<>();
        compMap.put("name", company != null ? nullToEmpty(company.name()) : "Nova Conseil");
        compMap.put("siret", company != null ? nullToEmpty(company.siret()) : "73282932000074");
        compMap.put("collective_agreement", company != null ? nullToEmpty(company.collectiveAgreement()) : "Syntec");

        Map<String, Object> posMap = new LinkedHashMap<>();
        posMap.put("job_title", "Développeuse Full-Stack");
        posMap.put("department", "Technique");
        posMap.put("start_at", LocalDate.now().toString());
        posMap.put("end_at", "");
        posMap.put("annual_gross_salary", "52000.00");
        posMap.put("contract_type", contractType != null ? nullToEmpty(contractType.label()) : "CDI");
        posMap.put("location_name", "Siège Paris");
        posMap.put("location_city", "Paris");

        Map<String, Object> root = new LinkedHashMap<>();
        root.put("employee", empMap);
        root.put("company", compMap);
        root.put("position", posMap);
        root.put("generated_date", LocalDate.now().toString());
        return root;
    }

    private static String nullToEmpty(String value) {
        return value == null ? "" : value;
    }
}
