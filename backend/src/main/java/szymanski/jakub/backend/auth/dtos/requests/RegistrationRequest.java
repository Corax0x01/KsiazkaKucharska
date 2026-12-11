package szymanski.jakub.backend.auth.dtos.requests;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.Size;

/**
 * Registration request template
 */
public record RegistrationRequest (

        @NotBlank(message = "Username is mandatory")
        @Size(min = 3, max = 40, message = "Username should be between 3 and 40 characters long")
        String username,

        @NotBlank(message = "Email is mandatory")
        @Email(message = "Email is not well-formed")
        @Size(max = 40, message = "Email should be max 40 characters long")
        String email,

        @NotBlank(message = "Password is mandatory")
        @Size(min = 6, max = 30, message = "Password should be between 6 and 30 characters long")
        String password
) {}