package com.sirh.integration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

class OrganizationIT extends AbstractIntegrationTest {

    private static final String DEMO_COMPANY_ID = "01900000-0000-7000-8000-000000000101";
    private static final String DEMO_LOCATION_PARIS_ID = "01900000-0000-7000-8000-000000000201";

    @Test
    void departmentsCompaniesLocationsAndContractTypesLifecycle() throws Exception {
        String adminJwt = loginAccessToken("admin.rh@nova-conseil.fr", "SirhDemo123!");

        // 1. Departments (9 fixed entries)
        mockMvc.perform(get("/api/v1/referentials/departments").header("Authorization", "Bearer " + adminJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(9))
                .andExpect(jsonPath("$[0].code").value("DEPT_HR"));

        // 2. Companies: invalid SIRET -> 400
        mockMvc.perform(post("/api/v1/companies")
                        .header("Authorization", "Bearer " + adminJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Bad Siret SAS",
                                "siret", "12345678901234",
                                "country", "France"))))
                .andExpect(status().isBadRequest());

        // Valid Luhn SIRET -> 201 with default Syntec
        MvcResult companyRes = mockMvc.perform(post("/api/v1/companies")
                        .header("Authorization", "Bearer " + adminJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Atelier Lyon",
                                "siret", "55210055400013",
                                "city", "Lyon",
                                "country", "France"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.slug").value("atelier-lyon"))
                .andExpect(jsonPath("$.collectiveAgreement").value("Syntec"))
                .andReturn();
        JsonNode createdCompany = objectMapper.readTree(companyRes.getResponse().getContentAsString());
        String companyId = createdCompany.get("id").asString();
        String rowVersion = createdCompany.get("rowVersion").asString();

        // Stale rowVersion -> 409 Conflict
        mockMvc.perform(put("/api/v1/companies/" + companyId)
                        .header("Authorization", "Bearer " + adminJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "name", "Atelier Lyon Renamed",
                                "siret", "55210055400013",
                                "collectiveAgreement", "Syntec",
                                "country", "France",
                                "rowVersion", "999"))))
                .andExpect(status().isConflict());

        // Valid status toggle -> 200
        mockMvc.perform(patch("/api/v1/companies/" + companyId + "/status")
                        .header("Authorization", "Bearer " + adminJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("active", false, "rowVersion", rowVersion))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.active").value(false));

        // 3. Locations: deleting seeded Siège Paris referenced by HR positions -> 409 Conflict
        mockMvc.perform(delete("/api/v1/locations/" + DEMO_LOCATION_PARIS_ID)
                        .header("Authorization", "Bearer " + adminJwt))
                .andExpect(status().isConflict());

        // Create unreferenced location -> publish -> delete 204
        MvcResult locRes = mockMvc.perform(post("/api/v1/locations")
                        .header("Authorization", "Bearer " + adminJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "companyId", DEMO_COMPANY_ID,
                                "name", "Agence Bordeaux",
                                "city", "Bordeaux",
                                "country", "France",
                                "colorCode", "#2563EB",
                                "published", false))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.published").value(false))
                .andReturn();
        JsonNode locNode = objectMapper.readTree(locRes.getResponse().getContentAsString());
        String locId = locNode.get("id").asString();

        mockMvc.perform(put("/api/v1/locations/" + locId)
                        .header("Authorization", "Bearer " + adminJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "companyId",
                                DEMO_COMPANY_ID,
                                "name",
                                "Agence Bordeaux",
                                "city",
                                "Bordeaux",
                                "country",
                                "France",
                                "colorCode",
                                "#2563EB",
                                "published",
                                true,
                                "rowVersion",
                                locNode.get("rowVersion").asString()))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.published").value(true));

        mockMvc.perform(delete("/api/v1/locations/" + locId).header("Authorization", "Bearer " + adminJwt))
                .andExpect(status().isNoContent());

        // 4. Contract types: 4 system types seeded; deleting CDI -> 403 Forbidden
        MvcResult typesRes = mockMvc.perform(
                        get("/api/v1/contract-types").header("Authorization", "Bearer " + adminJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(4))
                .andReturn();
        JsonNode typesArray = objectMapper
                .readTree(typesRes.getResponse().getContentAsString())
                .get("items");
        String cdiId = null;
        for (JsonNode t : typesArray) {
            if ("CDI".equals(t.get("code").asString())) {
                cdiId = t.get("id").asString();
            }
        }

        mockMvc.perform(delete("/api/v1/contract-types/" + cdiId).header("Authorization", "Bearer " + adminJwt))
                .andExpect(status().isForbidden());

        // Create & delete custom contract type -> 201 then 204
        MvcResult customTypeRes = mockMvc.perform(post("/api/v1/contract-types")
                        .header("Authorization", "Bearer " + adminJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of(
                                "code", "STAGE",
                                "label", "Convention de Stage"))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.isSystem").value(false))
                .andReturn();
        String stageId = objectMapper
                .readTree(customTypeRes.getResponse().getContentAsString())
                .get("id")
                .asString();

        mockMvc.perform(delete("/api/v1/contract-types/" + stageId).header("Authorization", "Bearer " + adminJwt))
                .andExpect(status().isNoContent());
    }
}
