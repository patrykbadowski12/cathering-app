package com.cateringplatform.diet.application

import com.cateringplatform.shared.diet.DietId

class DietNotFoundException(dietId: DietId) : RuntimeException("Diet ${dietId.value} not found")
