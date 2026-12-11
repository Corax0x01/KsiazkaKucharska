package szymanski.jakub.backend.ingredient.dtos;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Data Transfer Object used to pass ingredient data.
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class IngredientDto {

    private Long id;

    @NotBlank(message = "Ingredient name is required")
    @Size(max = 50, message = "Ingredient name should be max 50 characters long")
    private String name;
}
