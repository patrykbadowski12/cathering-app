package com.cateringplatform.menu.infrastructure

import com.cateringplatform.menu.domain.Meal
import com.cateringplatform.menu.domain.MealType
import jakarta.persistence.Column
import jakarta.persistence.Embeddable
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated

@Embeddable
data class MealEmbeddable(
    @Enumerated(EnumType.STRING)
    @Column(name = "meal_type")
    val type: MealType,
    val name: String,
    val kcal: Int,
    val vegetarian: Boolean,
) {
    fun toDomain() = Meal(type, name, kcal, vegetarian)

    companion object {
        fun fromDomain(meal: Meal) = MealEmbeddable(meal.type, meal.name, meal.kcal, meal.vegetarian)
    }
}
