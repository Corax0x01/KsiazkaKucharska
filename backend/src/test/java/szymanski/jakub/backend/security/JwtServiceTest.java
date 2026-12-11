package szymanski.jakub.backend.security;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import io.jsonwebtoken.security.SignatureException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.Base64;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class JwtServiceTest {

    private static final String SECRET = "0123456789abcdef0123456789abcdef";

    private JwtService jwtService;
    private UserDetails user;

    @BeforeEach
    void setUp() {
        jwtService = new JwtService();
        ReflectionTestUtils.setField(jwtService, "jwtExpiration", 60_000L);
        ReflectionTestUtils.setField(jwtService, "secretKey",
                Base64.getEncoder().encodeToString(SECRET.getBytes()));
        user = User.withUsername("chef").password("hash").authorities("USER", "ADMIN").build();
    }

    @Test
    void generatedTokenContainsSubjectClaimsAndAuthorities() {
        String token = jwtService.generateToken(Map.of("scope", "recipes"), user);
        Claims claims = jwtService.extractAllClaims(token);

        assertEquals("chef", jwtService.extractUsername(token));
        assertEquals("recipes", claims.get("scope"));
        List<?> authorities = claims.get("authorities", List.class);
        assertEquals(Set.of("USER", "ADMIN"), Set.copyOf(authorities));
        assertTrue(jwtService.isTokenValid(token, user));
        assertFalse(jwtService.isTokenValid(token,
                User.withUsername("another-chef").password("hash").authorities("USER").build()));
    }

    @Test
    void generatedTokenUsesConfiguredExpiration() {
        Claims claims = jwtService.extractAllClaims(jwtService.generateToken(user));

        assertEquals(60_000L, claims.getExpiration().getTime() - claims.getIssuedAt().getTime(), 1_000L);
    }

    @Test
    void rejectsExpiredTokensWithoutThrowing() {
        String token = jwtService.buildToken(Map.of(), user, -1L);

        assertFalse(jwtService.isTokenValid(token, user));
    }

    @Test
    void rejectsTokensWithoutExpiration() {
        String token = Jwts.builder()
                .subject(user.getUsername())
                .signWith(Keys.hmacShaKeyFor(SECRET.getBytes()))
                .compact();

        assertNull(jwtService.extractAllClaims(token).getExpiration());
        assertFalse(jwtService.isTokenValid(token, user));
    }

    @Test
    void rejectsMalformedTokensWithoutThrowing() {
        assertFalse(jwtService.isTokenValid("not-a-jwt", user));
    }

    @Test
    void rejectsTokensSignedWithAnotherKey() {
        String token = Jwts.builder()
                .subject(user.getUsername())
                .expiration(new Date(System.currentTimeMillis() + 60_000L))
                .signWith(Keys.hmacShaKeyFor("abcdef0123456789abcdef0123456789".getBytes()))
                .compact();

        assertThrows(SignatureException.class, () -> jwtService.extractAllClaims(token));
        assertFalse(jwtService.isTokenValid(token, user));
    }

    @Test
    void rejectsTokensWithoutSubject() {
        String token = Jwts.builder()
                .expiration(new Date(System.currentTimeMillis() + 60_000L))
                .signWith(Keys.hmacShaKeyFor(SECRET.getBytes()))
                .compact();

        assertFalse(jwtService.isTokenValid(token, user));
    }
}
