package com.cateringplatform.account.web.security

import com.github.benmanes.caffeine.cache.Cache
import com.github.benmanes.caffeine.cache.Caffeine
import io.github.bucket4j.Bandwidth
import io.github.bucket4j.Bucket
import io.github.bucket4j.TimeMeter
import org.springframework.boot.context.properties.ConfigurationProperties
import java.time.Duration

@ConfigurationProperties(prefix = "catering.security.login-code-limits")
data class LoginCodeRateLimitProperties(
    val perEmailPerMinute: Long = 1,
    val perEmailPerHour: Long = 5,
    val perIpPerHour: Long = 10,
)

class LoginCodeRateLimiter(
    private val properties: LoginCodeRateLimitProperties,
    private val timeMeter: TimeMeter = TimeMeter.SYSTEM_MILLISECONDS,
) {
    private val emailBuckets: Cache<String, Bucket> = buckets()
    private val ipBuckets: Cache<String, Bucket> = buckets()

    fun tryAcquire(email: String, ip: String): Duration? =
        waitTime(ipBuckets.get(ip) { newIpBucket() }) ?: waitTime(emailBuckets.get(email) { newEmailBucket() })

    private fun waitTime(bucket: Bucket): Duration? {
        val probe = bucket.tryConsumeAndReturnRemaining(1)
        return if (probe.isConsumed) null else Duration.ofNanos(probe.nanosToWaitForRefill)
    }

    private fun newEmailBucket(): Bucket = Bucket.builder()
        .addLimit(limit(properties.perEmailPerMinute, Duration.ofMinutes(1)))
        .addLimit(limit(properties.perEmailPerHour, Duration.ofHours(1)))
        .withCustomTimePrecision(timeMeter)
        .build()

    private fun newIpBucket(): Bucket = Bucket.builder()
        .addLimit(limit(properties.perIpPerHour, Duration.ofHours(1)))
        .withCustomTimePrecision(timeMeter)
        .build()

    private fun limit(capacity: Long, period: Duration): Bandwidth =
        Bandwidth.builder().capacity(capacity).refillIntervally(capacity, period).build()

    private fun buckets(): Cache<String, Bucket> = Caffeine.newBuilder()
        .expireAfterAccess(Duration.ofHours(1))
        .build()
}
