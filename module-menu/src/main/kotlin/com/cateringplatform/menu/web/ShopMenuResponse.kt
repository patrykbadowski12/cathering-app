package com.cateringplatform.menu.web

import com.cateringplatform.menu.application.ShopMenu
import com.cateringplatform.menu.application.ShopMenuDay
import com.cateringplatform.menu.domain.Meal
import com.cateringplatform.menu.domain.MealType
import io.swagger.v3.oas.annotations.media.Schema
import java.time.LocalDate

data class ShopMenuResponse(
    val from: LocalDate,
    val to: LocalDate,
    @field:Schema(description = "Kcal of the variant the meals are scaled to")
    val kcal: Int,
    @field:Schema(description = "Days with a menu, sorted by date; days without a menu are omitted")
    val days: List<ShopMenuDayResponse>,
) {
    companion object {
        fun fromApplication(menu: ShopMenu) = ShopMenuResponse(
            from = menu.period.from,
            to = menu.period.to,
            kcal = menu.kcal,
            days = menu.days.map { ShopMenuDayResponse.fromApplication(it) },
        )
    }
}

data class ShopMenuDayResponse(
    val date: LocalDate,
    val meals: List<ShopMealResponse>,
) {
    companion object {
        fun fromApplication(day: ShopMenuDay) = ShopMenuDayResponse(
            date = day.date,
            meals = day.meals.map { ShopMealResponse.fromDomain(it) },
        )
    }
}

data class ShopMealResponse(
    val type: MealType,
    val name: String,
    @field:Schema(description = "Approximate kcal of the meal scaled to the variant; meals of a day sum up to `kcal`")
    val kcal: Int,
    val vegetarian: Boolean,
) {
    companion object {
        fun fromDomain(meal: Meal) = ShopMealResponse(
            type = meal.type,
            name = meal.name,
            kcal = meal.kcal,
            vegetarian = meal.vegetarian,
        )
    }
}
