package com.acme.salary;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest
@ActiveProfiles("test")
class AcmeSalaryApplicationTests {

    @Test
    void contextLoads() {
        // Verifies Spring Boot application context loads with SQLite in-memory configuration
    }
}
