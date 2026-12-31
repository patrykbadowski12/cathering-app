package com.cateringplatform.notification.infrastructure

import org.springframework.boot.context.properties.ConfigurationProperties

@ConfigurationProperties(prefix = "catering.mail")
data class MailProperties(
    val from: String,
    val fromName: String,
    val linkBaseUrl: String,
)
