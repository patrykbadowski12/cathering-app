package com.cateringplatform.account.application

import com.cateringplatform.account.domain.AccountType
import com.cateringplatform.account.domain.ActivationLinkIssued
import com.cateringplatform.account.domain.CustomerAccount
import com.cateringplatform.account.domain.InvalidActivationTokenException
import com.cateringplatform.account.domain.InvalidLoginCodeException
import com.cateringplatform.account.domain.LoginCodeIssued
import com.cateringplatform.account.domain.PhoneNumber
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
    private val customers = InMemoryCustomerAccountRepository()
    private val activations = InMemoryAccountActivationRepository()
    private val loginCodes = InMemoryLoginCodeRepository()
    private val hasher = object : LoginCodeHasher {
        override fun hash(code: String) = "hash-of-$code"
    }
    private var limiterWait: Duration? = null
    private val limiter = object : LoginCodeRequestLimiter {
        override fun tryAcquire(tenantId: TenantId, email: EmailAddress): Duration? = limiterWait
    }
    private val issuedCodes = mutableListOf<LoginCodeIssued>()
    private val issuedLinks = mutableListOf<ActivationLinkIssued>()
    private val events = object : AccountEvents {
        override fun publish(event: ActivationLinkIssued) {
            issuedLinks.add(event)
        }

        override fun publish(event: LoginCodeIssued) {
            issuedCodes.add(event)
        }
    }
    private val accounts = LoginAccounts(teams, customers)

    private fun clockAt(instant: Instant): Clock = Clock.fixed(instant, ZoneOffset.UTC)

    private fun requestAt(instant: Instant, type: AccountType, email: EmailAddress) = RequestLoginCodeUseCase(
        accounts,
        loginCodes,
        hasher,
        limiter,
        ActivationLinks(activations, events, clockAt(instant)),
        events,
        clockAt(instant),
    ).execute(tenantId, type, email)

    private fun verifyAt(instant: Instant, type: AccountType, email: EmailAddress, code: String): UUID =
        VerifyLoginCodeUseCase(accounts, loginCodes, hasher, clockAt(instant)).execute(tenantId, type, email, code)

    private fun activateAt(instant: Instant, token: String) =
        ActivateAccountUseCase(teams, customers, activations, clockAt(instant)).execute(tenantId, token)

    private fun team(): Team = teams.findByTenantId(tenantId) ?: Team.create(tenantId).also(teams::save)

    private fun activeMember(email: String = "anna@example.pl"): TeamMember =
        team().invite(EmailAddress.of(email), TeamRole.OWNER).also { team().activate(it.id) }

    private fun customer(email: String = "anna@example.pl", active: Boolean = true): CustomerAccount =
        CustomerAccount.create(tenantId, EmailAddress.of(email), "Anna Kowalska", PhoneNumber.of("600100200"), null)
            .also { if (active) it.activate() }
            .also(customers::save)

    @Nested
    inner class Request {

        @Test
        fun `mails a code to an active team member and stores only its hash`() {
            // given
            val member = activeMember()

            // when
            requestAt(now, AccountType.TEAM_MEMBER, member.email)

            // then
            val issued = issuedCodes.single()
            assertThat(issued.email).isEqualTo(member.email)
            assertThat(issued.accountType).isEqualTo(AccountType.TEAM_MEMBER)
            assertThat(loginCodes.all.single().codeHash).isEqualTo("hash-of-${issued.code}").isNotEqualTo(issued.code)
        }

        @Test
        fun `mails a code to an active customer`() {
            // given
            val account = customer()

            // when
            requestAt(now, AccountType.CUSTOMER, account.email)

            // then
            assertThat(issuedCodes.single().accountType).isEqualTo(AccountType.CUSTOMER)
            assertThat(loginCodes.all.single().accountId).isEqualTo(account.id.value)
            assertThat(issuedLinks).isEmpty()
        }

        @Test
        fun `sends a new activation link instead of a code to an inactive customer`() {
            // given
            val account = customer(active = false)
            requestAt(now, AccountType.CUSTOMER, account.email)
            val firstLink = issuedLinks.single().token.value

            // when
            requestAt(now.plusSeconds(120), AccountType.CUSTOMER, account.email)

            // then
            assertThat(issuedCodes).isEmpty()
            assertThat(loginCodes.all).isEmpty()
            assertThat(issuedLinks).hasSize(2)
            assertThat(issuedLinks.last().accountType).isEqualTo(AccountType.CUSTOMER)
            assertThatThrownBy { activateAt(now.plusSeconds(180), firstLink) }
                .isInstanceOf(InvalidActivationTokenException::class.java)
            activateAt(now.plusSeconds(180), issuedLinks.last().token.value)
        }

        @Test
        fun `sends nothing for an unknown email, an invited or a disabled team member`() {
            // given
            val invited = team().invite(EmailAddress.of("invited@example.pl"), TeamRole.STAFF)
            activeMember("owner@example.pl")
            val disabled = activeMember("disabled@example.pl").also { team().disable(it.id) }

            // when
            listOf(EmailAddress.of("unknown@example.pl"), invited.email, disabled.email).forEach {
                requestAt(now, AccountType.TEAM_MEMBER, it)
            }
            requestAt(now, AccountType.CUSTOMER, EmailAddress.of("unknown@example.pl"))

            // then
            assertThat(issuedCodes).isEmpty()
            assertThat(issuedLinks).isEmpty()
            assertThat(loginCodes.all).isEmpty()
        }

        @Test
        fun `does not send a panel code to a customer or a shop code to a team member`() {
            // given
            val member = activeMember("staff@example.pl")
            val account = customer("klient@example.pl")

            // when
            requestAt(now, AccountType.CUSTOMER, member.email)
            requestAt(now, AccountType.TEAM_MEMBER, account.email)

            // then
            assertThat(issuedCodes).isEmpty()
        }

        @Test
        fun `a new code replaces the previous one`() {
            // given
            val member = activeMember()
            requestAt(now, AccountType.TEAM_MEMBER, member.email)
            val previousCode = issuedCodes.single().code

            // when
            requestAt(now.plusSeconds(60), AccountType.TEAM_MEMBER, member.email)

            // then
            assertThatThrownBy { verifyAt(now.plusSeconds(70), AccountType.TEAM_MEMBER, member.email, previousCode) }
                .isInstanceOf(InvalidLoginCodeException::class.java)
            assertThat(verifyAt(now.plusSeconds(80), AccountType.TEAM_MEMBER, member.email, issuedCodes.last().code))
                .isEqualTo(member.id.value)
        }

        @Test
        fun `keeps the panel code valid when the same email asks for a shop code`() {
            // given
            val member = activeMember()
            customer(member.email.value)
            requestAt(now, AccountType.TEAM_MEMBER, member.email)
            val panelCode = issuedCodes.single().code

            // when
            requestAt(now.plusSeconds(60), AccountType.CUSTOMER, member.email)

            // then
            assertThat(verifyAt(now.plusSeconds(70), AccountType.TEAM_MEMBER, member.email, panelCode))
                .isEqualTo(member.id.value)
        }

        @Test
        fun `rejects a request over the limit for known and unknown emails without sending anything`() {
            // given
            val member = activeMember()
            val inactiveCustomer = customer("klient@example.pl", active = false)
            limiterWait = Duration.ofSeconds(42)

            // when & then
            listOf(
                AccountType.TEAM_MEMBER to member.email,
                AccountType.TEAM_MEMBER to EmailAddress.of("unknown@example.pl"),
                AccountType.CUSTOMER to inactiveCustomer.email,
            ).forEach { (type, email) ->
                assertThatThrownBy { requestAt(now, type, email) }
                    .isInstanceOfSatisfying(LoginCodeRateLimitExceededException::class.java) {
                        assertThat(it.retryAfter).isEqualTo(Duration.ofSeconds(42))
                    }
            }
            assertThat(issuedCodes).isEmpty()
            assertThat(issuedLinks).isEmpty()
        }
    }

    @Nested
    inner class Verify {

        @Test
        fun `returns the account for the right code`() {
            // given
            val member = activeMember()
            val account = customer("klient@example.pl")
            requestAt(now, AccountType.TEAM_MEMBER, member.email)
            requestAt(now, AccountType.CUSTOMER, account.email)

            // when
            val memberId = verifyAt(now.plusSeconds(30), AccountType.TEAM_MEMBER, member.email, issuedCodes[0].code)
            val accountId = verifyAt(now.plusSeconds(30), AccountType.CUSTOMER, account.email, issuedCodes[1].code)

            // then
            assertThat(memberId).isEqualTo(member.id.value)
            assertThat(accountId).isEqualTo(account.id.value)
        }

        @Test
        fun `rejects the right code after three wrong attempts`() {
            // given
            val account = customer()
            requestAt(now, AccountType.CUSTOMER, account.email)
            repeat(3) {
                assertThatThrownBy { verifyAt(now.plusSeconds(10), AccountType.CUSTOMER, account.email, "000000") }
                    .isInstanceOf(InvalidLoginCodeException::class.java)
            }

            // when & then
            assertThatThrownBy {
                verifyAt(now.plusSeconds(20), AccountType.CUSTOMER, account.email, issuedCodes.single().code)
            }.isInstanceOf(InvalidLoginCodeException::class.java)
        }

        @Test
        fun `rejects a panel code used to log in to the shop`() {
            // given
            val member = activeMember()
            customer(member.email.value)
            requestAt(now, AccountType.TEAM_MEMBER, member.email)

            // when & then
            assertThatThrownBy {
                verifyAt(now.plusSeconds(10), AccountType.CUSTOMER, member.email, issuedCodes.single().code)
            }.isInstanceOf(InvalidLoginCodeException::class.java)
        }

        @Test
        fun `rejects a code of a team member disabled after the code was sent`() {
            // given
            activeMember("owner@example.pl")
            val member = activeMember()
            requestAt(now, AccountType.TEAM_MEMBER, member.email)
            team().disable(member.id)

            // when & then
            assertThatThrownBy {
                verifyAt(now.plusSeconds(10), AccountType.TEAM_MEMBER, member.email, issuedCodes.single().code)
            }.isInstanceOf(InvalidLoginCodeException::class.java)
        }

        @Test
        fun `rejects an inactive customer and an email without a code`() {
            // given
            val inactive = customer("nieaktywny@example.pl", active = false)
            val active = customer()

            // when & then
            assertThatThrownBy { verifyAt(now, AccountType.CUSTOMER, inactive.email, "123456") }
                .isInstanceOf(InvalidLoginCodeException::class.java)
            assertThatThrownBy { verifyAt(now, AccountType.CUSTOMER, active.email, "123456") }
                .isInstanceOf(InvalidLoginCodeException::class.java)
        }
    }

    @Nested
    inner class FindActive {

        @Test
        fun `finds active accounts of both types with the team role`() {
            // given
            val member = activeMember()
            val account = customer("klient@example.pl")

            // when
            val foundMember = accounts.findActive(tenantId, AccountType.TEAM_MEMBER, member.id.value)
            val foundCustomer = accounts.findActive(tenantId, AccountType.CUSTOMER, account.id.value)

            // then
            assertThat(foundMember?.teamRole).isEqualTo(TeamRole.OWNER)
            assertThat(foundCustomer?.email).isEqualTo(account.email)
            assertThat(foundCustomer?.teamRole).isNull()
        }

        @Test
        fun `does not find inactive accounts or accounts under the wrong type`() {
            // given
            val inactive = customer(active = false)
            val member = activeMember("staff@example.pl")

            // when & then
            assertThat(accounts.findActive(tenantId, AccountType.CUSTOMER, inactive.id.value)).isNull()
            assertThat(accounts.findActive(tenantId, AccountType.CUSTOMER, member.id.value)).isNull()
            assertThat(accounts.findActive(TenantId(UUID.randomUUID()), AccountType.TEAM_MEMBER, member.id.value))
                .isNull()
        }
    }
}
