package com.cateringplatform.account.application

import com.cateringplatform.account.domain.ActivationLinkIssued
import com.cateringplatform.account.domain.ActivationToken
import com.cateringplatform.account.domain.InvalidActivationTokenException
import com.cateringplatform.account.domain.InvalidTeamException
import com.cateringplatform.account.domain.LoginCodeIssued
import com.cateringplatform.account.domain.Team
import com.cateringplatform.account.domain.TeamMember
import com.cateringplatform.account.domain.TeamMemberStatus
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

class ActivationUseCasesTest {

    private val tenantId = TenantId(UUID.randomUUID())
    private val now = Instant.parse("2027-01-11T10:00:00Z")
    private val teams = InMemoryTeamRepository()
    private val activations = InMemoryAccountActivationRepository()
    private val publishedEvents = mutableListOf<ActivationLinkIssued>()
    private val events = object : AccountEvents {
        override fun publish(event: ActivationLinkIssued) {
            publishedEvents.add(event)
        }

        override fun publish(event: LoginCodeIssued) = Unit
    }

    private fun clockAt(instant: Instant): Clock = Clock.fixed(instant, ZoneOffset.UTC)

    private val issue = IssueTeamMemberActivationUseCase(teams, activations, events, clockAt(now))

    private fun activateAt(instant: Instant) = ActivateAccountUseCase(teams, activations, clockAt(instant))

    private fun invitedMember(email: String = "anna@example.pl"): TeamMember {
        val team = teams.findByTenantId(tenantId) ?: Team.create(tenantId)
        return team.invite(EmailAddress.of(email), TeamRole.OWNER).also { teams.save(team) }
    }

    private fun memberStatus(member: TeamMember) = teams.findByTenantId(tenantId)!!.member(member.id).status

    @Nested
    inner class Issue {

        @Test
        fun `stores the token hash and publishes the link for the member email`() {
            // given
            val member = invitedMember()

            // when
            issue.execute(tenantId, member.id)

            // then
            val event = publishedEvents.single()
            assertThat(event.email).isEqualTo(member.email)
            assertThat(event.expiresAt).isEqualTo(now.plus(Duration.ofHours(48)))
            assertThat(activations.all.single().tokenHash).isEqualTo(ActivationToken.hashOf(event.token.value))
        }

        @Test
        fun `revokes the previous link of the same member`() {
            // given
            val member = invitedMember()
            issue.execute(tenantId, member.id)
            val firstToken = publishedEvents.first().token.value

            // when
            issue.execute(tenantId, member.id)

            // then
            assertThat(activations.all).hasSize(2)
            assertThatThrownBy { activateAt(now).execute(tenantId, firstToken) }
                .isInstanceOf(InvalidActivationTokenException::class.java)
        }

        @Test
        fun `rejects a member who is not invited`() {
            // given
            val member = invitedMember()
            teams.findByTenantId(tenantId)!!.activate(member.id)

            // when & then
            assertThatThrownBy { issue.execute(tenantId, member.id) }
                .isInstanceOf(InvalidTeamException::class.java)
            assertThat(publishedEvents).isEmpty()
        }
    }

    @Nested
    inner class Activate {

        @Test
        fun `activates the invited member and uses up the link`() {
            // given
            val member = invitedMember()
            issue.execute(tenantId, member.id)
            val token = publishedEvents.single().token.value

            // when
            activateAt(now.plusSeconds(60)).execute(tenantId, token)

            // then
            assertThat(memberStatus(member)).isEqualTo(TeamMemberStatus.ACTIVE)
            assertThat(activations.all.single().usedAt).isEqualTo(now.plusSeconds(60))
            assertThatThrownBy { activateAt(now.plusSeconds(120)).execute(tenantId, token) }
                .isInstanceOf(InvalidActivationTokenException::class.java)
        }

        @Test
        fun `rejects an unknown token`() {
            // when & then
            assertThatThrownBy { activateAt(now).execute(tenantId, "unknown-token") }
                .isInstanceOf(InvalidActivationTokenException::class.java)
        }

        @Test
        fun `rejects a token of another tenant`() {
            // given
            val member = invitedMember()
            issue.execute(tenantId, member.id)

            // when & then
            assertThatThrownBy {
                activateAt(now).execute(TenantId(UUID.randomUUID()), publishedEvents.single().token.value)
            }.isInstanceOf(InvalidActivationTokenException::class.java)
        }

        @Test
        fun `rejects an expired token`() {
            // given
            val member = invitedMember()
            issue.execute(tenantId, member.id)

            // when & then
            assertThatThrownBy {
                activateAt(now.plus(Duration.ofHours(48))).execute(tenantId, publishedEvents.single().token.value)
            }.isInstanceOf(InvalidActivationTokenException::class.java)
            assertThat(memberStatus(member)).isEqualTo(TeamMemberStatus.INVITED)
        }

        @Test
        fun `rejects the link of a member whose invitation was cancelled`() {
            // given
            val member = invitedMember()
            issue.execute(tenantId, member.id)
            teams.findByTenantId(tenantId)!!.disable(member.id)

            // when & then
            assertThatThrownBy { activateAt(now).execute(tenantId, publishedEvents.single().token.value) }
                .isInstanceOf(InvalidActivationTokenException::class.java)
            assertThat(memberStatus(member)).isEqualTo(TeamMemberStatus.DISABLED)
        }
    }
}
