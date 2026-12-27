package com.meddibuddy.config;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.jdbc.core.JdbcTemplate;

@ActiveProfiles({"postgres", "production"})
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:flyway-migration;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "spring.datasource.driver-class-name=org.h2.Driver",
        "spring.datasource.username=sa",
        "spring.datasource.password=",
        "DB_URL=jdbc:h2:mem:flyway-migration;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
        "DB_USER=sa",
        "DB_PASSWORD=",
        "JWT_SECRET=production-test-secret-with-at-least-32-bytes",
        "CORS_ALLOWED_ORIGINS=http://localhost:5173",
        "APP_STORAGE_PROVIDER=local"
})
class DatabaseMigrationTest {
    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void createsTheApplicationSchemaWithTheInitialMigration() {
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM app_users", Integer.class));
        assertEquals(4, jdbc.queryForObject("SELECT COUNT(*) FROM doctors", Integer.class));
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM appointments", Integer.class));
    }
}
