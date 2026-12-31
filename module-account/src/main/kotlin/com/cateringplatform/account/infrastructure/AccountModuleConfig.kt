package com.cateringplatform.account.infrastructure

import com.cateringplatform.account.application.AccountEvents
import com.cateringplatform.account.application.ActivateAccountUseCase
import com.cateringplatform.account.application.IssueTeamMemberActivationUseCase
import com.cateringplatform.account.domain.AccountActivationRepository
import com.cateringplatform.account.domain.TeamRepository
import org.springframework.context.ApplicationEventPublisher
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import java.time.Clock

@Configuration
class AccountModuleConfig {

    @Bean
    fun accountEvents(publisher: ApplicationEventPublisher): AccountEvents = SpringAccountEvents(publisher)

    @Bean
    fun issueTeamMemberActivationUseCase(
        teams: TeamRepository,
        activations: AccountActivationRepository,
        events: AccountEvents,
        clock: Clock,
    ) = IssueTeamMemberActivationUseCase(teams, activations, events, clock)

    @Bean
    fun activateAccountUseCase(teams: TeamRepository, activations: AccountActivationRepository, clock: Clock) =
        ActivateAccountUseCase(teams, activations, clock)
}
