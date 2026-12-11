package szymanski.jakub.backend.fileupload.controllers;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Nested;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import szymanski.jakub.backend.fileupload.exceptions.FileUploadException;
import szymanski.jakub.backend.fileupload.exceptions.UploadedFileNotFoundException;
import szymanski.jakub.backend.fileupload.services.FileUploadService;

import static org.hamcrest.Matchers.contains;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class FileUploadControllerTest {

    private final String url = "/files";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private FileUploadService fileUploadService;

    @Nested
    class TheGetFileMethod {

        @Test
        @WithMockUser
        void respondsWithOkStatusAndRequestedResourceWhenAuthenticated() throws Exception {
            Resource resource = new ByteArrayResource(new byte[]{1, 2, 3});
            when(fileUploadService.loadAsResource("photo.png")).thenReturn(resource);

            mockMvc.perform(get(url + "/photo.png").accept(MediaType.APPLICATION_OCTET_STREAM))
                    .andExpect(status().isOk())
                    .andExpect(content().contentType(MediaType.APPLICATION_OCTET_STREAM))
                    .andExpect(content().bytes(new byte[]{1, 2, 3}));

            verify(fileUploadService).loadAsResource("photo.png");
        }

        @Test
        void respondsWithForbiddenStatusWhenNotAuthenticated() throws Exception {
            mockMvc.perform(get(url + "/photo.png").accept(MediaType.APPLICATION_OCTET_STREAM))
                    .andExpect(status().isForbidden());

            verifyNoInteractions(fileUploadService);
        }

        @Test
        @WithMockUser
        void respondsWithBadRequestStatusAndFilenameValidationErrorWhenFilenameIsBlank() throws Exception {
            mockMvc.perform(get(url + "/{filename}", " ").accept(MediaType.APPLICATION_JSON))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.validationErrors")
                            .value(contains("Filename cannot be blank")));

            verifyNoInteractions(fileUploadService);
        }

        @Test
        @WithMockUser
        void respondsWithNotFoundStatusWhenFileDoesNotExist() throws Exception {
            when(fileUploadService.loadAsResource("missing.png"))
                    .thenThrow(new UploadedFileNotFoundException("Could not read file: missing.png"));

            mockMvc.perform(get(url + "/missing.png").accept(MediaType.APPLICATION_JSON))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.businessErrorCode").value(1204))
                    .andExpect(jsonPath("$.businessErrorDescription").value("File not found"))
                    .andExpect(jsonPath("$.error").value("Could not read file: missing.png"));

            verify(fileUploadService).loadAsResource("missing.png");
        }
    }

    @Nested
    class TheUploadFileMethod {

        @Test
        @WithMockUser
        void respondsWithOkStatusAndDelegatesUploadWhenRequestIsValid() throws Exception {
            MockMultipartFile file = new MockMultipartFile(
                    "file", "photo.png", "image/png", new byte[]{1}
            );

            mockMvc.perform(multipart(url)
                            .file(file)
                            .param("recipeId", "12"))
                    .andExpect(status().isOk());

            verify(fileUploadService).upload(file, 12L);
        }

        @Test
        void respondsWithForbiddenStatusWhenNotAuthenticated() throws Exception {
            MockMultipartFile file = new MockMultipartFile(
                    "file", "photo.png", "image/png", new byte[]{1}
            );

            mockMvc.perform(multipart(url)
                            .file(file)
                            .param("recipeId", "12"))
                    .andExpect(status().isForbidden());

            verifyNoInteractions(fileUploadService);
        }

        @Test
        @WithMockUser
        void respondsWithBadRequestStatusWhenRecipeIdIsMissing() throws Exception {
            MockMultipartFile file = new MockMultipartFile(
                    "file", "photo.png", "image/png", new byte[]{1}
            );

            mockMvc.perform(multipart(url).file(file))
                    .andExpect(status().isBadRequest());

            verifyNoInteractions(fileUploadService);
        }

        @Test
        @WithMockUser
        void respondsWithBadRequestStatusWhenRecipeIdIsNotANumber() throws Exception {
            MockMultipartFile file = new MockMultipartFile(
                    "file", "photo.png", "image/png", new byte[]{1}
            );

            mockMvc.perform(multipart(url)
                            .file(file)
                            .param("recipeId", "invalid"))
                    .andExpect(status().isBadRequest());

            verifyNoInteractions(fileUploadService);
        }

        @Test
        @WithMockUser
        void respondsWithBadRequestStatusWhenRecipeIdIsNotPositive() throws Exception {
            MockMultipartFile file = new MockMultipartFile(
                    "file", "photo.png", "image/png", new byte[]{1}
            );

            for (String recipeId : new String[]{"0", "-1"}) {
                mockMvc.perform(multipart(url)
                                .file(file)
                                .param("recipeId", recipeId))
                        .andExpect(status().isBadRequest());
            }

            verifyNoInteractions(fileUploadService);
        }

        @Test
        @WithMockUser
        void respondsWithBadRequestStatusWhenFileIsMissing() throws Exception {
            mockMvc.perform(multipart(url).param("recipeId", "12"))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.businessErrorDescription")
                            .value("Check if all request parts are provided"))
                    .andExpect(jsonPath("$.error").isNotEmpty());

            verifyNoInteractions(fileUploadService);
        }

        @Test
        @WithMockUser
        void respondsWithInternalServerErrorStatusWhenUploadFails() throws Exception {
            MockMultipartFile file = new MockMultipartFile(
                    "file", "photo.png", "image/png", new byte[]{1}
            );
            doThrow(new FileUploadException("Failed to upload file"))
                    .when(fileUploadService).upload(file, 12L);

            mockMvc.perform(multipart(url)
                            .file(file)
                            .param("recipeId", "12")
                            .accept(MediaType.APPLICATION_JSON))
                    .andExpect(status().isInternalServerError())
                    .andExpect(jsonPath("$.businessErrorCode").value(1200))
                    .andExpect(jsonPath("$.businessErrorDescription").value("Error when uploading file"))
                    .andExpect(jsonPath("$.error").value("Failed to upload file"));

            verify(fileUploadService).upload(file, 12L);
        }
    }

    @Nested
    class TheDeleteFileMethod {

        @Test
        @WithMockUser
        void respondsWithNoContentStatusAndDelegatesDeleteWhenAuthenticated() throws Exception {
            mockMvc.perform(delete(url + "/photo.png"))
                    .andExpect(status().isNoContent());

            verify(fileUploadService).delete("photo.png");
        }

        @Test
        void respondsWithForbiddenStatusWhenNotAuthenticated() throws Exception {
            mockMvc.perform(delete(url + "/photo.png"))
                    .andExpect(status().isForbidden());

            verifyNoInteractions(fileUploadService);
        }

        @Test
        @WithMockUser
        void respondsWithBadRequestStatusAndFilenameValidationErrorWhenFilenameIsBlank() throws Exception {
            mockMvc.perform(delete(url + "/{filename}", " ").accept(MediaType.APPLICATION_JSON))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.validationErrors")
                            .value(contains("Filename cannot be blank")));

            verifyNoInteractions(fileUploadService);
        }

        @Test
        @WithMockUser
        void respondsWithNotFoundStatusWhenFileDoesNotExist() throws Exception {
            doThrow(new UploadedFileNotFoundException("Could not delete file: missing.png"))
                    .when(fileUploadService).delete("missing.png");

            mockMvc.perform(delete(url + "/missing.png").accept(MediaType.APPLICATION_JSON))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.businessErrorCode").value(1204))
                    .andExpect(jsonPath("$.businessErrorDescription").value("File not found"))
                    .andExpect(jsonPath("$.error").value("Could not delete file: missing.png"));

            verify(fileUploadService).delete("missing.png");
        }
    }
}
