package szymanski.jakub.backend.recipe.dtos;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import szymanski.jakub.backend.recipe.TagsEnum;
import szymanski.jakub.backend.user.dtos.UserDto;

import java.util.List;

/**
 * Data Transfer Object used to pass recipe data.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RecipeDto {

    private Long id;

    @Size(max = 100, message = "Title is too long")
    private String title;

    @Size(max = 32768, message = "Recipe description is too long")
    private String description;

    @Size(max = 30, message = "Image name is too long")
    private String imageName;

    private List<@NotNull(message = "Tag cannot be null") TagsEnum> tags;

    private UserDto user;
}
