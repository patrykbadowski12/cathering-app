package com.cateringplatform.account.application

import com.cateringplatform.account.domain.AccountActivation
import com.cateringplatform.account.domain.AccountActivationRepository
import com.cateringplatform.account.domain.AccountType
import com.cateringplatform.account.domain.ActivationLinkIssued
import com.cateringplatform.account.domain.ActivationToken
import com.cateringplatform.account.domain.CustomerAccountId
import com.cateringplatform.account.domain.CustomerAccountRepository
import com.cateringplatform.account.domain.CustomerAccountStatus
import com.cateringplatform.account.domain.InvalidActivationTokenException
import com.cateringplatform.account.domain.InvalidCustomerAccountException
import com.cateringplatform.account.domain.InvalidTeamException
import com.cateringplatform.account.domain.TeamMemberId
import com.cateringplatform.account.domain.TeamMemberStatus
import com.cateringplatform.account.domain.TeamRepository
import com.cateringplatform.shared.email.EmailAddress
import com.cateringplatform.shared.tenant.TenantId
import org.springframework.transaction.annotation.Transactional
import java.time.Clock
import java.util.UUID

class TeamNotFoundException(tenantId: TenantId) : RuntimeException("Team of tenant ${tenantId.value} not found")

class ActivationLinks(
    private val activations: AccountActivationRepository,
    private val events: AccountEvents,
    private val clock: Clock,
) {
    fun issue(tenantId: TenantId, accountType: AccountType, accountId: UUID, email: EmailAddress) {
        val now = clock.instant()
        activations.findPendingByAccount(tenantId, accountType, accountId).forEach {
            it.revoke(now)
            activations.save(it)
        }
        val token = ActivationToken.generate()
        val activation = activations.save(AccountActivation.issue(tenantId, accountType, accountId, token, now))
        events.publish(ActivationLinkIssued(tenantId, accountType, email, token, activation.expiresAt))
    }
}

@Transactional
class IssueTeamMemberActivationUseCase(
    private val teams: TeamRepository,
    private val activationLinks: ActivationLinks,
) {
    fun execute(tenantId: TenantId, memberId: TeamMemberId) {
        val member = (teams.findByTenantId(tenantId) ?: throw TeamNotFoundException(tenantId)).member(memberId)
        if (member.status != TeamMemberStatus.INVITED) {
            throw InvalidTeamException("status", "Only an invited team member can receive an activation link")
        }
        activationLinks.issue(tenantId, AccountType.TEAM_MEMBER, memberId.value, member.email)
    }
}

@Transactional
class IssueCustomerActivationUseCase(
    private val customers: CustomerAccountRepository,
    private val activationLinks: ActivationLinks,
) {
    fun execute(tenantId: TenantId, accountId: CustomerAccountId) {
        val account = customers.findById(tenantId, accountId) ?: throw CustomerAccountNotFoundException(accountId)
        if (account.status != CustomerAccountStatus.INACTIVE) {
            throw InvalidCustomerAccountException(
                "status",
                "Only an inactive customer account can receive an activation link",
            )
        }
        activationLinks.issue(tenantId, AccountType.CUSTOMER, accountId.value, account.email)
    }
}

@Transactional
class ActivateAccountUseCase(
    private val teams: TeamRepository,
    private val customers: CustomerAccountRepository,
    private val activations: AccountActivationRepository,
    private val clock: Clock,
) {
    fun execute(tenantId: TenantId, rawToken: String) {
        val activation = activations.findByTokenHash(tenantId, ActivationToken.hashOf(rawToken))
            ?: throw InvalidActivationTokenException()
        activation.use(clock.instant())
        when (activation.accountType) {
            AccountType.TEAM_MEMBER -> activateTeamMember(tenantId, TeamMemberId(activation.accountId))
            AccountType.CUSTOMER -> activateCustomer(tenantId, CustomerAccountId(activation.accountId))
        }
        activations.save(activation)
    }

    private fun activateTeamMember(tenantId: TenantId, memberId: TeamMemberId) {
        val team = teams.findByTenantId(tenantId) ?: throw TeamNotFoundException(tenantId)
        if (team.member(memberId).status != TeamMemberStatus.INVITED) {
            throw InvalidActivationTokenException()
        }
        team.activate(memberId)
        teams.save(team)
    }

    private fun activateCustomer(tenantId: TenantId, accountId: CustomerAccountId) {
        val account = customers.findById(tenantId, accountId) ?: throw InvalidActivationTokenException()
        if (account.status != CustomerAccountStatus.INACTIVE) {
            throw InvalidActivationTokenException()
        }
        account.activate()
        customers.save(account)
    }
}
