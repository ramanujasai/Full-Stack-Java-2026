package com.sample.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeansException;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.beans.factory.config.BeanDefinition;
import org.springframework.beans.factory.config.BeanFactoryPostProcessor;
import org.springframework.beans.factory.config.ConfigurableListableBeanFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import javax.sql.DataSource;
import java.sql.*;
import java.util.*;

/**
 * Migrates legacy single-variant / single-role OpenPath tables before Hibernate
 * initializes EntityManagerFactory so existing database records (resources,
 * reviews, bookmarks, enrollments, progress, users) are preserved intact.
 */
@Configuration
public class SchemaMigrationConfig {

    private static final Logger log = LoggerFactory.getLogger(SchemaMigrationConfig.class);

    @Bean
    public static BeanFactoryPostProcessor entityManagerMigrationDependency() {
        return (ConfigurableListableBeanFactory beanFactory) -> {
            if (beanFactory.containsBeanDefinition("entityManagerFactory")) {
                BeanDefinition emf = beanFactory.getBeanDefinition("entityManagerFactory");
                String[] existing = emf.getDependsOn();
                List<String> updated = existing != null ? new ArrayList<>(Arrays.asList(existing)) : new ArrayList<>();
                if (!updated.contains("openPathSchemaMigrator")) {
                    updated.add("openPathSchemaMigrator");
                }
                emf.setDependsOn(updated.toArray(new String[0]));
            }
        };
    }

    @Bean(name = "openPathSchemaMigrator")
    public Object openPathSchemaMigrator(
            DataSource dataSource,
            @Value("${app.resource.low-bandwidth-max-mb:10.0}") double lowBandwidthMaxMb) {
        try (Connection conn = dataSource.getConnection()) {
            String product = conn.getMetaData().getDatabaseProductName();
            if (product == null || !product.toLowerCase(Locale.ROOT).contains("mysql")) {
                return Boolean.TRUE;
            }
            String schema = conn.getCatalog();
            if (schema == null || schema.isBlank()) {
                return Boolean.TRUE;
            }

            migrateUsersAndRoles(conn, schema);
            migrateLearningResourcesAndVariants(conn, schema, lowBandwidthMaxMb);
            migrateReviews(conn, schema);
            migrateLearnerForeignKeyColumn(conn, schema, "bookmarks");
            migrateLearnerForeignKeyColumn(conn, schema, "enrollments");
            migrateProgressLearner(conn, schema);
        } catch (Exception ex) {
            log.warn("Pre-Hibernate schema migration skipped or partially applied: {}", ex.getMessage());
        }
        return Boolean.TRUE;
    }

    private void migrateUsersAndRoles(Connection conn, String schema) throws SQLException {
        if (!tableExists(conn, schema, "users")) {
            return;
        }
        // Ensure users.role supports comma-separated multi-role strings (e.g. LEARNER,CONTRIBUTOR,REVIEWER,ADMIN)
        execute(conn, "ALTER TABLE users MODIFY COLUMN role VARCHAR(120) NOT NULL DEFAULT 'LEARNER'");
        if (tableExists(conn, schema, "user_roles")) {
            execute(conn, """
                    UPDATE users u
                    SET u.role = (
                        SELECT GROUP_CONCAT(DISTINCT ur.role ORDER BY FIELD(ur.role, 'LEARNER', 'CONTRIBUTOR', 'REVIEWER', 'ADMIN') SEPARATOR ',')
                        FROM user_roles ur
                        WHERE ur.user_id = u.id
                    )
                    WHERE EXISTS (SELECT 1 FROM user_roles ur WHERE ur.user_id = u.id)
                    """);
            execute(conn, "DROP TABLE IF EXISTS user_roles");
        }
    }

    private void migrateLearningResourcesAndVariants(Connection conn, String schema, double lowBandwidthMaxMb)
            throws SQLException {
        if (!tableExists(conn, schema, "learning_resources")) {
            return;
        }

        // 1. Ensure contributor_id exists and backfill from legacy created_by
        if (!columnExists(conn, schema, "learning_resources", "contributor_id")) {
            execute(conn, "ALTER TABLE learning_resources ADD COLUMN contributor_id INT NULL");
        }
        if (columnExists(conn, schema, "learning_resources", "created_by")) {
            execute(conn, """
                    UPDATE learning_resources
                    SET contributor_id = created_by
                    WHERE (contributor_id IS NULL OR contributor_id = 0)
                      AND created_by IS NOT NULL AND created_by > 0
                    """);
        }

        // 2. Convert status ENUM to VARCHAR(30) and normalize legacy values
        execute(conn, "ALTER TABLE learning_resources MODIFY COLUMN status VARCHAR(30) NOT NULL DEFAULT 'PENDING_REVIEW'");
        execute(conn, "UPDATE learning_resources SET status = 'PENDING_REVIEW' WHERE status = 'SUBMITTED'");
        execute(conn, "UPDATE learning_resources SET status = 'REJECTED' WHERE status IN ('CHANGES_REQUESTED', 'ARCHIVED')");

        // 3. Ensure resource_language_variants table exists
        execute(conn, """
                CREATE TABLE IF NOT EXISTS resource_language_variants (
                    id BIGINT AUTO_INCREMENT PRIMARY KEY,
                    resource_id BIGINT NOT NULL,
                    language_code VARCHAR(16) NOT NULL,
                    url VARCHAR(1000) NOT NULL,
                    file_size_mb DOUBLE NOT NULL DEFAULT 0.0,
                    format VARCHAR(20) NOT NULL,
                    low_bandwidth BOOLEAN NOT NULL DEFAULT FALSE,
                    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
                    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
                    CONSTRAINT fk_variants_resource FOREIGN KEY (resource_id) REFERENCES learning_resources (id) ON DELETE CASCADE,
                    CONSTRAINT uk_variant_resource_lang UNIQUE (resource_id, language_code)
                )
                """);

        // 4. Copy legacy single-language resource fields into resource_language_variants
        if (columnExists(conn, schema, "learning_resources", "url")
                && columnExists(conn, schema, "learning_resources", "language")
                && columnExists(conn, schema, "learning_resources", "format")) {
            String sizeExpr = columnExists(conn, schema, "learning_resources", "file_size_mb")
                    ? "COALESCE(lr.file_size_mb, 0.0)"
                    : "0.0";
            String sql = """
                    INSERT INTO resource_language_variants
                        (resource_id, language_code, url, file_size_mb, format, low_bandwidth, created_at, updated_at)
                    SELECT
                        lr.id,
                        LOWER(TRIM(COALESCE(NULLIF(lr.language, ''), 'en'))),
                        lr.url,
                        %s,
                        UPPER(TRIM(COALESCE(NULLIF(lr.format, ''), 'TEXT'))),
                        (%s <= ?),
                        COALESCE(lr.created_at, CURRENT_TIMESTAMP),
                        COALESCE(lr.updated_at, CURRENT_TIMESTAMP)
                    FROM learning_resources lr
                    WHERE lr.url IS NOT NULL AND lr.url <> ''
                      AND NOT EXISTS (
                          SELECT 1 FROM resource_language_variants v WHERE v.resource_id = lr.id
                      )
                    """.formatted(sizeExpr, sizeExpr);
            try (PreparedStatement ps = conn.prepareStatement(sql)) {
                ps.setDouble(1, lowBandwidthMaxMb);
                int migrated = ps.executeUpdate();
                if (migrated > 0) {
                    log.info("Migrated {} legacy learning_resources rows into resource_language_variants.", migrated);
                }
            }
        }

        // 5. Drop legacy columns from learning_resources so parent matches new schema
        dropForeignKeysOnColumn(conn, schema, "learning_resources", "created_by");
        for (String legacyCol : List.of("created_by", "language", "url", "file_size_mb", "format", "low_bandwidth")) {
            if (columnExists(conn, schema, "learning_resources", legacyCol)) {
                execute(conn, "ALTER TABLE learning_resources DROP COLUMN " + legacyCol);
            }
        }
    }

    private void migrateReviews(Connection conn, String schema) throws SQLException {
        if (!tableExists(conn, schema, "accessibility_reviews")) {
            return;
        }
        execute(conn, "ALTER TABLE accessibility_reviews MODIFY COLUMN decision VARCHAR(30) NOT NULL");
        execute(conn, "UPDATE accessibility_reviews SET decision = 'REJECTED' WHERE decision = 'CHANGES_REQUESTED'");
    }

    private void migrateLearnerForeignKeyColumn(Connection conn, String schema, String tableName) throws SQLException {
        if (!tableExists(conn, schema, tableName)) {
            return;
        }
        if (columnExists(conn, schema, tableName, "user_id")) {
            if (!columnExists(conn, schema, tableName, "learner_id")) {
                execute(conn, "ALTER TABLE " + tableName + " ADD COLUMN learner_id INT NULL");
            }
            execute(conn, "UPDATE " + tableName + " SET learner_id = user_id WHERE (learner_id IS NULL OR learner_id = 0) AND user_id IS NOT NULL AND user_id > 0");
            dropForeignKeysOnColumn(conn, schema, tableName, "user_id");
            dropIndexesOnColumn(conn, schema, tableName, "user_id");
            execute(conn, "ALTER TABLE " + tableName + " DROP COLUMN user_id");
        }
    }

    private void migrateProgressLearner(Connection conn, String schema) throws SQLException {
        if (!tableExists(conn, schema, "progress") || !tableExists(conn, schema, "enrollments")) {
            return;
        }
        if (columnExists(conn, schema, "progress", "learner_id")
                && columnExists(conn, schema, "enrollments", "learner_id")) {
            execute(conn, """
                    UPDATE progress p
                    JOIN enrollments e ON p.enrollment_id = e.id
                    SET p.learner_id = e.learner_id
                    WHERE (p.learner_id IS NULL OR p.learner_id = 0) AND e.learner_id > 0
                    """);
        }
    }

    private boolean tableExists(Connection conn, String schema, String table) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT 1 FROM information_schema.TABLES WHERE TABLE_SCHEMA = ? AND TABLE_NAME = ?")) {
            ps.setString(1, schema);
            ps.setString(2, table);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private boolean columnExists(Connection conn, String schema, String table, String column) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = ? AND TABLE_NAME = ? AND COLUMN_NAME = ?")) {
            ps.setString(1, schema);
            ps.setString(2, table);
            ps.setString(3, column);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    private void dropForeignKeysOnColumn(Connection conn, String schema, String table, String column) throws SQLException {
        List<String> fks = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement("""
                SELECT CONSTRAINT_NAME FROM information_schema.KEY_COLUMN_USAGE
                WHERE TABLE_SCHEMA = ? AND TABLE_NAME = ? AND COLUMN_NAME = ?
                  AND REFERENCED_TABLE_NAME IS NOT NULL
                """)) {
            ps.setString(1, schema);
            ps.setString(2, table);
            ps.setString(3, column);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    fks.add(rs.getString(1));
                }
            }
        }
        for (String fk : fks) {
            execute(conn, "ALTER TABLE " + table + " DROP FOREIGN KEY `" + fk + "`");
        }
    }

    private void dropIndexesOnColumn(Connection conn, String schema, String table, String column) throws SQLException {
        Set<String> indexes = new LinkedHashSet<>();
        try (PreparedStatement ps = conn.prepareStatement("""
                SELECT INDEX_NAME FROM information_schema.STATISTICS
                WHERE TABLE_SCHEMA = ? AND TABLE_NAME = ? AND COLUMN_NAME = ? AND INDEX_NAME <> 'PRIMARY'
                """)) {
            ps.setString(1, schema);
            ps.setString(2, table);
            ps.setString(3, column);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    indexes.add(rs.getString(1));
                }
            }
        }
        for (String idx : indexes) {
            execute(conn, "ALTER TABLE " + table + " DROP INDEX `" + idx + "`");
        }
    }

    private void execute(Connection conn, String sql) throws SQLException {
        try (Statement st = conn.createStatement()) {
            st.execute(sql);
        }
    }
}
