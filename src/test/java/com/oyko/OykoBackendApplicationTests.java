package com.oyko;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@Import(TestcontainersConfiguration.class)
@SpringBootTest(properties = {
	"oyko.jwt.secret=test-secret-that-is-at-least-64-characters-long-for-hmac-sha512-algorithm-validation"
})
class OykoBackendApplicationTests {

	@Test
	void contextLoads() {
	}

}
