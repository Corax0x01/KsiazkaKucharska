package szymanski.jakub.backend.ingredient.dtos;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import szymanski.jakub.backend.support.utils.TestDataUtil;
import szymanski.jakub.backend.ingredient.entities.IngredientEntity;

import java.util.ArrayList;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
class IngredientMapperImplTest {

    @Autowired
    private IngredientMapperImpl ingredientMapper;

    @Nested
    class TheMapToMethod {

        @Test
        void returnsIngredientDtoWhenValidIngredientEntityPassed() {
            IngredientEntity ingredientEntity = TestDataUtil.createTestIngredientEntity(
                    1L,
                    "Sól",
                    new ArrayList<>()
            );

            IngredientDto ingredientDto = ingredientMapper.mapTo(ingredientEntity);

            assertNotNull(ingredientDto);
            assertEquals(ingredientEntity.getId(), ingredientDto.getId());
            assertEquals(ingredientEntity.getName(), ingredientDto.getName());

        }

        @Test
        void returnsIngredientDtoContainingNullFieldsWhenIngredientEntityWithNullFieldsPassed() {
            IngredientEntity ingredientEntity = TestDataUtil.createTestIngredientEntity(
                    null,
                    "Sól",
                    null
            );

            IngredientDto ingredientDto = ingredientMapper.mapTo(ingredientEntity);

            assertNotNull(ingredientDto);
            assertEquals(ingredientEntity.getId(), ingredientDto.getId());
            assertEquals(ingredientEntity.getName(), ingredientDto.getName());
        }

        @Test
        void throwsIllegalArgumentExceptionWhenNullPassed() {
            assertThrows(IllegalArgumentException.class, () -> ingredientMapper.mapTo(null));
        }
    }

    @Nested
    class TheMapFromMethod {

        @Test
        void returnsIngredientEntityWhenValidIngredientDtoPassed() {
            IngredientDto ingredientDto = TestDataUtil.createTestIngredientDto(
                    1L,
                    "Sól"
            );

            IngredientEntity ingredientEntity = ingredientMapper.mapFrom(ingredientDto);

            assertNotNull(ingredientEntity);
            assertEquals(ingredientDto.getId(), ingredientEntity.getId());
            assertEquals(ingredientDto.getName(), ingredientEntity.getName());
            assertNull(ingredientEntity.getRecipeIngredients());
        }

        @Test
        void returnsIngredientEntityWithNullFieldsWhenIngredientDtoWithNullFieldsPassed() {
            IngredientDto ingredientDto = TestDataUtil.createTestIngredientDto(
                    null,
                    "Sól"
            );

            IngredientEntity ingredientEntity = ingredientMapper.mapFrom(ingredientDto);

            assertNotNull(ingredientEntity);
            assertEquals(ingredientDto.getId(), ingredientEntity.getId());
            assertEquals(ingredientDto.getName(), ingredientEntity.getName());
            assertNull(ingredientEntity.getRecipeIngredients());
        }

        @Test
        void throwsIllegalArgumentExceptionWhenNullPassed() {
            assertThrows(IllegalArgumentException.class, () -> ingredientMapper.mapFrom(null));
        }
    }

}