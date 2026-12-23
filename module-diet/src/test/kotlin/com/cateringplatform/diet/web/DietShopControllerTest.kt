package com.cateringplatform.diet.web

import com.cateringplatform.diet.application.InMemoryDietRepository
import com.cateringplatform.diet.domain.Diet
import com.cateringplatform.shared.money.Money
import com.cateringplatform.shared.tenant.TenantContext
import com.cateringplatform.shared.tenant.TenantId
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest
import org.springframework.context.annotation.Import
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import java.util.UUID

@WebMvcTest
@Import(DietShopController::class, DietExceptionHandler::class, DietWebTestConfiguration::class)
class DietShopControllerTest @Autowired constructor(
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

    private fun saveDiet(name: String, tenant: TenantId = tenantId, kcal: Int = 1500, price: Long = 5990) =
        repository.save(Diet.create(tenant, name, "$name description", Money(price), kcal))

    @Nested
    inner class ListDiets {

        @Test
        fun `should list only active diets of the tenant sorted by name`() {
            // given
            saveDiet("Wege")
            saveDiet("Keto")
            repository.save(saveDiet("Paleo").apply { deactivate() })
            saveDiet("Sport", tenant = otherTenantId)

            // when & then
            mockMvc.get(BASE_URL).andExpect {
                status { isOk() }
                jsonPath("$.length()") { value(2) }
                jsonPath("$[0].name") { value("Keto") }
                jsonPath("$[1].name") { value("Wege") }
            }
        }

        @Test
        fun `should show only active variants sorted by kcal with lowest active price`() {
            // given
            val diet = Diet.create(tenantId, "Keto", "Low carb", Money(4990), 1500).apply {
                addVariant(2500, Money(7990))
                addVariant(2000, Money(6990))
            }
            diet.deactivateVariant(diet.dietVariants.single { it.kcal == 1500 }.id)
            repository.save(diet)

            // when & then
            mockMvc.get(BASE_URL).andExpect {
                status { isOk() }
                jsonPath("$[0].slug") { value("keto") }
                jsonPath("$[0].description") { value("Low carb") }
                jsonPath("$[0].priceFrom") { value(6990) }
                jsonPath("$[0].variants.length()") { value(2) }
                jsonPath("$[0].variants[0].kcal") { value(2000) }
                jsonPath("$[0].variants[0].price") { value(6990) }
                jsonPath("$[0].variants[1].kcal") { value(2500) }
            }
        }

        @Test
        fun `should not expose internal fields`() {
            saveDiet("Keto")

            mockMvc.get(BASE_URL).andExpect {
                jsonPath("$[0].id") { doesNotExist() }
                jsonPath("$[0].tenantId") { doesNotExist() }
                jsonPath("$[0].state") { doesNotExist() }
                jsonPath("$[0].variants[0].id") { exists() }
                jsonPath("$[0].variants[0].state") { doesNotExist() }
            }
        }
    }

    @Nested
    inner class GetBySlug {

        @Test
        fun `should return active diet by slug`() {
            // given
            val diet = saveDiet("Keto Plus", kcal = 1800, price = 6490)

            // when & then
            mockMvc.get("$BASE_URL/keto-plus").andExpect {
                status { isOk() }
                jsonPath("$.slug") { value("keto-plus") }
                jsonPath("$.name") { value("Keto Plus") }
                jsonPath("$.description") { value("Keto Plus description") }
                jsonPath("$.priceFrom") { value(6490) }
                jsonPath("$.variants[0].id") { value(diet.dietVariants.single().id.value.toString()) }
                jsonPath("$.variants[0].kcal") { value(1800) }
                jsonPath("$.state") { doesNotExist() }
            }
        }

        @Test
        fun `should hide inactive diet`() {
            repository.save(saveDiet("Keto").apply { deactivate() })

            mockMvc.get("$BASE_URL/keto").andExpect {
                status { isNotFound() }
                content { contentType(MediaType.APPLICATION_PROBLEM_JSON) }
                jsonPath("$.detail") { value("Diet 'keto' not found") }
            }
        }

        @Test
        fun `should not return diet of another tenant`() {
            saveDiet("Sport", tenant = otherTenantId)

            mockMvc.get("$BASE_URL/sport").andExpect {
                status { isNotFound() }
                content { contentType(MediaType.APPLICATION_PROBLEM_JSON) }
            }
        }

        @Test
        fun `should return not found for unknown slug`() {
            mockMvc.get("$BASE_URL/unknown").andExpect {
                status { isNotFound() }
                content { contentType(MediaType.APPLICATION_PROBLEM_JSON) }
            }
        }
    }

    companion object {
        private const val BASE_URL = "/api/v1/shop/diets"
    }
}
