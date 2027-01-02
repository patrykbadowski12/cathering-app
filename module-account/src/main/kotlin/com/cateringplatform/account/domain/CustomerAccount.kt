package com.cateringplatform.account.domain

import com.cateringplatform.shared.email.EmailAddress
import com.cateringplatform.shared.id.Ids
import com.cateringplatform.shared.tenant.TenantId
import java.util.UUID

data class CustomerAccountId(val value: UUID)

enum class CustomerAccountStatus {
    INACTIVE,
    ACTIVE,
}

class CustomerAccount internal constructor(
    val id: CustomerAccountId,
    val tenantId: TenantId,
    val email: EmailAddress,
    fullName: String,
    phone: PhoneNumber,
    address: DeliveryAddress?,
    status: CustomerAccountStatus,
    householdMembers: List<HouseholdMember>,
    val version: Long,
) {
    var fullName: String = validFullName(fullName)
        private set
    var phone: PhoneNumber = phone
        private set
    var address: DeliveryAddress? = address
        private set
    var status: CustomerAccountStatus = status
        private set

    private val _householdMembers: MutableList<HouseholdMember> = householdMembers.toMutableList()

    val householdMembers: List<HouseholdMember>
        get() = _householdMembers.toList()

    fun householdMember(memberId: HouseholdMemberId): HouseholdMember =
        _householdMembers.find { it.id == memberId } ?: throw HouseholdMemberNotFoundException(memberId)

    fun activate() {
        if (status != CustomerAccountStatus.INACTIVE) {
            throw InvalidCustomerAccountException("status", "Only an inactive customer account can be activated")
        }
        status = CustomerAccountStatus.ACTIVE
    }

    fun changeContactDetails(fullName: String, phone: PhoneNumber) {
        this.fullName = validFullName(fullName)
        this.phone = phone
    }

    fun changeAddress(address: DeliveryAddress?) {
        this.address = address
    }

    fun addHouseholdMember(name: String): HouseholdMember {
        if (_householdMembers.size >= MAX_HOUSEHOLD_MEMBERS) {
            throw InvalidCustomerAccountException(
                "householdMembers",
                "Account can have at most $MAX_HOUSEHOLD_MEMBERS household members",
            )
        }
        return HouseholdMember.create(name).also {
            ensureUniqueName(it.name)
            _householdMembers.add(it)
        }
    }

    fun renameHouseholdMember(memberId: HouseholdMemberId, name: String) {
        val member = householdMember(memberId)
        ensureUniqueName(name.trim(), except = member)
        member.rename(name)
    }

    fun removeHouseholdMember(memberId: HouseholdMemberId) {
        val member = householdMember(memberId)
        if (_householdMembers.size == 1) {
            throw InvalidCustomerAccountException("householdMembers", "Account must keep at least one household member")
        }
        _householdMembers.remove(member)
    }

    private fun ensureUniqueName(name: String, except: HouseholdMember? = null) {
        if (_householdMembers.any { it !== except && it.name.equals(name, ignoreCase = true) }) {
            throw InvalidCustomerAccountException(
                "householdMember.name",
                "Household member with this name already exists",
            )
        }
    }

    companion object {
        const val MAX_FULL_NAME_LENGTH = 100
        const val MAX_HOUSEHOLD_MEMBERS = 10

        fun create(
            tenantId: TenantId,
            email: EmailAddress,
            fullName: String,
            phone: PhoneNumber,
            address: DeliveryAddress?,
        ): CustomerAccount {
            val validFullName = validFullName(fullName)
            return CustomerAccount(
                id = CustomerAccountId(Ids.uuidV7()),
                tenantId = tenantId,
                email = email,
                fullName = validFullName,
                phone = phone,
                address = address,
                status = CustomerAccountStatus.INACTIVE,
                householdMembers = listOf(HouseholdMember.create(validFullName.substringBefore(' '))),
                version = 0,
            )
        }

        private fun validFullName(fullName: String): String {
            val trimmed = fullName.trim().replace(Regex("\\s+"), " ")
            if (trimmed.isEmpty() || trimmed.length > MAX_FULL_NAME_LENGTH) {
                throw InvalidCustomerAccountException(
                    "fullName",
                    "Full name must have 1 to $MAX_FULL_NAME_LENGTH characters",
                )
            }
            return trimmed
        }
    }
}
