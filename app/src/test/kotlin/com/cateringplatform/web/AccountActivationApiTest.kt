package com.cateringplatform.web

import com.cateringplatform.TestcontainersConfiguration
import com.cateringplatform.account.application.IssueTeamMemberActivationUseCase
import com.cateringplatform.account.domain.Team
import com.cateringplatform.account.domain.TeamMember
import com.cateringplatform.account.domain.TeamMemberStatus
import com.cateringplatform.account.domain.TeamRepository
import com.cateringplatform.account.domain.TeamRole
import com.cateringplatform.notification.application.MailSender
import com.cateringplatform.notification.application.OutgoingMail
import com.cateringplatform.shared.email.EmailAddress
import com.cateringplatform.shared.tenant.TenantId
import com.cateringplatform.tenant.TenantProperties
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.test.context.TestConfiguration
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Import
import org.springframework.context.annotation.Primary
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.ResultActionsDsl
import org.springframework.test.web.servlet.post
import org.springframework.transaction.support.TransactionTemplate
import java.util.UUID

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration::class, AccountActivationApiTest.RecordingMailConfiguration::class)
class AccountActivationApiTest @Autowired constructor(
    private val mockMvc: MockMvc,
    private val teams: TeamRepository,
    private val issueActivation: IssueTeamMemberActivationUseCase,
    private val transactionTemplate: TransactionTemplate,
    private val mailSender: RecordingMailSender,
    tenantProperties: TenantProperties,
) {
    private val tenantId = TenantId(tenantProperties.default.id)

    @BeforeEach
    fun clearMails() {
        mailSender.sent.clear()
    }

    @Test
    fun `sends an activation mail whose link activates the invited member once`() {
        // given
        val member = inviteMember()

        // when
        issueActivation.execute(tenantId, member.id)
        val mail = mailSender.sent.single()
        val token = mail.variables.getValue("activationUrl").toString().substringAfter("token=")

        // then
        assertThat(mail.to).isEqualTo(member.email)
        assertThat(mail.template).isEqualTo("account-activation")
        assertThat(mail.variables["activationUrl"].toString()).startsWith("http://localhost:5173/aktywacja?token=")
        activate(token).andExpect { status { isNoContent() } }
        assertThat(teams.findByTenantId(tenantId)!!.member(member.id).status).isEqualTo(TeamMemberStatus.ACTIVE)
        activate(token).andExpect {
            status { isBadRequest() }
            jsonPath("$.errors[0].field") { value("token") }
        }
    }

    @Test
    fun `does not send the mail when the transaction rolls back`() {
        // given
        val member = inviteMember()

        // when
        transactionTemplate.executeWithoutResult { status ->
            issueActivation.execute(tenantId, member.id)
            status.setRollbackOnly()
        }

        // then
        assertThat(mailSender.sent).isEmpty()
    }

    @Test
    fun `rejects an unknown token`() {
        // when & then
        activate("unknown-token").andExpect {
            status { isBadRequest() }
            jsonPath("$.errors[0].field") { value("token") }
        }
    }

    private fun inviteMember(): TeamMember {
        val team = teams.findByTenantId(tenantId) ?: Team.create(tenantId)
        val member = team.invite(EmailAddress.of("member-${UUID.randomUUID()}@example.pl"), TeamRole.STAFF)
        teams.save(team)
        return member
    }

    private fun activate(token: String): ResultActionsDsl = mockMvc.post("/api/v1/shop/account-activations") {
        contentType = MediaType.APPLICATION_JSON
        content = """{"token": "$token"}"""
    }

    class RecordingMailSender : MailSender {
        val sent = mutableListOf<OutgoingMail>()

        override fun send(mail: OutgoingMail) {
            sent.add(mail)
        }
    }

    @TestConfiguration(proxyBeanMethods = false)
    class RecordingMailConfiguration {
        @Bean
        @Primary
        fun recordingMailSender() = RecordingMailSender()
    }
}
