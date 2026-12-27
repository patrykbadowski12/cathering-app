package com.cateringplatform.menu.web

import com.cateringplatform.diet.domain.Diet
import com.cateringplatform.menu.application.InMemoryDietRepository
import com.cateringplatform.menu.application.InMemoryMenuDayRepository
import com.cateringplatform.menu.domain.Meal
import com.cateringplatform.menu.domain.MealType
import com.cateringplatform.menu.domain.MenuDay
import com.cateringplatform.menu.web.MenuWebTestConfiguration.Companion.TODAY
import com.cateringplatform.shared.diet.DietId
import com.cateringplatform.shared.money.Money
import com.cateringplatform.shared.tenant.TenantContext
import com.cateringplatform.shared.tenant.TenantId
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.context.annotation.Import
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.ResultActionsDsl
import org.springframework.test.web.servlet.delete
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.put
import org.springframework.web.bind.MethodArgumentNotValidException
import java.time.LocalDate
import java.util.UUID

@WebMvcTest
@Import(MenuAdminController::class, MenuExceptionHandler::class, MenuWebTestConfiguration::class)
class MenuAdminControllerTest @Autowired constructor(
    private val mockMvc: MockMvc,
    private val menuDays: InMemoryMenuDayRepository,
    private val diets: InMemoryDietRepository,
) {
    private val tenantId = TenantId(UUID.randomUUID())
    private val otherTenantId = TenantId(UUID.randomUUID())
    private lateinit var diet: Diet

    @BeforeEach
    fun setUp() {
        TenantContext.set(tenantId)
        menuDays.clear()
        diet = diets.save(Diet.create(tenantId, "Keto", "Low carb", Money(5990), 1500))
    }

    @AfterEach
    fun clearTenant() {
        TenantContext.clear()
    }

    @Nested
    inner class GetMenu {

        @Test
        fun `should return days of the diet in the range sorted by date`() {
            // given
            saveDay(TODAY.plusDays(2), meal(MealType.DINNER, 500), meal(MealType.BREAKFAST, 300))
            saveDay(TODAY)
            saveDay(TODAY.plusDays(7))
            saveDay(TODAY.plusDays(1), dietId = DietId(UUID.randomUUID()))

            // when & then
            mockMvc.get(menuUrl()) {
                param("from", TODAY.toString())
                param("to", TODAY.plusDays(6).toString())
            }.andExpect {
                status { isOk() }
                jsonPath("$.length()") { value(2) }
                jsonPath("$[0].date") { value(TODAY.toString()) }
                jsonPath("$[1].date") { value(TODAY.plusDays(2).toString()) }
                jsonPath("$[1].totalKcal") { value(800) }
                jsonPath("$[1].meals[0].type") { value("BREAKFAST") }
                jsonPath("$[1].meals[0].name") { value("Meal BREAKFAST") }
                jsonPath("$[1].meals[0].kcal") { value(300) }
                jsonPath("$[1].meals[0].vegetarian") { value(false) }
                jsonPath("$[1].meals[1].type") { value("DINNER") }
                jsonPath("$[0].id") { doesNotExist() }
            }
        }

        @Test
        fun `should return past days as well`() {
            saveDay(TODAY.minusDays(3), today = TODAY.minusDays(3))

            mockMvc.get(menuUrl()) {
                param("from", TODAY.minusDays(7).toString())
                param("to", TODAY.toString())
            }.andExpect {
                status { isOk() }
                jsonPath("$.length()") { value(1) }
            }
        }

        @Test
        fun `should return not found for diet of another tenant`() {
            val foreignDiet = diets.save(Diet.create(otherTenantId, "Sport", "High protein", Money(7990), 2500))

            mockMvc.get(menuUrl(foreignDiet.id)) {
                param("from", TODAY.toString())
                param("to", TODAY.toString())
            }.andExpect {
                status { isNotFound() }
                content { contentType(MediaType.APPLICATION_PROBLEM_JSON) }
            }
        }

        @Test
        fun `should reject missing range`() {
            mockMvc.get(menuUrl()) { param("from", TODAY.toString()) }.andExpect { status { isBadRequest() } }
        }

        @Test
        fun `should reject date in non ISO format`() {
            mockMvc.get(menuUrl()) {
                param("from", "11.01.2027")
                param("to", TODAY.toString())
            }.andExpect { status { isBadRequest() } }
        }
    }

    @Nested
    inner class SaveMenuDay {

        @Test
        fun `should create day and return it with meals ordered by type`() {
            // when & then
            putDay(
                TODAY.plusDays(1),
                """
                {
                  "meals": [
                    { "type": "DINNER", "name": "Salmon", "kcal": 600, "vegetarian": false },
                    { "type": "BREAKFAST", "name": "Oatmeal", "kcal": 400, "vegetarian": true }
                  ]
                }
                """.trimIndent(),
            ).andExpect {
                status { isOk() }
                jsonPath("$.date") { value(TODAY.plusDays(1).toString()) }
                jsonPath("$.totalKcal") { value(1000) }
                jsonPath("$.meals[0].type") { value("BREAKFAST") }
                jsonPath("$.meals[0].vegetarian") { value(true) }
                jsonPath("$.meals[1].name") { value("Salmon") }
            }
            assertThat(menuDays.findByDate(tenantId, diet.id, TODAY.plusDays(1))).isNotNull
        }

        @Test
        fun `should replace meals of an existing day`() {
            // given
            val existing = saveDay(TODAY, meal(MealType.LUNCH, 700), meal(MealType.DINNER, 500))

            // when
            putDay(
                TODAY,
                mealsBody("""{ "type": "SECOND_BREAKFAST", "name": "Yogurt", "kcal": 200, "vegetarian": true }"""),
            )
                .andExpect {
                    status { isOk() }
                    jsonPath("$.meals.length()") { value(1) }
                    jsonPath("$.totalKcal") { value(200) }
                }

            // then
            val saved = menuDays.findByDate(tenantId, diet.id, TODAY)!!
            assertThat(saved.id).isEqualTo(existing.id)
            assertThat(saved.meals.map { it.type }).containsExactly(MealType.SECOND_BREAKFAST)
        }

        @Test
        fun `should allow editing menu of an inactive diet`() {
            diet.deactivate()

            putDay(TODAY, mealsBody(validMeal())).andExpect { status { isOk() } }
        }

        @Test
        fun `should return not found for diet of another tenant`() {
            val foreignDiet = diets.save(Diet.create(otherTenantId, "Sport", "High protein", Money(7990), 2500))

            putDay(TODAY, mealsBody(validMeal()), foreignDiet.id).andExpect { status { isNotFound() } }
            assertThat(menuDays.findByDate(otherTenantId, foreignDiet.id, TODAY)).isNull()
        }

        @Test
        fun `should return not found for unknown diet`() {
            putDay(TODAY, mealsBody(validMeal()), DietId(UUID.randomUUID())).andExpect { status { isNotFound() } }
        }

        @Test
        fun `should reject missing and empty meals`() {
            putDay(TODAY, "{}").andExpectValidationErrorsOn("meals")
            putDay(TODAY, """{ "meals": [] }""").andExpectValidationErrorsOn("meals")
        }

        @Test
        fun `should point to invalid fields of the meal`() {
            putDay(
                TODAY,
                mealsBody(
                    validMeal(),
                    """{ "type": "DINNER", "name": " ", "kcal": 0 }""",
                ),
            ).andExpectValidationErrorsOn("meals[1].name", "meals[1].kcal", "meals[1].vegetarian")
        }

        @Test
        fun `should reject missing meal type and too many kcal`() {
            putDay(TODAY, mealsBody("""{ "name": "Soup", "kcal": 10000, "vegetarian": true }"""))
                .andExpectValidationErrorsOn("meals[0].type", "meals[0].kcal")
        }

        @Test
        fun `should reject unknown meal type`() {
            putDay(TODAY, mealsBody("""{ "type": "SUPPER", "name": "Soup", "kcal": 300, "vegetarian": true }"""))
                .andExpect { status { isBadRequest() } }
        }
    }

    @Nested
    inner class DeleteMenuDay {

        @Test
        fun `should delete day`() {
            saveDay(TODAY.plusDays(1))

            mockMvc.delete(dayUrl(TODAY.plusDays(1))).andExpect { status { isNoContent() } }

            assertThat(menuDays.findByDate(tenantId, diet.id, TODAY.plusDays(1))).isNull()
        }

        @Test
        fun `should return not found when the day has no menu`() {
            mockMvc.delete(dayUrl(TODAY.plusDays(1))).andExpect {
                status { isNotFound() }
                content { contentType(MediaType.APPLICATION_PROBLEM_JSON) }
            }
        }

        @Test
        fun `should not delete day of diet of another tenant`() {
            val foreignDiet = diets.save(Diet.create(otherTenantId, "Sport", "High protein", Money(7990), 2500))
            menuDays.save(MenuDay.create(otherTenantId, foreignDiet.id, TODAY, listOf(meal(MealType.LUNCH)), TODAY))

            mockMvc.delete(dayUrl(TODAY, foreignDiet.id)).andExpect { status { isNotFound() } }

            assertThat(menuDays.findByDate(otherTenantId, foreignDiet.id, TODAY)).isNotNull
        }
    }

    private fun menuUrl(dietId: DietId = diet.id) = "/api/v1/admin/diets/${dietId.value}/menu"

    private fun dayUrl(date: LocalDate, dietId: DietId = diet.id) = "${menuUrl(dietId)}/$date"

    private fun putDay(date: LocalDate, body: String, dietId: DietId = diet.id): ResultActionsDsl =
        mockMvc.put(dayUrl(date, dietId)) {
            contentType = MediaType.APPLICATION_JSON
            content = body
        }

    private fun meal(type: MealType, kcal: Int = 400) = Meal(type, "Meal $type", kcal, false)

    private fun saveDay(
        date: LocalDate,
        vararg meals: Meal = arrayOf(meal(MealType.LUNCH)),
        dietId: DietId = diet.id,
        today: LocalDate = TODAY,
    ): MenuDay = menuDays.save(MenuDay.create(tenantId, dietId, date, meals.toList(), today))

    private fun validMeal() = """{ "type": "LUNCH", "name": "Soup", "kcal": 500, "vegetarian": true }"""

    private fun mealsBody(vararg meals: String) = """{ "meals": [${meals.joinToString(",")}] }"""

    private fun ResultActionsDsl.andExpectValidationErrorsOn(vararg fields: String) {
        andExpect { status { isBadRequest() } }
        val exception = andReturn().resolvedException
        assertThat(exception)
            .describedAs("request should reach Bean Validation, not fail earlier in JSON deserialization")
            .isInstanceOf(MethodArgumentNotValidException::class.java)
        val rejectedFields = (exception as MethodArgumentNotValidException).bindingResult.fieldErrors.map { it.field }
        assertThat(rejectedFields).containsExactlyInAnyOrder(*fields)
    }
}
