package com.cateringplatform.account.domain

import com.cateringplatform.shared.email.EmailAddress
import com.cateringplatform.shared.id.Ids

class TeamMember internal constructor(
    val id: TeamMemberId,
    val email: EmailAddress,
    role: TeamRole,
    status: TeamMemberStatus,
) {
    var role: TeamRole = role
        private set
    var status: TeamMemberStatus = status
        private set

    val isActiveOwner: Boolean
        get() = role == TeamRole.OWNER && status == TeamMemberStatus.ACTIVE

    internal fun activate() {
        if (status != TeamMemberStatus.INVITED) {
            throw InvalidTeamException("status", "Only an invited team member can be activated")
        }
        status = TeamMemberStatus.ACTIVE
    }

    internal fun disable() {
        if (status == TeamMemberStatus.DISABLED) {
            throw InvalidTeamException("status", "Team member is already disabled")
        }
        status = TeamMemberStatus.DISABLED
    }

    internal fun changeRole(role: TeamRole) {
        this.role = role
    }

    internal companion object {
        fun invite(email: EmailAddress, role: TeamRole) = TeamMember(
            id = TeamMemberId(Ids.uuidV7()),
            email = email,
            role = role,
            status = TeamMemberStatus.INVITED,
        )
    }
}
