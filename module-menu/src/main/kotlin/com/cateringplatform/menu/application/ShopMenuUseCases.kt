package com.cateringplatform.menu.application

import com.cateringplatform.diet.domain.Diet
import com.cateringplatform.diet.domain.DietRepository
import com.cateringplatform.menu.domain.Meal
import com.cateringplatform.menu.domain.MenuDayRepository
import com.cateringplatform.menu.domain.MenuPeriod
import com.cateringplatform.shared.error.DomainValidationException
import com.cateringplatform.shared.tenant.TenantId
import org.springframework.transaction.annotation.Transactional
import java.time.LocalDate

class ShopMenuDietNotFoundException(slug: String) : RuntimeException("Diet '$slug' not found")

class UnavailableKcalException(
    kcal: Int,
    available: List<Int>,
) : DomainValidationException("kcal", "Diet has no active variant with $kcal kcal, available: $available")

data class ShopMenu(
    val period: MenuPeriod,
    val kcal: Int,
    val days: List<ShopMenuDay>,
)

data class ShopMenuDay(
    val date: LocalDate,
    val meals: List<Meal>,
)

@Transactional(readOnly = true)
class GetShopMenuUseCase(
    private val menuDays: MenuDayRepository,
    private val diets: DietRepository,
) {
    fun execute(slug: String, period: MenuPeriod, kcal: Int?, tenantId: TenantId): ShopMenu {
        val diet = diets.findBySlugAndTenantId(slug, tenantId)?.takeIf { it.isVisibleInShop }
            ?: throw ShopMenuDietNotFoundException(slug)
        val chosenKcal = chooseKcal(diet, kcal)
        val days = menuDays.findAllBetween(tenantId, diet.id, period.from, period.to)
            .map { ShopMenuDay(it.date, it.scaledTo(chosenKcal)) }
        return ShopMenu(period, chosenKcal, days)
    }

    private fun chooseKcal(diet: Diet, requested: Int?): Int {
        val available = diet.activeVariants.map { it.kcal }.sorted()
        if (requested == null) {
            return checkNotNull(available.firstOrNull()) {
                "Diet ${diet.id.value} is shown in shop without active variant"
            }
        }
        if (requested !in available) {
            throw UnavailableKcalException(requested, available)
        }
        return requested
    }
}
