package com.cateringplatform.account.domain

import com.cateringplatform.shared.tenant.TenantId
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Test
import java.time.Instant
import java.util.UUID

class AccountActivationTest {

    private val issuedAt = Instant.parse("2027-01-11T10:00:00Z")
    private val token = ActivationToken.generate()

    private fun issue() = AccountActivation.issue(
        tenantId = TenantId(UUID.randomUUID()),
        accountType = AccountType.TEAM_MEMBER,
        accountId = UUID.randomUUID(),
        token = token,
        now = issuedAt,
    )

    @Test
    fun `stores only the hash of the token and expires after 48 hours`() {
        // when
        val activation = issue()

        // then
        assertThat(activation.tokenHash).isEqualTo(ActivationToken.hashOf(token.value)).isNotEqualTo(token.value)
        assertThat(activation.expiresAt).isEqualTo(Instant.parse("2027-01-13T10:00:00Z"))
    }

    @Test
    fun `can be used once before it expires`() {
        // given
        val activation = issue()
        val usedAt = issuedAt.plusSeconds(60)

        // when
        activation.use(usedAt)

        // then
        assertThat(activation.usedAt).isEqualTo(usedAt)
        assertThatThrownBy { activation.use(usedAt.plusSeconds(1)) }
            .isInstanceOf(InvalidActivationTokenException::class.java)
    }

    @Test
    fun `cannot be used at or after the expiry`() {
        // given
        val activation = issue()

        // when & then
        assertThatThrownBy { activation.use(activation.expiresAt) }
            .isInstanceOf(InvalidActivationTokenException::class.java)
    }

    @Test
    fun `cannot be used after it was revoked`() {
        // given
        val activation = issue()
        activation.revoke(issuedAt.plusSeconds(10))

        // when & then
        assertThatThrownBy { activation.use(issuedAt.plusSeconds(20)) }
            .isInstanceOf(InvalidActivationTokenException::class.java)
    }

    @Test
    fun `revoking a used activation keeps it used`() {
        // given
        val activation = issue()
        activation.use(issuedAt.plusSeconds(10))

        // when
        activation.revoke(issuedAt.plusSeconds(20))

        // then
        assertThat(activation.revokedAt).isNull()
    }
}
