package com.cateringplatform.account.infrastructure

import com.cateringplatform.account.JpaAuditingTestConfiguration
import com.cateringplatform.account.TestcontainersConfiguration
import com.cateringplatform.account.domain.AccountType
import com.cateringplatform.account.domain.LoginCode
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
@Import(LoginCodeRepositoryImpl::class, TestcontainersConfiguration::class, JpaAuditingTestConfiguration::class)
class LoginCodeRepositoryImplTest @Autowired constructor(
    private val repository: LoginCodeRepositoryImpl,
    private val entityManager: EntityManager,
) {
    private val tenantId = TenantId(UUID.randomUUID())
    private val accountId = UUID.randomUUID()
    private val now = Instant.now().truncatedTo(ChronoUnit.MICROS)

    private fun issue(at: Instant, account: UUID = accountId) =
        LoginCode.issue(tenantId, AccountType.TEAM_MEMBER, account, "hash-${UUID.randomUUID()}", at)

    @Test
    fun `finds the latest code of the account and saves failed attempts`() {
        // given
        repository.save(issue(now))
        val latest = repository.save(issue(now.plusSeconds(60)))
        repository.save(issue(now.plusSeconds(120), account = UUID.randomUUID()))
        latest.verify("wrong", now.plusSeconds(70))
        repository.save(latest)
        entityManager.flush()
        entityManager.clear()

        // when
        val result = repository.findLatestByAccount(tenantId, AccountType.TEAM_MEMBER, accountId)

        // then
        assertThat(result).isNotNull
        assertThat(result!!.id).isEqualTo(latest.id)
        assertThat(result.failedAttempts).isEqualTo(1)
        assertThat(result.issuedAt).isEqualTo(now.plusSeconds(60))
    }

    @Test
    fun `returns null for an account without codes`() {
        // when
        val result = repository.findLatestByAccount(tenantId, AccountType.TEAM_MEMBER, UUID.randomUUID())

        // then
        assertThat(result).isNull()
    }
}
