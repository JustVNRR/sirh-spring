package com.sirh.integration;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MvcResult;

class InternalLifeIT extends AbstractIntegrationTest {

    private static final String DEMO_COMPANY_ID = "01900000-0000-7000-8000-000000000101";
    private static final String DEMO_LOCATION_ID = "01900000-0000-7000-8000-000000000201";
    private static final byte[] VALID_PDF_BYTES =
            "%PDF-1.4\n1 0 obj\n<<>>\nendobj\n%%EOF\n".getBytes(StandardCharsets.US_ASCII);

    @Test
    void commonDocumentsWelcomeKitsStaffRepresentativesAndRseIdeasLifecycle() throws Exception {
        String adminJwt = loginAccessToken("admin.rh@nova-conseil.fr", "SirhDemo123!");
        String managerJwt = loginAccessToken("manager.rh@nova-conseil.fr", "SirhDemo123!");
        String employeeJwt = loginAccessToken("employe.rh@nova-conseil.fr", "SirhDemo123!");

        // Fetch seeded CDI and CDD contract type IDs
        MvcResult ctRes = mockMvc.perform(get("/api/v1/contract-types").header("Authorization", "Bearer " + adminJwt))
                .andExpect(status().isOk())
                .andReturn();
        var ctItems =
                objectMapper.readTree(ctRes.getResponse().getContentAsString()).get("items");
        String cdiId = null;
        String cddId = null;
        for (var item : ctItems) {
            if ("CDI".equals(item.get("code").asString())) {
                cdiId = item.get("id").asString();
            } else if ("CDD".equals(item.get("code").asString())) {
                cddId = item.get("id").asString();
            }
        }

        // 1. Common Documents: global Welcome Kit + CDI Welcome Kit + CDD Welcome Kit
        MockMultipartFile pdf = new MockMultipartFile("file", "kit.pdf", "application/pdf", VALID_PDF_BYTES);
        MvcResult globalDocRes = mockMvc.perform(multipart("/api/v1/common-documents")
                        .file(pdf)
                        .param("companyId", DEMO_COMPANY_ID)
                        .param("category", "WELCOME_KIT")
                        .param("title", "Livret Accueil Global")
                        .param("isWelcomeKit", "true")
                        .header("Authorization", "Bearer " + adminJwt))
                .andExpect(status().isCreated())
                .andReturn();
        String globalDocId = objectMapper
                .readTree(globalDocRes.getResponse().getContentAsString())
                .get("id")
                .asString();

        mockMvc.perform(multipart("/api/v1/common-documents")
                        .file(pdf)
                        .param("companyId", DEMO_COMPANY_ID)
                        .param("contractTypeId", cdiId)
                        .param("category", "WELCOME_KIT")
                        .param("title", "Livret Accueil CDI")
                        .param("isWelcomeKit", "true")
                        .header("Authorization", "Bearer " + adminJwt))
                .andExpect(status().isCreated());

        mockMvc.perform(multipart("/api/v1/common-documents")
                        .file(pdf)
                        .param("companyId", DEMO_COMPANY_ID)
                        .param("contractTypeId", cddId)
                        .param("category", "WELCOME_KIT")
                        .param("title", "Livret Accueil CDD")
                        .param("isWelcomeKit", "true")
                        .header("Authorization", "Bearer " + adminJwt))
                .andExpect(status().isCreated());

        // Employee filters welcome kits by CDI -> sees Global + CDI, NOT CDD
        mockMvc.perform(get("/api/v1/common-documents")
                        .param("isWelcomeKit", "true")
                        .param("contractTypeId", cdiId)
                        .param("archived", "false")
                        .header("Authorization", "Bearer " + employeeJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[*].title", hasItem("Livret Accueil Global")))
                .andExpect(jsonPath("$.items[*].title", hasItem("Livret Accueil CDI")))
                .andExpect(jsonPath("$.items[*].title", not(hasItem("Livret Accueil CDD"))));

        // Download & archive
        mockMvc.perform(get("/api/v1/common-documents/" + globalDocId + "/file")
                        .header("Authorization", "Bearer " + employeeJwt))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Content-Type-Options", "nosniff"));

        mockMvc.perform(patch("/api/v1/common-documents/" + globalDocId + "/archive")
                        .header("Authorization", "Bearer " + adminJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("archived", true))))
                .andExpect(status().isNoContent());

        // 2. Staff Representatives: HR creates, duplicate email -> 409, Employee reads (200) but cannot create (403)
        Map<String, Object> repPayload = Map.of(
                "companyId", DEMO_COMPANY_ID,
                "firstName", "Sophie",
                "lastName", "Bernard",
                "email", "sophie.bernard@nova-conseil.fr",
                "role", "TITULAR_CSE",
                "harassmentAdvisor", true);
        MvcResult repRes = mockMvc.perform(post("/api/v1/staff-representatives")
                        .header("Authorization", "Bearer " + adminJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(repPayload)))
                .andExpect(status().isCreated())
                .andReturn();
        String repId = objectMapper
                .readTree(repRes.getResponse().getContentAsString())
                .get("id")
                .asString();

        mockMvc.perform(post("/api/v1/staff-representatives")
                        .header("Authorization", "Bearer " + adminJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(repPayload)))
                .andExpect(status().isConflict());

        mockMvc.perform(get("/api/v1/staff-representatives")
                        .param("harassmentAdvisor", "true")
                        .header("Authorization", "Bearer " + employeeJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].email").value("sophie.bernard@nova-conseil.fr"));

        mockMvc.perform(post("/api/v1/staff-representatives")
                        .header("Authorization", "Bearer " + employeeJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(repPayload)))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/v1/staff-representatives/" + repId).header("Authorization", "Bearer " + adminJwt))
                .andExpect(status().isNoContent());

        // 3. RSE Ideas: Employee submits with encrypted PDF, Manager gets 403, Author edits SUBMITTED, HR treats ->
        // Author locked
        MockMultipartFile rseFile = new MockMultipartFile("file", "proposal.pdf", "application/pdf", VALID_PDF_BYTES);
        MvcResult ideaRes = mockMvc.perform(multipart("/api/v1/rse-ideas")
                        .file(rseFile)
                        .param("locationId", DEMO_LOCATION_ID)
                        .param("title", "Mobilité Douce")
                        .param("description", "Installer un parking vélo sécurisé")
                        .header("Authorization", "Bearer " + employeeJwt))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("SUBMITTED"))
                .andReturn();
        String ideaId = objectMapper
                .readTree(ideaRes.getResponse().getContentAsString())
                .get("id")
                .asString();
        long ideaVersion = objectMapper
                .readTree(ideaRes.getResponse().getContentAsString())
                .get("rowVersion")
                .asLong();

        // Manager cannot view another employee's RSE idea -> 403
        mockMvc.perform(get("/api/v1/rse-ideas/" + ideaId).header("Authorization", "Bearer " + managerJwt))
                .andExpect(status().isForbidden());

        // Author downloads encrypted attachment -> 200
        mockMvc.perform(get("/api/v1/rse-ideas/" + ideaId + "/file").header("Authorization", "Bearer " + employeeJwt))
                .andExpect(status().isOk())
                .andExpect(header().string("X-Content-Type-Options", "nosniff"));

        // Employee cannot treat status -> 403
        mockMvc.perform(patch("/api/v1/rse-ideas/" + ideaId + "/status")
                        .header("Authorization", "Bearer " + employeeJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("status", "IN_REVIEW", "hrComment", "No"))))
                .andExpect(status().isForbidden());

        // HR treats idea -> IN_REVIEW
        mockMvc.perform(patch("/api/v1/rse-ideas/" + ideaId + "/status")
                        .header("Authorization", "Bearer " + adminJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                Map.of("status", "IN_REVIEW", "hrComment", "Étude budget en cours"))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_REVIEW"));

        // Author receives an in-app RseUpdate notification
        mockMvc.perform(get("/api/v1/notifications")
                        .param("category", "rseUpdate")
                        .header("Authorization", "Bearer " + employeeJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].category").value("rseUpdate"))
                .andExpect(jsonPath("$.items[0].referenceEntity").value("RseIdea"))
                .andExpect(jsonPath("$.items[0].referenceId").value(ideaId))
                .andExpect(jsonPath("$.items[0].emailSent").value(false))
                .andExpect(jsonPath("$.items[0].isRead").value(false))
                .andExpect(
                        jsonPath("$.items[0].content").value(org.hamcrest.Matchers.containsString("En cours d'étude")));

        // Author now locked from editing (409) and deleting (403)
        mockMvc.perform(multipart("/api/v1/rse-ideas/" + ideaId)
                        .with(req -> {
                            req.setMethod("PUT");
                            return req;
                        })
                        .param("locationId", DEMO_LOCATION_ID)
                        .param("title", "Modification tardive")
                        .param("description", "Texte")
                        .param("rowVersion", String.valueOf(ideaVersion + 1))
                        .header("Authorization", "Bearer " + employeeJwt))
                .andExpect(status().isConflict());

        mockMvc.perform(delete("/api/v1/rse-ideas/" + ideaId).header("Authorization", "Bearer " + employeeJwt))
                .andExpect(status().isForbidden());

        // HR deletes idea cleanly -> 204
        mockMvc.perform(delete("/api/v1/rse-ideas/" + ideaId).header("Authorization", "Bearer " + adminJwt))
                .andExpect(status().isNoContent());
    }
}
