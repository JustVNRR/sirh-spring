package com.sirh.modules.contracts.application.ports;

import java.util.Map;

/**
 * 100% native Java contract PDF rendering interface (ADR-04).
 */
public interface PdfContractGenerator {

    void validateTemplateSyntax(String templateContent);

    byte[] renderPdf(String documentTitle, String companyHeader, String templateContent, Map<String, Object> variables);
}
