package com.apols.services

import at.favre.lib.crypto.bcrypt.BCrypt
import com.apols.models.User
import com.apols.models.Users
import com.apols.models.dbQuery
import io.ktor.server.sessions.SessionTransportTransformerEncrypt
import io.ktor.server.sessions.SessionsConfig
import io.ktor.server.sessions.cookie
import io.ktor.util.hex
import kotlinx.serialization.Serializable
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.deleteWhere
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll

@Serializable
data class UserSession(val userId: Int, val email: String, val name: String, val isAdmin: Boolean)

class AuthService {
    private val bcrypt = BCrypt.verifyer()

    fun hashPassword(password: String): String {
        return BCrypt.withDefaults().hashToString(12, password.toCharArray())
    }

    fun verifyPassword(password: String, hash: String): Boolean {
        return bcrypt.verify(password.toCharArray(), hash.toCharArray()).verified
    }

    suspend fun createUser(email: String, password: String, name: String): User? = dbQuery {
        // Check if user exists
        if (Users.selectAll().where { Users.email eq email }.count() > 0) {
            return@dbQuery null
        }

        val userId = Users.insert {
            it[Users.email] = email
            it[Users.password] = hashPassword(password)
            it[Users.name] = name
        }[Users.id]

        User(
            id = userId,
            email = email,
            password = hashPassword(password),
            name = name
        )
    }

    suspend fun deleteUser(userId: Int): Boolean = dbQuery {
        Users.deleteWhere(1) { Users.id eq userId } > 0
    }


    suspend fun authenticateUser(email: String, password: String): User? = dbQuery {
        val userRow = Users.selectAll().where { Users.email eq email }.singleOrNull()
        userRow?.let { row ->
            val user = User(
                id = row[Users.id],
                email = row[Users.email],
                password = row[Users.password],
                name = row[Users.name],
                isAdmin = row[Users.isAdmin]
            )

            if (verifyPassword(password, user.password)) {
                user
            } else {
                null
            }
        }
    }
}

// Extension function for sessions
fun SessionsConfig.userSession() {
    cookie<UserSession>("user_session") {
        cookie.path = "/"
        cookie.maxAgeInSeconds = 3600 * 24 * 7 // 1 week
        transform(
            SessionTransportTransformerEncrypt(
                hex("6819b57a326945c1968f45236589b233"),
                hex("37b46c2c6c7f338bd92a7a17a36d84a9")
            )
        )
    }
}
