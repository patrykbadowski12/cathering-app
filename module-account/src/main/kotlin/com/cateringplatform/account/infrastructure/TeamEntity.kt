package com.cateringplatform.account.infrastructure

import com.cateringplatform.account.domain.Team
import com.cateringplatform.account.domain.TeamId
import com.cateringplatform.shared.tenant.TenantId
import jakarta.persistence.CascadeType
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.OneToMany
import jakarta.persistence.PostLoad
import jakarta.persistence.PostPersist
import jakarta.persistence.Table
import jakarta.persistence.Transient
import org.springframework.data.domain.Persistable
import java.util.UUID

@Entity
@Table(name = "teams")
class TeamEntity(
    @Id
    private val id: UUID,
    private val tenantId: UUID,
    private var version: Long,
    @OneToMany(cascade = [CascadeType.PERSIST], orphanRemoval = true)
    @JoinColumn(name = "team_id", nullable = false, updatable = false)
    private val members: MutableList<TeamMemberEntity>,
) : AuditableEntity(),
    Persistable<UUID> {

    @Transient
    private var newEntity: Boolean = true

    override fun getId(): UUID = id
    override fun isNew(): Boolean = newEntity

    @PostPersist
    @PostLoad
    private fun markNotNew() {
        newEntity = false
    }

    fun toDomain() = Team(
        id = TeamId(id),
        tenantId = TenantId(tenantId),
        members = members.map(TeamMemberEntity::toDomain),
        version = version,
    )

    internal fun updateFromDomain(team: Team, newVersion: Long) {
        version = newVersion
        val existing = members.associateBy { it.getId() }
        team.members.forEach { member ->
            existing[member.id.value]?.update(member) ?: members.add(TeamMemberEntity.fromDomain(member))
        }
    }

    companion object {
        fun fromDomain(team: Team) = TeamEntity(
            id = team.id.value,
            tenantId = team.tenantId.value,
            version = team.version,
            members = team.members.map(TeamMemberEntity::fromDomain).toMutableList(),
        )
    }
}
