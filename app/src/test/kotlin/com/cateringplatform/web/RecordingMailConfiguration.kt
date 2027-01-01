package com.cateringplatform.web

import com.cateringplatform.notification.application.MailSender
import com.cateringplatform.notification.application.OutgoingMail
import org.springframework.boot.test.context.TestConfiguration
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Primary

class RecordingMailSender : MailSender {
    val sent = mutableListOf<OutgoingMail>()

    override fun send(mail: OutgoingMail) {
        sent.add(mail)
    }
}

@TestConfiguration(proxyBeanMethods = false)
class RecordingMailConfiguration {
    @Bean
    @Primary
    fun recordingMailSender() = RecordingMailSender()
}
