package com.yaman.reliable.subsystem.testkit;

import org.junit.jupiter.api.extension.BeforeAllCallback;
import org.junit.jupiter.api.extension.ExtensionContext;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;

/**
 * JUnit 5 extension that starts a single shared PostgreSQL container (SKIP LOCKED compatible).
 */
public class PostgresTestcontainerExtension implements BeforeAllCallback {

    private static final DockerImageName IMAGE = DockerImageName.parse("postgres:16-alpine");

    @SuppressWarnings("resource")
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>(IMAGE)
            .withDatabaseName("subsystem_test")
            .withUsername("test")
            .withPassword("test");

    static {
        POSTGRES.start();
    }

    @Override
    public void beforeAll(ExtensionContext context) {
        System.setProperty("spring.datasource.url", POSTGRES.getJdbcUrl());
        System.setProperty("spring.datasource.username", POSTGRES.getUsername());
        System.setProperty("spring.datasource.password", POSTGRES.getPassword());
    }
}
