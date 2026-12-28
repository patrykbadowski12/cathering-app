package com.cateringplatform.menu.application

import com.cateringplatform.menu.domain.Meal
import com.cateringplatform.menu.domain.MealType
import com.cateringplatform.shared.error.DomainValidationException
import com.cateringplatform.shared.tenant.TenantId
import org.springframework.transaction.annotation.Transactional

data class MealSuggestion(
    val name: String,
    val kcal: Int,
    val vegetarian: Boolean,
)

interface MealSuggestions {
    fun find(tenantId: TenantId, phrase: String, preferredType: MealType?, limit: Int): List<MealSuggestion>
}

class InvalidMealSuggestionQueryException(message: String) : DomainValidationException("q", message)

@Transactional(readOnly = true)
class SuggestMealsUseCase(private val suggestions: MealSuggestions) {
    fun execute(query: String, preferredType: MealType?, tenantId: TenantId): List<MealSuggestion> {
        val phrase = query.trim()
        if (phrase.length < MIN_PHRASE_LENGTH) {
            throw InvalidMealSuggestionQueryException("Query must have at least $MIN_PHRASE_LENGTH characters")
        }
        if (phrase.length > Meal.MAX_NAME_LENGTH) {
            throw InvalidMealSuggestionQueryException("Query must have at most ${Meal.MAX_NAME_LENGTH} characters")
        }
        return suggestions.find(tenantId, phrase, preferredType, MAX_SUGGESTIONS)
    }

    companion object {
        const val MIN_PHRASE_LENGTH = 2
        const val MAX_SUGGESTIONS = 10
    }
}
