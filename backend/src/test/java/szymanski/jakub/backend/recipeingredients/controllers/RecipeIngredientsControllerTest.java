package szymanski.jakub.backend.recipeingredients.controllers;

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
import szymanski.jakub.backend.recipe.TagsEnum;
import szymanski.jakub.backend.recipe.dtos.RecipeDto;
import szymanski.jakub.backend.recipe.exceptions.RecipeNotFoundException;
import szymanski.jakub.backend.recipeingredients.dtos.RecipeIngredientDto;
import szymanski.jakub.backend.recipeingredients.services.RecipeIngredientsService;

import java.util.List;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static szymanski.jakub.backend.common.exceptionhandler.BusinessErrorCodesEnum.INGREDIENT_NOT_FOUND;
import static szymanski.jakub.backend.common.exceptionhandler.BusinessErrorCodesEnum.INVALID_PARAMETER_TYPE;
import static szymanski.jakub.backend.common.exceptionhandler.BusinessErrorCodesEnum.MALFORMED_REQUEST_BODY;
import static szymanski.jakub.backend.common.exceptionhandler.BusinessErrorCodesEnum.RECIPE_NOT_FOUND;
import static szymanski.jakub.backend.common.exceptionhandler.BusinessErrorCodesEnum.UNSUPPORTED_REQUEST_MEDIA_TYPE;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class RecipeIngredientsControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RecipeIngredientsService recipeIngredientsService;

    @Nested
    class TheGetRecipeIngredientsMethod {
        private final String url = "/recipes/{id}/ingredients";

        @Test
        @WithMockUser
        void respondsWithOkStatusAndListOfAllIngredientsFromGivenRecipeWhenRecipeWithGivenIdExists() throws Exception {
            String expectedContent = """
                    [{"id":1,"recipe":{"id":1,"title":"Test recipe","description":"Test description","imageName":"Test image","tags":["CAKE"],"user":null},"ingredient":{"id":1,"name":"Test ingredient 1"},"quantity":"1 sztuka"},
                    {"id":2,"recipe":{"id":1,"title":"Test recipe","description":"Test description","imageName":"Test image","tags":["CAKE"],"user":null},"ingredient":{"id":2,"name":"Test ingredient 2"},"quantity":"szczypta"}]
                    """;
            RecipeDto recipeDto = TestDataUtil.createTestRecipeDto(
                    1L,
                    "Test recipe",
                    "Test description",
                    "Test image",
                    List.of(TagsEnum.CAKE),
                    null);
            List<IngredientDto> ingredientDtos = List.of(
                    TestDataUtil.createTestIngredientDto(1L, "Test ingredient 1"),
                    TestDataUtil.createTestIngredientDto(2L, "Test ingredient 2")
            );

            List<RecipeIngredientDto> recipeIngredientDtos = List.of(
                    TestDataUtil.createTestRecipeIngredientDto(1L, recipeDto, ingredientDtos.getFirst(), "1 sztuka"),
                    TestDataUtil.createTestRecipeIngredientDto(2L, recipeDto, ingredientDtos.get(1), "szczypta")
            );

            when(recipeIngredientsService.findRecipeIngredients(1L)).thenReturn(recipeIngredientDtos);

            mockMvc.perform(get(url, 1L)
                            .accept(MediaType.APPLICATION_JSON))
                    .andExpect(status().isOk())
                    .andExpect(content().json(expectedContent));

            verify(recipeIngredientsService).findRecipeIngredients(1L);
        }

        @Test
        @WithMockUser
        void respondsWithOkStatusAndEmptyListWhenRecipeHasNoIngredients() throws Exception {
            when(recipeIngredientsService.findRecipeIngredients(1L)).thenReturn(List.of());

            mockMvc.perform(get(url, 1L).accept(MediaType.APPLICATION_JSON))
                    .andExpect(status().isOk())
                    .andExpect(content().json("[]"));

            verify(recipeIngredientsService).findRecipeIngredients(1L);
        }

        @Test
        @WithMockUser
        void respondsWithBadRequestStatusWhenRecipeIdIsNotPositive() throws Exception {
            for (String id : List.of("0", "-1")) {
                mockMvc.perform(get(url, id)
                                .accept(MediaType.APPLICATION_JSON))
                        .andExpect(status().isBadRequest())
                        .andExpect(jsonPath("$.validationErrors").value(
                                containsInAnyOrder("ID must be positive")
                        ));
            }

            verifyNoInteractions(recipeIngredientsService);
        }

        @Test
        @WithMockUser
        void respondsWithBadRequestStatusAndTypeErrorDetailsWhenRecipeIdIsNotNumeric() throws Exception {
            mockMvc.perform(get(url, "not-a-number")
                            .accept(MediaType.APPLICATION_JSON))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.businessErrorCode").value(INVALID_PARAMETER_TYPE.getCode()))
                    .andExpect(jsonPath("$.businessErrorDescription").value(INVALID_PARAMETER_TYPE.getDescription()))
                    .andExpect(jsonPath("$.error").value(INVALID_PARAMETER_TYPE.getClientMessage().formatted("id")));

            verifyNoInteractions(recipeIngredientsService);
        }

        @Test
        void respondsWithForbiddenStatusWhenNotAuthenticated() throws Exception {
            mockMvc.perform(get(url, 1L)
                            .accept(MediaType.APPLICATION_JSON))
                    .andExpect(status().isForbidden());

            verifyNoInteractions(recipeIngredientsService);
        }

        @Test
        @WithMockUser
        void respondsWithNotFoundStatusAndRecipeNotFoundExceptionWhenRecipeWithGivenIdNotFound() throws Exception {
            String message = "Test exception thrown";

            when(recipeIngredientsService.findRecipeIngredients(1L)).thenThrow(new RecipeNotFoundException(message));

            mockMvc.perform(get(url, 1L)
                            .accept(MediaType.APPLICATION_JSON))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.businessErrorCode").value(RECIPE_NOT_FOUND.getCode()))
                    .andExpect(jsonPath("$.businessErrorDescription").value(RECIPE_NOT_FOUND.getDescription()))
                    .andExpect(jsonPath("$.error").value(RECIPE_NOT_FOUND.getDescription()));

            verify(recipeIngredientsService).findRecipeIngredients(1L);
        }
    }

    @Nested
    class TheGetIngredientRecipesMethod {

        private final String url = "/ingredients/{id}/recipes";

        @Test
        @WithMockUser
        void respondsWithOkStatusAndAllRecipesThatContainsGivenIngredientWhenIngredientIdPassed() throws Exception {
            String expectedContent = """
                    [{"id":1,"title":"Test recipe 1","description":"Test description 1","imageName":"Test image 1","tags":["DRINK"],"user":null},
                    {"id":2,"title":"Test recipe 2","description":"Test description 2","imageName":"Test image 2","tags":["DRINK"],"user":null}]
                    """;
            List<RecipeDto> recipeDtos = List.of(
                    TestDataUtil.createTestRecipeDto(
                            1L,
                            "Test recipe 1",
                            "Test description 1",
                            "Test image 1",
                            List.of(TagsEnum.DRINK),
                            null),
                    TestDataUtil.createTestRecipeDto(
                            2L,
                            "Test recipe 2",
                            "Test description 2",
                            "Test image 2",
                            List.of(TagsEnum.DRINK),
                            null)

            );

            when(recipeIngredientsService.findIngredientRecipes(1L)).thenReturn(recipeDtos);

            mockMvc.perform(get(url, 1L)
                            .accept(MediaType.APPLICATION_JSON))
                    .andExpect(status().isOk())
                    .andExpect(content().json(expectedContent));

            verify(recipeIngredientsService).findIngredientRecipes(1L);
        }

        @Test
        @WithMockUser
        void respondsWithOkStatusAndEmptyListWhenIngredientIsUsedByNoRecipes() throws Exception {
            when(recipeIngredientsService.findIngredientRecipes(1L)).thenReturn(List.of());

            mockMvc.perform(get(url, 1L).accept(MediaType.APPLICATION_JSON))
                    .andExpect(status().isOk())
                    .andExpect(content().json("[]"));

            verify(recipeIngredientsService).findIngredientRecipes(1L);
        }

        @Test
        @WithMockUser
        void respondsWithBadRequestStatusWhenIngredientIdIsNotPositive() throws Exception {
            for (String id : List.of("0", "-1")) {
                mockMvc.perform(get(url, id)
                                .accept(MediaType.APPLICATION_JSON))
                        .andExpect(status().isBadRequest())
                        .andExpect(jsonPath("$.validationErrors").value(
                                containsInAnyOrder("ID must be positive")
                        ));
            }

            verifyNoInteractions(recipeIngredientsService);
        }

        @Test
        @WithMockUser
        void respondsWithBadRequestStatusAndTypeErrorDetailsWhenIngredientIdIsNotNumeric() throws Exception {
            mockMvc.perform(get(url, "not-a-number")
                            .accept(MediaType.APPLICATION_JSON))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.businessErrorCode").value(INVALID_PARAMETER_TYPE.getCode()))
                    .andExpect(jsonPath("$.businessErrorDescription").value(INVALID_PARAMETER_TYPE.getDescription()))
                    .andExpect(jsonPath("$.error").value(INVALID_PARAMETER_TYPE.getClientMessage().formatted("id")));

            verifyNoInteractions(recipeIngredientsService);
        }

        @Test
        void respondsWithForbiddenStatusWhenNotAuthenticated() throws Exception {
            mockMvc.perform(get(url, 1L)
                            .accept(MediaType.APPLICATION_JSON))
                    .andExpect(status().isForbidden());

            verifyNoInteractions(recipeIngredientsService);
        }

        @Test
        @WithMockUser
        void respondsWithNotFoundStatusAndIngredientNotFoundExceptionWhenIngredientWithGivenIdNotExists() throws Exception {
            String message = "Test exception thrown";

            when(recipeIngredientsService.findIngredientRecipes(1L)).thenThrow(new IngredientNotFoundException(message));

            mockMvc.perform(get(url, 1L)
                            .accept(MediaType.APPLICATION_JSON))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.businessErrorCode").value(INGREDIENT_NOT_FOUND.getCode()))
                    .andExpect(jsonPath("$.businessErrorDescription").value(INGREDIENT_NOT_FOUND.getDescription()))
                    .andExpect(jsonPath("$.error").value(INGREDIENT_NOT_FOUND.getDescription()));

            verify(recipeIngredientsService).findIngredientRecipes(1L);
        }
    }

    @Nested
    class TheGetRecipesByIngredientsMethod {

        private final String url = "/recipes/ingredients";

        @Test
        @WithMockUser
        void respondsWithOkStatusAndRecipesContainingGivenIngredientsWhenListOfIngredientsPassed() throws Exception {
            String expectedContent = """
                    [{"id":1,"title":"Test title 1","description":"Test description 1","imageName":"Test image 1","tags":["BREAKFAST","SALAD"],"user":null},
                    {"id":2,"title":"Test title 2","description":"Test description 2","imageName":"Test image 2","tags":["DINNER"],"user":null}]
                    """;
            List<String> content = List.of("Sól", "Pieprz");
            List<RecipeDto> recipesToReturn = List.of(
                    TestDataUtil.createTestRecipeDto(
                            1L,
                            "Test title 1",
                            "Test description 1",
                            "Test image 1",
                            List.of(TagsEnum.BREAKFAST, TagsEnum.SALAD),
                            null),
                    TestDataUtil.createTestRecipeDto(
                            2L,
                            "Test title 2",
                            "Test description 2",
                            "Test image 2",
                            List.of(TagsEnum.DINNER),
                            null
                    )
            );

            when(recipeIngredientsService.findRecipesByIngredients(content)).thenReturn(recipesToReturn);

            mockMvc.perform(post(url)
                            .accept(MediaType.APPLICATION_JSON)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("[\"Sól\",\"Pieprz\"]"))
                    .andExpect(status().isOk())
                    .andExpect(content().json(expectedContent));

            verify(recipeIngredientsService).findRecipesByIngredients(content);
        }

        @Test
        @WithMockUser
        void respondsWithOkStatusAndEmptyListWhenNoRecipesContainAllIngredients() throws Exception {
            List<String> ingredients = List.of("Sól", "Pieprz");
            when(recipeIngredientsService.findRecipesByIngredients(ingredients)).thenReturn(List.of());

            mockMvc.perform(post(url)
                            .accept(MediaType.APPLICATION_JSON)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("[\"Sól\",\"Pieprz\"]"))
                    .andExpect(status().isOk())
                    .andExpect(content().json("[]"));

            verify(recipeIngredientsService).findRecipesByIngredients(ingredients);
        }

        @Test
        @WithMockUser
        void respondsWithBadRequestStatusWhenEmptyListPassed() throws Exception {
            mockMvc.perform(post(url)
                            .accept(MediaType.APPLICATION_JSON)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("[]"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.validationErrors").value(
                            containsInAnyOrder("Ingredient list must not be empty")
                    ));

            verifyNoInteractions(recipeIngredientsService);
        }

        @Test
        @WithMockUser
        void respondsWithBadRequestStatusWhenIngredientListIsNull() throws Exception {
            mockMvc.perform(post(url)
                            .accept(MediaType.APPLICATION_JSON)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("null"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.businessErrorCode").value(MALFORMED_REQUEST_BODY.getCode()))
                    .andExpect(jsonPath("$.error").value(MALFORMED_REQUEST_BODY.getClientMessage()));

            verifyNoInteractions(recipeIngredientsService);
        }

        @Test
        @WithMockUser
        void respondsWithBadRequestStatusWhenIngredientListContainsNull() throws Exception {
            mockMvc.perform(post(url)
                            .accept(MediaType.APPLICATION_JSON)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("[null]"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.validationErrors").value(
                            containsInAnyOrder("Ingredient cannot be blank")
                    ));

            verifyNoInteractions(recipeIngredientsService);
        }

        @Test
        @WithMockUser
        void respondsWithBadRequestStatusWhenIngredientListContainsBlankValue() throws Exception {
            mockMvc.perform(post(url)
                            .accept(MediaType.APPLICATION_JSON)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("[\"   \"]"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.validationErrors").value(
                            containsInAnyOrder("Ingredient cannot be blank")
                    ));

            verifyNoInteractions(recipeIngredientsService);
        }

        @Test
        void respondsWithForbiddenStatusWhenNotAuthenticated() throws Exception {
            mockMvc.perform(post(url)
                            .accept(MediaType.APPLICATION_JSON))
                    .andExpect(status().isForbidden());

            verifyNoInteractions(recipeIngredientsService);
        }

        @Test
        @WithMockUser
        void respondsWithBadRequestStatusWhenRequestBodyIsMissing() throws Exception {
            mockMvc.perform(post(url)
                            .accept(MediaType.APPLICATION_JSON)
                            .contentType(MediaType.APPLICATION_JSON))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.businessErrorCode").value(MALFORMED_REQUEST_BODY.getCode()))
                    .andExpect(jsonPath("$.error").value(MALFORMED_REQUEST_BODY.getClientMessage()));

            verifyNoInteractions(recipeIngredientsService);
        }

        @Test
        @WithMockUser
        void respondsWithUnsupportedMediaTypeStatusWhenRequestIsNotJson() throws Exception {
            mockMvc.perform(post(url)
                            .accept(MediaType.APPLICATION_JSON)
                            .contentType(MediaType.TEXT_PLAIN)
                            .content("Sól"))
                    .andExpect(status().isUnsupportedMediaType())
                    .andExpect(jsonPath("$.businessErrorCode").value(UNSUPPORTED_REQUEST_MEDIA_TYPE.getCode()));

            verifyNoInteractions(recipeIngredientsService);
        }

        @Test
        @WithMockUser
        void respondsWithBadRequestStatusWhenJsonBodyIsMalformed() throws Exception {
            mockMvc.perform(post(url)
                            .accept(MediaType.APPLICATION_JSON)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("[\"Sól\""))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.businessErrorCode").value(MALFORMED_REQUEST_BODY.getCode()))
                    .andExpect(jsonPath("$.error").value(MALFORMED_REQUEST_BODY.getClientMessage()));

            verifyNoInteractions(recipeIngredientsService);
        }

        @Test
        @WithMockUser
        void respondsWithBadRequestStatusWhenJsonBodyIsNotAnArray() throws Exception {
            mockMvc.perform(post(url)
                            .accept(MediaType.APPLICATION_JSON)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"ingredients\":[\"Sól\"]}"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.businessErrorCode").value(MALFORMED_REQUEST_BODY.getCode()))
                    .andExpect(jsonPath("$.error").value(MALFORMED_REQUEST_BODY.getClientMessage()));

            verifyNoInteractions(recipeIngredientsService);
        }

        @Test
        @WithMockUser
        void respondsWithNotFoundStatusAndIngredientNotFoundExceptionWhenNotExistingIngredientPassed() throws Exception {
            List<String> content = List.of("Sól", "Pieprz");

            String message = "Test exception thrown";

            when(recipeIngredientsService.findRecipesByIngredients(content)).thenThrow(new IngredientNotFoundException(message));

            mockMvc.perform(post(url)
                            .accept(MediaType.APPLICATION_JSON)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("[\"Sól\",\"Pieprz\"]"))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.businessErrorCode").value(INGREDIENT_NOT_FOUND.getCode()))
                    .andExpect(jsonPath("$.businessErrorDescription").value(INGREDIENT_NOT_FOUND.getDescription()))
                    .andExpect(jsonPath("$.error").value(INGREDIENT_NOT_FOUND.getDescription()));

            verify(recipeIngredientsService).findRecipesByIngredients(content);
        }
    }
}
