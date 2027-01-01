package com.cateringplatform.account.domain

import com.cateringplatform.shared.email.EmailAddress
import com.cateringplatform.shared.tenant.TenantId
import java.time.Instant

class LoginCodeIssued(
    val tenantId: TenantId,
    val accountType: AccountType,
    val email: EmailAddress,
    val code: String,
    val expiresAt: Instant,
) {
    override fun toString(): String =
        "LoginCodeIssued(tenantId=$tenantId, accountType=$accountType, expiresAt=$expiresAt)"
}
