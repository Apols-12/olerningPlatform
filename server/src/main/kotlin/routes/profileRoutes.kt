package com.apols.routes

import com.apols.models.CourseRepository
import com.apols.services.AuthService
import com.apols.services.UserSession
import io.ktor.server.application.Application
import io.ktor.server.html.respondHtml
import io.ktor.server.request.receiveParameters
import io.ktor.server.response.respondRedirect
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.routing
import io.ktor.server.sessions.clear
import io.ktor.server.sessions.get
import io.ktor.server.sessions.sessions
import io.ktor.server.sessions.set
import kotlinx.coroutines.runBlocking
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
import kotlinx.html.h2
import kotlinx.html.h3
import kotlinx.html.h4
import kotlinx.html.head
import kotlinx.html.header
import kotlinx.html.id
import kotlinx.html.input
import kotlinx.html.label
import kotlinx.html.lang
import kotlinx.html.li
import kotlinx.html.link
import kotlinx.html.meta
import kotlinx.html.p
import kotlinx.html.script
import kotlinx.html.span
import kotlinx.html.style
import kotlinx.html.title
import kotlinx.html.ul
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import kotlin.collections.set
import kotlin.text.isBlank
import kotlin.text.toIntOrNull

fun Application.profileRoutes(
    courseRepository: CourseRepository,
    authService: AuthService
) {
    routing {
        // Profile Page
        get("/profile") {
            val userSession = call.sessions.get<UserSession>()
            if (userSession == null) {
                call.respondRedirect("/login")
                return@get
            }
            val error = call.request.queryParameters["error"]
            val message = call.request.queryParameters["message"]


            val enrolledCourses = courseRepository.getUserEnrolledCourses(userSession.userId)
            val payments = courseRepository.getUserPayments(userSession.userId)
            val userCertificates = courseRepository.getUserCertificates(userSession.userId).distinct()
            val totalCourses = enrolledCourses.size
            val completedLessons = enrolledCourses.sumOf { course ->
                course.lessons.count { it.completed }
            }
            val totalLessons = enrolledCourses.sumOf { it.lessons.size }

            call.respondHtml {
                lang = "en"
                head {
                    title { +"My Profile - Kotlin Learning App" }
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
                                span { +"Hello, ${userSession.name}" }
                                a("/", classes = "nav-link") { +"Courses" }
                                a("/support", classes = "nav-link") { +"Support" }
                                a("/logout", classes = "nav-link") { +"Logout" }
                                if (userSession.isAdmin) {
                                    a("/admin", classes = "nav-link") { +"Admin" }
                                }
                                a("/privacy", classes = "nav-link") { +"Privacy Policy" }
                            }
                        }
                    }
                    div("container") {
                        error?.let { errorType ->
                            div("alert alert-error") {
                                when (errorType) {
                                    "missing_fields" -> +"Please fill in all required fields."
                                    "email_taken" -> +"This email is already taken by another user."
                                    "password_mismatch" -> +"New passwords do not match."
                                    "password_too_short" -> +"Password must be at least 6 characters long."
                                    "current_password_incorrect" -> +"Current password is incorrect."
                                    else -> +"An error occurred. Please try again."
                                }
                            }
                        }

                        message?.let { messageType ->
                            div("alert alert-success") {
                                when (messageType) {
                                    "profile_updated" -> +"Profile updated successfully!"
                                    "password_updated" -> +"Password updated successfully!"
                                    else -> +"Operation completed successfully."
                                }
                            }
                        }
                        div("profile-layout") {
                            // Sidebar
                            div("profile-sidebar") {
                                div("profile-avatar") {
                                    div("avatar-initials") {
                                        +userSession.name.split(" ").map { it.first().uppercase() }.take(2)
                                            .joinToString("")
                                    }
                                }
                                div("profile-info") {
                                    h2 { +userSession.name }
                                    p {
                                        style = "color: #6c757d; margin: 0.5rem 0;"
                                        +userSession.email
                                    }
                                    if (userSession.isAdmin) {
                                        span("status-published") { +"Admin" }
                                    } else {
                                        span("status-draft") { +"Student" }
                                    }
                                }
                                div("profile-stats") {
                                    div("profile-stat") {
                                        span("profile-stat-number") { +"$totalCourses" }
                                        span("profile-stat-label") { +"Courses" }
                                    }
                                    div("profile-stat") {
                                        span("profile-stat-number") { +"$completedLessons" }
                                        span("profile-stat-label") { +"Lessons Completed" }
                                    }
                                    div("profile-stat") {
                                        span("profile-stat-number") { +"${payments.count { it.status == "success" }}" }
                                        span("profile-stat-label") { +"Payments" }
                                    }
                                    div("profile-stat") {
                                        val progress =
                                            if (totalLessons > 0) (completedLessons.toDouble() / totalLessons * 100).toInt() else 0
                                        span("profile-stat-number") { +"$progress%" }
                                        span("profile-stat-label") { +"Overall Progress" }
                                    }
                                    div("profile-stat") {
                                        span {
                                            a(href = "/user/delete/${userSession.userId}", classes = "btn") {
                                                + "Delete"
                                            }
                                        }
                                    }
                                }
                            }

                            // Main Content
                            div("profile-content") {
                                // Tab Navigation
                                div("tab-header") {
                                    button(classes = "tab active") {
                                        attributes["data-tab"] = "courses"
                                        +"My Courses"
                                    }
                                    button(classes = "tab") {
                                        attributes["data-tab"] = "payments"
                                        +"Payment History"
                                    }
                                    button(classes = "tab") {
                                        attributes["data-tab"] = "settings"
                                        +"Account Settings"
                                    }

                                    button(classes = "tab") {
                                        attributes["data-tab"] = "certificates"
                                        +"Certificates"
                                    }

                                }

                                // My Courses Tab
                                div("tab-content active") {
                                    id = "courses-tab"
                                    h2 { +"My Enrolled Courses" }

                                    if (enrolledCourses.isNotEmpty()) {
                                        div("enrolled-courses") {
                                            enrolledCourses.forEach { course ->
                                                div("enrolled-course-card") {
                                                    h3 {
                                                        a("/course/${course.id}") {
                                                            +course.title
                                                        }
                                                    }
                                                    p {
                                                        style = "color: #6c757d; margin-bottom: 1rem;"
                                                        +course.description.take(100)
                                                        +if (course.description.length > 100) "..." else ""
                                                    }

                                                    div("progress-bar") {
                                                        div("progress-fill") {
                                                            style = "width: ${course.userProgress}%;"
                                                        }
                                                    }
                                                    div {
                                                        style =
                                                            "text-align: center; color: #667eea; font-weight: 600; margin: 0.5rem 0;"
                                                        +"${"%.1f".format(course.userProgress)}% Complete"
                                                    }

                                                    div {
                                                        style =
                                                            "display: flex; justify-content: space-between; font-size: 0.9rem; color: #6c757d;"
                                                        span { +"${course.lessons.count { it.completed }}/${course.lessons.size} lessons" }
                                                        span { +"${course.duration}h" }
                                                    }

                                                    div {
                                                        style = "margin-top: 1rem;"
                                                        course.lessons.firstOrNull { !it.completed }
                                                            ?.let { nextLesson ->
                                                                a(
                                                                    "/course/${course.id}/lesson/${nextLesson.id}",
                                                                    classes = "btn btn-sm"
                                                                ) {
                                                                    +"Continue Learning"
                                                                }
                                                            } ?: run {
                                                            a(
                                                                "/course/${course.id}",
                                                                classes = "btn btn-sm btn-success"
                                                            ) {
                                                                +"Course Completed"
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    } else {
                                        div("empty-state") {
                                            h3 { +"No Enrolled Courses" }
                                            p { +"You haven't enrolled in any courses yet." }
                                            a("/", classes = "btn") { +"Browse Courses" }
                                        }
                                    }
                                }

                                // Payment History Tab
                                div("tab-content") {
                                    id = "payments-tab"
                                    h2 { +"Payment History" }

                                    if (payments.isNotEmpty()) {
                                        div("enrolled-courses") {
                                            payments.forEach { payment ->
                                                div("course-card") {
                                                    div {
                                                        div {
                                                            style = "font-weight: 600;"
                                                            +"Course: ${
                                                                runBlocking {
                                                                    courseRepository.getCourseById(
                                                                        payment.courseId
                                                                    )?.title
                                                                } ?: "Unknown Course"
                                                            }"
                                                        }
                                                        div {
                                                            style = "font-size: 0.9rem; color: #6c757d;"
                                                            +"Reference: ${payment.paystackReference}"
                                                        }
                                                        div {
                                                            style = "font-size: 0.9rem; color: #6c757d;"
                                                            +"Date: ${
                                                                payment.createdAt?.toString()?.substring(0, 8) ?: ""
                                                            }"
                                                        }
                                                    }
                                                    div {
                                                        style = "text-align: right;"
                                                        div {
                                                            style = "font-weight: 600; font-size: 1.1rem;"
                                                            +"$${payment.amount}"
                                                        }
                                                        span {
                                                            classes = setOf(
                                                                "payment-status", when (payment.status) {
                                                                    "success" -> "success"
                                                                    "pending" -> "pending"
                                                                    else -> "failed"
                                                                }
                                                            )
                                                            +payment.status.replaceFirstChar { it.uppercase() }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    } else {
                                        div("empty-state") {
                                            h3 { +"No Payment History" }
                                            p { +"You haven't made any payments yet." }
                                        }
                                    }
                                }

                                div("tab-content") {
                                    id = "certificates-tab"
                                    h2 { +"My Certificates" }


                                    if (userCertificates.isNotEmpty()) {
                                        div("enrolled-courses") {
                                            userCertificates.take(3).forEach { certificate ->
                                                div("course-card") {
                                                    h4 { +certificate.courseTitle!! }
                                                    p {
                                                        style = "color: #6c757d; font-size: 0.9rem;"
                                                        +"Issued: ${
                                                            certificate.issuedAt?.format(
                                                                DateTimeFormatter.ofPattern(
                                                                    "MMM d, yyyy"
                                                                )
                                                            )?.substring(0, 10) ?: ""
                                                        }"
                                                    }
                                                    a(
                                                        "/course/${certificate.courseId}/certificate",
                                                        classes = "btn btn-sm"
                                                    ) {
                                                        +"View Certificate"
                                                    }
                                                }
                                            }
                                        }
                                        if (userCertificates.size > 3) {
                                            div {
                                                style = "text-align: center; margin-top: 1rem;"
                                                a("/certificates", classes = "btn btn-secondary") {
                                                    +"View All ${userCertificates.size} Certificates"
                                                }
                                            }
                                        }
                                    } else {
                                        div("empty-state") {
                                            p { +"Complete courses to earn certificates!" }
                                        }
                                    }
                                }
                                // Account Settings Tab
                                div("tab-content") {
                                    id = "settings-tab"
                                    h2 { +"Account Settings" }

                                    // Update Profile Form
                                    div("form-section") {
                                        h3 { +"Update Profile" }
                                        form {
                                            action = "/profile/update"
                                            method = FormMethod.post
                                            div("form-group") {
                                                label("name") {
                                                    classes = setOf("form-label")
                                                    +"Full Name"
                                                }
                                                input {
                                                    type = InputType.text
                                                    name = "name"
                                                    classes = setOf("form-input")
                                                    required = true
                                                    value = userSession.name
                                                }
                                            }
                                            div("form-group") {
                                                label("email") {
                                                    classes = setOf("form-label")
                                                    +"Email Address"
                                                }
                                                input {
                                                    type = InputType.email
                                                    name = "email"
                                                    classes = setOf("form-input")
                                                    required = true
                                                    value = userSession.email
                                                }
                                            }
                                            button {
                                                type = ButtonType.submit
                                                classes = setOf("btn")
                                                +"Update Profile"
                                            }
                                        }
                                    }

                                    // Change Password Form
                                    div("form-section") {
                                        h3 { +"Change Password" }
                                        form {
                                            action = "/profile/password"
                                            method = FormMethod.post
                                            div("form-group") {
                                                label("currentPassword") {
                                                    classes = setOf("form-label")
                                                    +"Current Password"
                                                }
                                                input {
                                                    type = InputType.password
                                                    name = "currentPassword"
                                                    classes = setOf("form-input")
                                                    required = true
                                                }
                                            }
                                            div("form-group") {
                                                label("newPassword") {
                                                    classes = setOf("form-label")
                                                    +"New Password"
                                                }
                                                input {
                                                    type = InputType.password
                                                    name = "newPassword"
                                                    classes = setOf("form-input")
                                                    required = true
                                                    minLength = "6"
                                                }
                                            }
                                            div("form-group") {
                                                label("confirmPassword") {
                                                    classes = setOf("form-label")
                                                    +"Confirm New Password"
                                                }
                                                input {
                                                    type = InputType.password
                                                    name = "confirmPassword"
                                                    classes = setOf("form-input")
                                                    required = true
                                                    minLength = "6"
                                                }
                                            }
                                            button {
                                                type = ButtonType.submit
                                                classes = setOf("btn")
                                                +"Change Password"
                                            }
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

        get("/user/delete/{id}") {
            val userSession = call.sessions.get<UserSession>()
            if (userSession == null) {
                call.respondRedirect("/login")
                return@get
            }

            val id = call.parameters["id"]?.toIntOrNull()

            if(id == null) {
                call.respondRedirect("/profile")
                return@get
            }

            if (userSession.userId != id) {
                call.respondRedirect("/login")
                return@get
            }

            val deleted = authService.deleteUser(id)

            if(deleted) {
                call.sessions.clear<UserSession>()
                call.respondRedirect("/register", true)
            }

        }

        // Update Profile Handler
        post("/profile/update") {
            val userSession = call.sessions.get<UserSession>()
            if (userSession == null) {
                call.respondRedirect("/login")
                return@post
            }

            val parameters = call.receiveParameters()
            val name = parameters["name"] ?: ""
            val email = parameters["email"] ?: ""

            if (name.isBlank() || email.isBlank()) {
                call.respondRedirect("/profile?error=missing_fields")
                return@post
            }

            val courseRepository = CourseRepository()
            val success = courseRepository.updateUserProfile(userSession.userId, name, email)

            if (success) {
                // Update session with new data
                call.sessions.set(UserSession(userSession.userId, email, name, userSession.isAdmin))
                call.respondRedirect("/profile?message=profile_updated")
            } else {
                call.respondRedirect("/profile?error=email_taken")
            }
        }

        // Change Password Handler
        post("/profile/password") {
            val userSession = call.sessions.get<UserSession>()
            if (userSession == null) {
                call.respondRedirect("/login")
                return@post
            }

            val parameters = call.receiveParameters()
            val currentPassword = parameters["currentPassword"] ?: ""
            val newPassword = parameters["newPassword"] ?: ""
            val confirmPassword = parameters["confirmPassword"] ?: ""

            if (currentPassword.isBlank() || newPassword.isBlank() || confirmPassword.isBlank()) {
                call.respondRedirect("/profile?error=missing_fields")
                return@post
            }

            if (newPassword != confirmPassword) {
                call.respondRedirect("/profile?error=password_mismatch")
                return@post
            }

            if (newPassword.length < 6) {
                call.respondRedirect("/profile?error=password_too_short")
                return@post
            }

            val courseRepository = CourseRepository()
            val authService = AuthService()
            val success =
                courseRepository.updateUserPassword(userSession.userId, currentPassword, newPassword, authService)

            if (success) {
                call.respondRedirect("/profile?message=password_updated")
            } else {
                call.respondRedirect("/profile?error=current_password_incorrect")
            }
        }

    }
}