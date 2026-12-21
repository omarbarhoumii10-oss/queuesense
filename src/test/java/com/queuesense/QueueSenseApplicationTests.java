package com.queuesense;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Smoke test: the Spring context starts.
 * The database auto-configuration is disabled here because no PostgreSQL
 * instance exists yet. Database-backed tests come with the persistence layer.
 */
@SpringBootTest(properties = "spring.autoconfigure.exclude="
        + "org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration,"
        + "org.springframework.boot.autoconfigure.orm.jpa.HibernateJpaAutoConfiguration")
class QueueSenseApplicationTests {

    @Test
    void contextLoads() {
    }
}
