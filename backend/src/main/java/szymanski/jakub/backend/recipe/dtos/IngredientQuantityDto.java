package szymanski.jakub.backend.recipe.dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

/**
 * Data Transfer Object used to pass ingredient and its quantity.
 */
@Getter
@Setter
@Builder
@AllArgsConstructor
public class IngredientQuantityDto {

    @NotBlank(message = "Ingredient name is required")
    @Size(max = 50, message = "Ingredient name should be max 50 characters long")
    private String name;

    @NotBlank(message = "Ingredient quantity is required")
    @Size(max = 30, message = "Ingredient quantity should be max 30 characters long")
    private String quantity;
}
