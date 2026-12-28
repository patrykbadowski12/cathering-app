package com.cateringplatform.menu.web

import com.cateringplatform.menu.application.MealSuggestion
import com.cateringplatform.menu.application.SuggestMealsUseCase
import com.cateringplatform.menu.domain.MealType
import com.cateringplatform.shared.tenant.TenantContext
import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.tags.Tag
import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RequestMapping
import org.springframework.web.bind.annotation.RequestParam
import org.springframework.web.bind.annotation.RestController

@RestController
@RequestMapping("/api/v1/admin/menu/meal-suggestions")
@Tag(name = "MenuAdmin", description = "Menu of a diet managed by the catering owner")
class MealSuggestionController(private val suggestMealsUseCase: SuggestMealsUseCase) {

    @Operation(summary = "Suggest meal names used before in menus of the tenant")
    @ApiResponse(
        responseCode = "200",
        description = "At most 10 distinct names containing the query (case insensitive), " +
            "meals of the given type first, then the most often used; kcal and vegetarian come from the latest use",
    )
    @ApiResponse(
        responseCode = "400",
        description = "Query shorter than 2 or longer than 200 characters (field error on `q`)",
        content = [Content(mediaType = PROBLEM_JSON, schema = Schema(ref = PROBLEM_DETAIL_SCHEMA))],
    )
    @GetMapping
    fun suggest(
        @RequestParam q: String,
        @Parameter(description = "Meal type to put first")
        @RequestParam(required = false)
        type: MealType?,
    ): List<MealSuggestionResponse> = suggestMealsUseCase
        .execute(q, type, TenantContext.get())
        .map { MealSuggestionResponse.fromApplication(it) }
}

data class MealSuggestionResponse(
    val name: String,
    val kcal: Int,
    val vegetarian: Boolean,
) {
    companion object {
        fun fromApplication(suggestion: MealSuggestion) = MealSuggestionResponse(
            name = suggestion.name,
            kcal = suggestion.kcal,
            vegetarian = suggestion.vegetarian,
        )
    }
}
