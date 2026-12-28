package com.cateringplatform.menu.infrastructure

import com.cateringplatform.menu.JpaAuditingTestConfiguration
import com.cateringplatform.menu.TestcontainersConfiguration
import com.cateringplatform.menu.application.MealSuggestion
import com.cateringplatform.menu.domain.Meal
import com.cateringplatform.menu.domain.MealType
import com.cateringplatform.menu.domain.MenuDay
import com.cateringplatform.shared.diet.DietId
import com.cateringplatform.shared.tenant.TenantId
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest
import org.springframework.context.annotation.Import
import org.springframework.jdbc.core.simple.JdbcClient
import java.time.LocalDate
import java.util.UUID
import javax.sql.DataSource

@DataJpaTest
@Import(MenuDayRepositoryImpl::class, TestcontainersConfiguration::class, JpaAuditingTestConfiguration::class)
class JdbcMealSuggestionsTest @Autowired constructor(
    private val repository: MenuDayRepositoryImpl,
    dataSource: DataSource,
) {
    private val suggestions = JdbcMealSuggestions(JdbcClient.create(dataSource))
    private val tenantId = TenantId(UUID.randomUUID())
    private val dietId = DietId(UUID.randomUUID())
    private val monday = LocalDate.of(2027, 1, 11)

    private fun saveDay(date: LocalDate, vararg meals: Meal, tenant: TenantId = tenantId, diet: DietId = dietId) =
        repository.save(MenuDay.create(tenant, diet, date, meals.toList(), today = monday))

    private fun find(phrase: String, type: MealType? = null) = suggestions.find(tenantId, phrase, type, 10)

    @Test
    fun `should find names containing the phrase regardless of case`() {
        saveDay(monday, Meal(MealType.LUNCH, "Gulasz wołowy", 700, false))
        saveDay(monday.plusDays(1), Meal(MealType.LUNCH, "Zupa gulaszowa", 400, false))
        saveDay(monday.plusDays(2), Meal(MealType.LUNCH, "Pierogi ruskie", 600, true))

        assertThat(find("GULASZ").map { it.name }).containsExactlyInAnyOrder("Gulasz wołowy", "Zupa gulaszowa")
    }

    @Test
    fun `should return a name once with kcal and vegetarian of its latest use`() {
        saveDay(monday, Meal(MealType.LUNCH, "Gulasz wołowy", 700, false))
        saveDay(monday.plusDays(3), Meal(MealType.DINNER, "gulasz wołowy", 650, true))
        saveDay(monday.plusDays(1), Meal(MealType.LUNCH, "Gulasz wołowy", 720, false), diet = DietId(UUID.randomUUID()))

        assertThat(find("gulasz")).containsExactly(MealSuggestion("gulasz wołowy", 650, true))
    }

    @Test
    fun `should put the preferred meal type first, then the most often and the most recently used names`() {
        saveDay(monday, Meal(MealType.LUNCH, "Gulasz wieprzowy", 700, false))
        saveDay(monday.plusDays(1), Meal(MealType.LUNCH, "Gulasz wieprzowy", 700, false))
        saveDay(monday.plusDays(2), Meal(MealType.DINNER, "Gulasz z soczewicy", 500, true))
        saveDay(monday.plusDays(3), Meal(MealType.LUNCH, "Gulasz wołowy", 700, false))

        assertThat(find("gulasz").map { it.name })
            .containsExactly("Gulasz wieprzowy", "Gulasz wołowy", "Gulasz z soczewicy")
        assertThat(find("gulasz", MealType.DINNER).map { it.name })
            .containsExactly("Gulasz z soczewicy", "Gulasz wieprzowy", "Gulasz wołowy")
    }

    @Test
    fun `should treat percent and underscore in the phrase literally`() {
        saveDay(monday, Meal(MealType.LUNCH, "Sok 100% pomarańcza", 120, true))
        saveDay(monday.plusDays(1), Meal(MealType.LUNCH, "Sok 1000 pomarańcza", 120, true))
        saveDay(monday.plusDays(2), Meal(MealType.DINNER, "Sałatka_dnia", 300, true))
        saveDay(monday.plusDays(3), Meal(MealType.DINNER, "Sałatka dnia", 300, true))

        assertThat(find("100%").map { it.name }).containsExactly("Sok 100% pomarańcza")
        assertThat(find("a_d").map { it.name }).containsExactly("Sałatka_dnia")
    }

    @Test
    fun `should not suggest meals of another tenant`() {
        saveDay(monday, Meal(MealType.LUNCH, "Gulasz wołowy", 700, false), tenant = TenantId(UUID.randomUUID()))

        assertThat(find("gulasz")).isEmpty()
    }

    @Test
    fun `should return at most the requested number of names`() {
        (0 until 4).forEach { offset ->
            saveDay(monday.plusDays(offset.toLong()), Meal(MealType.LUNCH, "Zupa nr $offset", 300, true))
        }

        assertThat(suggestions.find(tenantId, "zupa", null, 3)).hasSize(3)
    }
}
