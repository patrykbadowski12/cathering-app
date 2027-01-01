package com.cateringplatform.config

import com.cateringplatform.account.domain.Team
import com.cateringplatform.account.domain.TeamRepository
import com.cateringplatform.account.domain.TeamRole
import com.cateringplatform.shared.email.EmailAddress
import com.cateringplatform.shared.tenant.TenantId
import com.cateringplatform.tenant.TenantProperties
import org.slf4j.LoggerFactory
import org.springframework.boot.ApplicationArguments
import org.springframework.boot.ApplicationRunner
import org.springframework.boot.context.properties.ConfigurationProperties
import org.springframework.context.annotation.Profile
import org.springframework.stereotype.Component

@ConfigurationProperties(prefix = "catering.dev")
data class LocalDevProperties(val ownerEmail: String = "owner@catering.local")

class LocalDevDataSeeder(private val teams: TeamRepository) {

    fun seed(tenantId: TenantId, ownerEmail: EmailAddress): Boolean {
        if (teams.findByTenantId(tenantId) != null) {
            return false
        }
        val team = Team.create(tenantId)
        val owner = team.invite(ownerEmail, TeamRole.OWNER)
        team.activate(owner.id)
        teams.save(team)
        return true
    }
}

@Component
@Profile("local")
class LocalDevDataRunner(
    teams: TeamRepository,
    private val tenantProperties: TenantProperties,
    private val devProperties: LocalDevProperties,
) : ApplicationRunner {

    private val seeder = LocalDevDataSeeder(teams)

    override fun run(args: ApplicationArguments) {
        val created = seeder.seed(TenantId(tenantProperties.default.id), EmailAddress.of(devProperties.ownerEmail))
        if (created) {
            logger.info("Created a local team with an active owner for the default tenant")
        }
    }

    private companion object {
        val logger = LoggerFactory.getLogger(LocalDevDataRunner::class.java)
    }
}
