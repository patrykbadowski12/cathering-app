package com.cateringplatform.menu.domain

import com.cateringplatform.shared.diet.DietId
import com.cateringplatform.shared.id.Ids
import com.cateringplatform.shared.tenant.TenantId
import java.time.LocalDate

class MenuDay internal constructor(
    val id: MenuDayId,
    val tenantId: TenantId,
    val dietId: DietId,
    val date: LocalDate,
    meals: List<Meal>,
) {
    var meals: List<Meal> = meals.sortedBy { it.type }
        private set

    val totalKcal: Int
        get() = meals.sumOf { it.kcal }

    fun replaceMeals(meals: List<Meal>, today: LocalDate) {
        ensureEditable(today)
        validateMeals(meals)
        this.meals = meals.sortedBy { it.type }
    }

    fun ensureEditable(today: LocalDate) {
        ensureNotInPast(date, today)
    }

    fun scaledTo(kcal: Int): List<Meal> {
        if (kcal < meals.size) {
            throw InvalidMenuDayException("kcal", "Kcal must be at least ${meals.size}, one per meal")
        }
        val total = totalKcal.toLong()
        val exact = meals.map { it.kcal.toLong() * kcal }
        val scaled = exact.map { (it / total).toInt() }.toMutableList()

        val missing = kcal - scaled.sum()
        exact.indices
            .sortedByDescending { exact[it] % total }
            .take(missing)
            .forEach { scaled[it]++ }

        scaled.indices.filter { scaled[it] == 0 }.forEach { empty ->
            scaled[empty] = 1
            scaled[scaled.indices.maxBy { scaled[it] }]--
        }

        return meals.mapIndexed { index, meal -> meal.withKcal(scaled[index]) }
    }

    companion object {
        fun create(tenantId: TenantId, dietId: DietId, date: LocalDate, meals: List<Meal>, today: LocalDate): MenuDay {
            ensureNotInPast(date, today)
            validateMeals(meals)
            return MenuDay(MenuDayId(Ids.uuidV7()), tenantId, dietId, date, meals)
        }

        private fun ensureNotInPast(date: LocalDate, today: LocalDate) {
            if (date.isBefore(today)) {
                throw InvalidMenuDayException("date", "Menu of a past day ($date) cannot be changed")
            }
        }

        private fun validateMeals(meals: List<Meal>) {
            if (meals.isEmpty()) {
                throw InvalidMenuDayException("meals", "Menu day must have at least one meal")
            }
            val duplicated = meals.groupBy { it.type }.filterValues { it.size > 1 }.keys
            if (duplicated.isNotEmpty()) {
                throw InvalidMenuDayException(
                    "meals",
                    "Each meal type may appear once per day, duplicated: $duplicated",
                )
            }
        }
    }
}
