package com.cateringplatform.notification.application

import com.cateringplatform.shared.email.EmailAddress

data class OutgoingMail(
    val to: EmailAddress,
    val subject: String,
    val template: String,
    val variables: Map<String, Any?> = emptyMap(),
) {
    override fun toString(): String = "OutgoingMail(template=$template)"
}
