package com.cateringplatform.account.application

import com.cateringplatform.account.domain.AccountType
import com.cateringplatform.account.domain.InvalidLoginCodeException
import com.cateringplatform.account.domain.LoginCode
import com.cateringplatform.account.domain.LoginCodeIssued
import com.cateringplatform.account.domain.LoginCodeRepository
import com.cateringplatform.shared.email.EmailAddress
import com.cateringplatform.shared.tenant.TenantId
import org.springframework.transaction.annotation.Transactional
import java.time.Clock
import java.util.UUID

@Transactional
class RequestLoginCodeUseCase(
    private val accounts: LoginAccounts,
    private val loginCodes: LoginCodeRepository,
    private val hasher: LoginCodeHasher,
    private val limiter: LoginCodeRequestLimiter,
    private val activationLinks: ActivationLinks,
    private val events: AccountEvents,
    private val clock: Clock,
) {
    fun execute(tenantId: TenantId, accountType: AccountType, email: EmailAddress) {
        limiter.tryAcquire(tenantId, email)?.let { throw LoginCodeRateLimitExceededException(it) }
        val account = accounts.find(tenantId, accountType, email) ?: return
        when (account.status) {
            LoginAccountStatus.ACTIVE -> issueCode(tenantId, account)

            LoginAccountStatus.AWAITING_ACTIVATION ->
                activationLinks.issue(tenantId, accountType, account.accountId, account.email)

            LoginAccountStatus.UNAVAILABLE -> Unit
        }
    }

    private fun issueCode(tenantId: TenantId, account: LoginAccount) {
        val now = clock.instant()
        loginCodes.findLatestByAccount(tenantId, account.accountType, account.accountId)?.let {
            it.revoke(now)
            loginCodes.save(it)
        }
        val code = LoginCode.generateCode()
        val loginCode = loginCodes.save(
            LoginCode.issue(tenantId, account.accountType, account.accountId, hasher.hash(code), now),
        )
        events.publish(LoginCodeIssued(tenantId, account.accountType, account.email, code, loginCode.expiresAt))
    }
}

@Transactional(noRollbackFor = [InvalidLoginCodeException::class])
class VerifyLoginCodeUseCase(
    private val accounts: LoginAccounts,
    private val loginCodes: LoginCodeRepository,
    private val hasher: LoginCodeHasher,
    private val clock: Clock,
) {
    fun execute(tenantId: TenantId, accountType: AccountType, email: EmailAddress, code: String): UUID {
        val account = accounts.find(tenantId, accountType, email)
            ?.takeIf { it.status == LoginAccountStatus.ACTIVE }
            ?: throw InvalidLoginCodeException()
        val loginCode = loginCodes.findLatestByAccount(tenantId, accountType, account.accountId)
            ?: throw InvalidLoginCodeException()
        val verified = loginCode.verify(hasher.hash(code), clock.instant())
        loginCodes.save(loginCode)
        if (!verified) {
            throw InvalidLoginCodeException()
        }
        return account.accountId
    }
}
