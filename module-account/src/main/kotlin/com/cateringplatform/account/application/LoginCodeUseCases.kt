package com.cateringplatform.account.application

import com.cateringplatform.account.domain.AccountType
import com.cateringplatform.account.domain.InvalidLoginCodeException
import com.cateringplatform.account.domain.LoginCode
import com.cateringplatform.account.domain.LoginCodeIssued
import com.cateringplatform.account.domain.LoginCodeRepository
import com.cateringplatform.account.domain.TeamMember
import com.cateringplatform.account.domain.TeamMemberId
import com.cateringplatform.account.domain.TeamMemberStatus
import com.cateringplatform.account.domain.TeamRepository
import com.cateringplatform.shared.email.EmailAddress
import com.cateringplatform.shared.tenant.TenantId
import org.springframework.transaction.annotation.Transactional
import java.time.Clock

private fun TeamRepository.activeMember(tenantId: TenantId, email: EmailAddress): TeamMember? =
    findByTenantId(tenantId)?.memberByEmail(email)?.takeIf { it.status == TeamMemberStatus.ACTIVE }

@Transactional
class RequestTeamMemberLoginCodeUseCase(
    private val teams: TeamRepository,
    private val loginCodes: LoginCodeRepository,
    private val hasher: LoginCodeHasher,
    private val limiter: LoginCodeRequestLimiter,
    private val events: AccountEvents,
    private val clock: Clock,
) {
    fun execute(tenantId: TenantId, email: EmailAddress) {
        limiter.tryAcquire(tenantId, email)?.let { throw LoginCodeRateLimitExceededException(it) }
        val member = teams.activeMember(tenantId, email) ?: return
        val now = clock.instant()
        loginCodes.findLatestByAccount(tenantId, AccountType.TEAM_MEMBER, member.id.value)?.let {
            it.revoke(now)
            loginCodes.save(it)
        }
        val code = LoginCode.generateCode()
        val loginCode = loginCodes.save(
            LoginCode.issue(tenantId, AccountType.TEAM_MEMBER, member.id.value, hasher.hash(code), now),
        )
        events.publish(LoginCodeIssued(tenantId, AccountType.TEAM_MEMBER, member.email, code, loginCode.expiresAt))
    }
}

@Transactional(noRollbackFor = [InvalidLoginCodeException::class])
class VerifyTeamMemberLoginCodeUseCase(
    private val teams: TeamRepository,
    private val loginCodes: LoginCodeRepository,
    private val hasher: LoginCodeHasher,
    private val clock: Clock,
) {
    fun execute(tenantId: TenantId, email: EmailAddress, code: String): TeamMemberId {
        val member = teams.activeMember(tenantId, email) ?: throw InvalidLoginCodeException()
        val loginCode = loginCodes.findLatestByAccount(tenantId, AccountType.TEAM_MEMBER, member.id.value)
            ?: throw InvalidLoginCodeException()
        val verified = loginCode.verify(hasher.hash(code), clock.instant())
        loginCodes.save(loginCode)
        if (!verified) {
            throw InvalidLoginCodeException()
        }
        return member.id
    }
}
