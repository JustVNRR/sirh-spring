package com.sirh.integration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;

class OnboardingQuizzesIT extends AbstractIntegrationTest {

    private static final String DEMO_COMPANY_ID = "01900000-0000-7000-8000-000000000101";

    @Test
    void fullQuizLifecycleAntiLeakageAbacAndServerSideGrading() throws Exception {
        String adminJwt = loginAccessToken("admin.rh@nova-conseil.fr", "SirhDemo123!");
        String managerJwt = loginAccessToken("manager.rh@nova-conseil.fr", "SirhDemo123!");
        String employeeJwt = loginAccessToken("employe.rh@nova-conseil.fr", "SirhDemo123!");

        // 1. HR creates an invalid draft quiz (SINGLE_CHOICE with 2 correct answers)
        Map<String, Object> invalidDraft = Map.of(
                "companyId",
                DEMO_COMPANY_ID,
                "title",
                "QCM Intégration Sécurité",
                "description",
                "Parcours nouvel arrivant",
                "passingScorePercent",
                80,
                "questions",
                List.of(Map.of(
                        "questionType", "SINGLE_CHOICE",
                        "prompt", "Numéro d'urgence ?",
                        "explanation", "Le 112 est valable dans toute l'UE.",
                        "displayOrder", 1,
                        "choices",
                                List.of(
                                        Map.of("label", "112", "isCorrect", true, "displayOrder", 1),
                                        Map.of("label", "999", "isCorrect", true, "displayOrder", 2)))));

        MvcResult createRes = mockMvc.perform(post("/api/v1/onboarding-quizzes")
                        .header("Authorization", "Bearer " + adminJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalidDraft)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.published").value(false))
                .andReturn();
        JsonNode created = objectMapper.readTree(createRes.getResponse().getContentAsString());
        String quizId = created.get("id").asString();
        long rowVersion = created.get("rowVersion").asLong();

        // 2. Attempting to publish invalid quiz fails with 400
        mockMvc.perform(patch("/api/v1/onboarding-quizzes/" + quizId + "/publish")
                        .header("Authorization", "Bearer " + adminJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("published", true))))
                .andExpect(status().isBadRequest());

        // 3. HR updates quiz with valid SINGLE_CHOICE + MULTIPLE_CHOICE questions
        Map<String, Object> validUpdate = Map.of(
                "companyId",
                DEMO_COMPANY_ID,
                "title",
                "QCM Intégration Sécurité",
                "description",
                "Parcours nouvel arrivant validé",
                "passingScorePercent",
                80,
                "rowVersion",
                rowVersion,
                "questions",
                List.of(
                        Map.of(
                                "questionType", "SINGLE_CHOICE",
                                "prompt", "Numéro d'urgence européen ?",
                                "explanation", "Le 112 est valable dans toute l'UE.",
                                "displayOrder", 1,
                                "choices",
                                        List.of(
                                                Map.of("label", "112", "isCorrect", true, "displayOrder", 1),
                                                Map.of("label", "999", "isCorrect", false, "displayOrder", 2))),
                        Map.of(
                                "questionType", "MULTIPLE_CHOICE",
                                "prompt", "Bonnes pratiques sécurité ?",
                                "explanation", "Activer le MFA et verrouiller son poste.",
                                "displayOrder", 2,
                                "choices",
                                        List.of(
                                                Map.of("label", "Activer MFA", "isCorrect", true, "displayOrder", 1),
                                                Map.of(
                                                        "label",
                                                        "Verrouiller sa session",
                                                        "isCorrect",
                                                        true,
                                                        "displayOrder",
                                                        2),
                                                Map.of(
                                                        "label",
                                                        "Partager son mot de passe",
                                                        "isCorrect",
                                                        false,
                                                        "displayOrder",
                                                        3)))));

        MvcResult updatedRes = mockMvc.perform(put("/api/v1/onboarding-quizzes/" + quizId)
                        .header("Authorization", "Bearer " + adminJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(validUpdate)))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode updated = objectMapper.readTree(updatedRes.getResponse().getContentAsString());

        // 4. HR publishes quiz -> 200
        mockMvc.perform(patch("/api/v1/onboarding-quizzes/" + quizId + "/publish")
                        .header("Authorization", "Bearer " + adminJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("published", true))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.published").value(true));

        // 5. Anti-leakage: Employee GET /{id} omits isCorrect & explanation; HR GET /{id} includes them
        mockMvc.perform(get("/api/v1/onboarding-quizzes/" + quizId).header("Authorization", "Bearer " + employeeJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.questions[0].isCorrect").doesNotExist())
                .andExpect(jsonPath("$.questions[0].explanation").doesNotExist())
                .andExpect(jsonPath("$.questions[0].choices[0].isCorrect").doesNotExist());

        mockMvc.perform(get("/api/v1/onboarding-quizzes/" + quizId).header("Authorization", "Bearer " + adminJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.questions[0].explanation").value("Le 112 est valable dans toute l'UE."))
                .andExpect(jsonPath("$.questions[0].choices[0].isCorrect").value(true));

        // 6. Employee starts attempt -> 201 and ZERO isCorrect field anywhere in JSON
        MvcResult startRes = mockMvc.perform(post("/api/v1/onboarding-quizzes/" + quizId + "/attempts")
                        .header("Authorization", "Bearer " + employeeJwt))
                .andExpect(status().isCreated())
                .andReturn();
        String startBody = startRes.getResponse().getContentAsString();
        assertThat(startBody).doesNotContain("isCorrect");

        JsonNode started = objectMapper.readTree(startBody);
        String attemptId = started.get("attemptId").asString();

        String q1Id = updated.get("questions").get(0).get("id").asString();
        String q1Ok =
                updated.get("questions").get(0).get("choices").get(0).get("id").asString();
        String q2Id = updated.get("questions").get(1).get("id").asString();
        String q2Ok1 =
                updated.get("questions").get(1).get("choices").get(0).get("id").asString();
        String q2Ok2 =
                updated.get("questions").get(1).get("choices").get(1).get("id").asString();

        Map<String, Object> submitPayload = Map.of(
                "answers",
                List.of(
                        Map.of("questionId", q1Id, "selectedChoiceIds", List.of(q1Ok)),
                        Map.of("questionId", q2Id, "selectedChoiceIds", List.of(q2Ok1, q2Ok2))));

        // 7. ABAC AttemptOwner: Manager cannot submit Employee's attempt -> 403
        mockMvc.perform(post("/api/v1/onboarding-quizzes/attempts/" + attemptId + "/submit")
                        .header("Authorization", "Bearer " + managerJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(submitPayload)))
                .andExpect(status().isForbidden());

        // 8. Employee submits valid answers -> 200, score 100%, passed true, full corrections returned
        mockMvc.perform(post("/api/v1/onboarding-quizzes/attempts/" + attemptId + "/submit")
                        .header("Authorization", "Bearer " + employeeJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(submitPayload)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.scorePercent").value(100.0))
                .andExpect(jsonPath("$.correctAnswers").value(2))
                .andExpect(jsonPath("$.passed").value(true))
                .andExpect(jsonPath("$.corrections.length()").value(2))
                .andExpect(jsonPath("$.corrections[0].explanation").value("Le 112 est valable dans toute l'UE."));

        // 9. Double-submit blocked -> 409 Conflict
        mockMvc.perform(post("/api/v1/onboarding-quizzes/attempts/" + attemptId + "/submit")
                        .header("Authorization", "Bearer " + employeeJwt)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(submitPayload)))
                .andExpect(status().isConflict());

        // 10. Attempts history visible to Employee (Self) and HR (all)
        mockMvc.perform(get("/api/v1/onboarding-quizzes/" + quizId + "/attempts")
                        .header("Authorization", "Bearer " + employeeJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].passed").value(true));

        mockMvc.perform(get("/api/v1/onboarding-quizzes/" + quizId + "/attempts")
                        .header("Authorization", "Bearer " + adminJwt))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1));

        // 11. HR deletes quiz (cascades questions/choices/attempts) -> 204
        mockMvc.perform(delete("/api/v1/onboarding-quizzes/" + quizId).header("Authorization", "Bearer " + adminJwt))
                .andExpect(status().isNoContent());
    }
}
