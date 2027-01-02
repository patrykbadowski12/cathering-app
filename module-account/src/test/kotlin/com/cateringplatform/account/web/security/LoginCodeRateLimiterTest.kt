package com.cateringplatform.account.web.security

import io.github.bucket4j.TimeMeter
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import java.time.Duration

class LoginCodeRateLimiterTest {

    private val clock = object : TimeMeter {
        var now: Duration = Duration.ZERO

        override fun currentTimeNanos(): Long = now.toNanos()

        override fun isWallClockBased(): Boolean = false
    }
    private val limiter = LoginCodeRateLimiter(LoginCodeRateLimitProperties(), clock)

    @Test
    fun `allows one request per email a minute`() {
        // given
        limiter.tryAcquire(EMAIL, "10.0.0.1")

        // when
        val tooSoon = limiter.tryAcquire(EMAIL, "10.0.0.2")
        clock.now += Duration.ofMinutes(1)
        val afterMinute = limiter.tryAcquire(EMAIL, "10.0.0.3")

        // then
        assertThat(tooSoon).isEqualTo(Duration.ofMinutes(1))
        assertThat(afterMinute).isNull()
    }

    @Test
    fun `allows five requests per email an hour`() {
        // given
        repeat(5) {
            assertThat(limiter.tryAcquire(EMAIL, "10.0.0.$it")).isNull()
            clock.now += Duration.ofMinutes(1)
        }

        // when
        val sixth = limiter.tryAcquire(EMAIL, "10.0.0.9")

        // then
        assertThat(sixth).isEqualTo(Duration.ofMinutes(55))
    }

    @Test
    fun `allows ten requests per ip an hour`() {
        // given
        repeat(10) { assertThat(limiter.tryAcquire("tenant:user-$it@example.pl", IP)).isNull() }

        // when
        val eleventh = limiter.tryAcquire("tenant:user-10@example.pl", IP)
        val otherIp = limiter.tryAcquire("tenant:user-11@example.pl", "10.0.0.99")

        // then
        assertThat(eleventh).isEqualTo(Duration.ofHours(1))
        assertThat(otherIp).isNull()
    }

    @Test
    fun `uses limits from configuration`() {
        // given
        val strictLimiter = LoginCodeRateLimiter(LoginCodeRateLimitProperties(perIpPerHour = 1), clock)
        strictLimiter.tryAcquire("tenant:first@example.pl", IP)

        // when
        val second = strictLimiter.tryAcquire("tenant:second@example.pl", IP)

        // then
        assertThat(second).isNotNull()
    }

    private companion object {
        const val EMAIL = "tenant:anna@example.pl"
        const val IP = "10.0.0.1"
    }
}
