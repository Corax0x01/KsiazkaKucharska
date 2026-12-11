package szymanski.jakub.backend.ingredient.repositories;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.test.context.ActiveProfiles;
import szymanski.jakub.backend.support.utils.TestDataUtil;
import szymanski.jakub.backend.ingredient.entities.IngredientEntity;

import java.util.ArrayList;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@DataJpaTest
@ActiveProfiles("test")
class IngredientRepositoryTest {

    @Autowired
    private IngredientRepository ingredientRepository;

    @Autowired
    private TestEntityManager entityManager;

    @Nested
    class TheFindByNameMethod {

        @Test
        void returnsOptionalContainingIngredientEntityWhenIngredientWithGivenNameExists() {
            String name = "Sól";
            IngredientEntity ingredientEntity = TestDataUtil.createTestIngredientEntity(
                    null,
                    name,
                    new ArrayList<>()
            );

            entityManager.persistAndFlush(ingredientEntity);

            Optional<IngredientEntity> foundIngredientEntity = ingredientRepository.findByName(name);

            assertNotNull(foundIngredientEntity);
            assertTrue(foundIngredientEntity.isPresent());
            assertEquals(name, foundIngredientEntity.get().getName());
        }

        @Test
        void returnsEmptyOptionalWhenIngredientWithGivenNameNotExistsAndDbIsEmpty() {
            Optional<IngredientEntity> foundIngredientEntity = ingredientRepository.findByName("Sól");

            assertNotNull(foundIngredientEntity);
            assertTrue(foundIngredientEntity.isEmpty());
        }

        @Test
        void returnsEmptyOptionalWhenIngredientWithGivenNameNotExistsAndDbIsNotEmpty() {
            IngredientEntity ingredientEntity = TestDataUtil.createTestIngredientEntity(
                    null,
                    "Pieprz",
                    new ArrayList<>()
            );

            entityManager.persistAndFlush(ingredientEntity);

            Optional<IngredientEntity> foundIngredientEntity = ingredientRepository.findByName("Sól");

            assertNotNull(foundIngredientEntity);
            assertTrue(foundIngredientEntity.isEmpty());
        }

        @Test
        void returnsEmptyOptionalWhenNullPassedAsParameterAndDbIsEmpty() {
            Optional<IngredientEntity> foundIngredientEntity = ingredientRepository.findByName("Sól");

            assertNotNull(foundIngredientEntity);
            assertTrue(foundIngredientEntity.isEmpty());
        }

        @Test
        void returnsEmptyOptionalWhenNullPassedAsParameterAndDbIsNotEmpty() {
            IngredientEntity ingredientEntity = TestDataUtil.createTestIngredientEntity(
                    null,
                    "Pieprz",
                    new ArrayList<>()
            );

            entityManager.persistAndFlush(ingredientEntity);

            Optional<IngredientEntity> foundIngredientEntity = ingredientRepository.findByName("Sól");

            assertNotNull(foundIngredientEntity);
            assertTrue(foundIngredientEntity.isEmpty());
        }
    }

    @Nested
    class TheDeleteByNameMethod {

        @Test
        void deletesIngredientWhenIngredientWithGivenNameExists() {
            String name = "Sól";
            IngredientEntity ingredientEntity = TestDataUtil.createTestIngredientEntity(
                    null,
                    name,
                    new ArrayList<>()
            );

            entityManager.persistAndFlush(ingredientEntity);

            assertNotNull(entityManager.find(IngredientEntity.class, ingredientEntity.getId()));

            ingredientRepository.deleteByName(name);

            IngredientEntity foundIngredientEntity = entityManager.find(
                    IngredientEntity.class, ingredientEntity.getId());

            assertNull(foundIngredientEntity);
        }

        @Test
        void doesNothingWhenIngredientWithGivenNameNotExistsAndDbIsEmpty() {

            assertEquals(0, ingredientRepository.findAll().size());

            ingredientRepository.deleteByName("Sól");

            assertEquals(0, ingredientRepository.findAll().size());
        }

        @Test
        void doesNothingWhenIngredientWithGivenNameNotExistsAndDbIsNotEmpty() {
            IngredientEntity ingredientEntity = TestDataUtil.createTestIngredientEntity(
                    null,
                    "Pieprz",
                    new ArrayList<>()
            );

            entityManager.persistAndFlush(ingredientEntity);

            assertEquals(1, ingredientRepository.findAll().size());

            ingredientRepository.deleteByName("Sól");

            assertEquals(1, ingredientRepository.findAll().size());
        }

        @Test
        void doesNothingWhenNullIsPassedAsParameterAndDbIsEmpty() {

            assertTrue(ingredientRepository.findAll().isEmpty());

            ingredientRepository.deleteByName(null);

            assertTrue(ingredientRepository.findAll().isEmpty());
        }

        @Test
        void doesNothingWhenNullIsPassedAsParameterAndDbIsNotEmpty() {
            IngredientEntity ingredientEntity = TestDataUtil.createTestIngredientEntity(
                    null,
                    "Pieprz",
                    new ArrayList<>()
            );

            entityManager.persistAndFlush(ingredientEntity);

            assertEquals(1, ingredientRepository.findAll().size());

            ingredientRepository.deleteByName(null);

            assertEquals(1, ingredientRepository.findAll().size());
        }
    }

}