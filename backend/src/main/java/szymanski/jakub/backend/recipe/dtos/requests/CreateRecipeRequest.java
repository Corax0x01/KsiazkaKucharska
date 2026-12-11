package szymanski.jakub.backend.recipe.dtos.requests;

import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import szymanski.jakub.backend.recipe.TagsEnum;
import szymanski.jakub.backend.recipe.dtos.IngredientQuantityDto;

import java.util.List;

/**
 * Request template used for creating recipe
 */
public record CreateRecipeRequest(

        @NotBlank(message = "Title cannot be empty")
        @Size(max = 100, message = "Title is too long")
        String title,

        @NotBlank(message = "Description cannot be empty")
        @Size(max = 32768, message = "Recipe description is too long")
        String description,

        @NotBlank(message = "Image name cannot be empty")
        @Size(max = 30, message = "Image name is too long")
        String imageName,

        @NotNull(message = "Tags list cannot be null")
        @NotEmpty(message = "Tags list cannot be empty")
        List<@NotNull(message = "Tag cannot be null") TagsEnum> tags,

        @NotNull(message = "Ingredients list cannot be null")
        @NotEmpty(message = "Ingredients list cannot be empty")
        List<@NotNull(message = "Ingredient cannot be null") @Valid IngredientQuantityDto> ingredients
        ) {
}
