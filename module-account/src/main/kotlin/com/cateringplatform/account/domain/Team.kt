package com.cateringplatform.account.domain

import com.cateringplatform.shared.email.EmailAddress
import com.cateringplatform.shared.id.Ids
import com.cateringplatform.shared.tenant.TenantId

class Team internal constructor(
    val id: TeamId,
    val tenantId: TenantId,
    members: List<TeamMember>,
    val version: Long,
) {
    private val _members: MutableList<TeamMember> = members.toMutableList()

    val members: List<TeamMember>
        get() = _members.toList()

    fun member(memberId: TeamMemberId): TeamMember =
        _members.find { it.id == memberId } ?: throw TeamMemberNotFoundException(memberId)

    fun memberByEmail(email: EmailAddress): TeamMember? = _members.find { it.email == email }

    fun invite(email: EmailAddress, role: TeamRole): TeamMember {
        if (memberByEmail(email) != null) {
            throw InvalidTeamException("email", "Team member with this email already exists")
        }
        return TeamMember.invite(email, role).also(_members::add)
    }

    fun activate(memberId: TeamMemberId) {
        member(memberId).activate()
    }

    fun disable(memberId: TeamMemberId) {
        val member = member(memberId)
        ensureNotLastActiveOwner(member)
        member.disable()
    }

    fun changeRole(memberId: TeamMemberId, role: TeamRole) {
        val member = member(memberId)
        if (role != TeamRole.OWNER) {
            ensureNotLastActiveOwner(member)
        }
        member.changeRole(role)
    }

    private fun ensureNotLastActiveOwner(member: TeamMember) {
        if (member.isActiveOwner && _members.count { it.isActiveOwner } == 1) {
            throw InvalidTeamException("role", "Team must keep at least one active owner")
        }
    }

    companion object {
        fun create(tenantId: TenantId) = Team(
            id = TeamId(Ids.uuidV7()),
            tenantId = tenantId,
            members = emptyList(),
            version = 0,
        )
    }
}
