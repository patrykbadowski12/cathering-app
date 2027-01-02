package com.cateringplatform.account.infrastructure

import com.cateringplatform.account.application.LoginCodeRequestLimiter
import com.cateringplatform.shared.email.EmailAddress
import com.cateringplatform.shared.tenant.TenantId
import com.github.benmanes.caffeine.cache.Cache
import com.github.benmanes.caffeine.cache.Caffeine
import io.github.bucket4j.Bandwidth
import io.github.bucket4j.Bucket
import io.github.bucket4j.TimeMeter
import org.springframework.boot.context.properties.ConfigurationProperties
import java.time.Duration

@ConfigurationProperties(prefix = "catering.security.login-code-limits.email")
data class EmailLoginCodeLimitProperties(
    val perMinute: Long = 1,
    val perHour: Long = 5,
)

class BucketLoginCodeRequestLimiter(
    private val properties: EmailLoginCodeLimitProperties,
    private val timeMeter: TimeMeter = TimeMeter.SYSTEM_MILLISECONDS,
) : LoginCodeRequestLimiter {

    private val buckets: Cache<String, Bucket> = Caffeine.newBuilder()
        .expireAfterAccess(Duration.ofHours(1))
        .build()

    override fun tryAcquire(tenantId: TenantId, email: EmailAddress): Duration? {
        val probe = buckets.get("${tenantId.value}:${email.value}") { newBucket() }.tryConsumeAndReturnRemaining(1)
        return if (probe.isConsumed) null else Duration.ofNanos(probe.nanosToWaitForRefill)
    }

    private fun newBucket(): Bucket = Bucket.builder()
        .addLimit(limit(properties.perMinute, Duration.ofMinutes(1)))
        .addLimit(limit(properties.perHour, Duration.ofHours(1)))
        .withCustomTimePrecision(timeMeter)
        .build()

    private fun limit(capacity: Long, period: Duration): Bandwidth =
        Bandwidth.builder().capacity(capacity).refillIntervally(capacity, period).build()
}
