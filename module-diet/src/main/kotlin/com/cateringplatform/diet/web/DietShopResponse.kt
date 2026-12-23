package com.cateringplatform.diet.web

import com.cateringplatform.diet.domain.Diet
import com.cateringplatform.diet.domain.DietVariant
import io.swagger.v3.oas.annotations.media.Schema
import java.util.UUID

data class DietShopResponse(
    val slug: String,
    val name: String,
    val description: String,
    @field:Schema(description = "Lowest price per day among the variants, in grosze (1 PLN = 100)")
    val priceFrom: Long,
    val variants: List<DietVariantShopResponse>,
) {
    companion object {
        fun fromDomain(diet: Diet) = DietShopResponse(
            slug = diet.slug,
            name = diet.name,
            description = diet.description,
            priceFrom = checkNotNull(diet.lowestActivePrice()) {
                "Diet ${diet.id.value} is shown in shop without active variant"
            }.amount,
            variants = diet.activeVariants.sortedBy { it.kcal }.map { DietVariantShopResponse.fromDomain(it) },
        )
    }
}

data class DietVariantShopResponse(
    val id: UUID,
    val kcal: Int,
    @field:Schema(description = "Price per day in grosze (1 PLN = 100)")
    val price: Long,
) {
    companion object {
        fun fromDomain(variant: DietVariant) = DietVariantShopResponse(
            id = variant.id.value,
            kcal = variant.kcal,
            price = variant.price.amount,
        )
    }
}
