package com.cateringplatform.web

import com.cateringplatform.TestcontainersConfiguration
import com.cateringplatform.account.domain.Team
import com.cateringplatform.account.domain.TeamMember
import com.cateringplatform.account.domain.TeamRepository
import com.cateringplatform.account.domain.TeamRole
import com.cateringplatform.account.web.security.teamMemberAuthentication
import com.cateringplatform.shared.email.EmailAddress
import com.cateringplatform.shared.tenant.TenantId
import com.cateringplatform.tenant.TenantProperties
import jakarta.servlet.http.Cookie
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.context.annotation.Import
import org.springframework.http.MediaType
import org.springframework.jdbc.core.JdbcTemplate
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication
import org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.ResultActionsDsl
import org.springframework.test.web.servlet.delete
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import java.util.UUID

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration::class, RecordingMailConfiguration::class)
class PanelSessionApiTest @Autowired constructor(
    private val mockMvc: MockMvc,
    private val teams: TeamRepository,
    private val mailSender: RecordingMailSender,
    private val jdbcTemplate: JdbcTemplate,
    tenantProperties: TenantProperties,
) {
    private val tenantId = TenantId(tenantProperties.default.id)

    @Test
    fun `logs in with a mailed code and opens the admin api`() {
        // given
        val member = addActiveMember(tenantId)

        // when
        val session = logIn(member)

        // then
        mockMvc.get(ME_URL) { cookie(session) }.andExpect {
            status { isOk() }
            jsonPath("$.memberId") { value(member.id.value.toString()) }
            jsonPath("$.email") { value(member.email.value) }
            jsonPath("$.role") { value("STAFF") }
        }
        mockMvc.get(ADMIN_DIETS_URL) { cookie(session) }.andExpect { status { isOk() } }
    }

    @Test
    fun `logout ends the session`() {
        // given
        val session = logIn(addActiveMember(tenantId))

        // when
        mockMvc.delete(SESSION_URL) {
            cookie(session)
            with(csrf())
        }.andExpect { status { isNoContent() } }

        // then
        mockMvc.get(ME_URL) { cookie(session) }.andExpect { status { isUnauthorized() } }
    }

    @Test
    fun `keeps an idle session for two hours`() {
        // given
        val member = addActiveMember(tenantId)

        // when
        logIn(member)

        // then
        val maxInactiveSeconds = jdbcTemplate.queryForObject(
            "SELECT max_inactive_interval FROM spring_session WHERE principal_name = ?",
            Int::class.java,
            member.id.value.toString(),
        )
        assertThat(maxInactiveSeconds).isEqualTo(2 * 60 * 60)
    }

    @Test
    fun `rejects admin calls without a session but keeps the shop public`() {
        // when & then
        mockMvc.get(ADMIN_DIETS_URL).andExpect {
            status { isUnauthorized() }
            content { contentType(MediaType.APPLICATION_PROBLEM_JSON) }
            jsonPath("$.status") { value(401) }
        }
        mockMvc.get("/api/v1/shop/diets").andExpect { status { isOk() } }
    }

    @Test
    fun `answers every failed login the same way`() {
        // given
        val active = addActiveMember(tenantId)
        requestCode(active.email.value)
        val wrongCode = if (mailedCode(active) == "000000") "111111" else "000000"
        val team = teams.findByTenantId(tenantId)!!
        val invited = team.invite(uniqueEmail(), TeamRole.STAFF)
        teams.save(team)

        // when
        val responses = listOf(
            postLogin(active.email.value, wrongCode),
            postLogin("unknown-${UUID.randomUUID()}@example.pl", "123456"),
            postLogin(invited.email.value, "123456"),
        )

        // then
        responses.forEach {
            it.andExpect {
                status { isUnauthorized() }
                jsonPath("$.detail") { value("Login code is invalid or has expired") }
            }
        }
    }

    @Test
    fun `ends access of a member disabled during the session`() {
        // given
        val member = addActiveMember(tenantId)
        val session = logIn(member)
        val team = teams.findByTenantId(tenantId)!!
        team.disable(member.id)
        teams.save(team)

        // when & then
        mockMvc.get(ME_URL) { cookie(session) }.andExpect { status { isUnauthorized() } }
    }

    @Test
    fun `rejects a session of another tenant`() {
        // given
        val otherTenant = TenantId(UUID.randomUUID())
        val foreignMember = addActiveMember(otherTenant)

        // when & then
        mockMvc.get(ADMIN_DIETS_URL) { with(authentication(teamMemberAuthentication(otherTenant, foreignMember))) }
            .andExpect { status { isForbidden() } }
    }

    private fun logIn(member: TeamMember): Cookie {
        requestCode(member.email.value)
        val response = postLogin(member.email.value, mailedCode(member))
            .andExpect { status { isOk() } }
            .andReturn().response
        return response.getCookie("SESSION") ?: error("Session cookie expected")
    }

    private fun requestCode(email: String) {
        mockMvc.post(LOGIN_CODES_URL) {
            with(csrf())
            with(fromRandomIp())
            contentType = MediaType.APPLICATION_JSON
            content = """{"email": "$email"}"""
        }.andExpect { status { isAccepted() } }
    }

    private fun postLogin(email: String, code: String): ResultActionsDsl = mockMvc.post(SESSION_URL) {
        with(csrf())
        contentType = MediaType.APPLICATION_JSON
        content = """{"email": "$email", "code": "$code"}"""
    }

    private fun mailedCode(member: TeamMember): String =
        mailSender.sent.last { it.to == member.email }.variables["code"].toString()

    private fun addActiveMember(tenant: TenantId): TeamMember {
        val team = teams.findByTenantId(tenant)
            ?: Team.create(tenant).also { it.activate(it.invite(uniqueEmail(), TeamRole.OWNER).id) }
        val member = team.invite(uniqueEmail(), TeamRole.STAFF)
        team.activate(member.id)
        teams.save(team)
        return member
    }

    private fun uniqueEmail() = EmailAddress.of("member-${UUID.randomUUID()}@example.pl")

    private companion object {
        const val AUTH_URL = "/api/v1/admin/auth"
        const val LOGIN_CODES_URL = "$AUTH_URL/login-codes"
        const val SESSION_URL = "$AUTH_URL/session"
        const val ME_URL = "$AUTH_URL/me"
        const val ADMIN_DIETS_URL = "/api/v1/admin/diets"
    }
}
