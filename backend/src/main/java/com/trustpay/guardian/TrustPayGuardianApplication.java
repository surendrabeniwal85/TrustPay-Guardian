package com.trustpay.guardian;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * TrustPay Guardian: Fraud-Aware Digital Banking Platform.
 * Main application entry point for Spring Boot REST API.
 */
@SpringBootApplication
public class TrustPayGuardianApplication {

    public static void main(String[] args) {
        ensureSqliteDirectoryExists();
        SpringApplication.run(TrustPayGuardianApplication.class, args);
    }

    private static void ensureSqliteDirectoryExists() {
        try {
            String dbPath = System.getenv("SQLITE_DB_PATH");
            Path target = (dbPath != null && !dbPath.isBlank())
                    ? Path.of(dbPath).toAbsolutePath().getParent()
                    : Path.of("data").toAbsolutePath();
            if (target != null) {
                Files.createDirectories(target);
            }
        } catch (Exception ignored) {
            // Directory creation failure will surface during DataSource initialization if applicable
        }
    }
}
