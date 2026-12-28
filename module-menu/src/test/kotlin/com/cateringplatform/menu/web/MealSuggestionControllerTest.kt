package com.cateringplatform.menu.web

import com.cateringplatform.shared.tenant.TenantContext
import com.cateringplatform.shared.tenant.TenantId
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.context.annotation.Import
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import java.util.UUID

@WebMvcTest
@Import(MealSuggestionController::class, MenuExceptionHandler::class, MenuWebTestConfiguration::class)
class MealSuggestionControllerTest @Autowired constructor(private val mockMvc: MockMvc) {

    @BeforeEach
    fun setTenant() {
        TenantContext.set(TenantId(UUID.randomUUID()))
    }

    @AfterEach
    fun clearTenant() {
        TenantContext.clear()
    }

    @Test
    fun `should return suggestions for the query and preferred type`() {
        mockMvc.get(URL) {
            param("q", "gul")
            param("type", "DINNER")
        }.andExpect {
            status { isOk() }
            jsonPath("$.length()") { value(1) }
            jsonPath("$[0].name") { value("Gulasz wołowy (gul, DINNER)") }
            jsonPath("$[0].kcal") { value(700) }
            jsonPath("$[0].vegetarian") { value(false) }
        }
    }

    @Test
    fun `should not require the meal type`() {
        mockMvc.get(URL) { param("q", "gul") }.andExpect {
            status { isOk() }
            jsonPath("$[0].name") { value("Gulasz wołowy (gul, any)") }
        }
    }

    @Test
    fun `should reject missing query and unknown meal type`() {
        mockMvc.get(URL).andExpect { status { isBadRequest() } }
        mockMvc.get(URL) {
            param("q", "gul")
            param("type", "SUPPER")
        }.andExpect { status { isBadRequest() } }
    }

    companion object {
        private const val URL = "/api/v1/admin/menu/meal-suggestions"
    }
}
