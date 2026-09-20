package com.apols.services

import java.util.Properties
import javax.mail.Authenticator
import javax.mail.Message
import javax.mail.PasswordAuthentication
import javax.mail.Session
import javax.mail.Transport
import javax.mail.internet.InternetAddress
import javax.mail.internet.MimeMessage


class EmailService {
    companion object {

        private lateinit var session: Session
        private lateinit var from: String
        private val emailHost = System.getenv("EMAIL_HOST") ?: "smtp.gmail.com"
        private val emailPort = System.getenv("EMAIL_PORT") ?: "587"
        private val auth = System.getenv("AUTH") ?: "true"
        private val userName = System.getenv("EMAIL_USER")?: "apolsplaform@gmail.com"
        private val password = System.getenv("EMAIL_PASSWORD")?: "hcok vntr tjwi mfns"
        private val tls = System.getenv("TLS") ?: "true"

        fun init() {
            
            val props = Properties().apply {
                put("mail.smtp.host", emailHost)
                put("mail.smtp.port", emailPort)
                put("mail.smtp.auth", auth)
                put("mail.smtp.starttls.enable", tls)
            }

            val authenticator = if (auth.toBoolean()) {
                object : Authenticator() {
                    override fun getPasswordAuthentication(): PasswordAuthentication {
                        return PasswordAuthentication(
                            userName,
                            password
                        )
                    }
                }
            } else null

            session = Session.getInstance(props, authenticator)
            from = System.getenv("EMAIL_FROM") ?: "noreply@klearnplatform.com"
        }

        fun sendVerificationEmail(to: String, code: String) {
            val subject = "Verify Your Email Address"
            val content = """
            <h2>Welcome to Klearning Platform!</h2>
            <p>Your verification code is: <strong>$code</strong></p>
            <p>This code will expire in 5 minutes.</p>
            <p>Use this code to verify your email!!</p>
        """.trimIndent()
            sendEmail(to, subject, content)
        }

        fun senPaymentNotification(to: String) {
            val subject = "Payment"
            val content = """
                <h3>Your payment is successful</h3>
                <p>Thank you for choosing us</p>
                <p>Thank you</p>
            """.trimIndent()
            sendEmail(to, subject, content)
        }

        fun sendPasswordResetEmail(to: String, code: String) {
            val subject = "Password Reset Request"
            val content = """
            <h2>Password Reset</h2>
            <p>Your password reset code is: <strong>$code</strong></p>
            <p>This code will expire in 1 hour.</p>
        """.trimIndent()
            sendEmail(to, subject, content)
        }

        private fun sendEmail(to: String, subject: String, content: String) {
            try {
                val message = MimeMessage(session).apply {
                    setFrom(InternetAddress("noreply@klearnplatform.com", "Klearning platform"))
                    setRecipients(Message.RecipientType.TO, InternetAddress.parse(to))
                    setSubject(subject)
                    setContent(content, "text/html; charset=utf-8")
                }
                Transport.send(message)
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }
}
