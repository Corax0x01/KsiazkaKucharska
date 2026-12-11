package szymanski.jakub.backend.auth.services;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import szymanski.jakub.backend.auth.dtos.requests.RegistrationRequest;
import szymanski.jakub.backend.email.EmailTemplateName;
import szymanski.jakub.backend.email.exceptions.EmailDeliveryException;
import szymanski.jakub.backend.email.services.EmailService;
import szymanski.jakub.backend.role.entities.RoleEntity;
import szymanski.jakub.backend.role.repositories.RoleRepository;
import szymanski.jakub.backend.user.entities.TokenEntity;
import szymanski.jakub.backend.user.entities.UserEntity;
import szymanski.jakub.backend.user.repositories.TokenRepository;
import szymanski.jakub.backend.user.repositories.UserRepository;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;

@SpringBootTest
@ActiveProfiles("test")
class AuthenticationServiceTransactionIntegrationTest {

    @Autowired
    private AuthenticationService authenticationService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private TokenRepository tokenRepository;

    @Autowired
    private RoleRepository roleRepository;

    @MockitoBean
    private EmailService emailService;

    @Test
    void persistsUserAndActivationToken_WhenRegistrationEmailFails() {
        String uniqueId = UUID.randomUUID().toString();
        String username = "registration-" + uniqueId;
        String email = uniqueId + "@example.com";
        RegistrationRequest request = new RegistrationRequest(username, email, "StrongPass1!");
        getUserRole();
        long tokenCountBefore = tokenRepository.count();
        failEmailDelivery();

        assertThrows(EmailDeliveryException.class, () -> authenticationService.register(request));

        UserEntity persistedUser = userRepository.findByEmail(email).orElseThrow();
        assertFalse(persistedUser.getEnabled());
        assertEquals(tokenCountBefore + 1, tokenRepository.count());
        assertTrue(tokenRepository.findAll().stream()
                .anyMatch(token -> token.getUser().getId().equals(persistedUser.getId())));
        verify(emailService).sendEmail(
                eq(email),
                eq(username),
                eq(EmailTemplateName.ACTIVATE_ACCOUNT),
                anyString(),
                anyString(),
                eq("Account activation")
        );
    }

    @Test
    void persistsReplacementToken_WhenResendingExpiredTokenEmailFails() {
        String uniqueId = UUID.randomUUID().toString();
        LocalDateTime now = LocalDateTime.now().truncatedTo(ChronoUnit.MICROS);
        UserEntity user = userRepository.saveAndFlush(UserEntity.builder()
                .username("resend-" + uniqueId)
                .email(uniqueId + "@example.com")
                .password("encoded-password")
                .locked(false)
                .enabled(false)
                .roles(List.of(getUserRole()))
                .createdDate(now)
                .build());
        String expiredTokenValue = "expired-" + uniqueId;
        LocalDateTime expiration = now.minusMinutes(1);
        tokenRepository.saveAndFlush(TokenEntity.builder()
                .token(expiredTokenValue)
                .createdAt(now.minusMinutes(11))
                .expiresAt(expiration)
                .user(user)
                .build());
        long tokenCountBeforeResend = tokenRepository.count();
        failEmailDelivery();

        assertThrows(EmailDeliveryException.class,
                () -> authenticationService.activateAccount(expiredTokenValue));

        TokenEntity persistedExpiredToken = tokenRepository.findByToken(expiredTokenValue).orElseThrow();
        assertEquals(expiration, persistedExpiredToken.getExpiresAt());
        assertNull(persistedExpiredToken.getValidatedAt());
        assertFalse(userRepository.findById(user.getId()).orElseThrow().getEnabled());
        assertEquals(tokenCountBeforeResend + 1, tokenRepository.count());
        assertTrue(tokenRepository.findAll().stream()
                .anyMatch(token -> token.getUser().getId().equals(user.getId())
                        && !token.getToken().equals(expiredTokenValue)));
        verify(emailService).sendEmail(
                eq(user.getEmail()),
                eq(user.getUsername()),
                eq(EmailTemplateName.ACTIVATE_ACCOUNT),
                anyString(),
                anyString(),
                eq("Account activation")
        );
    }

    private RoleEntity getUserRole() {
        return roleRepository.findByName("USER").orElseGet(() -> roleRepository.saveAndFlush(
                RoleEntity.builder()
                        .name("USER")
                        .createdDate(LocalDateTime.now())
                        .build()
        ));
    }

    private void failEmailDelivery() {
        doThrow(new EmailDeliveryException(new IllegalStateException("SMTP unavailable")))
                .when(emailService)
                .sendEmail(anyString(), anyString(), any(), anyString(), anyString(), anyString());
    }
}