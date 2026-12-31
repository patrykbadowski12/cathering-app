package com.cateringplatform.account.infrastructure

import com.cateringplatform.account.application.TeamConcurrentlyModifiedException
import com.cateringplatform.account.domain.Team
import com.cateringplatform.account.domain.TeamRepository
import com.cateringplatform.shared.tenant.TenantId
import org.springframework.stereotype.Repository
import org.springframework.transaction.annotation.Transactional

@Repository
class TeamRepositoryImpl(private val teamJpaRepository: TeamJpaRepository) : TeamRepository {

    @Transactional
    override fun save(team: Team): Team {
        if (!teamJpaRepository.existsById(team.id.value)) {
            return teamJpaRepository.saveAndFlush(TeamEntity.fromDomain(team)).toDomain()
        }
        if (teamJpaRepository.incrementVersion(team.id.value, team.version) == 0) {
            throw TeamConcurrentlyModifiedException(team.id)
        }
        val entity = checkNotNull(teamJpaRepository.findWithMembersById(team.id.value))
        entity.updateFromDomain(team, newVersion = team.version + 1)
        teamJpaRepository.flush()
        return entity.toDomain()
    }

    override fun findByTenantId(tenantId: TenantId): Team? =
        teamJpaRepository.findByTenantId(tenantId.value)?.toDomain()
}
