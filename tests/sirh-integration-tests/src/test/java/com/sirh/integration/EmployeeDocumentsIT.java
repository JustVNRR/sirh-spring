package com.sirh.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MvcResult;

class EmployeeDocumentsIT extends AbstractIntegrationTest {

    private static final String DEMO_EMPLOYEE_ID = "01900000-0000-7000-8000-000000000003";
    private static final byte[] VALID_PDF_BYTES =
            "%PDF-1.4\n1 0 obj\n<<>>\nendobj\n%%EOF\n".getBytes(StandardCharsets.US_ASCII);

    @Test
    void magicBytesSensitiveAbacRqthAndEncryptedResidentPermitLifecycle() throws Exception {
        String adminJwt = loginAccessToken("admin.rh@nova-conseil.fr", "SirhDemo123!");
        String managerJwt = loginAccessToken("manager.rh@nova-conseil.fr", "SirhDemo123!");
        String employeeJwt = loginAccessToken("employe.rh@nova-conseil.fr", "SirhDemo123!");

        // 1. Spoofed PDF (plain text disguised as .pdf) -> 400 Bad Request
        MockMultipartFile fakePdf = new MockMultipartFile(
                "file", "fake.pdf", "application/pdf", "not a real pdf".getBytes(StandardCharsets.UTF_8));
        mockMvc.perform(multipart("/api/v1/employee-documents")
                        .file(fakePdf)
                        .param("employeeId", DEMO_EMPLOYEE_ID)
                        .param("category", "PERSONAL_FILE")
                        .param("documentType", "DIPLOMA")
                        .param("title", "Fake PDF")
                        .header("Authorization", "Bearer " + adminJwt))
                .andExpect(status().isBadRequest());

        // 2. Disciplinary sensitive document -> HR reads, Self & Manager get 403
        MockMultipartFile validPdf = new MockMultipartFile("file", "note.pdf", "application/pdf", VALID_PDF_BYTES);
        MvcResult discRes = mockMvc.perform(multipart("/api/v1/employee-documents")
                        .file(validPdf)
                        .param("employeeId", DEMO_EMPLOYEE_ID)
                        .param("category", "DISCIPLINARY")
                        .param("documentType", "DISCIPLINARY_NOTICE")
                        .param("title", "Rappel confidentiel")
                        .header("Authorization", "Bearer " + adminJwt))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.sensitive").value(true))
                .andReturn();
        String discId = objectMapper
                .readTree(discRes.getResponse().getContentAsString())
                .get("id")
                .asString();

        mockMvc.perform(get("/api/v1/employee-documents/" + discId).header("Authorization", "Bearer " + employeeJwt))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/v1/employee-documents/" + discId + "/file")
                        .header("Authorization", "Bearer " + managerJwt))
                .andExpect(status().isForbidden());

        // 3. RQTH without expiryDate -> 400; with expiryDate -> 201, visible to Self, 403 for Manager
        mockMvc.perform(multipart("/api/v1/employee-documents")
                        .file(validPdf)
                        .param("employeeId", DEMO_EMPLOYEE_ID)
                        .param("category", "PERSONAL_FILE")
                        .param("documentType", "RQTH_CERTIFICATE")
                        .param("title", "RQTH Incomplet")
                        .header("Authorization", "Bearer " + adminJwt))
                .andExpect(status().isBadRequest());

        MvcResult rqthRes = mockMvc.perform(multipart("/api/v1/employee-documents")
                        .file(validPdf)
                        .param("employeeId", DEMO_EMPLOYEE_ID)
                        .param("category", "PERSONAL_FILE")
                        .param("documentType", "RQTH_CERTIFICATE")
                        .param("title", "Attestation RQTH")
                        .param("rqthExpiryDate", "2028-06-30")
                        .param("rqthWorkplaceAccommodation", "Bureau assis-debout")
                        .header("Authorization", "Bearer " + adminJwt))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.rqthDetails.expiryDate").value("2028-06-30"))
                .andReturn();
        String rqthId = objectMapper
                .readTree(rqthRes.getResponse().getContentAsString())
                .get("id")
                .asString();

        mockMvc.perform(get("/api/v1/employee-documents/" + rqthId).header("Authorization", "Bearer " + employeeJwt))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/employee-documents/" + rqthId).header("Authorization", "Bearer " + managerJwt))
                .andExpect(status().isForbidden());

        // 4. Resident Permit -> permitNumber encrypted AES-256-GCM in MariaDB + download decrypted PDF
        String plainPermit = "FR-992026-XYZ";
        MvcResult permitRes = mockMvc.perform(multipart("/api/v1/employee-documents")
                        .file(validPdf)
                        .param("employeeId", DEMO_EMPLOYEE_ID)
                        .param("category", "PERSONAL_FILE")
                        .param("documentType", "RESIDENT_PERMIT")
                        .param("title", "Titre de séjour")
                        .param("residentPermitNumber", plainPermit)
                        .param("residentPermitExpiryDate", "2027-12-31")
                        .header("Authorization", "Bearer " + adminJwt))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.residentPermitDetails.permitNumber").value(plainPermit))
                .andReturn();
        String permitId = objectMapper
                .readTree(permitRes.getResponse().getContentAsString())
                .get("id")
                .asString();

        String rawPermitInDb = querySingleColumn(
                "SELECT permit_number FROM sirh_hr.resident_permit_details WHERE employee_document_id = ?", permitId);
        assertThat(rawPermitInDb).isNotBlank().isNotEqualTo(plainPermit);

        MvcResult dlRes = mockMvc.perform(get("/api/v1/employee-documents/" + permitId + "/file?download=true")
                        .header("Authorization", "Bearer " + employeeJwt))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString("attachment")))
                .andReturn();
        assertThat(dlRes.getResponse().getContentAsByteArray()).isEqualTo(VALID_PDF_BYTES);

        // Cleanup
        mockMvc.perform(delete("/api/v1/employee-documents/" + discId).header("Authorization", "Bearer " + adminJwt))
                .andExpect(status().isNoContent());
        mockMvc.perform(delete("/api/v1/employee-documents/" + rqthId).header("Authorization", "Bearer " + adminJwt))
                .andExpect(status().isNoContent());
        mockMvc.perform(delete("/api/v1/employee-documents/" + permitId).header("Authorization", "Bearer " + adminJwt))
                .andExpect(status().isNoContent());
    }

    private String querySingleColumn(String sql, String id) throws Exception {
        try (Connection conn = DriverManager.getConnection(
                        MARIADB.getJdbcUrl(), MARIADB.getUsername(), MARIADB.getPassword());
                PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getString(1) : null;
            }
        }
    }
}
