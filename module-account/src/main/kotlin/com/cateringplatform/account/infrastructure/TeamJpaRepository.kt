package com.cateringplatform.account.infrastructure

import org.springframework.data.jpa.repository.EntityGraph
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository
import java.util.UUID

@Repository
interface TeamJpaRepository : JpaRepository<TeamEntity, UUID> {
    @EntityGraph(attributePaths = ["members"])
    fun findWithMembersById(id: UUID): TeamEntity?

    @EntityGraph(attributePaths = ["members"])
    fun findByTenantId(tenantId: UUID): TeamEntity?

    @Modifying
    @Query("UPDATE TeamEntity team SET team.version = team.version + 1 WHERE team.id = :id AND team.version = :version")
    fun incrementVersion(id: UUID, version: Long): Int
}
