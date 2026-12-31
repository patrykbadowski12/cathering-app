package com.cateringplatform.account.application

import com.cateringplatform.account.domain.TeamId

class TeamConcurrentlyModifiedException(teamId: TeamId) :
    RuntimeException("Team ${teamId.value} was modified concurrently")
