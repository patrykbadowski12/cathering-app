package com.cateringplatform.notification.application

interface MailSender {
    fun send(mail: OutgoingMail)
}
