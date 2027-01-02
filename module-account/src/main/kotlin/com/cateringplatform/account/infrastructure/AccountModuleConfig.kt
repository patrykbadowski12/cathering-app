package com.cateringplatform.account.infrastructure

import com.cateringplatform.account.application.AccountEvents
import com.cateringplatform.account.application.ActivateAccountUseCase
import com.cateringplatform.account.application.ActivationLinks
import com.cateringplatform.account.application.IssueCustomerActivationUseCase
import com.cateringplatform.account.application.IssueTeamMemberActivationUseCase
import com.cateringplatform.account.application.LoginAccounts
import com.cateringplatform.account.application.LoginCodeHasher
import com.cateringplatform.account.application.LoginCodeRequestLimiter
import com.cateringplatform.account.application.RequestLoginCodeUseCase
import com.cateringplatform.account.application.VerifyLoginCodeUseCase
import com.cateringplatform.account.domain.AccountActivationRepository
import com.cateringplatform.account.domain.CustomerAccountRepository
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
    fun activationLinks(activations: AccountActivationRepository, events: AccountEvents, clock: Clock) =
        ActivationLinks(activations, events, clock)

    @Bean
    fun issueTeamMemberActivationUseCase(teams: TeamRepository, activationLinks: ActivationLinks) =
        IssueTeamMemberActivationUseCase(teams, activationLinks)

    @Bean
    fun issueCustomerActivationUseCase(customers: CustomerAccountRepository, activationLinks: ActivationLinks) =
        IssueCustomerActivationUseCase(customers, activationLinks)

    @Bean
    fun activateAccountUseCase(
        teams: TeamRepository,
        customers: CustomerAccountRepository,
        activations: AccountActivationRepository,
        clock: Clock,
    ) = ActivateAccountUseCase(teams, customers, activations, clock)

    @Bean
    fun loginCodeHasher(properties: AccountSecurityProperties): LoginCodeHasher =
        HmacLoginCodeHasher(properties.loginCodeKey)

    @Bean
    fun loginAccounts(teams: TeamRepository, customers: CustomerAccountRepository) = LoginAccounts(teams, customers)

    @Bean
    fun requestLoginCodeUseCase(
        accounts: LoginAccounts,
        loginCodes: LoginCodeRepository,
        hasher: LoginCodeHasher,
        limiter: LoginCodeRequestLimiter,
        activationLinks: ActivationLinks,
        events: AccountEvents,
        clock: Clock,
    ) = RequestLoginCodeUseCase(accounts, loginCodes, hasher, limiter, activationLinks, events, clock)

    @Bean
    fun loginCodeRequestLimiter(properties: EmailLoginCodeLimitProperties): LoginCodeRequestLimiter =
        BucketLoginCodeRequestLimiter(properties)

    @Bean
    fun verifyLoginCodeUseCase(
        accounts: LoginAccounts,
        loginCodes: LoginCodeRepository,
        hasher: LoginCodeHasher,
        clock: Clock,
    ) = VerifyLoginCodeUseCase(accounts, loginCodes, hasher, clock)
}
