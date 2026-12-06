package com.cateringplatform.diet.infrastructure

import org.springframework.data.jpa.repository.EntityGraph
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository
import java.util.UUID

@Repository
interface DietJpaRepository : JpaRepository<DietEntity, UUID> {
    @EntityGraph(attributePaths = ["dietVariants"])
    fun findByIdAndTenantId(id: UUID, tenantId: UUID): DietEntity?

    @EntityGraph(attributePaths = ["dietVariants"])
    fun findAllByTenantId(tenantId: UUID): List<DietEntity>

    @EntityGraph(attributePaths = ["dietVariants"])
    fun findBySlugAndTenantId(slug: String, tenantId: UUID): DietEntity?

    fun existsBySlugAndTenantId(slug: String, tenantId: UUID): Boolean
}
