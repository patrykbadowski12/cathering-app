package com.cateringplatform.diet.web

import com.cateringplatform.diet.domain.Diet
import com.cateringplatform.diet.domain.DietState
import java.util.UUID

data class DietAdminResponse(
    val id: UUID,
    val name: String,
    val slug: String,
    val description: String,
    val state: DietState,
    val variants: List<DietVariantAdminResponse>,
) {
    companion object {
        fun fromDomain(diet: Diet) = DietAdminResponse(
            id = diet.id.value,
            name = diet.name,
            slug = diet.slug,
            description = diet.description,
            state = diet.state,
            variants = diet.dietVariants.map { DietVariantAdminResponse.fromDomain(it) }
                .sortedBy { it.kcal },
        )
    }
}
