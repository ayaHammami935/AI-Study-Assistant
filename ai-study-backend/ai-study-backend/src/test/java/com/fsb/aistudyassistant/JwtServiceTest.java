package com.fsb.aistudyassistant;

import com.fsb.aistudyassistant.entity.Role;
import com.fsb.aistudyassistant.entity.User;
import com.fsb.aistudyassistant.security.JwtService;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class JwtServiceTest {
    private static final String SECRET = "unit-test-secret-0123456789-abcdefghijklmnop";

    private User user() {
        User u = new User();
        u.setId(42L);
        u.setEmail("test@fsb.tn");
        u.setRole(Role.STUDENT);
        return u;
    }

    @Test
    void tokenContientIdEtRole() {
        JwtService service = new JwtService(SECRET, 60_000);
        Claims claims = service.parse(service.generateAccessToken(user()));
        assertEquals("42", claims.getSubject());
        assertEquals("STUDENT", claims.get("role", String.class));
    }

    @Test
    void tokenExpireEstRejete() {
        JwtService service = new JwtService(SECRET, -1000);
        String token = service.generateAccessToken(user());
        assertThrows(JwtException.class, () -> service.parse(token));
    }

    @Test
    void secretTropCourtEstRefuse() {
        assertThrows(IllegalStateException.class, () -> new JwtService("court", 1000));
    }
}
