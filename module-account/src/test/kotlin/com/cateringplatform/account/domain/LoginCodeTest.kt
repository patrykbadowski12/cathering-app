package com.cateringplatform.account.domain

import com.cateringplatform.shared.tenant.TenantId
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import java.time.Duration
import java.time.Instant
import java.util.UUID

class LoginCodeTest {

    private val issuedAt = Instant.parse("2027-01-11T10:00:00Z")

    private fun issue(codeHash: String = "right") =
        LoginCode.issue(TenantId(UUID.randomUUID()), AccountType.TEAM_MEMBER, UUID.randomUUID(), codeHash, issuedAt)

    @Test
    fun `generates six digit codes`() {
        // when
        val codes = List(100) { LoginCode.generateCode() }

        // then
        assertThat(codes).allMatch { it.matches(Regex("\\d{6}")) }
    }

    @Test
    fun `expires ten minutes after issue`() {
        // when
        val loginCode = issue()

        // then
        assertThat(loginCode.expiresAt).isEqualTo(issuedAt.plus(Duration.ofMinutes(10)))
    }

    @Test
    fun `verifies the right code only once`() {
        // given
        val loginCode = issue()

        // when
        val first = loginCode.verify("right", issuedAt.plusSeconds(30))
        val second = loginCode.verify("right", issuedAt.plusSeconds(40))

        // then
        assertThat(first).isTrue()
        assertThat(second).isFalse()
        assertThat(loginCode.usedAt).isEqualTo(issuedAt.plusSeconds(30))
    }

    @Test
    fun `stops accepting the right code after three wrong attempts`() {
        // given
        val loginCode = issue()
        repeat(3) { loginCode.verify("wrong", issuedAt.plusSeconds(10)) }

        // when
        val result = loginCode.verify("right", issuedAt.plusSeconds(20))

        // then
        assertThat(result).isFalse()
        assertThat(loginCode.failedAttempts).isEqualTo(3)
    }

    @Test
    fun `accepts the right code after fewer than three wrong attempts`() {
        // given
        val loginCode = issue()
        repeat(2) { loginCode.verify("wrong", issuedAt.plusSeconds(10)) }

        // when
        val result = loginCode.verify("right", issuedAt.plusSeconds(20))

        // then
        assertThat(result).isTrue()
    }

    @Test
    fun `rejects the code at expiry and after revocation without counting attempts`() {
        // given
        val expired = issue()
        val revoked = issue().also { it.revoke(issuedAt.plusSeconds(5)) }

        // when
        val expiredResult = expired.verify("right", expired.expiresAt)
        val revokedResult = revoked.verify("right", issuedAt.plusSeconds(10))

        // then
        assertThat(expiredResult).isFalse()
        assertThat(revokedResult).isFalse()
        assertThat(expired.failedAttempts).isZero()
        assertThat(revoked.failedAttempts).isZero()
    }

    @Test
    fun `allows a new code one minute after issue`() {
        // given
        val loginCode = issue()

        // when & then
        assertThat(loginCode.allowsNewCode(issuedAt.plusSeconds(59))).isFalse()
        assertThat(loginCode.allowsNewCode(issuedAt.plusSeconds(60))).isTrue()
    }
}
