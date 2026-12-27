package com.cateringplatform.menu.domain

import com.cateringplatform.shared.error.DomainValidationException
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource

class MealTest {

    private fun assertViolation(field: String, create: () -> Meal) {
        assertThatThrownBy { create() }
            .isInstanceOf(InvalidMenuDayException::class.java)
            .satisfies({
                assertThat((it as DomainValidationException).violations)
                    .extracting("field")
                    .containsExactly(field)
            })
    }

    @Test
    fun `should create meal`() {
        val meal = Meal(MealType.LUNCH, "Chicken with rice", 650, vegetarian = false)

        assertThat(meal.type).isEqualTo(MealType.LUNCH)
        assertThat(meal.name).isEqualTo("Chicken with rice")
        assertThat(meal.kcal).isEqualTo(650)
    }

    @ParameterizedTest
    @ValueSource(strings = ["", "   "])
    fun `should reject blank name`(name: String) {
        assertViolation("name") { Meal(MealType.LUNCH, name, 650, vegetarian = false) }
    }

    @Test
    fun `should reject too long name`() {
        assertViolation("name") { Meal(MealType.LUNCH, "a".repeat(Meal.MAX_NAME_LENGTH + 1), 650, vegetarian = false) }
    }

    @ParameterizedTest
    @ValueSource(ints = [0, -1, Meal.MAX_KCAL + 1])
    fun `should reject kcal out of range`(kcal: Int) {
        assertViolation("kcal") { Meal(MealType.LUNCH, "Soup", kcal, vegetarian = true) }
    }

    @Test
    fun `should list meal types in order of the day`() {
        assertThat(MealType.entries).containsExactly(
            MealType.BREAKFAST,
            MealType.SECOND_BREAKFAST,
            MealType.LUNCH,
            MealType.AFTERNOON_SNACK,
            MealType.DINNER,
        )
    }
}
