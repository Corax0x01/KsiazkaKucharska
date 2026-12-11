package szymanski.jakub.backend.security;

import io.jsonwebtoken.MalformedJwtException;
import jakarta.servlet.FilterChain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.security.web.authentication.WebAuthenticationDetails;
import szymanski.jakub.backend.user.exceptions.UserNotFoundException;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class JwtFilterTest {

    @Mock
    private JwtService jwtService;

    @Mock
    private UserDetailsService userDetailsService;

    @InjectMocks
    private JwtFilter filter;

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void authenticatesRequestWithValidBearerToken() throws Exception {
        MockHttpServletRequest request = request("/recipes");
        request.addHeader("Authorization", "Bearer token-value");
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);
        UserDetails user = User.withUsername("chef").password("hash").authorities("USER").build();
        when(jwtService.extractUsername("token-value")).thenReturn("chef");
        when(userDetailsService.loadUserByUsername("chef")).thenReturn(user);
        when(jwtService.isTokenValid("token-value", user)).thenReturn(true);

        filter.doFilter(request, response, chain);

        var authentication = SecurityContextHolder.getContext().getAuthentication();
        assertNotNull(authentication);
        assertSame(user, authentication.getPrincipal());
        assertTrue(authentication.isAuthenticated());
        assertEquals(Set.copyOf(user.getAuthorities()), Set.copyOf(authentication.getAuthorities()));
        assertNull(authentication.getCredentials());
        assertInstanceOf(WebAuthenticationDetails.class, authentication.getDetails());
        verify(chain).doFilter(request, response);
        verify(jwtService).extractUsername("token-value");
        verify(userDetailsService).loadUserByUsername("chef");
        verify(jwtService).isTokenValid("token-value", user);
    }

    @Test
    void doesNotLoadUserWithoutBearerTokenOrOnAuthenticationRoutes() throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);
        MockHttpServletRequest noHeaderRequest = request("/recipes");
        MockHttpServletRequest authRequest = request("/auth/authenticate");
        authRequest.addHeader("Authorization", "Bearer token-value");
        MockHttpServletRequest otherSchemeRequest = request("/recipes");
        otherSchemeRequest.addHeader("Authorization", "Basic token-value");

        filter.doFilter(noHeaderRequest, response, chain);
        filter.doFilter(authRequest, response, chain);
        filter.doFilter(otherSchemeRequest, response, chain);

        verifyNoInteractions(jwtService, userDetailsService);
        verify(chain).doFilter(noHeaderRequest, response);
        verify(chain).doFilter(authRequest, response);
        verify(chain).doFilter(otherSchemeRequest, response);
    }

    @Test
    void authenticatesWithCaseInsensitiveBearerScheme() throws Exception {
        MockHttpServletRequest request = request("/recipes");
        request.addHeader("Authorization", "bearer token-value");
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);
        UserDetails user = User.withUsername("chef").password("hash").authorities("USER").build();
        when(jwtService.extractUsername("token-value")).thenReturn("chef");
        when(userDetailsService.loadUserByUsername("chef")).thenReturn(user);
        when(jwtService.isTokenValid("token-value", user)).thenReturn(true);

        filter.doFilter(request, response, chain);

        var authentication = SecurityContextHolder.getContext().getAuthentication();

        assertNotNull(authentication);
        assertSame(user, authentication.getPrincipal());
        verify(jwtService).extractUsername("token-value");
        verify(chain).doFilter(request, response);
    }

    @Test
    void ignoresEmptyBearerToken() throws Exception {
        MockHttpServletRequest request = request("/recipes");
        request.addHeader("Authorization", "Bearer ");
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        filter.doFilter(request, response, chain);

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verifyNoInteractions(jwtService, userDetailsService);
        verify(chain).doFilter(request, response);
    }

    @Test
    void continuesUnauthenticatedWhenTokenParsingFails() throws Exception {
        MockHttpServletRequest request = request("/recipes");
        request.addHeader("Authorization", "Bearer malformed-token");
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);
        when(jwtService.extractUsername("malformed-token"))
                .thenThrow(new MalformedJwtException("Malformed token"));

        assertDoesNotThrow(() -> filter.doFilter(request, response, chain));

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verify(chain).doFilter(request, response);
        verify(jwtService).extractUsername("malformed-token");
        verifyNoInteractions(userDetailsService);
        verify(jwtService, never()).isTokenValid(anyString(), any());
    }

    @Test
    void continuesWithoutUserLookupWhenTokenHasNoUsername() throws Exception {
        MockHttpServletRequest request = request("/recipes");
        request.addHeader("Authorization", "Bearer token-without-username");
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);
        when(jwtService.extractUsername("token-without-username")).thenReturn(null);

        filter.doFilter(request, response, chain);

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verifyNoInteractions(userDetailsService);
        verify(jwtService, never()).isTokenValid(anyString(), any());
        verify(chain).doFilter(request, response);
    }

    @Test
    void continuesWithoutUserLookupWhenTokenHasBlankUsername() throws Exception {
        MockHttpServletRequest request = request("/recipes");
        request.addHeader("Authorization", "Bearer token-with-blank-username");
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);
        when(jwtService.extractUsername("token-with-blank-username")).thenReturn("   ");

        filter.doFilter(request, response, chain);

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verify(jwtService).extractUsername("token-with-blank-username");
        verifyNoInteractions(userDetailsService);
        verify(jwtService, never()).isTokenValid(anyString(), any());
        verify(chain).doFilter(request, response);
    }

    @Test
    void continuesUnauthenticatedWhenTokenUsernameDoesNotExist() throws Exception {
        MockHttpServletRequest request = request("/recipes");
        request.addHeader("Authorization", "Bearer token-value");
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);
        when(jwtService.extractUsername("token-value")).thenReturn("deleted-user");
        when(userDetailsService.loadUserByUsername("deleted-user"))
                .thenThrow(new UserNotFoundException("User not found"));

        assertDoesNotThrow(() -> filter.doFilter(request, response, chain));

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verify(chain).doFilter(request, response);
        verify(jwtService).extractUsername("token-value");
        verify(userDetailsService).loadUserByUsername("deleted-user");
        verify(jwtService, never()).isTokenValid(anyString(), any());
    }

    @Test
    void continuesUnauthenticatedWhenUserDetailsServiceReportsUnknownUsername() throws Exception {
        MockHttpServletRequest request = request("/recipes");
        request.addHeader("Authorization", "Bearer token-value");
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);
        when(jwtService.extractUsername("token-value")).thenReturn("deleted-user");
        when(userDetailsService.loadUserByUsername("deleted-user"))
                .thenThrow(new UsernameNotFoundException("User not found"));

        assertDoesNotThrow(() -> filter.doFilter(request, response, chain));

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verify(chain).doFilter(request, response);
        verify(jwtService).extractUsername("token-value");
        verify(userDetailsService).loadUserByUsername("deleted-user");
        verify(jwtService, never()).isTokenValid(anyString(), any());
    }

    @Test
    void preservesExistingAuthenticationWithoutLookingUpJwt() throws Exception {
        var existingAuthentication = new UsernamePasswordAuthenticationToken("chef", null, List.of());
        SecurityContextHolder.getContext().setAuthentication(existingAuthentication);
        MockHttpServletRequest request = request("/recipes");
        request.addHeader("Authorization", "Bearer token-value");
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);

        filter.doFilter(request, response, chain);

        assertSame(existingAuthentication, SecurityContextHolder.getContext().getAuthentication());
        verifyNoInteractions(jwtService, userDetailsService);
        verify(chain).doFilter(request, response);
    }

    @Test
    void continuesWithoutAuthenticationWhenTokenIsInvalid() throws Exception {
        MockHttpServletRequest request = request("/recipes");
        request.addHeader("Authorization", "Bearer token-value");
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = mock(FilterChain.class);
        UserDetails user = User.withUsername("chef").password("hash").authorities("USER").build();
        when(jwtService.extractUsername("token-value")).thenReturn("chef");
        when(userDetailsService.loadUserByUsername("chef")).thenReturn(user);
        when(jwtService.isTokenValid("token-value", user)).thenReturn(false);

        filter.doFilter(request, response, chain);

        assertNull(SecurityContextHolder.getContext().getAuthentication());
        verify(chain).doFilter(request, response);
        verify(jwtService).extractUsername("token-value");
        verify(userDetailsService).loadUserByUsername("chef");
        verify(jwtService).isTokenValid("token-value", user);
    }

    private MockHttpServletRequest request(String servletPath) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setServletPath(servletPath);
        return request;
    }
}
