package com.cateringplatform.account.application

import com.cateringplatform.account.domain.AccountType
import com.cateringplatform.account.domain.LoginCode
import com.cateringplatform.account.domain.LoginCodeId
import com.cateringplatform.account.domain.LoginCodeRepository
import com.cateringplatform.shared.tenant.TenantId
import java.util.UUID

class InMemoryLoginCodeRepository : LoginCodeRepository {

    private val codes = LinkedHashMap<LoginCodeId, LoginCode>()

    val all: List<LoginCode>
        get() = codes.values.toList()

    override fun save(loginCode: LoginCode): LoginCode {
        codes[loginCode.id] = loginCode
        return loginCode
    }

    override fun findLatestByAccount(tenantId: TenantId, accountType: AccountType, accountId: UUID): LoginCode? =
        codes.values
            .filter { it.tenantId == tenantId && it.accountType == accountType && it.accountId == accountId }
            .maxByOrNull { it.issuedAt }
}
