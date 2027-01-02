package com.cateringplatform.account.web.security

import com.cateringplatform.account.application.LoginCodeRateLimitExceededException
import com.github.benmanes.caffeine.cache.Cache
import com.github.benmanes.caffeine.cache.Caffeine
import io.github.bucket4j.Bandwidth
import io.github.bucket4j.Bucket
import io.github.bucket4j.TimeMeter
import jakarta.servlet.http.HttpServletRequest
import jakarta.servlet.http.HttpServletResponse
import org.springframework.boot.context.properties.ConfigurationProperties
import org.springframework.web.servlet.HandlerInterceptor
import java.time.Duration

@ConfigurationProperties(prefix = "catering.security.login-code-limits.ip")
data class IpLoginCodeLimitProperties(val perHour: Long = 10)

class LoginCodeIpRateLimitInterceptor(
    private val properties: IpLoginCodeLimitProperties,
    private val timeMeter: TimeMeter = TimeMeter.SYSTEM_MILLISECONDS,
) : HandlerInterceptor {

    private val buckets: Cache<String, Bucket> = Caffeine.newBuilder()
        .expireAfterAccess(Duration.ofHours(1))
        .build()

    override fun preHandle(request: HttpServletRequest, response: HttpServletResponse, handler: Any): Boolean {
        val probe = buckets.get(request.remoteAddr) { newBucket() }.tryConsumeAndReturnRemaining(1)
        if (!probe.isConsumed) {
            throw LoginCodeRateLimitExceededException(Duration.ofNanos(probe.nanosToWaitForRefill))
        }
        return true
    }

    private fun newBucket(): Bucket = Bucket.builder()
        .addLimit(
            Bandwidth.builder()
                .capacity(properties.perHour)
                .refillIntervally(properties.perHour, Duration.ofHours(1))
                .build(),
        )
        .withCustomTimePrecision(timeMeter)
        .build()
}
