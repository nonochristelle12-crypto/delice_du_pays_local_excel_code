package com.lesdelicesdupays.backend;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.env.Environment;

@SpringBootTest
class BackendApplicationTests {

	@Autowired
	private Environment environment;

	@Test
	void contextLoads() {
	}

	@Test
	void virtualThreadsActives() {
		assertTrue(Boolean.parseBoolean(environment.getProperty("spring.threads.virtual.enabled")),
				"CDC v4 §4.1 : les Virtual Threads doivent être activés");
	}

}
