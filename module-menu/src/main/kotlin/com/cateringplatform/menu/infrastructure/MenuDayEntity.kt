package com.cateringplatform.menu.infrastructure

import com.cateringplatform.menu.domain.MenuDay
import com.cateringplatform.menu.domain.MenuDayId
import com.cateringplatform.shared.diet.DietId
import com.cateringplatform.shared.tenant.TenantId
import jakarta.persistence.CollectionTable
import jakarta.persistence.Column
import jakarta.persistence.ElementCollection
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.PostLoad
import jakarta.persistence.PostPersist
import jakarta.persistence.Table
import jakarta.persistence.Transient
import org.springframework.data.domain.Persistable
import java.time.LocalDate
import java.util.UUID

@Entity
@Table(name = "menu_days")
class MenuDayEntity(
    @Id
    private val id: UUID,
    private val tenantId: UUID,
    private val dietId: UUID,
    @Column(name = "menu_date")
    private val menuDate: LocalDate,
    @ElementCollection
    @CollectionTable(name = "menu_day_meals", joinColumns = [JoinColumn(name = "menu_day_id")])
    private val meals: MutableList<MealEmbeddable>,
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

    fun toDomain() = MenuDay(
        id = MenuDayId(id),
        tenantId = TenantId(tenantId),
        dietId = DietId(dietId),
        date = menuDate,
        meals = meals.map(MealEmbeddable::toDomain),
    )

    internal fun updateFromDomain(menuDay: MenuDay) {
        val incoming = menuDay.meals.map(MealEmbeddable::fromDomain)
        if (incoming.toSet() != meals.toSet()) {
            meals.clear()
            meals.addAll(incoming)
            markModified()
        }
    }

    companion object {
        fun fromDomain(menuDay: MenuDay) = MenuDayEntity(
            id = menuDay.id.value,
            tenantId = menuDay.tenantId.value,
            dietId = menuDay.dietId.value,
            menuDate = menuDay.date,
            meals = menuDay.meals.map(MealEmbeddable::fromDomain).toMutableList(),
        )
    }
}
