package com.appointment.security;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

class JwtUtilTest {
    private static final String SECRET = "unit-test-secret-that-is-at-least-32-characters-long";

    @Test
    void generatedToken_containsEmailAndRole() {
        JwtUtil jwt = new JwtUtil(SECRET, 60_000);

        Claims c = jwt.parse(jwt.generate("a@x.com", "DOCTOR"));

        assertThat(c.getSubject()).isEqualTo("a@x.com");
        assertThat(c.get("role", String.class)).isEqualTo("DOCTOR");
    }

    @Test
    void tamperedToken_isRejected() {
        JwtUtil jwt = new JwtUtil(SECRET, 60_000);
        String token = jwt.generate("a@x.com", "PATIENT");

        assertThatThrownBy(() -> jwt.parse(token + "x")).isInstanceOf(JwtException.class);
    }

    @Test
    void expiredToken_isRejected() {
        JwtUtil jwt = new JwtUtil(SECRET, -1_000);

        assertThatThrownBy(() -> jwt.parse(jwt.generate("a@x.com", "PATIENT"))).isInstanceOf(JwtException.class);
    }

    @Test
    void tokenSignedWithAnotherSecret_isRejected() {
        String token = new JwtUtil("another-secret-also-at-least-32-characters-long!!", 60_000).generate("a@x.com", "ADMIN");

        assertThatThrownBy(() -> new JwtUtil(SECRET, 60_000).parse(token)).isInstanceOf(JwtException.class);
    }
}
