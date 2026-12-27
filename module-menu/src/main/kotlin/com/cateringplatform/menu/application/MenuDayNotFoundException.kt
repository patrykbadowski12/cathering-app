package com.cateringplatform.menu.application

import com.cateringplatform.shared.diet.DietId
import java.time.LocalDate

class MenuDayNotFoundException(
    dietId: DietId,
    date: LocalDate,
) : RuntimeException("Menu of diet ${dietId.value} for $date not found")
