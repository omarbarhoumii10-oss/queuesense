package com.queuesense;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

/**
 * Smoke test: the full Spring context starts, using the H2 "test" profile.
 */
@SpringBootTest
@ActiveProfiles("test")
class QueueSenseApplicationTests {

    @Test
    void contextLoads() {
    }
}
