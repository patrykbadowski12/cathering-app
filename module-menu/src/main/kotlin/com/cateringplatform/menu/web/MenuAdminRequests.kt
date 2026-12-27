package com.cateringplatform.menu.web

import com.cateringplatform.menu.application.SaveMenuDayCommand
import com.cateringplatform.menu.domain.Meal
import com.cateringplatform.menu.domain.MealType
import com.cateringplatform.shared.diet.DietId
import jakarta.validation.Valid
import jakarta.validation.constraints.Max
import jakarta.validation.constraints.NotBlank
import jakarta.validation.constraints.NotEmpty
import jakarta.validation.constraints.NotNull
import jakarta.validation.constraints.Positive
import jakarta.validation.constraints.Size
import java.time.LocalDate

data class SaveMenuDayRequest(
    @field:NotEmpty
    @field:Valid
    val meals: List<MealRequest>?,
) {
    fun toCommand(dietId: DietId, date: LocalDate) =
        SaveMenuDayCommand(dietId = dietId, date = date, meals = meals!!.map { it.toDomain() })
}

data class MealRequest(
    @field:NotNull
    val type: MealType?,
    @field:NotBlank
    @field:Size(max = Meal.MAX_NAME_LENGTH)
    val name: String?,
    @field:NotNull
    @field:Positive
    @field:Max(Meal.MAX_KCAL.toLong())
    val kcal: Int?,
    @field:NotNull
    val vegetarian: Boolean?,
) {
    fun toDomain() = Meal(type = type!!, name = name!!, kcal = kcal!!, vegetarian = vegetarian!!)
}
