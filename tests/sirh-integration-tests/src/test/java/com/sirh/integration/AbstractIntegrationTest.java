package com.sirh.integration;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sirh.api.SirhApplication;
import com.sirh.api.filter.AuthRateLimitFilter;
import com.sirh.buildingblocks.application.EmailMessage;
import com.sirh.buildingblocks.application.EmailService;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.testcontainers.mariadb.MariaDBContainer;
import tools.jackson.databind.ObjectMapper;

@SpringBootTest(
        classes = {SirhApplication.class, AbstractIntegrationTest.TestMailConfig.class},
        webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@AutoConfigureMockMvc
@ActiveProfiles("test")
public abstract class AbstractIntegrationTest {

    static final MariaDBContainer MARIADB = new MariaDBContainer("mariadb:11")
            .withDatabaseName("sirh_identity")
            .withUsername("root")
            .withPassword("sirh_test_root");

    private static final Path TEST_STORAGE_DIR;

    static {
        MARIADB.start();
        createIsolatedSchemas();
        try {
            TEST_STORAGE_DIR = Files.createTempDirectory("sirh-it-storage-");
        } catch (IOException e) {
            throw new IllegalStateException("Failed to create temp storage dir for integration tests", e);
        }
    }

    private static void createIsolatedSchemas() {
        List<String> schemas = List.of(
                "sirh_identity",
                "sirh_organization",
                "sirh_hr",
                "sirh_contracts",
                "sirh_health",
                "sirh_notifications",
                "sirh_internal_life");
        try (Connection conn = DriverManager.getConnection(
                        MARIADB.getJdbcUrl(), MARIADB.getUsername(), MARIADB.getPassword());
                Statement stmt = conn.createStatement()) {
            for (String schema : schemas) {
                stmt.execute("CREATE DATABASE IF NOT EXISTS `"
                        + schema
                        + "` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci");
            }
        } catch (Exception e) {
            throw new IllegalStateException("Failed to initialize 6 MariaDB schemas for integration tests", e);
        }
    }

    @DynamicPropertySource
    static void registerDynamicProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", MARIADB::getJdbcUrl);
        registry.add("spring.datasource.username", MARIADB::getUsername);
        registry.add("spring.datasource.password", MARIADB::getPassword);
        registry.add("sirh.jwt.signing-key", () -> "integration-test-jwt-signing-key-at-least-32-chars!!");
        registry.add("sirh.encryption.master-key", () -> "integration-test-distinct-aes256-master-key-32-chars!");
        registry.add(
                "sirh.storage.local-root-path",
                () -> TEST_STORAGE_DIR.toAbsolutePath().toString());
        registry.add("sirh.identity.seed-demo-data", () -> "true");
        registry.add("sirh.organization.seed-demo-data", () -> "true");
        registry.add("sirh.hr.seed-demo-data", () -> "true");
        registry.add("sirh.rate-limit.auth.max-requests", () -> "15");
        registry.add("sirh.health.reminders.enabled", () -> "false");
        registry.add("sirh.notifications.email-retry.enabled", () -> "false");
        registry.add("springdoc.swagger-ui.enabled", () -> "true");
    }

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    protected ObjectMapper objectMapper;

    @Autowired
    protected CapturingEmailService capturingEmailService;

    @Autowired
    protected AuthRateLimitFilter authRateLimitFilter;

    @BeforeEach
    void resetPerTestState() {
        capturingEmailService.clear();
        authRateLimitFilter.resetBuckets();
    }

    protected String loginAccessToken(String email, String password) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(Map.of("email", email, "password", password))))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper
                .readTree(result.getResponse().getContentAsString())
                .get("accessToken")
                .asString();
    }

    @TestConfiguration
    public static class TestMailConfig {

        @Bean
        @Primary
        public CapturingEmailService capturingEmailService() {
            return new CapturingEmailService();
        }
    }

    public static class CapturingEmailService implements EmailService {

        private final List<EmailMessage> sent = new CopyOnWriteArrayList<>();
        private volatile RuntimeException nextFailure;

        @Override
        public void send(EmailMessage message) {
            RuntimeException failure = nextFailure;
            if (failure != null) {
                throw failure;
            }
            sent.add(message);
        }

        public void failWith(RuntimeException failure) {
            this.nextFailure = failure;
        }

        public void clearFailure() {
            this.nextFailure = null;
        }

        public List<EmailMessage> getSent() {
            return List.copyOf(sent);
        }

        public void clear() {
            nextFailure = null;
            sent.clear();
        }
    }
}
