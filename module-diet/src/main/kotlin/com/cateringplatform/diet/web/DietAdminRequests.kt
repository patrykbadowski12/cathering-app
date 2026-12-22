package com.cateringplatform.diet.web

import com.cateringplatform.diet.application.AddDietVariantCommand
import com.cateringplatform.diet.application.ChangeDietVariantPriceCommand
import com.cateringplatform.diet.application.CreateDietCommand
import com.cateringplatform.diet.application.UpdateDietCommand
import com.cateringplatform.diet.domain.Diet
import com.cateringplatform.diet.domain.DietId
import com.cateringplatform.diet.domain.DietVariantId
import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.Valid
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Positive
import jakarta.validation.constraints.Size

private const val MAX_KCAL = 9999L
private const val PRICE_DESCRIPTION = "Price per day in grosze (1 PLN = 100)"

data class CreateDietRequest(
    @field:NotBlank
    @field:Size(max = Diet.MAX_NAME_LENGTH)
    val name: String?,
    @field:NotBlank
    @field:Size(max = Diet.MAX_DESCRIPTION_LENGTH)
    val description: String?,
    @field:NotNull
    @field:Valid
    val variant: DietVariantRequest?,
) {
    fun toCommand() = CreateDietCommand(
        name = name!!,
        description = description!!,
        kcal = variant!!.kcal!!,
        price = variant.price!!,
    )
}

data class UpdateDietRequest(
    @field:NotBlank
    @field:Size(max = Diet.MAX_NAME_LENGTH)
    val name: String?,
    @field:NotBlank
    @field:Size(max = Diet.MAX_DESCRIPTION_LENGTH)
    val description: String?,
) {
    fun toCommand(dietId: DietId) = UpdateDietCommand(dietId = dietId, name = name!!, description = description!!)
}

data class DietVariantRequest(
    @field:NotNull
    @field:Positive
    @field:Max(MAX_KCAL)
    val kcal: Int?,
    @field:NotNull
    @field:Positive
    @field:Schema(description = PRICE_DESCRIPTION)
    val price: Long?,
) {
    fun toCommand(dietId: DietId) = AddDietVariantCommand(dietId = dietId, kcal = kcal!!, price = price!!)
}

data class ChangeDietVariantPriceRequest(
    @field:NotNull
    @field:Positive
    @field:Schema(description = PRICE_DESCRIPTION)
    val price: Long?,
) {
    fun toCommand(dietId: DietId, variantId: DietVariantId) =
        ChangeDietVariantPriceCommand(dietId = dietId, variantId = variantId, price = price!!)
}
