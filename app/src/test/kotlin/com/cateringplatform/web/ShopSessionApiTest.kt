package com.cateringplatform.web

import com.cateringplatform.TestcontainersConfiguration
import com.cateringplatform.account.domain.CustomerAccount
import com.cateringplatform.account.domain.CustomerAccountRepository
import com.cateringplatform.account.domain.PhoneNumber
import com.cateringplatform.account.domain.Team
import com.cateringplatform.account.domain.TeamMember
import com.cateringplatform.account.domain.TeamRepository
import com.cateringplatform.account.domain.TeamRole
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
class ShopSessionApiTest @Autowired constructor(
    private val mockMvc: MockMvc,
    private val customers: CustomerAccountRepository,
    private val teams: TeamRepository,
    private val mailSender: RecordingMailSender,
    private val jdbcTemplate: JdbcTemplate,
    tenantProperties: TenantProperties,
) {
    private val tenantId = TenantId(tenantProperties.default.id)

    @Test
    fun `logs in a customer with a mailed code`() {
        // given
        val account = addCustomer(active = true)

        // when
        val session = logIn(SHOP_AUTH_URL, account.email)

        // then
        mockMvc.get(SHOP_ME_URL) { cookie(session) }.andExpect {
            status { isOk() }
            jsonPath("$.accountId") { value(account.id.value.toString()) }
            jsonPath("$.email") { value(account.email.value) }
            jsonPath("$.fullName") { value("Anna Kowalska") }
        }
    }

    @Test
    fun `logout ends the customer session`() {
        // given
        val session = logIn(SHOP_AUTH_URL, addCustomer(active = true).email)

        // when
        mockMvc.delete("$SHOP_AUTH_URL/session") {
            cookie(session)
            with(csrf())
        }.andExpect { status { isNoContent() } }

        // then
        mockMvc.get(SHOP_ME_URL) { cookie(session) }.andExpect { status { isUnauthorized() } }
    }

    @Test
    fun `keeps an idle customer session for thirty minutes and a panel session for two hours`() {
        // given
        val account = addCustomer(active = true)
        val member = addActiveMember()

        // when
        logIn(SHOP_AUTH_URL, account.email)
        logIn(PANEL_AUTH_URL, member.email)

        // then
        assertThat(maxInactiveSeconds(account.id.value)).isEqualTo(30 * 60)
        assertThat(maxInactiveSeconds(member.id.value)).isEqualTo(2 * 60 * 60)
    }

    @Test
    fun `sends a new activation link to an inactive customer who asks for a code`() {
        // given
        val account = addCustomer(active = false)

        // when
        requestCode(SHOP_AUTH_URL, account.email.value).andExpect { status { isAccepted() } }

        // then
        val mail = mailSender.sent.last { it.to == account.email }
        assertThat(mail.template).isEqualTo("account-activation")
        val token = mail.variables["activationUrl"].toString().substringAfter("token=")
        mockMvc.post("/api/v1/shop/account-activations") {
            with(csrf())
            contentType = MediaType.APPLICATION_JSON
            content = """{"token": "$token"}"""
        }.andExpect { status { isNoContent() } }
        assertThat(customers.findById(tenantId, account.id)!!.status.name).isEqualTo("ACTIVE")
    }

    @Test
    fun `answers every failed shop login the same way`() {
        // given
        val active = addCustomer(active = true)
        requestCode(SHOP_AUTH_URL, active.email.value)
        val code = mailedCode(active.email)
        val wrongCode = if (code == "000000") "111111" else "000000"
        val inactive = addCustomer(active = false)
        val member = addActiveMember()

        // when
        val responses = listOf(
            postLogin(SHOP_AUTH_URL, active.email.value, wrongCode),
            postLogin(SHOP_AUTH_URL, "unknown-${UUID.randomUUID()}@example.pl", "123456"),
            postLogin(SHOP_AUTH_URL, inactive.email.value, "123456"),
            postLogin(SHOP_AUTH_URL, member.email.value, "123456"),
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
    fun `keeps the shop and the panel apart`() {
        // given
        val customerSession = logIn(SHOP_AUTH_URL, addCustomer(active = true).email)
        val panelSession = logIn(PANEL_AUTH_URL, addActiveMember().email)

        // when & then
        mockMvc.get("/api/v1/admin/diets") { cookie(customerSession) }.andExpect { status { isForbidden() } }
        mockMvc.get(PANEL_ME_URL) { cookie(customerSession) }.andExpect { status { isForbidden() } }
        mockMvc.get(SHOP_ME_URL) { cookie(panelSession) }.andExpect { status { isForbidden() } }
        mockMvc.get(SHOP_ME_URL).andExpect { status { isUnauthorized() } }
        mockMvc.get("/api/v1/shop/diets") { cookie(customerSession) }.andExpect { status { isOk() } }
    }

    @Test
    fun `logging in to the shop ends the panel session in the same browser`() {
        // given
        val panelSession = logIn(PANEL_AUTH_URL, addActiveMember().email)
        val account = addCustomer(active = true)
        requestCode(SHOP_AUTH_URL, account.email.value).andExpect { status { isAccepted() } }

        // when
        val shopSession = postLogin(SHOP_AUTH_URL, account.email.value, mailedCode(account.email), panelSession)
            .andExpect { status { isOk() } }
            .andReturn().response.getCookie("SESSION")!!

        // then
        mockMvc.get(PANEL_ME_URL) { cookie(panelSession) }.andExpect { status { isUnauthorized() } }
        mockMvc.get(PANEL_ME_URL) { cookie(shopSession) }.andExpect { status { isForbidden() } }
        mockMvc.get(SHOP_ME_URL) { cookie(shopSession) }.andExpect { status { isOk() } }
    }

    @Test
    fun `shares the per email limit between the panel and the shop`() {
        // given
        val email = EmailAddress.of("both-${UUID.randomUUID()}@example.pl")
        addActiveMember(email)
        addCustomer(active = true, email = email)
        requestCode(PANEL_AUTH_URL, email.value).andExpect { status { isAccepted() } }

        // when & then
        requestCode(SHOP_AUTH_URL, email.value).andExpect { status { isTooManyRequests() } }
    }

    private fun logIn(authUrl: String, email: EmailAddress): Cookie {
        requestCode(authUrl, email.value).andExpect { status { isAccepted() } }
        return postLogin(authUrl, email.value, mailedCode(email))
            .andExpect { status { isOk() } }
            .andReturn().response.getCookie("SESSION") ?: error("Session cookie expected")
    }

    private fun requestCode(authUrl: String, email: String): ResultActionsDsl = mockMvc.post("$authUrl/login-codes") {
        with(csrf())
        with(fromRandomIp())
        contentType = MediaType.APPLICATION_JSON
        content = """{"email": "$email"}"""
    }

    private fun postLogin(authUrl: String, email: String, code: String, session: Cookie? = null): ResultActionsDsl =
        mockMvc.post("$authUrl/session") {
            with(csrf())
            session?.let { cookie(it) }
            contentType = MediaType.APPLICATION_JSON
            content = """{"email": "$email", "code": "$code"}"""
        }

    private fun mailedCode(email: EmailAddress): String =
        mailSender.sent.last { it.to == email && it.template == "login-code" }.variables["code"].toString()

    private fun maxInactiveSeconds(accountId: UUID): Int? = jdbcTemplate.queryForObject(
        "SELECT max_inactive_interval FROM spring_session WHERE principal_name = ?",
        Int::class.java,
        accountId.toString(),
    )

    private fun addCustomer(
        active: Boolean,
        email: EmailAddress = EmailAddress.of("customer-${UUID.randomUUID()}@example.pl"),
    ): CustomerAccount {
        val account = CustomerAccount.create(tenantId, email, "Anna Kowalska", PhoneNumber.of("600100200"), null)
        if (active) {
            account.activate()
        }
        return customers.save(account)
    }

    private fun addActiveMember(
        email: EmailAddress = EmailAddress.of("member-${UUID.randomUUID()}@example.pl"),
    ): TeamMember {
        val team = teams.findByTenantId(tenantId) ?: Team.create(tenantId)
        val member = team.invite(email, TeamRole.STAFF)
        team.activate(member.id)
        teams.save(team)
        return member
    }

    private companion object {
        const val SHOP_AUTH_URL = "/api/v1/shop/auth"
        const val PANEL_AUTH_URL = "/api/v1/admin/auth"
        const val SHOP_ME_URL = "$SHOP_AUTH_URL/me"
        const val PANEL_ME_URL = "$PANEL_AUTH_URL/me"
    }
}
