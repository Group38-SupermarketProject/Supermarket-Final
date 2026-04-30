package org.example

import jakarta.mail.*
import jakarta.mail.internet.InternetAddress
import jakarta.mail.internet.MimeMessage
import jakarta.mail.internet.MimeBodyPart
import jakarta.mail.internet.MimeMultipart
import java.util.Properties

object EmailService {

    // The email that will be sending out password reset links.
    private const val EMAIL = "OfficialMosaico@outlook.com"
    private const val PASSWORD = "MosaicoMakesMoney67$$$"

    private val smtpProperties = Properties().apply {
        put("mail.smtp.host", "smtp.office365.com")
        put("mail.smtp.starttls.enable", "true")
        put("mail.smtp.auth", "true")
        put("mail.smtp.port", "587")
    }

    private val session = Session.getInstance(
        smtpProperties,
        object : Authenticator() {
            override fun getPasswordAuthentication(): PasswordAuthentication {
                return PasswordAuthentication(EMAIL, PASSWORD)
            }
        }   
    )

    fun sendEmail(to: String) {
        
        val message = MimeMessage(session)
        message.setFrom(InternetAddress(EMAIL))
        message.setRecipient(Message.RecipientType.TO, InternetAddress(to))
        message.subject = "Hello from the Mosaico team!"

        val multipart = MimeMultipart("alternative")

        val textPart = MimeBodyPart()
        textPart.setText("This is a testing email")

        val htmlPart = MimeBodyPart()
        val htmlContent = "<h1>Welcome to Mosaico!</h1><p>This is HTML!</p>"
        htmlPart.setContent(htmlContent, "text/html")
        multipart.addBodyPart(textPart)
        multipart.addBodyPart(htmlPart)
        message.setContent(multipart)

        Transport.send(message)
    }
}