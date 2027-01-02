package com.cateringplatform.account.domain

import com.cateringplatform.shared.error.DomainValidationException

class InvalidCustomerAccountException(
    field: String,
    message: String,
) : DomainValidationException(field, message)

class HouseholdMemberNotFoundException(memberId: HouseholdMemberId) :
    RuntimeException("Household member ${memberId.value} not found")
