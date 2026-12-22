package com.cateringplatform.diet.web

import com.cateringplatform.diet.domain.DietState
import com.cateringplatform.diet.domain.DietVariant
import io.swagger.v3.oas.annotations.media.Schema
import java.util.UUID

data class DietVariantAdminResponse(
    val id: UUID,
    val kcal: Int,
    @field:Schema(description = "Price per day in grosze (1 PLN = 100)")
    val price: Long,
    val state: DietState,
) {
    companion object {
        fun fromDomain(dietVariant: DietVariant) = DietVariantAdminResponse(
            id = dietVariant.id.value,
            kcal = dietVariant.kcal,
            price = dietVariant.price.amount,
            state = dietVariant.state,
        )
    }
}
