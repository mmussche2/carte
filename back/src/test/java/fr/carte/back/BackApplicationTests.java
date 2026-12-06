package fr.carte.back;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@SpringBootTest
@Import(PostgisTestConfig.class)
class BackApplicationTests {

	@Test
	void contextLoads() {
	}

}
