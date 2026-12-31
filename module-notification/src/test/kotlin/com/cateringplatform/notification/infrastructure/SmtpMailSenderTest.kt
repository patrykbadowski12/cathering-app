package com.cateringplatform.notification.infrastructure

import com.cateringplatform.notification.application.OutgoingMail
import com.cateringplatform.shared.email.EmailAddress
import com.icegreen.greenmail.junit5.GreenMailExtension
import com.icegreen.greenmail.util.ServerSetupTest
import jakarta.mail.Multipart
import jakarta.mail.Part
import jakarta.mail.internet.InternetAddress
import jakarta.mail.internet.MimeMessage
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.extension.RegisterExtension
import org.springframework.mail.javamail.JavaMailSenderImpl
import java.net.ServerSocket
import kotlin.test.assertContains
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class SmtpMailSenderTest {

    @RegisterExtension
    @JvmField
    val greenMail = GreenMailExtension(ServerSetupTest.SMTP)

    @Test
    fun `sends a mail with text and html parts rendered from the template`() {
        // given
        val sender = senderOnPort(greenMail.smtp.port)

        // when
        sender.send(
            OutgoingMail(
                to = EmailAddress.of("anna@example.com"),
                subject = "Witaj w cateringu",
                template = "test-mail",
                variables = mapOf("name" to "Anna"),
            ),
        )

        // then
        val message = greenMail.receivedMessages.single()
        val from = message.from.single() as InternetAddress
        assertEquals("no-reply@catering.test", from.address)
        assertEquals("Catering Test", from.personal)
        assertEquals("anna@example.com", message.allRecipients.single().toString())
        assertEquals("Witaj w cateringu", message.subject)
        assertEquals("Hello Anna!", textPart(message, "text/plain").trim())
        assertContains(textPart(message, "text/html"), "Hello <span>Anna</span>!")
    }

    @Test
    fun `escapes variables in the html part`() {
        // given
        val sender = senderOnPort(greenMail.smtp.port)

        // when
        sender.send(
            OutgoingMail(
                to = EmailAddress.of("anna@example.com"),
                subject = "Test",
                template = "test-mail",
                variables = mapOf("name" to "<b>Anna</b>"),
            ),
        )

        // then
        val html = textPart(greenMail.receivedMessages.single(), "text/html")
        assertContains(html, "&lt;b&gt;Anna&lt;/b&gt;")
    }

    @Test
    fun `does not throw when the smtp server is unavailable`() {
        // given
        val closedPort = ServerSocket(0).use { it.localPort }
        val sender = senderOnPort(closedPort)

        // when
        sender.send(OutgoingMail(to = EmailAddress.of("anna@example.com"), subject = "Test", template = "test-mail"))

        // then
        assertTrue(greenMail.receivedMessages.isEmpty())
    }

    private fun senderOnPort(port: Int) = SmtpMailSender(
        javaMailSender = JavaMailSenderImpl().apply {
            host = "127.0.0.1"
            this.port = port
        },
        templateEngine = mailTemplateEngine(),
        properties = MailProperties(
            from = "no-reply@catering.test",
            fromName = "Catering Test",
            linkBaseUrl = "http://localhost:5173",
        ),
    )

    private fun textPart(message: MimeMessage, mimeType: String): String =
        leafParts(message).single { it.isMimeType(mimeType) }.content as String

    private fun leafParts(part: Part): List<Part> = if (part.isMimeType("multipart/*")) {
        val multipart = part.content as Multipart
        (0 until multipart.count).flatMap { index -> leafParts(multipart.getBodyPart(index)) }
    } else {
        listOf(part)
    }
}
