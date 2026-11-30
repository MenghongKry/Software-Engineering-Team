package edu.itc.shop;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

@SpringBootTest
@TestPropertySource(properties = "JWT_SECRET=test-secret-0123456789-abcdefghijklmnopqrstuvwxyz")   // test-only value
class ShopSecureApplicationTests {

	@Test
	void contextLoads() {
	}

}
