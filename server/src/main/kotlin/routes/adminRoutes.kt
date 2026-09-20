package com.apols.routes

import com.apols.models.CertificateVerifications
import com.apols.models.Course
import com.apols.models.CourseRepository
import com.apols.models.Example
import com.apols.models.Exercise
import com.apols.models.Lesson
import com.apols.models.Lessons
import com.apols.models.Option
import com.apols.models.Options
import com.apols.models.Question
import com.apols.models.Questions
import com.apols.models.Quiz
import com.apols.models.QuizRepository
import com.apols.models.UpdateQuestion
import com.apols.services.UserSession
import io.ktor.server.application.Application
import io.ktor.server.html.respondHtml
import io.ktor.server.request.receiveParameters
import io.ktor.server.response.respondRedirect
import io.ktor.server.routing.get
import io.ktor.server.routing.post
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
import kotlinx.html.small
import kotlinx.html.span
import kotlinx.html.strong
import kotlinx.html.style
import kotlinx.html.table
import kotlinx.html.tbody
import kotlinx.html.td
import kotlinx.html.textArea
import kotlinx.html.th
import kotlinx.html.thead
import kotlinx.html.title
import kotlinx.html.tr
import kotlinx.html.ul
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.deleteWhere
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import java.time.LocalDate
import kotlin.collections.set
import kotlin.text.isBlank
import kotlin.text.isNotBlank
import kotlin.text.isNullOrBlank
import kotlin.text.isNullOrEmpty
import kotlin.text.toDoubleOrNull
import kotlin.text.toIntOrNull

fun Application.adminRoutes(
    courseRepository: CourseRepository,
    quizRepository: QuizRepository
) {
    routing {
        get("/admin") {
            val userSession = call.sessions.get<UserSession>()
            if (userSession?.isAdmin != true) {
                call.respondRedirect("/login")
                return@get
            }

            val courses = courseRepository.getAllCoursesWithStats()
            val users = courseRepository.getAllUsers()
            val totalCourses = courses.size
            val totalUsers = users.size
            val totalEnrollments = courses.sumOf { it.totalEnrollments }
            val publishedCourses = courses.count { it.isPublished }
            val totalVerifications = transaction {
                CertificateVerifications.selectAll().count()
            }


            call.respondHtml {
                lang = "en"
                head {
                    title { +"Admin Dashboard - Kotlin Learning App" }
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
                                span { +"Admin: ${userSession.name}" }
                                a("/admin", classes = "nav-link") { +"Dashboard" }
                                a("/admin/support", classes = "nav-link") { +"Support" }
                                a("/", classes = "nav-link") { +"View Site" }
                                a("/logout", classes = "nav-link") { +"Logout" }
                                a("/privacy", classes = "nav-link") { +"Privacy Policy" }
                            }
                        }
                    }
                    div("container") {
                        div("admin-dashboard") {

                            // Main Content
                            div("admin-content") {
                                h1 { +"Admin Dashboard" }

                                // Statistics Cards
                                div("admin-stats") {
                                    div("stat-card") {
                                        span("stat-number") { +"$totalCourses" }
                                        span("stat-label") { +"Total Courses" }
                                    }
                                    div("stat-card") {
                                        span("stat-number") { +"$publishedCourses" }
                                        span("stat-label") { +"Published Courses" }
                                    }
                                    div("stat-card") {
                                        span("stat-number") { +"$totalUsers" }
                                        span("stat-label") { +"Total Users" }
                                    }
                                    div("stat-card") {
                                        span("stat-number") { +"$totalEnrollments" }
                                        span("stat-label") { +"Total Enrollments" }
                                    }
                                    div("stat-card") {
                                        span("stat-number") { +"$totalVerifications" }
                                        span("stat-label") { +"Total Verifications" }
                                    }

                                }

                                // Tab Navigation
                                div("tab-navigation") {
                                    button(classes = "tab-button active") {
                                        attributes["data-tab"] = "courses"
                                        +"Courses"
                                    }
                                    button(classes = "tab-button") {
                                        attributes["data-tab"] = "users"
                                        +"Users"
                                    }
                                    button(classes = "tab-button") {
                                        attributes["data-tab"] = "analytics"
                                        +"Analytics"
                                    }
                                }

                                // Courses Tab
                                div("tab-content active") {
                                    id = "courses-tab"
                                    div {
                                        style =
                                            "display: flex; justify-content: space-between; align-items: center; margin-bottom: 2rem;"
                                        h2 { +"Courses Management" }
                                        a("/admin/courses/new", classes = "btn") { +"Create New Course" }
                                    }

                                    if (courses.isNotEmpty()) {
                                        div("admin-table") {
                                            table {
                                                thead {
                                                    tr {
                                                        th { +"Title" }
                                                        th { +"Status" }
                                                        th { +"Enrollments" }
                                                        th { +"Lessons" }
                                                        th { +"Rating" }
                                                        th { +"Created" }
                                                        th { +"Actions" }
                                                    }
                                                }
                                                tbody {
                                                    courses.forEach { course ->
                                                        tr {
                                                            td { strong { +course.title } }
                                                            td {
                                                                if (course.isPublished) {
                                                                    span("status-published") { +"Published" }
                                                                } else {
                                                                    span("status-draft") { +"Draft" }
                                                                }
                                                            }
                                                            td { +"${course.totalEnrollments}" }
                                                            td { +"${course.totalLessons}" }
                                                            td { +"%.1f".format(course.rating) }
                                                            td { +course.createdAt.substring(0, 10) }
                                                            td {
                                                                div("action-buttons") {
                                                                    a(
                                                                        "/admin/courses/${course.id}/edit",
                                                                        classes = "btn btn-sm btn-secondary"
                                                                    ) { +"Edit" }
                                                                    a(
                                                                        "/admin/courses/${course.id}/lessons",
                                                                        classes = "btn btn-sm"
                                                                    ) { +"Lessons" }
                                                                    a(
                                                                        "/admin/courses/${course.id}/quizzes",
                                                                        classes = "btn btn-sm"
                                                                    ) { +"Quizzes" }

                                                                    form {
                                                                        action = "/admin/courses/${course.id}/delete"
                                                                        method = FormMethod.post
                                                                        button {
                                                                            type = ButtonType.submit
                                                                            classes =
                                                                                setOf("btn", "btn-sm", "btn-danger")
                                                                            +"Delete"
                                                                        }
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    } else {
                                        div("empty-state") {
                                            h3 { +"No Courses Yet" }
                                            p { +"Get started by creating your first course." }
                                            a("/admin/courses/new", classes = "btn") { +"Create Course" }
                                        }
                                    }
                                }

                                // Users Tab
                                div("tab-content") {
                                    id = "users-tab"
                                    h2 { +"User Management" }

                                    if (users.isNotEmpty()) {
                                        div("admin-table") {
                                            table {
                                                thead {
                                                    tr {
                                                        th { +"Name" }
                                                        th { +"Email" }
                                                        th { +"Role" }
                                                        th { +"Enrolled Courses" }
                                                        th { +"Joined" }
                                                    }
                                                }
                                                tbody {
                                                    users.forEach { user ->
                                                        tr {
                                                            td { strong { +user.name } }
                                                            td { +user.email }
                                                            td {
                                                                if (user.isAdmin) {
                                                                    span("user-role admin") { +"Admin" }
                                                                } else {
                                                                    span("user-role") { +"Student" }
                                                                }
                                                            }
                                                            td { +"${user.enrolledCourses}" }
                                                            td { +user.createdAt.substring(0, 10) }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    } else {
                                        div("empty-state") {
                                            h3 { +"No Users" }
                                            p { +"No users have registered yet." }
                                        }
                                    }
                                }

                                // Analytics Tab
                                div("tab-content") {
                                    id = "analytics-tab"
                                    h2 { +"Analytics" }
                                    div("empty-state") {
                                        h3 { +"Analytics Coming Soon" }
                                        p { +"We're working on bringing you detailed analytics about your courses and students." }
                                    }
                                }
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

        // Create New Course Page
        get("/admin/courses/new") {
            val userSession = call.sessions.get<UserSession>()
            if (userSession?.isAdmin != true) {
                call.respondRedirect("/login")
                return@get
            }

            call.respondHtml {
                lang = "en"
                head {
                    title { +"Create Course - Admin Dashboard" }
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
                                span { +"Admin: ${userSession.name}" }
                                a("/admin", classes = "nav-link") { +"Dashboard" }
                                a("/support", classes = "nav-link") { +"Support" }
                                a("/", classes = "nav-link") { +"View Site" }
                                a("/logout", classes = "nav-link") { +"Logout" }
                            }
                        }
                    }
                    div("container") {
                        div {
                            style = "max-width: 800px; margin: 0 auto;"
                            h1 { +"Create New Course" }

                            form {
                                action = "/admin/courses"
                                method = FormMethod.post
                                div("form-section") {
                                    h3 { +"Course Information" }
                                    div("form-group") {
                                        label("title") {
                                            classes = setOf("form-label")
                                            +"Course Title"
                                        }
                                        input {
                                            type = InputType.text
                                            name = "title"
                                            classes = setOf("form-input")
                                            required = true
                                            placeholder = "Enter course title"
                                        }
                                    }
                                    div("form-group") {
                                        label("description") {
                                            classes = setOf("form-label")
                                            +"Course Description"
                                        }
                                        textArea {
                                            name = "description"
                                            classes = setOf("form-textarea")
                                            required = true
                                            placeholder = "Enter course description"
                                            rows = "3"
                                        }
                                    }
                                    div("form-group") {
                                        label("intro") {
                                            classes = setOf("form-label")
                                            +"Course Introduction"
                                        }
                                        textArea {
                                            name = "intro"
                                            classes = setOf("form-textarea")
                                            required = true
                                            placeholder = "Enter detailed course introduction"
                                            rows = "5"
                                        }
                                    }
                                    div("form-row") {
                                        div("form-group") {
                                            label("price") {
                                                classes = setOf("form-label")
                                                +"Price ($)"
                                            }
                                            input {
                                                type = InputType.number
                                                name = "price"
                                                classes = setOf("form-input")
                                                required = true
                                                step = "0.01"
                                                min = "0"
                                                value = "0.00"
                                            }
                                        }
                                        div("form-group") {
                                            label("duration") {
                                                classes = setOf("form-label")
                                                +"Duration (hours)"
                                            }
                                            input {
                                                type = InputType.number
                                                name = "duration"
                                                classes = setOf("form-input")
                                                required = true
                                                min = "1"
                                                value = "10"
                                            }
                                        }
                                    }
                                    div("form-group") {
                                        div("checkbox-group") {
                                            input {
                                                type = InputType.checkBox
                                                name = "isPublished"
                                                id = "isPublished"
                                                value = "true"
                                            }
                                            label("isPublished") {
                                                +"Publish course immediately"
                                            }
                                        }
                                    }
                                }
                                div {
                                    style = "display: flex; gap: 1rem;"
                                    button {
                                        type = ButtonType.submit
                                        classes = setOf("btn")
                                        +"Create Course"
                                    }
                                    a("/admin", classes = "btn btn-secondary") {
                                        +"Cancel"
                                    }
                                }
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

        // Create Course Handler
        post("/admin/courses") {
            val userSession = call.sessions.get<UserSession>()
            if (userSession?.isAdmin != true) {
                call.respondRedirect("/login")
                return@post
            }

            val parameters = call.receiveParameters()
            val title = parameters["title"] ?: ""
            val description = parameters["description"] ?: ""
            val intro = parameters["intro"] ?: ""
            val price = parameters["price"]?.toDoubleOrNull() ?: 0.0
            val duration = parameters["duration"]?.toIntOrNull() ?: 10
            val isPublished = parameters["isPublished"] == "true"

            val course = Course(
                title = title,
                description = description,
                intro = intro,
                price = price,
                duration = duration,
                createdBy = userSession.userId,
                isPublished = isPublished
            )

            val courseRepository = CourseRepository()
            val courseId = courseRepository.createCourse(course, userSession.userId)

            call.respondRedirect("/admin/courses/$courseId/lessons")
        }

        // Edit Course Page
        get("/admin/courses/{id}/edit") {
            val userSession = call.sessions.get<UserSession>()
            if (userSession?.isAdmin != true) {
                call.respondRedirect("/login")
                return@get
            }

            val courseId = call.parameters["id"]?.toIntOrNull()
            if (courseId == null) {
                call.respondRedirect("/admin")
                return@get
            }

            val courseRepository = CourseRepository()
            val course = courseRepository.getCourseById(courseId)

            if (course == null) {
                call.respondRedirect("/admin")
                return@get
            }

            call.respondHtml {
                lang = "en"
                head {
                    title { +"Edit Course - Admin Dashboard" }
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
                                span { +"Admin: ${userSession.name}" }
                                a("/admin", classes = "nav-link") { +"Dashboard" }
                                a("/support", classes = "nav-link") { +"Support" }
                                a("/", classes = "nav-link") { +"View Site" }
                                a("/logout", classes = "nav-link") { +"Logout" }
                            }
                        }
                    }
                    div("container") {
                        div {
                            style = "max-width: 800px; margin: 0 auto;"
                            h1 { +"Edit Course: ${course.title}" }

                            form {
                                action = "/admin/courses/${course.id}/update"
                                method = FormMethod.post
                                div("form-section") {
                                    h3 { +"Course Information" }
                                    div("form-group") {
                                        label("title") {
                                            classes = setOf("form-label")
                                            +"Course Title"
                                        }
                                        input {
                                            type = InputType.text
                                            name = "title"
                                            classes = setOf("form-input")
                                            required = true
                                            value = course.title
                                        }
                                    }
                                    div("form-group") {
                                        label("description") {
                                            classes = setOf("form-label")
                                            +"Course Description"
                                        }
                                        textArea {
                                            name = "description"
                                            classes = setOf("form-textarea")
                                            required = true
                                            +course.description
                                        }
                                    }
                                    div("form-group") {
                                        label("intro") {
                                            classes = setOf("form-label")
                                            +"Course Introduction"
                                        }
                                        textArea {
                                            name = "intro"
                                            classes = setOf("form-textarea")
                                            required = true
                                            +course.intro
                                        }
                                    }
                                    div("form-row") {
                                        div("form-group") {
                                            label("price") {
                                                classes = setOf("form-label")
                                                +"Price ($)"
                                            }
                                            input {
                                                type = InputType.number
                                                name = "price"
                                                classes = setOf("form-input")
                                                required = true
                                                step = "0.01"
                                                min = "0"
                                                value = course.price.toString()
                                            }
                                        }
                                        div("form-group") {
                                            label("duration") {
                                                classes = setOf("form-label")
                                                +"Duration (hours)"
                                            }
                                            input {
                                                type = InputType.number
                                                name = "duration"
                                                classes = setOf("form-input")
                                                required = true
                                                min = "1"
                                                value = course.duration.toString()
                                            }
                                        }
                                    }
                                    div("form-group") {
                                        div("checkbox-group") {
                                            input {
                                                type = InputType.checkBox
                                                name = "isPublished"
                                                id = "isPublished"
                                                value = "true"
                                                if (course.isPublished) {
                                                    checked = true
                                                }
                                            }
                                            label("isPublished") {
                                                +"Publish course"
                                            }
                                        }
                                    }
                                }
                                div {
                                    style = "display: flex; gap: 1rem;"
                                    button {
                                        type = ButtonType.submit
                                        classes = setOf("btn")
                                        +"Update Course"
                                    }
                                    a("/admin/courses/${course.id}/lessons", classes = "btn btn-secondary") {
                                        +"Manage Lessons"
                                    }
                                    a("/admin", classes = "btn btn-secondary") {
                                        +"Cancel"
                                    }
                                }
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

        // Update Course Handler
        post("/admin/courses/{id}/update") {
            val userSession = call.sessions.get<UserSession>()
            if (userSession?.isAdmin != true) {
                call.respondRedirect("/login")
                return@post
            }

            val courseId = call.parameters["id"]?.toIntOrNull()
            if (courseId == null) {
                call.respondRedirect("/admin")
                return@post
            }

            val parameters = call.receiveParameters()
            val title = parameters["title"] ?: ""
            val description = parameters["description"] ?: ""
            val intro = parameters["intro"] ?: ""
            val price = parameters["price"]?.toDoubleOrNull() ?: 0.0
            val duration = parameters["duration"]?.toIntOrNull() ?: 10
            val isPublished = parameters["isPublished"] == "true"

            val course = Course(
                id = courseId,
                title = title,
                description = description,
                intro = intro,
                price = price,
                duration = duration,
                createdBy = userSession.userId,
                isPublished = isPublished
            )

            val courseRepository = CourseRepository()
            courseRepository.updateCourse(course)

            call.respondRedirect("/admin")
        }

        // Delete Course Handler
        post("/admin/courses/{id}/delete") {
            val userSession = call.sessions.get<UserSession>()
            if (userSession?.isAdmin != true) {
                call.respondRedirect("/login")
                return@post
            }

            val courseId = call.parameters["id"]?.toIntOrNull()
            if (courseId == null) {
                call.respondRedirect("/admin")
                return@post
            }

            val courseRepository = CourseRepository()
            courseRepository.deleteCourse(courseId)

            call.respondRedirect("/admin")
        }

        // Manage Lessons Page
        get("/admin/courses/{id}/lessons") {
            val userSession = call.sessions.get<UserSession>()
            if (userSession?.isAdmin != true) {
                call.respondRedirect("/login")
                return@get
            }

            val courseId = call.parameters["id"]?.toIntOrNull()
            if (courseId == null) {
                call.respondRedirect("/admin")
                return@get
            }

            val courseRepository = CourseRepository()
            val course = courseRepository.getCourseById(courseId)

            if (course == null) {
                call.respondRedirect("/admin")
                return@get
            }

            call.respondHtml {
                lang = "en"
                head {
                    title { +"Manage Lessons - Admin Dashboard" }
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
                                span { +"Admin: ${userSession.name}" }
                                a("/admin", classes = "nav-link") { +"Dashboard" }
                                a("/support", classes = "nav-link") { +"Support" }
                                a("/", classes = "nav-link") { +"View Site" }
                                a("/logout", classes = "nav-link") { +"Logout" }
                            }
                        }
                    }
                    div("container") {
                        div {
                            style = "max-width: 1000px; margin: 0 auto;"
                            div {
                                style =
                                    "display: flex; justify-content: space-between; align-items: center; margin-bottom: 2rem;"
                                h1 { +"Manage Lessons: ${course.title}" }
                                div {
                                    a(
                                        "/admin/courses/${course.id}/edit",
                                        classes = "btn btn-secondary"
                                    ) { +"Edit Course" }
                                    a("/admin", classes = "btn btn-secondary") { +"Back to Dashboard" }
                                }
                            }

                            // Add Lesson Form
                            div("form-section") {
                                h3 { +"Add New Lesson" }

                                form {
                                    id = "lesson-form"
                                    action = "/admin/courses/${course.id}/lessons"
                                    method = FormMethod.post

                                    div("form-row") {
                                        div("form-group") {
                                            label("title") {
                                                classes = setOf("form-label")
                                                +"Lesson Title"
                                            }
                                            input {
                                                type = InputType.text
                                                name = "title"
                                                classes = setOf("form-input")
                                                required = true
                                                placeholder = "Enter lesson title"
                                            }
                                        }
                                        div("form-group") {
                                            label("order") {
                                                classes = setOf("form-label")
                                                +"Lesson Order"
                                            }
                                            input {
                                                type = InputType.number
                                                name = "order"
                                                classes = setOf("form-input")
                                                required = true
                                                min = "1"
                                                value = "${course.lessons.size + 1}"
                                            }
                                        }
                                    }

                                    div("form-group") {
                                        label("intro") {
                                            classes = setOf("form-label")
                                            +"Lesson Introduction"
                                        }
                                        textArea {
                                            name = "intro"
                                            classes = setOf("form-textarea")
                                            required = true
                                            placeholder = "Enter lesson introduction"
                                            rows = "2"
                                        }
                                    }

                                    div("form-group") {
                                        label("content") {
                                            classes = setOf("form-label")
                                            +"Lesson Content"
                                        }
                                        textArea {
                                            name = "content"
                                            classes = setOf("form-textarea")
                                            required = true
                                            placeholder = "Enter detailed lesson content"
                                            rows = "6"
                                        }
                                    }

                                    div("form-group") {
                                        label("videoUrl") {
                                            classes = setOf("form-label")
                                            +"Video URL (Optional)"
                                        }
                                        input {
                                            type = InputType.text
                                            name = "videoUrl"
                                            classes = setOf("form-input")
                                            placeholder = "https://youtube.com/embed/..."
                                        }
                                    }

                                    // Examples Section
                                    div("form-section") {
                                        h3 { +"Examples" }
                                        div {
                                            id = "examples-container"
                                            // Initial example form
                                            div("example-form") {
                                                div("form-row") {
                                                    div("form-group") {
                                                        label("example-title-0") {
                                                            classes = setOf("form-label")
                                                            +"Example Title"
                                                        }
                                                        input {
                                                            type = InputType.text
                                                            name = "examples[0].title"
                                                            classes = setOf("form-input")
                                                            required = true
                                                            placeholder = "Enter example title"
                                                        }
                                                    }
                                                    div("form-group") {
                                                        label("example-order-0") {
                                                            classes = setOf("form-label")
                                                            +"Order"
                                                        }
                                                        input {
                                                            type = InputType.number
                                                            name = "examples[0].order"
                                                            classes = setOf("form-input")
                                                            required = true
                                                            value = "1"
                                                            min = "1"
                                                        }
                                                    }
                                                }
                                                div("form-group") {
                                                    label("example-code-0") {
                                                        classes = setOf("form-label")
                                                        +"Code"
                                                    }
                                                    textArea {
                                                        name = "examples[0].code"
                                                        classes = setOf("form-textarea")
                                                        required = true
                                                        placeholder = "Enter Kotlin code"
                                                        rows = "6"
                                                    }
                                                }
                                                div("form-group") {
                                                    label("example-explanation-0") {
                                                        classes = setOf("form-label")
                                                        +"Explanation (Optional)"
                                                    }
                                                    textArea {
                                                        name = "examples[0].explanation"
                                                        classes = setOf("form-textarea")
                                                        placeholder = "Explain what this code does..."
                                                        rows = "3"
                                                    }
                                                }
                                                div("form-actions") {
                                                    button {
                                                        type = ButtonType.button
                                                        classes = setOf("btn-remove")
                                                        attributes["onclick"] = "removeExample(this)"
                                                        +"Remove Example"
                                                    }
                                                }
                                            }
                                        }
                                        button {
                                            type = ButtonType.button
                                            classes = setOf("add-section-btn")
                                            attributes["onclick"] = "addExample()"
                                            +"Add Another Example"
                                        }
                                    }

                                    // Exercises Section
                                    div("form-section") {
                                        h3 { +"Exercises" }
                                        div {
                                            id = "exercises-container"
                                            // Initial exercise form
                                            div("exercise-form") {
                                                div("form-row") {
                                                    div("form-group") {
                                                        label("exercise-title-0") {
                                                            classes = setOf("form-label")
                                                            +"Exercise Title"
                                                        }
                                                        input {
                                                            type = InputType.text
                                                            name = "exercises[0].title"
                                                            classes = setOf("form-input")
                                                            required = true
                                                            placeholder = "Enter exercise title"
                                                        }
                                                    }
                                                    div("form-group") {
                                                        label("exercise-order-0") {
                                                            classes = setOf("form-label")
                                                            +"Order"
                                                        }
                                                        input {
                                                            type = InputType.number
                                                            name = "exercises[0].order"
                                                            classes = setOf("form-input")
                                                            required = true
                                                            value = "1"
                                                            min = "1"
                                                        }
                                                    }
                                                }
                                                div("form-group") {
                                                    label("exercise-problem-0") {
                                                        classes = setOf("form-label")
                                                        +"Problem Statement"
                                                    }
                                                    textArea {
                                                        name = "exercises[0].problem"
                                                        classes = setOf("form-textarea")
                                                        required = true
                                                        placeholder = "Describe the exercise problem..."
                                                        rows = "4"
                                                    }
                                                }
                                                div("form-group") {
                                                    label("exercise-solution-0") {
                                                        classes = setOf("form-label")
                                                        +"Solution"
                                                    }
                                                    textArea {
                                                        name = "exercises[0].solution"
                                                        classes = setOf("form-textarea")
                                                        required = true
                                                        placeholder = "Provide the solution code..."
                                                        rows = "6"
                                                    }
                                                }
                                                div("form-group") {
                                                    label("exercise-hint-0") {
                                                        classes = setOf("form-label")
                                                        +"Hint (Optional)"
                                                    }
                                                    textArea {
                                                        name = "exercises[0].hint"
                                                        classes = setOf("form-textarea")
                                                        placeholder = "Provide a hint for the exercise..."
                                                        rows = "2"
                                                    }
                                                }
                                                div("form-actions") {
                                                    button {
                                                        type = ButtonType.button
                                                        classes = setOf("btn-remove")
                                                        attributes["onclick"] = "removeExercise(this)"
                                                        +"Remove Exercise"
                                                    }
                                                }
                                            }
                                        }
                                        button {
                                            type = ButtonType.button
                                            classes = setOf("add-section-btn")
                                            attributes["onclick"] = "addExercise()"
                                            +"Add Another Exercise"
                                        }
                                    }

                                    button {
                                        type = ButtonType.submit
                                        classes = setOf("btn")
                                        +"Add Lesson"
                                    }
                                }
                            }

                            // Lessons List
                            if (course.lessons.isNotEmpty()) {
                                div("lesson-list") {
                                    h3 { +"Course Lessons" }
                                    course.lessons.sortedBy { it.order }.forEach { lesson ->
                                        div("lesson-list-item") {
                                            div("lesson-info") {
                                                h4 { +"${lesson.order}. ${lesson.title}" }
                                                p {
                                                    style = "color: #6c757d; margin: 0;"
                                                    +lesson.intro
                                                }
                                            }
                                            div("lesson-actions") {
                                                a(
                                                    "/admin/lessons/${lesson.id}/edit",
                                                    classes = "btn btn-sm btn-secondary"
                                                ) { +"Edit" }
                                                form {
                                                    action = "/admin/lessons/${lesson.id}/delete"
                                                    method = FormMethod.post
                                                    button {
                                                        type = ButtonType.submit
                                                        classes = setOf("btn", "btn-sm", "btn-danger")
                                                        +"Delete"
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            } else {
                                div("empty-state") {
                                    h3 { +"No Lessons Yet" }
                                    p { +"Start by adding the first lesson to your course." }
                                }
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

        // Add Lesson Handler - UPDATED FOR MULTIPLE EXAMPLES/EXERCISES
        post("/admin/courses/{id}/lessons") {
            val userSession = call.sessions.get<UserSession>()
            if (userSession?.isAdmin != true) {
                call.respondRedirect("/login")
                return@post
            }

            val courseId = call.parameters["id"]?.toIntOrNull()
            if (courseId == null) {
                call.respondRedirect("/admin")
                return@post
            }

            val parameters = call.receiveParameters()
            val title = parameters["title"] ?: ""
            val intro = parameters["intro"] ?: ""
            val content = parameters["content"] ?: ""
            val order = parameters["order"]?.toIntOrNull() ?: 1
            val videoUrl = parameters["videoUrl"]

            // Validate required fields
            if (title.isBlank() || intro.isBlank() || content.isBlank()) {
                call.respondRedirect("/admin/courses/$courseId/lessons?error=missing_fields")
                return@post
            }

            // Parse multiple examples
            val examples = mutableListOf<Example>()
            var exampleIndex = 0
            while (true) {
                val exampleTitle = parameters["examples[$exampleIndex].title"]
                val exampleCode = parameters["examples[$exampleIndex].code"]
                val exampleExplanation = parameters["examples[$exampleIndex].explanation"]
                val exampleOrder = parameters["examples[$exampleIndex].order"]?.toIntOrNull() ?: (exampleIndex + 1)

                if (exampleTitle == null || exampleCode == null) {
                    break
                }

                if (exampleTitle.isNotBlank() && exampleCode.isNotBlank()) {
                    examples.add(
                        Example(
                            lessonId = 0, // Will be set after lesson creation
                            title = exampleTitle,
                            code = exampleCode,
                            explanation = exampleExplanation ?: "",
                            order = exampleOrder
                        )
                    )
                }
                exampleIndex++
            }

            // Parse multiple exercises
            val exercises = mutableListOf<Exercise>()
            var exerciseIndex = 0
            while (true) {
                val exerciseTitle = parameters["exercises[$exerciseIndex].title"]
                val exerciseProblem = parameters["exercises[$exerciseIndex].problem"]
                val exerciseSolution = parameters["exercises[$exerciseIndex].solution"]
                val exerciseHint = parameters["exercises[$exerciseIndex].hint"]
                val exerciseOrder = parameters["exercises[$exerciseIndex].order"]?.toIntOrNull() ?: (exerciseIndex + 1)

                if (exerciseTitle == null || exerciseProblem == null || exerciseSolution == null) {
                    break
                }

                if (exerciseTitle.isNotBlank() && exerciseProblem.isNotBlank() && exerciseSolution.isNotBlank()) {
                    exercises.add(
                        Exercise(
                            lessonId = 0, // Will be set after lesson creation
                            title = exerciseTitle,
                            problem = exerciseProblem,
                            solution = exerciseSolution,
                            hint = if (exerciseHint.isNullOrBlank()) null else exerciseHint,
                            order = exerciseOrder
                        )
                    )
                }
                exerciseIndex++
            }

            val lesson = Lesson(
                courseId = courseId,
                title = title,
                intro = intro,
                content = content,
                order = order,
                videoUrl = if (videoUrl.isNullOrEmpty()) null else videoUrl,
                examples = examples,
                exercises = exercises
            )

            val courseRepository = CourseRepository()
            courseRepository.createLesson(lesson)

            call.respondRedirect("/admin/courses/$courseId/lessons?message=lesson_created")
        }

        // Edit Lesson Page - UPDATED FOR MULTIPLE EXAMPLES/EXERCISES
        get("/admin/lessons/{id}/edit") {
            val userSession = call.sessions.get<UserSession>()
            if (userSession?.isAdmin != true) {
                call.respondRedirect("/login")
                return@get
            }

            val lessonId = call.parameters["id"]?.toIntOrNull()
            if (lessonId == null) {
                call.respondRedirect("/admin")
                return@get
            }

            val courseRepository = CourseRepository()
            // We need to find which course this lesson belongs to and get the full lesson with examples/exercises
            val lesson = courseRepository.getLessonById(lessonId)

            if (lesson == null) {
                call.respondRedirect("/admin")
                return@get
            }

            call.respondHtml {
                lang = "en"
                head {
                    title { +"Edit Lesson - Admin Dashboard" }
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
                                span { +"Admin: ${userSession.name}" }
                                a("/admin", classes = "nav-link") { +"Dashboard" }
                                a("/", classes = "nav-link") { +"View Site" }
                                a("/logout", classes = "nav-link") { +"Logout" }
                            }
                        }
                    }
                    div("container") {
                        div {
                            style = "max-width: 1000px; margin: 0 auto;"
                            h1 { +"Edit Lesson: ${lesson.title}" }

                            form {
                                action = "/admin/lessons/${lesson.id}/update"
                                method = FormMethod.post
                                div("form-section") {
                                    h3 { +"Lesson Information" }
                                    div("form-row") {
                                        div("form-group") {
                                            label("title") {
                                                classes = setOf("form-label")
                                                +"Lesson Title"
                                            }
                                            input {
                                                type = InputType.text
                                                name = "title"
                                                classes = setOf("form-input")
                                                required = true
                                                value = lesson.title
                                            }
                                        }
                                        div("form-group") {
                                            label("order") {
                                                classes = setOf("form-label")
                                                +"Lesson Order"
                                            }
                                            input {
                                                type = InputType.number
                                                name = "order"
                                                classes = setOf("form-input")
                                                required = true
                                                min = "1"
                                                value = lesson.order.toString()
                                            }
                                        }
                                    }
                                    div("form-group") {
                                        label("intro") {
                                            classes = setOf("form-label")
                                            +"Lesson Introduction"
                                        }
                                        textArea {
                                            name = "intro"
                                            classes = setOf("form-textarea")
                                            required = true
                                            +lesson.intro
                                        }
                                    }
                                    div("form-group") {
                                        label("content") {
                                            classes = setOf("form-label")
                                            +"Lesson Content"
                                        }
                                        textArea {
                                            name = "content"
                                            classes = setOf("form-textarea")
                                            required = true
                                            +lesson.content
                                        }
                                    }
                                    div("form-group") {
                                        label("videoUrl") {
                                            classes = setOf("form-label")
                                            +"Video URL (Optional)"
                                        }
                                        input {
                                            type = InputType.text
                                            name = "videoUrl"
                                            classes = setOf("form-input")
                                            value = lesson.videoUrl ?: ""
                                            placeholder = "https://youtube.com/embed/..."
                                        }
                                    }
                                }

                                // Examples Section
                                div("form-section") {
                                    h3 { +"Examples" }
                                    div {
                                        id = "examples-container"
                                        if (lesson.examples.isNotEmpty()) {
                                            lesson.examples.forEachIndexed { index, example ->
                                                div("example-form") {
                                                    div("form-row") {
                                                        div("form-group") {
                                                            label("example-title-$index") {
                                                                classes = setOf("form-label")
                                                                +"Example Title"
                                                            }
                                                            input {
                                                                type = InputType.text
                                                                name = "examples[$index].title"
                                                                classes = setOf("form-input")
                                                                required = true
                                                                value = example.title
                                                            }
                                                        }
                                                        div("form-group") {
                                                            label("example-order-$index") {
                                                                classes = setOf("form-label")
                                                                +"Order"
                                                            }
                                                            input {
                                                                type = InputType.number
                                                                name = "examples[$index].order"
                                                                classes = setOf("form-input")
                                                                required = true
                                                                value = example.order.toString()
                                                                min = "1"
                                                            }
                                                        }
                                                    }
                                                    div("form-group") {
                                                        label("example-code-$index") {
                                                            classes = setOf("form-label")
                                                            +"Code"
                                                        }
                                                        textArea {
                                                            name = "examples[$index].code"
                                                            classes = setOf("form-textarea")
                                                            required = true
                                                            rows = "6"
                                                            +example.code
                                                        }
                                                    }
                                                    div("form-group") {
                                                        label("example-explanation-$index") {
                                                            classes = setOf("form-label")
                                                            +"Explanation (Optional)"
                                                        }
                                                        textArea {
                                                            name = "examples[$index].explanation"
                                                            classes = setOf("form-textarea")
                                                            rows = "3"
                                                            +example.explanation
                                                        }
                                                    }
                                                    div("form-actions") {
                                                        button {
                                                            type = ButtonType.button
                                                            classes = setOf("btn-remove")
                                                            attributes["onclick"] = "removeExample(this)"
                                                            +"Remove Example"
                                                        }
                                                    }
                                                }
                                            }
                                        } else {
                                            // Empty example form
                                            div("example-form") {
                                                div("form-row") {
                                                    div("form-group") {
                                                        label("example-title-0") {
                                                            classes = setOf("form-label")
                                                            +"Example Title"
                                                        }
                                                        input {
                                                            type = InputType.text
                                                            name = "examples[0].title"
                                                            classes = setOf("form-input")
                                                            required = true
                                                            placeholder = "Enter example title"
                                                        }
                                                    }
                                                    div("form-group") {
                                                        label("example-order-0") {
                                                            classes = setOf("form-label")
                                                            +"Order"
                                                        }
                                                        input {
                                                            type = InputType.number
                                                            name = "examples[0].order"
                                                            classes = setOf("form-input")
                                                            required = true
                                                            value = "1"
                                                            min = "1"
                                                        }
                                                    }
                                                }
                                                div("form-group") {
                                                    label("example-code-0") {
                                                        classes = setOf("form-label")
                                                        +"Code"
                                                    }
                                                    textArea {
                                                        name = "examples[0].code"
                                                        classes = setOf("form-textarea")
                                                        required = true
                                                        placeholder = "Enter Kotlin code"
                                                        rows = "6"
                                                    }
                                                }
                                                div("form-group") {
                                                    label("example-explanation-0") {
                                                        classes = setOf("form-label")
                                                        +"Explanation (Optional)"
                                                    }
                                                    textArea {
                                                        name = "examples[0].explanation"
                                                        classes = setOf("form-textarea")
                                                        placeholder = "Explain what this code does..."
                                                        rows = "3"
                                                    }
                                                }
                                                div("form-actions") {
                                                    button {
                                                        type = ButtonType.button
                                                        classes = setOf("btn-remove")
                                                        attributes["onclick"] = "removeExample(this)"
                                                        +"Remove Example"
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    button {
                                        type = ButtonType.button
                                        classes = setOf("add-section-btn")
                                        attributes["onclick"] = "addExample()"
                                        +"Add Another Example"
                                    }
                                }

                                // Exercises Section
                                div("form-section") {
                                    h3 { +"Exercises" }
                                    div {
                                        id = "exercises-container"
                                        if (lesson.exercises.isNotEmpty()) {
                                            lesson.exercises.forEachIndexed { index, exercise ->
                                                div("exercise-form") {
                                                    div("form-row") {
                                                        div("form-group") {
                                                            label("exercise-title-$index") {
                                                                classes = setOf("form-label")
                                                                +"Exercise Title"
                                                            }
                                                            input {
                                                                type = InputType.text
                                                                name = "exercises[$index].title"
                                                                classes = setOf("form-input")
                                                                required = true
                                                                value = exercise.title
                                                            }
                                                        }
                                                        div("form-group") {
                                                            label("exercise-order-$index") {
                                                                classes = setOf("form-label")
                                                                +"Order"
                                                            }
                                                            input {
                                                                type = InputType.number
                                                                name = "exercises[$index].order"
                                                                classes = setOf("form-input")
                                                                required = true
                                                                value = exercise.order.toString()
                                                                min = "1"
                                                            }
                                                        }
                                                    }
                                                    div("form-group") {
                                                        label("exercise-problem-$index") {
                                                            classes = setOf("form-label")
                                                            +"Problem Statement"
                                                        }
                                                        textArea {
                                                            name = "exercises[$index].problem"
                                                            classes = setOf("form-textarea")
                                                            required = true
                                                            placeholder = "Describe the exercise problem..."
                                                            rows = "4"
                                                            +exercise.problem
                                                        }
                                                    }
                                                    div("form-group") {
                                                        label("exercise-solution-$index") {
                                                            classes = setOf("form-label")
                                                            +"Solution"
                                                        }
                                                        textArea {
                                                            name = "exercises[$index].solution"
                                                            classes = setOf("form-textarea")
                                                            required = true
                                                            placeholder = "Provide the solution code..."
                                                            rows = "6"
                                                            +exercise.solution
                                                        }
                                                    }
                                                    div("form-group") {
                                                        label("exercise-hint-$index") {
                                                            classes = setOf("form-label")
                                                            +"Hint (Optional)"
                                                        }
                                                        textArea {
                                                            name = "exercises[$index].hint"
                                                            classes = setOf("form-textarea")
                                                            placeholder = "Provide a hint for the exercise..."
                                                            rows = "2"
                                                            +(exercise.hint ?: "")
                                                        }
                                                    }
                                                    div("form-actions") {
                                                        button {
                                                            type = ButtonType.button
                                                            classes = setOf("btn-remove")
                                                            attributes["onclick"] = "removeExercise(this)"
                                                            +"Remove Exercise"
                                                        }
                                                    }
                                                }
                                            }
                                        } else {
                                            // Empty exercise form
                                            div("exercise-form") {
                                                div("form-row") {
                                                    div("form-group") {
                                                        label("exercise-title-0") {
                                                            classes = setOf("form-label")
                                                            +"Exercise Title"
                                                        }
                                                        input {
                                                            type = InputType.text
                                                            name = "exercises[0].title"
                                                            classes = setOf("form-input")
                                                            required = true
                                                            placeholder = "Enter exercise title"
                                                        }
                                                    }
                                                    div("form-group") {
                                                        label("exercise-order-0") {
                                                            classes = setOf("form-label")
                                                            +"Order"
                                                        }
                                                        input {
                                                            type = InputType.number
                                                            name = "exercises[0].order"
                                                            classes = setOf("form-input")
                                                            required = true
                                                            value = "1"
                                                            min = "1"
                                                        }
                                                    }
                                                }
                                                div("form-group") {
                                                    label("exercise-problem-0") {
                                                        classes = setOf("form-label")
                                                        +"Problem Statement"
                                                    }
                                                    textArea {
                                                        name = "exercises[0].problem"
                                                        classes = setOf("form-textarea")
                                                        required = true
                                                        placeholder = "Describe the exercise problem..."
                                                        rows = "4"
                                                    }
                                                }
                                                div("form-group") {
                                                    label("exercise-solution-0") {
                                                        classes = setOf("form-label")
                                                        +"Solution"
                                                    }
                                                    textArea {
                                                        name = "exercises[0].solution"
                                                        classes = setOf("form-textarea")
                                                        required = true
                                                        placeholder = "Provide the solution code..."
                                                        rows = "6"
                                                    }
                                                }
                                                div("form-group") {
                                                    label("exercise-hint-0") {
                                                        classes = setOf("form-label")
                                                        +"Hint (Optional)"
                                                    }
                                                    textArea {
                                                        name = "exercises[0].hint"
                                                        classes = setOf("form-textarea")
                                                        placeholder = "Provide a hint for the exercise..."
                                                        rows = "2"
                                                    }
                                                }
                                                div("form-actions") {
                                                    button {
                                                        type = ButtonType.button
                                                        classes = setOf("btn-remove")
                                                        attributes["onclick"] = "removeExercise(this)"
                                                        +"Remove Exercise"
                                                    }
                                                }
                                            }
                                        }
                                    }
                                    button {
                                        type = ButtonType.button
                                        classes = setOf("add-section-btn")
                                        attributes["onclick"] = "addExercise()"
                                        +"Add Another Exercise"
                                    }
                                }

                                div {
                                    style = "display: flex; gap: 1rem; margin-top: 2rem;"
                                    button {
                                        type = ButtonType.submit
                                        classes = setOf("btn")
                                        +"Update Lesson"
                                    }
                                    a("/admin/courses/${lesson.courseId}/lessons", classes = "btn btn-secondary") {
                                        +"Back to Lessons"
                                    }
                                }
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

        // Update Lesson Handler - UPDATED FOR MULTIPLE EXAMPLES/EXERCISES
        post("/admin/lessons/{id}/update") {
            val userSession = call.sessions.get<UserSession>()
            if (userSession?.isAdmin != true) {
                call.respondRedirect("/login")
                return@post
            }

            val lessonId = call.parameters["id"]?.toIntOrNull()
            if (lessonId == null) {
                call.respondRedirect("/admin")
                return@post
            }

            val parameters = call.receiveParameters()
            val title = parameters["title"] ?: ""
            val intro = parameters["intro"] ?: ""
            val content = parameters["content"] ?: ""
            val order = parameters["order"]?.toIntOrNull() ?: 1
            val videoUrl = parameters["videoUrl"]

            // Validate required fields
            if (title.isBlank() || intro.isBlank() || content.isBlank()) {
                call.respondRedirect("/admin/lessons/$lessonId/edit?error=missing_fields")
                return@post
            }

            // Get the current lesson to preserve courseId
            val courseRepository = CourseRepository()
            val currentLesson = courseRepository.getLessonById(lessonId)

            if (currentLesson == null) {
                call.respondRedirect("/admin")
                return@post
            }

            // Parse multiple examples
            val examples = mutableListOf<Example>()
            var exampleIndex = 0
            while (true) {
                val exampleTitle = parameters["examples[$exampleIndex].title"]
                val exampleCode = parameters["examples[$exampleIndex].code"]
                val exampleExplanation = parameters["examples[$exampleIndex].explanation"]
                val exampleOrder = parameters["examples[$exampleIndex].order"]?.toIntOrNull() ?: (exampleIndex + 1)

                // Stop if we don't find the next example
                if (exampleTitle == null && exampleCode == null) {
                    break
                }

                // Only add if we have required fields
                if (!exampleTitle.isNullOrBlank() && !exampleCode.isNullOrBlank()) {
                    examples.add(
                        Example(
                            lessonId = lessonId,
                            title = exampleTitle,
                            code = exampleCode,
                            explanation = exampleExplanation ?: "",
                            order = exampleOrder
                        )
                    )
                }
                exampleIndex++
            }

            // Parse multiple exercises
            val exercises = mutableListOf<Exercise>()
            var exerciseIndex = 0
            while (true) {
                val exerciseTitle = parameters["exercises[$exerciseIndex].title"]
                val exerciseProblem = parameters["exercises[$exerciseIndex].problem"]
                val exerciseSolution = parameters["exercises[$exerciseIndex].solution"]
                val exerciseHint = parameters["exercises[$exerciseIndex].hint"]
                val exerciseOrder = parameters["exercises[$exerciseIndex].order"]?.toIntOrNull() ?: (exerciseIndex + 1)

                // Stop if we don't find the next exercise
                if (exerciseTitle == null && exerciseProblem == null && exerciseSolution == null) {
                    break
                }

                // Only add if we have required fields
                if (!exerciseTitle.isNullOrBlank() && !exerciseProblem.isNullOrBlank() && !exerciseSolution.isNullOrBlank()) {
                    exercises.add(
                        Exercise(
                            lessonId = lessonId,
                            title = exerciseTitle,
                            problem = exerciseProblem,
                            solution = exerciseSolution,
                            hint = if (exerciseHint.isNullOrBlank()) null else exerciseHint,
                            order = exerciseOrder
                        )
                    )
                }
                exerciseIndex++
            }

            val lesson = Lesson(
                id = lessonId,
                courseId = currentLesson.courseId,
                title = title,
                intro = intro,
                content = content,
                order = order,
                videoUrl = if (videoUrl.isNullOrEmpty()) null else videoUrl,
                examples = examples,
                exercises = exercises
            )

            courseRepository.updateLesson(lesson)

            call.respondRedirect("/admin/courses/${currentLesson.courseId}/lessons?message=lesson_updated")
        }

        // Delete Lesson Handler
        post("/admin/lessons/{id}/delete") {
            val userSession = call.sessions.get<UserSession>()
            if (userSession?.isAdmin != true) {
                call.respondRedirect("/login")
                return@post
            }

            val lessonId = call.parameters["id"]?.toIntOrNull()
            if (lessonId == null) {
                call.respondRedirect("/admin")
                return@post
            }

            // Get the course ID before deletion for redirect
            val courseRepository = CourseRepository()
            val courseId = transaction {
                Lessons.selectAll().where { Lessons.id eq lessonId }.singleOrNull()?.get(Lessons.courseId)
            }

            if (courseId != null) {
                courseRepository.deleteLesson(lessonId)
                call.respondRedirect("/admin/courses/$courseId/lessons")
            } else {
                call.respondRedirect("/admin")
            }
        }

        // List quizzes for a course
        get("/admin/courses/{id}/quizzes") {
            val userSession = call.sessions.get<UserSession>()
            if (userSession?.isAdmin != true) {
                call.respondRedirect("/login")
                return@get
            }

            val courseId = call.parameters["id"]?.toIntOrNull()
            if (courseId == null) {
                call.respondRedirect("/admin")
                return@get
            }

            val courseRepository = CourseRepository()
            val course = courseRepository.getCourseById(courseId)

            if (course == null) {
                call.respondRedirect("/admin")
                return@get
            }

            val quizzes = quizRepository.getCourseQuizzes(courseId)

            call.respondHtml {
                lang = "en"
                head {
                    title { +"Manage Quizzes - Admin Dashboard" }
                    meta { charset = "UTF-8" }
                    meta { name = "viewport"; content = "width=device-width, initial-scale=1.0" }
                    link {
                        rel = "icon"
                        type = "image/png"
                        sizes = "32x32"
                        href = "/static/favicon.png"
                    }
                    link { rel = "stylesheet"; href = "/static/css/style.css" }
                    script { src = "/static/js/app.js" }
                }
                body {
                    header("header") {
                        div("nav") {
                            a("/", classes = "nav-logo") { +"Kotlin Learning App" }
                            div("nav-links") {
                                span { +"Admin: ${userSession.name}" }
                                a("/admin", classes = "nav-link") { +"Dashboard" }
                                a("/admin/courses/${course.id}/quizzes", classes = "nav-link active") { +"Quizzes" }
                                a("/", classes = "nav-link") { +"View Site" }
                                a("/logout", classes = "nav-link") { +"Logout" }
                            }
                        }
                    }
                    div("container") {
                        div {
                            style = "display: flex; justify-content: space-between; align-items: center; margin-bottom: 2rem;"
                            h1 { +"Manage Quizzes: ${course.title}" }
                            div {
                                a("/admin/courses/${course.id}/quizzes/new", classes = "btn") { +"Create New Quiz" }
                                a("/admin/courses/${course.id}/lessons", classes = "btn btn-secondary") { +"Manage Lessons" }
                                a("/admin", classes = "btn btn-secondary") { +"Back to Dashboard" }
                            }
                        }

                        if (quizzes.isNotEmpty()) {
                            div("admin-table") {
                                table {
                                    thead {
                                        tr {
                                            th { +"Title" }
                                            th { +"Questions" }
                                            th { +"Passing Score" }
                                            th { +"Time Limit" }
                                            th { +"Status" }
                                            th { +"Created" }
                                            th { +"Actions" }
                                        }
                                    }
                                    tbody {
                                        quizzes.forEach { quiz ->
                                            tr {
                                                td { strong { +quiz.title } }
                                                td { +"${quiz.questions.size}" }
                                                td { +"${quiz.passingScore}%" }
                                                td { +(quiz.timeLimit?.let { "$it min" } ?: "No limit") }
                                                td {
                                                    if (quiz.isPublished) {
                                                        span("status-published") { +"Published" }
                                                    } else {
                                                        span("status-draft") { +"Draft" }
                                                    }
                                                }
                                                td { +quiz.createdAt?.toString()?.substring(0, 10)!!}
                                                td {
                                                    div("action-buttons") {
                                                        a("/admin/quizzes/${quiz.id}/edit", classes = "btn btn-sm btn-secondary") { +"Edit" }
                                                        a("/admin/quizzes/${quiz.id}/questions", classes = "btn btn-sm") { +"Questions" }
                                                        form {
                                                            action = "/admin/quizzes/${quiz.id}/delete"
                                                            method = FormMethod.post
                                                            style = "margin: 0;"
                                                            button {
                                                                type = ButtonType.submit
                                                                classes = setOf("btn", "btn-sm", "btn-danger")
                                                                +"Delete"
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            div("empty-state") {
                                h3 { +"No Quizzes Yet" }
                                p { +"Get started by creating your first quiz for this course." }
                                a("/admin/courses/${course.id}/quizzes/new", classes = "btn") { +"Create Quiz" }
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

        // Create new quiz
        get("/admin/courses/{id}/quizzes/new") {
            val userSession = call.sessions.get<UserSession>()
            if (userSession?.isAdmin != true) {
                call.respondRedirect("/login")
                return@get
            }

            val courseId = call.parameters["id"]?.toIntOrNull()
            if (courseId == null) {
                call.respondRedirect("/admin")
                return@get
            }

            val courseRepository = CourseRepository()
            val course = courseRepository.getCourseById(courseId)

            if (course == null) {
                call.respondRedirect("/admin")
                return@get
            }

            call.respondHtml {
                lang = "en"
                head {
                    title { +"Create Quiz - Admin Dashboard" }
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
                                span { +"Admin: ${userSession.name}" }
                                a("/admin", classes = "nav-link") { +"Dashboard" }
                                a("/", classes = "nav-link") { +"View Site" }
                                a("/logout", classes = "nav-link") { +"Logout" }
                            }
                        }
                    }
                    div("container") {
                        div {
                            style = "max-width: 800px; margin: 0 auto;"
                            h1 { +"Create New Quiz for: ${course.title}" }

                            form {
                                action = "/admin/courses/${course.id}/quizzes"
                                method = FormMethod.post
                                div("form-section") {
                                    h3 { +"Quiz Information" }
                                    div("form-group") {
                                        label("title") {
                                            classes = setOf("form-label")
                                            +"Quiz Title"
                                        }
                                        input {
                                            type = InputType.text
                                            name = "title"
                                            classes = setOf("form-input")
                                            required = true
                                            placeholder = "Enter quiz title"
                                        }
                                    }
                                    div("form-group") {
                                        label("description") {
                                            classes = setOf("form-label")
                                            +"Description"
                                        }
                                        textArea {
                                            name = "description"
                                            classes = setOf("form-textarea")
                                            required = true
                                            placeholder = "Enter quiz description"
                                            rows = "3"
                                        }
                                    }
                                    div("form-row") {
                                        div("form-group") {
                                            label("passingScore") {
                                                classes = setOf("form-label")
                                                +"Passing Score (%)"
                                            }
                                            input {
                                                type = InputType.number
                                                name = "passingScore"
                                                classes = setOf("form-input")
                                                required = true
                                                min = "1"
                                                max = "100"
                                                value = "70"
                                            }
                                        }
                                        div("form-group") {
                                            label("timeLimit") {
                                                classes = setOf("form-label")
                                                +"Time Limit (minutes)"
                                            }
                                            input {
                                                type = InputType.number
                                                name = "timeLimit"
                                                classes = setOf("form-input")
                                                min = "1"
                                                placeholder = "Leave empty for no limit"
                                            }
                                        }
                                    }
                                    div("form-row") {
                                        div("form-group") {
                                            label("maxAttempts") {
                                                classes = setOf("form-label")
                                                +"Maximum Attempts"
                                            }
                                            input {
                                                type = InputType.number
                                                name = "maxAttempts"
                                                classes = setOf("form-input")
                                                required = true
                                                min = "1"
                                                value = "3"
                                            }
                                        }
                                        div("form-group") {
                                            div("checkbox-group") {
                                                input {
                                                    type = InputType.checkBox
                                                    name = "isPublished"
                                                    id = "isPublished"
                                                    value = "true"
                                                }
                                                label("isPublished") { +"Publish quiz immediately" }
                                            }
                                        }
                                    }
                                }
                                div {
                                    style = "display: flex; gap: 1rem;"
                                    button {
                                        type = ButtonType.submit
                                        classes = setOf("btn")
                                        +"Create Quiz"
                                    }
                                    a("/admin/courses/${course.id}/quizzes", classes = "btn btn-secondary") {
                                        +"Cancel"
                                    }
                                }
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

        // Create quiz handler
        post("/admin/courses/{id}/quizzes") {
            val userSession = call.sessions.get<UserSession>()
            if (userSession?.isAdmin != true) {
                call.respondRedirect("/login")
                return@post
            }

            val courseId = call.parameters["id"]?.toIntOrNull()
            if (courseId == null) {
                call.respondRedirect("/admin")
                return@post
            }

            val parameters = call.receiveParameters()
            val title = parameters["title"] ?: ""
            val description = parameters["description"] ?: ""
            val passingScore = parameters["passingScore"]?.toIntOrNull() ?: 70
            val timeLimit = parameters["timeLimit"]?.toIntOrNull()
            val maxAttempts = parameters["maxAttempts"]?.toIntOrNull() ?: 3
            val isPublished = parameters["isPublished"] == "true"

            if (title.isBlank() || description.isBlank()) {
                call.respondRedirect("/admin/courses/$courseId/quizzes/new?error=missing_fields")
                return@post
            }

            val quiz = Quiz(
                courseId = courseId,
                title = title,
                description = description,
                passingScore = passingScore,
                timeLimit = timeLimit,
                maxAttempts = maxAttempts,
                isPublished = isPublished
            )

            quizRepository.createQuiz(quiz)
            call.respondRedirect("/admin/courses/$courseId/quizzes?message=quiz_created")
        }

        // Edit quiz page
        get("/admin/quizzes/{id}/edit") {
            val userSession = call.sessions.get<UserSession>()
            if (userSession?.isAdmin != true) {
                call.respondRedirect("/login")
                return@get
            }

            val quizId = call.parameters["id"]?.toIntOrNull()
            if (quizId == null) {
                call.respondRedirect("/admin")
                return@get
            }

            val quiz = quizRepository.getQuizById(quizId)
            if (quiz == null) {
                call.respondRedirect("/admin")
                return@get
            }

            call.respondHtml {
                lang = "en"
                head {
                    title { +"Edit Quiz - Admin Dashboard" }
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
                                span { +"Admin: ${userSession.name}" }
                                a("/admin", classes = "nav-link") { +"Dashboard" }
                                a("/", classes = "nav-link") { +"View Site" }
                                a("/logout", classes = "nav-link") { +"Logout" }
                            }
                        }
                    }
                    div("container") {
                        div {
                            style = "max-width: 800px; margin: 0 auto;"
                            h1 { +"Edit Quiz: ${quiz.title}" }

                            form {
                                action = "/admin/quizzes/${quiz.id}/update"
                                method = FormMethod.post
                                div("form-section") {
                                    h3 { +"Quiz Information" }
                                    div("form-group") {
                                        label("title") {
                                            classes = setOf("form-label")
                                            +"Quiz Title"
                                        }
                                        input {
                                            type = InputType.text
                                            name = "title"
                                            classes = setOf("form-input")
                                            required = true
                                            value = quiz.title
                                        }
                                    }
                                    div("form-group") {
                                        label("description") {
                                            classes = setOf("form-label")
                                            +"Description"
                                        }
                                        textArea {
                                            name = "description"
                                            classes = setOf("form-textarea")
                                            required = true
                                            rows = "3"
                                            +quiz.description
                                        }
                                    }
                                    div("form-row") {
                                        div("form-group") {
                                            label("passingScore") {
                                                classes = setOf("form-label")
                                                +"Passing Score (%)"
                                            }
                                            input {
                                                type = InputType.number
                                                name = "passingScore"
                                                classes = setOf("form-input")
                                                required = true
                                                min = "1"
                                                max = "100"
                                                value = quiz.passingScore.toString()
                                            }
                                        }
                                        div("form-group") {
                                            label("timeLimit") {
                                                classes = setOf("form-label")
                                                +"Time Limit (minutes)"
                                            }
                                            input {
                                                type = InputType.number
                                                name = "timeLimit"
                                                classes = setOf("form-input")
                                                min = "1"
                                                value = quiz.timeLimit?.toString() ?: ""
                                                placeholder = "Leave empty for no limit"
                                            }
                                        }
                                    }
                                    div("form-row") {
                                        div("form-group") {
                                            label("maxAttempts") {
                                                classes = setOf("form-label")
                                                +"Maximum Attempts"
                                            }
                                            input {
                                                type = InputType.number
                                                name = "maxAttempts"
                                                classes = setOf("form-input")
                                                required = true
                                                min = "1"
                                                value = quiz.maxAttempts.toString()
                                            }
                                        }
                                        div("form-group") {
                                            div("checkbox-group") {
                                                input {
                                                    type = InputType.checkBox
                                                    name = "isPublished"
                                                    id = "isPublished"
                                                    value = "true"
                                                    if (quiz.isPublished) { checked = true }
                                                }
                                                label("isPublished") { +"Publish quiz" }
                                            }
                                        }
                                    }
                                }
                                div {
                                    style = "display: flex; gap: 1rem;"
                                    button {
                                        type = ButtonType.submit
                                        classes = setOf("btn")
                                        +"Update Quiz"
                                    }
                                    a("/admin/quizzes/${quiz.id}/questions", classes = "btn btn-secondary") {
                                        +"Manage Questions"
                                    }
                                    a("/admin/courses/${quiz.courseId}/quizzes", classes = "btn btn-secondary") {
                                        +"Cancel"
                                    }
                                }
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

        // Update quiz handler
        post("/admin/quizzes/{id}/update") {
            val userSession = call.sessions.get<UserSession>()
            if (userSession?.isAdmin != true) {
                call.respondRedirect("/login")
                return@post
            }

            val quizId = call.parameters["id"]?.toIntOrNull()
            if (quizId == null) {
                call.respondRedirect("/admin")
                return@post
            }

            val parameters = call.receiveParameters()
            val title = parameters["title"] ?: ""
            val description = parameters["description"] ?: ""
            val passingScore = parameters["passingScore"]?.toIntOrNull() ?: 70
            val timeLimit = parameters["timeLimit"]?.toIntOrNull()
            val maxAttempts = parameters["maxAttempts"]?.toIntOrNull() ?: 3
            val isPublished = parameters["isPublished"] == "true"

            if (title.isBlank() || description.isBlank()) {
                call.respondRedirect("/admin/quizzes/$quizId/edit?error=missing_fields")
                return@post
            }

            val existingQuiz = quizRepository.getQuizById(quizId)
            if (existingQuiz == null) {
                call.respondRedirect("/admin")
                return@post
            }

            val quiz = Quiz(
                id = quizId,
                courseId = existingQuiz.courseId,
                title = title,
                description = description,
                passingScore = passingScore,
                timeLimit = timeLimit,
                maxAttempts = maxAttempts,
                isPublished = isPublished
            )

            quizRepository.updateQuiz(quiz)
            call.respondRedirect("/admin/courses/${existingQuiz.courseId}/quizzes?message=quiz_updated")
        }

        // Delete quiz handler
        get("/admin/quizzes/{id}/delete") {
            val userSession = call.sessions.get<UserSession>()
            if (userSession?.isAdmin != true) {
                call.respondRedirect("/login")
                return@get
            }

            val quizId = call.parameters["id"]?.toIntOrNull()
            if (quizId == null) {
                call.respondRedirect("/admin")
                return@get
            }

            val quiz = quizRepository.getQuizById(quizId)
            if (quiz != null) {
                quizRepository.deleteQuiz(quizId)
                call.respondRedirect("/admin/courses/${quiz.courseId}/quizzes?message=quiz_deleted")
            } else {
                call.respondRedirect("/admin")
            }
        }

        // Manage quiz questions
        get("/admin/quizzes/{id}/questions") {
            val userSession = call.sessions.get<UserSession>()
            if (userSession?.isAdmin != true) {
                call.respondRedirect("/login")
                return@get
            }

            val quizId = call.parameters["id"]?.toIntOrNull()
            if (quizId == null) {
                call.respondRedirect("/admin")
                return@get
            }

            val quiz = quizRepository.getQuizById(quizId)
            if (quiz == null) {
                call.respondRedirect("/admin")
                return@get
            }

            call.respondHtml {
                lang = "en"
                head {
                    title { +"Manage Questions - Admin Dashboard" }
                    meta { charset = "UTF-8" }
                    meta { name = "viewport"; content = "width=device-width, initial-scale=1.0" }
                    link {
                        rel = "icon"
                        type = "image/png"
                        sizes = "32x32"
                        href = "/static/favicon.png"
                    }
                    link { rel = "stylesheet"; href = "/static/css/style.css" }
                    script { src = "/static/js/app.js" }
                }
                body {
                    header("header") {
                        div("nav") {
                            a("/", classes = "nav-logo") { +"Kotlin Learning App" }
                            div("nav-links") {
                                span { +"Admin: ${userSession.name}" }
                                a("/admin", classes = "nav-link") { +"Dashboard" }
                                a("/", classes = "nav-link") { +"View Site" }
                                a("/logout", classes = "nav-link") { +"Logout" }
                            }
                        }
                    }
                    div("container") {
                        div {
                            style = "max-width: 1000px; margin: 0 auto;"
                            div {
                                style = "display: flex; justify-content: space-between; align-items: center; margin-bottom: 2rem;"
                                h1 { +"Manage Questions: ${quiz.title}" }
                                div {
                                    a("/admin/quizzes/${quiz.id}/edit", classes = "btn btn-secondary") { +"Edit Quiz" }
                                    a("/admin/courses/${quiz.courseId}/quizzes", classes = "btn btn-secondary") { +"Back to Quizzes" }
                                }
                            }

                            // Add Question Form
                            div("form-section") {
                                h3 { +"Add New Question" }
                                form {
                                    action = "/admin/quizzes/${quiz.id}/questions"
                                    method = FormMethod.post
                                    div("form-group") {
                                        label("questionText") {
                                            classes = setOf("form-label")
                                            +"Question Text"
                                        }
                                        textArea {
                                            name = "questionText"
                                            classes = setOf("form-textarea")
                                            required = true
                                            placeholder = "Enter the question..."
                                            rows = "3"
                                        }
                                    }
                                    div("form-row") {
                                        div("form-group") {
                                            label("points") {
                                                classes = setOf("form-label")
                                                +"Points"
                                            }
                                            input {
                                                type = InputType.number
                                                name = "points"
                                                classes = setOf("form-input")
                                                required = true
                                                min = "1"
                                                value = "1"
                                            }
                                        }
                                        div("form-group") {
                                            label("order") {
                                                classes = setOf("form-label")
                                                +"Order"
                                            }
                                            input {
                                                type = InputType.number
                                                name = "order"
                                                classes = setOf("form-input")
                                                required = true
                                                min = "1"
                                                value = "${quiz.questions.size + 1}"
                                            }
                                        }
                                    }
                                    div("form-group") {
                                        label("explanation") {
                                            classes = setOf("form-label")
                                            +"Explanation (Optional)"
                                        }
                                        textArea {
                                            name = "explanation"
                                            classes = setOf("form-textarea")
                                            placeholder = "Explanation for the correct answer..."
                                            rows = "2"
                                        }
                                    }

                                    div("form-group") {
                                        label("questionCode") {
                                            classes = setOf("form-label")
                                            +"Code (Optional)"
                                        }
                                        textArea {
                                            name = "questionCode"
                                            classes = setOf("form-textarea")
                                            placeholder = "Enter Kotlin code"
                                            rows = "6"
                                        }
                                    }

                                    // Options section
                                    h4 { +"Options (Select the correct one)" }
                                    (1..4).forEach { index ->
                                        div("form-row") {
                                            style = "align-items: center;"
                                            div("form-group") {
                                                style = "flex: 1;"
                                                label("option$index") {
                                                    classes = setOf("form-label")
                                                    +"Option $index"
                                                }
                                                input {
                                                    type = InputType.text
                                                    name = "options[$index]"
                                                    classes = setOf("form-input")
                                                    required = if (index <= 2) true else false
                                                    placeholder = "Enter option text..."
                                                }
                                            }
                                            div("form-group") {
                                                style = "width: 100px;"
                                                div("checkbox-group") {
                                                    style = "margin-top: 1.5rem;"
                                                    input {
                                                        type = InputType.radio
                                                        name = "correctOption"
                                                        value = index.toString()
                                                        if (index == 1) { checked = true }
                                                    }
                                                    label("correctOption") { +"Correct" }
                                                }
                                            }
                                        }
                                    }

                                    button {
                                        type = ButtonType.submit
                                        classes = setOf("btn")
                                        +"Add Question"
                                    }
                                }
                            }

                            // Questions List
                            if (quiz.questions.isNotEmpty()) {
                                div {
                                    style = "margin-top: 2rem;"
                                    h3 { +"Existing Questions" }
                                    quiz.questions.forEach { question ->
                                        div("course-card") {
                                            div {
                                                style = "display: flex; justify-content: space-between; align-items: start; margin-bottom: 1rem;"
                                                div {
                                                    h4 {
                                                        style = "margin: 0;"
                                                        +"${question.order}. ${question.questionText}"
                                                    }
                                                    span {
                                                        style = "font-size: 0.9rem; color: #6c757d;"
                                                        +"${question.points} point(s)"
                                                    }
                                                }

                                                div("quiz-actions") {
                                                    a("/admin/questions/${question.id}/delete"){
                                                        classes = setOf("btn", "btn-sm", "btn-danger")
                                                        +"Delete"
                                                    }
                                                    a("/admin/questions/${question.id}/edit") {
                                                        classes = setOf("btn", "btn-sm", "btn-secondary")
                                                        +"Edit"
                                                    }
                                                }
                                            }

                                            if (question.options.isNotEmpty()) {
                                                ul {
                                                    style = "margin: 1rem 0; padding-left: 1.5rem;"
                                                    question.options.forEach { option ->
                                                        li {
                                                            if (option.isCorrect) {
                                                                style = "color: #28a745; font-weight: bold;"
                                                                +"✓ ${option.optionText}"
                                                            } else {
                                                                +option.optionText
                                                            }
                                                        }
                                                    }
                                                }
                                            }

                                            if (!question.explanation.isNullOrBlank()) {
                                                div {
                                                    style = "background: #f8f9fa; padding: 0.5rem; border-radius: 4px;"
                                                    small {
                                                        style = "color: #6c757d;"
                                                        +"Explanation: ${question.explanation}"
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            } else {
                                div("empty-state") {
                                    h3 { +"No Questions Yet" }
                                    p { +"Start by adding the first question to your quiz." }
                                }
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

        // Add question handler
        post("/admin/quizzes/{id}/questions") {
            val userSession = call.sessions.get<UserSession>()
            if (userSession?.isAdmin != true) {
                call.respondRedirect("/login")
                return@post
            }

            val quizId = call.parameters["id"]?.toIntOrNull()
            if (quizId == null) {
                call.respondRedirect("/admin")
                return@post
            }

            val parameters = call.receiveParameters()
            val questionText = parameters["questionText"] ?: ""
            val questionCode = parameters["questionCode"]
            val points = parameters["points"]?.toIntOrNull() ?: 1
            val order = parameters["order"]?.toIntOrNull() ?: 1
            val explanation = parameters["explanation"]
            val correctOption = parameters["correctOption"]?.toIntOrNull() ?: 1

            if (questionText.isBlank()) {
                call.respondRedirect("/admin/quizzes/$quizId/questions?error=missing_fields")
                return@post
            }

            // Create question
            val question = Question(
                quizId = quizId,
                questionText = questionText,
                questionCode = questionCode,
                points = points,
                explanation = if (explanation.isNullOrBlank()) null else explanation,
                order = order
            )

            val questionId = quizRepository.createQuestion(question)

            // Create options
            (1..4).forEach { index ->
                val optionText = parameters["options[$index]"]
                if (!optionText.isNullOrBlank()) {
                    val option = Option(
                        questionId = questionId,
                        optionText = optionText,
                        isCorrect = index == correctOption,
                        order = index
                    )
                    quizRepository.createOption(option)
                }
            }

            call.respondRedirect("/admin/quizzes/$quizId/questions?message=question_added")
        }

        // Delete question handler
        post("/admin/questions/{id}/delete") {
            val userSession = call.sessions.get<UserSession>()
            if (userSession?.isAdmin != true) {
                call.respondRedirect("/login")
                return@post
            }

            val questionId = call.parameters["id"]?.toIntOrNull()
            if (questionId == null) {
                call.respondRedirect("/admin")
                return@post
            }

            // Get quiz ID before deletion
            val quizId = transaction {
                Questions.selectAll().where { Questions.id eq questionId }.singleOrNull()?.get(Questions.quizId)
            }

            if (quizId != null) {
                // Delete options first
                Options.deleteWhere { Options.questionId eq questionId }
                // Delete question
                Questions.deleteWhere { Questions.id eq questionId }
                call.respondRedirect("/admin/quizzes/$quizId/questions?message=question_deleted")
            } else {
                call.respondRedirect("/admin")
            }
        }

        // update question handler
        post("/admin/questions/{id}/update") {

            val userSession = call.sessions.get<UserSession>()
            if (userSession?.isAdmin != true) {
                call.respondRedirect("/login")
                return@post
            }

            val parameters = call.receiveParameters()
            val questionText = parameters["questionText"] ?: ""
            val questionCode = parameters["questionCode"]
            val points = parameters["points"]?.toIntOrNull() ?: 1
            val order = parameters["order"]?.toIntOrNull() ?: 1
            val explanation = parameters["explanation"]
            val correctOption = parameters["correctOption"]?.toIntOrNull() ?: 1


            val questionId = call.parameters["id"]?.toIntOrNull()


            if (questionId == null) {
                call.respondRedirect("/admin")
                return@post
            }

            val quizId = transaction {
                Questions.selectAll().where { Questions.id eq questionId }.singleOrNull()?.get(Questions.quizId)
            }

            if (questionText.isBlank()) {
                call.respondRedirect("/admin/questions/$questionId/edit?error=missing_fields")
                return@post
            }

            val question = UpdateQuestion(
                id = questionId,
                questionText = questionText,
                questionCode = questionCode,
                points = points,
                explanation = if (explanation.isNullOrBlank()) null else explanation,
                order = order
            )

            val curQ = quizRepository.getQuestion(questionId)

            if (curQ == null) {
                call.respondRedirect("/admin/questions/$questionId/edit?error=missing_fields")
                return@post
            }

            if(curQ.questionText != question.questionText || curQ.explanation != question.explanation || curQ.questionCode != question.questionCode) {
                // Update question
                quizRepository.updateQuestion(question)
            }

            // Update options
            (1..4).forEach { index ->
                val optionText = parameters["options[$index]"]
                if (!optionText.isNullOrBlank()) {
                    val option = Option(
                        questionId = questionId,
                        optionText = optionText,
                        isCorrect = index == correctOption,
                        order = index
                    )

                    val curO = curQ.options.get(index - 1).copy(id = null)

                    if(curO != option) {
                        quizRepository.updateOption(option)
                    }
                }
            }

            if (quizId != null) {
                call.respondRedirect("/admin/quizzes/$quizId/questions?message=question_updated")
            } else {
                call.respondRedirect("/admin")
            }

        }

        // Edit Question handler
        get("/admin/questions/{id}/edit") {
            val userSession = call.sessions.get<UserSession>()
            if (userSession?.isAdmin != true) {
                call.respondRedirect("/login")
                return@get
            }

            val questionId = call.parameters["id"]?.toIntOrNull()
            if (questionId == null) {
                call.respondRedirect("/admin")
                return@get
            }

            val question = quizRepository.getQuestion(questionId)
            if (question == null) {
                call.respondRedirect("/admin")
                return@get
            }

            call.respondHtml {
                lang = "en"
                head {
                    title { +"Manage Questions - Admin Dashboard" }
                    meta { charset = "UTF-8" }
                    meta { name = "viewport"; content = "width=device-width, initial-scale=1.0" }
                    link {
                        rel = "icon"
                        type = "image/png"
                        sizes = "32x32"
                        href = "/static/favicon.png"
                    }
                    link { rel = "stylesheet"; href = "/static/css/style.css" }
                    script { src = "/static/js/app.js" }
                }

                body {
                    header("header") {
                        div("nav") {
                            a("/", classes = "nav-logo") { +"Kotlin Learning App" }
                            div("nav-links") {
                                span { +"Admin: ${userSession.name}" }
                                a("/admin", classes = "nav-link") { +"Dashboard" }
                                a("/", classes = "nav-link") { +"View Site" }
                                a("/logout", classes = "nav-link") { +"Logout" }
                            }
                        }
                    }
                    div("container") {
                        div {
                            style = "max-width: 1000px; margin: 0 auto;"

                            // Edit Question Form
                            div("form-section") {
                                h3 { +"Update Question" }
                                form {
                                    action = "/admin/questions/${question.id}/update"
                                    method = FormMethod.post
                                    div("form-group") {
                                        label("questionText") {
                                            classes = setOf("form-label")
                                            +"Question Text"
                                        }
                                        textArea {
                                            name = "questionText"
                                            classes = setOf("form-textarea")
                                            required = true
                                            placeholder = "Enter the question..."
                                            rows = "3"
                                            +question.questionText
                                        }
                                    }
                                    div("form-row") {
                                        div("form-group") {
                                            label("points") {
                                                classes = setOf("form-label")
                                                +"Points"
                                            }
                                            input {
                                                type = InputType.number
                                                name = "points"
                                                classes = setOf("form-input")
                                                required = true
                                                min = "1"
                                                value = "1"
                                            }
                                        }
                                        div("form-group") {
                                            label("order") {
                                                classes = setOf("form-label")
                                                +"Order"
                                            }
                                            input {
                                                type = InputType.number
                                                name = "order"
                                                classes = setOf("form-input")
                                                required = true
                                                min = "1"
                                                value = "${question.order}"
                                            }
                                        }
                                    }
                                    div("form-group") {
                                        label("explanation") {
                                            classes = setOf("form-label")
                                            +"Explanation (Optional)"
                                        }
                                        textArea {
                                            name = "explanation"
                                            classes = setOf("form-textarea")
                                            placeholder = "Explanation for the correct answer..."
                                            rows = "2"
                                            +(question.explanation ?: "")
                                        }
                                    }

                                    div("form-group") {
                                        label("questionCode") {
                                            classes = setOf("form-label")
                                            +"Code (Optional)"
                                        }
                                        textArea {
                                            name = "questionCode"
                                            classes = setOf("form-textarea")
                                            placeholder = "Enter Kotlin code"
                                            rows = "6"
                                            +(question.questionCode ?: "")
                                        }
                                    }

                                    // Options section
                                    h4 { +"Options (Select the correct one)" }
                                    question.options.forEach { option ->
                                        div("form-row") {
                                            style = "align-items: center;"
                                            div("form-group") {
                                                style = "flex: 1;"
                                                label("option${option.order}") {
                                                    classes = setOf("form-label")
                                                    +"Option ${option.order}"
                                                }
                                                input {
                                                    type = InputType.text
                                                    name = "options[${option.order}]"
                                                    classes = setOf("form-input")
                                                    required = true
                                                    placeholder = "Enter option text..."
                                                    value = option.optionText
                                                }
                                            }
                                            div("form-group") {
                                                style = "width: 100px;"
                                                div("checkbox-group") {
                                                    style = "margin-top: 1.5rem;"
                                                    input {
                                                        type = InputType.radio
                                                        name = "correctOption"
                                                        value = option.order.toString()
                                                        checked = option.isCorrect
                                                    }
                                                    label("correctOption") { +"Correct" }
                                                }
                                            }
                                        }
                                    }

                                    button {
                                        type = ButtonType.submit
                                        classes = setOf("btn")
                                        +"Update Question"
                                    }
                                }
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