package com.cateringplatform.account.domain

import com.cateringplatform.shared.id.Ids
import com.cateringplatform.shared.tenant.TenantId
import java.security.MessageDigest
import java.security.SecureRandom
import java.time.Duration
import java.time.Instant
import java.util.UUID

data class LoginCodeId(val value: UUID)

class LoginCode internal constructor(
    val id: LoginCodeId,
    val tenantId: TenantId,
    val accountType: AccountType,
    val accountId: UUID,
    val codeHash: String,
    val issuedAt: Instant,
    val expiresAt: Instant,
    failedAttempts: Int,
    usedAt: Instant?,
    revokedAt: Instant?,
) {
    var failedAttempts: Int = failedAttempts
        private set
    var usedAt: Instant? = usedAt
        private set
    var revokedAt: Instant? = revokedAt
        private set

    fun isUsable(now: Instant): Boolean =
        usedAt == null && revokedAt == null && failedAttempts < MAX_ATTEMPTS && now.isBefore(expiresAt)

    fun allowsNewCode(now: Instant): Boolean = !now.isBefore(issuedAt.plus(RESEND_INTERVAL))

    fun verify(candidateHash: String, now: Instant): Boolean {
        if (!isUsable(now)) {
            return false
        }
        if (!MessageDigest.isEqual(candidateHash.toByteArray(), codeHash.toByteArray())) {
            failedAttempts++
            return false
        }
        usedAt = now
        return true
    }

    fun revoke(now: Instant) {
        if (usedAt == null && revokedAt == null) {
            revokedAt = now
        }
    }

    companion object {
        const val CODE_LENGTH = 6
        const val MAX_ATTEMPTS = 3
        val VALIDITY: Duration = Duration.ofMinutes(10)
        val RESEND_INTERVAL: Duration = Duration.ofMinutes(1)
        private val random = SecureRandom()

        fun generateCode(): String = (1..CODE_LENGTH).joinToString("") { random.nextInt(10).toString() }

        fun issue(tenantId: TenantId, accountType: AccountType, accountId: UUID, codeHash: String, now: Instant) =
            LoginCode(
                id = LoginCodeId(Ids.uuidV7()),
                tenantId = tenantId,
                accountType = accountType,
                accountId = accountId,
                codeHash = codeHash,
                issuedAt = now,
                expiresAt = now.plus(VALIDITY),
                failedAttempts = 0,
                usedAt = null,
                revokedAt = null,
            )
    }
}
