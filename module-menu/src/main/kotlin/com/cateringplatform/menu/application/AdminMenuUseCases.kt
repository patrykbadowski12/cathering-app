package com.cateringplatform.menu.application

import com.cateringplatform.diet.domain.DietRepository
import com.cateringplatform.menu.domain.MenuDay
import com.cateringplatform.menu.domain.MenuDayRepository
import com.cateringplatform.menu.domain.MenuPeriod
import com.cateringplatform.shared.diet.DietId
import com.cateringplatform.shared.tenant.TenantId
import org.springframework.transaction.annotation.Transactional
import java.time.Clock
import java.time.LocalDate

@Transactional(readOnly = true)
class GetDietMenuUseCase(
    private val menuDays: MenuDayRepository,
    private val diets: DietRepository,
) {
    fun execute(dietId: DietId, period: MenuPeriod, tenantId: TenantId): List<MenuDay> {
        diets.ensureOwned(dietId, tenantId)
        return menuDays.findAllBetween(tenantId, dietId, period.from, period.to)
    }
}

@Transactional
class SaveMenuDayUseCase(
    private val menuDays: MenuDayRepository,
    private val diets: DietRepository,
    private val clock: Clock,
) {
    fun execute(command: SaveMenuDayCommand, tenantId: TenantId): MenuDay {
        diets.ensureOwned(command.dietId, tenantId)
        val today = LocalDate.now(clock)
        val menuDay = menuDays.findByDate(tenantId, command.dietId, command.date)
            ?.apply { replaceMeals(command.meals, today) }
            ?: MenuDay.create(tenantId, command.dietId, command.date, command.meals, today)
        return menuDays.save(menuDay)
    }
}

@Transactional
class DeleteMenuDayUseCase(
    private val menuDays: MenuDayRepository,
    private val diets: DietRepository,
    private val clock: Clock,
) {
    fun execute(dietId: DietId, date: LocalDate, tenantId: TenantId) {
        diets.ensureOwned(dietId, tenantId)
        MenuDay.ensureEditable(date, LocalDate.now(clock))
        val menuDay = menuDays.findByDate(tenantId, dietId, date) ?: throw MenuDayNotFoundException(dietId, date)
        menuDays.delete(menuDay)
    }
}
