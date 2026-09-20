package com.apols.routes

import com.apols.models.CourseRepository
import com.apols.services.UserSession
import io.ktor.server.application.Application
import io.ktor.server.html.respondHtml
import io.ktor.server.routing.get
import io.ktor.server.routing.routing
import io.ktor.server.sessions.get
import io.ktor.server.sessions.sessions
import kotlinx.html.ButtonType
import kotlinx.html.FormMethod
import kotlinx.html.InputType
import kotlinx.html.a
import kotlinx.html.body
import kotlinx.html.button
import kotlinx.html.classes
import kotlinx.html.div
import kotlinx.html.footer
import kotlinx.html.form
import kotlinx.html.h1
import kotlinx.html.h2
import kotlinx.html.h3
import kotlinx.html.head
import kotlinx.html.header
import kotlinx.html.input
import kotlinx.html.lang
import kotlinx.html.li
import kotlinx.html.link
import kotlinx.html.meta
import kotlinx.html.p
import kotlinx.html.script
import kotlinx.html.small
import kotlinx.html.span
import kotlinx.html.style
import kotlinx.html.title
import kotlinx.html.ul
import java.time.LocalDate
import kotlin.text.isNotBlank

fun Application.homeRoutes(
    courseRepository: CourseRepository
) {
    routing {
        // Home page - Course List
        get("/") {
            val userSession = call.sessions.get<UserSession>()
            val courses = courseRepository.getAllCourses(userSession?.userId)

            val message = call.parameters["message"]

            call.respondHtml {
                lang = "en"
                head {
                    title { +"Kotlin Learning App" }
                    meta { charset = "UTF-8" }
                    meta {
                        name = "viewport"
                        content = "width=device-width, initial-scale=1.0"
                    }
                    link {
                        rel = "icon"
                        type = "image/png"
                        sizes = "32x32"
                        href = "/static/favicon.png"
                    }
                    link {
                        rel = "stylesheet"
                        href = "/static/css/style.css"
                    }
                    script {
                        src = "/static/js/app.js"
                    }

                }

                body {
                    header("header") {
                        div("nav") {
                            a("/", classes = "nav-logo") { +"Kotlin Learning App" }
                            div("nav-links") {
                                if (userSession != null) {
                                    span { +"Hello, ${userSession.name}" }
                                    a("/verify", classes = "nav-link") { +"Verify Certificate" }
                                    a("/profile", classes = "nav-link") { +"Profile" }
                                    a("/support", classes = "nav-link") { +"Support" }
                                    if (userSession.isAdmin) {
                                        a("/admin", classes = "nav-link") { +"Admin" }
                                    }
                                    a("/logout", classes = "nav-link") { +"Logout" }
                                    a("/privacy", classes = "nav-link") { +"Privacy Policy" }
                                } else {
                                    a("/verify", classes = "nav-link") { +"Verify Certificate" }
                                    a("/register", classes = "nav-link") { +"Register" }
                                    a("/login", classes = "nav-link") { +"Login" }
                                    a("/privacy", classes = "nav-link") { +"Privacy Policy" }
                                }
                            }
                        }
                    }
                    div("container") {

                        if(message != null) {
                            div("alert alert-success") { +message }
                        }
                        div("hero-section") {
                            style =
                                "text-align: center; padding: 4rem 0; background: linear-gradient(135deg, #667eea 0%, #764ba2 100%); color: white; border-radius: 12px; margin-bottom: 3rem;"
                            h1 {
                                style = "font-size: 3rem; margin-bottom: 1rem;"
                                +"Learn Kotlin Programming"
                            }
                            p {
                                style = "font-size: 1.2rem; margin-bottom: 2rem; opacity: 0.9;"
                                +"Master modern Kotlin development with hands-on courses and real-world projects"
                            }
                            form {
                                action = "/search"
                                method = FormMethod.get
                                style = "max-width: 500px; margin: 0 auto;"
                                div {
                                    style = "display: flex; gap: 0.5rem;"
                                    input {
                                        type = InputType.text
                                        name = "q"
                                        placeholder = "Search courses..."
                                        style =
                                            "flex: 1; padding: 1rem; border: none; border-radius: 8px; font-size: 1rem;"
                                    }
                                    button {
                                        type = ButtonType.submit
                                        classes = setOf("btn")
                                        style = "background: #2c3e50; border: none;"
                                        +"Search"
                                    }
                                }
                            }
                        }
                        h1 {
                            style = "text-align: center; margin-bottom: 2rem; color: #2c3e50;"
                            +"Available Kotlin Courses"
                        }

                        div("course-grid") {
                            courses.forEach { course ->
                                div("course-card") {
                                    h3 {
                                        a("/course/${course.id}") {
                                            if(course.title.length > 30){
                                                +(course.title.substring(0, 30) + "...")
                                            } else {
                                                +course.title
                                            }
                                        }
                                    }
                                    p {
                                        if(course.description.length > 50) {
                                            +(course.description.substring(0, 50) + "...")
                                        } else {
                                            +course.description
                                        }
                                    }

                                    div("course-meta") {
                                        div {
                                            +"${(if(course.price > 0.0) "$${course.price}" else "free")} • ${course.duration}h • ⭐ ${course.rating}"
                                        }
                                        div {
                                            +"👥 ${course.enrolledCount}"
                                        }
                                    }

                                    if (userSession != null) {
                                        if (course.userEnrolled) {
                                            div("progress-bar") {
                                                div("progress-fill") {
                                                    style = "width: ${course.userProgress}%;"
                                                }
                                            }
                                            div {
                                                style = "text-align: center; color: #667eea; font-weight: 600;"
                                                +"${"%.1f".format(course.userProgress)}% Complete"
                                            }
                                            a("/course/${course.id}", classes = "btn btn-success") {
                                                style = "width: 100%; text-align: center; margin-top: 1rem;"
                                                +"Continue Learning"
                                            }
                                        } else {
                                            form {
                                                action = "/course/${course.id}/enroll"
                                                method = FormMethod.post
                                                button {
                                                    type = ButtonType.submit
                                                    classes = setOf("btn")
                                                    style = "width: 100%;"
                                                    +"Enroll Now"
                                                }
                                            }
                                        }
                                    } else {
                                        a("/login", classes = "btn btn-secondary") {
                                            style = "width: 100%;"
                                            +"Login to Enroll"
                                        }
                                    }
                                }
                            }
                        }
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

        get("/terms") {
            val userSession = call.sessions.get<UserSession>()

            call.respondHtml {
                lang = "en"
                head {
                    title { +"Terms of Service - Kotlin Learning App" }
                    meta { charset = "UTF-8" }
                    meta {
                        name = "viewport"
                        content = "width=device-width, initial-scale=1.0"
                    }
                    link {
                        rel = "icon"
                        type = "image/png"
                        sizes = "32x32"
                        href = "/static/favicon.png"
                    }
                    link {
                        rel = "stylesheet"
                        href = "/static/css/style.css"
                    }
                }
                body {
                    header("header") {
                        div("nav") {
                            a("/", classes = "nav-logo") { +"Kotlin Learning App" }
                            div("nav-links") {
                                if (userSession != null) {
                                    span { +"Hello, ${userSession.name}" }
                                    a("/profile", classes = "nav-link") { +"Profile" }
                                    a("/", classes = "nav-link") { +"Courses" }
                                    a("/support", classes = "nav-link") { +"Support" }
                                    if (userSession.isAdmin) {
                                        a("/admin", classes = "nav-link") { +"Admin" }
                                    }
                                    a("/logout", classes = "nav-link") { +"Logout" }
                                } else {
                                    a("/login", classes = "nav-link") { +"Login" }
                                    a("/register", classes = "nav-link") { +"Register" }
                                }
                                a("/privacy", classes = "nav-link") { +"Privacy" }
                                a("/terms", classes = "nav-link") { +"Terms" }
                            }
                        }
                    }
                    div("container") {
                        div {
                            style = "max-width: 800px; margin: 0 auto;"

                            h1 { +"Terms of Service" }
                            p {
                                style = "color: #6c757d; margin-bottom: 2rem;"
                                +"Last updated: ${LocalDate.now().minusDays(5L).toString().substring(0, 10)}"
                            }

                            div("privacy-content") {
                                h2 { +"1. Acceptance of Terms" }
                                p {
                                    +"By accessing and using the Kotlin Learning App, you accept and agree to be bound by the terms and provision of this agreement. If you do not agree to abide by these terms, please do not use this service."
                                }

                                h2 { +"2. Description of Service" }
                                p {
                                    +"Kotlin Learning App provides online courses and learning materials for Kotlin programming. The service includes course content, exercises, progress tracking, and support features."
                                }

                                h2 { +"3. User Accounts" }
                                p {
                                    +"You are responsible for maintaining the confidentiality of your account and password. You agree to accept responsibility for all activities that occur under your account."
                                }

                                h2 { +"4. Payment and Refunds" }
                                p {
                                    +"Course fees are as listed on the platform. All payments are processed through Paystack. Refunds are not available. You only pay for the course you are interested in."
                                }

                                h2 { +"5. Intellectual Property" }
                                p {
                                    +"All course materials, including but not limited to text, graphics, logos, and code examples, are the property of Kotlin Learning App and are protected by copyright laws."
                                }

                                h2 { +"6. User Content" }
                                p {
                                    +"You retain ownership of any content you submit, but grant us a license to use, modify, and display such content in connection with the service."
                                }

                                h2 { +"7. Prohibited Uses" }
                                p {
                                    +"You may not use the service to: violate any laws, infringe intellectual property rights, distribute malware, or engage in fraudulent activities."
                                }

                                h2 { +"8. Termination" }
                                p {
                                    +"We may terminate or suspend your account immediately, without prior notice, for conduct that we believe violates these Terms or is harmful to other users."
                                }

                                h2 { +"9. Disclaimer of Warranty" }
                                p {
                                    +"The service is provided 'as is' without warranty of any kind. We do not guarantee that the service will be uninterrupted or error-free."
                                }

                                h2 { +"10. Limitation of Liability" }
                                p {
                                    +"We shall not be liable for any indirect, incidental, special, consequential or punitive damages resulting from your use of the service."
                                }

                                h2 { +"11. Changes to Terms" }
                                p {
                                    +"We reserve the right to modify these terms at any time. We will notify users of significant changes via email or through the service."
                                }

                                h2 { +"12. Governing Law" }
                                p {
                                    +"These terms shall be governed by the laws of the jurisdiction in which our company is registered, without regard to its conflict of law provisions."
                                }
                            }

                            div {
                                style = "margin-top: 3rem; padding-top: 1rem; border-top: 1px solid #e9ecef; text-align: center;"
                                p {
                                    style = "color: #6c757d; margin-bottom: 1rem;"
                                    +"By using our services, you agree to these Terms of Service."
                                }
                                a("/", classes = "btn btn-secondary") { +"Back to Home" }
                                a("/privacy", classes = "btn") { +"View Privacy Policy" }
                            }
                        }
                    }

                    // Add the same footer here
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

        // Privacy Policy Page
        get("/privacy") {
            val userSession = call.sessions.get<UserSession>()

            call.respondHtml {
                lang = "en"
                head {
                    title { +"Privacy Policy - Kotlin Learning App" }
                    meta { charset = "UTF-8" }
                    meta {
                        name = "viewport"
                        content = "width=device-width, initial-scale=1.0"
                    }
                    link {
                        rel = "icon"
                        type = "image/png"
                        sizes = "32x32"
                        href = "/static/favicon.png"
                    }
                    link {
                        rel = "stylesheet"
                        href = "/static/css/style.css"
                    }
                }
                body {
                    header("header") {
                        div("nav") {
                            a("/", classes = "nav-logo") { +"Kotlin Learning App" }
                            div("nav-links") {
                                if (userSession != null) {
                                    span { +"Hello, ${userSession.name}" }
                                    a("/profile", classes = "nav-link") { +"Profile" }
                                    a("/", classes = "nav-link") { +"Courses" }
                                    a("/support", classes = "nav-link") { +"Support" }
                                    if (userSession.isAdmin) {
                                        a("/admin", classes = "nav-link") { +"Admin" }
                                    }
                                    a("/logout", classes = "nav-link") { +"Logout" }
                                } else {
                                    a("/login", classes = "nav-link") { +"Login" }
                                    a("/register", classes = "nav-link") { +"Register" }
                                }
                                a("/privacy", classes = "nav-link") { +"Privacy Policy" }
                            }
                        }
                    }
                    div("container") {
                        div {
                            style = "max-width: 800px; margin: 0 auto;"

                            h1 { +"Privacy Policy" }
                            p {
                                style = "color: #6c757d; margin-bottom: 2rem;"
                                +"Last updated: ${LocalDate.now().minusDays(5L).toString().substring(0, 10)}"
                            }

                            div("privacy-content") {
                                h2 { +"1. Information We Collect" }
                                p { +"We collect information you provide directly to us, including:" }
                                ul {
                                    li { +"Account information (name, email address, password)" }
                                    li { +"Profile information (optional)" }
                                    li { +"Payment information (processed securely by Paystack)" }
                                    li { +"Course enrollment and progress data" }
                                    li { +"Support ticket information" }
                                    li { +"Reviews and ratings" }
                                }

                                h2 { +"2. How We Use Your Information" }
                                p { +"We use the information we collect to:" }
                                ul {
                                    li { +"Provide, maintain, and improve our services" }
                                    li { +"Process transactions and send related information" }
                                    li { +"Send technical notices, updates, security alerts" }
                                    li { +"Respond to your comments, questions, and support requests" }
                                    li { +"Monitor and analyze trends, usage, and activities" }
                                    li { +"Personalize your learning experience" }
                                    li { +"Detect, prevent, and address technical issues" }
                                }

                                h2 { +"3. Information Sharing" }
                                p { +"We do not share your personal information with third parties except:" }
                                ul {
                                    li { +"With payment processors (Paystack) to complete transactions" }
                                    li { +"When required by law or to respond to legal process" }
                                    li { +"To protect the rights, property, or safety of our users" }
                                    li { +"With your consent or at your direction" }
                                }
                                p {
                                    +"Aggregated or de-identified information may be shared for research or analytics purposes."
                                }

                                h2 { +"4. Data Security" }
                                p {
                                    +"We implement appropriate technical and organizational security measures to protect your personal information. This includes:"
                                }
                                ul {
                                    li { +"Encryption of sensitive data" }
                                    li { +"Secure password storage using hashing techniques" }
                                    li { +"Regular security assessments" }
                                    li { +"Access controls and authentication" }
                                }
                                p {
                                    +"However, no method of transmission over the Internet or electronic storage is 100% secure."
                                }

                                h2 { +"5. Data Retention" }
                                p {
                                    +"We retain your personal information for as long as necessary to provide our services, comply with legal obligations, resolve disputes, and enforce our agreements. You can delete your account at anytime."
                                }

                                h2 { +"6. Your Rights" }
                                p { +"You have the right to:" }
                                ul {
                                    li { +"Access your personal information" }
                                    li { +"Correct inaccurate information" }
                                    li { +"Delete your account" }
                                    li { +"Object to processing of your information" }
                                    li { +"Withdraw consent at any time" }
                                }
                                p {
                                    +"To exercise these rights, please contact us at privacy@kotlinlearning.com"
                                }

                                h2 { +"7. Cookies and Tracking" }
                                p {
                                    +"We use session cookies to maintain your login state and improve your experience. These cookies are essential for the functioning of the application and are not used for tracking or advertising purposes."
                                }

                                h2 { +"8. Children's Privacy" }
                                p {
                                    +"Our services are not directed to individuals under 12. We do not knowingly collect personal information from children under 12. If you become aware that a child has provided us with personal information, please contact us."
                                }

                                h2 { +"9. Third-Party Services" }
                                p { +"We use the following third-party services:" }
                                ul {
                                    li {
                                        +"Paystack: Payment processing ("
                                        a("https://paystack.com/privacy") { +"Privacy Policy" }
                                        +")"
                                    }
                                    li {
                                        +"Highlight.js: Code syntax highlighting ("
                                        a("https://highlightjs.org") { +"Website" }
                                        +")"
                                    }
                                }

                                h2 { +"10. Changes to This Policy" }
                                p {
                                    +"We may update this privacy policy from time to time. We will notify you of any changes by posting the new policy on this page and updating the 'Last updated' date."
                                }

                                h2 { +"11. Contact Us" }
                                p {
                                    +"If you have any questions about this Privacy Policy, please contact us:"
                                }
                                ul {
                                    li { +"Email: privacy@kotlinlearning.com" }
                                    li { +"Support: "
                                        a("/support") { +"Support Page" }
                                    }
                                }
                            }

                            div {
                                style = "margin-top: 3rem; padding-top: 1rem; border-top: 1px solid #e9ecef; text-align: center; color: #6c757d;"
                                p {
                                    +"By using our services, you acknowledge that you have read and understood this Privacy Policy."
                                }
                                a("/", classes = "btn btn-secondary") { +"Back to Home" }
                            }
                        }
                    }

                    // Add the same footer here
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

        // Search and Filter Routes
        get("/search") {
            val userSession = call.sessions.get<UserSession>()
            val query = call.request.queryParameters["q"] ?: ""

            val courseRepository = CourseRepository()
            val courses = when {
                query.isNotBlank() -> courseRepository.searchCourses(query, userSession?.userId)
                else -> courseRepository.getAllCourses(userSession?.userId)
            }

            call.respondHtml {
                lang = "en"
                head {
                    title { +"Search Results - Kotlin Learning App" }
                    meta { charset = "UTF-8" }
                    meta { name = "viewport"; content = "width=device-width, initial-scale=1.0" }
                    link {
                        rel = "icon"
                        type = "image/png"
                        sizes = "32x32"
                        href = "/static/favicon.png"
                    }
                    link { rel = "stylesheet"; href = "/static/css/style.css" }
                }
                body {
                    header("header") {
                        div("nav") {
                            a("/", classes = "nav-logo") { +"Kotlin Learning App" }
                            div("nav-links") {
                                if (userSession != null) {
                                    span { +"Hello, ${userSession.name}" }
                                    a("/profile", classes = "nav-link") { +"Profile" }
                                    a("/", classes = "nav-link") { +"Courses" }
                                    a("/support", classes = "nav-link") { +"Support" }
                                    if (userSession.isAdmin) {
                                        a("/admin", classes = "nav-link") { +"Admin" }
                                    }
                                    a("/logout", classes = "nav-link") { +"Logout" }
                                    a("/privacy", classes = "nav-link") { +"Privacy Policy" }
                                } else {
                                    a("/register", classes = "nav-link") { +"Register" }
                                    a("/login", classes = "nav-link") { +"Login" }
                                    a("/privacy", classes = "nav-link") { +"Privacy Policy" }
                                }
                            }
                        }
                    }
                    div("container") {
                        div {
                            style = "display: flex; justify-content: between; align-items: center; margin-bottom: 2rem;"
                            h1 {
                                +"Search Results"
                                if (query.isNotBlank()) {
                                    small {
                                        style = "font-size: 1rem; color: #6c757d; margin-left: 1rem;"
                                        +"for '$query'"
                                    }
                                }
                            }
                            a("/", classes = "btn btn-secondary") { +"Back to All Courses" }
                        }

                        if (courses.isNotEmpty()) {
                            div("course-grid") {
                                courses.forEach { course ->
                                    div("course-card") {
                                        h3 {
                                            a("/course/${course.id}") {
                                                +course.title
                                            }
                                        }
                                        p {
                                            if(course.description.length > 40) {
                                                +(course.description.substring(0, 40) + "...")
                                            } else {
                                                +course.description
                                            }
                                        }

                                        div("course-meta") {
                                            div {
                                                +"$${course.price} • ${course.duration}h • ⭐ ${course.rating}"
                                            }
                                            div {
                                                +"👥 ${course.enrolledCount}"
                                            }
                                        }

                                        if (userSession != null) {
                                            if (course.userEnrolled) {
                                                div("progress-bar") {
                                                    div("progress-fill") {
                                                        style = "width: ${course.userProgress}%;"
                                                    }
                                                }
                                                div {
                                                    style = "text-align: center; color: #667eea; font-weight: 600;"
                                                    +"${"%.1f".format(course.userProgress)}% Complete"
                                                }
                                                a("/course/${course.id}", classes = "btn btn-success") {
                                                    style = "width: 100%; text-align: center; margin-top: 1rem;"
                                                    +"Continue Learning"
                                                }
                                            } else {
                                                form {
                                                    action = "/course/${course.id}/enroll"
                                                    method = FormMethod.post
                                                    button {
                                                        type = ButtonType.submit
                                                        classes = setOf("btn")
                                                        style = "width: 100%;"
                                                        +"Enroll Now"
                                                    }
                                                }
                                            }
                                        } else {
                                            a("/login", classes = "btn btn-secondary") {
                                                style = "width: 100%;"
                                                +"Login to Enroll"
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            div("empty-state") {
                                h3 { +"No Courses Found" }
                                p { +"Try adjusting your search criteria or browse all courses." }
                                a("/", classes = "btn") { +"Browse All Courses" }
                            }
                        }
                    }

                    // Add the same footer here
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
}