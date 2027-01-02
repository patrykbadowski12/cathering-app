package com.cateringplatform.web

import com.cateringplatform.TestcontainersConfiguration
import com.cateringplatform.account.application.VerifyLoginCodeUseCase
import com.cateringplatform.account.domain.AccountType
import com.cateringplatform.account.domain.InvalidLoginCodeException
import com.cateringplatform.account.domain.Team
import com.cateringplatform.account.domain.TeamMember
import com.cateringplatform.account.domain.TeamRepository
import com.cateringplatform.account.domain.TeamRole
import com.cateringplatform.shared.email.EmailAddress
import com.cateringplatform.shared.tenant.TenantId
import com.cateringplatform.tenant.TenantProperties
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.context.annotation.Import
import org.springframework.http.HttpHeaders
import org.springframework.http.MediaType
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.ResultActionsDsl
import org.springframework.test.web.servlet.post
import org.springframework.test.web.servlet.request.RequestPostProcessor
import java.util.UUID

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration::class, RecordingMailConfiguration::class)
class PanelLoginCodeApiTest @Autowired constructor(
    private val mockMvc: MockMvc,
    private val teams: TeamRepository,
    private val verifyLoginCode: VerifyLoginCodeUseCase,
    private val mailSender: RecordingMailSender,
    tenantProperties: TenantProperties,
) {
    private val tenantId = TenantId(tenantProperties.default.id)

    @BeforeEach
    fun clearMails() {
        mailSender.sent.clear()
    }

    @Test
    fun `mails a login code to an active member`() {
        // given
        val member = addMember(active = true)

        // when
        requestCode(member.email.value).andExpect { status { isAccepted() } }

        // then
        val mail = mailSender.sent.single()
        assertThat(mail.to).isEqualTo(member.email)
        assertThat(mail.template).isEqualTo("login-code")
        assertThat(mail.variables["code"].toString()).matches("\\d{6}")
        val code = mail.variables["code"].toString()
        assertThat(verifyLoginCode.execute(tenantId, AccountType.TEAM_MEMBER, member.email, code))
            .isEqualTo(member.id.value)
    }

    @Test
    fun `accepts requests for unknown and invited emails without sending a mail`() {
        // given
        val invited = addMember(active = false)

        // when & then
        requestCode("unknown-${UUID.randomUUID()}@example.pl").andExpect { status { isAccepted() } }
        requestCode(invited.email.value).andExpect { status { isAccepted() } }
        assertThat(mailSender.sent).isEmpty()
    }

    @Test
    fun `keeps failed attempts although verification fails`() {
        // given
        val member = addMember(active = true)
        requestCode(member.email.value).andExpect { status { isAccepted() } }
        val code = mailSender.sent.single().variables["code"].toString()
        val wrongCode = if (code == "000000") "111111" else "000000"
        repeat(3) {
            assertThatThrownBy { verifyLoginCode.execute(tenantId, AccountType.TEAM_MEMBER, member.email, wrongCode) }
                .isInstanceOf(InvalidLoginCodeException::class.java)
        }

        // when & then
        assertThatThrownBy { verifyLoginCode.execute(tenantId, AccountType.TEAM_MEMBER, member.email, code) }
            .isInstanceOf(InvalidLoginCodeException::class.java)
    }

    @Test
    fun `rejects a malformed email`() {
        // when & then
        requestCode("not-an-email").andExpect {
            status { isBadRequest() }
            jsonPath("$.errors[0].field") { value("email") }
        }
    }

    @Test
    fun `limits requests per email the same way for known and unknown addresses`() {
        // given
        val member = addMember(active = true)
        val unknown = "unknown-${UUID.randomUUID()}@example.pl"
        requestCode(member.email.value).andExpect { status { isAccepted() } }
        requestCode(unknown).andExpect { status { isAccepted() } }

        // when & then
        listOf(member.email.value, unknown).forEach { email ->
            requestCode(email).andExpect {
                status { isTooManyRequests() }
                header { string(HttpHeaders.RETRY_AFTER, "60") }
                jsonPath("$.status") { value(429) }
            }
        }
        assertThat(mailSender.sent).hasSize(1)
    }

    @Test
    fun `limits requests per ip`() {
        // given
        val ip = fromRandomIp()
        repeat(10) { requestCode("ip-$it-${UUID.randomUUID()}@example.pl", ip).andExpect { status { isAccepted() } } }

        // when & then
        requestCode("ip-last-${UUID.randomUUID()}@example.pl", ip).andExpect {
            status { isTooManyRequests() }
            header { exists(HttpHeaders.RETRY_AFTER) }
        }
    }

    private fun addMember(active: Boolean): TeamMember {
        val team = teams.findByTenantId(tenantId) ?: Team.create(tenantId)
        val member = team.invite(EmailAddress.of("member-${UUID.randomUUID()}@example.pl"), TeamRole.STAFF)
        if (active) {
            team.activate(member.id)
        }
        teams.save(team)
        return member
    }

    private fun requestCode(email: String, ip: RequestPostProcessor = fromRandomIp()): ResultActionsDsl =
        mockMvc.post("/api/v1/admin/auth/login-codes") {
            with(csrf())
            with(ip)
            contentType = MediaType.APPLICATION_JSON
            content = """{"email": "$email"}"""
        }
}
