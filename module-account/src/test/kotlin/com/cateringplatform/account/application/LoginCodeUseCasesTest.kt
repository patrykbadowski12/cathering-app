package com.cateringplatform.account.application

import com.cateringplatform.account.domain.ActivationLinkIssued
import com.cateringplatform.account.domain.InvalidLoginCodeException
import com.cateringplatform.account.domain.LoginCodeIssued
import com.cateringplatform.account.domain.Team
import com.cateringplatform.account.domain.TeamMember
import com.cateringplatform.account.domain.TeamRole
import com.cateringplatform.shared.email.EmailAddress
import com.cateringplatform.shared.tenant.TenantId
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset
import java.util.UUID

class LoginCodeUseCasesTest {

    private val tenantId = TenantId(UUID.randomUUID())
    private val now = Instant.parse("2027-01-11T10:00:00Z")
    private val teams = InMemoryTeamRepository()
    private val loginCodes = InMemoryLoginCodeRepository()
    private val hasher = object : LoginCodeHasher {
        override fun hash(code: String) = "hash-of-$code"
    }
    private var limiterWait: Duration? = null
    private val limiter = object : LoginCodeRequestLimiter {
        override fun tryAcquire(tenantId: TenantId, email: EmailAddress): Duration? = limiterWait
    }
    private val issuedCodes = mutableListOf<LoginCodeIssued>()
    private val events = object : AccountEvents {
        override fun publish(event: ActivationLinkIssued) = Unit

        override fun publish(event: LoginCodeIssued) {
            issuedCodes.add(event)
        }
    }

    private fun clockAt(instant: Instant): Clock = Clock.fixed(instant, ZoneOffset.UTC)

    private fun requestAt(instant: Instant, email: EmailAddress) = RequestTeamMemberLoginCodeUseCase(
        teams,
        loginCodes,
        hasher,
        limiter,
        events,
        clockAt(instant),
    ).execute(tenantId, email)

    private fun verifyAt(instant: Instant, email: EmailAddress, code: String) =
        VerifyTeamMemberLoginCodeUseCase(teams, loginCodes, hasher, clockAt(instant)).execute(tenantId, email, code)

    private fun team(): Team = teams.findByTenantId(tenantId) ?: Team.create(tenantId).also(teams::save)

    private fun activeMember(email: String = "anna@example.pl"): TeamMember =
        team().invite(EmailAddress.of(email), TeamRole.OWNER).also { team().activate(it.id) }

    @Nested
    inner class Request {

        @Test
        fun `mails a code to an active member and stores only its hash`() {
            // given
            val member = activeMember()

            // when
            requestAt(now, member.email)

            // then
            val issued = issuedCodes.single()
            assertThat(issued.email).isEqualTo(member.email)
            assertThat(loginCodes.all.single().codeHash).isEqualTo("hash-of-${issued.code}").isNotEqualTo(issued.code)
        }

        @Test
        fun `does nothing for an unknown, invited or disabled member`() {
            // given
            val invited = team().invite(EmailAddress.of("invited@example.pl"), TeamRole.STAFF)
            activeMember("owner@example.pl")
            val disabled = activeMember("disabled@example.pl").also { team().disable(it.id) }

            // when
            listOf(EmailAddress.of("unknown@example.pl"), invited.email, disabled.email).forEach { requestAt(now, it) }

            // then
            assertThat(issuedCodes).isEmpty()
            assertThat(loginCodes.all).isEmpty()
        }

        @Test
        fun `rejects a request over the limit for known and unknown emails without sending a code`() {
            // given
            val member = activeMember()
            limiterWait = Duration.ofSeconds(42)

            // when & then
            listOf(member.email, EmailAddress.of("unknown@example.pl")).forEach { email ->
                assertThatThrownBy { requestAt(now, email) }
                    .isInstanceOfSatisfying(LoginCodeRateLimitExceededException::class.java) {
                        assertThat(it.retryAfter).isEqualTo(Duration.ofSeconds(42))
                    }
            }
            assertThat(issuedCodes).isEmpty()
        }

        @Test
        fun `a new code after a minute replaces the previous one`() {
            // given
            val member = activeMember()
            requestAt(now, member.email)
            val previousCode = issuedCodes.single().code

            // when
            requestAt(now.plusSeconds(60), member.email)

            // then
            assertThat(issuedCodes).hasSize(2)
            assertThatThrownBy { verifyAt(now.plusSeconds(70), member.email, previousCode) }
                .isInstanceOf(InvalidLoginCodeException::class.java)
            assertThat(verifyAt(now.plusSeconds(80), member.email, issuedCodes.last().code)).isEqualTo(member.id)
        }
    }

    @Nested
    inner class Verify {

        @Test
        fun `returns the member for the right code`() {
            // given
            val member = activeMember()
            requestAt(now, member.email)

            // when
            val result = verifyAt(now.plusSeconds(30), member.email, issuedCodes.single().code)

            // then
            assertThat(result).isEqualTo(member.id)
        }

        @Test
        fun `rejects the right code after three wrong attempts`() {
            // given
            val member = activeMember()
            requestAt(now, member.email)
            repeat(3) {
                assertThatThrownBy { verifyAt(now.plusSeconds(10), member.email, "000000") }
                    .isInstanceOf(InvalidLoginCodeException::class.java)
            }

            // when & then
            assertThatThrownBy { verifyAt(now.plusSeconds(20), member.email, issuedCodes.single().code) }
                .isInstanceOf(InvalidLoginCodeException::class.java)
        }

        @Test
        fun `rejects a code of a member disabled after the code was sent`() {
            // given
            activeMember("owner@example.pl")
            val member = activeMember()
            requestAt(now, member.email)
            team().disable(member.id)

            // when & then
            assertThatThrownBy { verifyAt(now.plusSeconds(10), member.email, issuedCodes.single().code) }
                .isInstanceOf(InvalidLoginCodeException::class.java)
        }

        @Test
        fun `rejects an email without a code`() {
            // given
            val member = activeMember()

            // when & then
            assertThatThrownBy { verifyAt(now, member.email, "123456") }
                .isInstanceOf(InvalidLoginCodeException::class.java)
        }
    }
}
