package org.example

import jakarta.mail.*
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

}