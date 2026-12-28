package com.cateringplatform.menu.application

import com.cateringplatform.menu.domain.MealType
import com.cateringplatform.shared.error.DomainValidationException
import com.cateringplatform.shared.tenant.TenantId
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import java.util.UUID

class SuggestMealsUseCaseTest {

    private val tenantId = TenantId(UUID.randomUUID())
    private val calls = mutableListOf<Triple<String, MealType?, Int>>()
    private val useCase = SuggestMealsUseCase(
        object : MealSuggestions {
            override fun find(tenantId: TenantId, phrase: String, preferredType: MealType?, limit: Int) =
                listOf(MealSuggestion("Gulasz wołowy", 700, false)).also {
                    calls += Triple(phrase, preferredType, limit)
                }
        },
    )

    @Test
    fun `should search with the trimmed phrase and the suggestion limit`() {
        val result = useCase.execute("  gu  ", MealType.LUNCH, tenantId)

        assertThat(result).containsExactly(MealSuggestion("Gulasz wołowy", 700, false))
        assertThat(calls).containsExactly(Triple("gu", MealType.LUNCH, SuggestMealsUseCase.MAX_SUGGESTIONS))
    }

    @ParameterizedTest
    @ValueSource(strings = ["", "g", "  g  "])
    fun `should reject a phrase shorter than two characters`(query: String) {
        assertViolationOnQ { useCase.execute(query, null, tenantId) }
    }

    @Test
    fun `should reject a phrase longer than a meal name`() {
        assertViolationOnQ { useCase.execute("a".repeat(201), null, tenantId) }
    }

    private fun assertViolationOnQ(call: () -> Unit) {
        assertThatThrownBy(call)
            .isInstanceOf(InvalidMealSuggestionQueryException::class.java)
            .satisfies({
                assertThat((it as DomainValidationException).violations).extracting("field").containsExactly("q")
            })
        assertThat(calls).isEmpty()
    }
}
