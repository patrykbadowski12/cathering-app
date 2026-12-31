package com.cateringplatform.account.infrastructure

import com.cateringplatform.account.domain.TeamMember
import com.cateringplatform.account.domain.TeamMemberId
import com.cateringplatform.account.domain.TeamMemberStatus
import com.cateringplatform.account.domain.TeamRole
import com.cateringplatform.shared.email.EmailAddress
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.util.UUID

@Entity
@Table(name = "team_members")
class TeamMemberEntity(
    @Id
    private val id: UUID,
    private val email: String,
    @Enumerated(EnumType.STRING)
    private var role: TeamRole,
    @Enumerated(EnumType.STRING)
    private var status: TeamMemberStatus,
) : AuditableEntity() {

    internal fun getId(): UUID = id

    fun toDomain() = TeamMember(
        id = TeamMemberId(id),
        email = EmailAddress.of(email),
        role = role,
        status = status,
    )

    internal fun update(member: TeamMember) {
        role = member.role
        status = member.status
    }

    companion object {
        fun fromDomain(member: TeamMember) = TeamMemberEntity(
            id = member.id.value,
            email = member.email.value,
            role = member.role,
            status = member.status,
        )
    }
}
