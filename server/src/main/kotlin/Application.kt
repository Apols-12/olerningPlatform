package com.apols

import com.apols.models.CourseRepository
import com.apols.models.DatabaseFactory
import com.apols.models.PaymentJob
import com.apols.models.QuizRepository
import com.apols.routes.adminRoutes
import com.apols.routes.authRoutes
import com.apols.routes.courseRoutes
import com.apols.routes.homeRoutes
import com.apols.routes.profileRoutes
import com.apols.routes.quizRoutes
import com.apols.routes.supportTicketsRoutes
import com.apols.services.AuthService
import com.apols.services.CertificateService
import com.apols.services.EmailService
import com.apols.services.PaystackService
import com.apols.services.userSession
import io.ktor.http.*
import io.ktor.http.content.CachingOptions
import io.ktor.serialization.kotlinx.json.*
import io.ktor.server.html.*
import io.ktor.server.http.content.*
import io.ktor.server.plugins.contentnegotiation.*
import io.ktor.server.plugins.cors.routing.*
import io.ktor.server.plugins.statuspages.*
import io.ktor.server.routing.*
import io.ktor.server.application.*
import io.ktor.server.engine.*
import io.ktor.server.netty.*
import io.ktor.server.plugins.cachingheaders.CachingHeaders
import io.ktor.server.plugins.compression.Compression
import io.ktor.server.plugins.compression.deflate
import io.ktor.server.plugins.compression.gzip
import io.ktor.server.plugins.compression.minimumSize
import io.ktor.server.plugins.defaultheaders.DefaultHeaders
import io.ktor.server.plugins.origin
import io.ktor.server.sessions.Sessions
import kotlinx.coroutines.runBlocking
import kotlinx.html.a
import kotlinx.html.body
import kotlinx.html.div
import kotlinx.html.footer
import kotlinx.html.h1
import kotlinx.html.h3
import kotlinx.html.head
import kotlinx.html.li
import kotlinx.html.link
import kotlinx.html.p
import kotlinx.html.style
import kotlinx.html.title
import kotlinx.html.ul
import kotlinx.serialization.json.Json
import java.time.LocalDate

fun main() {
    val port = System.getenv("PORT")?.toIntOrNull() ?: 5000
    embeddedServer(Netty, port = port, host = "0.0.0.0") {
        module()
    }.start(wait = true)
}

class WhiteListException(message: String) : RuntimeException(message)

val WhiteListPlugin = createRouteScopedPlugin("WhiteList") {
    val allowedIps = setOf("52.31.139.75", "52.49.173.169", "52.214.14.220")
    onCall { call ->
        val clientIp = call.request.origin.remoteHost
        if (!allowedIps.contains(clientIp)) {
            throw WhiteListException("IP $clientIp is forbidden")
        }
    }
}



fun Application.module() {
    install(ContentNegotiation) {
        json(Json {
            prettyPrint = true
            isLenient = true
        })
    }

    install(Sessions) {
        userSession()
    }

    install(CORS) {
        anyHost()
        allowMethod(HttpMethod.Options)
        allowMethod(HttpMethod.Put)
        allowMethod(HttpMethod.Delete)
        allowMethod(HttpMethod.Patch)
        allowHeader(HttpHeaders.Authorization)
        allowHeader(HttpHeaders.ContentType)
    }

    install(DefaultHeaders) {
        header("X-Content-Type-Options", "nosniff")
        header("X-Frame-Options", "DENY")
        header("X-XSS-Protection", "1; mode=block")
        header("Strict-Transport-Security", "max-age=31536000; includeSubDomains")
    }

    install(Compression) {
        gzip {
            priority = 1.0
        }
        deflate {
            priority = 10.0
            minimumSize(1024)
        }
    }

    install(CachingHeaders) {
        options { _, outgoingContent ->
            when (outgoingContent.contentType?.withoutParameters()) {
                ContentType.Text.CSS -> CachingOptions(CacheControl.MaxAge(maxAgeSeconds = 24 * 60 * 60))
                ContentType.Application.JavaScript -> CachingOptions(CacheControl.MaxAge(maxAgeSeconds = 24 * 60 * 60))
                else -> null
            }
        }
    }

    install(StatusPages) {
        exception<Throwable> { call, _ ->
            call.respondHtml {
                head {
                    title { +"Error - Kotlin learning App" }
                    link {
                        rel = "icon"
                        type = "image/png"
                        sizes = "32x32"
                        href = "/static/favicon.png"
                    }
                    link(rel = "stylesheet", href = "/static/css/style.css")
                }
                body {
                    div("container") {
                        h1 { +"Error Occurred" }
                        p { +"Sorry, an error occurred while processing your request." }
                        a(href = "/", classes = "btn") { +"Return to Home" }
                    }
                    footer("footer") {
                        div("footer-content") {
                            div("footer-section") {
                                h3 { +"Kotlin Learning App" }
                                p {
                                    style = "color: #b8c7ce; line-height: 1.6;"
                                    +"Master modern Kotlin development with hands-on courses and real-world projects. Start your programming journey today."
                                }
                            }
                            div("footer-section") {
                                h3 { +"Quick Links" }
                                ul("footer-links") {
                                    li { a("/") { +"Home" } }
                                    li { a("/search") { +"Browse Courses" } }
                                    li { a("/support") { +"Support" } }
                                    li { a("/privacy") { +"Privacy Policy" } }
                                }
                            }
                            div("footer-section") {
                                h3 { +"Legal" }
                                ul("footer-links") {
                                    li { a("/privacy") { +"Privacy Policy" } }
                                    li { a("/terms") { +"Terms of Service" } }
                                    li { a("#") { +"Cookie Policy" } }
                                }
                            }
                            div("footer-section") {
                                h3 { +"Contact" }
                                ul("footer-links") {
                                    li { +"Email: support@kotlinlearning.com" }
                                    li { +"Support: "
                                        a("/support") { +"Contact Form" }
                                    }
                                    li { +"Hours: Mon-Fri, 9AM-6PM" }
                                }
                            }
                        }
                        div("footer-bottom") {
                            p { +"© ${LocalDate.now().year} Kotlin Learning App. All rights reserved." }
                        }
                    }
                }
            }
        }
    }

    runBlocking {
        DatabaseFactory.init()
    }
    EmailService.init()
    val courseRepository = CourseRepository()
    val authService = AuthService()
    val paystackSecretKey = System.getenv("PAYSTACK-SECRET") ?: "sk_test_ec82862e47765aa1114bf9b8e083e74e5cbacbbc"
    val certificateService = CertificateService()

    val quizRepository = QuizRepository()

    val paystackService = PaystackService(paystackSecretKey)

    val paymentJob = PaymentJob(courseRepository, paystackService, quizRepository)

    paymentJob.start()

    configureMonitoring()
    adminRoutes(courseRepository, quizRepository)
    authRoutes(authService, courseRepository)
    courseRoutes(courseRepository, quizRepository, paystackService, certificateService)
    homeRoutes(courseRepository)
    profileRoutes(courseRepository, authService)
    quizRoutes(quizRepository, courseRepository, certificateService)
    supportTicketsRoutes(courseRepository)

    routing {
        // Static resources
        staticResources("/static", "static")

    }
    monitor.subscribe(ApplicationStopping) {
        paymentJob.stop()
    }
}
