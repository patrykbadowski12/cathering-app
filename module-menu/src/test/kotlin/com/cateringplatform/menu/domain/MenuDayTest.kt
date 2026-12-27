package com.cateringplatform.menu.domain

import com.cateringplatform.shared.diet.DietId
import com.cateringplatform.shared.error.DomainValidationException
import com.cateringplatform.shared.tenant.TenantId
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.assertj.core.api.ThrowableAssert.ThrowingCallable
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import java.time.LocalDate
import java.util.UUID

class MenuDayTest {

    private val tenantId = TenantId(UUID.randomUUID())
    private val dietId = DietId(UUID.randomUUID())
    private val today = LocalDate.of(2027, 1, 11)

    private fun meal(type: MealType, kcal: Int = 400, name: String = "Meal $type", vegetarian: Boolean = false) =
        Meal(type, name, kcal, vegetarian)

    private fun createDay(date: LocalDate = today, meals: List<Meal> = listOf(meal(MealType.LUNCH))) =
        MenuDay.create(tenantId, dietId, date, meals, today)

    private fun assertViolation(field: String, call: ThrowingCallable) {
        assertThatThrownBy(call)
            .isInstanceOf(InvalidMenuDayException::class.java)
            .satisfies({
                assertThat((it as DomainValidationException).violations)
                    .extracting("field")
                    .containsExactly(field)
            })
    }

    @Nested
    inner class Create {

        @Test
        fun `should create day with meals ordered by type`() {
            val day = createDay(
                date = today.plusDays(3),
                meals = listOf(meal(MealType.DINNER), meal(MealType.BREAKFAST), meal(MealType.LUNCH)),
            )

            assertThat(day.tenantId).isEqualTo(tenantId)
            assertThat(day.dietId).isEqualTo(dietId)
            assertThat(day.date).isEqualTo(today.plusDays(3))
            assertThat(day.meals.map { it.type })
                .containsExactly(MealType.BREAKFAST, MealType.LUNCH, MealType.DINNER)
        }

        @Test
        fun `should allow today`() {
            assertThat(createDay(date = today).date).isEqualTo(today)
        }

        @Test
        fun `should reject past day`() {
            assertViolation("date") { createDay(date = today.minusDays(1)) }
        }

        @Test
        fun `should reject day without meals`() {
            assertViolation("meals") { createDay(meals = emptyList()) }
        }

        @Test
        fun `should reject duplicated meal type`() {
            assertViolation("meals") { createDay(meals = listOf(meal(MealType.LUNCH), meal(MealType.LUNCH))) }
        }
    }

    @Nested
    inner class ReplaceMeals {

        @Test
        fun `should replace all meals`() {
            val day = createDay()

            day.replaceMeals(listOf(meal(MealType.DINNER), meal(MealType.BREAKFAST, vegetarian = true)), today)

            assertThat(day.meals.map { it.type }).containsExactly(MealType.BREAKFAST, MealType.DINNER)
            assertThat(day.meals.first().vegetarian).isTrue()
        }

        @Test
        fun `should reject changes once the day is in the past`() {
            val day = createDay()

            assertViolation("date") { day.replaceMeals(listOf(meal(MealType.DINNER)), today.plusDays(1)) }
            assertThat(day.meals.map { it.type }).containsExactly(MealType.LUNCH)
        }

        @Test
        fun `should keep meals when new ones are invalid`() {
            val day = createDay()

            assertViolation("meals") { day.replaceMeals(emptyList(), today) }
            assertThat(day.meals).hasSize(1)
        }
    }

    @Nested
    inner class EnsureEditable {

        @Test
        fun `should allow editing today and future days`() {
            createDay(date = today).ensureEditable(today)
            createDay(date = today.plusDays(1)).ensureEditable(today)
        }

        @Test
        fun `should reject editing past day`() {
            val day = createDay(date = today)

            assertViolation("date") { day.ensureEditable(today.plusDays(1)) }
        }
    }

    @Nested
    inner class ScaledTo {

        private val fiveMeals = listOf(
            meal(MealType.BREAKFAST, 400),
            meal(MealType.SECOND_BREAKFAST, 200),
            meal(MealType.LUNCH, 700),
            meal(MealType.AFTERNOON_SNACK, 200),
            meal(MealType.DINNER, 500),
        )

        @Test
        fun `should keep kcal when scaling to the entered total`() {
            val day = createDay(meals = fiveMeals)

            assertThat(day.scaledTo(2000)).isEqualTo(day.meals)
        }

        @Test
        fun `should scale proportionally`() {
            val day = createDay(meals = fiveMeals)

            assertThat(day.scaledTo(1500).map { it.kcal }).containsExactly(300, 150, 525, 150, 375)
        }

        @ParameterizedTest
        @ValueSource(ints = [1000, 1234, 1499, 1501, 1777, 2999, 3333])
        fun `should make day total equal to variant kcal`(kcal: Int) {
            val day =
                createDay(
                    meals = listOf(
                        meal(MealType.BREAKFAST, 333),
                        meal(MealType.LUNCH, 333),
                        meal(MealType.DINNER, 334),
                    ),
                )

            assertThat(day.scaledTo(kcal).sumOf { it.kcal }).isEqualTo(kcal)
        }

        @Test
        fun `should give rounding remainder to meals with largest fractions`() {
            val day =
                createDay(
                    meals = listOf(meal(MealType.BREAKFAST, 1), meal(MealType.LUNCH, 1), meal(MealType.DINNER, 1)),
                )

            assertThat(day.scaledTo(1000).map { it.kcal }).containsExactly(334, 333, 333)
        }

        @Test
        fun `should keep names, types and vegetarian flag`() {
            val day = createDay(meals = listOf(meal(MealType.LUNCH, 600, name = "Curry", vegetarian = true)))

            assertThat(day.scaledTo(450).single()).isEqualTo(Meal(MealType.LUNCH, "Curry", 450, vegetarian = true))
        }

        @Test
        fun `should never scale meal down to zero`() {
            val day = createDay(meals = listOf(meal(MealType.LUNCH, 5000), meal(MealType.AFTERNOON_SNACK, 1)))

            val scaled = day.scaledTo(1000).map { it.kcal }

            assertThat(scaled).containsExactly(999, 1)
            assertThat(scaled.sum()).isEqualTo(1000)
        }

        @Test
        fun `should reject kcal lower than number of meals`() {
            val day = createDay(meals = fiveMeals)

            assertViolation("kcal") { day.scaledTo(4) }
        }

        @Test
        fun `should not change the day`() {
            val day = createDay(meals = fiveMeals)

            day.scaledTo(1000)

            assertThat(day.totalKcal).isEqualTo(2000)
        }
    }
}
