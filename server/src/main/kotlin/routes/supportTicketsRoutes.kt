package com.apols.routes

import com.apols.models.CourseRepository
import com.apols.models.SupportTicket
import com.apols.models.TicketReply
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
import java.time.LocalDate
import kotlin.text.isBlank
import kotlin.text.toIntOrNull

fun Application.supportTicketsRoutes(
    courseRepository: CourseRepository
) {
    routing {

        // Support Routes
        get("/support") {
            val userSession = call.sessions.get<UserSession>()
            if (userSession == null) {
                call.respondRedirect("/login")
                return@get
            }

            val userTickets = courseRepository.getSupportTicketsByUser(userSession.userId)

            call.respondHtml {
                lang = "en"
                head {
                    title { +"Customer Support - Kotlin Learning App" }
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
                        h1 { +"Customer Support" }

                        div {

                            // Create New Ticket Form
                            div("form-section") {
                                h3 { +"Create New Support Ticket" }
                                form {
                                    action = "/support/tickets"
                                    method = FormMethod.post
                                    div("form-group") {
                                        label("title") {
                                            classes = setOf("form-label")
                                            +"Title"
                                        }
                                        input {
                                            type = InputType.text
                                            name = "title"
                                            classes = setOf("form-input")
                                            required = true
                                            placeholder = "Brief description of your issue"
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
                                            placeholder = "Please provide detailed information about your issue..."
                                            rows = "6"
                                        }
                                    }
                                    button {
                                        type = ButtonType.submit
                                        classes = setOf("btn")
                                        +"Submit Ticket"
                                    }
                                }
                            }
                        }

                        div {
                            h3 { +"My Support Tickets" }
                            if (userTickets.isNotEmpty()) {
                                userTickets.forEach { ticket ->
                                    div("container") {
                                        div("course-card") {
                                            div {
                                                style =
                                                    "display: flex; justify-content: space-between; align-items: start; margin-bottom: 1rem;"
                                                div {
                                                    h4 {
                                                        style = "margin: 0;"
                                                        a("/support/tickets/${ticket.id}") { +ticket.title }
                                                    }
                                                    span {
                                                        style = "font-size: 0.9rem; color: #6c757d;"
                                                        +"Created: ${
                                                            ticket.createdAt?.toString()?.substring(0, 10) ?: ""
                                                        }"
                                                    }
                                                }
                                                span {
                                                    classes = setOf(
                                                        when (ticket.status) {
                                                            "open" -> "status-draft"
                                                            "in_progress" -> "status-published"
                                                            "resolved" -> "status-published"
                                                            else -> "status-draft"
                                                        }
                                                    )
                                                    +ticket.status.replace("_", " ").replaceFirstChar { it.uppercase() }
                                                }
                                            }
                                            p {
                                                style = "color: #6c757d; margin: 0;"
                                                +ticket.description.take(150)
                                                +if (ticket.description.length > 150) "..." else ""
                                            }
                                            a("/support/tickets/${ticket.id}", classes = "btn btn-sm") {
                                                style = "margin-top: 1rem;"
                                                +"View Details"
                                            }
                                        }

                                    }
                                }
                            } else {
                                div("empty-state") {
                                    h3 { +"No Support Tickets" }
                                    p { +"You haven't created any support tickets yet." }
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

        // Create Support Ticket
        post("/support/tickets") {
            val userSession = call.sessions.get<UserSession>()
            if (userSession == null) {
                call.respondRedirect("/login")
                return@post
            }

            val parameters = call.receiveParameters()
            val title = parameters["title"] ?: ""
            val description = parameters["description"] ?: ""

            if (title.isBlank() || description.isBlank()) {
                call.respondRedirect("/support?error=missing_fields")
                return@post
            }

            val courseRepository = CourseRepository()
            val ticket = SupportTicket(
                userId = userSession.userId,
                title = title,
                description = description
            )

            courseRepository.createSupportTicket(ticket)
            call.respondRedirect("/support?message=ticket_created")
        }

        // View Ticket Details
        get("/support/tickets/{id}") {
            val userSession = call.sessions.get<UserSession>()
            if (userSession == null) {
                call.respondRedirect("/login")
                return@get
            }

            val ticketId = call.parameters["id"]?.toIntOrNull()
            if (ticketId == null) {
                call.respondRedirect("/support")
                return@get
            }

            val courseRepository = CourseRepository()
            val ticket = courseRepository.getSupportTicketById(ticketId)

            if (ticket == null || (ticket.userId != userSession.userId && !userSession.isAdmin)) {
                call.respondRedirect("/support")
                return@get
            }

            call.respondHtml {
                lang = "en"
                head {
                    title { +"Support Ticket - Kotlin Learning App" }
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
                                a("/support", classes = "nav-link") { +"Support" }
                                a("/profile", classes = "nav-link") { +"Profile" }
                                a("/", classes = "nav-link") { +"Courses" }
                                a("/support", classes = "nav-link") { +"Support" }
                                a("/logout", classes = "nav-link") { +"Logout" }
                                a("/privacy", classes = "nav-link") { +"Privacy Policy" }
                                if (userSession.isAdmin) {
                                    a("/admin", classes = "nav-link") { +"Admin" }
                                }
                            }
                        }
                    }
                    div("container") {
                        div {
                            style = "max-width: 800px; margin: 0 auto;"

                            div {
                                style =
                                    "display: flex; justify-content: space-between; align-items: center; margin-bottom: 2rem;"
                                h1 { +ticket.title }
                                span {
                                    classes = setOf(
                                        when (ticket.status) {
                                            "open" -> "status-draft"
                                            "in_progress" -> "status-published"
                                            "resolved" -> "status-published"
                                            else -> "status-draft"
                                        }
                                    )
                                    +ticket.status.replace("_", " ").replaceFirstChar { it.uppercase() }
                                }
                            }

                            div("course-card") {
                                h3 { +"Ticket Details" }
                                p {
                                    style = "white-space: pre-wrap;"
                                    +ticket.description
                                }
                                div {
                                    style = "margin-top: 1rem; font-size: 0.9rem; color: #6c757d;"
                                    +"Created by ${ticket.userName} on ${
                                        ticket.createdAt?.toString()?.substring(0, 16)?.replace("T", " ") ?: ""
                                    }"
                                }
                            }

                            // Replies
                            div {
                                style = "margin-top: 2rem;"
                                h2 { +"Replies" }

                                if (ticket.replies.isNotEmpty()) {
                                    ticket.replies.forEach { reply ->
                                        div("course-card") {
                                            div {
                                                style =
                                                    "display: flex; justify-content: space-between; margin-bottom: 1rem;"
                                                strong { +reply.userName!! }
                                                span {
                                                    style = "font-size: 0.9rem; color: #6c757d;"
                                                    +reply.createdAt?.toString()?.substring(0, 10)!!
                                                }
                                            }
                                            p {
                                                style = "white-space: pre-wrap; margin: 0;"
                                                +reply.message
                                            }
                                            if (reply.isAdminReply) {
                                                div {
                                                    style = "margin-top: 0.5rem;"
                                                    span("status-published") { +"Support Response" }
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    div("empty-state") {
                                        p { +"No replies yet." }
                                    }
                                }
                            }

                            // Add Reply Form
                            if (ticket.status != "resolved") {
                                div("form-section") {
                                    h3 {
                                        if (userSession.isAdmin) +"Add Reply as Admin" else +"Add Reply"
                                    }
                                    form {
                                        action = "/support/tickets/${ticket.id}/replies"
                                        method = FormMethod.post
                                        div("form-group") {
                                            label("message") {
                                                classes = setOf("form-label")
                                                +"Your Message"
                                            }
                                            textArea {
                                                name = "message"
                                                classes = setOf("form-textarea")
                                                required = true
                                                placeholder = "Type your reply here..."
                                                rows = "4"
                                            }
                                        }
                                        if (userSession.isAdmin) {
                                            div("form-group") {
                                                div("checkbox-group") {
                                                    input {
                                                        type = InputType.checkBox
                                                        name = "isAdminReply"
                                                        id = "isAdminReply"
                                                        value = "true"
                                                        checked = true
                                                    }
                                                    label("isAdminReply") { +"Mark as admin response" }
                                                }
                                            }
                                        }
                                        div {
                                            style = "display: flex; gap: 1rem;"
                                            button {
                                                type = ButtonType.submit
                                                classes = setOf("btn")
                                                +"Submit Reply"
                                            }
                                        }
                                    }
                                    if (userSession.isAdmin) {
                                        form {
                                            action = "/support/tickets/${ticket.id}/resolve"
                                            method = FormMethod.post
                                            style = "margin: 0;"
                                            button {
                                                type = ButtonType.submit
                                                classes = setOf("btn", "btn-success")
                                                +"Mark as Resolved"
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

        // Add Ticket Reply
        post("/support/tickets/{id}/replies") {
            val userSession = call.sessions.get<UserSession>()
            if (userSession == null) {
                call.respondRedirect("/login")
                return@post
            }

            val ticketId = call.parameters["id"]?.toIntOrNull()
            if (ticketId == null) {
                call.respondRedirect("/support")
                return@post
            }

            val parameters = call.receiveParameters()
            val message = parameters["message"] ?: ""
            val isAdminReply = parameters["isAdminReply"] == "true" && userSession.isAdmin

            if (message.isBlank()) {
                call.respondRedirect("/support/tickets/$ticketId?error=empty_message")
                return@post
            }

            val courseRepository = CourseRepository()
            val reply = TicketReply(
                ticketId = ticketId,
                userId = userSession.userId,
                message = message,
                isAdminReply = isAdminReply
            )

            courseRepository.addTicketReply(reply)

            // If admin is replying, update ticket status to in_progress
            if (isAdminReply) {
                courseRepository.updateTicketStatus(ticketId, "in_progress")
            }

            call.respondRedirect("/support/tickets/$ticketId")
        }

        // Resolve Ticket (Admin only)
        post("/support/tickets/{id}/resolve") {
            val userSession = call.sessions.get<UserSession>()
            if (userSession?.isAdmin != true) {
                call.respondRedirect("/login")
                return@post
            }

            val ticketId = call.parameters["id"]?.toIntOrNull()
            if (ticketId == null) {
                call.respondRedirect("/admin/support")
                return@post
            }

            val courseRepository = CourseRepository()
            courseRepository.updateTicketStatus(ticketId, "resolved")

            call.respondRedirect("/support/tickets/$ticketId")
        }

        // Admin Support Management
        get("/admin/support") {
            val userSession = call.sessions.get<UserSession>()
            if (userSession?.isAdmin != true) {
                call.respondRedirect("/login")
                return@get
            }

            val courseRepository = CourseRepository()
            val allTickets = courseRepository.getAllSupportTickets()

            call.respondHtml {
                lang = "en"
                head {
                    title { +"Support Management - Admin Dashboard" }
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
                                a("/admin/support", classes = "nav-link") { +"Support" }
                                a("/", classes = "nav-link") { +"View Site" }
                                a("/logout", classes = "nav-link") { +"Logout" }
                            }
                        }
                    }
                    div("container") {
                        h1 { +"Support Ticket Management" }

                        if (allTickets.isNotEmpty()) {
                            div("admin-table") {
                                table {
                                    thead {
                                        tr {
                                            th { +"Title" }
                                            th { +"User" }
                                            th { +"Status" }
                                            th { +"Created" }
                                            th { +"Replies" }
                                            th { +"Actions" }
                                        }
                                    }
                                    tbody {
                                        allTickets.forEach { ticket ->
                                            tr {
                                                td { strong { +ticket.title } }
                                                td { +ticket.userName!! }
                                                td {
                                                    span {
                                                        classes = setOf(
                                                            when (ticket.status) {
                                                                "open" -> "status-draft"
                                                                "in_progress" -> "status-published"
                                                                "resolved" -> "status-published"
                                                                else -> "status-draft"
                                                            }
                                                        )
                                                        +ticket.status.replace("_", " ")
                                                            .replaceFirstChar { it.uppercase() }
                                                    }
                                                }
                                                td { +ticket.createdAt?.toString()?.substring(0, 10)!! }
                                                td { +"${ticket.replies.size}" }
                                                td {
                                                    a("/support/tickets/${ticket.id}", classes = "btn btn-sm") {
                                                        +"View"
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        } else {
                            div("empty-state") {
                                h3 { +"No Support Tickets" }
                                p { +"There are no support tickets yet." }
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