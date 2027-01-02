package com.cateringplatform.account.infrastructure

import com.cateringplatform.account.application.AccountEvents
import com.cateringplatform.account.application.ActivateAccountUseCase
import com.cateringplatform.account.application.FindActiveTeamMemberUseCase
import com.cateringplatform.account.application.IssueTeamMemberActivationUseCase
import com.cateringplatform.account.application.LoginCodeHasher
import com.cateringplatform.account.application.LoginCodeRequestLimiter
import com.cateringplatform.account.application.RequestTeamMemberLoginCodeUseCase
import com.cateringplatform.account.application.VerifyTeamMemberLoginCodeUseCase
import com.cateringplatform.account.domain.AccountActivationRepository
import com.cateringplatform.account.domain.LoginCodeRepository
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

    @Bean
    fun loginCodeHasher(properties: AccountSecurityProperties): LoginCodeHasher =
        HmacLoginCodeHasher(properties.loginCodeKey)

    @Bean
    fun requestTeamMemberLoginCodeUseCase(
        teams: TeamRepository,
        loginCodes: LoginCodeRepository,
        hasher: LoginCodeHasher,
        limiter: LoginCodeRequestLimiter,
        events: AccountEvents,
        clock: Clock,
    ) = RequestTeamMemberLoginCodeUseCase(teams, loginCodes, hasher, limiter, events, clock)

    @Bean
    fun loginCodeRequestLimiter(properties: EmailLoginCodeLimitProperties): LoginCodeRequestLimiter =
        BucketLoginCodeRequestLimiter(properties)

    @Bean
    fun verifyTeamMemberLoginCodeUseCase(
        teams: TeamRepository,
        loginCodes: LoginCodeRepository,
        hasher: LoginCodeHasher,
        clock: Clock,
    ) = VerifyTeamMemberLoginCodeUseCase(teams, loginCodes, hasher, clock)

    @Bean
    fun findActiveTeamMemberUseCase(teams: TeamRepository) = FindActiveTeamMemberUseCase(teams)
}
