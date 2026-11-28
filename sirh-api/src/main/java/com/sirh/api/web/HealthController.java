package com.sirh.api.web;

import com.sirh.buildingblocks.application.FileStorageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.sql.DataSource;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "System", description = "Service health and readiness probes")
public class HealthController {

    private final DataSource dataSource;
    private final FileStorageService fileStorageService;

    public HealthController(DataSource dataSource, FileStorageService fileStorageService) {
        this.dataSource = dataSource;
        this.fileStorageService = fileStorageService;
    }

    @GetMapping("/health")
    @Operation(summary = "Check API, MariaDB database, and storage provider health")
    public ResponseEntity<HealthResponse> health() {
        boolean dbHealthy = checkDatabase();
        boolean storageHealthy = fileStorageService.isHealthy();
        boolean allHealthy = dbHealthy && storageHealthy;

        Map<String, String> components = new LinkedHashMap<>();
        components.put("api", "UP");
        components.put("database", dbHealthy ? "UP" : "DOWN");
        components.put("storage", storageHealthy ? "UP" : "DOWN");

        HealthResponse payload = new HealthResponse(
                allHealthy ? "UP" : "DOWN", Instant.now(), components);

        return ResponseEntity.status(allHealthy ? HttpStatus.OK : HttpStatus.SERVICE_UNAVAILABLE)
                .body(payload);
    }

    private boolean checkDatabase() {
        try (Connection conn = dataSource.getConnection();
                PreparedStatement stmt = conn.prepareStatement("SELECT 1")) {
            return stmt.execute();
        } catch (SQLException e) {
            return false;
        }
    }

    public record HealthResponse(String status, Instant timestampUtc, Map<String, String> components) {}
}
