package com.mohamed.ordermanagement.security;

import com.mohamed.ordermanagement.domain.user.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.UserDetails;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;

class JwtServiceTest {

    private static final String SECRET =
            "test-secret-key-for-order-management-0123456789";

    private JwtService jwtService;
    private User user;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService(new JwtProperties(SECRET, Duration.ofHours(1)));
        user = User.create("jemil@example.com", "hashed-password");
    }

    @Test
    void shouldGenerateAndValidateToken() {
        String token = jwtService.generateToken(user);

        UserDetails userDetails = org.springframework.security.core.userdetails.User
                .withUsername("jemil@example.com")
                .password("hashed-password")
                .authorities("ROLE_USER")
                .build();

        assertThat(token).isNotBlank();
        assertThat(jwtService.extractEmail(token)).isEqualTo("jemil@example.com");
        assertThat(jwtService.isTokenValid(token, userDetails)).isTrue();
        assertThat(jwtService.getExpirationSeconds()).isEqualTo(3600);
    }

    @Test
    void shouldRejectExpiredToken() {
        JwtService expiredTokenService = new JwtService(
                new JwtProperties(SECRET, Duration.ofSeconds(-1))
        );

        String token = expiredTokenService.generateToken(user);

        UserDetails userDetails = org.springframework.security.core.userdetails.User
                .withUsername("jemil@example.com")
                .password("hashed-password")
                .authorities("ROLE_USER")
                .build();

        assertThat(expiredTokenService.isTokenValid(token, userDetails)).isFalse();
    }

    @Test
    void shouldRejectTokenIssuedForAnotherUser() {
        String token = jwtService.generateToken(user);

        UserDetails otherUser = org.springframework.security.core.userdetails.User
                .withUsername("other@example.com")
                .password("hashed-password")
                .authorities("ROLE_USER")
                .build();

        assertThat(jwtService.isTokenValid(token, otherUser)).isFalse();
    }
}
