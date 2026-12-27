package com.cateringplatform.menu.application

import com.cateringplatform.menu.domain.Meal
import com.cateringplatform.shared.diet.DietId
import java.time.LocalDate

data class SaveMenuDayCommand(
    val dietId: DietId,
    val date: LocalDate,
    val meals: List<Meal>,
)
