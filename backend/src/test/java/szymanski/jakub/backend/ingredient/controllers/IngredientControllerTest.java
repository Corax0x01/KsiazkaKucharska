package szymanski.jakub.backend.ingredient.controllers;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import szymanski.jakub.backend.support.utils.TestDataUtil;
import szymanski.jakub.backend.ingredient.dtos.IngredientDto;
import szymanski.jakub.backend.ingredient.exceptions.IngredientNotFoundException;
import szymanski.jakub.backend.ingredient.services.IngredientService;

import java.util.List;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static szymanski.jakub.backend.common.exceptionhandler.BusinessErrorCodesEnum.INGREDIENT_NOT_FOUND;
import static szymanski.jakub.backend.common.exceptionhandler.BusinessErrorCodesEnum.INVALID_PARAMETER_TYPE;
import static szymanski.jakub.backend.common.exceptionhandler.BusinessErrorCodesEnum.MALFORMED_REQUEST_BODY;
import static szymanski.jakub.backend.common.exceptionhandler.BusinessErrorCodesEnum.UNSUPPORTED_REQUEST_MEDIA_TYPE;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class IngredientControllerTest {

    private static final int INGREDIENT_NAME_MAX_LENGTH = 50;
    private final String url = "/ingredients";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private IngredientService ingredientService;

    @Nested
    class TheGetIngredientsMethod {

        @Test
        @WithMockUser
        void respondsWithOkStatusAndAllIngredientsWhenAuthenticated() throws Exception {
            List<IngredientDto> ingredients = List.of(
                    TestDataUtil.createTestIngredientDto(1L, "Jajka"),
                    TestDataUtil.createTestIngredientDto(2L, "Pieprz"),
                    TestDataUtil.createTestIngredientDto(3L, "Sól"),
                    TestDataUtil.createTestIngredientDto(4L, "Woda")
            );

            String expectedResponse = """
                    [{"id":1,"name":"Jajka"},{"id":2,"name":"Pieprz"},{"id":3,"name":"Sól"},{"id":4,"name":"Woda"}]
                    """;

            when(ingredientService.findAll()).thenReturn(ingredients);

            mockMvc
                    .perform(
                            get(url)
                                    .accept(MediaType.APPLICATION_JSON)
                    ).andExpect(status().isOk())
                    .andExpect(content().json(expectedResponse));

            verify(ingredientService).findAll();
        }

        @Test
        @WithMockUser
        void respondsWithOkStatusAndEmptyListWhenNoIngredientsExist() throws Exception {
            when(ingredientService.findAll()).thenReturn(List.of());

            mockMvc.perform(get(url).accept(MediaType.APPLICATION_JSON))
                    .andExpect(status().isOk())
                    .andExpect(content().json("[]"));

            verify(ingredientService).findAll();
        }

        @Test
        void respondsWithForbiddenStatusWhenNotAuthenticated() throws Exception {
            mockMvc
                    .perform(
                            get(url)
                                    .accept(MediaType.APPLICATION_JSON)
                    ).andExpect(status().isForbidden());

            verifyNoInteractions(ingredientService);
        }
    }

    @Nested
    class TheGetIngredientMethod {

        @Test
        @WithMockUser
        void respondsWithOkStatusAndIngredientWhenAuthenticatedAndGivenIngredientExists() throws Exception {
            IngredientDto ingredient = TestDataUtil.createTestIngredientDto(1L, "Jajka");

            when(ingredientService.find(1L)).thenReturn(ingredient);

            mockMvc
                    .perform(
                            get(url + "/1")
                                    .accept(MediaType.APPLICATION_JSON)
                    ).andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(ingredient.getId()))
                    .andExpect(jsonPath("$.name").value(ingredient.getName()));

            verify(ingredientService).find(1L);
        }

        @Test
        @WithMockUser
        void respondsWithBadRequestStatusWhenIdIsNotPositive() throws Exception {
            for (String id : List.of("0", "-1")) {
                mockMvc.perform(get(url + "/" + id)
                                .accept(MediaType.APPLICATION_JSON))
                        .andExpect(status().isBadRequest());
            }

            verifyNoInteractions(ingredientService);
        }

        @Test
        void respondsWithForbiddenStatusWhenNotAuthenticated() throws Exception {
            mockMvc
                    .perform(
                            get(url + "/1")
                                    .accept(MediaType.APPLICATION_JSON)
                    ).andExpect(status().isForbidden());

            verifyNoInteractions(ingredientService);
        }

        @Test
        @WithMockUser
        void respondsWithNotFoundWhenIngredientDoesNotExist() throws Exception {
            String message = "Ingredient not found";

            when(ingredientService.find(1L)).thenThrow(new IngredientNotFoundException(message));

            mockMvc
                    .perform(
                            get(url + "/1")
                                    .accept(MediaType.APPLICATION_JSON)
                    ).andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.businessErrorCode").value(INGREDIENT_NOT_FOUND.getCode()))
                    .andExpect(jsonPath("$.businessErrorDescription").value(INGREDIENT_NOT_FOUND.getDescription()))
                    .andExpect(jsonPath("$.error").value(message));

            verify(ingredientService).find(1L);
        }

        @Test
        @WithMockUser
        void respondsWithBadRequestWhenIngredientIdIsNotNumeric() throws Exception {
            mockMvc
                    .perform(
                            get(url + "/test")
                                    .accept(MediaType.APPLICATION_JSON)
                    ).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.businessErrorCode").value(INVALID_PARAMETER_TYPE.getCode()));

            verifyNoInteractions(ingredientService);
        }
    }

    @Nested
    class TheCreateIngredientMethod {

        @Test
        @WithMockUser
        void respondsWithBadRequestStatusWhenRequestBodyIsMissing() throws Exception {
            mockMvc.perform(post(url)
                            .contentType(MediaType.APPLICATION_JSON))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.businessErrorCode").value(MALFORMED_REQUEST_BODY.getCode()));

            verifyNoInteractions(ingredientService);
        }

        @Test
        @WithMockUser
        void respondsWithUnsupportedMediaTypeStatusWhenRequestIsNotJson() throws Exception {
            mockMvc.perform(post(url)
                            .contentType(MediaType.TEXT_PLAIN)
                            .content("name=Szparagi"))
                    .andExpect(status().isUnsupportedMediaType())
                    .andExpect(jsonPath("$.businessErrorCode").value(UNSUPPORTED_REQUEST_MEDIA_TYPE.getCode()));

            verifyNoInteractions(ingredientService);
        }

        @Test
        @WithMockUser
        void respondsWithCreatedStatusAndIngredientIdWhenAuthenticatedAndRequestValid() throws Exception {
            String ingredientBody = """
                        {
                            "name": "Szparagi"
                        }
                    """;

            when(ingredientService.save(any())).thenReturn(1L);

            mockMvc
                    .perform(
                            post(url)
                                    .accept(MediaType.APPLICATION_JSON)
                                    .content(ingredientBody)
                                    .contentType(MediaType.APPLICATION_JSON)
                    ).andExpect(status().isCreated())
                    .andExpect(content().string("1"));

            verify(ingredientService).save(new IngredientDto(null, "Szparagi"));
        }

        @Test
        void respondsWithForbiddenStatusWhenNotAuthenticated() throws Exception {
            String ingredientBody = """
                        {
                            "name": "Szparagi"
                        }
                    """;

            mockMvc
                    .perform(
                            post(url)
                                    .accept(MediaType.APPLICATION_JSON)
                                    .content(ingredientBody)
                                    .contentType(MediaType.APPLICATION_JSON)
                    ).andExpect(status().isForbidden());

            verifyNoInteractions(ingredientService);
        }

        @Test
        @WithMockUser
        void respondsWithBadRequestStatusAndValidationErrorWhenNameIsMissing() throws Exception {
            String body = """
                        {}
                    """;

            mockMvc
                    .perform(
                            post(url)
                                    .accept(MediaType.APPLICATION_JSON)
                                    .content(body)
                                    .contentType(MediaType.APPLICATION_JSON)
                    ).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.validationErrors", containsInAnyOrder("Ingredient name is required")));

            verifyNoInteractions(ingredientService);
        }

        @Test
        @WithMockUser
        void respondsWithBadRequestStatusAndValidationErrorWhenNameExceedsMaximumLength() throws Exception {
            String name = "A".repeat(INGREDIENT_NAME_MAX_LENGTH + 1);
            String body = """
                        {
                            "name": "%s"
                        }
                    """.formatted(name);

            mockMvc
                    .perform(
                            post(url)
                                    .accept(MediaType.APPLICATION_JSON)
                                    .content(body)
                                    .contentType(MediaType.APPLICATION_JSON)
                    ).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.validationErrors", containsInAnyOrder(
                            "Ingredient name should be max 50 characters long")));

            verifyNoInteractions(ingredientService);
        }

        @Test
        @WithMockUser
        void respondsWithCreatedStatusWhenNameIsAtMaximumLength() throws Exception {
            String name = "A".repeat(INGREDIENT_NAME_MAX_LENGTH);
            String body = """
                        {
                            "name": "%s"
                        }
                    """.formatted(name);

            when(ingredientService.save(new IngredientDto(null, name))).thenReturn(1L);

            mockMvc
                    .perform(
                            post(url)
                                    .accept(MediaType.APPLICATION_JSON)
                                    .content(body)
                                    .contentType(MediaType.APPLICATION_JSON)
                    ).andExpect(status().isCreated())
                    .andExpect(content().string("1"));

            verify(ingredientService).save(new IngredientDto(null, name));
        }

        @Test
        @WithMockUser
        void respondsWithBadRequestStatusWhenRequestJsonIsMalformed() throws Exception {
            mockMvc
                    .perform(
                            post(url)
                                    .accept(MediaType.APPLICATION_JSON)
                                    .content("""
                                            {"name":
                                            """)
                                    .contentType(MediaType.APPLICATION_JSON)
                    ).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.businessErrorCode").value(MALFORMED_REQUEST_BODY.getCode()))
                    .andExpect(jsonPath("$.error").value(MALFORMED_REQUEST_BODY.getClientMessage()));

            verifyNoInteractions(ingredientService);
        }
    }

    @Nested
    class ThePartialUpdateIngredientMethod {

        @Test
        @WithMockUser
        void respondsWithBadRequestStatusWhenIdIsNotPositive() throws Exception {
            for (String id : List.of("0", "-1")) {
                mockMvc.perform(patch(url + "/" + id)
                                .accept(MediaType.APPLICATION_JSON)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{\"name\":\"Szczypior\"}"))
                        .andExpect(status().isBadRequest());
            }

            verifyNoInteractions(ingredientService);
        }

        @Test
        @WithMockUser
        void respondsWithBadRequestStatusWhenRequestBodyIsMissing() throws Exception {
            mockMvc.perform(patch(url + "/1")
                            .contentType(MediaType.APPLICATION_JSON))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.businessErrorCode").value(MALFORMED_REQUEST_BODY.getCode()))
                    .andExpect(jsonPath("$.error").value(MALFORMED_REQUEST_BODY.getClientMessage()));

            verifyNoInteractions(ingredientService);
        }

        @Test
        @WithMockUser
        void respondsWithUnsupportedMediaTypeStatusWhenRequestIsNotJson() throws Exception {
            mockMvc.perform(patch(url + "/1")
                            .contentType(MediaType.TEXT_PLAIN)
                            .content("name=Szczypior"))
                    .andExpect(status().isUnsupportedMediaType())
                    .andExpect(jsonPath("$.businessErrorCode").value(UNSUPPORTED_REQUEST_MEDIA_TYPE.getCode()));

            verifyNoInteractions(ingredientService);
        }

        @Test
        @WithMockUser
        void respondsWithOkStatusAndIngredientIdWhenAuthenticatedAndRequestValid() throws Exception {
            String body = """
                        {
                            "name": "Szczypior"
                        }
                    """;

            when(ingredientService.partialUpdate(1L, new IngredientDto(null, "Szczypior"))).thenReturn(1L);

            mockMvc
                    .perform(
                            patch(url + "/1")
                                    .accept(MediaType.APPLICATION_JSON)
                                    .content(body)
                                    .contentType(MediaType.APPLICATION_JSON)
                    )
                    .andExpect(status().isOk())
                    .andExpect(content().string("1"));

            verify(ingredientService).partialUpdate(1L, new IngredientDto(null, "Szczypior"));
        }

        @Test
        @WithMockUser
        void respondsWithBadRequestStatusAndValidationErrorWhenNameIsMissing() throws Exception {
            mockMvc.perform(patch(url + "/1")
                            .contentType(MediaType.APPLICATION_JSON)
                            .accept(MediaType.APPLICATION_JSON)
                            .content("{}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.validationErrors", containsInAnyOrder("Ingredient name is required")));

            verifyNoInteractions(ingredientService);
        }

        @Test
        @WithMockUser
        void respondsWithBadRequestStatusAndValidationErrorWhenNameExceedsMaximumLength() throws Exception {
            String name = "A".repeat(INGREDIENT_NAME_MAX_LENGTH + 1);
            String body = """
                    {"name":"%s"}
                    """.formatted(name);

            mockMvc.perform(patch(url + "/1")
                            .contentType(MediaType.APPLICATION_JSON)
                            .accept(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.validationErrors", containsInAnyOrder(
                            "Ingredient name should be max 50 characters long")));

            verifyNoInteractions(ingredientService);
        }

        @Test
        @WithMockUser
        void respondsWithOkStatusWhenNameIsAtMaximumLength() throws Exception {
            String name = "A".repeat(INGREDIENT_NAME_MAX_LENGTH);
            String body = """
                    {"name":"%s"}
                    """.formatted(name);
            when(ingredientService.partialUpdate(1L, new IngredientDto(null, name))).thenReturn(1L);

            mockMvc.perform(patch(url + "/1")
                            .contentType(MediaType.APPLICATION_JSON)
                            .accept(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isOk())
                    .andExpect(content().string("1"));

            verify(ingredientService).partialUpdate(1L, new IngredientDto(null, name));
        }

        @Test
        void respondsWithForbiddenStatusWhenNotAuthenticated() throws Exception {
            String body = """
                        {
                            "name": "Szczypior"
                        }
                    """;

            mockMvc
                    .perform(
                            patch(url + "/1")
                                    .accept(MediaType.APPLICATION_JSON)
                                    .content(body)
                                    .contentType(MediaType.APPLICATION_JSON)
                    )
                    .andExpect(status().isForbidden());

            verifyNoInteractions(ingredientService);
        }

        @Test
        @WithMockUser
        void respondsWithNotFoundStatusAndIngredientNotFoundExceptionWhenIngredientWithGivenIdNotFound() throws Exception {
            String body = """
                        {
                            "name": "Szczypior"
                        }
                    """;
            String message = "Ingredient not found";

            when(ingredientService.partialUpdate(1L, new IngredientDto(null, "Szczypior")))
                    .thenThrow(new IngredientNotFoundException(message));

            mockMvc
                    .perform(
                            patch(url + "/1")
                                    .accept(MediaType.APPLICATION_JSON)
                                    .content(body)
                                    .contentType(MediaType.APPLICATION_JSON)
                    )
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.businessErrorCode").value(INGREDIENT_NOT_FOUND.getCode()))
                    .andExpect(jsonPath("$.businessErrorDescription").value(INGREDIENT_NOT_FOUND.getDescription()))
                    .andExpect(jsonPath("$.error").value(message));

            verify(ingredientService).partialUpdate(1L, new IngredientDto(null, "Szczypior"));
        }

        @Test
        @WithMockUser
        void respondsWithBadRequestStatusAndValidationErrorWhenNameIsBlank() throws Exception {
            String body = """
                            {
                                "name": "   "
                            }
                        """;

            mockMvc
                    .perform(
                            patch(url + "/1")
                                    .accept(MediaType.APPLICATION_JSON)
                                    .content(body)
                                    .contentType(MediaType.APPLICATION_JSON)
                    )
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.validationErrors", containsInAnyOrder("Ingredient name is required")));

            verifyNoInteractions(ingredientService);
        }

        @Test
        @WithMockUser
        void respondsWithBadRequestStatusWhenRequestJsonIsMalformed() throws Exception {
            mockMvc
                    .perform(
                            patch(url + "/1")
                                    .accept(MediaType.APPLICATION_JSON)
                                    .content("""
                                            {"name":
                                            """)
                                    .contentType(MediaType.APPLICATION_JSON)
                    )
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.businessErrorCode").value(MALFORMED_REQUEST_BODY.getCode()))
                    .andExpect(jsonPath("$.error").value(MALFORMED_REQUEST_BODY.getClientMessage()));

            verifyNoInteractions(ingredientService);
        }

        @Test
        @WithMockUser
        void respondsWithBadRequestStatusWhenIdIsNotANumber() throws Exception {
            mockMvc
                    .perform(
                            patch(url + "/test")
                                    .accept(MediaType.APPLICATION_JSON)
                                    .content("""
                                            {"name":"Szczypior"}
                                            """)
                                    .contentType(MediaType.APPLICATION_JSON)
                    )
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.businessErrorCode").value(INVALID_PARAMETER_TYPE.getCode()));

            verifyNoInteractions(ingredientService);
        }
    }

    @Nested
    class TheDeleteIngredientMethod {

        @Test
        @WithMockUser
        void respondsWithBadRequestStatusWhenIdIsNotPositive() throws Exception {
            for (String id : List.of("0", "-1")) {
                mockMvc.perform(delete(url + "/" + id))
                        .andExpect(status().isBadRequest());
            }

            verifyNoInteractions(ingredientService);
        }

        @Test
        @WithMockUser
        void respondsWithNoContentStatusWhenAuthenticatedAndIngredientWithGivenIdExisted() throws Exception {
            mockMvc
                    .perform(
                            delete(url + "/1")
                    ).andExpect(status().isNoContent());

            verify(ingredientService).delete(1L);
        }

        @Test
        void respondsWithForbiddenStatusWhenNotAuthenticated() throws Exception {
            mockMvc
                    .perform(
                            delete(url + "/1")
                    ).andExpect(status().isForbidden());

            verifyNoInteractions(ingredientService);
        }

        @Test
        @WithMockUser
        void respondsWithNotFoundStatusAndIngredientNotFoundExceptionWhenAuthenticatedAndIngredientWithGivenNotFound() throws Exception {
            String message = "Ingredient not found";

            doThrow(new IngredientNotFoundException(message)).when(ingredientService).delete(1L);

            mockMvc
                    .perform(
                            delete(url + "/1")
                    ).andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.businessErrorCode").value(INGREDIENT_NOT_FOUND.getCode()))
                    .andExpect(jsonPath("$.businessErrorDescription").value(INGREDIENT_NOT_FOUND.getDescription()))
                    .andExpect(jsonPath("$.error").value(message));

            verify(ingredientService).delete(1L);
        }

        @Test
        @WithMockUser
        void respondsWithBadRequestStatusWhenRequestNotValid() throws Exception {
            mockMvc
                    .perform(
                            delete(url + "/test")
                    ).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.businessErrorCode").value(INVALID_PARAMETER_TYPE.getCode()));

            verifyNoInteractions(ingredientService);
        }
    }

}