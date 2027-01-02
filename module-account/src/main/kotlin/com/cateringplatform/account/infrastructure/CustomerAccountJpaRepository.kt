package com.cateringplatform.account.infrastructure

import org.springframework.data.jpa.repository.EntityGraph
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Modifying
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository
import java.util.UUID

@Repository
interface CustomerAccountJpaRepository : JpaRepository<CustomerAccountEntity, UUID> {
    @EntityGraph(attributePaths = ["householdMembers"])
    fun findWithHouseholdMembersByTenantIdAndId(tenantId: UUID, id: UUID): CustomerAccountEntity?

    @EntityGraph(attributePaths = ["householdMembers"])
    fun findByTenantIdAndEmail(tenantId: UUID, email: String): CustomerAccountEntity?

    @Modifying
    @Query(
        "UPDATE CustomerAccountEntity account SET account.version = account.version + 1 " +
            "WHERE account.id = :id AND account.version = :version",
    )
    fun incrementVersion(id: UUID, version: Long): Int
}
