package com.cateringplatform.diet.application

import com.cateringplatform.diet.domain.DietId
import com.cateringplatform.diet.domain.DietVariantId

data class CreateDietCommand(
    val name: String,
    val description: String,
    val kcal: Int,
    val price: Long,
)

data class UpdateDietCommand(
    val dietId: DietId,
    val name: String,
    val description: String,
)

data class AddDietVariantCommand(
    val dietId: DietId,
    val kcal: Int,
    val price: Long,
)

data class ChangeDietVariantPriceCommand(
    val dietId: DietId,
    val variantId: DietVariantId,
    val price: Long,
)
