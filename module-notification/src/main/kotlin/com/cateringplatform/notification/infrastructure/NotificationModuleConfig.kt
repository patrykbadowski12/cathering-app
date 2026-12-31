package com.cateringplatform.notification.infrastructure

import com.cateringplatform.notification.application.MailSender
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.mail.javamail.JavaMailSender
import java.time.Clock

@Configuration
class NotificationModuleConfig {

    @Bean
    fun smtpMailSender(javaMailSender: JavaMailSender, properties: MailProperties): MailSender =
        SmtpMailSender(javaMailSender, mailTemplateEngine(), properties)

    @Bean
    fun accountMailListener(mailSender: MailSender, properties: MailProperties, clock: Clock) =
        AccountMailListener(mailSender, properties, clock)
}
