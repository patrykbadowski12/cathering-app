package com.cateringplatform.account.domain

data class DeliveryAddress private constructor(
    val street: String,
    val buildingNumber: String,
    val apartmentNumber: String?,
    val postalCode: String,
    val city: String,
    val deliveryNotes: String?,
) {
    override fun toString(): String = "DeliveryAddress(***)"

    companion object {
        const val MAX_STREET_LENGTH = 100
        const val MAX_NUMBER_LENGTH = 10
        const val MAX_CITY_LENGTH = 60
        const val MAX_NOTES_LENGTH = 500
        private val POSTAL_CODE = Regex("^(\\d{2})-?(\\d{3})$")

        fun of(
            street: String,
            buildingNumber: String,
            apartmentNumber: String?,
            postalCode: String,
            city: String,
            deliveryNotes: String?,
        ): DeliveryAddress {
            val postalCodeMatch = POSTAL_CODE.matchEntire(postalCode.trim())
                ?: throw InvalidCustomerAccountException("address.postalCode", "Postal code must look like 00-000")
            return DeliveryAddress(
                street = required("address.street", street, MAX_STREET_LENGTH),
                buildingNumber = required("address.buildingNumber", buildingNumber, MAX_NUMBER_LENGTH),
                apartmentNumber = optional("address.apartmentNumber", apartmentNumber, MAX_NUMBER_LENGTH),
                postalCode = "${postalCodeMatch.groupValues[1]}-${postalCodeMatch.groupValues[2]}",
                city = required("address.city", city, MAX_CITY_LENGTH),
                deliveryNotes = optional("address.deliveryNotes", deliveryNotes, MAX_NOTES_LENGTH),
            )
        }

        private fun required(field: String, value: String, maxLength: Int): String =
            optional(field, value, maxLength) ?: throw InvalidCustomerAccountException(field, "Must not be blank")

        private fun optional(field: String, value: String?, maxLength: Int): String? {
            val trimmed = value?.trim()?.takeIf { it.isNotEmpty() } ?: return null
            if (trimmed.length > maxLength) {
                throw InvalidCustomerAccountException(field, "Must have at most $maxLength characters")
            }
            return trimmed
        }
    }
}
