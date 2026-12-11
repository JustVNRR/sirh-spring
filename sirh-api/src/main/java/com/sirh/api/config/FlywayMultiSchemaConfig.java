package com.sirh.api.config;

import java.util.List;
import javax.sql.DataSource;
import org.flywaydb.core.Flyway;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.jpa.autoconfigure.EntityManagerFactoryDependsOnPostProcessor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Executes isolated Flyway migrations per module MariaDB schema with dedicated flyway_schema_history tables (ADR-06)
 * strictly before Hibernate validates JPA mappings.
 */
@Configuration
public class FlywayMultiSchemaConfig {

    private static final Logger LOGGER = LoggerFactory.getLogger(FlywayMultiSchemaConfig.class);

    public record ModuleSchemaMigration(String schema, String location) {}

    private static final List<ModuleSchemaMigration> MODULE_MIGRATIONS = List.of(
            new ModuleSchemaMigration("sirh_identity", "classpath:db/migration/identity"),
            new ModuleSchemaMigration("sirh_organization", "classpath:db/migration/organization"),
            new ModuleSchemaMigration("sirh_hr", "classpath:db/migration/hr"),
            new ModuleSchemaMigration("sirh_contracts", "classpath:db/migration/contracts"),
            new ModuleSchemaMigration("sirh_health", "classpath:db/migration/health"),
            new ModuleSchemaMigration("sirh_notifications", "classpath:db/migration/notifications"),
            new ModuleSchemaMigration("sirh_internal_life", "classpath:db/migration/internallife"));

    @Bean(name = "sirhFlywayMigrator")
    public FlywayMigrationRunner sirhFlywayMigrator(DataSource dataSource) {
        FlywayMigrationRunner runner = new FlywayMigrationRunner(dataSource, MODULE_MIGRATIONS);
        runner.migrateAll();
        return runner;
    }

    @Bean
    public static EntityManagerFactoryDependsOnPostProcessor flywayBeforeJpaPostProcessor() {
        return new EntityManagerFactoryDependsOnPostProcessor("sirhFlywayMigrator");
    }

    public static final class FlywayMigrationRunner {

        private final DataSource dataSource;
        private final List<ModuleSchemaMigration> migrations;

        public FlywayMigrationRunner(DataSource dataSource, List<ModuleSchemaMigration> migrations) {
            this.dataSource = dataSource;
            this.migrations = migrations;
        }

        public void migrateAll() {
            for (ModuleSchemaMigration migration : migrations) {
                LOGGER.info("Running Flyway migration for schema={} from {}", migration.schema(), migration.location());
                Flyway.configure()
                        .dataSource(dataSource)
                        .schemas(migration.schema())
                        .defaultSchema(migration.schema())
                        .createSchemas(true)
                        .locations(migration.location())
                        .table("flyway_schema_history")
                        .baselineOnMigrate(false)
                        .load()
                        .migrate();
            }
        }
    }
}
