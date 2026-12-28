package com.PassageAI.backend;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

/**
 * Boots the full context and runs every Flyway migration. The datasource is set
 * here so it overrides DB_URL from controller/.env: tests must never touch the
 * shared database. The defaults match the PostgreSQL service in ci.yml.
 */
@SpringBootTest(properties = {
		"app.reminders.scheduling-enabled=false",
		"spring.datasource.url=${TEST_DB_URL:jdbc:postgresql://localhost:5432/passageai_test}",
		"spring.datasource.username=${TEST_DB_USERNAME:passageai}",
		"spring.datasource.password=${TEST_DB_PASSWORD:passageai}"
})
class BackendApplicationTests {

	@Test
	void contextLoads() {
	}

}
