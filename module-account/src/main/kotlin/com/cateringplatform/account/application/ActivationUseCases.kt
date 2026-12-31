package com.cateringplatform.account.application

import com.cateringplatform.account.domain.AccountActivation
import com.cateringplatform.account.domain.AccountActivationRepository
import com.cateringplatform.account.domain.AccountType
import com.cateringplatform.account.domain.ActivationLinkIssued
import com.cateringplatform.account.domain.ActivationToken
import com.cateringplatform.account.domain.InvalidActivationTokenException
import com.cateringplatform.account.domain.InvalidTeamException
import com.cateringplatform.account.domain.TeamMemberId
import com.cateringplatform.account.domain.TeamMemberStatus
import com.cateringplatform.account.domain.TeamRepository
import com.cateringplatform.shared.tenant.TenantId
import org.springframework.transaction.annotation.Transactional
import java.time.Clock

class TeamNotFoundException(tenantId: TenantId) : RuntimeException("Team of tenant ${tenantId.value} not found")

@Transactional
class IssueTeamMemberActivationUseCase(
    private val teams: TeamRepository,
    private val activations: AccountActivationRepository,
    private val events: AccountEvents,
    private val clock: Clock,
) {
    fun execute(tenantId: TenantId, memberId: TeamMemberId) {
        val member = (teams.findByTenantId(tenantId) ?: throw TeamNotFoundException(tenantId)).member(memberId)
        if (member.status != TeamMemberStatus.INVITED) {
            throw InvalidTeamException("status", "Only an invited team member can receive an activation link")
        }
        val now = clock.instant()
        activations.findPendingByAccount(tenantId, AccountType.TEAM_MEMBER, memberId.value).forEach {
            it.revoke(now)
            activations.save(it)
        }
        val token = ActivationToken.generate()
        val activation = activations.save(
            AccountActivation.issue(tenantId, AccountType.TEAM_MEMBER, memberId.value, token, now),
        )
        events.publish(
            ActivationLinkIssued(tenantId, AccountType.TEAM_MEMBER, member.email, token, activation.expiresAt),
        )
    }
}

@Transactional
class ActivateAccountUseCase(
    private val teams: TeamRepository,
    private val activations: AccountActivationRepository,
    private val clock: Clock,
) {
    fun execute(tenantId: TenantId, rawToken: String) {
        val activation = activations.findByTokenHash(tenantId, ActivationToken.hashOf(rawToken))
            ?: throw InvalidActivationTokenException()
        activation.use(clock.instant())
        when (activation.accountType) {
            AccountType.TEAM_MEMBER -> {
                val team = teams.findByTenantId(tenantId) ?: throw TeamNotFoundException(tenantId)
                val memberId = TeamMemberId(activation.accountId)
                if (team.member(memberId).status != TeamMemberStatus.INVITED) {
                    throw InvalidActivationTokenException()
                }
                team.activate(memberId)
                teams.save(team)
            }
        }
        activations.save(activation)
    }
}
