package com.cateringplatform.menu.domain

data class Meal(
    val type: MealType,
    val name: String,
    val kcal: Int,
    val vegetarian: Boolean,
) {
    init {
        if (name.isBlank()) {
            throw InvalidMenuDayException("name", "Meal name must not be blank")
        }
        if (name.length > MAX_NAME_LENGTH) {
            throw InvalidMenuDayException("name", "Meal name must be at most $MAX_NAME_LENGTH characters")
        }
        if (kcal !in 1..MAX_KCAL) {
            throw InvalidMenuDayException("kcal", "Meal kcal must be between 1 and $MAX_KCAL")
        }
    }

    internal fun withKcal(kcal: Int) = copy(kcal = kcal)

    companion object {
        const val MAX_NAME_LENGTH = 200
        const val MAX_KCAL = 9999
    }
}
