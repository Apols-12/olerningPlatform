package com.apols.routes

import com.apols.models.Answer
import com.apols.models.Answers
import com.apols.models.CourseRepository
import com.apols.models.Options
import com.apols.models.Questions
import com.apols.models.QuizAttempts
import com.apols.models.QuizRepository
import com.apols.services.CertificateService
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
import io.ktor.util.toMap
import kotlinx.coroutines.async
import kotlinx.html.a
import kotlinx.html.body
import kotlinx.html.div
import kotlinx.html.footer
import kotlinx.html.h1
import kotlinx.html.h2
import kotlinx.html.h3
import kotlinx.html.head
import kotlinx.html.header
import kotlinx.html.lang
import kotlinx.html.li
import kotlinx.html.link
import kotlinx.html.meta
import kotlinx.html.p
import kotlinx.html.span
import kotlinx.html.style
import kotlinx.html.title
import kotlinx.html.ul
import org.jetbrains.exposed.v1.core.JoinType
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import java.time.LocalDate
import kotlin.collections.component1
import kotlin.collections.component2
import kotlin.text.toIntOrNull

fun Application.quizRoutes(
    quizRepository: QuizRepository,
    courseRepository: CourseRepository,
    certificateService: CertificateService
) {
    routing {
        // Submit quiz handler
        post("/quiz/attempt/{id}/submit") {
            val userSession = call.sessions.get<UserSession>()
            if (userSession == null) {
                call.respondRedirect("/login")
                return@post
            }

            val attemptId = call.parameters["id"]?.toIntOrNull()
            if (attemptId == null) {
                call.respondRedirect("/")
                return@post
            }

            val parameters = call.receiveParameters()
            val timeTaken = parameters["timeTaken"]?.toIntOrNull() ?: 0

            // Parse answers
            val answers = mutableMapOf<Int, Int?>()
            parameters.toMap().forEach {(key, value) ->
                if (key.startsWith("answers[")) {
                    val questionId = key.removePrefix("answers[").removeSuffix("]").toIntOrNull()
                    val optionId = value[0].toIntOrNull()
                    if (questionId != null) {
                        answers[questionId] = optionId
                    }
                }
            }

            val result = quizRepository.submitQuizAttempt(attemptId, answers, timeTaken)

            // Check if user has completed all quizzes and issue certificate if needed
            if (result.passed) {
                val hasCompleted = quizRepository.hasUserCompletedAllQuizzes(userSession.userId, result.quiz.courseId)
                if (hasCompleted) {
                    val certificate = courseRepository.getCertificateByIds(userSession.userId, result.quiz.courseId)
                    if (certificate == null) {
                        val certificateId = certificateService.generateCertificateId()
                        courseRepository.issueCertificate(userSession.userId, result.quiz.courseId, certificateId)
                    }
                }
            }

            call.respondRedirect("/quiz/attempt/$attemptId/result")
        }

        // Quiz result page
        get("/quiz/attempt/{id}/result") {
            val userSession = call.sessions.get<UserSession>()
            if (userSession == null) {
                call.respondRedirect("/login")
                return@get
            }

            val attemptId = call.parameters["id"]?.toIntOrNull()
            if (attemptId == null) {
                call.respondRedirect("/")
                return@get
            }

            // Get attempt details
            val attempt = transaction {
                QuizAttempts.selectAll().where { QuizAttempts.id eq attemptId }.singleOrNull()?.let { row ->
                    quizRepository.rowToQuizAttempt(row)
                }
            }

            if (attempt == null || attempt.userId != userSession.userId) {
                call.respondRedirect("/")
                return@get
            }

            val quiz = quizRepository.getQuizById(attempt.quizId, userSession.userId)
            if (quiz == null) {
                call.respondRedirect("/")
                return@get
            }

            // Get answers
            val answers = transaction {
                Answers
                    .innerJoin(Questions)
                    .join(Options, onColumn = Answers.selectedOptionId, otherColumn = Options.id, joinType = JoinType.LEFT)
                    .selectAll().where { Answers.attemptId eq attemptId }
                    .map {
                        Answer(
                            id = it[Answers.id],
                            attemptId = it[Answers.attemptId],
                            questionId = it[Answers.questionId],
                            selectedOptionId = it[Answers.selectedOptionId],
                            isCorrect = it[Answers.isCorrect]
                        )
                    }
            }

            // Check if course is completed
            val courseRepository = CourseRepository()
            val course = async { courseRepository.getCourseById(quiz.courseId, userSession.userId) }.await()
            val hasCompletedAll = quizRepository.hasUserCompletedAllQuizzes(userSession.userId, quiz.courseId)

            val correctAnswers = answers.count { it.isCorrect }
            val wrongAnswers = answers.size - correctAnswers
            val percentage = attempt.score

            call.respondHtml {
                lang = "en"
                head {
                    title { +"Quiz Result - Kotlin Learning App" }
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
                                span { +"Hello, ${userSession.name}" }
                                a("/profile", classes = "nav-link") { +"Profile" }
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
                        div {
                            style = "max-width: 800px; margin: 0 auto; text-align: center;"

                            if (attempt.passed) {
                                div {
                                    style = "color: #28a745; font-size: 4rem; margin-bottom: 1rem;"
                                    +"✓"
                                }
                                h1 { +"Quiz Passed!" }
                            } else {
                                div {
                                    style = "color: #dc3545; font-size: 4rem; margin-bottom: 1rem;"
                                    +"✗"
                                }
                                h1 { +"Quiz Failed" }
                            }

                            div {
                                style = "background: white; padding: 2rem; border-radius: 12px; box-shadow: 0 4px 6px rgba(0,0,0,0.1); margin: 2rem 0;"
                                h2 { +quiz.title }

                                div("course-meta") {
                                    style = "justify-content: center; gap: 2rem; margin: 1.5rem 0;"
                                    div {
                                        span("profile-stat-number") { +"${"%.1f".format(percentage)}%" }
                                        span("profile-stat-label") { +"Score" }
                                    }
                                    div {
                                        span("profile-stat-number") { +"$correctAnswers" }
                                        span("profile-stat-label") { +"Correct" }
                                    }
                                    div {
                                        span("profile-stat-number") { +"$wrongAnswers" }
                                        span("profile-stat-label") { +"Wrong" }
                                    }
                                }

                                div("progress-bar") {
                                    style = "margin: 2rem auto; max-width: 400px;"
                                    div("progress-fill") {
                                        style = "width: ${percentage}%; background: ${if (attempt.passed) "#28a745" else "#dc3545"};"
                                    }
                                }

                                div {
                                    style = "display: flex; justify-content: center; gap: 1rem; margin-top: 1rem;"
                                    span {
                                        style = "color: #6c757d;"
                                        +"Passing Score: ${quiz.passingScore}%"
                                    }
                                    span {
                                        style = "color: #6c757d;"
                                        +"Time Taken: ${attempt.timeTaken / 60}m ${attempt.timeTaken % 60}s"
                                    }
                                }

                                if (attempt.passed) {
                                    div {
                                        style = "margin-top: 2rem;"
                                        span("status-published") {
                                            style = "font-size: 1.1rem; padding: 0.5rem 1rem;"
                                            +"PASSED"
                                        }
                                    }
                                } else {
                                    div {
                                        style = "margin-top: 2rem;"
                                        span("status-draft") {
                                            style = "font-size: 1.1rem; padding: 0.5rem 1rem;"
                                            +"FAILED"
                                        }
                                    }
                                }
                            }

                            if (hasCompletedAll && course != null) {
                                div("alert alert-success") {
                                    style = "margin: 2rem 0;"
                                    h3 { +"🎉 Course Completed!" }
                                    p { +"Congratulations! You have successfully completed all quizzes for ${course.title}." }
                                    p { +"You can now download your certificate of completion." }
                                    a("/course/${quiz.courseId}/certificate/download", classes = "btn") {
                                        style = "margin-top: 1rem;"
                                        +"Download Certificate"
                                    }
                                }
                            }

                            div {
                                style = "display: flex; gap: 1rem; justify-content: center; margin-top: 2rem;"
                                a("/course/${quiz.courseId}", classes = "btn") { +"Back to course" }
                                if (quiz.remainingAttempts > 0 && !attempt.passed) {
                                    a("/course/${quiz.courseId}/quiz/${quiz.id}", classes = "btn btn-secondary") { +"Try Again" }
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