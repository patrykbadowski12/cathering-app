package com.cateringplatform.menu.application

import com.cateringplatform.shared.diet.DietId
import java.time.LocalDate

class MenuDayAlreadyExistsException(
    val dietId: DietId,
    val date: LocalDate,
) : RuntimeException("Menu of diet ${dietId.value} for $date already exists")
