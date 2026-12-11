package szymanski.jakub.backend.common.exceptionhandler;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import szymanski.jakub.backend.security.JwtFilter;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasItems;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static szymanski.jakub.backend.common.exceptionhandler.BusinessErrorCodesEnum.*;

@ActiveProfiles("test")
@SpringBootTest
@AutoConfigureMockMvc(addFilters = false)
class GlobalExceptionHandlerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void respondsWithBadCredentialsExceptionWhenThrown() throws Exception {
        String message = "Tested exception thrown";

        this.mockMvc.perform(get("/test/exceptions/bad-credentials")
                        .param("message", message)
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().is(BAD_CREDENTIALS.getHttpStatus().value()))
                .andExpect(jsonPath("$.businessErrorCode").value(BAD_CREDENTIALS.getCode()))
                .andExpect(jsonPath("$.businessErrorDescription").value(BAD_CREDENTIALS.getDescription()))
                .andExpect(jsonPath("$.error").value(BAD_CREDENTIALS.getDescription()));
    }

    @Test
    void respondsWithMessagingExceptionWhenThrown() throws Exception {
        String message = "Tested exception thrown";

        this.mockMvc.perform(get("/test/exceptions/messaging")
                        .param("message", message)
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().is(HttpStatus.INTERNAL_SERVER_ERROR.value()))
                .andExpect(jsonPath("$.businessErrorCode").value(UNEXPECTED_ERROR.getCode()))
                .andExpect(jsonPath("$.businessErrorDescription").value(UNEXPECTED_ERROR.getDescription()))
                .andExpect(jsonPath("$.error").value(UNEXPECTED_ERROR.getClientMessage()));
    }

    @Test
    void respondsWithTokenExpiredExceptionWhenThrown() throws Exception {
        String message = "Tested exception thrown";

        this.mockMvc.perform(get("/test/exceptions/token-expired")
                        .param("message", message)
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().is(TOKEN_EXPIRED.getHttpStatus().value()))
                .andExpect(jsonPath("$.businessErrorCode").value(TOKEN_EXPIRED.getCode()))
                .andExpect(jsonPath("$.businessErrorDescription").value(TOKEN_EXPIRED.getDescription()))
                .andExpect(jsonPath("$.error").value(TOKEN_EXPIRED.getDescription()));
    }

    @Test
    void respondsWithTokenNotFoundExceptionWhenThrown() throws Exception {
        String message = "Tested exception thrown";

        this.mockMvc.perform(get("/test/exceptions/token-not-found")
                        .param("message", message)
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().is(TOKEN_NOT_FOUND.getHttpStatus().value()))
                .andExpect(jsonPath("$.businessErrorCode").value(TOKEN_NOT_FOUND.getCode()))
                .andExpect(jsonPath("$.businessErrorDescription").value(TOKEN_NOT_FOUND.getDescription()))
                .andExpect(jsonPath("$.error").value(TOKEN_NOT_FOUND.getDescription()));
    }

    @Test
    void respondsWithExceptionWhenThrown() throws Exception {
        String message = "Tested exception thrown";

        this.mockMvc.perform(get("/test/exceptions/unexpected")
                        .param("message", message)
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().is(HttpStatus.INTERNAL_SERVER_ERROR.value()))
                .andExpect(jsonPath("$.businessErrorCode").value(UNEXPECTED_ERROR.getCode()))
                .andExpect(jsonPath("$.businessErrorDescription").value(UNEXPECTED_ERROR.getDescription()))
                .andExpect(jsonPath("$.error").value(UNEXPECTED_ERROR.getClientMessage()));
    }

    @Test
    void respondsWithLockedExceptionWhenThrown() throws Exception {
        String message = "Tested exception thrown";

        this.mockMvc.perform(get("/test/exceptions/locked")
                .param("message", message)
                .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().is(ACCOUNT_LOCKED.getHttpStatus().value()))
                .andExpect(jsonPath("$.businessErrorCode").value(ACCOUNT_LOCKED.getCode()))
                .andExpect(jsonPath("$.businessErrorDescription").value(ACCOUNT_LOCKED.getDescription()))
                .andExpect(jsonPath("$.error").value(ACCOUNT_LOCKED.getDescription()));
    }

    @Test
    void respondsWithDisabledExceptionWhenThrown() throws Exception {
        String message = "Tested exception thrown";

        this.mockMvc.perform(get("/test/exceptions/disabled")
                        .param("message", message)
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().is(ACCOUNT_DISABLED.getHttpStatus().value()))
                .andExpect(jsonPath("$.businessErrorCode").value(ACCOUNT_DISABLED.getCode()))
                .andExpect(jsonPath("$.businessErrorDescription").value(ACCOUNT_DISABLED.getDescription()))
                .andExpect(jsonPath("$.error").value(ACCOUNT_DISABLED.getDescription()));
    }

    @Test
    void respondsWithFileUploadExceptionWhenThrown() throws Exception {
        String message = "Tested exception thrown";

        this.mockMvc.perform(get("/test/exceptions/file-upload")
                        .param("message", message)
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().is(FILE_NOT_UPLOADED.getHttpStatus().value()))
                .andExpect(jsonPath("$.businessErrorCode").value(FILE_NOT_UPLOADED.getCode()))
                .andExpect(jsonPath("$.businessErrorDescription").value(FILE_NOT_UPLOADED.getDescription()))
                .andExpect(jsonPath("$.error").value(FILE_NOT_UPLOADED.getDescription()));
    }

    @Test
    void respondsWithFileNotFoundExceptionWhenThrown() throws Exception {
        String message = "Tested exception thrown";

        this.mockMvc.perform(get("/test/exceptions/file-not-found")
                        .param("message", message)
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().is(FILE_NOT_FOUND.getHttpStatus().value()))
                .andExpect(jsonPath("$.businessErrorCode").value(FILE_NOT_FOUND.getCode()))
                .andExpect(jsonPath("$.businessErrorDescription").value(FILE_NOT_FOUND.getDescription()))
                .andExpect(jsonPath("$.error").value(FILE_NOT_FOUND.getDescription()));
    }

    @Test
    void respondsWithRoleNotFoundExceptionWhenThrown() throws Exception {
        String message = "Tested exception thrown";

        this.mockMvc.perform(get("/test/exceptions/role-not-found")
                        .param("message", message)
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().is(ROLE_NOT_FOUND.getHttpStatus().value()))
                .andExpect(jsonPath("$.businessErrorCode").value(ROLE_NOT_FOUND.getCode()))
                .andExpect(jsonPath("$.businessErrorDescription").value(ROLE_NOT_FOUND.getDescription()))
                .andExpect(jsonPath("$.error").value(ROLE_NOT_FOUND.getDescription()));
    }

    @Test
    void respondsWithUserNotFoundExceptionWhenThrown() throws Exception {
        String message = "Tested exception thrown";

        this.mockMvc.perform(get("/test/exceptions/user-not-found")
                        .param("message", message)
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().is(USER_NOT_FOUND.getHttpStatus().value()))
                .andExpect(jsonPath("$.businessErrorCode").value(USER_NOT_FOUND.getCode()))
                .andExpect(jsonPath("$.businessErrorDescription").value(USER_NOT_FOUND.getDescription()))
                .andExpect(jsonPath("$.error").value(USER_NOT_FOUND.getDescription()));
    }

    @Test
    void respondsWithRecipeNotFoundExceptionWhenThrown() throws Exception {
        String message = "Tested exception thrown";

        this.mockMvc.perform(get("/test/exceptions/recipe-not-found")
                        .param("message", message)
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().is(RECIPE_NOT_FOUND.getHttpStatus().value()))
                .andExpect(jsonPath("$.businessErrorCode").value(RECIPE_NOT_FOUND.getCode()))
                .andExpect(jsonPath("$.businessErrorDescription").value(RECIPE_NOT_FOUND.getDescription()))
                .andExpect(jsonPath("$.error").value(RECIPE_NOT_FOUND.getDescription()));
    }

    @Test
    void respondsWithIngredientNotFoundExceptionWhenThrown() throws Exception {
        String message = "Tested exception thrown";

        this.mockMvc.perform(get("/test/exceptions/ingredient-not-found")
                        .param("message", message)
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().is(INGREDIENT_NOT_FOUND.getHttpStatus().value()))
                .andExpect(jsonPath("$.businessErrorCode").value(INGREDIENT_NOT_FOUND.getCode()))
                .andExpect(jsonPath("$.businessErrorDescription").value(INGREDIENT_NOT_FOUND.getDescription()))
                .andExpect(jsonPath("$.error").value(INGREDIENT_NOT_FOUND.getDescription()));
    }

    @Test
    void respondsWithRecipeIngredientNotFoundExceptionWhenThrown() throws Exception {
        String message = "Tested exception thrown";

        this.mockMvc.perform(get("/test/exceptions/recipe-ingredient-not-found")
                        .param("message", message)
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().is(RECIPE_INGREDIENT_NOT_FOUND.getHttpStatus().value()))
                .andExpect(jsonPath("$.businessErrorCode").value(RECIPE_INGREDIENT_NOT_FOUND.getCode()))
                .andExpect(jsonPath("$.businessErrorDescription").value(RECIPE_INGREDIENT_NOT_FOUND.getDescription()))
                .andExpect(jsonPath("$.error").value(RECIPE_INGREDIENT_NOT_FOUND.getDescription()));
    }

    @Test
    void respondsWithApplicationExceptionWhenThrown() throws Exception {
        String message = "Tested exception thrown";

        this.mockMvc.perform(get("/test/exceptions/application")
                        .param("message", message)
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().is(NO_CODE.getHttpStatus().value()))
                .andExpect(jsonPath("$.businessErrorCode").value(NO_CODE.getCode()))
                .andExpect(jsonPath("$.businessErrorDescription").value(NO_CODE.getDescription()))
                .andExpect(jsonPath("$.error").value(NO_CODE.getDescription()));
    }

    @Test
    void respondsWithValidationErrorsWhenRequestBodyIsInvalid() throws Exception {
        this.mockMvc.perform(post("/test/exceptions/validation")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\",\"email\":\"test@example.com\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors", hasItem("Name is required")));
    }

    @Test
    void respondsWithMultipleValidationErrorsWhenMultipleRequestBodyFieldsAreInvalid() throws Exception {
        this.mockMvc.perform(post("/test/exceptions/validation")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"\",\"email\":\"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors", hasItems("Name is required", "Email is required")));
    }

    @Test
    void respondsWithBadRequestWhenRequestBodyIsMalformed() throws Exception {
        this.mockMvc.perform(post("/test/exceptions/malformed-json")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.businessErrorCode").value(MALFORMED_REQUEST_BODY.getCode()))
                .andExpect(jsonPath("$.businessErrorDescription").value(MALFORMED_REQUEST_BODY.getDescription()))
                .andExpect(jsonPath("$.error").value(MALFORMED_REQUEST_BODY.getClientMessage()));
    }

    @Test
    void respondsWithBadRequestWhenRequestParameterIsMissing() throws Exception {
        this.mockMvc.perform(get("/test/exceptions/missing-parameter"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.businessErrorCode").value(MISSING_REQUEST_PARAMETER.getCode()))
                .andExpect(jsonPath("$.businessErrorDescription")
                        .value(MISSING_REQUEST_PARAMETER.getDescription()))
                .andExpect(jsonPath("$.error").value(MISSING_REQUEST_PARAMETER.getClientMessage()));
    }

    @Test
    void respondsWithUnsupportedMediaTypeWhenRequestContentTypeIsUnsupported() throws Exception {
        this.mockMvc.perform(post("/test/exceptions/validation")
                        .contentType(MediaType.TEXT_PLAIN)
                        .content("not-json")
                        .accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.businessErrorCode").value(UNSUPPORTED_REQUEST_MEDIA_TYPE.getCode()))
                .andExpect(jsonPath("$.businessErrorDescription").value(UNSUPPORTED_REQUEST_MEDIA_TYPE.getDescription()))
                .andExpect(jsonPath("$.error").value(UNSUPPORTED_REQUEST_MEDIA_TYPE.getClientMessage()));
    }

    @Test
    void respondsWithBadRequestWhenRequestParameterHasWrongType() throws Exception {
        this.mockMvc.perform(get("/test/exceptions/type-mismatch")
                        .param("value", "not-a-number"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.businessErrorCode").value(INVALID_PARAMETER_TYPE.getCode()))
                .andExpect(jsonPath("$.businessErrorDescription").value(INVALID_PARAMETER_TYPE.getDescription()))
                .andExpect(jsonPath("$.error").value(INVALID_PARAMETER_TYPE.getClientMessage().formatted("value")));
    }

    @Test
    void respondsWithValidationErrorsWhenMethodParameterIsInvalid() throws Exception {
        this.mockMvc.perform(get("/test/exceptions/method-validation")
                        .param("value", "0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.validationErrors", hasItem("Value must be at least 1")));
    }
}