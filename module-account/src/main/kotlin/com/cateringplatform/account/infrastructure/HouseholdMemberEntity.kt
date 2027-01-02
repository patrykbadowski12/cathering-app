package com.cateringplatform.account.infrastructure

import com.cateringplatform.account.domain.HouseholdMember
import com.cateringplatform.account.domain.HouseholdMemberId
import jakarta.persistence.Entity
import jakarta.persistence.Id
import jakarta.persistence.Table
import java.util.UUID

@Entity
@Table(name = "household_members")
class HouseholdMemberEntity(
    @Id
    private val id: UUID,
    private var name: String,
) : AuditableEntity() {

    internal fun getId(): UUID = id

    fun toDomain() = HouseholdMember(HouseholdMemberId(id), name)

    internal fun update(member: HouseholdMember) {
        name = member.name
    }

    override fun toString(): String = "HouseholdMemberEntity(id=$id)"

    companion object {
        fun fromDomain(member: HouseholdMember) = HouseholdMemberEntity(member.id.value, member.name)
    }
}
