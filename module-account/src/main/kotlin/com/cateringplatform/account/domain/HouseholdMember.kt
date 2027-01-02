package com.cateringplatform.account.domain

import com.cateringplatform.shared.id.Ids
import java.util.UUID

data class HouseholdMemberId(val value: UUID)

class HouseholdMember internal constructor(
    val id: HouseholdMemberId,
    name: String,
) {
    var name: String = validName(name)
        private set

    internal fun rename(name: String) {
        this.name = validName(name)
    }

    internal companion object {
        const val MAX_NAME_LENGTH = 50

        fun create(name: String) = HouseholdMember(HouseholdMemberId(Ids.uuidV7()), name)

        private fun validName(name: String): String {
            val trimmed = name.trim()
            if (trimmed.isEmpty() || trimmed.length > MAX_NAME_LENGTH) {
                throw InvalidCustomerAccountException(
                    "householdMember.name",
                    "Name must have 1 to $MAX_NAME_LENGTH characters",
                )
            }
            return trimmed
        }
    }
}
