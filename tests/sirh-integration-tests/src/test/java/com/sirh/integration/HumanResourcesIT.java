package com.sirh.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

class HumanResourcesIT extends AbstractIntegrationTest {

    private static final String DEMO_ADMIN_ID = "01900000-0000-7000-8000-000000000001";
    private static final String DEMO_MANAGER_ID = "01900000-0000-7000-8000-000000000002";
    private static final String DEMO_EMPLOYEE_ID = "01900000-0000-7000-8000-000000000003";
    private static final String DEMO_COMPANY_ID = "01900000-0000-7000-8000-000000000101";
    private static final String DEMO_LOCATION_PARIS_ID = "01900000-0000-7000-8000-000000000201";

    @Test
    void abacProjectionsEncryptionAtRestEmergencyContactsAndPositions() throws Exception {
        String adminJwt = loginAccessToken("admin.rh@nova-conseil.fr", "SirhDemo123!");
        String managerJwt = loginAccessToken("manager.rh@nova-conseil.fr", "SirhDemo123!");
        String employeeJwt = loginAccessToken("employe.rh@nova-conseil.fr", "SirhDemo123!");

        // 1. /auth/me now exposes seeded activePosition via HumanResourcesLookup
        mockMvc.perform(get("/api/v1/auth/me").header("Authorization", "Bearer " + employeeJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.activePosition.jobTitle").value("Développeuse Full-Stack"))
                .andExpect(jsonPath("$.activePosition.managerId").value(DEMO_MANAGER_ID));

        // 2. ABAC EmployeeRead: Manager sees Camille without sensitive PII, cannot read Marie (403)
        mockMvc.perform(get("/api/v1/employees/" + DEMO_EMPLOYEE_ID).header("Authorization", "Bearer " + managerJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.professionalEmail").value("employe.rh@nova-conseil.fr"))
                .andExpect(jsonPath("$.nationalId").value(nullValue()))
                .andExpect(jsonPath("$.personalEmail").value(nullValue()))
                .andExpect(jsonPath("$.personalPhone").value(nullValue()))
                .andExpect(jsonPath("$.address").value(nullValue()));

        mockMvc.perform(get("/api/v1/employees/" + DEMO_ADMIN_ID).header("Authorization", "Bearer " + managerJwt))
                .andExpect(status().isForbidden());

        // Self sees own sensitive PII; cannot read manager (403)
        mockMvc.perform(get("/api/v1/employees/" + DEMO_EMPLOYEE_ID).header("Authorization", "Bearer " + employeeJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nationalId").value("294037555566677"));

        mockMvc.perform(get("/api/v1/employees/" + DEMO_MANAGER_ID).header("Authorization", "Bearer " + employeeJwt))
                .andExpect(status().isForbidden());

        // 3. Create new employee -> pro email generated + nationalId encrypted in DB + deactivate/activate
        String plainNationalId = "190017599988877";
        MvcResult empRes = mockMvc.perform(post("/api/v1/employees")
                        .header("Authorization", "Bearer " + adminJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "companyId", DEMO_COMPANY_ID,
                                "firstName", "Lucas",
                                "lastName", "Bernard",
                                "personalEmail", "lucas.bernard@perso.example",
                                "nationalId", plainNationalId,
                                "initialPassword", "LucasSecret#2026!",
                                "roles", List.of("EMPLOYEE")))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.professionalEmail").value("lbernard@nova-conseil.fr"))
                .andExpect(jsonPath("$.nationalId").value(plainNationalId))
                .andReturn();
        String lucasId = objectMapper
                .readTree(empRes.getResponse().getContentAsString())
                .get("id")
                .asString();

        // Verify AES-256-GCM ciphertext stored in MariaDB (not plaintext)
        String rawNationalIdInDb = querySingleColumn("SELECT national_id FROM sirh_hr.employees WHERE id = ?", lucasId);
        assertThat(rawNationalIdInDb).isNotBlank().isNotEqualTo(plainNationalId);

        // Deactivate Lucas -> login fails; Activate -> login succeeds
        mockMvc.perform(post("/api/v1/employees/" + lucasId + "/deactivate")
                        .header("Authorization", "Bearer " + adminJwt))
                .andExpect(status().isNoContent());

        mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                Map.of("email", "lbernard@nova-conseil.fr", "password", "LucasSecret#2026!"))))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/v1/employees/" + lucasId + "/activate")
                        .header("Authorization", "Bearer " + adminJwt))
                .andExpect(status().isNoContent());

        // 4. Emergency contacts: max 2 allowed, 3rd -> 422, encrypted in DB
        MvcResult c1 = mockMvc.perform(post("/api/v1/employees/" + DEMO_EMPLOYEE_ID + "/emergency-contacts")
                        .header("Authorization", "Bearer " + employeeJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "firstName", "Claire",
                                "lastName", "Dubois",
                                "relationship", "Mère",
                                "phoneNumber", "+33699887766"))))
                .andExpect(status().isCreated())
                .andReturn();
        String c1Id = objectMapper
                .readTree(c1.getResponse().getContentAsString())
                .get("id")
                .asString();

        String rawPhoneInDb =
                querySingleColumn("SELECT phone_number FROM sirh_hr.emergency_contacts WHERE id = ?", c1Id);
        assertThat(rawPhoneInDb).isNotBlank().isNotEqualTo("+33699887766");

        MvcResult c2 = mockMvc.perform(post("/api/v1/employees/" + DEMO_EMPLOYEE_ID + "/emergency-contacts")
                        .header("Authorization", "Bearer " + employeeJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "firstName", "Marc",
                                "lastName", "Dubois",
                                "relationship", "Père",
                                "phoneNumber", "+33611223344"))))
                .andExpect(status().isCreated())
                .andReturn();
        String c2Id = objectMapper
                .readTree(c2.getResponse().getContentAsString())
                .get("id")
                .asString();

        mockMvc.perform(post("/api/v1/employees/" + DEMO_EMPLOYEE_ID + "/emergency-contacts")
                        .header("Authorization", "Bearer " + employeeJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "firstName", "Troisieme",
                                "lastName", "Contact",
                                "relationship", "Ami",
                                "phoneNumber", "+33655443322"))))
                .andExpect(status().isUnprocessableContent());

        mockMvc.perform(delete("/api/v1/emergency-contacts/" + c1Id).header("Authorization", "Bearer " + employeeJwt))
                .andExpect(status().isNoContent());
        mockMvc.perform(delete("/api/v1/emergency-contacts/" + c2Id).header("Authorization", "Bearer " + employeeJwt))
                .andExpect(status().isNoContent());

        // 5. Positions: find CDI id, create valid position for Lucas, then delete (204)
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

        MvcResult posRes = mockMvc.perform(post("/api/v1/positions")
                        .header("Authorization", "Bearer " + adminJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "employeeId", lucasId,
                                "companyId", DEMO_COMPANY_ID,
                                "locationId", DEMO_LOCATION_PARIS_ID,
                                "contractTypeId", cdiId,
                                "managerId", DEMO_MANAGER_ID,
                                "jobTitle", "Ingénieur QA",
                                "department", "Technique",
                                "startAt", "2026-01-15",
                                "annualGrossSalary", 48000))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.jobTitle").value("Ingénieur QA"))
                .andReturn();
        String posId = objectMapper
                .readTree(posRes.getResponse().getContentAsString())
                .get("id")
                .asString();

        mockMvc.perform(get("/api/v1/employees/" + lucasId + "/positions")
                        .header("Authorization", "Bearer " + managerJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));

        mockMvc.perform(delete("/api/v1/positions/" + posId).header("Authorization", "Bearer " + adminJwt))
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
