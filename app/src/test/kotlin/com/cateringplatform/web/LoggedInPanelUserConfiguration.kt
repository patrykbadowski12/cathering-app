package com.cateringplatform.web

import com.cateringplatform.account.domain.Team
import com.cateringplatform.account.domain.TeamMember
import com.cateringplatform.account.domain.TeamRepository
import com.cateringplatform.account.domain.TeamRole
import com.cateringplatform.account.web.security.teamMemberAuthentication
import com.cateringplatform.shared.email.EmailAddress
import com.cateringplatform.shared.tenant.TenantId
import com.cateringplatform.tenant.TenantProperties
import org.springframework.boot.test.context.TestConfiguration
import org.springframework.boot.webmvc.test.autoconfigure.MockMvcBuilderCustomizer
import org.springframework.context.annotation.Bean
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders
import org.springframework.test.web.servlet.request.RequestPostProcessor
import java.util.UUID

@TestConfiguration(proxyBeanMethods = false)
class LoggedInPanelUserConfiguration {

    @Bean
    fun loggedInPanelUser(teams: TeamRepository, tenantProperties: TenantProperties): MockMvcBuilderCustomizer {
        val tenantId = TenantId(tenantProperties.default.id)
        val owner by lazy { activeOwner(teams, tenantId) }
        val loggedIn = RequestPostProcessor { request ->
            authentication(
                teamMemberAuthentication(tenantId, owner),
            ).postProcessRequest(csrf().postProcessRequest(request))
        }
        return MockMvcBuilderCustomizer { builder ->
            builder.defaultRequest(MockMvcRequestBuilders.get("/").with(loggedIn))
        }
    }

    private fun activeOwner(teams: TeamRepository, tenantId: TenantId): TeamMember {
        val team = teams.findByTenantId(tenantId) ?: Team.create(tenantId)
        val owner = team.invite(EmailAddress.of("test-owner-${UUID.randomUUID()}@example.pl"), TeamRole.OWNER)
        team.activate(owner.id)
        teams.save(team)
        return owner
    }
}
