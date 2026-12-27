package com.cateringplatform.menu.application

import com.cateringplatform.menu.domain.MenuDay
import com.cateringplatform.menu.domain.MenuDayId
import com.cateringplatform.menu.domain.MenuDayRepository
import com.cateringplatform.shared.diet.DietId
import com.cateringplatform.shared.tenant.TenantId
import java.time.LocalDate

class InMemoryMenuDayRepository : MenuDayRepository {

    private val days = LinkedHashMap<MenuDayId, MenuDay>()

    override fun save(menuDay: MenuDay): MenuDay {
        days[menuDay.id] = menuDay
        return menuDay
    }

    override fun findByDate(tenantId: TenantId, dietId: DietId, date: LocalDate): MenuDay? =
        days.values.find { it.tenantId == tenantId && it.dietId == dietId && it.date == date }

    override fun findAllBetween(tenantId: TenantId, dietId: DietId, from: LocalDate, to: LocalDate): List<MenuDay> =
        days.values
            .filter { it.tenantId == tenantId && it.dietId == dietId && it.date in from..to }
            .sortedBy { it.date }

    override fun delete(menuDay: MenuDay) {
        days.remove(menuDay.id)
    }

    fun clear() = days.clear()
}
