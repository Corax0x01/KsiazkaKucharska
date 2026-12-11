package szymanski.jakub.backend.user.controllers;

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
import szymanski.jakub.backend.role.entities.RoleEntity;
import szymanski.jakub.backend.role.repositories.RoleRepository;
import szymanski.jakub.backend.user.dtos.UserDto;
import szymanski.jakub.backend.user.exceptions.UserNotFoundException;
import szymanski.jakub.backend.user.services.UserService;

import java.util.List;
import java.util.Optional;

import static org.hamcrest.Matchers.hasItem;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;
import static szymanski.jakub.backend.common.exceptionhandler.BusinessErrorCodesEnum.INVALID_PARAMETER_TYPE;
import static szymanski.jakub.backend.common.exceptionhandler.BusinessErrorCodesEnum.ROLE_NOT_FOUND;
import static szymanski.jakub.backend.common.exceptionhandler.BusinessErrorCodesEnum.USER_NOT_FOUND;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class UserControllerTest {

    private static final String URL = "/users";
    private static final String VALID_USER_JSON = """
            {
                "username": "chef",
                "password": "passw0rd",
                "email": "chef@example.com"
            }
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UserService userService;

    @MockitoBean
    private RoleRepository roleRepository;

    @Nested
    class TheGetUsersMethod {

        @Test
        @WithMockUser
        void respondsWithOkStatusAndUsersWhenUsersExist() throws Exception {
            List<UserDto> users = List.of(
                    UserDto.builder().id(1L).username("chef").email("chef@example.com").build(),
                    UserDto.builder().id(2L).username("baker").email("baker@example.com").build()
            );
            when(userService.findAll()).thenReturn(users);

            mockMvc.perform(get(URL).accept(MediaType.APPLICATION_JSON))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$").isArray())
                    .andExpect(jsonPath("$.length()").value(2))
                    .andExpect(jsonPath("$[0].id").value(1))
                    .andExpect(jsonPath("$[0].username").value("chef"))
                    .andExpect(jsonPath("$[1].id").value(2))
                    .andExpect(jsonPath("$[1].username").value("baker"));

            verify(userService).findAll();
        }

        @Test
        @WithMockUser
        void respondsWithOkStatusAndEmptyListWhenNoUsersExist() throws Exception {
            when(userService.findAll()).thenReturn(List.of());

            mockMvc.perform(get(URL).accept(MediaType.APPLICATION_JSON))
                    .andExpect(status().isOk())
                    .andExpect(content().json("[]"));

            verify(userService).findAll();
        }
    }

    @Nested
    class TheGetUserMethod {

        @Test
        @WithMockUser
        void respondsWithOkStatusAndUserWhenUserExists() throws Exception {
            UserDto user = UserDto.builder()
                    .id(1L)
                    .username("chef")
                    .email("chef@example.com")
                    .build();
            when(userService.find(1L)).thenReturn(user);

            mockMvc.perform(get(URL + "/1").accept(MediaType.APPLICATION_JSON))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.id").value(1))
                    .andExpect(jsonPath("$.username").value("chef"))
                    .andExpect(jsonPath("$.email").value("chef@example.com"));

            verify(userService).find(1L);
        }

        @Test
        @WithMockUser
        void respondsWithBadRequestWhenUserIdIsNotPositive() throws Exception {
            for (String id : List.of("0", "-1")) {
                mockMvc.perform(get(URL + "/" + id).accept(MediaType.APPLICATION_JSON))
                        .andExpect(status().isBadRequest())
                        .andExpect(jsonPath("$.validationErrors", hasItem("ID must be positive")));
            }

            verifyNoInteractions(userService, roleRepository);
        }

        @Test
        @WithMockUser
        void respondsWithBadRequestWhenUserIdIsNotNumeric() throws Exception {
            mockMvc.perform(get(URL + "/not-a-number").accept(MediaType.APPLICATION_JSON))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.businessErrorCode").value(INVALID_PARAMETER_TYPE.getCode()));

            verifyNoInteractions(userService, roleRepository);
        }

        @Test
        @WithMockUser
        void respondsWithNotFoundWhenUserDoesNotExist() throws Exception {
            String message = "User not found";
            when(userService.find(1L)).thenThrow(new UserNotFoundException(message));

            mockMvc.perform(get(URL + "/1").accept(MediaType.APPLICATION_JSON))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.businessErrorCode").value(USER_NOT_FOUND.getCode()))
                    .andExpect(jsonPath("$.businessErrorDescription").value(USER_NOT_FOUND.getDescription()))
                    .andExpect(jsonPath("$.error").value(message));

            verify(userService).find(1L);
        }
    }

    @Nested
    class TheCreateUserMethod {

        @Test
        @WithMockUser
        void respondsWithCreatedStatusAndUserIdWhenRequestIsValid() throws Exception {
            RoleEntity userRole = RoleEntity.builder().name("USER").build();
            UserDto user = UserDto.builder()
                    .username("chef")
                    .password("passw0rd")
                    .email("chef@example.com")
                    .build();
            when(roleRepository.findByName("USER")).thenReturn(Optional.of(userRole));
            when(userService.save(user, false, false, List.of(userRole))).thenReturn(17L);

            mockMvc.perform(post(URL)
                            .contentType(MediaType.APPLICATION_JSON)
                            .accept(MediaType.APPLICATION_JSON)
                            .content(VALID_USER_JSON))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$").value(17));

            verify(roleRepository).findByName("USER");
            verify(userService).save(user, false, false, List.of(userRole));
        }

        @Test
        @WithMockUser
        void respondsWithNotFoundWhenUserRoleDoesNotExist() throws Exception {
            when(roleRepository.findByName("USER")).thenReturn(Optional.empty());

            mockMvc.perform(post(URL)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(VALID_USER_JSON))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.businessErrorCode").value(ROLE_NOT_FOUND.getCode()))
                    .andExpect(jsonPath("$.businessErrorDescription").value(ROLE_NOT_FOUND.getDescription()))
                    .andExpect(jsonPath("$.error").value(ROLE_NOT_FOUND.getDescription()));

            verify(roleRepository).findByName("USER");
            verifyNoInteractions(userService);
        }
    }

    @Nested
    class ThePartialUpdateUserMethod {

        @Test
        @WithMockUser
        void respondsWithOkStatusAndUserIdWhenUpdateSucceeds() throws Exception {
            UserDto user = UserDto.builder()
                    .username("chef")
                    .password("passw0rd")
                    .email("chef@example.com")
                    .build();
            when(userService.partialUpdate(4L, user)).thenReturn(4L);

            mockMvc.perform(patch(URL + "/4")
                            .contentType(MediaType.APPLICATION_JSON)
                            .accept(MediaType.APPLICATION_JSON)
                            .content(VALID_USER_JSON))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$").value(4));

            verify(userService).partialUpdate(4L, user);
        }

        @Test
        @WithMockUser
        void respondsWithBadRequestWhenUserIdIsNotPositive() throws Exception {
            for (String id : List.of("0", "-1")) {
                mockMvc.perform(patch(URL + "/" + id)
                                .contentType(MediaType.APPLICATION_JSON)
                                .content(VALID_USER_JSON))
                        .andExpect(status().isBadRequest())
                        .andExpect(jsonPath("$.validationErrors", hasItem("ID must be positive")));
            }

            verifyNoInteractions(userService, roleRepository);
        }

        @Test
        @WithMockUser
        void respondsWithBadRequestWhenUserIdIsNotNumeric() throws Exception {
            mockMvc.perform(patch(URL + "/not-a-number")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(VALID_USER_JSON))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.businessErrorCode").value(INVALID_PARAMETER_TYPE.getCode()));

            verifyNoInteractions(userService, roleRepository);
        }

        @Test
        @WithMockUser
        void respondsWithNotFoundWhenUserToUpdateDoesNotExist() throws Exception {
            UserDto user = UserDto.builder()
                    .username("chef")
                    .password("passw0rd")
                    .email("chef@example.com")
                    .build();
            String message = "User not found";
            when(userService.partialUpdate(4L, user)).thenThrow(new UserNotFoundException(message));

            mockMvc.perform(patch(URL + "/4")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(VALID_USER_JSON))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.businessErrorCode").value(USER_NOT_FOUND.getCode()))
                    .andExpect(jsonPath("$.businessErrorDescription").value(USER_NOT_FOUND.getDescription()))
                    .andExpect(jsonPath("$.error").value(message));

            verify(userService).partialUpdate(4L, user);
        }
    }

    @Nested
    class TheDeleteUserMethod {

        @Test
        @WithMockUser
        void respondsWithNoContentWhenUserIsDeleted() throws Exception {
            mockMvc.perform(delete(URL + "/8"))
                    .andExpect(status().isNoContent())
                    .andExpect(content().string(""));

            verify(userService).delete(8L);
        }

        @Test
        @WithMockUser
        void respondsWithBadRequestWhenUserIdIsNotPositive() throws Exception {
            for (String id : List.of("0", "-1")) {
                mockMvc.perform(delete(URL + "/" + id))
                        .andExpect(status().isBadRequest())
                        .andExpect(jsonPath("$.validationErrors", hasItem("ID must be positive")));
            }

            verifyNoInteractions(userService, roleRepository);
        }

        @Test
        @WithMockUser
        void respondsWithBadRequestWhenUserIdIsNotNumeric() throws Exception {
            mockMvc.perform(delete(URL + "/not-a-number"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.businessErrorCode").value(INVALID_PARAMETER_TYPE.getCode()));

            verifyNoInteractions(userService, roleRepository);
        }

        @Test
        @WithMockUser
        void respondsWithNotFoundWhenUserToDeleteDoesNotExist() throws Exception {
            String message = "User not found";
            doThrow(new UserNotFoundException(message)).when(userService).delete(8L);

            mockMvc.perform(delete(URL + "/8"))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.businessErrorCode").value(USER_NOT_FOUND.getCode()))
                    .andExpect(jsonPath("$.businessErrorDescription").value(USER_NOT_FOUND.getDescription()))
                    .andExpect(jsonPath("$.error").value(message));

            verify(userService).delete(8L);
        }
    }

    @Test
    void rejectsUnauthenticatedRequestsForAllUserEndpoints() throws Exception {
        mockMvc.perform(get(URL)).andExpect(status().isForbidden());
        mockMvc.perform(get(URL + "/1")).andExpect(status().isForbidden());
        mockMvc.perform(post(URL)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_USER_JSON))
                .andExpect(status().isForbidden());
        mockMvc.perform(patch(URL + "/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(VALID_USER_JSON))
                .andExpect(status().isForbidden());
        mockMvc.perform(delete(URL + "/1")).andExpect(status().isForbidden());

        verifyNoInteractions(userService, roleRepository);
    }
}
