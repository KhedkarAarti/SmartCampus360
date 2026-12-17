package com.smartcampus.backend;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.TestPropertySource;

@SpringBootTest
@TestPropertySource(properties = {
        "app.jwt.secret=smart-campus-360-test-only-signing-key-minimum-32-bytes",
        "app.jwt.expiration-ms=3600000"
})
class BackendApplicationTests {

    @Test
    void contextLoads() {
    }
}
