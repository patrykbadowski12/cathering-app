package com.cateringplatform.web

import com.cateringplatform.TestcontainersConfiguration
import com.cateringplatform.diet.domain.Diet
import com.cateringplatform.diet.domain.DietRepository
import com.cateringplatform.shared.money.Money
import com.cateringplatform.shared.tenant.TenantId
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
import java.util.UUID

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration::class, LoggedInPanelUserConfiguration::class)
class DietShopApiTest(
    @Autowired private val mockMvc: MockMvc,
    @Autowired private val dietRepository: DietRepository,
) {

    @Test
    fun `should show created diet in shop and hide it after deactivation`() {
        // given
        val slug = createDiet(uniqueName("Keto"))

        // when & then
        mockMvc.get("$SHOP_URL/$slug").andExpect {
            status { isOk() }
            jsonPath("$.slug") { value(slug) }
            jsonPath("$.priceFrom") { value(5990) }
            jsonPath("$.variants[0].kcal") { value(1500) }
        }
        mockMvc.get(SHOP_URL).andExpect {
            jsonPath("$[?(@.slug == '$slug')]") { exists() }
        }

        // when
        val dietId = mockMvc.get(ADMIN_URL).andReturn().response.contentAsString
            .let { JsonPath.read<List<String>>(it, "$[?(@.slug == '$slug')].id").single() }
        mockMvc.post("$ADMIN_URL/$dietId/deactivate").andExpect { status { isOk() } }

        // then
        mockMvc.get("$SHOP_URL/$slug").andExpect {
            status { isNotFound() }
            content { contentType(MediaType.APPLICATION_PROBLEM_JSON) }
        }
        mockMvc.get(SHOP_URL).andExpect {
            jsonPath("$[?(@.slug == '$slug')]") { doesNotExist() }
        }
    }

    @Test
    fun `should not show diets of another tenant`() {
        // given
        val foreignDiet = dietRepository.save(
            Diet.create(TenantId(UUID.randomUUID()), uniqueName("Foreign"), "Other catering", Money(4990), 1500),
        )

        // when & then
        mockMvc.get("$SHOP_URL/${foreignDiet.slug}").andExpect { status { isNotFound() } }
        mockMvc.get(SHOP_URL).andExpect {
            jsonPath("$[?(@.slug == '${foreignDiet.slug}')]") { doesNotExist() }
        }
    }

    private fun createDiet(name: String): String = mockMvc.post(ADMIN_URL) {
        contentType = MediaType.APPLICATION_JSON
        content = """{"name": "$name", "description": "Test diet", "variant": {"kcal": 1500, "price": 5990}}"""
    }.andExpect { status { isCreated() } }
        .andReturn().response.contentAsString
        .let { JsonPath.read(it, "$.slug") }

    private fun uniqueName(prefix: String) = "$prefix ${UUID.randomUUID().toString().take(8)}"

    companion object {
        private const val SHOP_URL = "/api/v1/shop/diets"
        private const val ADMIN_URL = "/api/v1/admin/diets"
    }
}
