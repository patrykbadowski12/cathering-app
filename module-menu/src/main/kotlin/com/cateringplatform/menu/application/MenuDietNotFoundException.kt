package com.cateringplatform.menu.application

import com.cateringplatform.shared.diet.DietId

class MenuDietNotFoundException(dietId: DietId) : RuntimeException("Diet ${dietId.value} not found")
