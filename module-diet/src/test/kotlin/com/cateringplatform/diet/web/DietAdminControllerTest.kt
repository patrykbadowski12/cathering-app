package com.cateringplatform.diet.web

import com.cateringplatform.diet.application.InMemoryDietRepository
import com.cateringplatform.diet.domain.Diet
import com.cateringplatform.shared.money.Money
import com.cateringplatform.shared.tenant.TenantContext
import com.cateringplatform.shared.tenant.TenantId
import com.jayway.jsonpath.JsonPath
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
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.patch
import org.springframework.test.web.servlet.post
import org.springframework.test.web.servlet.put
import org.springframework.web.bind.MethodArgumentNotValidException
import java.util.UUID

@WebMvcTest
@Import(DietAdminController::class, DietExceptionHandler::class, DietWebTestConfiguration::class)
class DietAdminControllerTest @Autowired constructor(
    private val mockMvc: MockMvc,
    private val repository: InMemoryDietRepository,
) {
    private val tenantId = TenantId(UUID.randomUUID())
    private val otherTenantId = TenantId(UUID.randomUUID())

    @BeforeEach
    fun setTenant() {
        TenantContext.set(tenantId)
    }

    @AfterEach
    fun clearTenant() {
        TenantContext.clear()
    }

    @Nested
    inner class ListDiets {

        @Test
        fun `should return only own diets with variants sorted by kcal`() {
            // given
            val keto = Diet.create(tenantId, "Keto", "Low carb", Money(6990), 2000)
                .apply { addVariant(1500, Money(5990)) }
            repository.save(keto)
            repository.save(Diet.create(tenantId, "Wege", "Plant based", Money(4990), 1800))
            repository.save(Diet.create(otherTenantId, "Sport", "High protein", Money(7990), 2500))

            // when & then
            mockMvc.get(BASE_URL).andExpect {
                status { isOk() }
                jsonPath("$.length()") { value(2) }
                jsonPath("$[0].name") { value("Keto") }
                jsonPath("$[1].name") { value("Wege") }
                jsonPath("$[0].variants[0].kcal") { value(1500) }
                jsonPath("$[0].variants[0].price") { value(5990) }
                jsonPath("$[0].variants[1].kcal") { value(2000) }
                jsonPath("$[0].variants[1].price") { value(6990) }
                jsonPath("$[0].tenantId") { doesNotExist() }
            }
        }

        @Test
        fun `should return empty list when tenant has no diets`() {
            mockMvc.get(BASE_URL).andExpect {
                status { isOk() }
                jsonPath("$.length()") { value(0) }
            }
        }
    }

    @Nested
    inner class GetDiet {

        @Test
        fun `should return own diet`() {
            // given
            val diet = repository.save(Diet.create(tenantId, "Keto", "Low carb", Money(5990), 1500))
            val variant = diet.dietVariants.single()

            // when & then
            mockMvc.get("$BASE_URL/${diet.id.value}").andExpect {
                status { isOk() }
                jsonPath("$.id") { value(diet.id.value.toString()) }
                jsonPath("$.name") { value("Keto") }
                jsonPath("$.slug") { value("keto") }
                jsonPath("$.description") { value("Low carb") }
                jsonPath("$.state") { value("ACTIVE") }
                jsonPath("$.variants[0].id") { value(variant.id.value.toString()) }
                jsonPath("$.variants[0].kcal") { value(1500) }
                jsonPath("$.variants[0].price") { value(5990) }
                jsonPath("$.variants[0].state") { value("ACTIVE") }
            }
        }

        @Test
        fun `should not return diet of another tenant`() {
            // given
            val foreignDiet = repository.save(Diet.create(otherTenantId, "Sport", "High protein", Money(7990), 2500))

            // when & then
            mockMvc.get("$BASE_URL/${foreignDiet.id.value}").andExpect {
                status { isNotFound() }
                content { contentType(MediaType.APPLICATION_PROBLEM_JSON) }
            }
        }

        @Test
        fun `should return not found for unknown diet`() {
            mockMvc.get("$BASE_URL/${UUID.randomUUID()}").andExpect {
                status { isNotFound() }
                content { contentType(MediaType.APPLICATION_PROBLEM_JSON) }
            }
        }

        @Test
        fun `should reject malformed id`() {
            mockMvc.get("$BASE_URL/abc").andExpect { status { isBadRequest() } }
        }
    }

    @Nested
    inner class CreateDiet {

        @Test
        fun `should create diet with first variant and return its location`() {
            // when
            val result = createDiet(validBody(name = "Keto Plus")).andExpect {
                status { isCreated() }
                jsonPath("$.name") { value("Keto Plus") }
                jsonPath("$.slug") { value("keto-plus") }
                jsonPath("$.description") { value("Low carb") }
                jsonPath("$.state") { value("ACTIVE") }
                jsonPath("$.variants.length()") { value(1) }
                jsonPath("$.variants[0].kcal") { value(1500) }
                jsonPath("$.variants[0].price") { value(5990) }
                jsonPath("$.variants[0].state") { value("ACTIVE") }
            }.andReturn()

            // then
            val id = JsonPath.read<String>(result.response.contentAsString, "$.id")
            assertThat(result.response.getHeader("Location")).endsWith("$BASE_URL/$id")
            assertThat(repository.findAllByTenantId(tenantId).single().id.value.toString()).isEqualTo(id)
        }

        @Test
        fun `should reject diet whose slug is already taken by the tenant`() {
            // given
            repository.save(Diet.create(tenantId, "Keto", "Low carb", Money(5990), 1500))

            // when & then
            createDiet(validBody(name = "KETO!")).andExpect {
                status { isConflict() }
                content { contentType(MediaType.APPLICATION_PROBLEM_JSON) }
                jsonPath("$.errors[0].field") { value("name") }
            }
            assertThat(repository.findAllByTenantId(tenantId)).hasSize(1)
        }

        @Test
        fun `should allow slug taken by another tenant`() {
            // given
            repository.save(Diet.create(otherTenantId, "Keto", "Low carb", Money(5990), 1500))

            // when & then
            createDiet(validBody(name = "Keto")).andExpect {
                status { isCreated() }
                jsonPath("$.slug") { value("keto") }
            }
        }

        @Test
        fun `should reject blank name and description`() {
            createDiet(validBody(name = " ", description = " "))
                .andExpectValidationErrorsOn("name", "description")
        }

        @Test
        fun `should reject missing fields`() {
            createDiet("{}").andExpectValidationErrorsOn("name", "description", "variant")
        }

        @Test
        fun `should validate nested variant`() {
            createDiet("""{"name": "Keto", "description": "Low carb", "variant": {}}""")
                .andExpectValidationErrorsOn("variant.kcal", "variant.price")
        }

        @Test
        fun `should reject non positive kcal and price`() {
            createDiet(validBody(kcal = 0, price = 0))
                .andExpectValidationErrorsOn("variant.kcal", "variant.price")
        }
    }

    @Nested
    inner class UpdateDiet {

        @Test
        fun `should change name and description but keep slug`() {
            // given
            val diet = repository.save(Diet.create(tenantId, "Keto", "Low carb", Money(5990), 1500))

            // when & then
            mockMvc.put("$BASE_URL/${diet.id.value}") {
                contentType = MediaType.APPLICATION_JSON
                content = """{"name": "Keto Plus", "description": "Even lower carb"}"""
            }.andExpect {
                status { isOk() }
                jsonPath("$.name") { value("Keto Plus") }
                jsonPath("$.description") { value("Even lower carb") }
                jsonPath("$.slug") { value("keto") }
            }
        }

        @Test
        fun `should reject blank name and description`() {
            val diet = repository.save(Diet.create(tenantId, "Keto", "Low carb", Money(5990), 1500))

            mockMvc.put("$BASE_URL/${diet.id.value}") {
                contentType = MediaType.APPLICATION_JSON
                content = """{"name": " "}"""
            }.andExpectValidationErrorsOn("name", "description")
        }

        @Test
        fun `should not update diet of another tenant`() {
            val foreignDiet = repository.save(Diet.create(otherTenantId, "Sport", "High protein", Money(7990), 2500))

            mockMvc.put("$BASE_URL/${foreignDiet.id.value}") {
                contentType = MediaType.APPLICATION_JSON
                content = """{"name": "Hacked", "description": "Hacked"}"""
            }.andExpect { status { isNotFound() } }
            assertThat(repository.findByIdAndTenantId(foreignDiet.id, otherTenantId)!!.name).isEqualTo("Sport")
        }
    }

    @Nested
    inner class DietActivation {

        @Test
        fun `should deactivate and activate diet`() {
            // given
            val diet = repository.save(Diet.create(tenantId, "Keto", "Low carb", Money(5990), 1500))

            // when & then
            mockMvc.post("$BASE_URL/${diet.id.value}/deactivate").andExpect {
                status { isOk() }
                jsonPath("$.state") { value("INACTIVE") }
            }
            mockMvc.post("$BASE_URL/${diet.id.value}/activate").andExpect {
                status { isOk() }
                jsonPath("$.state") { value("ACTIVE") }
            }
        }

        @Test
        fun `should return not found when changing state of another tenant's diet`() {
            val foreignDiet = repository.save(Diet.create(otherTenantId, "Sport", "High protein", Money(7990), 2500))

            mockMvc.post("$BASE_URL/${foreignDiet.id.value}/deactivate").andExpect { status { isNotFound() } }
            mockMvc.post("$BASE_URL/${foreignDiet.id.value}/activate").andExpect { status { isNotFound() } }
        }
    }

    @Nested
    inner class Variants {

        @Test
        fun `should add variant and return whole diet`() {
            // given
            val diet = repository.save(Diet.create(tenantId, "Keto", "Low carb", Money(5990), 1500))

            // when & then
            mockMvc.post("$BASE_URL/${diet.id.value}/variants") {
                contentType = MediaType.APPLICATION_JSON
                content = """{"kcal": 2000, "price": 6990}"""
            }.andExpect {
                status { isCreated() }
                header { doesNotExist("Location") }
                jsonPath("$.id") { value(diet.id.value.toString()) }
                jsonPath("$.variants.length()") { value(2) }
                jsonPath("$.variants[1].kcal") { value(2000) }
                jsonPath("$.variants[1].price") { value(6990) }
                jsonPath("$.variants[1].state") { value("ACTIVE") }
            }
        }

        @Test
        fun `should validate added variant`() {
            val diet = repository.save(Diet.create(tenantId, "Keto", "Low carb", Money(5990), 1500))

            mockMvc.post("$BASE_URL/${diet.id.value}/variants") {
                contentType = MediaType.APPLICATION_JSON
                content = """{"kcal": 0}"""
            }.andExpectValidationErrorsOn("kcal", "price")
        }

        @Test
        fun `should change variant price`() {
            // given
            val diet = repository.save(Diet.create(tenantId, "Keto", "Low carb", Money(5990), 1500))
            val variantId = diet.dietVariants.single().id.value

            // when & then
            mockMvc.patch("$BASE_URL/${diet.id.value}/variants/$variantId") {
                contentType = MediaType.APPLICATION_JSON
                content = """{"price": 6490}"""
            }.andExpect {
                status { isOk() }
                jsonPath("$.variants[0].price") { value(6490) }
            }
        }

        @Test
        fun `should validate new price`() {
            val diet = repository.save(Diet.create(tenantId, "Keto", "Low carb", Money(5990), 1500))
            val variantId = diet.dietVariants.single().id.value

            mockMvc.patch("$BASE_URL/${diet.id.value}/variants/$variantId") {
                contentType = MediaType.APPLICATION_JSON
                content = """{"price": -1}"""
            }.andExpectValidationErrorsOn("price")
        }

        @Test
        fun `should deactivate and activate variant`() {
            // given
            val diet = Diet.create(tenantId, "Keto", "Low carb", Money(5990), 1500)
                .apply { addVariant(2000, Money(6990)) }
            repository.save(diet)
            val variantId = diet.dietVariants.single { it.kcal == 1500 }.id.value

            // when & then
            mockMvc.post("$BASE_URL/${diet.id.value}/variants/$variantId/deactivate").andExpect {
                status { isOk() }
                jsonPath("$.variants[0].state") { value("INACTIVE") }
                jsonPath("$.variants[1].state") { value("ACTIVE") }
            }
            mockMvc.post("$BASE_URL/${diet.id.value}/variants/$variantId/activate").andExpect {
                status { isOk() }
                jsonPath("$.variants[0].state") { value("ACTIVE") }
            }
        }

        @Test
        fun `should return not found for unknown variant`() {
            val diet = repository.save(Diet.create(tenantId, "Keto", "Low carb", Money(5990), 1500))
            val unknownVariant = UUID.randomUUID()

            mockMvc.post("$BASE_URL/${diet.id.value}/variants/$unknownVariant/deactivate").andExpect {
                status { isNotFound() }
                content { contentType(MediaType.APPLICATION_PROBLEM_JSON) }
            }
            mockMvc.patch("$BASE_URL/${diet.id.value}/variants/$unknownVariant") {
                contentType = MediaType.APPLICATION_JSON
                content = """{"price": 6490}"""
            }.andExpect { status { isNotFound() } }
        }

        @Test
        fun `should not touch variants of another tenant's diet`() {
            val foreignDiet = repository.save(Diet.create(otherTenantId, "Sport", "High protein", Money(7990), 2500))
            val variantId = foreignDiet.dietVariants.single().id.value

            mockMvc.post("$BASE_URL/${foreignDiet.id.value}/variants") {
                contentType = MediaType.APPLICATION_JSON
                content = """{"kcal": 3000, "price": 8990}"""
            }.andExpect { status { isNotFound() } }
            mockMvc.patch("$BASE_URL/${foreignDiet.id.value}/variants/$variantId") {
                contentType = MediaType.APPLICATION_JSON
                content = """{"price": 1}"""
            }.andExpect { status { isNotFound() } }
            assertThat(repository.findByIdAndTenantId(foreignDiet.id, otherTenantId)!!.dietVariants).hasSize(1)
        }
    }

    private fun createDiet(body: String): ResultActionsDsl = mockMvc.post(BASE_URL) {
        contentType = MediaType.APPLICATION_JSON
        content = body
    }

    private fun validBody(
        name: String = "Keto",
        description: String = "Low carb",
        kcal: Int = 1500,
        price: Long = 5990,
    ) = """
        {
          "name": "$name",
          "description": "$description",
          "variant": { "kcal": $kcal, "price": $price }
        }
    """.trimIndent()

    private fun ResultActionsDsl.andExpectValidationErrorsOn(vararg fields: String) {
        andExpect { status { isBadRequest() } }
        val exception = andReturn().resolvedException
        assertThat(exception)
            .describedAs("request should reach Bean Validation, not fail earlier in JSON deserialization")
            .isInstanceOf(MethodArgumentNotValidException::class.java)
        val rejectedFields = (exception as MethodArgumentNotValidException).bindingResult.fieldErrors.map { it.field }
        assertThat(rejectedFields).containsExactlyInAnyOrder(*fields)
    }

    companion object {
        private const val BASE_URL = "/api/v1/admin/diets"
    }
}
