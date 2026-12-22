package com.cateringplatform.diet.application

class DietSlugAlreadyTakenException(val slug: String) : RuntimeException("Slug '$slug' is already taken")
