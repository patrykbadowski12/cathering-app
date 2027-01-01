package com.cateringplatform.notification.infrastructure

import com.cateringplatform.account.domain.ActivationLinkIssued
import com.cateringplatform.account.domain.LoginCodeIssued
import com.cateringplatform.notification.application.MailSender
import com.cateringplatform.notification.application.OutgoingMail
import org.springframework.transaction.event.TransactionPhase
import org.springframework.transaction.event.TransactionalEventListener
import java.time.Clock
import java.time.format.DateTimeFormatter
import java.util.Locale

class AccountMailListener(
    private val mailSender: MailSender,
    private val properties: MailProperties,
    private val clock: Clock,
) {

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    fun onActivationLinkIssued(event: ActivationLinkIssued) {
        mailSender.send(
            OutgoingMail(
                to = event.email,
                subject = "Aktywuj konto",
                template = "account-activation",
                variables = mapOf(
                    "activationUrl" to "${properties.linkBaseUrl}/aktywacja?token=${event.token.value}",
                    "expiresAt" to EXPIRY_FORMAT.format(event.expiresAt.atZone(clock.zone)),
                ),
            ),
        )
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    fun onLoginCodeIssued(event: LoginCodeIssued) {
        mailSender.send(
            OutgoingMail(
                to = event.email,
                subject = "Twój kod logowania",
                template = "login-code",
                variables = mapOf(
                    "code" to event.code,
                    "expiresAt" to TIME_FORMAT.format(event.expiresAt.atZone(clock.zone)),
                ),
            ),
        )
    }

    private companion object {
        val TIME_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm", Locale.forLanguageTag("pl"))
        val EXPIRY_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern(
            "d MMMM yyyy, HH:mm",
            Locale.forLanguageTag("pl"),
        )
    }
}
