package com.cateringplatform.web

import com.cateringplatform.TestcontainersConfiguration
import com.cateringplatform.config.ClockConfig
import com.jayway.jsonpath.JsonPath
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.context.annotation.Import
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import org.springframework.test.web.servlet.put
import java.time.LocalDate
import java.util.UUID

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration::class, LoggedInPanelUserConfiguration::class)
class MealSuggestionApiTest(@Autowired private val mockMvc: MockMvc) {

    private val today = LocalDate.now(ClockConfig.BUSINESS_ZONE)

    @Test
    fun `should suggest a meal saved in a menu day`() {
        val uniqueDish = "Gulasz ${UUID.randomUUID().toString().take(8)}"
        val dietId = createDiet()
        mockMvc.put("/api/v1/admin/diets/$dietId/menu/${today.plusDays(1)}") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"meals": [{"type": "LUNCH", "name": "$uniqueDish", "kcal": 650, "vegetarian": false}]}"""
        }.andExpect { status { isOk() } }

        mockMvc.get(URL) {
            param("q", uniqueDish.lowercase())
            param("type", "DINNER")
        }.andExpect {
            status { isOk() }
            jsonPath("$.length()") { value(1) }
            jsonPath("$[0].name") { value(uniqueDish) }
            jsonPath("$[0].kcal") { value(650) }
            jsonPath("$[0].vegetarian") { value(false) }
        }
    }

    @Test
    fun `should reject too short query with field error on q`() {
        mockMvc.get(URL) { param("q", " g ") }.andExpect {
            status { isBadRequest() }
            content { contentType(MediaType.APPLICATION_PROBLEM_JSON) }
            jsonPath("$.errors[0].field") { value("q") }
        }
    }

    private fun createDiet(): String {
        val response = mockMvc.post("/api/v1/admin/diets") {
            contentType = MediaType.APPLICATION_JSON
            content = """
                {"name": "Suggestions ${UUID.randomUUID().toString().take(8)}", "description": "Test diet",
                 "variant": {"kcal": 1500, "price": 5990}}
            """.trimIndent()
        }.andExpect { status { isCreated() } }.andReturn().response.contentAsString
        return JsonPath.read(response, "$.id")
    }

    companion object {
        private const val URL = "/api/v1/admin/menu/meal-suggestions"
    }
}
