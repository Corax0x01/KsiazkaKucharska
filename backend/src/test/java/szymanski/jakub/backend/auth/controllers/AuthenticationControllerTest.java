package szymanski.jakub.backend.auth.controllers;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.authentication.LockedException;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import szymanski.jakub.backend.auth.dtos.requests.AuthenticationRequest;
import szymanski.jakub.backend.auth.dtos.requests.RegistrationRequest;
import szymanski.jakub.backend.auth.dtos.responses.AuthenticationResponse;
import szymanski.jakub.backend.auth.exceptions.TokenExpiredException;
import szymanski.jakub.backend.auth.exceptions.TokenNotFoundException;
import szymanski.jakub.backend.auth.services.AuthenticationService;
import szymanski.jakub.backend.email.exceptions.EmailDeliveryException;
import szymanski.jakub.backend.role.exceptions.RoleNotFoundException;
import szymanski.jakub.backend.user.exceptions.UserNotFoundException;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static szymanski.jakub.backend.common.exceptionhandler.BusinessErrorCodesEnum.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class AuthenticationControllerTest {

    private static final String URL = "/auth";
    private static final int USERNAME_MAX_LENGTH = 40;
    private static final int EMAIL_MAX_LENGTH = 40;
    private static final int PASSWORD_MAX_LENGTH = 30;
    private static final int ACTIVATION_TOKEN_LENGTH = 6;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AuthenticationService authenticationService;

    @Nested
    class TheRegisterMethod {

        @Test
        void respondsWithBadRequestStatusWhenRequestBodyIsMissing() throws Exception {
            mockMvc.perform(post(URL + "/register")
                            .contentType(MediaType.APPLICATION_JSON))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.businessErrorCode").value(MALFORMED_REQUEST_BODY.getCode()));

            verifyNoInteractions(authenticationService);
        }

        @Test
        void respondsWithUnsupportedMediaTypeStatusWhenRequestIsNotJson() throws Exception {
            mockMvc.perform(post(URL + "/register")
                            .contentType(MediaType.TEXT_PLAIN)
                            .content("username=Corax01"))
                    .andExpect(status().isUnsupportedMediaType())
                    .andExpect(jsonPath("$.businessErrorCode").value(UNSUPPORTED_REQUEST_MEDIA_TYPE.getCode()));

            verifyNoInteractions(authenticationService);
        }

        @Test
        void respondsWithAcceptedStatusWhenRequestIsValid() throws Exception {
            RegistrationRequest request = new RegistrationRequest(
                    "Corax01",
                    "user@gmail.com",
                    "MyP@ssw0rd"
            );
            when(authenticationService.register(request)).thenReturn(null);

            mockMvc.perform(post(URL + "/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"username":"Corax01",
                                    "email":"user@gmail.com",
                                    "password":"MyP@ssw0rd"}
                                    """)
                    )
                    .andExpect(status().isAccepted())
                    .andExpect(content().string(""));

            verify(authenticationService).register(request);
        }

        @Test
        void respondsWithAcceptedStatusWhenUsernameHasMinimumLength() throws Exception {
            RegistrationRequest request = new RegistrationRequest(
                    "abc",
                    "user@gmail.com",
                    "MyP@ssw0rd"
            );
            when(authenticationService.register(request)).thenReturn(null);

            mockMvc.perform(post(URL + "/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"username":"abc",
                                    "email":"user@gmail.com",
                                    "password":"MyP@ssw0rd"}
                                    """))
                    .andExpect(status().isAccepted());

            verify(authenticationService).register(request);
        }

        @Test
        void respondsWithAcceptedStatusWhenUsernameHasMaximumLength() throws Exception {
            String username = "A".repeat(USERNAME_MAX_LENGTH);
            RegistrationRequest request = new RegistrationRequest(
                    username,
                    "user@gmail.com",
                    "MyP@ssw0rd"
            );
            when(authenticationService.register(request)).thenReturn(null);

            mockMvc.perform(post(URL + "/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"username":"%s",
                                    "email":"user@gmail.com",
                                    "password":"MyP@ssw0rd"}
                                    """.formatted(username)))
                    .andExpect(status().isAccepted());

            verify(authenticationService).register(request);
        }

        @Test
        void respondsWithAcceptedStatusWhenEmailHasMaximumLength() throws Exception {
            String email = "a".repeat(EMAIL_MAX_LENGTH - "@example.com".length()) + "@example.com";
            RegistrationRequest request = new RegistrationRequest(
                    "Corax01",
                    email,
                    "MyP@ssw0rd"
            );
            when(authenticationService.register(request)).thenReturn(null);

            mockMvc.perform(post(URL + "/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"username":"Corax01",
                                    "email":"%s",
                                    "password":"MyP@ssw0rd"}
                                    """.formatted(email)))
                    .andExpect(status().isAccepted());

            verify(authenticationService).register(request);
        }

        @Test
        void respondsWithBadRequestStatusWhenEmailExceedsMaximumLength() throws Exception {
            String email = "a".repeat(EMAIL_MAX_LENGTH + 1 - "@example.com".length()) + "@example.com";

            mockMvc.perform(post(URL + "/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"username":"Corax01",
                                    "email":"%s",
                                    "password":"MyP@ssw0rd"}
                                    """.formatted(email)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.validationErrors").value(
                            containsInAnyOrder("Email should be max 40 characters long")
                    ));

            verifyNoInteractions(authenticationService);
        }

        @Test
        void respondsWithAcceptedStatusWhenPasswordHasMinimumLength() throws Exception {
            RegistrationRequest request = new RegistrationRequest(
                    "Corax01",
                    "user@gmail.com",
                    "123456"
            );
            when(authenticationService.register(request)).thenReturn(null);

            mockMvc.perform(post(URL + "/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"username":"Corax01",
                                    "email":"user@gmail.com",
                                    "password":"123456"}
                                    """))
                    .andExpect(status().isAccepted());

            verify(authenticationService).register(request);
        }

        @Test
        void respondsWithAcceptedStatusWhenPasswordHasMaximumLength() throws Exception {
            String password = "A".repeat(PASSWORD_MAX_LENGTH);
            RegistrationRequest request = new RegistrationRequest(
                    "Corax01",
                    "user@gmail.com",
                    password
            );
            when(authenticationService.register(request)).thenReturn(null);

            mockMvc.perform(post(URL + "/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"username":"Corax01",
                                    "email":"user@gmail.com",
                                    "password":"%s"}
                                    """.formatted(password)))
                    .andExpect(status().isAccepted());

            verify(authenticationService).register(request);
        }

        @Test
        void respondsWithAllValidationErrorsWhenMultipleFieldsAreInvalid() throws Exception {
            mockMvc.perform(post(URL + "/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"username":"ab",
                                    "email":"not-an-email",
                                    "password":"bad"}
                                    """))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.validationErrors", containsInAnyOrder(
                            "Username should be between 3 and 40 characters long",
                            "Email is not well-formed",
                            "Password should be between 6 and 30 characters long")));

            verifyNoInteractions(authenticationService);
        }

        @Test
        void respondsWithBadRequestStatusWhenRequestFieldsAreNull() throws Exception {
            mockMvc.perform(post(URL + "/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"username":null,
                                    "email":null,
                                    "password":null}
                                    """))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.validationErrors", containsInAnyOrder(
                            "Username is mandatory",
                            "Email is mandatory",
                            "Password is mandatory")));

            verifyNoInteractions(authenticationService);
        }

        @Test
        void respondsWithBadRequestStatusWhenRequestJsonIsMalformed() throws Exception {
            mockMvc.perform(post(URL + "/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"username":"Corax01",
                                    "email":"user@gmail.com",
                                    "password":
                                    """))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.businessErrorCode").value(MALFORMED_REQUEST_BODY.getCode()));

            verifyNoInteractions(authenticationService);
        }

        @Test
        void respondsWithBadRequestStatusWhenRequestIsInvalidUsernameIsMissing() throws Exception {
            mockMvc.perform(post(URL + "/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"email":"test@email.com",
                                    "password":"MyP@ssw0rd"}
                                    """)
                    )
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.validationErrors", containsInAnyOrder("Username is mandatory")));

            verifyNoInteractions(authenticationService);
        }

        @Test
        void respondsWithBadRequestStatusWhenRequestIsInvalidUsernameIsEmpty() throws Exception {
            mockMvc.perform(post(URL + "/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"username":"",
                                    "email":"test@email.com",
                                    "password":"MyP@ssw0rd"}
                                    """)
                    )
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.validationErrors", containsInAnyOrder(
                            "Username is mandatory",
                            "Username should be between 3 and 40 characters long")));

            verifyNoInteractions(authenticationService);
        }

        @Test
        void respondsWithBadRequestStatusWhenRequestIsInvalidUsernameContainsOnlyWhitespace() throws Exception {
            mockMvc.perform(post(URL + "/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"username":"   ",
                                    "email":"test@email.com",
                                    "password":"MyP@ssw0rd"}
                                    """)
                    )
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.validationErrors", containsInAnyOrder("Username is mandatory")));

            verifyNoInteractions(authenticationService);
        }

        @Test
        void respondsWithBadRequestStatusWhenRequestIsInvalidUsernameIsTooShort() throws Exception {
            mockMvc.perform(post(URL + "/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"username":"ab",
                                    "email":"test@email.com",
                                    "password":"MyP@ssw0rd"}
                                    """)
                    )
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.validationErrors", containsInAnyOrder(
                            "Username should be between 3 and 40 characters long")));

            verifyNoInteractions(authenticationService);
        }

        @Test
        void respondsWithBadRequestStatusWhenRequestIsInvalidUsernameIsTooLong() throws Exception {
            String username = "A".repeat(USERNAME_MAX_LENGTH + 1);
            mockMvc.perform(post(URL + "/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"username":"%s",
                                    "email":"test@email.com",
                                    "password":"MyP@ssw0rd"}
                                    """.formatted(username))
                    )
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.validationErrors", containsInAnyOrder(
                            "Username should be between 3 and 40 characters long")));

            verifyNoInteractions(authenticationService);
        }

        @Test
        void respondsWithBadRequestStatusWhenRequestIsInvalidEmailIsMissing() throws Exception {
            mockMvc.perform(post(URL + "/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"username":"Corax01",
                                    "password":"MyP@ssw0rd"}
                                    """)
                    )
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.validationErrors", containsInAnyOrder("Email is mandatory")));

            verifyNoInteractions(authenticationService);
        }

        @Test
        void respondsWithBadRequestStatusWhenRequestIsInvalidEmailIsEmpty() throws Exception {
            mockMvc.perform(post(URL + "/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"username":"Corax01",
                                    "email":"",
                                    "password":"MyP@ssw0rd"}
                                    """)
                    )
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.validationErrors", containsInAnyOrder("Email is mandatory")));

            verifyNoInteractions(authenticationService);
        }

        @Test
        void respondsWithBadRequestStatusWhenRequestIsInvalidEmailContainsOnlyWhitespace() throws Exception {
            mockMvc.perform(post(URL + "/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"username":"username",
                                    "email":"    ",
                                    "password":"MyP@ssw0rd"}
                                    """)
                    )
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.validationErrors", containsInAnyOrder("Email is mandatory", "Email is not well-formed")));

            verifyNoInteractions(authenticationService);
        }

        @Test
        void respondsWithBadRequestStatusWhenRequestIsInvalidEmailIsInvalid() throws Exception {
            mockMvc.perform(post(URL + "/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"username":"Corax01",
                                    "email":"not-an-email",
                                    "password":"MyP@ssw0rd"}
                                    """)
                    )
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.validationErrors", containsInAnyOrder("Email is not well-formed")));

            verifyNoInteractions(authenticationService);
        }

        @Test
        void respondsWithBadRequestStatusWhenRequestIsInvalidPasswordIsMissing() throws Exception {
            mockMvc.perform(post(URL + "/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"username":"Corax01",
                                    "email":"test@email.com"}
                                    """)
                    )
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.validationErrors", containsInAnyOrder("Password is mandatory")));

            verifyNoInteractions(authenticationService);
        }

        @Test
        void respondsWithBadRequestStatusWhenRequestIsInvalidPasswordIsEmpty() throws Exception {
            mockMvc.perform(post(URL + "/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"username":"Corax01",
                                    "email":"test@email.com",
                                    "password":""}
                                    """)
                    )
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.validationErrors", containsInAnyOrder(
                            "Password is mandatory",
                            "Password should be between 6 and 30 characters long")));

            verifyNoInteractions(authenticationService);
        }

        @Test
        void respondsWithBadRequestStatusWhenRequestIsInvalidPasswordContainsOnlyWhitespace() throws Exception {
            mockMvc.perform(post(URL + "/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"username":"Corax01",
                                    "email":"test@email.com",
                                    "password":"      "}
                                    """)
                    )
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.validationErrors", containsInAnyOrder("Password is mandatory")));

            verifyNoInteractions(authenticationService);
        }

        @Test
        void respondsWithBadRequestStatusWhenRequestIsInvalidPasswordIsTooShort() throws Exception {
            mockMvc.perform(post(URL + "/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"username":"Corax01",
                                    "email":"test@email.com",
                                    "password":"pass"}
                                    """)
                    )
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.validationErrors", containsInAnyOrder(
                            "Password should be between 6 and 30 characters long")));

            verifyNoInteractions(authenticationService);
        }

        @Test
        void respondsWithBadRequestStatusWhenRequestIsInvalidPasswordIsTooLong() throws Exception {
            String password = "A".repeat(PASSWORD_MAX_LENGTH + 1);
            mockMvc.perform(post(URL + "/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"username":"Corax01",
                                    "email":"test@email.com",
                                    "password":"%s"}
                                    """.formatted(password))
                    )
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.validationErrors", containsInAnyOrder(
                            "Password should be between 6 and 30 characters long")));

            verifyNoInteractions(authenticationService);
        }

        @Test
        void respondsWithNotFoundStatusWhenUserRoleIsNotInitialized() throws Exception {
            RegistrationRequest request = new RegistrationRequest("Corax01", "user@gmail.com", "MyP@ssw0rd");
            doThrow(new RoleNotFoundException("Role USER was not initialized"))
                    .when(authenticationService).register(request);

            mockMvc.perform(post(URL + "/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"username":"Corax01",
                                    "email":"user@gmail.com",
                                    "password":"MyP@ssw0rd"}
                                    """)
                    )
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.businessErrorCode").value(ROLE_NOT_FOUND.getCode()))
                    .andExpect(jsonPath("$.businessErrorDescription").value(ROLE_NOT_FOUND.getDescription()))
                    .andExpect(jsonPath("$.error").value(ROLE_NOT_FOUND.getDescription()));

            verify(authenticationService).register(request);
        }

        @Test
        void respondsWithServiceUnavailableWhenVerificationEmailCannotBeSent() throws Exception {
            RegistrationRequest request = new RegistrationRequest("Corax01", "user@gmail.com", "MyP@ssw0rd");
            doThrow(new EmailDeliveryException(new RuntimeException("SMTP unavailable")))
                    .when(authenticationService).register(request);

            mockMvc.perform(post(URL + "/register")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"username":"Corax01",
                                    "email":"user@gmail.com",
                                    "password":"MyP@ssw0rd"}
                                    """))
                    .andExpect(status().isServiceUnavailable())
                    .andExpect(jsonPath("$.businessErrorCode").value(ACTIVATION_EMAIL_DELIVERY_FAILED.getCode()))
                    .andExpect(jsonPath("$.businessErrorDescription")
                            .value(ACTIVATION_EMAIL_DELIVERY_FAILED.getDescription()))
                    .andExpect(jsonPath("$.error").value(ACTIVATION_EMAIL_DELIVERY_FAILED.getClientMessage()));

            verify(authenticationService).register(request);
        }
    }

    @Nested
    class TheAuthenticateMethod {

        @Test
        void respondsWithBadRequestStatusWhenRequestBodyIsMissing() throws Exception {
            mockMvc.perform(post(URL + "/authenticate")
                            .contentType(MediaType.APPLICATION_JSON))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.businessErrorCode").value(MALFORMED_REQUEST_BODY.getCode()));

            verifyNoInteractions(authenticationService);
        }

        @Test
        void respondsWithUnsupportedMediaTypeStatusWhenRequestIsNotJson() throws Exception {
            mockMvc.perform(post(URL + "/authenticate")
                            .contentType(MediaType.TEXT_PLAIN)
                            .content("username=Corax01"))
                    .andExpect(status().isUnsupportedMediaType())
                    .andExpect(jsonPath("$.businessErrorCode").value(UNSUPPORTED_REQUEST_MEDIA_TYPE.getCode()));

            verifyNoInteractions(authenticationService);
        }

        @Test
        void respondsWithOkStatusAndTokenWhenRequestIsValid() throws Exception {
            AuthenticationRequest request = new AuthenticationRequest("Corax01", "MyP@ssw0rd");
            when(authenticationService.authenticate(request)).thenReturn(new AuthenticationResponse("jwt-token"));

            mockMvc.perform(post(URL + "/authenticate")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"username":"Corax01",
                                    "password":"MyP@ssw0rd"}
                                    """))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.token").value("jwt-token"));

            verify(authenticationService).authenticate(request);
        }

        @Test
        void respondsWithOkStatusWhenUsernameHasMinimumLength() throws Exception {
            AuthenticationRequest request = new AuthenticationRequest("abc", "MyP@ssw0rd");
            when(authenticationService.authenticate(request)).thenReturn(new AuthenticationResponse("jwt-token"));

            mockMvc.perform(post(URL + "/authenticate")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"username":"abc",
                                    "password":"MyP@ssw0rd"}
                                    """))
                    .andExpect(status().isOk());

            verify(authenticationService).authenticate(request);
        }

        @Test
        void respondsWithOkStatusWhenUsernameHasMaximumLength() throws Exception {
            String username = "A".repeat(USERNAME_MAX_LENGTH);
            AuthenticationRequest request = new AuthenticationRequest(
                    username,
                    "MyP@ssw0rd"
            );
            when(authenticationService.authenticate(request)).thenReturn(new AuthenticationResponse("jwt-token"));

            mockMvc.perform(post(URL + "/authenticate")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"username":"%s",
                                    "password":"MyP@ssw0rd"}
                                    """.formatted(username)))
                    .andExpect(status().isOk());

            verify(authenticationService).authenticate(request);
        }

        @Test
        void respondsWithOkStatusWhenPasswordHasMinimumLength() throws Exception {
            AuthenticationRequest request = new AuthenticationRequest("Corax01", "123456");
            when(authenticationService.authenticate(request)).thenReturn(new AuthenticationResponse("jwt-token"));

            mockMvc.perform(post(URL + "/authenticate")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"username":"Corax01",
                                    "password":"123456"}
                                    """))
                    .andExpect(status().isOk());

            verify(authenticationService).authenticate(request);
        }

        @Test
        void respondsWithOkStatusWhenPasswordHasMaximumLength() throws Exception {
            String password = "A".repeat(PASSWORD_MAX_LENGTH);
            AuthenticationRequest request = new AuthenticationRequest(
                    "Corax01",
                    password
            );
            when(authenticationService.authenticate(request)).thenReturn(new AuthenticationResponse("jwt-token"));

            mockMvc.perform(post(URL + "/authenticate")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"username":"Corax01",
                                    "password":"%s"}
                                    """.formatted(password)))
                    .andExpect(status().isOk());

            verify(authenticationService).authenticate(request);
        }

        @Test
        void respondsWithAllValidationErrorsWhenMultipleFieldsAreInvalid() throws Exception {
            mockMvc.perform(post(URL + "/authenticate")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"username":"ab",
                                    "password":"bad"}
                                    """))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.validationErrors", containsInAnyOrder(
                            "Username should be between 3 and 40 characters long",
                            "Password should be between 6 and 30 characters long")));

            verifyNoInteractions(authenticationService);
        }

        @Test
        void respondsWithBadRequestStatusWhenRequestFieldsAreNull() throws Exception {
            mockMvc.perform(post(URL + "/authenticate")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"username":null,
                                    "password":null}
                                    """))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.validationErrors", containsInAnyOrder(
                            "Username is mandatory",
                            "Password is mandatory")));

            verifyNoInteractions(authenticationService);
        }

        @Test
        void respondsWithBadRequestStatusWhenRequestJsonIsMalformed() throws Exception {
            mockMvc.perform(post(URL + "/authenticate")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"username":"Corax01",
                                    "password":
                                    """))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.businessErrorCode").value(MALFORMED_REQUEST_BODY.getCode()));

            verifyNoInteractions(authenticationService);
        }

        @Test
        void respondsWithBadRequestStatusWhenRequestIsInvalidUsernameIsMissing() throws Exception {
            mockMvc.perform(post(URL + "/authenticate")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"password":"MyP@ssw0rd"}
                                    """))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.validationErrors", containsInAnyOrder("Username is mandatory")));

            verifyNoInteractions(authenticationService);
        }

        @Test
        void respondsWithBadRequestStatusWhenRequestIsInvalidUsernameIsEmpty() throws Exception {
            mockMvc.perform(post(URL + "/authenticate")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"username":"",
                                    "password":"MyP@ssw0rd"}
                                    """))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.validationErrors", containsInAnyOrder(
                            "Username is mandatory",
                            "Username should be between 3 and 40 characters long")));

            verifyNoInteractions(authenticationService);
        }

        @Test
        void respondsWithBadRequestStatusWhenRequestIsInvalidUsernameContainsOnlyWhitespace() throws Exception {
            mockMvc.perform(post(URL + "/authenticate")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"username":"   ",
                                    "password":"MyP@ssw0rd"}
                                    """))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.validationErrors", containsInAnyOrder("Username is mandatory")));

            verifyNoInteractions(authenticationService);
        }

        @Test
        void respondsWithBadRequestStatusWhenRequestIsInvalidUsernameIsTooShort() throws Exception {
            mockMvc.perform(post(URL + "/authenticate")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"username":"ab",
                                    "password":"MyP@ssw0rd"}
                                    """))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.validationErrors", containsInAnyOrder(
                            "Username should be between 3 and 40 characters long")));

            verifyNoInteractions(authenticationService);
        }

        @Test
        void respondsWithBadRequestStatusWhenRequestIsInvalidUsernameIsTooLong() throws Exception {
            String username = "A".repeat(USERNAME_MAX_LENGTH + 1);
            mockMvc.perform(post(URL + "/authenticate")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"username":"%s",
                                    "password":"MyP@ssw0rd"}
                                    """.formatted(username)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.validationErrors", containsInAnyOrder(
                            "Username should be between 3 and 40 characters long")));

            verifyNoInteractions(authenticationService);
        }

        @Test
        void respondsWithBadRequestStatusWhenRequestIsInvalidPasswordIsMissing() throws Exception {
            mockMvc.perform(post(URL + "/authenticate")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"username":"Corax01"}
                                    """))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.validationErrors", containsInAnyOrder("Password is mandatory")));

            verifyNoInteractions(authenticationService);
        }

        @Test
        void respondsWithBadRequestStatusWhenRequestIsInvalidPasswordIsEmpty() throws Exception {
            mockMvc.perform(post(URL + "/authenticate")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"username":"Corax01",
                                    "password":""}
                                    """))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.validationErrors", containsInAnyOrder(
                            "Password is mandatory",
                            "Password should be between 6 and 30 characters long")));

            verifyNoInteractions(authenticationService);
        }

        @Test
        void respondsWithBadRequestStatusWhenRequestIsInvalidPasswordContainsOnlyWhitespace() throws Exception {
            mockMvc.perform(post(URL + "/authenticate")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"username":"Corax01",
                                    "password":"      "}
                                    """))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.validationErrors", containsInAnyOrder("Password is mandatory")));

            verifyNoInteractions(authenticationService);
        }

        @Test
        void respondsWithBadRequestStatusWhenRequestIsInvalidPasswordIsTooShort() throws Exception {
            mockMvc.perform(post(URL + "/authenticate")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"username":"Corax01",
                                    "password":"pass"}
                                    """))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.validationErrors", containsInAnyOrder(
                            "Password should be between 6 and 30 characters long")));

            verifyNoInteractions(authenticationService);
        }

        @Test
        void respondsWithBadRequestStatusWhenRequestIsInvalidPasswordIsTooLong() throws Exception {
            String password = "A".repeat(PASSWORD_MAX_LENGTH + 1);
            mockMvc.perform(post(URL + "/authenticate")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"username":"Corax01",
                                    "password":"%s"}
                                    """.formatted(password)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.validationErrors", containsInAnyOrder(
                            "Password should be between 6 and 30 characters long")));

            verifyNoInteractions(authenticationService);
        }

        @Test
        void respondsWithForbiddenStatusWhenAuthenticationFails() throws Exception {
            AuthenticationRequest request = new AuthenticationRequest("Corax01", "MyP@ssw0rd");
            when(authenticationService.authenticate(request))
                    .thenThrow(new BadCredentialsException("Credentials are incorrect"));

            mockMvc.perform(post(URL + "/authenticate")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"username":"Corax01",
                                    "password":"MyP@ssw0rd"}
                                    """)
                    )
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.businessErrorCode").value(BAD_CREDENTIALS.getCode()))
                    .andExpect(jsonPath("$.businessErrorDescription").value(BAD_CREDENTIALS.getDescription()))
                    .andExpect(jsonPath("$.error").value("Credentials are incorrect"));

            verify(authenticationService).authenticate(request);
        }

        @Test
        void respondsWithForbiddenStatusWhenAccountIsLocked() throws Exception {
            AuthenticationRequest request = new AuthenticationRequest("Corax01", "MyP@ssw0rd");
            when(authenticationService.authenticate(request))
                    .thenThrow(new LockedException("User account is locked"));

            mockMvc.perform(post(URL + "/authenticate")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"username":"Corax01",
                                    "password":"MyP@ssw0rd"}
                                    """))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.businessErrorCode").value(ACCOUNT_LOCKED.getCode()))
                    .andExpect(jsonPath("$.businessErrorDescription").value(ACCOUNT_LOCKED.getDescription()))
                    .andExpect(jsonPath("$.error").value("User account is locked"));

            verify(authenticationService).authenticate(request);
        }

        @Test
        void respondsWithForbiddenStatusWhenAccountIsDisabled() throws Exception {
            AuthenticationRequest request = new AuthenticationRequest("Corax01", "MyP@ssw0rd");
            when(authenticationService.authenticate(request))
                    .thenThrow(new DisabledException("User account is disabled"));

            mockMvc.perform(post(URL + "/authenticate")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("""
                                    {"username":"Corax01",
                                    "password":"MyP@ssw0rd"}
                                    """))
                    .andExpect(status().isForbidden())
                    .andExpect(jsonPath("$.businessErrorCode").value(ACCOUNT_DISABLED.getCode()))
                    .andExpect(jsonPath("$.businessErrorDescription").value(ACCOUNT_DISABLED.getDescription()))
                    .andExpect(jsonPath("$.error").value("User account is disabled"));

            verify(authenticationService).authenticate(request);
        }
    }

    @Nested
    class TheActivateAccountMethod {

        @Test
        void respondsWithOkStatusWhenAccountIsActivated() throws Exception {
            doNothing().when(authenticationService).activateAccount(anyString());

            mockMvc.perform(get(URL + "/activate-account")
                            .queryParam("token", "012345"))
                    .andExpect(status().isOk());

            verify(authenticationService).activateAccount("012345");
        }

        @Test
        void respondsWithGoneStatusWhenTokenHasExpired() throws Exception {
            doThrow(new TokenExpiredException("Activation token has expired"))
                    .when(authenticationService).activateAccount("012345");

            mockMvc.perform(get(URL + "/activate-account")
                            .queryParam("token", "012345"))
                    .andExpect(status().isGone())
                    .andExpect(jsonPath("$.businessErrorCode").value(TOKEN_EXPIRED.getCode()))
                    .andExpect(jsonPath("$.businessErrorDescription").value(TOKEN_EXPIRED.getDescription()))
                    .andExpect(jsonPath("$.error").value("Activation token has expired"));

            verify(authenticationService).activateAccount("012345");
        }

        @Test
        void respondsWithNotFoundStatusWhenTokenDoesNotExist() throws Exception {
            doThrow(new TokenNotFoundException("Invalid token"))
                    .when(authenticationService).activateAccount("012345");

            mockMvc.perform(get(URL + "/activate-account")
                            .queryParam("token", "012345"))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.businessErrorCode").value(TOKEN_NOT_FOUND.getCode()))
                    .andExpect(jsonPath("$.businessErrorDescription").value(TOKEN_NOT_FOUND.getDescription()))
                    .andExpect(jsonPath("$.error").value(TOKEN_NOT_FOUND.getDescription()));

            verify(authenticationService).activateAccount("012345");
        }

        @Test
        void respondsWithNotFoundStatusWhenUserAssociatedWithTokenDoesNotExist() throws Exception {
            doThrow(new UserNotFoundException("User not found"))
                    .when(authenticationService).activateAccount("012345");

            mockMvc.perform(get(URL + "/activate-account")
                            .queryParam("token", "012345"))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.businessErrorCode").value(USER_NOT_FOUND.getCode()))
                    .andExpect(jsonPath("$.businessErrorDescription").value(USER_NOT_FOUND.getDescription()))
                    .andExpect(jsonPath("$.error").value("User not found"));

            verify(authenticationService).activateAccount("012345");
        }

        @Test
        void respondsWithServiceUnavailableWhenVerificationEmailCannotBeSent() throws Exception {
            doThrow(new EmailDeliveryException(new RuntimeException("SMTP unavailable")))
                    .when(authenticationService).activateAccount("012345");

            mockMvc.perform(get(URL + "/activate-account")
                            .queryParam("token", "012345"))
                    .andExpect(status().isServiceUnavailable())
                    .andExpect(jsonPath("$.businessErrorCode").value(ACTIVATION_EMAIL_DELIVERY_FAILED.getCode()))
                    .andExpect(jsonPath("$.businessErrorDescription")
                            .value(ACTIVATION_EMAIL_DELIVERY_FAILED.getDescription()))
                    .andExpect(jsonPath("$.error").value(ACTIVATION_EMAIL_DELIVERY_FAILED.getClientMessage()));

            verify(authenticationService).activateAccount("012345");
        }

        @Test
        void respondsWithBadRequestStatusWhenRequestIsInvalidTokenIsMissing() throws Exception {
            mockMvc.perform(get(URL + "/activate-account"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.businessErrorCode").value(MISSING_REQUEST_PARAMETER.getCode()))
                    .andExpect(jsonPath("$.businessErrorDescription").value(MISSING_REQUEST_PARAMETER.getDescription()));

            verifyNoInteractions(authenticationService);
        }

        @Test
        void respondsWithBadRequestStatusWhenRequestIsInvalidTokenIsEmpty() throws Exception {
            mockMvc.perform(get(URL + "/activate-account")
                            .queryParam("token", ""))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.validationErrors", containsInAnyOrder("Token must be exactly 6 digits")));

            verifyNoInteractions(authenticationService);
        }

        @Test
        void respondsWithBadRequestStatusWhenRequestIsInvalidTokenIsTooShort() throws Exception {
            mockMvc.perform(get(URL + "/activate-account")
                            .queryParam("token", "0".repeat(ACTIVATION_TOKEN_LENGTH - 1)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.validationErrors", containsInAnyOrder("Token must be exactly 6 digits")));

            verifyNoInteractions(authenticationService);
        }

        @Test
        void respondsWithBadRequestStatusWhenRequestIsInvalidTokenIsTooLong() throws Exception {
            mockMvc.perform(get(URL + "/activate-account")
                            .queryParam("token", "0".repeat(ACTIVATION_TOKEN_LENGTH + 1)))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.validationErrors", containsInAnyOrder("Token must be exactly 6 digits")));

            verifyNoInteractions(authenticationService);
        }

        @Test
        void respondsWithBadRequestStatusWhenRequestIsInvalidTokenMustContainOnlyDigits() throws Exception {
            mockMvc.perform(get(URL + "/activate-account")
                            .queryParam("token", "01234a"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.validationErrors", containsInAnyOrder("Token must be exactly 6 digits")));

            verifyNoInteractions(authenticationService);
        }

        @Test
        void respondsWithBadRequestStatusWhenRequestIsInvalidTokenContainsWhitespace() throws Exception {
            mockMvc.perform(get(URL + "/activate-account")
                            .queryParam("token", "012 45"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.validationErrors", containsInAnyOrder("Token must be exactly 6 digits")));

            verifyNoInteractions(authenticationService);
        }

        @Test
        void respondsWithBadRequestStatusWhenRequestIsInvalidTokenContainsSigns() throws Exception {
            mockMvc.perform(get(URL + "/activate-account")
                            .queryParam("token", "+12345"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.validationErrors", containsInAnyOrder("Token must be exactly 6 digits")));

            verifyNoInteractions(authenticationService);
        }

        @Test
        void respondsWithBadRequestStatusWhenRequestIsInvalidTokenContainsUnicodeDigits() throws Exception {
            mockMvc.perform(get(URL + "/activate-account")
                            .queryParam("token", "١٢٣٤٥٦"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.validationErrors", containsInAnyOrder("Token must be exactly 6 digits")));

            verifyNoInteractions(authenticationService);
        }

    }
}
