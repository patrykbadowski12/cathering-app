package com.cateringplatform.menu.domain

import com.cateringplatform.shared.error.DomainValidationException

class InvalidMenuDayException(
    field: String,
    message: String,
) : DomainValidationException(field, message)
