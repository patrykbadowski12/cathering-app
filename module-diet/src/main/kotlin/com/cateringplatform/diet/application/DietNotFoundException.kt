package com.cateringplatform.diet.application

import com.cateringplatform.diet.domain.DietId

class DietNotFoundException(dietId: DietId) : RuntimeException("Diet ${dietId.value} not found")
