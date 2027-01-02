package com.cateringplatform.account.domain

import com.cateringplatform.shared.id.Ids
import com.cateringplatform.shared.tenant.TenantId
import java.time.Duration
import java.time.Instant
import java.util.UUID

enum class AccountType {
    TEAM_MEMBER,
    CUSTOMER,
}

data class AccountActivationId(val value: UUID)

class AccountActivation internal constructor(
    val id: AccountActivationId,
    val tenantId: TenantId,
    val accountType: AccountType,
    val accountId: UUID,
    val tokenHash: String,
    val expiresAt: Instant,
    usedAt: Instant?,
    revokedAt: Instant?,
) {
    var usedAt: Instant? = usedAt
        private set
    var revokedAt: Instant? = revokedAt
        private set

    fun isUsable(now: Instant): Boolean = usedAt == null && revokedAt == null && now.isBefore(expiresAt)

    fun use(now: Instant) {
        if (!isUsable(now)) {
            throw InvalidActivationTokenException()
        }
        usedAt = now
    }

    fun revoke(now: Instant) {
        if (usedAt == null && revokedAt == null) {
            revokedAt = now
        }
    }

    companion object {
        val VALIDITY: Duration = Duration.ofHours(48)

        fun issue(
            tenantId: TenantId,
            accountType: AccountType,
            accountId: UUID,
            token: ActivationToken,
            now: Instant,
        ) = AccountActivation(
            id = AccountActivationId(Ids.uuidV7()),
            tenantId = tenantId,
            accountType = accountType,
            accountId = accountId,
            tokenHash = token.hash,
            expiresAt = now.plus(VALIDITY),
            usedAt = null,
            revokedAt = null,
        )
    }
}
