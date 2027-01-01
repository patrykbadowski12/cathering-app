package com.cateringplatform.web

import com.cateringplatform.TestcontainersConfiguration
import com.jayway.jsonpath.JsonPath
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
import java.util.UUID

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration::class, LoggedInPanelUserConfiguration::class)
class DietAdminApiTest(@Autowired private val mockMvc: MockMvc) {

    @Test
    fun `should create diet, deactivate one of its variants and read the result back`() {
        // given
        val name = uniqueName("Keto")
        val dietId = createDiet(name, kcal = 1500, price = 5990).andExpect { status { isCreated() } }.readId()
        mockMvc.post("$BASE_URL/$dietId/variants") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"kcal": 2000, "price": 6990}"""
        }.andExpect { status { isCreated() } }
        val variantId = mockMvc.get("$BASE_URL/$dietId").readString("$.variants[0].id")

        // when
        mockMvc.post("$BASE_URL/$dietId/variants/$variantId/deactivate").andExpect { status { isOk() } }

        // then
        mockMvc.get("$BASE_URL/$dietId").andExpect {
            status { isOk() }
            jsonPath("$.name") { value(name) }
            jsonPath("$.state") { value("ACTIVE") }
            jsonPath("$.variants.length()") { value(2) }
            jsonPath("$.variants[0].kcal") { value(1500) }
            jsonPath("$.variants[0].state") { value("INACTIVE") }
            jsonPath("$.variants[1].kcal") { value(2000) }
            jsonPath("$.variants[1].price") { value(6990) }
            jsonPath("$.variants[1].state") { value("ACTIVE") }
        }
    }

    @Test
    fun `should refuse to deactivate the last active variant of an active diet`() {
        // given
        val dietId = createDiet(uniqueName("Wege")).readId()
        val variantId = mockMvc.get("$BASE_URL/$dietId").readString("$.variants[0].id")

        // when & then
        mockMvc.post("$BASE_URL/$dietId/variants/$variantId/deactivate").andExpect {
            status { isBadRequest() }
            content { contentType(MediaType.APPLICATION_PROBLEM_JSON) }
            jsonPath("$.errors[0].field") { value("dietVariants") }
        }
    }

    @Test
    fun `should reject a variant with kcal that already exists in the diet`() {
        val dietId = createDiet(uniqueName("Sport"), kcal = 2500).readId()

        mockMvc.post("$BASE_URL/$dietId/variants") {
            contentType = MediaType.APPLICATION_JSON
            content = """{"kcal": 2500, "price": 9990}"""
        }.andExpect {
            status { isBadRequest() }
            jsonPath("$.errors[0].field") { value("kcal") }
        }
    }

    @Test
    fun `should return conflict with field error when slug is taken`() {
        val name = uniqueName("Low Carb")
        createDiet(name).andExpect { status { isCreated() } }

        createDiet(name.uppercase() + "!").andExpect {
            status { isConflict() }
            content { contentType(MediaType.APPLICATION_PROBLEM_JSON) }
            jsonPath("$.errors[0].field") { value("name") }
        }
    }

    @Test
    fun `should return field errors for missing nested variant fields`() {
        mockMvc.post(BASE_URL) {
            contentType = MediaType.APPLICATION_JSON
            content = """{"name": "${uniqueName("Paleo")}", "description": "Stone age", "variant": {}}"""
        }.andExpect {
            status { isBadRequest() }
            content { contentType(MediaType.APPLICATION_PROBLEM_JSON) }
            jsonPath("$.errors[?(@.field == 'variant.kcal')]") { exists() }
            jsonPath("$.errors[?(@.field == 'variant.price')]") { exists() }
        }
    }

    @Test
    fun `should return field errors for missing top level fields`() {
        mockMvc.post(BASE_URL) {
            contentType = MediaType.APPLICATION_JSON
            content = "{}"
        }.andExpect {
            status { isBadRequest() }
            content { contentType(MediaType.APPLICATION_PROBLEM_JSON) }
            jsonPath("$.errors[?(@.field == 'name')]") { exists() }
            jsonPath("$.errors[?(@.field == 'description')]") { exists() }
            jsonPath("$.errors[?(@.field == 'variant')]") { exists() }
        }
    }

    @Test
    fun `should return problem detail without field errors for malformed json`() {
        mockMvc.post(BASE_URL) {
            contentType = MediaType.APPLICATION_JSON
            content = """{"name":"""
        }.andExpect {
            status { isBadRequest() }
            content { contentType(MediaType.APPLICATION_PROBLEM_JSON) }
            jsonPath("$.errors") { doesNotExist() }
        }
    }

    private fun createDiet(name: String, kcal: Int = 1500, price: Long = 5990): ResultActionsDsl =
        mockMvc.post(BASE_URL) {
            contentType = MediaType.APPLICATION_JSON
            content = """
                {"name": "$name", "description": "Test diet", "variant": {"kcal": $kcal, "price": $price}}
            """.trimIndent()
        }

    private fun ResultActionsDsl.readId(): String = readString("$.id")

    private fun ResultActionsDsl.readString(path: String): String =
        JsonPath.read(andReturn().response.contentAsString, path)

    private fun uniqueName(prefix: String) = "$prefix ${UUID.randomUUID().toString().take(8)}"

    companion object {
        private const val BASE_URL = "/api/v1/admin/diets"
    }
}
