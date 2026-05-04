package org.example

import jakarta.mail.Authenticator
import jakarta.mail.Message
import jakarta.mail.PasswordAuthentication
import jakarta.mail.Session
import jakarta.mail.Transport
import jakarta.mail.internet.InternetAddress
import jakarta.mail.internet.MimeBodyPart
import jakarta.mail.internet.MimeMessage
import jakarta.mail.internet.MimeMultipart
import java.util.Properties

/**
 * Provides functionality for sending emails via SMTP
 * This includes:
 * - Sending password reset emails
 */
object EmailService {

    // The email that will be sending out password reset links.
    private const val EMAIL = "TheMosaicoStore@gmail.com"
    private const val PASSWORD = "qkxq okxv icxi dzxq"

    private val smtpProperties = Properties().apply {
        put("mail.smtp.host", "smtp.gmail.com")
        put("mail.smtp.starttls.enable", "true")
        put("mail.smtp.auth", "true")
        put("mail.smtp.port", "587")
    }

    /**
     * Mail session used to send emails through SMTP
     *
     * Uses Gmail SMTP with authentification enabled
     * This session is reused for all outgoing email messages
     */
    private val session = Session.getInstance(
        smtpProperties,
        object : Authenticator() {
            override fun getPasswordAuthentication(): PasswordAuthentication {
                return PasswordAuthentication(EMAIL, PASSWORD)
            }
        },
    )

    /**
     * Sends an email containing a password reset link
     *
     * @param to The recipient's email address
     * @param reset_link The secure password reset URL
     */
    fun sendEmail(to: String, reset_link: String) {
        val message = MimeMessage(session)
        message.setFrom(InternetAddress(EMAIL))
        message.setRecipient(Message.RecipientType.TO, InternetAddress(to))
        message.subject = "Password reset link"

        val multipart = MimeMultipart("alternative")

        val textPart = MimeBodyPart()
        textPart.setText("This is a testing email")

        val htmlPart = MimeBodyPart()
        val htmlContent = """
        <p>Click the link here to reset your password:</p>
        <div>
        <a href="$reset_link">Reset password</a>
        """
        htmlPart.setContent(htmlContent, "text/html")
        multipart.addBodyPart(textPart)
        multipart.addBodyPart(htmlPart)
        message.setContent(multipart)

        Transport.send(message)
    }
}
