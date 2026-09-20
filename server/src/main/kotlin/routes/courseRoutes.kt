package com.apols.routes

import com.apols.WhiteListPlugin
import com.apols.models.Certificate
import com.apols.models.Course
import com.apols.models.CourseRepository
import com.apols.models.Payment
import com.apols.models.QuizRepository
import com.apols.services.CertificateService
import com.apols.services.CertificateVerificationService
import com.apols.services.PaystackService
import com.apols.services.UserSession
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.Application
import io.ktor.server.html.respondHtml
import io.ktor.server.request.receiveParameters
import io.ktor.server.request.receiveText
import io.ktor.server.response.header
import io.ktor.server.response.respond
import io.ktor.server.response.respondBytes
import io.ktor.server.response.respondRedirect
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.route
import io.ktor.server.routing.routing
import io.ktor.server.sessions.get
import io.ktor.server.sessions.sessions
import kotlinx.coroutines.runBlocking
import kotlinx.html.ButtonType
import kotlinx.html.FormMethod
import kotlinx.html.HTML
import kotlinx.html.InputType
import kotlinx.html.a
import kotlinx.html.body
import kotlinx.html.br
import kotlinx.html.button
import kotlinx.html.classes
import kotlinx.html.code
import kotlinx.html.details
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
import kotlinx.html.iframe
import kotlinx.html.input
import kotlinx.html.label
import kotlinx.html.lang
import kotlinx.html.li
import kotlinx.html.link
import kotlinx.html.meta
import kotlinx.html.option
import kotlinx.html.p
import kotlinx.html.pre
import kotlinx.html.script
import kotlinx.html.select
import kotlinx.html.small
import kotlinx.html.span
import kotlinx.html.strong
import kotlinx.html.style
import kotlinx.html.summary
import kotlinx.html.textArea
import kotlinx.html.title
import kotlinx.html.ul
import kotlinx.html.unsafe
import kotlinx.serialization.json.Json
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlin.collections.set
import kotlin.text.isNotBlank
import kotlin.text.toIntOrNull
import kotlin.text.trim

fun Application.courseRoutes(
    courseRepository: CourseRepository,
    quizRepository: QuizRepository,
    paystackService: PaystackService,
    certificateService: CertificateService

) {
    routing {
        // Course detail page
        get("/course/{id}") {
            val userSession = call.sessions.get<UserSession>() ?: return@get call.respondRedirect("/login", true)
            val courseId = call.parameters["id"]?.toIntOrNull()
            val error = call.request.queryParameters["error"]

            if (courseId == null) {
                call.respondRedirect("/")
                return@get
            }

            val course = courseRepository.getCourseById(courseId, userSession.userId)

            if(course == null) {
                call.respondRedirect("/")
                return@get
            }
            val hasPaid = courseRepository.hasUserPaidForCourse(userSession.userId, course.id!!)


            call.respondHtml {
                lang = "en"
                head {
                    title { +"${course.title} - Kotlin Learning App" }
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
                                a("/profile", classes = "nav-link") { +"Profile" }
                                a("/", classes = "nav-link") { +"Courses" }
                                a("/support", classes = "nav-link") { +"Support" }
                                if (userSession.isAdmin) {
                                    a("/admin", classes = "nav-link") { +"Admin" }
                                }
                                a("/logout", classes = "nav-link") { +"Logout" }
                                a("/privacy", classes = "nav-link") { +"Privacy Policy" }
                            }
                        }
                    }

                    div("container") {
                        error?.let { errorType ->
                            div("alert alert-error") {
                                when (errorType) {
                                    "complete-course" -> +"Please complete all the course lessons to get your certificate."
                                    else -> +"An error occurred. Please try again."
                                }
                            }
                        }
                    }

                    div("container") {
                        div("course-detail-layout") {
                            // Main content
                            div {
                                h1 { +course.title }
                                if (course.userEnrolled) {
                                    div("progress-bar") {
                                        div("progress-fill") {
                                            style = "width: ${course.userProgress}%;"
                                        }
                                    }
                                    div {
                                        style =
                                            "text-align: center; color: #667eea; font-weight: 600; margin-bottom: 2rem;"
                                        +"Progress: ${"%.1f".format(course.userProgress)}%"
                                    }
                                }
                                p { +course.intro }
                                br
                                h2 { +"Course Introduction" }
                                p { +"Get ready to start your Kotlin learning journey! This course will take you from basics to advanced concepts." }
                                br
                                if (course.userEnrolled || hasPaid) {
                                    // User is already enrolled or has paid
                                    course.lessons.firstOrNull()?.let { firstLesson ->
                                        a("/course/${course.id}/lesson/${firstLesson.id}", classes = "btn") {
                                            +"Start Learning"
                                        }
                                    }
                                } else {
                                    if (course.price > 0) {
                                        // Paid course - show price and enroll button
                                        div {
                                            style = "text-align: center; margin: 2rem 0;"
                                            h3 { +"Enroll in this Course" }
                                            p {
                                                style =
                                                    "font-size: 1.5rem; font-weight: bold; color: #667eea; margin: 1rem 0;"
                                                +"$${course.price}"
                                            }
                                            form {
                                                action = "/course/${course.id}/enroll"
                                                method = FormMethod.post
                                                button {
                                                    type = ButtonType.submit
                                                    classes = setOf("btn")
                                                    +"Enroll Now & Pay"
                                                }
                                            }
                                        }
                                    } else {
                                        // Free course
                                        form {
                                            action = "/course/${course.id}/enroll"
                                            method = FormMethod.post
                                            button {
                                                type = ButtonType.submit
                                                classes = setOf("btn")
                                                +"Enroll for Free"
                                            }
                                        }
                                    }
                                }

                                // Reviews section
                                if (course.reviews.isNotEmpty()) {
                                    div("review-section") {
                                        h3 { +"Student Reviews" }
                                        course.reviews.forEach { review ->
                                            div("review-card") {
                                                div("review-header") {
                                                    div {
                                                        strong { +review.userName!! }
                                                        div("star-rating") {
                                                            val stars =
                                                                "★".repeat(review.rating) + "☆".repeat(5 - review.rating)
                                                            +stars
                                                        }
                                                    }
                                                    small {
                                                        +review.createdAt?.toString()?.substring(0, 10)!!
                                                    }
                                                }
                                                p { +review.comment }
                                            }
                                        }
                                    }
                                }

                                // Add review form
                                if (course.userEnrolled) {
                                    div("review-section") {
                                        h3 { +"Add Your Review" }
                                        form {
                                            action = "/course/${course.id}/review"
                                            method = FormMethod.post
                                            div("form-group") {
                                                label("rating") {
                                                    classes = setOf("form-label")
                                                    +"Rating"
                                                }
                                                select {
                                                    name = "rating"
                                                    classes = setOf("form-select")
                                                    required = true
                                                    option {
                                                        value = "5"
                                                        +"★★★★★"
                                                    }
                                                    option {
                                                        value = "4"
                                                        +"★★★★☆"
                                                    }
                                                    option {
                                                        value = "3"
                                                        +"★★★☆☆"
                                                    }
                                                    option {
                                                        value = "2"
                                                        +"★★☆☆☆"
                                                    }
                                                    option {
                                                        value = "1"
                                                        +"★☆☆☆☆"
                                                    }
                                                }
                                            }
                                            div("form-group") {
                                                label("comment") {
                                                    classes = setOf("form-label")
                                                    +"Comment"
                                                }
                                                textArea {
                                                    name = "comment"
                                                    classes = setOf("form-textarea")
                                                    required = true
                                                    placeholder = "Share your experience with this course..."
                                                }
                                            }
                                            button {
                                                type = ButtonType.submit
                                                classes = setOf("btn")
                                                +"Submit Review"
                                            }
                                        }
                                    }
                                }
                            }

                            // Sidebar - Lesson navigation
                            div("lesson-nav") {
                                h3 { +"Course Lessons" }
                                course.lessons.forEach { lesson ->
                                    div("lesson-item") {
                                        if (lesson.completed) {
                                            span("lesson-completed") { +"✓" }
                                        }
                                        a("/course/${course.id}/lesson/${lesson.id}") {
                                            +"${lesson.order}. ${lesson.title}"
                                        }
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

        // Lesson detail page
        get("/course/{courseId}/lesson/{lessonId}") {
            val userSession = call.sessions.get<UserSession>() ?: return@get call.respondRedirect("/login", true)
            val courseId = call.parameters["courseId"]?.toIntOrNull()
            val lessonId = call.parameters["lessonId"]?.toIntOrNull()

            if (courseId == null || lessonId == null) {
                call.respondRedirect("/")
                return@get
            }

            val course = courseRepository.getCourseById(courseId, userSession.userId)
            val lesson = courseRepository.getLesson(courseId, lessonId, userSession.userId)


            if (course == null || lesson == null) {
                call.respondRedirect("/")
                return@get
            }

            val quizzes = quizRepository.getCourseQuizzes(course.id!!, userSession.userId)

            call.respondHtml {
                lang = "en"
                head {
                    title { +"${lesson.title} - ${course.title} - Kotlin Learning App" }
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
                    script {
                        src = "https://unpkg.com/kotlin-playground@1"
                    }
                }
                body {
                    header("header") {
                        div("nav") {
                            a("/", classes = "nav-logo") { +"Kotlin Learning App" }
                            div("nav-links") {
                                span { +"Hello, ${userSession.name}" }
                                a("/profile", classes = "nav-link") { +"Profile" }
                                a("/", classes = "nav-link") { +"Courses" }
                                a("/support", classes = "nav-link") { +"Support" }
                                if (userSession.isAdmin) {
                                    a("/admin", classes = "nav-link") { +"Admin" }
                                }
                                a("/logout", classes = "nav-link") { +"Logout" }
                                a("/privacy", classes = "nav-link") { +"Privacy Policy" }
                            }
                        }
                    }
                    div("container") {
                        div("course-detail-layout") {
                            // Main content
                            div {
                                h1 { +course.title }
                                if (course.userEnrolled) {
                                    div("progress-bar") {
                                        div("progress-fill") {
                                            style = "width: ${course.userProgress}%;"
                                        }
                                    }
                                    div {
                                        style =
                                            "text-align: center; color: #667eea; font-weight: 600; margin-bottom: 2rem;"
                                        +"Progress: ${"%.1f".format(course.userProgress)}%"
                                    }
                                }
                                br
                                p { +course.intro }
                                br
                                h2 { +lesson.title }
                                br
                                p { +lesson.intro }
                                br
                                if (lesson.videoUrl != null) {
                                    div {
                                        style = "margin: 2rem 0;"
                                        iframe {
                                            width = "100%"
                                            height = "400"
                                            src = lesson.videoUrl
                                            attributes["frameborder"] = "0"
                                            attributes["allow"] =
                                                "accelerometer; autoplay; clipboard-write; encrypted-media; gyroscope; picture-in-picture"
                                            attributes["allowfullscreen"] = "true"
                                        }
                                    }
                                }

                                h3 { +"Content" }
                                br
                                div {
                                    style = "white-space: pre-wrap; line-height: 1.6;"
                                    +lesson.content
                                }

                                // Examples Section - Display all examples
                                if (lesson.examples.isNotEmpty()) {
                                    h3 { +"Examples" }
                                    div("examples-section") {
                                        lesson.examples.forEachIndexed { index, example ->
                                            div("example-card") {
                                                div("example-header") {
                                                    h4("example-title") { +example.title }
                                                    span("example-counter") { +"Example ${index + 1} of ${lesson.examples.size}" }
                                                }

                                                div("code-block-wrapper") {
                                                    pre("code-block") {
                                                        code("language-kotlin") { +example.code }
                                                    }
                                                }

                                                if (example.explanation.isNotBlank()) {
                                                    div("example-explanation") {
                                                        +example.explanation
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                // Exercises Section - Display all exercises
                                if (lesson.exercises.isNotEmpty()) {
                                    h3 { +"Exercises" }
                                    div("exercises-section") {
                                        lesson.exercises.forEachIndexed { index, exercise ->
                                            div("exercise-card") {
                                                div("exercise-header") {
                                                    h4("exercise-title") { +exercise.title }
                                                    span("exercise-counter") { +"Exercise ${index + 1} of ${lesson.exercises.size}" }
                                                }

                                                div {
                                                    style =
                                                        "white-space: pre-wrap; line-height: 1.6; margin-bottom: 1rem;"
                                                    +exercise.problem
                                                }

                                                if (exercise.hint != null) {
                                                    details {
                                                        style = "margin-bottom: 1rem;"
                                                        summary {
                                                            style = "cursor: pointer; font-weight: 600; color: #667eea;"
                                                            +"💡 Show Hint"
                                                        }
                                                        div("exercise-hint") {
                                                            +exercise.hint
                                                        }
                                                    }
                                                }

                                                details {
                                                    summary {
                                                        style = "cursor: pointer; font-weight: 600; color: #28a745;"
                                                        +"📝 Show Solution"
                                                    }

                                                    div("code-block-wrapper") {
                                                        pre("code-block") {
                                                            code { +exercise.solution }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                if (course.userEnrolled) {
                                    form {
                                        action = "/course/${course.id}/lesson/${lesson.id}/complete"
                                        method = FormMethod.post
                                        button {
                                            type = ButtonType.submit
                                            classes = setOf("btn", "btn-success")
                                            if (lesson.completed) {
                                                disabled = true
                                                +"✓ Completed"
                                            } else {
                                                +"Mark as Completed"
                                            }
                                        }
                                    }
                                }

                                // Navigation between lessons
                                div {
                                    style = "display: flex; justify-content: space-between; margin-top: 2rem;"

                                    course.lessons.find { it.order == lesson.order - 1 }?.let { prev ->
                                        a("/course/${course.id}/lesson/${prev.id}", classes = "btn btn-secondary") {
                                            +"← Previous Lesson"
                                        }
                                    }

                                    course.lessons.find { it.order == lesson.order + 1 }?.let { next ->
                                        a("/course/${course.id}/lesson/${next.id}", classes = "btn") {
                                            +"Next Lesson →"
                                        }
                                    }
                                }
                            }

                            // Sidebar - Lesson navigation
                            div("lesson-nav") {
                                h3 { +"Course Lessons" }
                                course.lessons.forEach { courseLesson ->
                                    div("lesson-item") {
                                        if (courseLesson.completed) {
                                            span("lesson-completed") { +"✓" }
                                        }
                                        a("/course/${course.id}/lesson/${courseLesson.id}") {
                                            +"${courseLesson.order}. ${courseLesson.title}"
                                        }
                                        if (courseLesson.id == lesson.id) {
                                            span {
                                                style =
                                                    "margin-left: auto; font-size: 0.8rem; color: #667eea; font-weight: 600;"
                                                +"Current"
                                            }
                                        }
                                    }
                                }
                            }

                            div("form-section") {
                                h3 { +"Course Quizzes" }

                                if (quizzes.isNotEmpty()) {
                                    quizzes.forEach { quiz ->
                                        div("course-card") {
                                            style = "margin-bottom: 1rem;"
                                            div {
                                                style = "display: flex; justify-content: space-between; align-items: center;"
                                                h4 { +quiz.title }
                                                if (quiz.userAttempts.isNotEmpty()) {
                                                    val bestScore = quiz.userAttempts.maxOfOrNull { it.score }
                                                    if (bestScore != null) {
                                                        span {
                                                            style = "background: ${if (bestScore >= quiz.passingScore) "#28a745" else "#dc3545"}; color: white; padding: 0.25rem 0.75rem; border-radius: 4px; font-weight: bold;"
                                                            +"${"%.1f".format(bestScore)}%"
                                                        }
                                                    }
                                                }
                                            }
                                            p {
                                                style = "color: #6c757d; margin: 0.5rem 0;"
                                                +quiz.description
                                            }
                                            div("course-meta") {
                                                div {
                                                    +"Passing Score: ${quiz.passingScore}%"
                                                }
                                                div {
                                                    +"Attempts Left: ${quiz.remainingAttempts}"
                                                }
                                                div {
                                                    +"Questions: ${quiz.questions.size}"
                                                }
                                            }

                                            if (quiz.userAttempts.isNotEmpty() && quiz.userAttempts.any { it.passed }) {
                                                a("/quiz/attempt/${quiz.userAttempts.first { it.passed }.id}/result", classes = "btn btn-success btn-sm") {
                                                    style = "margin-top: 1rem;"
                                                    +"View Result"
                                                }
                                            } else if (quiz.remainingAttempts > 0) {
                                                a("/course/${course.id}/quiz/${quiz.id}", classes = "btn btn-sm") {
                                                    style = "margin-top: 1rem;"
                                                    +"Take Quiz"
                                                }
                                            } else {
                                                span {
                                                    style = "color: #dc3545; margin-top: 1rem; display: inline-block;"
                                                    +"No attempts left"
                                                }
                                            }
                                        }
                                    }

                                    // Check if all quizzes are passed
                                    val allPassed = quizzes.all { quiz ->
                                        quiz.userAttempts.any { it.passed }
                                    }

                                    if (allPassed) {
                                        val certificate = runBlocking { courseRepository.getCertificateByIds(course.id,userSession.userId)}
                                        if (certificate != null) {
                                            div("alert alert-success") {
                                                style = "margin-top: 2rem;"
                                                h3 { +"🎉 Course Completed!" }
                                                p { +"You have successfully completed all quizzes for this course." }
                                                a("/course/${course.id}/certificate", classes = "btn") {
                                                    style = "margin-top: 1rem;"
                                                    +"View Certificate"
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    p { +"No quizzes available for this course yet." }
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

        // Payment Routes
        post("/course/{courseId}/enroll") {
            val userSession = call.sessions.get<UserSession>() ?: return@post call.respondRedirect("/login", true)

            val courseId = call.parameters["courseId"]?.toIntOrNull()
            if (courseId == null) {
                call.respondRedirect("/")
                return@post
            }

            val courseRepository = CourseRepository()
            val course = courseRepository.getCourseById(courseId)

            if (course == null) {
                call.respondRedirect("/")
                return@post
            }

            // Check if user has already paid or enrolled
            if (courseRepository.hasUserPaidForCourse(userSession.userId, courseId) || course.userEnrolled) {
                courseRepository.enrollUser(userSession.userId, courseId)
                call.respondRedirect("/course/$courseId")
                return@post
            }

            // For free courses, enroll directly
            if (course.price == 0.0) {
                courseRepository.enrollUser(userSession.userId, courseId)
                call.respondRedirect("/course/$courseId")
                return@post
            }

            // For paid courses, initiate payment
            val reference = "KOTLIN_${System.currentTimeMillis()}_${userSession.userId}"

            // Create pending payment record
            val payment = Payment(
                userId = userSession.userId,
                courseId = courseId,
                amount = course.price,
                paystackReference = reference,
                status = "pending"
            )

            // Initialize Paystack transaction
            try {
                val response = paystackService.initializeTransaction(
                    email = userSession.email,
                    amount = course.price,
                    reference = reference
                )

                if (response.status && response.data != null) {

                    courseRepository.createPayment(payment)

                    call.respondRedirect(response.data.authorization_url)
                } else {
                    // Handle payment initialization failure
                    call.respondRedirect("/course/$courseId?error=payment_failed")
                }
            } catch (e: Exception) {
                e.printStackTrace()
                call.respondRedirect("/course/$courseId?error=payment_error")
            }
        }

        route("/webhook") {
            install(WhiteListPlugin)

            post("/paystack") {
                try {
                    val payload = call.receiveText()

                    val webhookEvent = Json.decodeFromString<PaystackService.WebhookEvent>(payload)

                    val reference = webhookEvent.data.reference

                    val courseRepository = CourseRepository()
                    val payment = courseRepository.getPaymentByReference(reference)
                    if (payment == null) {
                        call.respond(HttpStatusCode.NotFound)
                        return@post
                    }


                    when (webhookEvent.event) {
                        "charge.success" -> {
                            val transactionData = webhookEvent.data

                            val data = paystackService.verifyTransaction(transactionData.reference)

                            if(data.data?.status == "success") {
                                // Update payment status
                                courseRepository.updatePaymentStatus(reference, "success")
                                courseRepository.enrollUser(payment.userId, payment.courseId)
                            }

                            // Enroll user in course
                        }

                        else -> {
                            courseRepository.updatePaymentStatus(reference, "failed")
                        }

                    }
                    call.respond(HttpStatusCode.OK, mapOf("status" to "processed"))
                } catch (e: Exception) {
                    e.printStackTrace()
                    call.respond(HttpStatusCode.InternalServerError, mapOf("error" to "Webhook processing failed"))
                }
            }

        }

        get("/course/{courseId}/certificate") {
            val userSession = call.sessions.get<UserSession>() ?: return@get call.respondRedirect("/login", true)

            val courseId = call.parameters["courseId"]?.toIntOrNull()
            if (courseId == null) {
                call.respondRedirect("/profile")
                return@get
            }

            val courseRepository = CourseRepository()

            // Check if user has completed the course
            if (!courseRepository.hasUserCompletedCourse(userSession.userId, courseId)) {
                call.respondRedirect("/course/$courseId?error=complete-course")
                return@get
            }

            val course = courseRepository.getCourseById(courseId)
            if (course == null) {
                call.respondRedirect("/profile")
                return@get
            }


            val certificate = courseRepository.getCertificateByIds(courseId, userSession.userId)
            if (certificate == null) {
                call.respondRedirect("/profile")
                return@get
            }

            val certificateId = certificate.certificateId

            call.respondHtml {
                lang = "en"
                head {
                    title { +"Certificate - ${course.title}" }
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
                    style {
                        unsafe {
                            +"""
                    .certificate-preview {
                        background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
                        border: 20px solid #8b5cf6;
                        padding: 3rem;
                        border-radius: 12px;
                        color: white;
                        text-align: center;
                        margin: 2rem 0;
                        position: relative;
                        overflow: hidden;
                    }
                    .certificate-preview::before {
                        content: "";
                        position: absolute;
                        top: -50%;
                        left: -50%;
                        width: 200%;
                        height: 200%;
                        background: radial-gradient(circle, rgba(255,255,255,0.1) 1px, transparent 1px);
                        background-size: 20px 20px;
                        animation: float 20s infinite linear;
                        z-index: 0;
                    }
                    .certificate-content {
                        position: relative;
                        z-index: 1;
                    }
                    @keyframes float {
                        0% { transform: translate(0, 0) rotate(0deg); }
                        100% { transform: translate(-20px, -20px) rotate(360deg); }
                    }
                    .certificate-corner {
                        position: absolute;
                        width: 50px;
                        height: 50px;
                        border: 3px solid rgba(255,255,255,0.3);
                    }
                    .corner-tl { top: 10px; left: 10px; border-right: none; border-bottom: none; }
                    .corner-tr { top: 10px; right: 10px; border-left: none; border-bottom: none; }
                    .corner-bl { bottom: 10px; left: 10px; border-right: none; border-top: none; }
                    .corner-br { bottom: 10px; right: 10px; border-left: none; border-top: none; }
                    """
                        }
                    }
                }
                body {
                    header("header") {
                        div("nav") {
                            a("/", classes = "nav-logo") { +"Kotlin Learning App" }
                            div("nav-links") {
                                span { +"Hello, ${userSession.name}" }
                                a("/profile", classes = "nav-link") { +"Profile" }
                                a("/", classes = "nav-link") { +"Courses" }
                                a("/support", classes = "nav-link") { +"Support" }
                                if (userSession.isAdmin) {
                                    a("/admin", classes = "nav-link") { +"Admin" }
                                }
                                a("/logout", classes = "nav-link") { +"Logout" }
                                a("/privacy", classes = "nav-link") { +"Privacy Policy" }
                            }
                        }
                    }
                    div("container") {
                        div {
                            style = "max-width: 800px; margin: 0 auto; text-align: center;"

                            h1 { +"🎉 Course Completed!" }
                            p {
                                style = "font-size: 1.2rem; color: #6c757d;"
                                +"Congratulations on completing ${course.title}"
                            }

                            // Enhanced Certificate Preview
                            div("certificate-preview") {
                                // Corner decorations
                                div("certificate-corner corner-tl") {}
                                div("certificate-corner corner-tr") {}
                                div("certificate-corner corner-bl") {}
                                div("certificate-corner corner-br") {}

                                div("certificate-content") {
                                    h2 {
                                        style =
                                            "margin: 0 0 2rem 0; font-size: 2.5rem; font-weight: bold; text-shadow: 2px 2px 4px rgba(0,0,0,0.3);"
                                        +"CERTIFICATE OF ACHIEVEMENT"
                                    }
                                    p {
                                        style = "font-size: 1.3rem; margin: 1rem 0; opacity: 0.9;"
                                        +"THIS CERTIFIES THAT"
                                    }
                                    h3 {
                                        style =
                                            "margin: 2rem 0; font-size: 2.5rem; border-bottom: 3px solid rgba(255,255,255,0.5); padding-bottom: 1rem; display: inline-block; text-shadow: 2px 2px 4px rgba(0,0,0,0.3);"
                                        +userSession.name.uppercase()
                                    }
                                    p {
                                        style = "font-size: 1.3rem; margin: 2rem 0; opacity: 0.9;"
                                        +"has successfully completed the course"
                                    }
                                    h4 {
                                        style =
                                            "margin: 1.5rem 0; font-size: 1.8rem; font-style: italic; text-shadow: 1px 1px 2px rgba(0,0,0,0.3);"
                                        +"\"${course.title}\""
                                    }
                                    div {
                                        style =
                                            "margin: 3rem 0 2rem 0; padding: 1.5rem; background: rgba(255,255,255,0.1); border-radius: 8px;"
                                        p {
                                            style = "margin: 0; font-size: 1.1rem;"
                                            +"Completed on ${certificate.issuedAt?.format(DateTimeFormatter.ofPattern("MMMM d, yyyy"))?.substring(0, 10)}"
                                        }
                                    }
                                    p {
                                        style = "margin-top: 2rem; font-size: 0.9rem; opacity: 0.7;"
                                        +"This certificate is issued by Kotlin Learning Academy and can be verified through our official records."
                                    }
                                }
                            }

                            // Add verification information
                            div {
                                style = "background: #f8f9fa; padding: 1.5rem; border-radius: 8px; margin-top: 2rem;"
                                h3 { +"Certificate Verification" }
                                p {
                                    style = "color: #6c757d;"
                                    +"Your certificate includes a unique verification ID that can be used to confirm its authenticity."
                                }
                                div {
                                    style =
                                        "display: grid; grid-template-columns: 1fr 1fr; gap: 1rem; margin-top: 1rem;"
                                    div {
                                        strong { +"Verification ID: " }
                                        code {
                                            style = "font-family: monospace; font-size: 1.1rem; color: #667eea;"
                                            +certificateId
                                        }
                                    }
                                }
                            }

                            div {
                                style =
                                    "display: flex; gap: 1rem; justify-content: center; margin-top: 2rem; flex-wrap: wrap;"
                                form {
                                    action = "/course/${courseId}/certificate/download"
                                    method = FormMethod.get
                                    button {
                                        type = ButtonType.submit
                                        classes = setOf("btn")
                                        style =
                                            "background: linear-gradient(135deg, #10b981 0%, #059669 100%); border: none;"
                                        +"📄 Download PDF Certificate"
                                    }
                                }
                                a("/certificates", classes = "btn btn-secondary") {
                                    +"📜 View All Certificates"
                                }
                                a("/profile", classes = "btn btn-secondary") {
                                    +"← Back to Profile"
                                }
                            }

                            // Certificate features
                            div {
                                style =
                                    "display: grid; grid-template-columns: repeat(auto-fit, minmax(200px, 1fr)); gap: 1rem; margin-top: 3rem;"
                                div("course-card") {
                                    h4 { +"🏅 Professional Design" }
                                    p { +"Elegant certificate with official branding and security features" }
                                }
                                div("course-card") {
                                    h4 { +"🔒 Secure Verification" }
                                    p { +"Unique certificate ID for verification and authenticity" }
                                }
                                div("course-card") {
                                    h4 { +"📱 Digital & Printable" }
                                    p { +"High-quality PDF suitable for digital sharing and printing" }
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

        get("/course/{courseId}/certificate/download") {
            val userSession = call.sessions.get<UserSession>() ?: return@get call.respondRedirect("/login", true)

            val courseId = call.parameters["courseId"]?.toIntOrNull()
            if (courseId == null) {
                call.respondRedirect("/profile")
                return@get
            }

            val courseRepository = CourseRepository()
            val certificate = courseRepository.getUserCertificates(userSession.userId)
                .find { it.courseId == courseId }

            if (certificate == null) {
                call.respondRedirect("/course/$courseId?error=certificate_not_found")
                return@get
            }

            val course = courseRepository.getCourseById(courseId)
            if (course == null) {
                call.respondRedirect("/profile")
                return@get
            }

            try {
                val pdfBytes = certificateService.generateCertificate(
                    userName = userSession.name,
                    courseTitle = course.title,
                    completionDate = certificate.issuedAt?.format(DateTimeFormatter.ofPattern("MMMM d, yyyy")) ?: LocalDateTime.now().format(DateTimeFormatter.ofPattern("MMMM d, yyyy")),
                    certificateId = certificate.certificateId
                )

                // Increment download count
                courseRepository.incrementDownloadCount(certificate.certificateId)

                call.response.header(
                    HttpHeaders.ContentDisposition,
                    "attachment; filename=\"certificate-${course.title.replace(" ", "_")}.pdf\""
                )
                call.respondBytes(bytes = pdfBytes, contentType = ContentType.Application.Pdf)
            } catch (e: Exception) {
                e.printStackTrace()
                call.respondRedirect("/course/$courseId?error=certificate_generation_failed")
            }
        }

        // My Certificates Page
        get("/certificates") {
            val userSession = call.sessions.get<UserSession>()
            if (userSession == null) {
                call.respondRedirect("/login")
                return@get
            }

            val courseRepository = CourseRepository()
            val certificates = courseRepository.getUserCertificates(userSession.userId)

            call.respondHtml {
                lang = "en"
                head {
                    title { +"My Certificates - Kotlin Learning App" }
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
                                span { +"Hello, ${userSession.name}" }
                                a("/profile", classes = "nav-link") { +"Profile" }
                                a("/", classes = "nav-link") { +"Courses" }
                                a("/support", classes = "nav-link") { +"Support" }
                                if (userSession.isAdmin) {
                                    a("/admin", classes = "nav-link") { +"Admin" }
                                }
                                a("/logout", classes = "nav-link") { +"Logout" }
                                a("/privacy", classes = "nav-link") { +"Privacy Policy" }
                            }
                        }
                    }
                    div("container") {
                        h1 { +"My Certificates" }

                        if (certificates.isNotEmpty()) {
                            div("enrolled-courses") {
                                certificates.forEach { certificate ->
                                    div("course-card") {
                                        div {
                                            style =
                                                "display: flex; justify-content: space-between; align-items: start; margin-bottom: 1rem;"
                                            div {
                                                h3 { +certificate.courseTitle!! }
                                                p {
                                                    style = "color: #6c757d; margin: 0.5rem 0;"
                                                    +"Issued: ${
                                                        certificate.issuedAt?.format(
                                                            DateTimeFormatter.ofPattern(
                                                                "MMMM d, yyyy"
                                                            )
                                                        )?.substring(0, 10) ?: ""
                                                    }"
                                                }
                                                p {
                                                    style = "font-size: 0.9rem; color: #6c757d;"
                                                    +"Certificate ID: ${certificate.certificateId}"
                                                }
                                                p {
                                                    style = "font-size: 0.9rem; color: #6c757d;"
                                                    +"Downloads: ${certificate.downloadCount}"
                                                }
                                            }
                                            span("status-published") { +"Verified" }
                                        }

                                        div {
                                            style = "display: flex; gap: 1rem; margin-top: 1rem;"
                                            a("/course/${certificate.courseId}/certificate", classes = "btn btn-sm") {
                                                +"View Certificate"
                                            }
                                            a(
                                                "/course/${certificate.courseId}/certificate/download",
                                                classes = "btn btn-sm btn-success"
                                            ) {
                                                +"Download PDF"
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            div("empty-state") {
                                h3 { +"No Certificates Yet" }
                                p { +"Complete courses to earn certificates!" }
                                a("/", classes = "btn") { +"Browse Courses" }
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

        get("/verify") {
            val userSession = call.sessions.get<UserSession>()

            call.respondHtml {
                lang = "en"
                head {
                    title { +"Verify Certificate - Kotlin Learning App" }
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
                                    a("/privacy", classes = "nav-link") { +"Privacy Policy" }
                                } else {
                                    a("/", classes = "nav-link") { +"Courses" }
                                    a("/register", classes = "nav-link") { +"Register" }
                                    a("/login", classes = "nav-link") { +"Login" }
                                    a("/privacy", classes = "nav-link") { +"Privacy Policy" }
                                }
                            }
                        }
                    }
                    div("container") {
                        div {
                            style = "max-width: 600px; margin: 0 auto; text-align: center;"

                            h1 { +"Verify Certificate" }
                            p {
                                style = "color: #6c757d; margin-bottom: 2rem;"
                                +"Enter your certificate ID to verify its authenticity"
                            }

                            div("form-section") {
                                form {
                                    action = "/verify/certificate"
                                    method = FormMethod.get
                                    div("form-group") {
                                        label("certificateId") {
                                            classes = setOf("form-label")
                                            +"Certificate ID"
                                        }
                                        input {
                                            type = InputType.text
                                            name = "id"
                                            classes = setOf("form-input")
                                            required = true
                                            placeholder = "Enter certificate ID (e.g., KLC-ABC12345-2024)"
                                            style = "text-align: center; font-family: monospace;"
                                        }
                                    }
                                    button {
                                        type = ButtonType.submit
                                        classes = setOf("btn")
                                        style = "width: 100%;"
                                        +"Verify Certificate"
                                    }
                                }
                            }

                            div {
                                style = "margin-top: 3rem; padding: 2rem; background: #f8f9fa; border-radius: 8px;"
                                h3 { +"How to Verify" }
                                div {
                                    style =
                                        "display: grid; grid-template-columns: repeat(auto-fit, minmax(150px, 1fr)); gap: 1rem; margin-top: 1rem;"
                                    div("course-card") {
                                        h4 { +"1. Find ID" }
                                        p {
                                            style = "font-size: 0.9rem; color: #6c757d;"
                                            +"Locate the certificate ID on your PDF certificate"
                                        }
                                    }
                                    div("course-card") {
                                        h4 { +"2. Enter ID" }
                                        p {
                                            style = "font-size: 0.9rem; color: #6c757d;"
                                            +"Type or paste the certificate ID above"
                                        }
                                    }
                                    div("course-card") {
                                        h4 { +"3. Verify" }
                                        p {
                                            style = "font-size: 0.9rem; color: #6c757d;"
                                            +"Click verify to check authenticity"
                                        }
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

        get("/verify/certificate") {
            val certificateId = call.request.queryParameters["id"]?.trim()

            if (certificateId.isNullOrEmpty()) {
                call.respondRedirect("/verify?error=missing_id")
                return@get
            }

            // Redirect to the clean URL format
            call.respondRedirect("/verify/certificate/$certificateId")
        }

        get("/verify/certificate/{certificateId}") {
            val certificateId = call.parameters["certificateId"]?.trim()

            if (certificateId.isNullOrEmpty()) {
                call.respondRedirect("/verify?error=invalid_id")
                return@get
            }

            val verificationService = CertificateVerificationService()
            val courseRepository = CourseRepository()

            // Validate certificate ID format
            if (!verificationService.validateCertificateId(certificateId)) {
                call.respondHtml {
                    lang = "en"
                    createVerificationPage(
                        title = "Invalid Certificate ID",
                        isValid = false,
                        errorMessage = "The certificate ID format is invalid. Please check and try again.",
                        certificateId = certificateId
                    )
                }
                return@get
            }

            // Record verification attempt
            val clientIp = verificationService.getClientIp(call)
            val userAgent = verificationService.getUserAgent(call)

            courseRepository.recordCertificateVerification(certificateId, clientIp, userAgent)

            // Look up certificate

            val certificate = courseRepository.getCertificateWithVerifications(certificateId)

            if (certificate == null) {
                call.respondHtml {
                    lang = "en"
                    createVerificationPage(
                        title = "Certificate Not Found",
                        isValid = false,
                        errorMessage = "No certificate found with the provided ID. Please verify the certificate ID and try again.",
                        certificateId = certificateId
                    )
                }
                return@get
            }

            val course = courseRepository.getCourseById(certificate.courseId)
            if (course == null) {
                call.respondHtml {
                    lang = "en"
                    createVerificationPage(
                        title = "Certificate Error",
                        isValid = false,
                        errorMessage = "Certificate data is incomplete. Please contact support.",
                        certificateId = certificateId
                    )
                }
                return@get
            }

            // Certificate is valid - show verification success
            call.respondHtml {
                lang = "en"
                createVerificationPage(
                    title = "Certificate Verified",
                    isValid = true,
                    certificate = certificate,
                    course = course,
                    maskedIp = verificationService.maskIp(clientIp)
                )
            }
        }

        // Mark lesson as completed
        post("/course/{courseId}/lesson/{lessonId}/complete") {
            val userSession = call.sessions.get<UserSession>()
            if (userSession == null) {
                call.respondRedirect("/login")
                return@post
            }

            val courseId = call.parameters["courseId"]?.toIntOrNull()
            val lessonId = call.parameters["lessonId"]?.toIntOrNull()
            if (courseId == null || lessonId == null) {
                call.respondRedirect("/")
                return@post
            }

            val courseRepository = CourseRepository()
            courseRepository.markLessonCompleted(userSession.userId, lessonId)

            call.respondRedirect("/course/$courseId/lesson/$lessonId")
        }
        // Add review
        post("/course/{courseId}/review") {
            val userSession = call.sessions.get<UserSession>()
            if (userSession == null) {
                call.respondRedirect("/login")
                return@post
            }

            val courseId = call.parameters["courseId"]?.toIntOrNull()
            if (courseId == null) {
                call.respondRedirect("/")
                return@post
            }

            val parameters = call.receiveParameters()
            val rating = parameters["rating"]?.toIntOrNull() ?: 0
            val comment = parameters["comment"] ?: ""

            if (rating in 1..5 && comment.isNotBlank()) {
                courseRepository.addReview(userSession.userId, courseId, rating, comment)
            }

            call.respondRedirect("/course/$courseId")
        }

        // API endpoints
        get("/api/courses") {
            val userSession = call.sessions.get<UserSession>()
            val courses = courseRepository.getAllCourses(userSession?.userId)
            call.respond(courses)
        }

        get("/api/course/{id}") {
            val userSession = call.sessions.get<UserSession>()
            val courseId = call.parameters["id"]?.toIntOrNull()
            if (courseId == null) {
                call.respond(mapOf("error" to "Invalid course ID"))
                return@get
            }

            val course = courseRepository.getCourseById(courseId, userSession?.userId)
            if (course == null) {
                call.respond(mapOf("error" to "Course not found"))
                return@get
            }

            call.respond(course)
        }


        // User Quiz Routes
        // Take quiz page
        get("/course/{courseId}/quiz/{quizId}") {
            val userSession = call.sessions.get<UserSession>()
            if (userSession == null) {
                call.respondRedirect("/login")
                return@get
            }

            val courseId = call.parameters["courseId"]?.toIntOrNull()
            val quizId = call.parameters["quizId"]?.toIntOrNull()
            if (courseId == null || quizId == null) {
                call.respondRedirect("/")
                return@get
            }

            val courseRepository = CourseRepository()
            val course = courseRepository.getCourseById(courseId, userSession.userId)
            val quiz = quizRepository.getQuizById(quizId, userSession.userId)

            if (course == null || quiz == null || !quiz.isPublished) {
                call.respondRedirect("/course/$courseId")
                return@get
            }

            // Check if user can take the quiz
            if (quiz.remainingAttempts <= 0) {
                call.respondRedirect("/course/$courseId?error=no_attempts_left")
                return@get
            }

            // Start new attempt
            val attemptId = quizRepository.startQuizAttempt(userSession.userId, quizId)

            call.respondHtml {
                lang = "en"
                head {
                    title { +"${quiz.title} - Kotlin Learning App" }
                    meta { charset = "UTF-8" }
                    meta { name = "viewport"; content = "width=device-width, initial-scale=1.0" }
                    link {
                        rel = "icon"
                        type = "image/png"
                        sizes = "32x32"
                        href = "/static/favicon.png"
                    }
                    link { rel = "stylesheet"; href = "/static/css/style.css" }
                    script {
                        unsafe {
                            +"""
                    var timeLimit = ${quiz.timeLimit ?: 0};
                    var timeLeft = timeLimit * 60;
                    var timerInterval;
                    
                    function startTimer() {
                        if (timeLimit > 0) {
                            timerInterval = setInterval(function() {
                                if (timeLeft <= 0) {
                                    clearInterval(timerInterval);
                                    document.getElementById('quiz-form').submit();
                                } else {
                                    timeLeft--;
                                    updateTimerDisplay();
                                }
                            }, 1000);
                        }
                    }
                    
                    function updateTimerDisplay() {
                        if (timeLimit > 0) {
                            var minutes = Math.floor(timeLeft / 60);
                            var seconds = timeLeft % 60;
                            document.getElementById('timer').textContent = 
                                minutes.toString().padStart(2, '0') + ':' + seconds.toString().padStart(2, '0');
                        }
                    }
                    
                    function submitQuiz() {
                        var timeTaken = timeLimit > 0 ? (timeLimit * 60) - timeLeft : 0;
                        document.getElementById('time-taken').value = timeTaken;
                        return true;
                    }
                    
                    window.onload = function() {
                        startTimer();
                        updateTimerDisplay();
                    };
                    """.trimIndent()
                        }
                    }
                }
                body {
                    header("header") {
                        div("nav") {
                            a("/", classes = "nav-logo") { +"Kotlin Learning App" }
                            div("nav-links") {
                                span { +"Hello, ${userSession.name}" }
                                a("/profile", classes = "nav-link") { +"Profile" }
                                a("/support", classes = "nav-link") { +"Support" }
                                a("/logout", classes = "nav-link") { +"Logout" }
                                a("/privacy", classes = "nav-link") { +"Privacy Policy" }
                            }
                        }
                    }
                    div("container") {
                        div {
                            style = "max-width: 800px; margin: 0 auto;"
                            div {
                                style = "display: flex; justify-content: space-between; align-items: center; margin-bottom: 2rem;"
                                h1 { +quiz.title }
                                if (quiz.timeLimit != null) {
                                    div {
                                        style = "background: #dc3545; color: white; padding: 0.5rem 1rem; border-radius: 4px; font-weight: bold;"
                                        span { id = "timer" }
                                    }
                                }
                            }

                            p { +quiz.description }

                            div {
                                style = "background: #f8f9fa; padding: 1rem; border-radius: 8px; margin-bottom: 2rem;"
                                div("course-meta") {
                                    div {
                                        +"Passing Score: ${quiz.passingScore}%"
                                    }
                                    div {
                                        +"Attempts Left: ${quiz.remainingAttempts}"
                                    }
                                    div {
                                        +"Questions: ${quiz.questions.size}"
                                    }
                                }
                            }

                            form {
                                id = "quiz-form"
                                action = "/quiz/attempt/$attemptId/submit"
                                method = FormMethod.post
                                attributes["onsubmit"] = "return submitQuiz();"

                                input {
                                    type = InputType.hidden
                                    id = "time-taken"
                                    name = "timeTaken"
                                }

                                quiz.questions.forEachIndexed { index, question ->
                                    div("course-card") {
                                        h4 {
                                            +"${index + 1}. ${question.questionText}"
                                            small {
                                                style = "color: #6c757d; margin-left: 0.5rem;"
                                                +"(${question.points} point${if (question.points != 1) "s" else ""})"
                                            }
                                        }

                                        question.questionCode?.let {
                                            div("code-block-wrapper") {
                                                pre("code-block") {
                                                    code("language-kotlin") { +it }
                                                }
                                            }
                                        }

                                        question.options.forEach { option ->
                                            div {
                                                style = "margin: 0.5rem 0;"
                                                input {
                                                    type = InputType.radio
                                                    name = "answers[${question.id}]"
                                                    value = option.id.toString()
                                                    id = "q${question.id}_o${option.id}"
                                                    required = true
                                                }
                                                label {
                                                    htmlFor = "q${question.id}_o${option.id}"
                                                    style = "margin-left: 0.5rem;"
                                                    +option.optionText
                                                }
                                            }
                                        }

                                        question.explanation?.let {
                                            details {
                                                style = "margin-bottom: 1rem;"
                                                summary {
                                                    style = "cursor: pointer; font-weight: 600; color: #667eea;"
                                                    +"💡 Show Hint"
                                                }
                                                div("exercise-hint") {
                                                    +it
                                                }
                                            }
                                        }
                                    }
                                }

                                div {
                                    style = "text-align: center; margin-top: 2rem;"
                                    button {
                                        type = ButtonType.submit
                                        classes = setOf("btn", "btn-success")
                                        style = "padding: 1rem 3rem; font-size: 1.2rem;"
                                        +"Submit Quiz"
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
    }
}


fun HTML.createVerificationPage(
    title: String,
    isValid: Boolean,
    errorMessage: String? = null,
    certificateId: String? = null,
    certificate: Certificate? = null,
    course: Course? = null,
    maskedIp: String? = null,
) {
    head {
        title { +"$title - Kotlin Learning App" }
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
        style {
            unsafe {
                +"""
                .verification-result {
                    text-align: center;
                    padding: 2rem;
                    border-radius: 12px;
                    margin: 2rem 0;
                }
                .verification-valid {
                    background: linear-gradient(135deg, #d4edda 0%, #c3e6cb 100%);
                    border: 2px solid #28a745;
                }
                .verification-invalid {
                    background: linear-gradient(135deg, #f8d7da 0%, #f5c6cb 100%);
                    border: 2px solid #dc3545;
                }
                .certificate-details {
                    background: white;
                    padding: 2rem;
                    border-radius: 8px;
                    margin: 2rem 0;
                    text-align: left;
                }
                .verification-badge {
                    font-size: 5rem;
                    margin-bottom: 1rem;
                }
                .verification-stats {
                    display: grid;
                    grid-template-columns: repeat(auto-fit, minmax(200px, 1fr));
                    gap: 1rem;
                    margin: 2rem 0;
                }
                .verification-stat {
                    background: white;
                    padding: 1.5rem;
                    border-radius: 8px;
                    text-align: center;
                }
                .qr-code {
                    font-family: monospace;
                    background: white;
                    padding: 1rem;
                    border-radius: 8px;
                    margin: 1rem 0;
                    white-space: pre;
                    overflow-x: auto;
                }
                """
            }
        }
    }
    body {
        header("header") {
            div("nav") {
                a("/", classes = "nav-logo") { +"Kotlin Learning App" }
                div("nav-links") {
                    a("/verify", classes = "nav-link") { +"Verify Certificate" }
                    a("/", classes = "nav-link") { +"Courses" }
                    a("/register", classes = "nav-link") { +"Register" }
                    a("/login", classes = "nav-link") { +"Login" }
                }
            }
        }
        div("container") {
            div {
                style = "max-width: 800px; margin: 0 auto;"

                if (isValid && certificate != null && course != null) {
                    // Valid certificate display
                    div("verification-result verification-valid") {
                        div("verification-badge") { +"✅" }
                        h1 { +"Certificate Verified" }
                        p {
                            style = "font-size: 1.2rem; color: #155724;"
                            +"This certificate is authentic and valid"
                        }
                    }

                    div("certificate-details") {
                        h2 { +"Certificate Details" }
                        div {
                            style = "display: grid; grid-template-columns: 1fr 1fr; gap: 1rem;"
                            div {
                                strong { +"Certificate ID:" }
                                br {}
                                code {
                                    style = "font-family: monospace; font-size: 1.1rem; color: #667eea;"
                                    +certificate.certificateId
                                }
                            }
                            div {
                                strong { +"Issued To:" }
                                br {}
                                +certificate.userName!!
                            }
                            div {
                                strong { +"Course:" }
                                br {}
                                +course.title
                            }
                            div {
                                strong { +"Issue Date:" }
                                br {}
                                +certificate.issuedAt?.format(DateTimeFormatter.ofPattern("MMMM d, yyyy"))?.substring(0, 10)!!
                            }
                        }
                    }

                    div("verification-stats") {
                        div("verification-stat") {
                            span("profile-stat-number") { +"${certificate.downloadCount}" }
                            span("profile-stat-label") { +"Downloads" }
                        }
                        div("verification-stat") {
                            span("profile-stat-number") { +"${certificate.verificationCount}" }
                            span("profile-stat-label") { +"Verifications" }
                        }
                        div("verification-stat") {
                            span("profile-stat-number") {
                                +certificate.issuedAt?.format(DateTimeFormatter.ofPattern("MMM yyyy"))?.substring(0, 10)!!
                            }
                            span("profile-stat-label") { +"Issued" }
                        }
                    }

                    // QR Code placeholder
                    div {
                        style = "text-align: center; margin: 2rem 0;"
                        h3 { +"Quick Verification" }
                        p {
                            style = "color: #6c757d;"
                            +"Scan this code to verify anytime"
                        }
                    }

                    // Verification metadata
                    div {
                        style = "background: #f8f9fa; padding: 1rem; border-radius: 8px; margin-top: 2rem;"
                        h4 { +"Verification Information" }
                        div {
                            style = "display: grid; grid-template-columns: 1fr 1fr; gap: 0.5rem; font-size: 0.9rem;"
                            div {
                                strong { +"Verified:" }
                                +" ${LocalDateTime.now().format(DateTimeFormatter.ofPattern("MMM d, yyyy 'at' h:mm a")).substring(0, 10)}"
                            }
                            div {
                                strong { +"IP Address:" }
                                +" ${maskedIp ?: "Not recorded"}"
                            }
                        }
                    }

                } else {
                    // Invalid certificate display
                    div("verification-result verification-invalid") {
                        div("verification-badge") { +"❌" }
                        h1 { +title }
                        errorMessage?.let { message ->
                            p {
                                style = "font-size: 1.2rem; color: #721c24;"
                                +message
                            }
                        }
                        certificateId?.let { id ->
                            div {
                                style = "margin: 1rem 0;"
                                strong { +"Certificate ID:" }
                                br {}
                                code {
                                    style = "font-family: monospace; color: #6c757d;"
                                    +id
                                }
                            }
                        }
                    }

                    div {
                        style = "text-align: center; margin-top: 2rem;"
                        a("/verify", classes = "btn") {
                            +"Try Another Certificate"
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
