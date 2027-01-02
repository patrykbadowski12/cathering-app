package com.cateringplatform.account.infrastructure

import com.cateringplatform.account.domain.CustomerAccount
import com.cateringplatform.account.domain.CustomerAccountId
import com.cateringplatform.account.domain.CustomerAccountStatus
import com.cateringplatform.account.domain.DeliveryAddress
import com.cateringplatform.account.domain.PhoneNumber
import com.cateringplatform.shared.email.EmailAddress
import com.cateringplatform.shared.tenant.TenantId
import jakarta.persistence.CascadeType
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.OneToMany
import jakarta.persistence.OrderBy
import jakarta.persistence.PostLoad
import jakarta.persistence.PostPersist
import jakarta.persistence.Table
import jakarta.persistence.Transient
import org.springframework.data.domain.Persistable
import java.util.UUID

@Entity
@Table(name = "customer_accounts")
class CustomerAccountEntity(
    @Id
    private val id: UUID,
    private val tenantId: UUID,
    private val email: String,
    private var fullName: String,
    private var phone: String,
    private var street: String?,
    private var buildingNumber: String?,
    private var apartmentNumber: String?,
    private var postalCode: String?,
    private var city: String?,
    private var deliveryNotes: String?,
    @Enumerated(EnumType.STRING)
    private var status: CustomerAccountStatus,
    internal var version: Long,
    @OneToMany(cascade = [CascadeType.PERSIST], orphanRemoval = true)
    @JoinColumn(name = "customer_account_id", nullable = false, updatable = false)
    @OrderBy("id")
    private val householdMembers: MutableList<HouseholdMemberEntity>,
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

    fun toDomain() = CustomerAccount(
        id = CustomerAccountId(id),
        tenantId = TenantId(tenantId),
        email = EmailAddress.of(email),
        fullName = fullName,
        phone = PhoneNumber.of(phone),
        address = street?.let {
            DeliveryAddress.of(it, buildingNumber!!, apartmentNumber, postalCode!!, city!!, deliveryNotes)
        },
        status = status,
        householdMembers = householdMembers.map(HouseholdMemberEntity::toDomain),
        version = version,
    )

    internal fun updateFromDomain(account: CustomerAccount, newVersion: Long) {
        version = newVersion
        fullName = account.fullName
        phone = account.phone.value
        setAddress(account.address)
        status = account.status
        val domainMembers = account.householdMembers.associateBy { it.id.value }
        householdMembers.removeIf { it.getId() !in domainMembers }
        val existing = householdMembers.associateBy { it.getId() }
        account.householdMembers.forEach { member ->
            existing[member.id.value]?.update(member) ?: householdMembers.add(HouseholdMemberEntity.fromDomain(member))
        }
    }

    private fun setAddress(address: DeliveryAddress?) {
        street = address?.street
        buildingNumber = address?.buildingNumber
        apartmentNumber = address?.apartmentNumber
        postalCode = address?.postalCode
        city = address?.city
        deliveryNotes = address?.deliveryNotes
    }

    override fun toString(): String = "CustomerAccountEntity(id=$id)"

    companion object {
        fun fromDomain(account: CustomerAccount) = CustomerAccountEntity(
            id = account.id.value,
            tenantId = account.tenantId.value,
            email = account.email.value,
            fullName = account.fullName,
            phone = account.phone.value,
            street = null,
            buildingNumber = null,
            apartmentNumber = null,
            postalCode = null,
            city = null,
            deliveryNotes = null,
            status = account.status,
            version = account.version,
            householdMembers = account.householdMembers.map(HouseholdMemberEntity::fromDomain).toMutableList(),
        ).apply { setAddress(account.address) }
    }
}
