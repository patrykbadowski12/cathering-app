package com.cateringplatform.diet.infrastructure

import com.cateringplatform.diet.domain.DietState
import com.cateringplatform.diet.domain.DietVariant
import com.cateringplatform.diet.domain.DietVariantId
import com.cateringplatform.shared.money.Money
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.util.UUID

@Entity
@Table(name = "diet_variants")
class DietVariantEntity(
    @Id
    private val id: UUID,
    private val kcal: Int,
    private var price: Long,
    @Enumerated(EnumType.STRING)
    private var state: DietState,
) : AuditableEntity() {

    companion object {
        fun fromDomain(dietVariant: DietVariant) = DietVariantEntity(
            id = dietVariant.id.value,
            kcal = dietVariant.kcal,
            price = dietVariant.price.amount,
            state = dietVariant.state,
        )
    }

    fun toDomain() = DietVariant(
        id = DietVariantId(this.id),
        kcal = this.kcal,
        price = Money(this.price),
        state = this.state,
    )

    internal fun update(state: DietState, price: Long) {
        this.state = state
        this.price = price
    }

    internal fun getId(): UUID = id
}
