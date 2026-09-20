package com.apols.models

import com.apols.services.AuthService
import com.apols.services.EmailService
import com.apols.services.PassCodeGenerator
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.jetbrains.exposed.v1.core.JoinType
import org.jetbrains.exposed.v1.core.ResultRow
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.StdOutSqlLogger
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.greater
import org.jetbrains.exposed.v1.core.inSubQuery
import org.jetbrains.exposed.v1.core.lessEq
import org.jetbrains.exposed.v1.core.neq
import org.jetbrains.exposed.v1.core.plus
import org.jetbrains.exposed.v1.jdbc.deleteWhere
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.experimental.newSuspendedTransaction
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.jetbrains.exposed.v1.jdbc.update
import java.math.BigDecimal
import java.time.LocalDateTime
import kotlin.code
import kotlin.text.set

class CourseRepository {

    suspend fun getAllCourses(userId: Int? = null): List<Course> = dbQuery {
        Courses.selectAll().where { Courses.isPublished eq true }.map { rowToCourse(it, userId) }
    }

    suspend fun getCourseById(id: Int, userId: Int? = null): Course? = dbQuery {
        Courses.selectAll().where { Courses.id eq id }.singleOrNull()?.let { row ->
            val lessons = Lessons.selectAll().where { Lessons.courseId eq id }
                .orderBy(Lessons.order)
                .map { rowToLesson(it, userId) }

            val reviews = (Reviews innerJoin Users)
                .selectAll().where { Reviews.courseId eq id }
                .map { rowToReview(it) }

            rowToCourse(row, userId).copy(
                lessons = lessons,
                reviews = reviews
            )
        }
    }


   suspend fun getLesson(courseId: Int, lessonId: Int, userId: Int? = null): Lesson? = dbQuery {
        Lessons.selectAll().where {
            (Lessons.courseId eq courseId) and (Lessons.id eq lessonId)
        }.singleOrNull()?.let { rowToLesson(it, userId) }
    }

   suspend fun enrollUser(userId: Int, courseId: Int) = dbQuery {
        val existing = Enrollments.selectAll().where {
            (Enrollments.userId eq userId) and (Enrollments.courseId eq courseId)
        }.count()

        if (existing == 0L) {
            Enrollments.insert {
                it[Enrollments.userId] = userId
                it[Enrollments.courseId] = courseId
            }

            // Update enrolled count
            Courses.update({ Courses.id eq courseId }) {
                    it.update(enrolledCount, enrolledCount + 1)
            }
        }
   }

    suspend fun markLessonCompleted(userId: Int, lessonId: Int) = dbQuery {
        val existing = Progress.selectAll().where {
            (Progress.userId eq userId) and (Progress.lessonId eq lessonId)
        }.count()

        if (existing == 0L) {
            Progress.insert {
                it[Progress.userId] = userId
                it[Progress.lessonId] = lessonId
                it[Progress.completed] = true
                it[Progress.completedAt] = LocalDateTime.now()
            }
        }
    }

    suspend fun addReview(userId: Int, courseId: Int, rating: Int, comment: String) = dbQuery {
        Reviews.insert {
            it[Reviews.userId] = userId
            it[Reviews.courseId] = courseId
            it[Reviews.rating] = rating
            it[Reviews.comment] = comment
        }

        // Update course rating
        val avgRating = Reviews
            .selectAll().where { Reviews.courseId eq courseId }.map { it[Reviews.rating] }.average().toBigDecimal()

        Courses.update({ Courses.id eq courseId }) {
            it[Courses.rating] = avgRating
        }
    }

    suspend fun getUserProgress(userId: Int, courseId: Int): Double = dbQuery {
        val totalLessons = Lessons.selectAll().where { Lessons.courseId eq courseId }.count()
        if (totalLessons == 0L) return@dbQuery 0.0

        val completedLessons = (Progress innerJoin Lessons)
            .selectAll().where {
                (Progress.userId eq userId) and
                        (Progress.completed eq true) and
                        (Lessons.courseId eq courseId)
            }.count()

        completedLessons.toDouble() / totalLessons.toDouble() * 100
    }

    suspend fun searchCourses(query: String, userId: Int? = null): List<Course> = dbQuery {
        val allCourses = Courses.selectAll().where {
            (Courses.isPublished eq true)
        }.map { rowToCourse(it, userId) }

        val matchedCourse = mutableListOf<Course>()

        val q = query.lowercase().split(" ", ignoreCase = true)

        q.map { t ->
            val r = allCourses.filter { it.title.lowercase().contains(t) || it.description.lowercase().contains(t) }
            matchedCourse.addAll(r)
        }
        matchedCourse.distinct()
    }


    private fun rowToCourse(row: ResultRow, userId: Int? = null): Course {
        val courseId = row[Courses.id]
        val progress = userId?.let { runBlocking { getUserProgress(it, courseId)  } } ?: 0.0
        val enrolled = userId?.let {
            Enrollments.selectAll().where {
                (Enrollments.userId eq it) and (Enrollments.courseId eq courseId)
            }.count() > 0
        } ?: false

        return Course(
            id = courseId,
            title = row[Courses.title],
            description = row[Courses.description],
            intro = row[Courses.intro],
            price = row[Courses.price].toDouble(),
            duration = row[Courses.duration],
            enrolledCount = row[Courses.enrolledCount],
            rating = row[Courses.rating].toDouble(),
            createdAt = row[Courses.createdAt],
            createdBy = row[Courses.createdBy],
            isPublished = row[Courses.isPublished],
            userEnrolled = enrolled,
            userProgress = progress
        )
    }

    fun rowToLesson(row: ResultRow, userId: Int? = null): Lesson {
        val lessonId = row[Lessons.id]
        val completed = userId?.let {
            Progress.selectAll().where {
                (Progress.userId eq it) and
                        (Progress.lessonId eq lessonId) and
                        (Progress.completed eq true)
            }.count() > 0
        } ?: false

        // Get examples for this lesson
        val examples = Examples
            .selectAll().where { Examples.lessonId eq lessonId }
            .orderBy(Examples.order)
            .map { rowToExample(it) }

        // Get exercises for this lesson
        val exercises = Exercises
            .selectAll().where { Exercises.lessonId eq lessonId }
            .orderBy(Exercises.order)
            .map { rowToExercise(it) }

        return Lesson(
            id = lessonId,
            courseId = row[Lessons.courseId],
            title = row[Lessons.title],
            intro = row[Lessons.intro],
            content = row[Lessons.content],
            order = row[Lessons.order],
            videoUrl = row[Lessons.videoUrl],
            completed = completed,
            examples = examples,
            exercises = exercises
        )
    }

    private fun rowToExample(row: ResultRow): Example = Example(
        id = row[Examples.id],
        lessonId = row[Examples.lessonId],
        title = row[Examples.title],
        code = row[Examples.code],
        explanation = row[Examples.explanation],
        order = row[Examples.order]
    )

    private fun rowToExercise(row: ResultRow): Exercise = Exercise(
        id = row[Exercises.id],
        lessonId = row[Exercises.lessonId],
        title = row[Exercises.title],
        problem = row[Exercises.problem],
        solution = row[Exercises.solution],
        hint = row[Exercises.hint],
        order = row[Exercises.order]
    )


    private fun rowToReview(row: ResultRow): Review = Review(
        id = row[Reviews.id],
        userId = row[Reviews.userId],
        courseId = row[Reviews.courseId],
        rating = row[Reviews.rating],
        comment = row[Reviews.comment],
        createdAt = row[Reviews.createdAt],
        userName = row[Users.name]
    )

    suspend fun createCourse(course: Course, userId: Int): Int = dbQuery {
        Courses.insert {
            it[title] = course.title
            it[description] = course.description
            it[intro] = course.intro
            it[price] = BigDecimal(course.price)
            it[duration] = course.duration
            it[createdBy] = userId
            it[isPublished] = course.isPublished
        }[Courses.id]
    }

    suspend fun updateCourse(course: Course) = dbQuery {
        Courses.update({ Courses.id eq course.id!! }) {
            it[title] = course.title
            it[description] = course.description
            it[intro] = course.intro
            it[price] = BigDecimal(course.price)
            it[duration] = course.duration
            it[isPublished] = course.isPublished
        }
    }

    suspend fun deleteCourse(courseId: Int) = dbQuery {
        Courses.deleteWhere { Courses.id eq courseId }
    }

    // Update lesson management methods
    suspend fun createLesson(lesson: Lesson): Int = dbQuery {
        val lessonId = Lessons.insert {
            it[courseId] = lesson.courseId
            it[title] = lesson.title
            it[intro] = lesson.intro
            it[content] = lesson.content
            it[order] = lesson.order
            it[videoUrl] = lesson.videoUrl
        }[Lessons.id]

        // Insert examples
        lesson.examples.forEach { example ->
            Examples.insert {
                it[Examples.lessonId] = lessonId
                it[title] = example.title
                it[code] = example.code
                it[explanation] = example.explanation
                it[order] = example.order
            }
        }

        // Insert exercises
        lesson.exercises.forEach { exercise ->
            Exercises.insert {
                it[Exercises.lessonId] = lessonId
                it[title] = exercise.title
                it[problem] = exercise.problem
                it[solution] = exercise.solution
                it[hint] = exercise.hint
                it[order] = exercise.order
            }
        }

        lessonId
    }

    fun updateLesson(lesson: Lesson) = transaction {
        // Update lesson
        Lessons.update({ Lessons.id eq lesson.id!! }) {
            it[title] = lesson.title
            it[intro] = lesson.intro
            it[content] = lesson.content
            it[order] = lesson.order
            it[videoUrl] = lesson.videoUrl
        }

        // Delete existing examples and exercises
        Examples.deleteWhere { Examples.lessonId eq lesson.id!! }
        Exercises.deleteWhere { Exercises.lessonId eq lesson.id!! }

        // Insert updated examples
        lesson.examples.forEach { example ->
            Examples.insert {
                it[lessonId] = lesson.id!!
                it[title] = example.title
                it[code] = example.code
                it[explanation] = example.explanation
                it[order] = example.order
            }
        }

        // Insert updated exercises
        lesson.exercises.forEach { exercise ->
            Exercises.insert {
                it[lessonId] = lesson.id!!
                it[title] = exercise.title
                it[problem] = exercise.problem
                it[solution] = exercise.solution
                it[hint] = exercise.hint
                it[order] = exercise.order
            }
        }
    }

    suspend fun deleteLesson(lessonId: Int) = dbQuery {
        Lessons.deleteWhere { Lessons.id eq lessonId }
    }

    suspend fun getLessonById(lessonId: Int, userId: Int? = null): Lesson? = dbQuery {
        Lessons.selectAll().where { Lessons.id eq lessonId }.singleOrNull()?.let { row ->
            val completed = userId?.let {
                Progress.selectAll().where {
                    (Progress.userId eq it) and
                            (Progress.lessonId eq lessonId) and
                            (Progress.completed eq true)
                }.count() > 0
            } ?: false

            // Get examples for this lesson
            val examples = Examples
                .selectAll().where { Examples.lessonId eq lessonId }
                .orderBy(Examples.order)
                .map { rowToExample(it) }

            // Get exercises for this lesson
            val exercises = Exercises
                .selectAll().where { Exercises.lessonId eq lessonId }
                .orderBy(Exercises.order)
                .map { rowToExercise(it) }

            Lesson(
                id = lessonId,
                courseId = row[Lessons.courseId],
                title = row[Lessons.title],
                intro = row[Lessons.intro],
                content = row[Lessons.content],
                order = row[Lessons.order],
                videoUrl = row[Lessons.videoUrl],
                completed = completed,
                examples = examples,
                exercises = exercises
            )
        }
    }


    suspend fun getAllCoursesWithStats(): List<CourseStats> = dbQuery {
        val courses = Courses.selectAll().map { row ->
            val courseId = row[Courses.id]

            val enrolledCount = Enrollments.selectAll().where { Enrollments.courseId eq courseId }.count()

            val lessonCount = Lessons.selectAll().where { Lessons.courseId eq courseId }.count()

            CourseStats(
                id = courseId,
                title = row[Courses.title],
                isPublished = row[Courses.isPublished],
                createdAt = row[Courses.createdAt].toString(),
                enrolledCount = row[Courses.enrolledCount],
                rating = row[Courses.rating].toDouble(),
                totalEnrollments = enrolledCount,
                totalLessons = lessonCount
            )
        }
        courses
    }

    suspend fun getAllUsers(): List<AdminUser> = dbQuery {
        Users
            .selectAll()
            .map {
                val userId = it[Users.id]
                val enrolledCourses = Enrollments.selectAll().where { Enrollments.userId eq userId }.count().toInt()

                AdminUser(
                    id = it[Users.id],
                    email = it[Users.email],
                    name = it[Users.name],
                    isAdmin = it[Users.isAdmin],
                    createdAt = it[Users.createdAt].toString(),
                    enrolledCourses = enrolledCourses
                )
            }
    }

    suspend fun createPayment(payment: Payment): Int = dbQuery {
        Payments.insert {
            it[userId] = payment.userId
            it[courseId] = payment.courseId
            it[amount] = BigDecimal(payment.amount)
            it[paystackReference] = payment.paystackReference
            it[status] = payment.status
        }[Payments.id]
    }

    suspend fun updatePaymentStatus(reference: String, status: String) = dbQuery {
        Payments.update({ Payments.paystackReference eq reference }) {
            it[Payments.status] = status
            it[Payments.updatedAt] = LocalDateTime.now()
        }
    }

    suspend fun clearPendingPayment() = dbQuery {
        Payments.deleteWhere {
            (Payments.status eq "pending") and
                    (Payments.createdAt lessEq LocalDateTime.now().minusHours(1L))
        }
    }

    suspend fun getPendingPayments(): List<Payment> = dbQuery {
        Payments.selectAll().where { Payments.status eq  "pending"}.map {
            Payment(
                id = it[Payments.id],
                userId = it[Payments.userId],
                courseId = it[Payments.courseId],
                amount = it[Payments.amount].toDouble(),
                paystackReference = it[Payments.paystackReference],
                status = it[Payments.status],
                createdAt = it[Payments.createdAt],
                updatedAt = it[Payments.updatedAt]
            )
        }
    }
    suspend fun getPaymentByReference(reference: String): Payment? = dbQuery {
        Payments.selectAll().where { Payments.paystackReference eq reference }.singleOrNull()?.let {
            Payment(
                id = it[Payments.id],
                userId = it[Payments.userId],
                courseId = it[Payments.courseId],
                amount = it[Payments.amount].toDouble(),
                paystackReference = it[Payments.paystackReference],
                status = it[Payments.status],
                createdAt = it[Payments.createdAt],
                updatedAt = it[Payments.updatedAt]
            )
        }
    }

    suspend fun hasUserPaidForCourse(userId: Int, courseId: Int): Boolean = dbQuery {
        Payments.selectAll().where {
            (Payments.userId eq userId) and
                    (Payments.courseId eq courseId) and
                    (Payments.status eq "success")
        }.count() > 0
    }

    // Support ticket methods
    suspend fun createSupportTicket(ticket: SupportTicket): Int = dbQuery {
        SupportTickets.insert {
            it[userId] = ticket.userId
            it[title] = ticket.title
            it[description] = ticket.description
            it[status] = ticket.status
        }[SupportTickets.id]
    }

    suspend fun getSupportTicketsByUser(userId: Int): List<SupportTicket> = dbQuery {
        (SupportTickets innerJoin Users)
            .selectAll().where { SupportTickets.userId eq userId }
            .orderBy(SupportTickets.createdAt, SortOrder.DESC)
            .map { rowToSupportTicket(it) }
    }

    suspend fun getAllSupportTickets(): List<SupportTicket> = dbQuery {
        (SupportTickets innerJoin Users)
            .selectAll()
            .orderBy(SupportTickets.createdAt, SortOrder.DESC)
            .map { rowToSupportTicket(it) }
    }

    suspend fun getSupportTicketById(ticketId: Int): SupportTicket? = dbQuery {
        (SupportTickets innerJoin Users)
            .selectAll().where { SupportTickets.id eq ticketId }
            .singleOrNull()?.let { row ->
                val replies = (TicketReplies innerJoin Users)
                    .selectAll().where { TicketReplies.ticketId eq ticketId }
                    .orderBy(TicketReplies.createdAt)
                    .map { rowToTicketReply(it) }

                rowToSupportTicket(row).copy(replies = replies)
            }
    }

    suspend fun addTicketReply(reply: TicketReply): Int = dbQuery {
        TicketReplies.insert {
            it[ticketId] = reply.ticketId
            it[userId] = reply.userId
            it[message] = reply.message
            it[isAdminReply] = reply.isAdminReply
        }[TicketReplies.id]
    }

    suspend fun updateTicketStatus(ticketId: Int, status: String) = dbQuery {
        SupportTickets.update({ SupportTickets.id eq ticketId }) {
            it[SupportTickets.status] = status
            it[SupportTickets.updatedAt] = LocalDateTime.now()
        }
    }

    private fun rowToSupportTicket(row: ResultRow): SupportTicket = SupportTicket(
        id = row[SupportTickets.id],
        userId = row[SupportTickets.userId],
        title = row[SupportTickets.title],
        description = row[SupportTickets.description],
        status = row[SupportTickets.status],
        createdAt = row[SupportTickets.createdAt],
        updatedAt = row[SupportTickets.updatedAt],
        userName = row[Users.name]
    )

    private fun rowToTicketReply(row: ResultRow): TicketReply = TicketReply(
        id = row[TicketReplies.id],
        ticketId = row[TicketReplies.ticketId],
        userId = row[TicketReplies.userId],
        message = row[TicketReplies.message],
        isAdminReply = row[TicketReplies.isAdminReply],
        createdAt = row[TicketReplies.createdAt],
        userName = row[Users.name]
    )

    // Profile methods
    suspend fun getUserEnrolledCourses(userId: Int): List<Course> = dbQuery {
        (Enrollments innerJoin Courses)
            .selectAll().where { Enrollments.userId eq userId }
            .map {
                val courseId = it[Courses.id]
                val lessons = Lessons.selectAll().where { Lessons.courseId eq courseId }
                    .orderBy(Lessons.order)
                    .map { lessonRow -> rowToLesson(lessonRow, userId) }

                rowToCourse(it, userId).copy(lessons = lessons)
            }
    }

    suspend fun getUserPayments(userId: Int): List<Payment> = dbQuery {
        (Payments innerJoin Courses)
            .selectAll().where { Payments.userId eq userId }
            .orderBy(Payments.createdAt, SortOrder.DESC)
            .map {
                Payment(
                    id = it[Payments.id],
                    userId = it[Payments.userId],
                    courseId = it[Payments.courseId],
                    amount = it[Payments.amount].toDouble(),
                    paystackReference = it[Payments.paystackReference],
                    status = it[Payments.status],
                    createdAt = it[Payments.createdAt],
                    updatedAt = it[Payments.updatedAt]
                )
            }
    }

    suspend fun updateUserProfile(userId: Int, name: String, email: String): Boolean = dbQuery {
        // Check if email is already taken by another user
        val existingUser = Users.selectAll().where{ (Users.email eq email) and (Users.id neq userId) }.count()
        if (existingUser > 0) {
            return@dbQuery false
        }

        Users.update({ Users.id eq userId }) {
            it[Users.name] = name
            it[Users.email] = email
        }
        true
    }

    suspend fun updateUserPassword(userId: Int, currentPassword: String, newPassword: String, authService: AuthService): Boolean = dbQuery {
        val user = Users.selectAll().where { Users.id eq userId }.singleOrNull()
        if (user != null && authService.verifyPassword(currentPassword, user[Users.password])) {
            Users.update({ Users.id eq userId }) {
                it[Users.password] = authService.hashPassword(newPassword)
            }
            return@dbQuery true
        }
        false
    }

    private suspend fun markEmailVerified(userId: Int) = dbQuery {
        Users.update( { Users.id eq userId }) {
            it[isVerified] = true
        }
    }

    private suspend fun verifyCode(userId: Int, code: String): Boolean {
        return dbQuery {
            PassCodesTable.selectAll().where {
                (PassCodesTable.userId eq userId) and
                        (PassCodesTable.code eq code) and
                        (PassCodesTable.expiresAt greater LocalDateTime.now())
            }.firstOrNull() != null
        }
    }

    suspend fun verifyEmail(userId: Int, code: String): Boolean {
        val valid = verifyCode(userId, code)
        if (valid) {
            markEmailVerified(userId)
            return true
        }
        return false
    }

    suspend fun requestPasswordReset(email: String): Boolean {
        return dbQuery {
            val user = Users.selectAll().where { Users.email eq email }.singleOrNull() ?: return@dbQuery false
            val userId = user[Users.id]
            val code = PassCodeGenerator.generate()
            val expiresAt = LocalDateTime.now().plusMinutes(5L)

            PassCodesTable.deleteWhere { PassCodesTable.userId eq userId }
            PassCodesTable.insert {
                it[this.userId] = userId
                it[this.code] = code
                it[this.expiresAt] = expiresAt
            }
            EmailService.sendPasswordResetEmail(email, code)
            true
        }

    }

    suspend fun resetPassword(code: String, newPassword: String, authService: AuthService): Boolean {
        return dbQuery {
            val passCode = PassCodesTable.selectAll().where { PassCodesTable.code eq code }.singleOrNull()
            if (passCode != null && passCode[PassCodesTable.expiresAt].isAfter(LocalDateTime.now())) {
                val userId = passCode[PassCodesTable.userId]
                Users.update({ Users.id eq userId }) {
                    it[password] = authService.hashPassword(newPassword)
                }
                PassCodesTable.deleteWhere { PassCodesTable.code eq code }
                true
            } else false
        }
    }

    suspend fun generatePassCodeOnRegistration(userId: Int): String {
        return dbQuery {
            val code = PassCodeGenerator.generate()
            val expiresAt = LocalDateTime.now().plusMinutes(5L)
            PassCodesTable.insert {
                it[this.userId] = userId
                it[this.code] = code
                it[this.expiresAt] = expiresAt
            }
            code
        }
    }

    suspend fun issueCertificate(userId: Int, courseId: Int, certificateId: String): Int = dbQuery {
        Certificates.insert {
            it[Certificates.userId] = userId
            it[Certificates.courseId] = courseId
            it[Certificates.certificateId] = certificateId
        }[Certificates.id]
    }

    suspend fun getUserCertificates(userId: Int): List<Certificate> = dbQuery {
        Certificates.join(Users, JoinType.LEFT, Certificates.userId, Users.id)
            .join(Courses, JoinType.LEFT, Certificates.courseId, Courses.id)
            .selectAll().where { (Certificates.userId eq userId) and (Users.id eq userId) }
            .map { rowToCertificate(it) }
    }

    suspend fun incrementDownloadCount(certificateId: String) = dbQuery {
        Certificates.update({ Certificates.certificateId eq certificateId }) {
            it.update(downloadCount, downloadCount + 1)
        }
    }

    suspend fun hasUserCompletedCourse(userId: Int, courseId: Int): Boolean = dbQuery {
        val totalLessons = Lessons.selectAll().where { Lessons.courseId eq courseId }.count()
        if (totalLessons == 0L) return@dbQuery false

        val completedLessons = (Progress innerJoin Lessons)
            .selectAll().where {
                (Progress.userId eq userId) and
                        (Progress.completed eq true) and
                        (Lessons.courseId eq courseId)
            }.count()

        completedLessons == totalLessons
    }

    /*suspend fun hasCertificate(userId: Int, courseId: Int): Boolean = dbQuery {
        Certificates.selectAll().where {
            (Certificates.userId eq userId) and
                    (Certificates.courseId eq courseId)
        }.count() > 0
    }*/

    suspend fun getCertificateByIds(courseId: Int, userId: Int): Certificate? = dbQuery {
        Certificates.join(Users, JoinType.LEFT, Certificates.userId, Users.id)
            .join(Courses, JoinType.LEFT, Certificates.courseId, Courses.id)
            .selectAll().where { (Certificates.courseId eq courseId) and (Certificates.userId eq userId) }
            .map { rowToCertificate(it) }.singleOrNull()
    }

    suspend fun getCertificateWithVerifications(certificateId: String): Certificate? = dbQuery {
        Certificates.join(Users, JoinType.LEFT, Users.id, Certificates.userId)
            .join(Courses, JoinType.LEFT, Courses.id, Certificates.courseId)
            .selectAll().where { Certificates.certificateId eq certificateId }
            .singleOrNull()?.let { row ->
                val verificationCount = try {
                    CertificateVerifications
                        .selectAll().where { CertificateVerifications.certificateId eq certificateId }
                        .count()
                        .toInt()
                } catch (e: Exception) {
                    e.printStackTrace()
                    0
                }

                rowToCertificate(row).copy(verificationCount = verificationCount)
            }
    }

    suspend fun recordCertificateVerification(certificateId: String, verifierIp: String?, userAgent: String?) = dbQuery {
        val exist = Certificates.selectAll()
            .where { Certificates.certificateId eq certificateId }.count() > 0

        if (exist) {
            CertificateVerifications.insert {
                it[CertificateVerifications.certificateId] = certificateId
                it[CertificateVerifications.verifierIp] = verifierIp
                it[CertificateVerifications.userAgent] = userAgent
            }
        }
    }

    fun rowToCertificate(row: ResultRow): Certificate = Certificate(
        id = row[Certificates.id],
        userId = row[Certificates.userId],
        courseId = row[Certificates.courseId],
        certificateId = row[Certificates.certificateId],
        issuedAt = row[Certificates.issuedAt].toString(),
        downloadCount = row[Certificates.downloadCount],
        verificationCount = 0, // This will be set separately
        userName = row[Users.name],
        courseTitle = row[Courses.title]
    )


}

class QuizRepository {

    // Quiz Management
    suspend fun createQuiz(quiz: Quiz): Int = dbQuery {
        Quizzes.insert {
            it[courseId] = quiz.courseId
            it[lessonId] = quiz.lessonId
            it[title] = quiz.title
            it[description] = quiz.description
            it[passingScore] = quiz.passingScore
            it[timeLimit] = quiz.timeLimit
            it[maxAttempts] = quiz.maxAttempts
            it[isPublished] = quiz.isPublished
        }[Quizzes.id]
    }

    suspend fun updateQuiz(quiz: Quiz) = dbQuery {
        Quizzes.update({ Quizzes.id eq quiz.id!! }) {
            it[title] = quiz.title
            it[description] = quiz.description
            it[passingScore] = quiz.passingScore
            it[timeLimit] = quiz.timeLimit
            it[maxAttempts] = quiz.maxAttempts
            it[isPublished] = quiz.isPublished
            it[updatedAt] = LocalDateTime.now()
        }
    }


    fun getQuizById(quizId: Int, userId: Int? = null): Quiz? = transaction {
        Quizzes.selectAll().where { Quizzes.id eq quizId }.singleOrNull()?.let { row ->
            val questions = Questions
                .selectAll().where { Questions.quizId eq quizId }
                .orderBy(Questions.order)
                .map { rowToQuestion(it) }

            val userAttempts = userId?.let {
                QuizAttempts
                    .selectAll().where { (QuizAttempts.userId eq it) and (QuizAttempts.quizId eq quizId) }
                    .orderBy(QuizAttempts.startedAt to SortOrder.DESC)
                    .map { i -> rowToQuizAttempt(i) }
            } ?: emptyList()

            val remainingAttempts = userId?.let {
                val attemptsUsed = QuizAttempts
                    .selectAll().where { (QuizAttempts.userId eq it) and (QuizAttempts.quizId eq quizId) }
                    .count()
                maxOf(0, row[Quizzes.maxAttempts] - attemptsUsed.toInt())
            } ?: row[Quizzes.maxAttempts]

            rowToQuiz(row).copy(
                questions = questions,
                userAttempts = userAttempts,
                remainingAttempts = remainingAttempts
            )
        }
    }

    suspend fun markAttemptsAsExpired() = dbQuery {
        val expiredAttempts = QuizAttempts.selectAll()
            .where { QuizAttempts.completedAt lessEq LocalDateTime.now().minusHours(1L) }
            .orderBy(QuizAttempts.startedAt to SortOrder.DESC)
            .map { it[QuizAttempts.id]}

        expiredAttempts.forEach {
            QuizAttempts.deleteWhere { QuizAttempts.id eq it }
        }
    }

    suspend fun getCourseQuizzes(courseId: Int, userId: Int? = null): List<Quiz> = dbQuery {
        Quizzes.selectAll().where { Quizzes.courseId eq courseId }.map { row ->
            val quizId = row[Quizzes.id]
            val questions = Questions
                .selectAll().where { Questions.quizId eq quizId }
                .map { rowToQuestion(it) }

            val userAttempts = userId?.let {
                QuizAttempts
                    .selectAll().where { (QuizAttempts.userId eq it) and (QuizAttempts.quizId eq quizId) }
                    .map { t -> rowToQuizAttempt(t) }

            } ?: emptyList()

            /*val bestScore = userId?.let { t ->
                QuizAttempts
                    .selectAll().where { (QuizAttempts.userId eq t) and (QuizAttempts.quizId eq quizId) }
                    .map { it[QuizAttempts.score] }
                    .singleOrNull()?.toDouble()
            }*/

            rowToQuiz(row).copy(
                questions = questions,
                userAttempts = userAttempts// Don't load all questions for list view
            )
        }
    }

    suspend fun deleteQuiz(quizId: Int) = dbQuery {
        // Delete answers first
        val attemptIds = QuizAttempts.selectAll().where { QuizAttempts.quizId eq quizId }
        Answers.deleteWhere { Answers.attemptId inSubQuery attemptIds }

        // Delete attempts
        QuizAttempts.deleteWhere { QuizAttempts.quizId eq quizId }

        // Delete options
        val questionIds = Questions.selectAll().where { Questions.quizId eq quizId }
        Options.deleteWhere { Options.questionId inSubQuery questionIds }

        // Delete questions
        Questions.deleteWhere { Questions.quizId eq quizId }

        // Delete quiz
        Quizzes.deleteWhere { Quizzes.id eq quizId }
    }

    // Question Management
    suspend fun createQuestion(question: Question): Int = dbQuery {
        Questions.insert {
            it[quizId] = question.quizId
            it[questionText] = question.questionText
            it[questionCode] = question.questionCode
            it[questionType] = question.questionType
            it[points] = question.points
            it[explanation] = question.explanation
            it[order] = question.order
        }[Questions.id]
    }

    suspend fun getQuestion(questionId: Int): Question? = dbQuery {
        Questions.selectAll().where { Questions.id eq questionId }.singleOrNull()?.let { rowToQuestion(it) }
    }
    suspend fun updateQuestion(question: UpdateQuestion) = dbQuery {
        Questions.update({ Questions.id eq question.id }) {
            it[questionText] = question.questionText
            it[questionType] = question.questionType
            it[points] = question.points
            it[explanation] = question.explanation
            it[order] = question.order
        }
    }


    // Option Management
    suspend fun createOption(option: Option): Int = dbQuery {
        Options.insert {
            it[questionId] = option.questionId
            it[optionText] = option.optionText
            it[isCorrect] = option.isCorrect
            it[order] = option.order
        }[Options.id]
    }

    suspend fun updateOption(option: Option) = dbQuery {
        Options.update({ Options.id eq option.id!! }) {
            it[optionText] = option.optionText
            it[isCorrect] = option.isCorrect
            it[order] = option.order
        }
    }

    // Quiz Attempts
    suspend fun startQuizAttempt(userId: Int, quizId: Int): Int = dbQuery {
        QuizAttempts.insert {
            it[QuizAttempts.userId] = userId
            it[QuizAttempts.quizId] = quizId
            it[QuizAttempts.score] = BigDecimal(0)
            it[QuizAttempts.totalQuestions] = 0
            it[QuizAttempts.timeTaken] = 0
        }[QuizAttempts.id]
    }

    suspend fun submitQuizAttempt(attemptId: Int, answers: Map<Int, Int?>, timeTaken: Int): QuizResult = dbQuery {
        val attempt = QuizAttempts.join(Quizzes, JoinType.LEFT, Quizzes.id, QuizAttempts.quizId).selectAll().where { QuizAttempts.id eq attemptId }.single()
        val quizId = attempt[QuizAttempts.quizId]
        val userId = attempt[QuizAttempts.userId]

        val questions = Questions
            .selectAll().where { Questions.quizId eq quizId }
            .map { rowToQuestion(it) }

        var totalPoints = 0
        var earnedPoints = 0
        val answerRecords = mutableListOf<Answer>()

        // Calculate score
        for (question in questions) {
            totalPoints += question.points
            val selectedOptionId = answers[question.id!!]
            val isCorrect = selectedOptionId?.let { optionId ->
                question.options.any { it.id == optionId && it.isCorrect }
            } ?: false

            if (isCorrect) {
                earnedPoints += question.points
            }

            // Record answer
            Answers.insert {
                it[Answers.attemptId] = attemptId
                it[Answers.questionId] = question.id
                it[Answers.selectedOptionId] = selectedOptionId
                it[Answers.isCorrect] = isCorrect
            }

            answerRecords.add(Answer(
                attemptId = attemptId,
                questionId = question.id,
                selectedOptionId = selectedOptionId,
                isCorrect = isCorrect
            ))
        }

        val score = if (totalPoints > 0) (earnedPoints.toDouble() / totalPoints) * 100 else 0.0
        val passed = score >= attempt[Quizzes.passingScore].toDouble()

        // Update attempt
        QuizAttempts.update({ QuizAttempts.id eq attemptId }) {
            it[QuizAttempts.score] = BigDecimal(score)
            it[QuizAttempts.totalQuestions] = totalPoints
            it[QuizAttempts.passed] = passed
            it[QuizAttempts.timeTaken] = timeTaken
            it[QuizAttempts.completedAt] = LocalDateTime.now()
        }

        // Get updated attempt
        val updatedAttempt = QuizAttempts.selectAll().where { QuizAttempts.id eq attemptId }.single()

        QuizResult(
            attempt = rowToQuizAttempt(updatedAttempt),
            quiz = getQuizById(quizId, userId)!!,
            correctAnswers = earnedPoints,
            wrongAnswers = totalPoints - earnedPoints,
            percentage = score,
            passed = passed
        )
    }

    /*suspend fun getUserAttempts(userId: Int, courseId: Int): List<QuizAttempt> = dbQuery {
        QuizAttempts
            .innerJoin(Quizzes)
            .selectAll().where {
                (QuizAttempts.userId eq userId) and
                        (Quizzes.courseId eq courseId)
            }
            .orderBy(QuizAttempts.startedAt to SortOrder.DESC)
            .map { rowToQuizAttempt(it) }
    }*/

    suspend fun hasUserCompletedAllQuizzes(userId: Int, courseId: Int): Boolean = dbQuery {
        val quizzes = Quizzes.selectAll().where {
            (Quizzes.courseId eq courseId) and
                    (Quizzes.isPublished eq true)
        }.count().toInt()

        if (quizzes == 0) return@dbQuery true // No quizzes means completed

        val passedQuizzes = QuizAttempts
            .innerJoin(Quizzes)
            .selectAll().where {
                (QuizAttempts.userId eq userId) and
                        (Quizzes.courseId eq courseId) and
                        (QuizAttempts.passed eq true)
            }
            .distinct()
            .count()

        passedQuizzes >= quizzes
    }
    // Helper methods
    private fun rowToQuiz(row: ResultRow): Quiz = Quiz(
        id = row[Quizzes.id],
        courseId = row[Quizzes.courseId],
        lessonId = row[Quizzes.lessonId],
        title = row[Quizzes.title],
        description = row[Quizzes.description],
        passingScore = row[Quizzes.passingScore],
        timeLimit = row[Quizzes.timeLimit],
        maxAttempts = row[Quizzes.maxAttempts],
        isPublished = row[Quizzes.isPublished],
        createdAt = row[Quizzes.createdAt],
        updatedAt = row[Quizzes.updatedAt]
    )

    private fun rowToQuestion(row: ResultRow): Question {
        val questionId = row[Questions.id]
        val options = Options
            .selectAll().where { Options.questionId eq questionId }
            .orderBy(Options.order)
            .map { rowToOption(it) }

        return Question(
            id = questionId,
            quizId = row[Questions.quizId],
            questionText = row[Questions.questionText],
            questionCode = row[Questions.questionCode],
            questionType = row[Questions.questionType],
            points = row[Questions.points],
            explanation = row[Questions.explanation],
            order = row[Questions.order],
            options = options
        )
    }

    private fun rowToOption(row: ResultRow): Option = Option(
        id = row[Options.id],
        questionId = row[Options.questionId],
        optionText = row[Options.optionText],
        isCorrect = row[Options.isCorrect],
        order = row[Options.order]
    )

    fun rowToQuizAttempt(row: ResultRow): QuizAttempt = QuizAttempt(
        id = row[QuizAttempts.id],
        userId = row[QuizAttempts.userId],
        quizId = row[QuizAttempts.quizId],
        score = row[QuizAttempts.score].toDouble(),
        totalQuestions = row[QuizAttempts.totalQuestions],
        passed = row[QuizAttempts.passed],
        timeTaken = row[QuizAttempts.timeTaken],
        startedAt = row[QuizAttempts.startedAt],
        completedAt = row[QuizAttempts.completedAt]
    )
}



data class CourseStats(
    val id: Int,
    val title: String,
    val isPublished: Boolean,
    val createdAt: String,
    val enrolledCount: Int,
    val rating: Double,
    val totalEnrollments: Long,
    val totalLessons: Long
)

data class AdminUser(
    val id: Int,
    val email: String,
    val name: String,
    val isAdmin: Boolean,
    val createdAt: String,
    val enrolledCourses: Int
)

suspend fun <T> dbQuery(block: () -> T): T =
    withContext(Dispatchers.IO) {
        transaction {
//            addLogger(StdOutSqlLogger)
            block()
        }
    }
