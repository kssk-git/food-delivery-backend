package com.foodapp.service;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = "jwt.secret=test-only-secret-key-at-least-32-characters")
class FoodApplicationTests {

	@Test
	void contextLoads() {
	}

}
