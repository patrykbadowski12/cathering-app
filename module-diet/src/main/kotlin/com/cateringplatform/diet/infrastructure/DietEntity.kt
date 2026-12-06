package com.cateringplatform.diet.infrastructure

import com.cateringplatform.diet.domain.Diet
import com.cateringplatform.diet.domain.DietId
import com.cateringplatform.diet.domain.DietState
import com.cateringplatform.shared.tenant.TenantId
import jakarta.persistence.CascadeType
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.OneToMany
import jakarta.persistence.PostLoad
import jakarta.persistence.PostPersist
import jakarta.persistence.Table
import jakarta.persistence.Transient
import org.springframework.data.domain.Persistable
import java.util.UUID

@Entity
@Table(name = "diets")
class DietEntity(
    @Id
    private val id: UUID,
    private val tenantId: UUID,
    private var name: String,
    @Enumerated(EnumType.STRING)
    private var state: DietState,
    private val slug: String,
    private var description: String,
    @OneToMany(cascade = [CascadeType.PERSIST], orphanRemoval = true)
    @JoinColumn(name = "diet_id", nullable = false, updatable = false)
    private val dietVariants: MutableSet<DietVariantEntity>,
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

    companion object {
        fun fromDomain(diet: Diet) = DietEntity(
            id = diet.id.value,
            tenantId = diet.tenantId.value,
            name = diet.name,
            state = diet.state,
            slug = diet.slug,
            description = diet.description,
            dietVariants = diet.dietVariants
                .map { DietVariantEntity.fromDomain(it) }
                .toMutableSet(),
        )
    }

    fun toDomain() = Diet(
        id = DietId(this.id),
        tenantId = TenantId(this.tenantId),
        name = this.name,
        state = this.state,
        slug = this.slug,
        description = this.description,
        dietVariants = this.dietVariants.map(DietVariantEntity::toDomain),
    )

    internal fun updateEntityFromDomain(diet: Diet) {
        this.name = diet.name
        this.state = diet.state
        this.description = diet.description

        val incomingVariants = diet.dietVariants.associateBy { it.id.value }
        val entityVariants = this.dietVariants.associateBy { it.getId() }

        this.dietVariants.removeAll { it.getId() !in incomingVariants.keys }
        this.dietVariants.forEach { variant ->
            incomingVariants[variant.getId()]
                ?.let { variant.update(it.state, it.price.amount) }
        }

        incomingVariants.filter { it.key !in entityVariants.keys }
            .mapTo(this.dietVariants) {
                DietVariantEntity.fromDomain(it.value)
            }
    }
}
