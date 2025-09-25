package com.quickbite.security;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@ActiveProfiles("test")
class JwtServiceTest {

    @Autowired
    JwtService jwtService;

    @Test
    void generatesAndValidatesToken() {
        String token = jwtService.generateToken("user@example.com");
        assertThat(jwtService.extractSubject(token)).isEqualTo("user@example.com");
        assertThat(jwtService.isTokenValid(token, "user@example.com")).isTrue();
    }
}
