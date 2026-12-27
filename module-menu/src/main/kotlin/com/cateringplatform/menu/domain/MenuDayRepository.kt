package com.cateringplatform.menu.domain

import com.cateringplatform.shared.diet.DietId
import com.cateringplatform.shared.tenant.TenantId
import java.time.LocalDate

interface MenuDayRepository {
    fun save(menuDay: MenuDay): MenuDay
    fun findByDate(tenantId: TenantId, dietId: DietId, date: LocalDate): MenuDay?
    fun findAllBetween(tenantId: TenantId, dietId: DietId, from: LocalDate, to: LocalDate): List<MenuDay>
    fun delete(menuDay: MenuDay)
}
