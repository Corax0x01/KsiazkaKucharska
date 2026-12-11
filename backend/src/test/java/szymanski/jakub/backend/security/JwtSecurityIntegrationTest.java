package szymanski.jakub.backend.security;

import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Date;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.http.HttpHeaders.AUTHORIZATION;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class JwtSecurityIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtService jwtService;

    @MockitoBean
    private UserDetailsService userDetailsService;

    private UserDetails user;

    @BeforeEach
    void setUp() {
        user = User.withUsername("jwt-chain-user").password("hash").authorities("USER").build();
        when(userDetailsService.loadUserByUsername(user.getUsername())).thenReturn(user);
    }

    @Test
    void protectedEndpointRejectsRequestWithoutBearerToken() throws Exception {
        mockMvc.perform(get("/recipes/tags"))
                .andExpect(status().isForbidden());
    }

    @Test
    void authenticatesProtectedEndpointUsingConfiguredJwtFilter() throws Exception {
        String token = jwtService.generateToken(user);

        var result = mockMvc.perform(get("/recipes/tags")
                        .header(AUTHORIZATION, "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();

        assertNull(result.getRequest().getSession(false));
        verify(userDetailsService).loadUserByUsername(user.getUsername());
    }

    @Test
    void rejectsMalformedBearerTokenThroughConfiguredSecurityChain() throws Exception {
        mockMvc.perform(get("/recipes/tags")
                        .header(AUTHORIZATION, "Bearer malformed-token"))
                .andExpect(status().isForbidden());
    }

    @Test
    void rejectsExpiredBearerTokenThroughConfiguredSecurityChain() throws Exception {
        String expiredToken = jwtService.buildToken(Map.of(), user, -1L);

        mockMvc.perform(get("/recipes/tags")
                        .header(AUTHORIZATION, "Bearer " + expiredToken))
                .andExpect(status().isForbidden());
    }

    @Test
    void rejectsWrongSignatureThroughConfiguredSecurityChain() throws Exception {
        String invalidSignatureToken = Jwts.builder()
                .subject(user.getUsername())
                .expiration(new Date(System.currentTimeMillis() + 60_000L))
                .signWith(Keys.hmacShaKeyFor("abcdef0123456789abcdef0123456789".getBytes()))
                .compact();

        mockMvc.perform(get("/recipes/tags")
                        .header(AUTHORIZATION, "Bearer " + invalidSignatureToken))
                .andExpect(status().isForbidden());
    }
}