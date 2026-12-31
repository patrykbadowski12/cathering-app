package com.cateringplatform.account.infrastructure

import com.cateringplatform.account.JpaAuditingTestConfiguration
import com.cateringplatform.account.TestcontainersConfiguration
import com.cateringplatform.account.domain.AccountActivation
import com.cateringplatform.account.domain.AccountType
import com.cateringplatform.account.domain.ActivationToken
import com.cateringplatform.shared.tenant.TenantId
import jakarta.persistence.EntityManager
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest
import org.springframework.context.annotation.Import
import java.time.Instant
import java.time.temporal.ChronoUnit
import java.util.UUID

@DataJpaTest
@Import(AccountActivationRepositoryImpl::class, TestcontainersConfiguration::class, JpaAuditingTestConfiguration::class)
class AccountActivationRepositoryImplTest @Autowired constructor(
    private val repository: AccountActivationRepositoryImpl,
    private val entityManager: EntityManager,
) {
    private val tenantId = TenantId(UUID.randomUUID())
    private val accountId = UUID.randomUUID()
    private val now = Instant.now().truncatedTo(ChronoUnit.MICROS)

    private fun issue(token: ActivationToken = ActivationToken.generate()) =
        AccountActivation.issue(tenantId, AccountType.TEAM_MEMBER, accountId, token, now)

    private fun flushAndClear() {
        entityManager.flush()
        entityManager.clear()
    }

    @Test
    fun `finds an activation by token hash within the tenant`() {
        // given
        val token = ActivationToken.generate()
        val activation = repository.save(issue(token))
        flushAndClear()

        // when
        val found = repository.findByTokenHash(tenantId, ActivationToken.hashOf(token.value))
        val otherTenant = repository.findByTokenHash(TenantId(UUID.randomUUID()), ActivationToken.hashOf(token.value))

        // then
        assertThat(found).isNotNull
        assertThat(found!!.id).isEqualTo(activation.id)
        assertThat(found.expiresAt).isEqualTo(activation.expiresAt)
        assertThat(found.usedAt).isNull()
        assertThat(otherTenant).isNull()
    }

    @Test
    fun `saves usage and lists only pending activations of the account`() {
        // given
        val used = repository.save(issue())
        val revoked = repository.save(issue())
        val pending = repository.save(issue())
        used.use(now.plusSeconds(10))
        revoked.revoke(now.plusSeconds(10))
        repository.save(used)
        repository.save(revoked)
        flushAndClear()

        // when
        val result = repository.findPendingByAccount(tenantId, AccountType.TEAM_MEMBER, accountId)

        // then
        assertThat(result).extracting("id").containsExactly(pending.id)
    }
}
