package com.cateringplatform.config

import com.cateringplatform.TestcontainersConfiguration
import com.cateringplatform.account.domain.TeamMemberStatus
import com.cateringplatform.account.domain.TeamRepository
import com.cateringplatform.account.domain.TeamRole
import com.cateringplatform.shared.email.EmailAddress
import com.cateringplatform.shared.tenant.TenantId
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.context.annotation.Import
import java.util.UUID

@SpringBootTest
@Import(TestcontainersConfiguration::class)
class LocalDevDataSeederTest @Autowired constructor(private val teams: TeamRepository) {

    private val seeder = LocalDevDataSeeder(teams)
    private val tenantId = TenantId(UUID.randomUUID())
    private val ownerEmail = EmailAddress.of("owner@catering.local")

    @Test
    fun `creates a team with an active owner for a tenant without a team`() {
        // when
        val created = seeder.seed(tenantId, ownerEmail)

        // then
        assertThat(created).isTrue()
        assertThat(teams.findByTenantId(tenantId)!!.members).singleElement().satisfies({
            assertThat(it.email).isEqualTo(ownerEmail)
            assertThat(it.role).isEqualTo(TeamRole.OWNER)
            assertThat(it.status).isEqualTo(TeamMemberStatus.ACTIVE)
        })
    }

    @Test
    fun `leaves an existing team untouched`() {
        // given
        seeder.seed(tenantId, ownerEmail)

        // when
        val created = seeder.seed(tenantId, EmailAddress.of("other@catering.local"))

        // then
        assertThat(created).isFalse()
        assertThat(teams.findByTenantId(tenantId)!!.members).extracting("email").containsExactly(ownerEmail)
    }
}
