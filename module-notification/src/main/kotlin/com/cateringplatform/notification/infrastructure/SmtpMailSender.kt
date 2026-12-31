package com.cateringplatform.notification.infrastructure

import com.cateringplatform.notification.application.MailSender
import com.cateringplatform.notification.application.OutgoingMail
import org.slf4j.LoggerFactory
import org.springframework.mail.MailException
import org.springframework.mail.javamail.JavaMailSender
import org.springframework.mail.javamail.MimeMessageHelper
import org.thymeleaf.TemplateEngine
import org.thymeleaf.context.Context
import java.util.Locale

class SmtpMailSender(
    private val javaMailSender: JavaMailSender,
    private val templateEngine: TemplateEngine,
    private val properties: MailProperties,
) : MailSender {

    override fun send(mail: OutgoingMail) {
        val context = Context(MAIL_LOCALE, mail.variables)
        val message = javaMailSender.createMimeMessage()
        MimeMessageHelper(message, true, Charsets.UTF_8.name()).apply {
            setFrom(properties.from, properties.fromName)
            setTo(mail.to.value)
            setSubject(mail.subject)
            setText(
                templateEngine.process("${mail.template}.txt", context),
                templateEngine.process("${mail.template}.html", context),
            )
        }
        try {
            javaMailSender.send(message)
        } catch (exception: MailException) {
            logger.error("Failed to send mail '{}'", mail.template, exception)
        }
    }

    private companion object {
        val MAIL_LOCALE: Locale = Locale.forLanguageTag("pl")
        val logger = LoggerFactory.getLogger(SmtpMailSender::class.java)
    }
}
