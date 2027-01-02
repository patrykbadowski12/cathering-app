package com.cateringplatform.account.application

import com.cateringplatform.account.domain.AccountType
import com.cateringplatform.account.domain.AccountType.CUSTOMER
import com.cateringplatform.account.domain.AccountType.TEAM_MEMBER
import com.cateringplatform.account.domain.CustomerAccount
import com.cateringplatform.account.domain.CustomerAccountId
import com.cateringplatform.account.domain.CustomerAccountRepository
import com.cateringplatform.account.domain.CustomerAccountStatus
import com.cateringplatform.account.domain.TeamMember
import com.cateringplatform.account.domain.TeamMemberStatus
import com.cateringplatform.account.domain.TeamRepository
import com.cateringplatform.account.domain.TeamRole
import com.cateringplatform.shared.email.EmailAddress
import com.cateringplatform.shared.tenant.TenantId
import org.springframework.transaction.annotation.Transactional
import java.util.UUID

enum class LoginAccountStatus {
    ACTIVE,
    AWAITING_ACTIVATION,
    UNAVAILABLE,
}

data class LoginAccount(
    val accountType: AccountType,
    val accountId: UUID,
    val email: EmailAddress,
    val status: LoginAccountStatus,
    val teamRole: TeamRole?,
    val fullName: String?,
) {
    override fun toString(): String = "LoginAccount(accountType=$accountType, accountId=$accountId, status=$status)"
}

@Transactional(readOnly = true)
class LoginAccounts(
    private val teams: TeamRepository,
    private val customers: CustomerAccountRepository,
) {
    fun find(tenantId: TenantId, accountType: AccountType, email: EmailAddress): LoginAccount? = when (accountType) {
        TEAM_MEMBER -> teams.findByTenantId(tenantId)?.memberByEmail(email)?.toLoginAccount()
        CUSTOMER -> customers.findByEmail(tenantId, email)?.toLoginAccount()
    }

    fun findActive(tenantId: TenantId, accountType: AccountType, accountId: UUID): LoginAccount? {
        val account = when (accountType) {
            TEAM_MEMBER -> teams.findByTenantId(tenantId)?.members?.find { it.id.value == accountId }?.toLoginAccount()
            CUSTOMER -> customers.findById(tenantId, CustomerAccountId(accountId))?.toLoginAccount()
        }
        return account?.takeIf { it.status == LoginAccountStatus.ACTIVE }
    }

    private fun TeamMember.toLoginAccount() = LoginAccount(
        accountType = TEAM_MEMBER,
        accountId = id.value,
        email = email,
        status = if (status == TeamMemberStatus.ACTIVE) LoginAccountStatus.ACTIVE else LoginAccountStatus.UNAVAILABLE,
        teamRole = role,
        fullName = null,
    )

    private fun CustomerAccount.toLoginAccount() = LoginAccount(
        accountType = CUSTOMER,
        accountId = id.value,
        email = email,
        status = when (status) {
            CustomerAccountStatus.ACTIVE -> LoginAccountStatus.ACTIVE
            CustomerAccountStatus.INACTIVE -> LoginAccountStatus.AWAITING_ACTIVATION
        },
        teamRole = null,
        fullName = fullName,
    )
}
