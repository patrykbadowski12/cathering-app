package com.cateringplatform.account.infrastructure

import com.cateringplatform.shared.email.EmailAddress
import com.cateringplatform.shared.tenant.TenantId
import io.github.bucket4j.TimeMeter
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import java.time.Duration
import java.util.UUID

class BucketLoginCodeRequestLimiterTest {

    private val clock = object : TimeMeter {
        var now: Duration = Duration.ZERO

        override fun currentTimeNanos(): Long = now.toNanos()

        override fun isWallClockBased(): Boolean = false
    }
    private val limiter = BucketLoginCodeRequestLimiter(EmailLoginCodeLimitProperties(), clock)
    private val tenantId = TenantId(UUID.randomUUID())
    private val email = EmailAddress.of("anna@example.pl")

    @Test
    fun `allows one request per email a minute`() {
        // given
        limiter.tryAcquire(tenantId, email)

        // when
        val tooSoon = limiter.tryAcquire(tenantId, email)
        clock.now += Duration.ofMinutes(1)
        val afterMinute = limiter.tryAcquire(tenantId, email)

        // then
        assertThat(tooSoon).isEqualTo(Duration.ofMinutes(1))
        assertThat(afterMinute).isNull()
    }

    @Test
    fun `allows five requests per email an hour`() {
        // given
        repeat(5) {
            assertThat(limiter.tryAcquire(tenantId, email)).isNull()
            clock.now += Duration.ofMinutes(1)
        }

        // when
        val sixth = limiter.tryAcquire(tenantId, email)

        // then
        assertThat(sixth).isEqualTo(Duration.ofMinutes(55))
    }

    @Test
    fun `counts each tenant and email separately`() {
        // given
        limiter.tryAcquire(tenantId, email)

        // when
        val otherEmail = limiter.tryAcquire(tenantId, EmailAddress.of("piotr@example.pl"))
        val otherTenant = limiter.tryAcquire(TenantId(UUID.randomUUID()), email)

        // then
        assertThat(otherEmail).isNull()
        assertThat(otherTenant).isNull()
    }

    @Test
    fun `uses limits from configuration`() {
        // given
        val strictLimiter = BucketLoginCodeRequestLimiter(EmailLoginCodeLimitProperties(perMinute = 2), clock)
        strictLimiter.tryAcquire(tenantId, email)

        // when
        val second = strictLimiter.tryAcquire(tenantId, email)

        // then
        assertThat(second).isNull()
    }
}
