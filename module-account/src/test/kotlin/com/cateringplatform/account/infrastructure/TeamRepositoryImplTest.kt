package com.cateringplatform.account.infrastructure

import com.cateringplatform.account.JpaAuditingTestConfiguration
import com.cateringplatform.account.TestcontainersConfiguration
import com.cateringplatform.account.application.TeamConcurrentlyModifiedException
import com.cateringplatform.account.domain.Team
import com.cateringplatform.account.domain.TeamMemberStatus
import com.cateringplatform.account.domain.TeamRole
import com.cateringplatform.shared.email.EmailAddress
import com.cateringplatform.shared.tenant.TenantId
import jakarta.persistence.EntityManager
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest
import org.springframework.context.annotation.Import
import org.springframework.dao.DataIntegrityViolationException
import java.util.UUID

@DataJpaTest
@Import(TeamRepositoryImpl::class, TestcontainersConfiguration::class, JpaAuditingTestConfiguration::class)
class TeamRepositoryImplTest @Autowired constructor(
    private val repository: TeamRepositoryImpl,
    private val entityManager: EntityManager,
) {
    private val tenantId = TenantId(UUID.randomUUID())

    private fun flushAndClear() {
        entityManager.flush()
        entityManager.clear()
    }

    @Test
    fun `saves a team with members and reads it back by tenant`() {
        // given
        val team = Team.create(tenantId)
        val owner = team.invite(EmailAddress.of("owner@example.pl"), TeamRole.OWNER)

        // when
        repository.save(team)
        flushAndClear()
        val result = repository.findByTenantId(tenantId)

        // then
        assertThat(result).isNotNull
        assertThat(result!!.id).isEqualTo(team.id)
        assertThat(result.version).isZero()
        assertThat(result.members).singleElement().satisfies({
            assertThat(it.id).isEqualTo(owner.id)
            assertThat(it.email).isEqualTo(EmailAddress.of("owner@example.pl"))
            assertThat(it.role).isEqualTo(TeamRole.OWNER)
            assertThat(it.status).isEqualTo(TeamMemberStatus.INVITED)
        })
    }

    @Test
    fun `returns null for a tenant without a team`() {
        // when
        val result = repository.findByTenantId(TenantId(UUID.randomUUID()))

        // then
        assertThat(result).isNull()
    }

    @Test
    fun `saves changed and new members and increments the version`() {
        // given
        val team = Team.create(tenantId)
        val owner = team.invite(EmailAddress.of("owner@example.pl"), TeamRole.OWNER)
        repository.save(team)
        flushAndClear()
        val loaded = repository.findByTenantId(tenantId)!!
        loaded.activate(owner.id)
        val staff = loaded.invite(EmailAddress.of("staff@example.pl"), TeamRole.STAFF)

        // when
        val saved = repository.save(loaded)
        flushAndClear()
        val result = repository.findByTenantId(tenantId)!!

        // then
        assertThat(saved.version).isEqualTo(1)
        assertThat(result.version).isEqualTo(1)
        assertThat(result.member(owner.id).status).isEqualTo(TeamMemberStatus.ACTIVE)
        assertThat(result.member(staff.id).status).isEqualTo(TeamMemberStatus.INVITED)
    }

    @Test
    fun `rejects saving a team read before another change was saved`() {
        // given
        val team = Team.create(tenantId)
        team.invite(EmailAddress.of("owner@example.pl"), TeamRole.OWNER)
        repository.save(team)
        flushAndClear()
        val first = repository.findByTenantId(tenantId)!!
        val second = repository.findByTenantId(tenantId)!!
        first.invite(EmailAddress.of("first@example.pl"), TeamRole.STAFF)
        second.invite(EmailAddress.of("second@example.pl"), TeamRole.STAFF)
        repository.save(first)
        flushAndClear()

        // when & then
        assertThatThrownBy { repository.save(second) }
            .isInstanceOf(TeamConcurrentlyModifiedException::class.java)
    }

    @Test
    fun `allows only one team per tenant`() {
        // given
        repository.save(Team.create(tenantId))
        flushAndClear()

        // when & then
        assertThatThrownBy { repository.save(Team.create(tenantId)) }
            .isInstanceOf(DataIntegrityViolationException::class.java)
    }
}
