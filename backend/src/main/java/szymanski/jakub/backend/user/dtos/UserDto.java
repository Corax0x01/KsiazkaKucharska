package szymanski.jakub.backend.user.dtos;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.*;

/**
 * Data Transfer Object used to pass user data.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserDto {

    private Long id;

    @NotBlank(message = "Username must not be empty")
    @Size(min = 3, max = 40, message = "Username should be between 3 and 40 characters long")
    private String username;

    @NotBlank(message = "Password should not be empty")
    @Size(min = 6, max = 30, message = "Password should be between 6 and 30 characters long")
    private String password;

    @NotBlank(message = "Email is mandatory")
    @Email(message = "Email is not formatted")
    private String email;
}
