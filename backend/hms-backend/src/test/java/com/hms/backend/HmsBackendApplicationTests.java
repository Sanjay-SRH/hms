package com.hms.backend;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

import java.util.TimeZone;

@SpringBootTest
class HmsBackendApplicationTests {

    static {
        // Same fix as in the main class: Postgres does not accept "Asia/Calcutta"
        TimeZone.setDefault(TimeZone.getTimeZone("Asia/Kolkata"));
    }

    @Test
    void contextLoads() {
    }
}