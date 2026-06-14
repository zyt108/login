package com.example.ecommerce.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;

class JwtServiceTest {

    private JwtService jwtService;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService();
        ReflectionTestUtils.setField(jwtService, "secret",
                "abcdefghijklmnopqrstuvwxyz1234567890abcdefghijklmnop");
        ReflectionTestUtils.setField(jwtService, "expiration", 3600000L);
    }

    @Test
    void generateToken_shouldExtractClaims() {
        String token = jwtService.generateToken(1L, "user@example.com", "USER");

        assertThat(jwtService.isTokenValid(token)).isTrue();
        assertThat(jwtService.extractUserId(token)).isEqualTo(1L);
        assertThat(jwtService.extractEmail(token)).isEqualTo("user@example.com");
        assertThat(jwtService.extractRole(token)).isEqualTo("USER");
    }

    @Test
    void isTokenValid_shouldReturnFalse_forInvalidToken() {
        assertThat(jwtService.isTokenValid("invalid.token.value")).isFalse();
    }
}
