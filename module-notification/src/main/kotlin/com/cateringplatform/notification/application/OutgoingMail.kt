package com.cateringplatform.notification.application

data class OutgoingMail(
    val to: String,
    val subject: String,
    val template: String,
    val variables: Map<String, Any?> = emptyMap(),
)
