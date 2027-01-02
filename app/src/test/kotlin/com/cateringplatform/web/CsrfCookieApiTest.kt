package com.cateringplatform.web

import com.cateringplatform.TestcontainersConfiguration
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.test.context.SpringBootTest
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc
import org.springframework.context.annotation.Import
import org.springframework.http.MediaType
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.get
import org.springframework.test.web.servlet.post
import java.util.UUID

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration::class)
class CsrfCookieApiTest @Autowired constructor(private val mockMvc: MockMvc) {

    @Test
    fun `accepts the csrf token from the cookie sent back in the header`() {
        // given
        val response = mockMvc.get("/api/v1/shop/diets").andReturn().response
        val csrfCookie = response.getCookie("XSRF-TOKEN")

        // when & then
        assertThat(csrfCookie).isNotNull
        assertThat(response.getCookie("SESSION")).isNull()
        mockMvc.post(LOGIN_CODES_URL) {
            with(fromRandomIp())
            cookie(csrfCookie!!)
            header("X-XSRF-TOKEN", csrfCookie.value)
            contentType = MediaType.APPLICATION_JSON
            content = requestBody()
        }.andExpect { status { isAccepted() } }
    }

    @Test
    fun `rejects state-changing calls without a csrf token`() {
        // when & then
        mockMvc.post(LOGIN_CODES_URL) {
            with(fromRandomIp())
            contentType = MediaType.APPLICATION_JSON
            content = requestBody()
        }.andExpect {
            status { isForbidden() }
            content { contentType(MediaType.APPLICATION_PROBLEM_JSON) }
        }
    }

    private fun requestBody() = """{"email": "member-${UUID.randomUUID()}@example.pl"}"""

    private companion object {
        const val LOGIN_CODES_URL = "/api/v1/admin/auth/login-codes"
    }
}
