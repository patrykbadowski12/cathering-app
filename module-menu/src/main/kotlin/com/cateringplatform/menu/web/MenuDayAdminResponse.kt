package com.cateringplatform.menu.web

import com.cateringplatform.menu.domain.Meal
import com.cateringplatform.menu.domain.MealType
import com.cateringplatform.menu.domain.MenuDay
import java.time.LocalDate

data class MenuDayAdminResponse(
    val date: LocalDate,
    val totalKcal: Int,
    val meals: List<MealAdminResponse>,
) {
    companion object {
        fun fromDomain(menuDay: MenuDay) = MenuDayAdminResponse(
            date = menuDay.date,
            totalKcal = menuDay.totalKcal,
            meals = menuDay.meals.map { MealAdminResponse.fromDomain(it) },
        )
    }
}

data class MealAdminResponse(
    val type: MealType,
    val name: String,
    val kcal: Int,
    val vegetarian: Boolean,
) {
    companion object {
        fun fromDomain(meal: Meal) = MealAdminResponse(
            type = meal.type,
            name = meal.name,
            kcal = meal.kcal,
            vegetarian = meal.vegetarian,
        )
    }
}
