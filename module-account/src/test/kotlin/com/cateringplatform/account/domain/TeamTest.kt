package com.cateringplatform.account.domain

import com.cateringplatform.shared.email.EmailAddress
import com.cateringplatform.shared.error.DomainValidationException
import com.cateringplatform.shared.tenant.TenantId
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.assertj.core.api.ThrowableAssert.ThrowingCallable
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import java.util.UUID

class TeamTest {

    private val team = Team.create(TenantId(UUID.randomUUID()))

    private fun activeMember(email: String, role: TeamRole): TeamMember =
        team.invite(EmailAddress.of(email), role).also { team.activate(it.id) }

    private fun assertViolation(field: String, call: ThrowingCallable) {
        assertThatThrownBy(call)
            .isInstanceOf(InvalidTeamException::class.java)
            .satisfies({
                assertThat((it as DomainValidationException).violations)
                    .extracting("field")
                    .containsExactly(field)
            })
    }

    @Nested
    inner class Invite {

        @Test
        fun `adds an invited member with the given role`() {
            // when
            val member = team.invite(EmailAddress.of("anna@example.pl"), TeamRole.STAFF)

            // then
            assertThat(team.members).containsExactly(member)
            assertThat(member.status).isEqualTo(TeamMemberStatus.INVITED)
            assertThat(member.role).isEqualTo(TeamRole.STAFF)
        }

        @Test
        fun `rejects an email that already belongs to a member`() {
            // given
            team.invite(EmailAddress.of("anna@example.pl"), TeamRole.STAFF)

            // when & then
            assertViolation("email") { team.invite(EmailAddress.of("ANNA@example.pl"), TeamRole.OWNER) }
        }
    }

    @Nested
    inner class Activate {

        @Test
        fun `activates an invited member`() {
            // given
            val member = team.invite(EmailAddress.of("anna@example.pl"), TeamRole.OWNER)

            // when
            team.activate(member.id)

            // then
            assertThat(team.member(member.id).status).isEqualTo(TeamMemberStatus.ACTIVE)
        }

        @Test
        fun `rejects activation of a member who is not invited`() {
            // given
            val member = activeMember("anna@example.pl", TeamRole.OWNER)

            // when & then
            assertViolation("status") { team.activate(member.id) }
        }

        @Test
        fun `rejects an unknown member`() {
            // when & then
            assertThatThrownBy { team.activate(TeamMemberId(UUID.randomUUID())) }
                .isInstanceOf(TeamMemberNotFoundException::class.java)
        }
    }

    @Nested
    inner class Disable {

        @Test
        fun `disables a staff member`() {
            // given
            activeMember("owner@example.pl", TeamRole.OWNER)
            val staff = activeMember("staff@example.pl", TeamRole.STAFF)

            // when
            team.disable(staff.id)

            // then
            assertThat(team.member(staff.id).status).isEqualTo(TeamMemberStatus.DISABLED)
        }

        @Test
        fun `cancels an invitation by disabling the invited member`() {
            // given
            val invited = team.invite(EmailAddress.of("anna@example.pl"), TeamRole.STAFF)

            // when
            team.disable(invited.id)

            // then
            assertThat(team.member(invited.id).status).isEqualTo(TeamMemberStatus.DISABLED)
        }

        @Test
        fun `rejects disabling the last active owner`() {
            // given
            val owner = activeMember("owner@example.pl", TeamRole.OWNER)
            team.invite(EmailAddress.of("invited-owner@example.pl"), TeamRole.OWNER)

            // when & then
            assertViolation("role") { team.disable(owner.id) }
        }

        @Test
        fun `allows disabling an owner when another owner is active`() {
            // given
            val owner = activeMember("owner@example.pl", TeamRole.OWNER)
            activeMember("second-owner@example.pl", TeamRole.OWNER)

            // when
            team.disable(owner.id)

            // then
            assertThat(team.member(owner.id).status).isEqualTo(TeamMemberStatus.DISABLED)
        }

        @Test
        fun `rejects disabling a member who is already disabled`() {
            // given
            activeMember("owner@example.pl", TeamRole.OWNER)
            val staff = activeMember("staff@example.pl", TeamRole.STAFF)
            team.disable(staff.id)

            // when & then
            assertViolation("status") { team.disable(staff.id) }
        }
    }

    @Nested
    inner class ChangeRole {

        @Test
        fun `promotes a staff member to owner`() {
            // given
            val staff = activeMember("staff@example.pl", TeamRole.STAFF)

            // when
            team.changeRole(staff.id, TeamRole.OWNER)

            // then
            assertThat(team.member(staff.id).role).isEqualTo(TeamRole.OWNER)
        }

        @Test
        fun `rejects demoting the last active owner`() {
            // given
            val owner = activeMember("owner@example.pl", TeamRole.OWNER)

            // when & then
            assertViolation("role") { team.changeRole(owner.id, TeamRole.STAFF) }
        }

        @Test
        fun `allows demoting an owner when another owner is active`() {
            // given
            val owner = activeMember("owner@example.pl", TeamRole.OWNER)
            activeMember("second-owner@example.pl", TeamRole.OWNER)

            // when
            team.changeRole(owner.id, TeamRole.STAFF)

            // then
            assertThat(team.member(owner.id).role).isEqualTo(TeamRole.STAFF)
        }

        @Test
        fun `allows demoting an invited owner when there is no active owner`() {
            // given
            val invitedOwner = team.invite(EmailAddress.of("owner@example.pl"), TeamRole.OWNER)

            // when
            team.changeRole(invitedOwner.id, TeamRole.STAFF)

            // then
            assertThat(team.member(invitedOwner.id).role).isEqualTo(TeamRole.STAFF)
        }
    }
}
