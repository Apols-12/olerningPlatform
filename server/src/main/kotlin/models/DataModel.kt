package com.apols.models

import org.jetbrains.exposed.v1.core.ReferenceOption
import org.jetbrains.exposed.v1.core.Table
import org.jetbrains.exposed.v1.javatime.datetime
import java.time.LocalDateTime

object Users : Table("users") {
    val id = integer("id").autoIncrement()
    val email = varchar("email", 255).uniqueIndex()
    val password = varchar("password", 255)
    val name = varchar("name", 255)
    val isAdmin = bool("is_admin").default(false)
    val isVerified = bool("is_verify").default(false)
    val createdAt = datetime("created_at").clientDefault{ LocalDateTime.now() }
    val updatedAt = datetime("updated_at").clientDefault { LocalDateTime.now() }
    override val primaryKey = PrimaryKey(id)
}

object Courses : Table("courses") {
    val id = integer("id").autoIncrement()
    val title = varchar("title", 255)
    val description = text("description")
    val intro = text("intro")
    val price = decimal("price", 10, 2)
    val duration = integer("duration")
    val enrolledCount = integer("enrolled_count").default(0)
    val rating = decimal("rating", 3, 2).default(0.toBigDecimal())
    val createdAt = datetime("created_at").clientDefault { LocalDateTime.now() }
    val createdBy = integer("created_by").references(Users.id)
    val isPublished = bool("is_published").default(false)

    override val primaryKey = PrimaryKey(id)
}

object PassCodesTable : Table("pass_codes") {
    val id = integer("id").autoIncrement()
    val userId = reference("user_id",Users.id, ReferenceOption.CASCADE)
    val code = varchar("code", 10).uniqueIndex()
    val expiresAt = datetime("expires_at")
    override val primaryKey = PrimaryKey(id)
}

object Lessons : Table("lessons") {
    val id = integer("id").autoIncrement()
    val courseId = reference("course_id", Courses.id, ReferenceOption.CASCADE)
    val title = varchar("title", 255)
    val intro = text("intro")
    val content = text("content")
    val order = integer("order")
    val videoUrl = varchar("video_url", 500).nullable()

    override val primaryKey = PrimaryKey(id)
}

object Enrollments : Table("enrollments") {
    val id = integer("id").autoIncrement()
    val userId = reference("user_id", Users.id, ReferenceOption.CASCADE)
    val courseId = reference("course_id", Courses.id, ReferenceOption.CASCADE)
    val enrolledAt = datetime("enrolled_at").clientDefault { LocalDateTime.now() }
    val completed = bool("completed").default(false)
    override val primaryKey = PrimaryKey(id)
}

object Progress : Table("progress") {
    val id = integer("id").autoIncrement()
    val userId = reference("user_id", Users.id, ReferenceOption.CASCADE)
    val lessonId = reference("lesson_id", Lessons.id, ReferenceOption.CASCADE)
    val completed = bool("completed").default(false)
    val completedAt = datetime("completed_at").nullable()
    override val primaryKey = PrimaryKey(id)
}

object Reviews : Table("reviews") {
    val id = integer("id").autoIncrement()
    val userId = reference("user_id", Users.id, ReferenceOption.CASCADE)
    val courseId = integer("course_id").references(Courses.id, ReferenceOption.CASCADE, ReferenceOption.CASCADE)
    val rating = integer("rating")
    val comment = text("comment")
    val createdAt = datetime("created_at").default(LocalDateTime.now())

    override val primaryKey = PrimaryKey(id)
}

object Payments : Table("payments") {
    val id = integer("id").autoIncrement()
    val userId = reference("user_id", Users.id, ReferenceOption.CASCADE)
    val courseId = reference("course_id", Courses.id, ReferenceOption.CASCADE)
    val amount = decimal("amount", 10, 2)
    val paystackReference = varchar("paystack_reference", 255)
    val status = varchar("status", 50) // pending, success, failed
    val createdAt = datetime("created_at").default(LocalDateTime.now())
    val updatedAt = datetime("updated_at").default(LocalDateTime.now())

    override val primaryKey = PrimaryKey(id)
}

object SupportTickets : Table("support_tickets") {
    val id = integer("id").autoIncrement()
    val userId = reference("user_id", Users.id, ReferenceOption.CASCADE)
    val title = varchar("title", 255)
    val description = text("description")
    val status = varchar("status", 50).default("open") // open, in_progress, resolved
    val createdAt = datetime("created_at").default(LocalDateTime.now())
    val updatedAt = datetime("updated_at").default(LocalDateTime.now())

    override val primaryKey = PrimaryKey(id)
}

object TicketReplies : Table("ticket_replies") {
    val id = integer("id").autoIncrement()
    val ticketId = reference("ticket_id", SupportTickets.id, ReferenceOption.CASCADE)
    val userId = reference("user_id", Users.id, ReferenceOption.CASCADE)
    val message = text("message")
    val isAdminReply = bool("is_admin_reply").default(false)
    val createdAt = datetime("created_at").default(LocalDateTime.now())
    override val primaryKey = PrimaryKey(id)
}

object Certificates : Table("certificates") {
    val id = integer("id").autoIncrement()
    val userId = reference("user_id", Users.id, ReferenceOption.CASCADE)
    val courseId = reference("course_id", Courses.id, ReferenceOption.CASCADE)
    val certificateId = varchar("certificate_id", 50).uniqueIndex()
    val issuedAt = datetime("issued_at").default(LocalDateTime.now())
    val downloadCount = integer("download_count").default(0)

    override val primaryKey = PrimaryKey(id)
}

object CertificateVerifications : Table("certificate_verifications") {
    val id = integer("id").autoIncrement()
    val certificateId = reference("certificate_id", Certificates.certificateId, ReferenceOption.CASCADE)
    val verifiedAt = datetime("verified_at").default(LocalDateTime.now())
    val verifierIp = varchar("verifier_ip", 45).nullable() // IPv6 support
    val userAgent = text("user_agent").nullable()

    override val primaryKey = PrimaryKey(id)
}

// New tables for multiple examples and exercises
object Examples : Table("examples") {
    val id = integer("id").autoIncrement()
    val lessonId = reference("lesson_id", Lessons.id, ReferenceOption.CASCADE)
    val title = varchar("title", 255)
    val code = text("code")
    val explanation = text("explanation")
    val order = integer("order")

    override val primaryKey = PrimaryKey(id)
}

object Exercises : Table("exercises") {
    val id = integer("id").autoIncrement()
    val lessonId = reference("lesson_id", Lessons.id, ReferenceOption.CASCADE)
    val title = varchar("title", 255)
    val problem = text("problem")
    val solution = text("solution")
    val hint = text("hint").nullable()
    val order = integer("order")

    override val primaryKey = PrimaryKey(id)
}

// Quiz-related tables
object Quizzes : Table("quizzes") {
    val id = integer("id").autoIncrement()
    val courseId = reference("course_id", Courses.id, ReferenceOption.CASCADE)
    val lessonId = reference("lesson_id", Lessons.id, ReferenceOption.CASCADE).nullable()
    val title = varchar("title", 255)
    val description = text("description")
    val passingScore = integer("passing_score").default(70) // percentage
    val timeLimit = integer("time_limit").nullable() // minutes, null means no limit
    val maxAttempts = integer("max_attempts").default(3)
    val isPublished = bool("is_published").default(false)
    val createdAt = datetime("created_at").clientDefault { LocalDateTime.now() }
    val updatedAt = datetime("updated_at").clientDefault { LocalDateTime.now() }

    override val primaryKey = PrimaryKey(id)
}

object Questions : Table("questions") {
    val id = integer("id").autoIncrement()
    val quizId = reference("quiz_id", Quizzes.id, ReferenceOption.CASCADE)
    val questionText = text("question_text")
    val questionCode = text("code").nullable()
    val questionType = varchar("question_type", 50).default("multiple_choice") // multiple_choice, true_false, code
    val points = integer("points").default(1)
    val explanation = text("explanation").nullable()
    val order = integer("order")

    override val primaryKey = PrimaryKey(id)
}

object Options : Table("options") {
    val id = integer("id").autoIncrement()
    val questionId = reference("question_id", Questions.id, ReferenceOption.CASCADE)
    val optionText = text("option_text")
    val isCorrect = bool("is_correct").default(false)
    val order = integer("order")

    override val primaryKey = PrimaryKey(id)
}

object QuizAttempts : Table("quiz_attempts") {
    val id = integer("id").autoIncrement()
    val userId = reference("user_id", Users.id, ReferenceOption.CASCADE)
    val quizId = reference("quiz_id", Quizzes.id, ReferenceOption.CASCADE)
    val score = decimal("score", 5, 2)
    val totalQuestions = integer("total_questions")
    val passed = bool("passed").default(false)
    val timeTaken = integer("time_taken") // in seconds
    val startedAt = datetime("started_at").default(LocalDateTime.now())
    val completedAt = datetime("completed_at").nullable()

    override val primaryKey = PrimaryKey(id)
}

object Answers : Table("answers") {
    val id = integer("id").autoIncrement()
    val attemptId = reference("attempt_id", QuizAttempts.id, ReferenceOption.CASCADE)
    val questionId = reference("question_id", Questions.id, ReferenceOption.CASCADE)
    val selectedOptionId = reference("selected_option_id", Options.id, ReferenceOption.CASCADE).nullable()
    val answerText = text("answer_text").nullable() // for text-based answers
    val isCorrect = bool("is_correct").default(false)

    override val primaryKey = PrimaryKey(id)
}

// Data classes
data class Quiz(
    val id: Int? = null,
    val courseId: Int,
    val lessonId: Int? = null,
    val title: String,
    val description: String,
    val passingScore: Int = 70,
    val timeLimit: Int? = null,
    val maxAttempts: Int = 3,
    val isPublished: Boolean = false,
    val createdAt: LocalDateTime? = null,
    val updatedAt: LocalDateTime? = null,
    val questions: List<Question> = emptyList(),
    val userAttempts: List<QuizAttempt> = emptyList(),
    val remainingAttempts: Int = 3
)

data class Question(
    val id: Int? = null,
    val quizId: Int,
    val questionText: String,
    val questionCode: String?,
    val questionType: String = "multiple_choice",
    val points: Int = 1,
    val explanation: String? = null,
    val order: Int,
    val options: List<Option> = emptyList()
)

data class UpdateQuestion(
    val id: Int,
    val questionText: String,
    val questionCode: String?,
    val questionType: String = "multiple_choice",
    val explanation: String? = null,
    val points: Int = 1,
    val order: Int
)

data class Option(
    val id: Int? = null,
    val questionId: Int,
    val optionText: String,
    val isCorrect: Boolean = false,
    val order: Int
)

data class QuizAttempt(
    val id: Int? = null,
    val userId: Int,
    val quizId: Int,
    val score: Double,
    val totalQuestions: Int,
    val passed: Boolean = false,
    val timeTaken: Int,
    val startedAt: LocalDateTime? = null,
    val completedAt: LocalDateTime? = null,
    val answers: List<Answer> = emptyList()
)

data class Answer(
    val id: Int? = null,
    val attemptId: Int,
    val questionId: Int,
    val selectedOptionId: Int? = null,
    val answerText: String? = null,
    val isCorrect: Boolean = false
)

data class QuizResult(
    val attempt: QuizAttempt,
    val quiz: Quiz,
    val correctAnswers: Int,
    val wrongAnswers: Int,
    val percentage: Double,
    val passed: Boolean
)



// Updated data classes
data class Lesson(
    val id: Int? = null,
    val courseId: Int,
    val title: String,
    val intro: String,
    val content: String,
    val order: Int,
    val videoUrl: String? = null,
    val completed: Boolean = false,
    val examples: List<Example> = emptyList(),
    val exercises: List<Exercise> = emptyList()
)

data class Example(
    val id: Int? = null,
    val lessonId: Int,
    val title: String,
    val code: String,
    val explanation: String,
    val order: Int
)

data class Exercise(
    val id: Int? = null,
    val lessonId: Int,
    val title: String,
    val problem: String,
    val solution: String,
    val hint: String? = null,
    val order: Int
)

// Enhanced data classes
data class User(
    val id: Int? = null,
    val email: String,
    val password: String,
    val name: String,
    val isAdmin: Boolean = false,
    val createdAt: LocalDateTime? = null
)

data class Course(
    val id: Int? = null,
    val title: String,
    val description: String,
    val intro: String,
    val price: Double,
    val duration: Int,
    val enrolledCount: Int = 0,
    val rating: Double = 0.0,
    val createdAt: LocalDateTime? = null,
    val createdBy: Int,
    val isPublished: Boolean = false,
    val lessons: List<Lesson> = emptyList(),
    val userEnrolled: Boolean = false,
    val userProgress: Double = 0.0,
    val reviews: List<Review> = emptyList()
)

data class Enrollment(
    val id: Int? = null,
    val userId: Int,
    val courseId: Int,
    val enrolledAt: LocalDateTime? = null,
    val completed: Boolean = false
)

data class Review(
    val id: Int? = null,
    val userId: Int,
    val courseId: Int,
    val rating: Int,
    val comment: String,
    val createdAt: LocalDateTime? = null,
    val userName: String? = null
)

data class Payment(
    val id: Int? = null,
    val userId: Int,
    val courseId: Int,
    val amount: Double,
    val paystackReference: String,
    val status: String,
    val createdAt: LocalDateTime? = null,
    val updatedAt: LocalDateTime? = null
)

data class SupportTicket(
    val id: Int? = null,
    val userId: Int,
    val title: String,
    val description: String,
    val status: String = "open",
    val createdAt: LocalDateTime? = null,
    val updatedAt: LocalDateTime? = null,
    val userName: String? = null,
    val replies: List<TicketReply> = emptyList()
)

data class TicketReply(
    val id: Int? = null,
    val ticketId: Int,
    val userId: Int,
    val message: String,
    val isAdminReply: Boolean = false,
    val createdAt: LocalDateTime? = null,
    val userName: String? = null
)

data class Certificate(
    val id: Int? = null,
    val userId: Int,
    val courseId: Int,
    val certificateId: String,
    val issuedAt: String? = null,
    val downloadCount: Int = 0,
    val verificationCount: Int = 0, // Add this field
    val userName: String? = null,
    val courseTitle: String? = null
)




