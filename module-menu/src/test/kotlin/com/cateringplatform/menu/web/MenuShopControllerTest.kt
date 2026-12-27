package com.cateringplatform.menu.web

import com.cateringplatform.diet.domain.Diet
import com.cateringplatform.menu.application.InMemoryDietRepository
import com.cateringplatform.menu.application.InMemoryMenuDayRepository
import com.cateringplatform.menu.domain.Meal
import com.cateringplatform.menu.domain.MealType
import com.cateringplatform.menu.domain.MenuDay
import com.cateringplatform.menu.web.MenuWebTestConfiguration.Companion.TODAY
import com.cateringplatform.shared.money.Money
import com.cateringplatform.shared.tenant.TenantContext
import com.cateringplatform.shared.tenant.TenantId
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.context.annotation.Import
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import java.util.UUID

@WebMvcTest
@Import(MenuShopController::class, MenuExceptionHandler::class, MenuWebTestConfiguration::class)
class MenuShopControllerTest @Autowired constructor(
    private val mockMvc: MockMvc,
    private val menuDays: InMemoryMenuDayRepository,
    private val diets: InMemoryDietRepository,
) {
    private val tenantId = TenantId(UUID.randomUUID())
    private lateinit var diet: Diet

    @BeforeEach
    fun setUp() {
        TenantContext.set(tenantId)
        menuDays.clear()
        diet = diets.save(
            Diet.create(tenantId, "Keto ${UUID.randomUUID()}", "Low carb", Money(5990), 2000)
                .apply { addVariant(1000, Money(3990)) },
        )
    }

    @AfterEach
    fun clearTenant() {
        TenantContext.clear()
    }

    @Test
    fun `should return menu scaled to the requested kcal`() {
        // given
        menuDays.save(
            MenuDay.create(
                tenantId,
                diet.id,
                TODAY.plusDays(1),
                listOf(Meal(MealType.DINNER, "Salmon", 1200, false), Meal(MealType.BREAKFAST, "Oatmeal", 800, true)),
                TODAY,
            ),
        )

        // when & then
        mockMvc.get(menuUrl()) {
            param("from", TODAY.toString())
            param("to", TODAY.plusDays(6).toString())
            param("kcal", "1000")
        }.andExpect {
            status { isOk() }
            jsonPath("$.from") { value(TODAY.toString()) }
            jsonPath("$.to") { value(TODAY.plusDays(6).toString()) }
            jsonPath("$.kcal") { value(1000) }
            jsonPath("$.days.length()") { value(1) }
            jsonPath("$.days[0].date") { value(TODAY.plusDays(1).toString()) }
            jsonPath("$.days[0].meals[0].type") { value("BREAKFAST") }
            jsonPath("$.days[0].meals[0].name") { value("Oatmeal") }
            jsonPath("$.days[0].meals[0].kcal") { value(400) }
            jsonPath("$.days[0].meals[0].vegetarian") { value(true) }
            jsonPath("$.days[0].meals[1].kcal") { value(600) }
            jsonPath("$.days[0].totalKcal") { doesNotExist() }
        }
    }

    @Test
    fun `should use the lowest variant when kcal is omitted`() {
        mockMvc.get(menuUrl()) {
            param("from", TODAY.toString())
            param("to", TODAY.toString())
        }.andExpect {
            status { isOk() }
            jsonPath("$.kcal") { value(1000) }
            jsonPath("$.days.length()") { value(0) }
        }
    }

    @Test
    fun `should return not found for unknown diet`() {
        mockMvc.get("/api/v1/shop/diets/unknown/menu") {
            param("from", TODAY.toString())
            param("to", TODAY.toString())
        }.andExpect {
            status { isNotFound() }
            content { contentType(MediaType.APPLICATION_PROBLEM_JSON) }
        }
    }

    @Test
    fun `should reject missing range and non numeric kcal`() {
        mockMvc.get(menuUrl()) { param("to", TODAY.toString()) }.andExpect { status { isBadRequest() } }
        mockMvc.get(menuUrl()) {
            param("from", TODAY.toString())
            param("to", TODAY.toString())
            param("kcal", "abc")
        }.andExpect { status { isBadRequest() } }
    }

    private fun menuUrl() = "/api/v1/shop/diets/${diet.slug}/menu"
}
