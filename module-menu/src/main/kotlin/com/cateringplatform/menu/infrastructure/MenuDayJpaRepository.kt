package com.cateringplatform.menu.infrastructure

import org.springframework.data.jpa.repository.EntityGraph
import org.springframework.data.jpa.repository.JpaRepository
import java.time.LocalDate
import java.util.UUID

interface MenuDayJpaRepository : JpaRepository<MenuDayEntity, UUID> {
    @EntityGraph(attributePaths = ["meals"])
    fun findByIdAndTenantId(id: UUID, tenantId: UUID): MenuDayEntity?

    @EntityGraph(attributePaths = ["meals"])
    fun findByTenantIdAndDietIdAndMenuDate(tenantId: UUID, dietId: UUID, menuDate: LocalDate): MenuDayEntity?

    @EntityGraph(attributePaths = ["meals"])
    fun findAllByTenantIdAndDietIdAndMenuDateBetweenOrderByMenuDate(
        tenantId: UUID,
        dietId: UUID,
        from: LocalDate,
        to: LocalDate,
    ): List<MenuDayEntity>
}
