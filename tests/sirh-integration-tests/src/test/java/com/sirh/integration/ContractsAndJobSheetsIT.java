package com.sirh.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MvcResult;

class ContractsAndJobSheetsIT extends AbstractIntegrationTest {

    private static final String DEMO_COMPANY_ID = "01900000-0000-7000-8000-000000000101";
    private static final String DEMO_EMPLOYEE_POSITION_ID = "01900000-0000-7000-8000-000000000303";
    private static final byte[] VALID_PDF_BYTES =
            "%PDF-1.4\n1 0 obj\n<<>>\nendobj\n%%EOF\n".getBytes(StandardCharsets.US_ASCII);

    @Test
    void nativePdfPreviewGenerationAbacPositionConflictAndJobSheets() throws Exception {
        String adminJwt = loginAccessToken("admin.rh@nova-conseil.fr", "SirhDemo123!");
        String managerJwt = loginAccessToken("manager.rh@nova-conseil.fr", "SirhDemo123!");
        String employeeJwt = loginAccessToken("employe.rh@nova-conseil.fr", "SirhDemo123!");

        // Fetch seeded CDI contract type ID
        MvcResult typesRes = mockMvc.perform(
                        get("/api/v1/contract-types").header("Authorization", "Bearer " + adminJwt))
                .andExpect(status().isOk())
                .andReturn();
        String cdiId = objectMapper
                .readTree(typesRes.getResponse().getContentAsString())
                .get("items")
                .get(0)
                .get("id")
                .asString();

        // 1. Template variables catalog
        mockMvc.perform(get("/api/v1/contract-models/variables").header("Authorization", "Bearer " + adminJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].key").value("employee.full_name"));

        // 2. Invalid Pebble template syntax -> 400
        mockMvc.perform(post("/api/v1/contract-models")
                        .header("Authorization", "Bearer " + adminJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "companyId",
                                DEMO_COMPANY_ID,
                                "contractTypeId",
                                cdiId,
                                "name",
                                "Broken Model",
                                "templateContent",
                                "{% if employee.full_name %} unclosed"))))
                .andExpect(status().isBadRequest());

        // 3. Create valid ContractModel -> 201
        MvcResult modelRes = mockMvc.perform(
                        post("/api/v1/contract-models")
                                .header("Authorization", "Bearer " + adminJwt)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(
                                        objectMapper.writeValueAsString(
                                                Map.of(
                                                        "companyId",
                                                        DEMO_COMPANY_ID,
                                                        "contractTypeId",
                                                        cdiId,
                                                        "name",
                                                        "CDI Standard IT",
                                                        "templateContent",
                                                        "# Contrat {{ position.contract_type }}\n\nEntre **{{ company.name }}** et **{{ employee.full_name }}**."))))
                .andExpect(status().isCreated())
                .andReturn();
        String modelId = objectMapper
                .readTree(modelRes.getResponse().getContentAsString())
                .get("id")
                .asString();

        // 4. Live native PDF preview (no persistence) -> 200 application/pdf with %PDF- magic bytes
        MvcResult previewRes = mockMvc.perform(post("/api/v1/contract-models/" + modelId + "/preview")
                        .header("Authorization", "Bearer " + adminJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("positionId", DEMO_EMPLOYEE_POSITION_ID))))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andReturn();
        byte[] previewBytes = previewRes.getResponse().getContentAsByteArray();
        assertThat(new String(previewBytes, 0, 5, StandardCharsets.US_ASCII)).isEqualTo("%PDF-");

        // 5. Generate & store encrypted contract PDF for Camille's position -> 201; duplicate -> 409
        MvcResult genRes = mockMvc.perform(post("/api/v1/contracts/generate")
                        .header("Authorization", "Bearer " + adminJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "contractModelId", modelId,
                                "positionId", DEMO_EMPLOYEE_POSITION_ID,
                                "title", "CDI Camille Dubois"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.generated").value(true))
                .andExpect(jsonPath("$.status").value("DRAFT"))
                .andReturn();
        String contractId = objectMapper
                .readTree(genRes.getResponse().getContentAsString())
                .get("id")
                .asString();

        mockMvc.perform(post("/api/v1/contracts/generate")
                        .header("Authorization", "Bearer " + adminJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "contractModelId", modelId,
                                "positionId", DEMO_EMPLOYEE_POSITION_ID))))
                .andExpect(status().isConflict());

        // 6. Cross-module PositionReferenceChecker blocks deleting position with contract -> 409
        mockMvc.perform(delete("/api/v1/positions/" + DEMO_EMPLOYEE_POSITION_ID)
                        .header("Authorization", "Bearer " + adminJwt))
                .andExpect(status().isConflict());

        // 7. ABAC ContractRead: Self downloads decrypted PDF (200), Manager gets 403
        MvcResult empPdfRes = mockMvc.perform(get("/api/v1/contracts/" + contractId + "/file")
                        .header("Authorization", "Bearer " + employeeJwt))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.APPLICATION_PDF))
                .andReturn();
        assertThat(new String(empPdfRes.getResponse().getContentAsByteArray(), 0, 5, StandardCharsets.US_ASCII))
                .isEqualTo("%PDF-");

        mockMvc.perform(get("/api/v1/contracts/by-position/" + DEMO_EMPLOYEE_POSITION_ID)
                        .header("Authorization", "Bearer " + managerJwt))
                .andExpect(status().isForbidden());

        // 8. JobSheet: create PDF -> 201, duplicate -> 409, Manager CAN read & download (200)
        MockMultipartFile sheetFile =
                new MockMultipartFile("file", "fiche-dev.pdf", "application/pdf", VALID_PDF_BYTES);
        MvcResult sheetRes = mockMvc.perform(multipart("/api/v1/job-sheets")
                        .file(sheetFile)
                        .param("positionId", DEMO_EMPLOYEE_POSITION_ID)
                        .param("title", "Fiche Développeuse Full-Stack")
                        .param("summary", "Conception Java 21 / React")
                        .header("Authorization", "Bearer " + adminJwt))
                .andExpect(status().isCreated())
                .andReturn();
        String sheetId = objectMapper
                .readTree(sheetRes.getResponse().getContentAsString())
                .get("id")
                .asString();

        mockMvc.perform(get("/api/v1/job-sheets/by-position/" + DEMO_EMPLOYEE_POSITION_ID)
                        .header("Authorization", "Bearer " + managerJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Fiche Développeuse Full-Stack"));

        MvcResult mgrSheetPdf = mockMvc.perform(
                        get("/api/v1/job-sheets/" + sheetId + "/file").header("Authorization", "Bearer " + managerJwt))
                .andExpect(status().isOk())
                .andReturn();
        assertThat(mgrSheetPdf.getResponse().getContentAsByteArray()).isEqualTo(VALID_PDF_BYTES);

        // Cleanup
        mockMvc.perform(delete("/api/v1/job-sheets/" + sheetId).header("Authorization", "Bearer " + adminJwt))
                .andExpect(status().isNoContent());
        mockMvc.perform(delete("/api/v1/contracts/" + contractId).header("Authorization", "Bearer " + adminJwt))
                .andExpect(status().isNoContent());
        mockMvc.perform(delete("/api/v1/contract-models/" + modelId).header("Authorization", "Bearer " + adminJwt))
                .andExpect(status().isNoContent());
    }
}
