package com.cateringplatform.web

import com.cateringplatform.TestcontainersConfiguration
import com.cateringplatform.config.ClockConfig
import com.jayway.jsonpath.JsonPath
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.context.annotation.Import
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.ResultActionsDsl
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import org.springframework.test.web.servlet.put
import java.time.LocalDate
import java.util.UUID

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration::class, LoggedInPanelUserConfiguration::class)
class MenuShopApiTest(@Autowired private val mockMvc: MockMvc) {

    private val today = LocalDate.now(ClockConfig.BUSINESS_ZONE)

    @Test
    fun `should show a saved day scaled to each variant`() {
        // given
        val diet = createDiet(kcal = 1500)
        mockMvc.post("$ADMIN_URL/${diet.id}/variants") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"kcal": 2500, "price": 7990}"""
        }.andExpect { status { isCreated() } }
        mockMvc.put("$ADMIN_URL/${diet.id}/menu/${today.plusDays(1)}") {
            contentType = MediaType.APPLICATION_JSON
            content = """
                {"meals": [
                  {"type": "BREAKFAST", "name": "Oatmeal", "kcal": 400, "vegetarian": true},
                  {"type": "LUNCH", "name": "Chicken", "kcal": 700, "vegetarian": false},
                  {"type": "DINNER", "name": "Salad", "kcal": 300, "vegetarian": true}
                ]}
            """.trimIndent()
        }.andExpect { status { isOk() } }

        // when & then
        for (kcal in listOf(1500, 2500)) {
            val response = readMenu(diet.slug, kcal).andExpect {
                status { isOk() }
                jsonPath("$.kcal") { value(kcal) }
                jsonPath("$.days.length()") { value(1) }
                jsonPath("$.days[0].date") { value(today.plusDays(1).toString()) }
                jsonPath("$.days[0].meals[0].name") { value("Oatmeal") }
            }.andReturn().response.contentAsString
            val mealKcal: List<Int> = JsonPath.read(response, "$.days[0].meals[*].kcal")
            assertThat(mealKcal.sum()).isEqualTo(kcal)
        }
        readMenu(diet.slug, null).andExpect { jsonPath("$.kcal") { value(1500) } }
    }

    @Test
    fun `should reject kcal of no variant with field error on kcal`() {
        readMenu(createDiet(kcal = 1500).slug, 1800).andExpect {
            status { isBadRequest() }
            content { contentType(MediaType.APPLICATION_PROBLEM_JSON) }
            jsonPath("$.errors[0].field") { value("kcal") }
        }
    }

    @Test
    fun `should reject too long range with field error on to`() {
        mockMvc.get("$SHOP_URL/${createDiet().slug}/menu") {
            param("from", today.toString())
            param("to", today.plusDays(31).toString())
        }.andExpect {
            status { isBadRequest() }
            jsonPath("$.errors[0].field") { value("to") }
        }
    }

    @Test
    fun `should not show menu of an inactive diet`() {
        val diet = createDiet()
        mockMvc.post("$ADMIN_URL/${diet.id}/deactivate").andExpect { status { isOk() } }

        readMenu(diet.slug, null).andExpect { status { isNotFound() } }
    }

    private fun readMenu(slug: String, kcal: Int?): ResultActionsDsl = mockMvc.get("$SHOP_URL/$slug/menu") {
        param("from", today.toString())
        param("to", today.plusDays(6).toString())
        kcal?.let { param("kcal", it.toString()) }
    }

    private fun createDiet(kcal: Int = 1500): CreatedDiet {
        val response = mockMvc.post(ADMIN_URL) {
            contentType = MediaType.APPLICATION_JSON
            content = """
                {"name": "Shop menu ${UUID.randomUUID().toString().take(8)}", "description": "Test diet",
                 "variant": {"kcal": $kcal, "price": 5990}}
            """.trimIndent()
        }.andExpect { status { isCreated() } }.andReturn().response.contentAsString
        return CreatedDiet(JsonPath.read(response, "$.id"), JsonPath.read(response, "$.slug"))
    }

    private data class CreatedDiet(
        val id: String,
        val slug: String,
    )

    companion object {
        private const val ADMIN_URL = "/api/v1/admin/diets"
        private const val SHOP_URL = "/api/v1/shop/diets"
    }
}
