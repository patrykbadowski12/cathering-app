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
import org.springframework.test.web.servlet.ResultActionsDsl
import org.springframework.test.web.servlet.delete
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import org.springframework.test.web.servlet.put
import java.time.LocalDate
import java.util.UUID

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration::class, LoggedInPanelUserConfiguration::class)
class MenuAdminApiTest(@Autowired private val mockMvc: MockMvc) {

    private val today = LocalDate.now(ClockConfig.BUSINESS_ZONE)

    @Test
    fun `should save a day, replace its meals, read the week and delete the day`() {
        // given
        val dietId = createDiet()
        val day = today.plusDays(2)
        putDay(dietId, day, meal("LUNCH", "Soup", 500), meal("BREAKFAST", "Oatmeal", 400))
            .andExpect { status { isOk() } }
        putDay(dietId, today.plusDays(4), meal("DINNER", "Salad", 300)).andExpect { status { isOk() } }

        // when
        putDay(dietId, day, meal("DINNER", "Salmon", 700), meal("BREAKFAST", "Eggs", 350))
            .andExpect { status { isOk() } }

        // then
        readWeek(dietId).andExpect {
            status { isOk() }
            jsonPath("$.length()") { value(2) }
            jsonPath("$[0].date") { value(day.toString()) }
            jsonPath("$[0].totalKcal") { value(1050) }
            jsonPath("$[0].meals.length()") { value(2) }
            jsonPath("$[0].meals[0].name") { value("Eggs") }
            jsonPath("$[0].meals[1].name") { value("Salmon") }
            jsonPath("$[1].date") { value(today.plusDays(4).toString()) }
        }

        // when
        mockMvc.delete(dayUrl(dietId, day)).andExpect { status { isNoContent() } }

        // then
        readWeek(dietId).andExpect {
            jsonPath("$.length()") { value(1) }
            jsonPath("$[0].date") { value(today.plusDays(4).toString()) }
        }
        mockMvc.delete(dayUrl(dietId, day)).andExpect { status { isNotFound() } }
    }

    @Test
    fun `should reject changing a past day with field error on date`() {
        val dietId = createDiet()
        val yesterday = today.minusDays(1)

        putDay(dietId, yesterday, meal("LUNCH", "Soup", 500)).andExpect {
            status { isBadRequest() }
            content { contentType(MediaType.APPLICATION_PROBLEM_JSON) }
            jsonPath("$.errors[0].field") { value("date") }
        }
        mockMvc.delete(dayUrl(dietId, yesterday)).andExpect {
            status { isBadRequest() }
            jsonPath("$.errors[0].field") { value("date") }
        }
    }

    @Test
    fun `should reject duplicated meal type with field error on meals`() {
        putDay(createDiet(), today, meal("LUNCH", "Soup", 500), meal("LUNCH", "Pasta", 600)).andExpect {
            status { isBadRequest() }
            jsonPath("$.errors[0].field") { value("meals") }
        }
    }

    @Test
    fun `should return field errors pointing to the invalid meal`() {
        mockMvc.put(dayUrl(createDiet(), today)) {
            contentType = MediaType.APPLICATION_JSON
            content =
                """{"meals": [${meal(
                    "LUNCH",
                    "Soup",
                    500,
                )}, {"type": "DINNER", "name": "", "kcal": 0, "vegetarian": false}]}"""
        }.andExpect {
            status { isBadRequest() }
            jsonPath("$.errors[?(@.field == 'meals[1].name')]") { exists() }
            jsonPath("$.errors[?(@.field == 'meals[1].kcal')]") { exists() }
        }
    }

    @Test
    fun `should reject invalid date range with field error on to`() {
        val dietId = createDiet()

        mockMvc.get(menuUrl(dietId)) {
            param("from", today.toString())
            param("to", today.minusDays(1).toString())
        }.andExpect {
            status { isBadRequest() }
            jsonPath("$.errors[0].field") { value("to") }
        }
        mockMvc.get(menuUrl(dietId)) {
            param("from", today.toString())
            param("to", today.plusDays(31).toString())
        }.andExpect {
            status { isBadRequest() }
            jsonPath("$.errors[0].field") { value("to") }
        }
    }

    @Test
    fun `should return not found for unknown diet`() {
        putDay(UUID.randomUUID().toString(), today, meal("LUNCH", "Soup", 500)).andExpect {
            status { isNotFound() }
            content { contentType(MediaType.APPLICATION_PROBLEM_JSON) }
        }
    }

    private fun createDiet(): String {
        val response = mockMvc.post("/api/v1/admin/diets") {
            contentType = MediaType.APPLICATION_JSON
            content = """
                {"name": "Menu ${UUID.randomUUID().toString().take(8)}", "description": "Test diet",
                 "variant": {"kcal": 1500, "price": 5990}}
            """.trimIndent()
        }.andExpect { status { isCreated() } }.andReturn().response.contentAsString
        return JsonPath.read(response, "$.id")
    }

    private fun readWeek(dietId: String): ResultActionsDsl = mockMvc.get(menuUrl(dietId)) {
        param("from", today.toString())
        param("to", today.plusDays(6).toString())
    }

    private fun putDay(dietId: String, date: LocalDate, vararg meals: String): ResultActionsDsl =
        mockMvc.put(dayUrl(dietId, date)) {
            contentType = MediaType.APPLICATION_JSON
            content = """{"meals": [${meals.joinToString(",")}]}"""
        }

    private fun meal(type: String, name: String, kcal: Int) =
        """{"type": "$type", "name": "$name", "kcal": $kcal, "vegetarian": false}"""

    private fun menuUrl(dietId: String) = "/api/v1/admin/diets/$dietId/menu"

    private fun dayUrl(dietId: String, date: LocalDate) = "${menuUrl(dietId)}/$date"
}
