package com.cateringplatform.account.web.security

import com.cateringplatform.account.application.LoginCodeRateLimitExceededException
import io.github.bucket4j.TimeMeter
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import org.springframework.mock.web.MockHttpServletRequest
import org.springframework.mock.web.MockHttpServletResponse
import java.time.Duration

class LoginCodeIpRateLimitInterceptorTest {

    private val clock = object : TimeMeter {
        override fun currentTimeNanos(): Long = 0

        override fun isWallClockBased(): Boolean = false
    }
    private val interceptor = LoginCodeIpRateLimitInterceptor(IpLoginCodeLimitProperties(), clock)

    @Test
    fun `allows ten requests per ip an hour`() {
        // given
        repeat(10) { assertThat(preHandle(IP)).isTrue() }

        // when & then
        assertThatThrownBy { preHandle(IP) }
            .isInstanceOfSatisfying(LoginCodeRateLimitExceededException::class.java) {
                assertThat(it.retryAfter).isEqualTo(Duration.ofHours(1))
            }
        assertThat(preHandle("10.0.0.2")).isTrue()
    }

    private fun preHandle(ip: String): Boolean =
        interceptor.preHandle(MockHttpServletRequest().apply { remoteAddr = ip }, MockHttpServletResponse(), Any())

    private companion object {
        const val IP = "10.0.0.1"
    }
}
