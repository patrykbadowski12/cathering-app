package com.cateringplatform.menu.application

import com.cateringplatform.diet.domain.Diet
import com.cateringplatform.menu.domain.Meal
import com.cateringplatform.menu.domain.MealType
import com.cateringplatform.menu.domain.MenuDay
import com.cateringplatform.menu.domain.MenuPeriod
import com.cateringplatform.shared.error.DomainValidationException
import com.cateringplatform.shared.money.Money
import com.cateringplatform.shared.tenant.TenantId
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import java.time.LocalDate
import java.util.UUID

class GetShopMenuUseCaseTest {

    private val tenantId = TenantId(UUID.randomUUID())
    private val today = LocalDate.of(2027, 1, 11)
    private val week = MenuPeriod(today, today.plusDays(6))
    private val menuDays = InMemoryMenuDayRepository()
    private val diets = InMemoryDietRepository()
    private val useCase = GetShopMenuUseCase(menuDays, diets)

    private val diet = diets.save(
        Diet.create(tenantId, "Keto", "Low carb", Money(5990), 2000).apply { addVariant(1500, Money(4990)) },
    )

    @Test
    fun `should scale meals of each day to the requested variant`() {
        // given
        saveDay(today.plusDays(1), meal(MealType.BREAKFAST, 400), meal(MealType.LUNCH, 800), meal(MealType.DINNER, 800))

        // when
        val menu = useCase.execute("keto", week, 1500, tenantId)

        // then
        assertThat(menu.kcal).isEqualTo(1500)
        assertThat(menu.period).isEqualTo(week)
        val day = menu.days.single()
        assertThat(day.date).isEqualTo(today.plusDays(1))
        assertThat(day.meals.map { it.kcal }).containsExactly(300, 600, 600)
        assertThat(day.meals.sumOf { it.kcal }).isEqualTo(1500)
    }

    @Test
    fun `should use the lowest active variant when kcal is not given`() {
        saveDay(today, meal(MealType.LUNCH, 700))

        val menu = useCase.execute("keto", week, null, tenantId)

        assertThat(menu.kcal).isEqualTo(1500)
        assertThat(menu.days.single().meals.single().kcal).isEqualTo(1500)
    }

    @Test
    fun `should skip inactive variants when choosing the default kcal`() {
        diet.deactivateVariant(diet.dietVariants.single { it.kcal == 1500 }.id)

        assertThat(useCase.execute("keto", week, null, tenantId).kcal).isEqualTo(2000)
    }

    @Test
    fun `should reject kcal of no variant`() {
        assertKcalViolation { useCase.execute("keto", week, 1800, tenantId) }
    }

    @Test
    fun `should reject kcal of an inactive variant`() {
        diet.deactivateVariant(diet.dietVariants.single { it.kcal == 1500 }.id)

        assertKcalViolation { useCase.execute("keto", week, 1500, tenantId) }
    }

    @Test
    fun `should return empty days when there is no menu in the period`() {
        saveDay(today.plusDays(7))

        assertThat(useCase.execute("keto", week, 2000, tenantId).days).isEmpty()
    }

    @Test
    fun `should not find an inactive diet`() {
        diet.deactivate()

        assertThatThrownBy { useCase.execute("keto", week, null, tenantId) }
            .isInstanceOf(ShopMenuDietNotFoundException::class.java)
    }

    @Test
    fun `should not find a diet of another tenant`() {
        assertThatThrownBy { useCase.execute("keto", week, null, TenantId(UUID.randomUUID())) }
            .isInstanceOf(ShopMenuDietNotFoundException::class.java)
    }

    private fun meal(type: MealType, kcal: Int = 400) = Meal(type, "Meal $type", kcal, false)

    private fun saveDay(date: LocalDate, vararg meals: Meal = arrayOf(meal(MealType.LUNCH))) =
        menuDays.save(MenuDay.create(tenantId, diet.id, date, meals.toList(), today))

    private fun assertKcalViolation(call: () -> Unit) {
        assertThatThrownBy(call)
            .isInstanceOf(UnavailableKcalException::class.java)
            .satisfies({
                assertThat((it as DomainValidationException).violations).extracting("field").containsExactly("kcal")
            })
    }
}
