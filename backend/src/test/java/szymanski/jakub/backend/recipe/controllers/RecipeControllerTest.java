package szymanski.jakub.backend.recipe.controllers;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import szymanski.jakub.backend.support.utils.TestDataUtil;
import szymanski.jakub.backend.recipe.TagsEnum;
import szymanski.jakub.backend.recipe.dtos.IngredientQuantityDto;
import szymanski.jakub.backend.recipe.dtos.RecipeDto;
import szymanski.jakub.backend.recipe.dtos.requests.CreateRecipeRequest;
import szymanski.jakub.backend.recipe.exceptions.RecipeNotFoundException;
import szymanski.jakub.backend.recipe.services.RecipeService;
import szymanski.jakub.backend.user.dtos.UserDto;
import szymanski.jakub.backend.user.exceptions.UserNotFoundException;

import java.util.Arrays;
import java.util.List;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static szymanski.jakub.backend.common.exceptionhandler.BusinessErrorCodesEnum.RECIPE_NOT_FOUND;
import static szymanski.jakub.backend.common.exceptionhandler.BusinessErrorCodesEnum.INVALID_PARAMETER_TYPE;
import static szymanski.jakub.backend.common.exceptionhandler.BusinessErrorCodesEnum.MALFORMED_REQUEST_BODY;
import static szymanski.jakub.backend.common.exceptionhandler.BusinessErrorCodesEnum.UNSUPPORTED_REQUEST_MEDIA_TYPE;
import static szymanski.jakub.backend.common.exceptionhandler.BusinessErrorCodesEnum.UNEXPECTED_ERROR;
import static szymanski.jakub.backend.common.exceptionhandler.BusinessErrorCodesEnum.USER_NOT_FOUND;


@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class RecipeControllerTest {

    private static final int RECIPE_TITLE_MAX_LENGTH = 100;
    private static final int RECIPE_DESCRIPTION_MAX_LENGTH = 32768;
    private static final int RECIPE_IMAGE_NAME_MAX_LENGTH = 30;
    private static final int INGREDIENT_NAME_MAX_LENGTH = 50;
    private static final int INGREDIENT_QUANTITY_MAX_LENGTH = 30;
    private final String url = "/recipes";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RecipeService recipeService;

    @Nested
    class TheGetRecipesMethod {

        @Test
        @WithMockUser
        void respondsWithOkStatusAndCallsFindAllWithPaginationMethodWhenListOfTagsIsNull() throws Exception {
            String description = "Test description ąęśćźżółń";
            Page<RecipeDto> recipesToReturn = new PageImpl<>(List.of(
                    TestDataUtil.createTestRecipeDto(1L, "Test title", description, "", null, null)
            ));

            when(recipeService.findAllWithPagination(any(Pageable.class))).thenReturn(recipesToReturn);

            mockMvc.perform(get(url)
                            .accept(MediaType.APPLICATION_JSON)
                            .contentType(MediaType.APPLICATION_JSON)
                            .param("page", "0")
                            .param("size", "10")
                            .param("sort", "id,asc")
                            .content("null")
                    ).andExpect(status().isOk())
                    .andExpect(jsonPath("$.content[0].id").value(1))
                    .andExpect(jsonPath("$.content[0].title").value("Test title"))
                    .andExpect(jsonPath("$.content[0].description").value(description))
                    .andExpect(jsonPath("$.content[0].imageName").value(""));

            verify(recipeService).findAllWithPagination(
                    PageRequest.of(0, 10, Sort.by("id").ascending())
            );
        }

        @Test
        @WithMockUser
        void respondsWithOkStatusAndCallsFindAllWithPaginationMethodWhenListOfTagsIsEmpty() throws Exception {
            Pageable defaultPageable = PageRequest.of(0, 20);
            when(recipeService.findAllWithPagination(defaultPageable))
                    .thenReturn(new PageImpl<>(List.of(), defaultPageable, 0));

            mockMvc.perform(get(url)
                            .accept(MediaType.APPLICATION_JSON)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("[]"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.content").isEmpty());

            verify(recipeService).findAllWithPagination(defaultPageable);
        }

        @Test
        @WithMockUser
        void respondsWithBadRequestStatusAndMalformedJsonErrorWhenRequestBodyIsMalformed() throws Exception {
            mockMvc.perform(get(url)
                            .accept(MediaType.APPLICATION_JSON)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{ malformed json")
                    ).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.businessErrorCode").value(MALFORMED_REQUEST_BODY.getCode()))
                    .andExpect(jsonPath("$.error").value(MALFORMED_REQUEST_BODY.getClientMessage()));

            verifyNoInteractions(recipeService);
        }

        @Test
        @WithMockUser
        void respondsWithBadRequestStatusAndMalformedJsonErrorWhenTagNameIsInvalid() throws Exception {
            mockMvc.perform(get(url)
                            .accept(MediaType.APPLICATION_JSON)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("[\"NOT_A_TAG\"]")
                    ).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.businessErrorCode").value(MALFORMED_REQUEST_BODY.getCode()))
                    .andExpect(jsonPath("$.error").value(MALFORMED_REQUEST_BODY.getClientMessage()));

            verifyNoInteractions(recipeService);
        }

        @Test
        @WithMockUser
        void respondsWithBadRequestStatusAndMalformedJsonErrorWhenTagRequestBodyIsNotAnArray() throws Exception {
            mockMvc.perform(get(url)
                            .accept(MediaType.APPLICATION_JSON)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"tag\":\"MAIN_COURSE\"}")
                    ).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.businessErrorCode").value(MALFORMED_REQUEST_BODY.getCode()))
                    .andExpect(jsonPath("$.error").value(MALFORMED_REQUEST_BODY.getClientMessage()));

            verifyNoInteractions(recipeService);
        }

        @Test
        @WithMockUser
        void respondsWithBadRequestStatusWhenTagListContainsNull() throws Exception {
            mockMvc.perform(get(url)
                            .accept(MediaType.APPLICATION_JSON)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("[null]"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.validationErrors").value(
                            containsInAnyOrder("Tag cannot be null")
                    ));

            verifyNoInteractions(recipeService);
        }

        @Test
        @WithMockUser
        void respondsWithOkStatusAndDefaultPaginationWhenPageAndSizeAreNotProvided() throws Exception {
            Pageable defaultPageable = PageRequest.of(0, 20);
            when(recipeService.findAllWithPagination(defaultPageable))
                    .thenReturn(new PageImpl<>(List.of(), defaultPageable, 0));

            mockMvc.perform(get(url)
                            .accept(MediaType.APPLICATION_JSON)
                    ).andExpect(status().isOk())
                    .andExpect(jsonPath("$.content").isEmpty());

            verify(recipeService).findAllWithPagination(defaultPageable);
        }

        @Test
        @WithMockUser
        void respondsWithOkStatusAndDefaultPaginationWhenPageParameterIsNotANumber() throws Exception {
            Pageable defaultPageable = PageRequest.of(0, 20);
            when(recipeService.findAllWithPagination(defaultPageable))
                    .thenReturn(new PageImpl<>(List.of(), defaultPageable, 0));

            mockMvc.perform(get(url)
                            .accept(MediaType.APPLICATION_JSON)
                            .param("page", "not-a-number")
                    ).andExpect(status().isOk());

            verify(recipeService).findAllWithPagination(defaultPageable);
        }

        @Test
        @WithMockUser
        void respondsWithOkStatusAndDefaultPaginationWhenSizeParameterIsNotANumber() throws Exception {
            Pageable defaultPageable = PageRequest.of(0, 20);
            when(recipeService.findAllWithPagination(defaultPageable))
                    .thenReturn(new PageImpl<>(List.of(), defaultPageable, 0));

            mockMvc.perform(get(url)
                            .accept(MediaType.APPLICATION_JSON)
                            .param("size", "not-a-number")
                    ).andExpect(status().isOk());

            verify(recipeService).findAllWithPagination(defaultPageable);
        }

        @Test
        @WithMockUser
        void respondsWithOkStatusAndDefaultPaginationWhenPageAndSizeAreNegative() throws Exception {
            Pageable defaultPageable = PageRequest.of(0, 20);
            when(recipeService.findAllWithPagination(defaultPageable))
                    .thenReturn(new PageImpl<>(List.of(), defaultPageable, 0));

            mockMvc.perform(get(url)
                            .accept(MediaType.APPLICATION_JSON)
                            .param("page", "-1")
                            .param("size", "-5")
                    ).andExpect(status().isOk());

            verify(recipeService).findAllWithPagination(defaultPageable);
        }

        @Test
        @WithMockUser
        void respondsWithOkStatusAndPassesSortFieldToServiceWhenSortFieldIsNotKnownByController() throws Exception {
            Pageable pageable = PageRequest.of(0, 20, Sort.by("unsupportedField").ascending());
            when(recipeService.findAllWithPagination(pageable))
                    .thenReturn(new PageImpl<>(List.of(), pageable, 0));

            mockMvc.perform(get(url)
                            .accept(MediaType.APPLICATION_JSON)
                            .param("sort", "unsupportedField,asc")
                    ).andExpect(status().isOk());

            verify(recipeService).findAllWithPagination(pageable);
        }

        @Test
        @WithMockUser
        void respondsWithInternalServerErrorWhenFindAllWithPaginationThrowsUnexpectedException() throws Exception {
            String message = "Unexpected service failure";
            when(recipeService.findAllWithPagination(any(Pageable.class)))
                    .thenThrow(new IllegalStateException(message));

            mockMvc.perform(get(url)
                            .accept(MediaType.APPLICATION_JSON)
                    ).andExpect(status().isInternalServerError())
                    .andExpect(jsonPath("$.businessErrorCode").value(UNEXPECTED_ERROR.getCode()))
                    .andExpect(jsonPath("$.businessErrorDescription").value(UNEXPECTED_ERROR.getDescription()))
                    .andExpect(jsonPath("$.error").value(UNEXPECTED_ERROR.getClientMessage()));

            verify(recipeService).findAllWithPagination(any(Pageable.class));
        }

        @Test
        @WithMockUser
        void respondsWithInternalServerErrorWhenFindAllByTagsThrowsUnexpectedException() throws Exception {
            String message = "Unexpected service failure";
            when(recipeService.findAllByTags(any(), any(Pageable.class)))
                    .thenThrow(new IllegalStateException(message));

            mockMvc.perform(get(url)
                            .accept(MediaType.APPLICATION_JSON)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("[\"MAIN_COURSE\"]")
                    ).andExpect(status().isInternalServerError())
                    .andExpect(jsonPath("$.businessErrorCode").value(UNEXPECTED_ERROR.getCode()))
                    .andExpect(jsonPath("$.businessErrorDescription").value(UNEXPECTED_ERROR.getDescription()))
                    .andExpect(jsonPath("$.error").value(UNEXPECTED_ERROR.getClientMessage()));

            verify(recipeService).findAllByTags(
                    List.of(TagsEnum.MAIN_COURSE),
                    PageRequest.of(0, 20)
            );
        }

        @Test
        @WithMockUser
        void respondsWithOkStatusAndAllRecipesWhenListOfTagsIsEmpty() throws Exception {
            Page<RecipeDto> recipesToReturn = new PageImpl<>(List.of(
                    TestDataUtil.createTestRecipeDto(1L, "Test title", "Test description ąęśćźżółń", "", null, null)
            ));

            when(recipeService.findAllWithPagination(any(Pageable.class))).thenReturn(recipesToReturn);
            mockMvc.perform(get(url)
                            .accept(MediaType.APPLICATION_JSON)
                            .contentType(MediaType.APPLICATION_JSON)
                            .param("page", "0")
                            .param("size", "10")
                            .param("sort", "id,asc")
                            .content("[]")
                    ).andExpect(status().isOk())
                    .andExpect(jsonPath("$.content[0].title").value("Test title"));

            verify(recipeService).findAllWithPagination(
                    PageRequest.of(0, 10, Sort.by("id").ascending())
            );
        }

        @Test
        @WithMockUser
        void respondsWithOkStatusAndEmptyPageWhenNoRecipesMatchPage() throws Exception {
            Pageable pageable = PageRequest.of(1, 5, Sort.by("title").descending());
            when(recipeService.findAllWithPagination(any(Pageable.class)))
                    .thenReturn(new PageImpl<>(List.of(), pageable, 0));

            mockMvc.perform(get(url)
                            .accept(MediaType.APPLICATION_JSON)
                            .param("page", "1")
                            .param("size", "5")
                            .param("sort", "title,desc")
                    ).andExpect(status().isOk())
                    .andExpect(jsonPath("$.content").isEmpty())
                    .andExpect(jsonPath("$.totalElements").value(0))
                    .andExpect(jsonPath("$.number").value(1))
                    .andExpect(jsonPath("$.size").value(5));

            verify(recipeService).findAllWithPagination(
                    PageRequest.of(1, 5, Sort.by("title").descending())
            );
        }

        @Test
        @WithMockUser
        void respondsWithOkStatusRecipesFilteredByTagsWhenListOfTagsInRequestNotEmpty() throws Exception {
            Page<RecipeDto> recipesToReturn = new PageImpl<>(List.of(
                    TestDataUtil.createTestRecipeDto(
                            1L,
                            "Test title",
                            "Test description ąęśćźżółń",
                            "",
                            List.of(TagsEnum.MAIN_COURSE),
                            null)
            ));

            when(recipeService.findAllByTags(any(), any(Pageable.class))).thenReturn(recipesToReturn);
            mockMvc.perform(get(url)
                            .accept(MediaType.APPLICATION_JSON)
                            .contentType(MediaType.APPLICATION_JSON)
                            .param("page", "0")
                            .param("size", "10")
                            .param("sort", "id,asc")
                            .content("[\"MAIN_COURSE\"]")
                    ).andExpect(status().isOk())
                    .andExpect(jsonPath("$.content[0].title").value("Test title"))
                    .andExpect(jsonPath("$.content[0].tags[0]").value("MAIN_COURSE"));

            verify(recipeService).findAllByTags(
                    List.of(TagsEnum.MAIN_COURSE),
                    PageRequest.of(0, 10, Sort.by("id").ascending())
            );
        }

        @Test
        void respondsWithForbiddenStatusWhenNotAuthenticated() throws Exception {
            mockMvc.perform(get(url)
                            .accept(MediaType.APPLICATION_JSON)
                            .contentType(MediaType.APPLICATION_JSON)
                            .param("page", "0")
                            .param("size", "10")
                            .param("sort", "id,asc")
                            .content("[]")
                    ).andExpect(status().isForbidden());

            verifyNoInteractions(recipeService);
        }
    }

    @Nested
    class TheGetMyRecipesMethod {

        @Test
        @WithMockUser(username = "recipe-owner")
        void respondsWithOkStatusAndAllRecipesAssociatedWithUserWhenUserExists() throws Exception {
            Page<RecipeDto> recipesToReturn = new PageImpl<>(List.of(
                    TestDataUtil.createTestRecipeDto(
                            1L,
                            "Test title",
                            "Test description ąęśćźżółń",
                            "",
                            List.of(TagsEnum.MAIN_COURSE),
                            null)
            ));

            when(recipeService.findAllByAuthor(any(Pageable.class), any(Authentication.class))).thenReturn(recipesToReturn);

            mockMvc.perform(get(url + "/my")
                            .accept(MediaType.APPLICATION_JSON)
                            .param("page", "0")
                            .param("size", "10")
                            .param("sort", "id,asc")
                    ).andExpect(status().isOk())
                    .andExpect(jsonPath("$.content[0].id").value(1))
                    .andExpect(jsonPath("$.content[0].tags[0]").value("MAIN_COURSE"));

            ArgumentCaptor<Authentication> authenticationCaptor = ArgumentCaptor.forClass(Authentication.class);
            verify(recipeService).findAllByAuthor(
                    eq(PageRequest.of(0, 10, Sort.by("id").ascending())),
                    authenticationCaptor.capture()
            );
            assertEquals("recipe-owner", authenticationCaptor.getValue().getName());
        }

        @Test
        @WithMockUser
        void respondsWithNotFoundStatusAndUserNotFoundExceptionWhenAuthenticatedUserNotFound() throws Exception {
            String message = "Test exception thrown";
            Pageable pageable = PageRequest.of(0, 10, Sort.by("id").ascending());
            when(recipeService.findAllByAuthor(eq(pageable), any(Authentication.class)))
                    .thenThrow(new UserNotFoundException(message));

            mockMvc.perform(get(url + "/my")
                            .accept(MediaType.APPLICATION_JSON)
                            .param("page", "0")
                            .param("size", "10")
                            .param("sort", "id,asc")
                    ).andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.businessErrorCode").value(USER_NOT_FOUND.getCode()))
                    .andExpect(jsonPath("$.businessErrorDescription").value(USER_NOT_FOUND.getDescription()))
                    .andExpect(jsonPath("$.error").value(USER_NOT_FOUND.getDescription()));

            verify(recipeService).findAllByAuthor(eq(pageable), any(Authentication.class));
        }

        @Test
        void respondsWithForbiddenStatusWhenNotAuthenticated() throws Exception {
            mockMvc.perform(get(url + "/my")
                    .accept(MediaType.APPLICATION_JSON)
                    .param("page", "0")
                    .param("size", "10")
                    .param("sort", "id,asc")
            ).andExpect(status().isForbidden());

            verifyNoInteractions(recipeService);
        }
    }

    @Nested
    class TheGetRecipesByAuthorMethod {

        @Test
        @WithMockUser
        void respondsWithOkStatusAndAllRecipesAssociatedWithUserWithGivenIdWhenUserWithGivenIdExists() throws Exception {
            Page<RecipeDto> recipesToReturn = new PageImpl<>(List.of(
                    TestDataUtil.createTestRecipeDto(
                            1L,
                            "Test title",
                            "Test description ąęśćźżółń",
                            "",
                            List.of(TagsEnum.MAIN_COURSE),
                            null)
            ));

            when(recipeService.findAllByAuthor(any(Pageable.class), eq(1L))).thenReturn(recipesToReturn);

            mockMvc.perform(get(url + "/user/1")
                            .accept(MediaType.APPLICATION_JSON)
                            .param("page", "0")
                            .param("size", "10")
                            .param("sort", "id,asc")
                    ).andExpect(status().isOk())
                    .andExpect(jsonPath("$.content[0].id").value(1))
                    .andExpect(jsonPath("$.content[0].tags[0]").value("MAIN_COURSE"));

            verify(recipeService).findAllByAuthor(
                    PageRequest.of(0, 10, Sort.by("id").ascending()),
                    1L
            );
        }

        @Test
        @WithMockUser
        void respondsWithNotFoundStatusAndUserNotFoundExceptionWhenUserWithGivenIdNotFound() throws Exception {
            String message = "Test exception thrown";
            Pageable pageable = PageRequest.of(0, 10, Sort.by("id").ascending());
            when(recipeService.findAllByAuthor(eq(pageable), eq(1L)))
                    .thenThrow(new UserNotFoundException(message));

            mockMvc.perform(get(url + "/user/1")
                            .accept(MediaType.APPLICATION_JSON)
                            .param("page", "0")
                            .param("size", "10")
                            .param("sort", "id,asc")
                    ).andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.businessErrorCode").value(USER_NOT_FOUND.getCode()))
                    .andExpect(jsonPath("$.businessErrorDescription").value(USER_NOT_FOUND.getDescription()))
                    .andExpect(jsonPath("$.error").value(USER_NOT_FOUND.getDescription()));

            verify(recipeService).findAllByAuthor(pageable, 1L);
        }

        @Test
        @WithMockUser
        void respondsWithBadRequestStatusWhenAuthorIdIsNotPositive() throws Exception {
            for (String id : List.of("0", "-1")) {
                mockMvc.perform(get(url + "/user/" + id)
                                .accept(MediaType.APPLICATION_JSON))
                        .andExpect(status().isBadRequest())
                        .andExpect(jsonPath("$.validationErrors", containsInAnyOrder("ID must be positive")));
            }

            verifyNoInteractions(recipeService);
        }

        @Test
        void respondsWithForbiddenStatusWhenNotAuthenticated() throws Exception {
            mockMvc.perform(get(url + "/user/1")
                    .accept(MediaType.APPLICATION_JSON)
                    .param("page", "0")
                    .param("size", "10")
                    .param("sort", "id,asc")
            ).andExpect(status().isForbidden());

            verifyNoInteractions(recipeService);
        }
    }

    @Nested
    class TheGetRecipeMethod {

        @Test
        @WithMockUser
        void respondsWithOkStatusAndRecipeWhenRecipeWithGivenIdExists() throws Exception {
            Long id = 1L;
            String title = "Test title";
            String description = "Test description";
            String imageName = "Test image name";
            RecipeDto recipeDto = TestDataUtil.createTestRecipeDto(
                    id,
                    title,
                    description,
                    imageName,
                    null,
                    null
            );

            when(recipeService.find(id)).thenReturn(recipeDto);

            mockMvc.perform(get(url + "/1")
                        .accept(MediaType.APPLICATION_JSON)
                    ).andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(id))
                    .andExpect(jsonPath("$.title").value(title))
                    .andExpect(jsonPath("$.description").value(description))
                    .andExpect(jsonPath("$.imageName").value(imageName))
                    .andExpect(jsonPath("$.tags").isEmpty())
                    .andExpect(jsonPath("$.user").isEmpty());

            verify(recipeService).find(id);
        }

        @Test
        @WithMockUser
        void respondsWithNotFoundStatusAndRecipeNotFoundExceptionWhenRecipeWithGivenIdNotExists() throws Exception {
            String message = "Test exception thrown";

            when(recipeService.find(1L)).thenThrow(new RecipeNotFoundException(message));

            mockMvc.perform(get(url + "/1")
                            .accept(MediaType.APPLICATION_JSON)
                    ).andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.businessErrorCode").value(RECIPE_NOT_FOUND.getCode()))
                    .andExpect(jsonPath("$.businessErrorDescription").value(RECIPE_NOT_FOUND.getDescription()))
                    .andExpect(jsonPath("$.error").value(RECIPE_NOT_FOUND.getDescription()));

            verify(recipeService).find(1L);
        }

        @Test
        @WithMockUser
        void respondsWithBadRequestStatusWhenNotANumberPassed() throws Exception {
            mockMvc.perform(get(url + "/test")
                            .accept(MediaType.APPLICATION_JSON)
            ).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.businessErrorCode").value(INVALID_PARAMETER_TYPE.getCode()));

            verifyNoInteractions(recipeService);
        }

        @Test
        @WithMockUser
        void respondsWithBadRequestStatusWhenRecipeIdIsNotPositive() throws Exception {
            for (String id : List.of("0", "-1")) {
                mockMvc.perform(get(url + "/" + id)
                                .accept(MediaType.APPLICATION_JSON))
                        .andExpect(status().isBadRequest())
                        .andExpect(jsonPath("$.validationErrors", containsInAnyOrder("ID must be positive")));
            }

            verifyNoInteractions(recipeService);
        }

        @Test
        void respondsWithForbiddenStatusWhenNotAuthenticated() throws Exception {
            mockMvc.perform(get(url + "/1")
                    .accept(MediaType.APPLICATION_JSON)
            ).andExpect(status().isForbidden());

            verifyNoInteractions(recipeService);
        }
    }

    @Nested
    class TheCreateRecipeMethod {

        @Test
        @WithMockUser(username = "recipe-owner")
        void respondsWithCreatedStatusAndCreatedRecipeIdWhenRequestValid() throws Exception {
            String title = "Test title";
            String description = "Test description";
            String imageName = "Test image name";
            List<IngredientQuantityDto> ingredients = List.of(
                    new IngredientQuantityDto("Test ingredient", "1 cup")
            );

            CreateRecipeRequest request = TestDataUtil.createTestCreateRecipeRequest(
                    title,
                    description,
                    imageName,
                    List.of(TagsEnum.MAIN_COURSE),
                    ingredients
            );

            when(recipeService.create(any(CreateRecipeRequest.class), any(Authentication.class)))
                    .thenReturn(1L);

            mockMvc.perform(post(url)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(new ObjectMapper().writeValueAsString(request))
                            .accept(MediaType.APPLICATION_JSON)
                    )
                    .andExpect(status().isCreated())
                    .andExpect(content().string("1"));

            ArgumentCaptor<CreateRecipeRequest> requestCaptor = ArgumentCaptor.forClass(CreateRecipeRequest.class);
            ArgumentCaptor<Authentication> authenticationCaptor = ArgumentCaptor.forClass(Authentication.class);
            verify(recipeService).create(requestCaptor.capture(), authenticationCaptor.capture());
            assertEquals(request.title(), requestCaptor.getValue().title());
            assertEquals(request.description(), requestCaptor.getValue().description());
            assertEquals(request.imageName(), requestCaptor.getValue().imageName());
            assertEquals(request.tags(), requestCaptor.getValue().tags());
            assertEquals(request.ingredients().get(0).getName(), requestCaptor.getValue().ingredients().get(0).getName());
            assertEquals(request.ingredients().get(0).getQuantity(), requestCaptor.getValue().ingredients().get(0).getQuantity());
            assertEquals("recipe-owner", authenticationCaptor.getValue().getName());
        }

        @Test
        @WithMockUser
        void respondsWithBadRequestStatusWhenTitleIsEmpty() throws Exception {
            CreateRecipeRequest request = TestDataUtil.createTestCreateRecipeRequest(
                    "",
                    "Test description",
                    "Test image name",
                    List.of(TagsEnum.MAIN_COURSE),
                    List.of(new IngredientQuantityDto("Test ingredient", "1 cup"))
            );

            mockMvc.perform(post(url)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(new ObjectMapper().writeValueAsString(request))
                            .accept(MediaType.APPLICATION_JSON)
                    )
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.validationErrors").isArray())
                    .andExpect(jsonPath("$.validationErrors").value(
                            containsInAnyOrder("Title cannot be empty")
                    ));

            verifyNoInteractions(recipeService);
        }

        @Test
        @WithMockUser
        void respondsWithBadRequestStatusWhenTagsAreNull() throws Exception {
            CreateRecipeRequest request = TestDataUtil.createTestCreateRecipeRequest(
                    "Test title",
                    "Test description",
                    "Test image name",
                    null,
                    List.of(new IngredientQuantityDto("Test ingredient", "1 cup"))
            );

            mockMvc.perform(post(url)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(new ObjectMapper().writeValueAsString(request))
                            .accept(MediaType.APPLICATION_JSON)
                    ).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.validationErrors").value(
                            containsInAnyOrder("Tags list cannot be null", "Tags list cannot be empty")
                    ));

            verifyNoInteractions(recipeService);
        }

        @Test
        @WithMockUser
        void respondsWithBadRequestStatusWhenTagsAreEmpty() throws Exception {
            CreateRecipeRequest request = TestDataUtil.createTestCreateRecipeRequest(
                    "Test title",
                    "Test description",
                    "Test image name",
                    List.of(),
                    List.of(new IngredientQuantityDto("Test ingredient", "1 cup"))
            );

            mockMvc.perform(post(url)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(new ObjectMapper().writeValueAsString(request))
                            .accept(MediaType.APPLICATION_JSON)
                    ).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.validationErrors").value(
                            containsInAnyOrder("Tags list cannot be empty")
                    ));

            verifyNoInteractions(recipeService);
        }

        @Test
        @WithMockUser
        void respondsWithBadRequestStatusWhenTagEntryIsNull() throws Exception {
            CreateRecipeRequest request = TestDataUtil.createTestCreateRecipeRequest(
                    "Test title",
                    "Test description",
                    "Test image name",
                    Arrays.asList((TagsEnum) null),
                    List.of(new IngredientQuantityDto("Test ingredient", "1 cup"))
            );

            mockMvc.perform(post(url)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(new ObjectMapper().writeValueAsString(request))
                            .accept(MediaType.APPLICATION_JSON)
                    ).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.validationErrors").value(
                            containsInAnyOrder("Tag cannot be null")
                    ));

            verifyNoInteractions(recipeService);
        }

        @Test
        @WithMockUser
        void respondsWithBadRequestStatusWhenIngredientsAreNull() throws Exception {
            CreateRecipeRequest request = TestDataUtil.createTestCreateRecipeRequest(
                    "Test title",
                    "Test description",
                    "Test image name",
                    List.of(TagsEnum.MAIN_COURSE),
                    null
            );

            mockMvc.perform(post(url)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(new ObjectMapper().writeValueAsString(request))
                            .accept(MediaType.APPLICATION_JSON)
                    ).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.validationErrors").value(
                            containsInAnyOrder("Ingredients list cannot be null", "Ingredients list cannot be empty")
                    ));

            verifyNoInteractions(recipeService);
        }

        @Test
        @WithMockUser
        void respondsWithBadRequestStatusWhenIngredientEntryIsNull() throws Exception {
            CreateRecipeRequest request = TestDataUtil.createTestCreateRecipeRequest(
                    "Test title",
                    "Test description",
                    "Test image name",
                    List.of(TagsEnum.MAIN_COURSE),
                    Arrays.asList((IngredientQuantityDto) null)
            );

            mockMvc.perform(post(url)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(new ObjectMapper().writeValueAsString(request))
                            .accept(MediaType.APPLICATION_JSON)
                    ).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.validationErrors").value(
                            containsInAnyOrder("Ingredient cannot be null")
                    ));

            verifyNoInteractions(recipeService);
        }

        @Test
        @WithMockUser
        void respondsWithBadRequestStatusWhenRequiredRequestFieldsContainOnlyWhitespace() throws Exception {
            CreateRecipeRequest request = TestDataUtil.createTestCreateRecipeRequest(
                    " ",
                    " ",
                    " ",
                    List.of(TagsEnum.MAIN_COURSE),
                    List.of(new IngredientQuantityDto(" ", " "))
            );

            mockMvc.perform(post(url)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(new ObjectMapper().writeValueAsString(request))
                            .accept(MediaType.APPLICATION_JSON)
                    ).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.validationErrors").value(
                            containsInAnyOrder(
                                    "Title cannot be empty",
                                    "Description cannot be empty",
                                    "Image name cannot be empty",
                                    "Ingredient name is required",
                                    "Ingredient quantity is required")
                    ));

            verifyNoInteractions(recipeService);
        }

        @Test
        @WithMockUser
        void respondsWithBadRequestStatusWhenRequiredRequestFieldsAreEmpty() throws Exception {
            CreateRecipeRequest request = TestDataUtil.createTestCreateRecipeRequest(
                    "Test title",
                    "",
                    "",
                    List.of(),
                    List.of(new IngredientQuantityDto("", ""))
            );

            mockMvc.perform(post(url)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(new ObjectMapper().writeValueAsString(request))
                            .accept(MediaType.APPLICATION_JSON)
                    ).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.validationErrors").value(
                            containsInAnyOrder(
                                    "Description cannot be empty",
                                    "Image name cannot be empty",
                                    "Tags list cannot be empty",
                                    "Ingredient name is required",
                                    "Ingredient quantity is required")
                    ));

            verifyNoInteractions(recipeService);
        }

        @Test
        @WithMockUser
        void respondsWithBadRequestStatusWhenRequestFieldsExceedMaximumLengths() throws Exception {
            CreateRecipeRequest request = TestDataUtil.createTestCreateRecipeRequest(
                    "T".repeat(RECIPE_TITLE_MAX_LENGTH + 1),
                    "D".repeat(RECIPE_DESCRIPTION_MAX_LENGTH + 1),
                    "I".repeat(RECIPE_IMAGE_NAME_MAX_LENGTH + 1),
                    List.of(TagsEnum.MAIN_COURSE),
                    List.of(new IngredientQuantityDto(
                            "I".repeat(INGREDIENT_NAME_MAX_LENGTH + 1),
                            "Q".repeat(INGREDIENT_QUANTITY_MAX_LENGTH + 1)
                    ))
            );

            mockMvc.perform(post(url)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(new ObjectMapper().writeValueAsString(request))
                            .accept(MediaType.APPLICATION_JSON)
                    ).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.validationErrors").value(
                            containsInAnyOrder(
                                    "Title is too long",
                                    "Recipe description is too long",
                                    "Image name is too long",
                                    "Ingredient name should be max 50 characters long",
                                    "Ingredient quantity should be max 30 characters long")
                    ));

            verifyNoInteractions(recipeService);
        }

        @Test
        @WithMockUser
        void respondsWithCreatedStatusWhenRequestFieldsAreAtMaximumLengths() throws Exception {
            String title = "T".repeat(RECIPE_TITLE_MAX_LENGTH);
            String description = "D".repeat(RECIPE_DESCRIPTION_MAX_LENGTH);
            String imageName = "I".repeat(RECIPE_IMAGE_NAME_MAX_LENGTH);
            String ingredientName = "N".repeat(INGREDIENT_NAME_MAX_LENGTH);
            String ingredientQuantity = "Q".repeat(INGREDIENT_QUANTITY_MAX_LENGTH);
            CreateRecipeRequest request = TestDataUtil.createTestCreateRecipeRequest(
                    title,
                    description,
                    imageName,
                    List.of(TagsEnum.MAIN_COURSE),
                    List.of(new IngredientQuantityDto(ingredientName, ingredientQuantity))
            );
            when(recipeService.create(any(CreateRecipeRequest.class), any(Authentication.class))).thenReturn(1L);

            mockMvc.perform(post(url)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(new ObjectMapper().writeValueAsString(request))
                            .accept(MediaType.APPLICATION_JSON))
                    .andExpect(status().isCreated())
                    .andExpect(content().string("1"));

            ArgumentCaptor<CreateRecipeRequest> requestCaptor = ArgumentCaptor.forClass(CreateRecipeRequest.class);
            verify(recipeService).create(requestCaptor.capture(), any(Authentication.class));
            assertEquals(title, requestCaptor.getValue().title());
            assertEquals(description, requestCaptor.getValue().description());
            assertEquals(imageName, requestCaptor.getValue().imageName());
            assertEquals(ingredientName, requestCaptor.getValue().ingredients().getFirst().getName());
            assertEquals(ingredientQuantity, requestCaptor.getValue().ingredients().getFirst().getQuantity());
        }

        @Test
        @WithMockUser
        void respondsWithBadRequestStatusAndMalformedJsonErrorWhenRequestBodyIsMalformed() throws Exception {
            mockMvc.perform(post(url)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{ malformed json")
                            .accept(MediaType.APPLICATION_JSON)
                    ).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.businessErrorCode").value(MALFORMED_REQUEST_BODY.getCode()))
                    .andExpect(jsonPath("$.error").value(MALFORMED_REQUEST_BODY.getClientMessage()));

            verifyNoInteractions(recipeService);
        }

        @Test
        @WithMockUser
        void respondsWithBadRequestStatusAndMalformedJsonErrorWhenRequestBodyIsMissing() throws Exception {
            mockMvc.perform(post(url)
                            .contentType(MediaType.APPLICATION_JSON)
                            .accept(MediaType.APPLICATION_JSON)
                    ).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.businessErrorCode").value(MALFORMED_REQUEST_BODY.getCode()))
                    .andExpect(jsonPath("$.error").value(MALFORMED_REQUEST_BODY.getClientMessage()));

            verifyNoInteractions(recipeService);
        }

        @Test
        @WithMockUser
        void respondsWithUnsupportedMediaTypeWhenRequestContentTypeIsNotJson() throws Exception {
            mockMvc.perform(post(url)
                            .contentType(MediaType.TEXT_PLAIN)
                            .content("request body")
                            .accept(MediaType.APPLICATION_JSON)
                    ).andExpect(status().isUnsupportedMediaType())
                    .andExpect(jsonPath("$.businessErrorCode").value(UNSUPPORTED_REQUEST_MEDIA_TYPE.getCode()));

            verifyNoInteractions(recipeService);
        }

        @Test
        void respondsWithForbiddenStatusWhenNotAuthenticated() throws Exception {
            mockMvc.perform(post(url)
                    .accept(MediaType.APPLICATION_JSON)
            ).andExpect(status().isForbidden());

            verifyNoInteractions(recipeService);
        }
    }

    @Nested
    class ThePartialUpdateMethod {

        @Test
        @WithMockUser
        void respondsWithBadRequestStatusWhenTagEntryIsNull() throws Exception {
            RecipeDto recipeDto = TestDataUtil.createTestRecipeDto(
                    null,
                    null,
                    null,
                    null,
                    Arrays.asList((TagsEnum) null),
                    null
            );

            mockMvc.perform(patch(url + "/1")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(new ObjectMapper().writeValueAsString(recipeDto))
                            .accept(MediaType.APPLICATION_JSON)
                    ).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.validationErrors").value(
                            containsInAnyOrder("Tag cannot be null")
                    ));

            verifyNoInteractions(recipeService);
        }

        @Test
        @WithMockUser
        void respondsWithOkStatusAndUpdatedRecipeIdWhenRecipeExists() throws Exception {
            String title = "Updated title";
            String description = "Updated description";
            String imageName = "updated-image.jpg";
            List<TagsEnum> tags = List.of(TagsEnum.DINNER, TagsEnum.VEGETARIAN);
            UserDto user = TestDataUtil.createTestUserDto(7L, "recipe-owner", "password123", "owner@example.com");

            RecipeDto recipeDto = TestDataUtil.createTestRecipeDto(
                    null,
                    title,
                    description,
                    imageName,
                    tags,
                    user
            );

            when(recipeService.partialUpdate(eq(1L), eq(recipeDto))).thenReturn(1L);

            mockMvc.perform(patch(url + "/1")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(new ObjectMapper().writeValueAsString(recipeDto))
                            .accept(MediaType.APPLICATION_JSON)
                    )
                    .andExpect(status().isOk())
                    .andExpect(content().string("1"));

            verify(recipeService).partialUpdate(1L, recipeDto);
        }

        @Test
        @WithMockUser
        void respondsWithNotFoundStatusAndRecipeNotFoundExceptionWhenRecipeWithGivenIdNotExists() throws Exception {
            String message = "Test exception thrown";

            when(recipeService.partialUpdate(eq(1L), any(RecipeDto.class)))
                    .thenThrow(new RecipeNotFoundException(message));

            mockMvc.perform(patch(url + "/1")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(new ObjectMapper().writeValueAsString(new RecipeDto()))
                            .accept(MediaType.APPLICATION_JSON)
                    )
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.businessErrorCode").value(RECIPE_NOT_FOUND.getCode()))
                    .andExpect(jsonPath("$.businessErrorDescription").value(RECIPE_NOT_FOUND.getDescription()))
                    .andExpect(jsonPath("$.error").value(RECIPE_NOT_FOUND.getDescription()));

            verify(recipeService).partialUpdate(eq(1L), any(RecipeDto.class));
        }

        @Test
        @WithMockUser
        void respondsWithBadRequestStatusWhenRecipeIdIsNotANumber() throws Exception {
            mockMvc.perform(patch(url + "/test")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{}")
                            .accept(MediaType.APPLICATION_JSON)
                    ).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.businessErrorCode").value(INVALID_PARAMETER_TYPE.getCode()));

            verifyNoInteractions(recipeService);
        }

        @Test
        @WithMockUser
        void respondsWithBadRequestStatusWhenRecipeIdIsNotPositive() throws Exception {
            for (String id : List.of("0", "-1")) {
                mockMvc.perform(patch(url + "/" + id)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content("{}")
                                .accept(MediaType.APPLICATION_JSON))
                        .andExpect(status().isBadRequest())
                        .andExpect(jsonPath("$.validationErrors", containsInAnyOrder("ID must be positive")));
            }

            verifyNoInteractions(recipeService);
        }

        @Test
        @WithMockUser
        void respondsWithBadRequestStatusAndMalformedJsonErrorWhenRequestBodyIsMalformed() throws Exception {
            mockMvc.perform(patch(url + "/1")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{ malformed json")
                            .accept(MediaType.APPLICATION_JSON)
                    ).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.businessErrorCode").value(MALFORMED_REQUEST_BODY.getCode()))
                    .andExpect(jsonPath("$.error").value(MALFORMED_REQUEST_BODY.getClientMessage()));

            verifyNoInteractions(recipeService);
        }

        @Test
        @WithMockUser
        void respondsWithBadRequestStatusAndMissingBodyErrorWhenRequestBodyIsMissing() throws Exception {
            mockMvc.perform(patch(url + "/1")
                            .contentType(MediaType.APPLICATION_JSON)
                            .accept(MediaType.APPLICATION_JSON))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.businessErrorCode").value(MALFORMED_REQUEST_BODY.getCode()))
                    .andExpect(jsonPath("$.error").value(MALFORMED_REQUEST_BODY.getClientMessage()));

            verifyNoInteractions(recipeService);
        }

        @Test
        @WithMockUser
        void respondsWithUnsupportedMediaTypeWhenRequestContentTypeIsNotJson() throws Exception {
            mockMvc.perform(patch(url + "/1")
                            .contentType(MediaType.TEXT_PLAIN)
                            .content("request body")
                            .accept(MediaType.APPLICATION_JSON))
                    .andExpect(status().isUnsupportedMediaType())
                    .andExpect(jsonPath("$.businessErrorCode").value(UNSUPPORTED_REQUEST_MEDIA_TYPE.getCode()));

            verifyNoInteractions(recipeService);
        }

        @Test
        @WithMockUser
        void respondsWithBadRequestStatusWhenRecipeFieldsExceedMaximumLengths() throws Exception {
            RecipeDto recipeDto = TestDataUtil.createTestRecipeDto(
                    null,
                    "T".repeat(RECIPE_TITLE_MAX_LENGTH + 1),
                    "D".repeat(RECIPE_DESCRIPTION_MAX_LENGTH + 1),
                    "I".repeat(RECIPE_IMAGE_NAME_MAX_LENGTH + 1),
                    null,
                    null
            );

            mockMvc.perform(patch(url + "/1")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(new ObjectMapper().writeValueAsString(recipeDto))
                            .accept(MediaType.APPLICATION_JSON)
                    ).andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.validationErrors").value(
                            containsInAnyOrder(
                                    "Title is too long",
                                    "Recipe description is too long",
                                    "Image name is too long")
                    ));

            verifyNoInteractions(recipeService);
        }

        @Test
        @WithMockUser
        void respondsWithOkStatusWhenRecipeFieldsAreAtMaximumLengths() throws Exception {
            String title = "T".repeat(RECIPE_TITLE_MAX_LENGTH);
            String description = "D".repeat(RECIPE_DESCRIPTION_MAX_LENGTH);
            String imageName = "I".repeat(RECIPE_IMAGE_NAME_MAX_LENGTH);
            RecipeDto recipeDto = TestDataUtil.createTestRecipeDto(
                    null,
                    title,
                    description,
                    imageName,
                    null,
                    null
            );
            when(recipeService.partialUpdate(eq(1L), any(RecipeDto.class))).thenReturn(1L);

            mockMvc.perform(patch(url + "/1")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(new ObjectMapper().writeValueAsString(recipeDto))
                            .accept(MediaType.APPLICATION_JSON))
                    .andExpect(status().isOk())
                    .andExpect(content().string("1"));

            ArgumentCaptor<RecipeDto> recipeCaptor = ArgumentCaptor.forClass(RecipeDto.class);
            verify(recipeService).partialUpdate(eq(1L), recipeCaptor.capture());
            assertEquals(title, recipeCaptor.getValue().getTitle());
            assertEquals(description, recipeCaptor.getValue().getDescription());
            assertEquals(imageName, recipeCaptor.getValue().getImageName());
        }

        @Test
        void respondsWithForbiddenStatusWhenNotAuthenticated() throws Exception {
            mockMvc.perform(patch(url + "/1")
                            .accept(MediaType.APPLICATION_JSON)
                    ).andExpect(status().isForbidden());

            verifyNoInteractions(recipeService);
        }
    }

    @Nested
    class TheDeleteRecipeMethod {

        @Test
        @WithMockUser
        void respondsWithNoContentStatusWhenRecipeExists() throws Exception {
            mockMvc.perform(delete(url + "/1")
                            .accept(MediaType.APPLICATION_JSON))
                    .andExpect(status().isNoContent());

            verify(recipeService).delete(1L);
        }

        @Test
        @WithMockUser
        void respondsWithNotFoundStatusAndRecipeNotFoundExceptionWhenRecipeWithGivenIdNotExists() throws Exception {
            String message = "Test exception thrown";

            doThrow(new RecipeNotFoundException(message)).when(recipeService).delete(1L);

            mockMvc.perform(delete(url + "/1")
                            .accept(MediaType.APPLICATION_JSON))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.businessErrorCode").value(RECIPE_NOT_FOUND.getCode()))
                    .andExpect(jsonPath("$.businessErrorDescription").value(RECIPE_NOT_FOUND.getDescription()))
                    .andExpect(jsonPath("$.error").value(RECIPE_NOT_FOUND.getDescription()));

            verify(recipeService).delete(1L);
        }

        @Test
        @WithMockUser
        void respondsWithBadRequestStatusWhenNotANumberPassed() throws Exception {
            mockMvc.perform(delete(url + "/test")
                            .accept(MediaType.APPLICATION_JSON))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.businessErrorCode").value(INVALID_PARAMETER_TYPE.getCode()));

            verifyNoInteractions(recipeService);
        }

        @Test
        @WithMockUser
        void respondsWithBadRequestStatusWhenRecipeIdIsNotPositive() throws Exception {
            for (String id : List.of("0", "-1")) {
                mockMvc.perform(delete(url + "/" + id)
                                .accept(MediaType.APPLICATION_JSON))
                        .andExpect(status().isBadRequest())
                        .andExpect(jsonPath("$.validationErrors", containsInAnyOrder("ID must be positive")));
            }

            verifyNoInteractions(recipeService);
        }

        @Test
        void respondsWithForbiddenStatusWhenNotAuthenticated() throws Exception {
            mockMvc.perform(delete(url + "/1")
                            .accept(MediaType.APPLICATION_JSON)
                    ).andExpect(status().isForbidden());

            verifyNoInteractions(recipeService);
        }
    }

    @Nested
    class TheGetAllTagsMethod {

        @Test
        @WithMockUser
        void respondsWithOkStatusAndAllTagsWhenAuthenticated() throws Exception {
            String[] tagsEnumList = Arrays.stream(TagsEnum.values()).map(Enum::toString).toArray(String[]::new);

            mockMvc.perform(get(url + "/tags")
                            .accept(MediaType.APPLICATION_JSON))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$").isArray())
                    .andExpect(jsonPath("$", containsInAnyOrder(tagsEnumList)));

            verifyNoInteractions(recipeService);
        }

        @Test
        void respondsWithForbiddenStatusWhenNotAuthenticated() throws Exception {
            mockMvc.perform(get(url + "/tags")
                            .accept(MediaType.APPLICATION_JSON)
                    ).andExpect(status().isForbidden());

            verifyNoInteractions(recipeService);
        }
    }
}