package com.apols.routes

import com.apols.models.CourseRepository
import com.apols.services.AuthService
import com.apols.services.EmailService
import com.apols.services.UserSession
import io.ktor.http.HttpStatusCode
import io.ktor.server.application.Application
import io.ktor.server.html.respondHtml
import io.ktor.server.request.receiveParameters
import io.ktor.server.response.respond
import io.ktor.server.response.respondRedirect
import io.ktor.server.routing.get
import io.ktor.server.routing.post
import io.ktor.server.routing.routing
import io.ktor.server.sessions.clear
import io.ktor.server.sessions.get
import io.ktor.server.sessions.sessions
import io.ktor.server.sessions.set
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
import kotlinx.html.style
import kotlinx.html.title
import kotlinx.html.ul
import java.time.LocalDate

fun Application.authRoutes(
    authService: AuthService,
    courseRepository: CourseRepository

) {
    routing {
        // Login page
        get("/login") {

            call.respondHtml {
                lang = "en"
                head {
                    title { +"Login - Kotlin Learning App" }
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
                                a("/", classes = "nav-link") { +"Courses" }
                                a("/verify", classes = "nav-link") { +"Verify Certificate" }
                                a("/register", classes = "nav-link") { +"Register" }
                                a("/privacy", classes = "nav-link") { +"Privacy Policy" }
                            }
                        }
                    }

                    div("auth-container") {
                        h2("auth-title") { +"Login to your account" }

                        form {
                            action = "/login"
                            method = FormMethod.post
                            div("form-group") {
                                label("email") {
                                    classes = setOf("form-label")
                                    +"Email"
                                }
                                input {
                                    type = InputType.email
                                    name = "email"
                                    id = "email"
                                    classes = setOf("form-input")
                                    required = true
                                }
                            }
                            div("form-group") {
                                label("password") {
                                    classes = setOf("form-label")
                                    +"Password"
                                }
                                input {
                                    type = InputType.password
                                    name = "password"
                                    id = "password"
                                    classes = setOf("form-input")
                                    required = true
                                }
                            }
                            button {
                                type = ButtonType.submit
                                classes = setOf("btn")
                                style = "width: 100%;"
                                +"Login"
                            }
                        }
                        p {
                            style = "text-align: center; margin-top: 1rem;"
                            +"Don't have an account? "
                            a("/register") { +"Register here" }
                        }
                        p {
                            style = "text-align: center; margin-top: 1rem;"
                            +"Don't remember the password? "
                            a("/reset-password-request") { +"Reset your password" }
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

        // Register page
        get("/register") {

            val error = call.parameters["error"]

            call.respondHtml {
                lang = "en"
                head {
                    title { +"Register - Kotlin Learning App" }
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
                                a("/", classes = "nav-link") { +"Courses" }
                                a("/verify", classes = "nav-link") { +"Verify Certificate" }
                                a("/login", classes = "nav-link") { +"Login" }
                                a("/privacy", classes = "nav-link") { +"Privacy Policy" }
                            }
                        }
                    }

                    div("container") {
                        error?.let { errorType ->
                            div("alert alert-error") {
                                +errorType
                            }
                        }
                    }

                    div("auth-container") {
                        h2("auth-title") { +"Create an account" }

                        form {
                            action = "/register"
                            method = FormMethod.post
                            div("form-group") {
                                label("name") {
                                    classes = setOf("form-label")
                                    +"Full Name"
                                }
                                input {
                                    type = InputType.text
                                    name = "name"
                                    id = "name"
                                    classes = setOf("form-input")
                                    required = true
                                }
                            }
                            div("form-group") {
                                label("email") {
                                    classes = setOf("form-label")
                                    +"Email"
                                }
                                input {
                                    type = InputType.email
                                    name = "email"
                                    id = "email"
                                    classes = setOf("form-input")
                                    required = true
                                }
                            }

                            div("form-group") {
                                label("password") {
                                    classes = setOf("form-label")
                                    +"Password"
                                }
                                input {
                                    type = InputType.password
                                    name = "password"
                                    id = "password"
                                    classes = setOf("form-input")
                                    required = true
                                    minLength = "6"
                                }
                            }
                            div("form-group") {
                                div("checkbox-group") {
                                    input {
                                        type = InputType.checkBox
                                        name = "acceptPrivacy"
                                        id = "acceptPrivacy"
                                        required = true
                                    }
                                    label("acceptPrivacy") {
                                        +"I agree to the "
                                        a("/privacy") { +"Privacy Policy" }
                                        +" and "
                                        a("/terms") { +"Terms of Service" }
                                    }
                                }
                            }
                            button {
                                type = ButtonType.submit
                                classes = setOf("btn")
                                style = "width: 100%;"
                                +"Register"
                            }
                        }
                        p {
                            style = "text-align: center; margin-top: 1rem;"
                            +"Already have an account? "
                            a("/login") { +"Login here" }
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

        // Login form submission
        post("/login") {
            val parameters = call.receiveParameters()
            val email = parameters["email"] ?: ""
            val password = parameters["password"] ?: ""


            val user = authService.authenticateUser(email, password)
            if (user != null) {
                call.sessions.set(UserSession(user.id!!, user.email, user.name, user.isAdmin))
                call.respondRedirect("/")
            } else {
                call.respondHtml {
                    head {
                        title { +"Login - Kotlin Learning App" }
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
                        header {
                            div("nav") {
                                a("/", classes = "nav-logo") { +"Kotlin Learning App" }
                                div("nav-links") {
                                    a("/", classes = "nav-link") { +"Courses" }
                                    a("/login", classes = "nav-link") { +"Login" }
                                    a("/register", classes = "nav-link") { +"Register" }
                                    a("/privacy", classes = "nav-link") { +"Privacy Policy" }
                                }
                            }
                        }
                        div("auth-container") {
                            h2("auth-title") { +"Login to Your Account" }

                            div("alert alert-error") { +"Invalid email or password" }

                            form {
                                action = "/login"
                                method = FormMethod.post
                                div("form-group") {
                                    label("email") {
                                        classes = setOf("form-label")
                                        +"Email"
                                    }
                                    input {
                                        type = InputType.email
                                        name = "email"
                                        id = "email"
                                        classes = setOf("form-input")
                                        required = true
                                    }
                                }
                                div("form-group") {
                                    label("password") {
                                        classes = setOf("form-label")
                                        +"Password"
                                    }
                                    input {
                                        type = InputType.password
                                        name = "password"
                                        id = "password"
                                        classes = setOf("form-input")
                                        required = true
                                    }
                                }
                                button {
                                    type = ButtonType.submit
                                    classes = setOf("btn")
                                    style = "width: 100%;"
                                    +"Login"
                                }
                            }
                            p {
                                style = "text-align: center; margin-top: 1rem;"
                                +"Don't have an account? "
                                a("/register") { +"Register here" }
                            }
                            p {
                                style = "text-align: center; margin-top: 1rem;"
                                +"Don't remember the password? "
                                a("/reset-passord-request") { +"Reset your password" }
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

        // Register form submission
        post("/register") {
            val parameters = call.receiveParameters()
            val email = parameters["email"] ?: ""
            val password = parameters["password"] ?: ""
            val nameR = parameters["name"] ?: ""

            if (password.length < 6) {
                call.respondHtml {
                    lang = "en"
                    head {
                        title { +"Register - Kotlin Learning App" }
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
                                    a("/", classes = "nav-link") { +"Courses" }
                                    a("/login", classes = "nav-link") { +"Login" }
                                    a("/register", classes = "nav-link") { +"Register" }
                                    a("/privacy", classes = "nav-link") { +"Privacy Policy" }
                                }
                            }
                        }
                        div("auth-container") {
                            h2("auth-title") { +"Create Account" }

                            div("alert alert-error") { +"Password must be at least 6 characters" }

                            form {
                                action = "/register"
                                method = FormMethod.post
                                div("form-group") {
                                    label("name") {
                                        classes = setOf("form-label")
                                        +"Full Name"
                                    }
                                    input {
                                        type = InputType.text
                                        name = "name"
                                        id = "name"
                                        classes = setOf("form-input")
                                        required = true
                                    }
                                }
                                div("form-group") {
                                    label("email") {
                                        classes = setOf("form-label")
                                        +"Email"
                                    }
                                    input {
                                        type = InputType.email
                                        name = "email"
                                        id = "email"
                                        classes = setOf("form-input")
                                        required = true
                                    }
                                }
                                div("form-group") {
                                    label("password") {
                                        classes = setOf("form-label")
                                        +"Password"
                                    }
                                    input {
                                        type = InputType.password
                                        name = "password"
                                        id = "password"
                                        classes = setOf("form-input")
                                        required = true
                                        minLength = "6"
                                    }
                                }
                                div("form-group") {
                                    div("checkbox-group") {
                                        input {
                                            type = InputType.checkBox
                                            name = "acceptPrivacy"
                                            id = "acceptPrivacy"
                                            required = true
                                        }
                                        label("acceptPrivacy") {
                                            +"I agree to the "
                                            a("/privacy") { +"Privacy Policy" }
                                            +" and "
                                            a("/terms") { +"Terms of Service" }
                                        }
                                    }
                                }

                                button {
                                    type = ButtonType.submit
                                    classes = setOf("btn")
                                    style = "width: 100%;"
                                    +"Register"
                                }
                            }
                            p {
                                style = "text-align: center; margin-top: 1rem;"
                                +"Already have an account? "
                                a("/login") { +"Login here" }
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
                return@post
            }


            val user = authService.createUser(email, password, nameR)
            if (user != null) {
                val code = courseRepository.generatePassCodeOnRegistration(user.id!!)
                EmailService.sendVerificationEmail(to = email, code = code)
                call.sessions.set(UserSession(user.id, user.email, user.name, user.isAdmin))
                call.respondRedirect("/verify-email")
            } else {
                call.respondHtml {
                    lang = "en"
                    head {
                        title { +"Register - Kotlin Learning App" }
                        meta { charset = "UTF-8" }
                        meta {
                            name = "viewport"
                            content = "width=device-width, initial-scale=1.0"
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
                                    a("/login", classes = "nav-link") { +"Login" }
                                    a("/register", classes = "nav-link") { +"Register" }
                                    a("/privacy", classes = "nav-link") { +"Privacy Policy" }
                                }
                            }
                        }
                        div("auth-container") {
                            h2("auth-title") { +"Create Account" }

                            div("alert alert-error") { +"Email already exists" }

                            form {
                                action = "/register"
                                method = FormMethod.post
                                div("form-group") {
                                    label("name") {
                                        classes = setOf("form-label")
                                        +"Full Name"
                                    }
                                    input {
                                        type = InputType.text
                                        name = "name"
                                        id = "name"
                                        classes = setOf("form-input")
                                        required = true
                                    }
                                }
                                div("form-group") {
                                    label("email") {
                                        classes = setOf("form-label")
                                        +"Email"
                                    }
                                    input {
                                        type = InputType.email
                                        name = "email"
                                        id = "email"
                                        classes = setOf("form-input")
                                        required = true
                                    }
                                }
                                div("form-group") {
                                    label("password") {
                                        classes = setOf("form-label")
                                        +"Password"
                                    }
                                    input {
                                        type = InputType.password
                                        name = "password"
                                        id = "password"
                                        classes = setOf("form-input")
                                        required = true
                                        minLength = "6"
                                    }
                                }
                                div("form-group") {
                                    div("checkbox-group") {
                                        input {
                                            type = InputType.checkBox
                                            name = "acceptPrivacy"
                                            id = "acceptPrivacy"
                                            required = true
                                        }
                                        label("acceptPrivacy") {
                                            +"I agree to the "
                                            a("/privacy") { +"Privacy Policy" }
                                            +" and "
                                            a("/terms") { +"Terms of Service" }
                                        }
                                    }
                                }
                                button {
                                    type = ButtonType.submit
                                    classes = setOf("btn")
                                    style = "width: 100%;"
                                    +"Register"
                                }
                            }
                            p {
                                style = "text-align: center; margin-top: 1rem;"
                                +"Already have an account? "
                                a("/login") { +"Login here" }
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

        get("/verify-email") {
            val error = call.parameters["error"]
            call.respondHtml {
                lang = "en"
                head {
                    title { +"Register - Kotlin Learning App" }
                    meta { charset = "UTF-8" }
                    meta {
                        name = "viewport"
                        content = "width=device-width, initial-scale=1.0"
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
                                a("/login", classes = "nav-link") { +"Login" }
                                a("/register", classes = "nav-link") { +"Register" }
                                a("/privacy", classes = "nav-link") { +"Privacy Policy" }
                            }
                        }
                    }
                    div("auth-container") {
                        h2("auth-title") { +"Verify your email" }
                        error?.let {
                            div("alert alert-error") { +it }
                        }
                        form {
                            action = "/verify-email"
                            method = FormMethod.post
                            div("form-group") {
                                label("email") {
                                    classes = setOf("form-label")
                                    +"Code"
                                }
                                input {
                                    type = InputType.text
                                    name = "code"
                                    id = "email"
                                    classes = setOf("form-input")
                                    required = true
                                }
                            }

                            button {
                                type = ButtonType.submit
                                classes = setOf("btn")
                                style = "width: 100%;"
                                +"Verify"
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

        post("/verify-email") {
            try {
                val user = call.sessions.get<UserSession>() ?: return@post call.respondRedirect("/login", true)
                val parameters = call.receiveParameters()
                val code = parameters["code"] ?: ""
                val isSuccess = courseRepository.verifyEmail(userId = user.userId, code = code)
                if (isSuccess) {
                    call.respondRedirect("/?message=Your email has been verify", true)
                } else {
                    authService.deleteUser(user.userId)
                    call.respondRedirect("/verify-email?error=Failed to verify the email", true)
                }
            } catch (e: Exception) {
                e.printStackTrace()
                call.respond(HttpStatusCode.InternalServerError, "Internal server error")
            }
        }

        get("/reset-password-request") {
            val error = call.parameters["error"]
            call.respondHtml {
                lang = "en"
                head {
                    title { +"Register - Kotlin Learning App" }
                    meta { charset = "UTF-8" }
                    meta {
                        name = "viewport"
                        content = "width=device-width, initial-scale=1.0"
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
                                a("/login", classes = "nav-link") { +"Login" }
                                a("/register", classes = "nav-link") { +"Register" }
                                a("/privacy", classes = "nav-link") { +"Privacy Policy" }
                            }
                        }
                    }
                    div("auth-container") {
                        h2("auth-title") { +"Reset your account password" }
                        error?.let {
                            div("alert alert-error") { +it }
                        }
                        form {
                            action = "/request-password-reset"
                            method = FormMethod.post
                            div("form-group") {
                                label("email") {
                                    classes = setOf("form-label")
                                    +"Email"
                                }
                                input {
                                    type = InputType.email
                                    name = "email"
                                    id = "email"
                                    classes = setOf("form-input")
                                    required = true
                                }
                            }

                            button {
                                type = ButtonType.submit
                                classes = setOf("btn")
                                style = "width: 100%;"
                                +"Request"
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

        get("/password-reset") {
            val error = call.parameters["error"]

            call.respondHtml {
                lang = "en"
                head {
                    title { +"Register - Kotlin Learning App" }
                    meta { charset = "UTF-8" }
                    meta {
                        name = "viewport"
                        content = "width=device-width, initial-scale=1.0"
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
                                a("/login", classes = "nav-link") { +"Login" }
                                a("/register", classes = "nav-link") { +"Register" }
                                a("/privacy", classes = "nav-link") { +"Privacy Policy" }
                            }
                        }
                    }
                    div("auth-container") {
                        h2("auth-title") { +"Reset your account password" }
                        error?.let {
                            div("alert alert-error") { +it }
                        }
                        form {
                            action = "/reset-password"
                            method = FormMethod.post
                            div("form-group") {
                                label("email") {
                                    classes = setOf("form-label")
                                    +"Code"
                                }
                                input {
                                    type = InputType.email
                                    name = "code"
                                    id = "email"
                                    classes = setOf("form-input")
                                    required = true
                                }
                            }

                            div("form-group") {
                                label("email") {
                                    classes = setOf("form-label")
                                    +"New password"
                                }
                                input {
                                    type = InputType.password
                                    name = "password"
                                    id = "email"
                                    classes = setOf("form-input")
                                    required = true
                                }
                            }

                            button {
                                type = ButtonType.submit
                                classes = setOf("btn")
                                style = "width: 100%;"
                                +"Reset"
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

        //Reset password reset
        post("/request-password-reset") {
            try {
                val parameters = call.receiveParameters()
                val email = parameters["email"] ?: ""
                val isSuccess = courseRepository.requestPasswordReset(email)
                if (isSuccess) {
                    call.respondRedirect("/password-reset", true)
                } else {
                    call.respondRedirect("/reset-password-request?error=Failed to send the reset code email to $email", true)
                }
            } catch (e: Exception) {
                e.printStackTrace()
                call.respond(HttpStatusCode.InternalServerError, "Internal server error")
            }
        }

        //Reset password
        post("/reset-password") {
            val parameters = call.receiveParameters()
            val code = parameters["code"] ?: ""
            val password = parameters["password"] ?: ""

            val success = courseRepository.resetPassword(code, password, authService)
            if (success) {
                call.respondRedirect("/login", true)
            } else {
                call.respondRedirect("/password-reset?error=Failed to reset your password, please try again", true)
            }
        }

        get("/logout") {
            call.sessions.clear<UserSession>()
            call.respondRedirect("/")
        }

    }
}