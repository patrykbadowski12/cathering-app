package com.cateringplatform.account.domain

import com.cateringplatform.shared.error.DomainValidationException

class InvalidTeamException(
    field: String,
    message: String,
) : DomainValidationException(field, message)

class TeamMemberNotFoundException(memberId: TeamMemberId) :
    RuntimeException("Team member ${memberId.value} not found")

class InvalidActivationTokenException : DomainValidationException("token", "Activation link is invalid or has expired")

class InvalidLoginCodeException : DomainValidationException("code", "Login code is invalid or has expired")
