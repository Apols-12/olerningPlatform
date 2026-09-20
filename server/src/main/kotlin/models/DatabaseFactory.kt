package com.apols.models

import at.favre.lib.crypto.bcrypt.BCrypt
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.SchemaUtils
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll

object DatabaseFactory {
    suspend fun init() {
        Database.connect("jdbc:h2:./testdb;DB_CLOSE_DELAY=-1", driver = "org.h2.Driver")

        dbQuery {
            SchemaUtils.create(
                Users,
                Courses, Lessons, Enrollments,
                Progress, Reviews, Payments,
                SupportTickets, TicketReplies,
                Certificates, CertificateVerifications,
                Examples, Exercises, Quizzes, Questions,
                Answers, Options, QuizAttempts,
                PassCodesTable
            )


            if (Users.selectAll().where {Users.email eq "support@kotlinlearning.com"}.empty()) {
                // Create admin user
                val hashedPassword = BCrypt.withDefaults().hashToString(12, "ngassia2@apolsng".toCharArray())
                val adminUserId = Users.insert {
                    it[email] = "support@kotlinlearning.com"
                    it[password] = hashedPassword
                    it[name] = "Apols Ngassia"
                    it[isAdmin] = true
                }[Users.id]

                // Sample courses
                val course1Id = Courses.insert {
                    it[title] = "Kotlin Fundamentals"
                    it[description] = "Learn the basics of Kotlin programming from scratch"
                    it[intro] = "Welcome to Kotlin Fundamentals! This comprehensive course will take you from complete beginner to confident Kotlin developer."
                    it[price] = 0.0.toBigDecimal()
                    it[duration] = 20
                    it[createdBy] = adminUserId
                    it[isPublished] = true
                }[Courses.id]

                Lessons.insert {
                    it[courseId] = course1Id
                    it[title] = "Variables and Data Types"
                    it[intro] = "Learn about variables and different data types in Kotlin"
                    it[content] = "In Kotlin, we use 'val' for immutable variables (read-only) and 'var' for mutable ones (can be changed). Kotlin has type inference, so you often don't need to specify the type explicitly.\n\nKey points:\n- val: Immutable reference (like final in Java)\n- var: Mutable reference\n- Type inference automatically detects types\n- Basic types: Int, String, Boolean, Double, etc."
                    it[order] = 1
                }

                val lesson1Id = 1 // Since we just inserted first lesson

                // Add multiple examples
                Examples.insert {
                    it[lessonId] = lesson1Id
                    it[title] = "Basic Variable Declaration"
                    it[code] = "fun main() {\n    // Immutable variable\n    val name = \"John\"\n    // name = \"Jane\" // This would cause error!\n    \n    // Mutable variable\n    var age = 25\n    age = 26 // This is fine\n    \n    println(\"Name: ${'$'}name, Age: ${'$'}age\")\n}"
                    it[explanation] = "This example shows the difference between val (immutable) and var (mutable) variables. Once a val is assigned, it cannot be reassigned."
                    it[order] = 1
                }

                Examples.insert {
                    it[lessonId] = lesson1Id
                    it[title] = "Explicit Type Declaration"
                    it[code] = "fun main() {\n    // Explicit type declaration\n    val score: Double = 95.5\n    val isPassed: Boolean = true\n    val temperature: Float = 25.5f\n    \n    println(\"Score: ${'$'}score\")\n    println(\"Passed: ${'$'}isPassed\")\n    println(\"Temperature: ${'$'}temperature\")\n}"
                    it[explanation] = "While Kotlin can infer types, you can explicitly declare them for clarity. Note the 'f' suffix for Float literals."
                    it[order] = 2
                }

                Examples.insert {
                    it[lessonId] = lesson1Id
                    it[title] = "Type Inference in Action"
                    it[code] = "fun main() {\n    // Kotlin infers the types\n    val message = \"Hello, World!\"  // String\n    val count = 42                 // Int\n    val price = 19.99             // Double\n    val isActive = true           // Boolean\n    \n    // You can check the types\n    println(message::class.simpleName) // String\n    println(count::class.simpleName)   // Int\n}"
                    it[explanation] = "Kotlin's type inference automatically determines the data types based on the assigned values."
                    it[order] = 3
                }

                // Add multiple exercises
                Exercises.insert {
                    it[lessonId] = lesson1Id
                    it[title] = "Variable Practice"
                    it[problem] = "1. Create an immutable variable for your birth year\n2. Create a mutable variable for your current age\n3. Calculate your age from your birth year and current year\n4. Print all the information\n5. Try to change the birth year variable and see what happens"
                    it[solution] = "fun main() {\n    val birthYear = 1990\n    var currentAge = 33\n    val calculatedAge = 2023 - birthYear\n    \n    println(\"Birth Year: ${'$'}birthYear\")\n    println(\"Current Age: ${'$'}currentAge\")\n    println(\"Calculated Age: ${'$'}calculatedAge\")\n    \n    // birthYear = 1991 // This would cause compilation error\n    currentAge = 34 // This is fine\n}"
                    it[hint] = "Use 'val' for birth year and 'var' for current age. Remember that you can't reassign a 'val'."
                    it[order] = 1
                }

                Exercises.insert {
                    it[lessonId] = lesson1Id
                    it[title] = "Type Declaration Challenge"
                    it[problem] = "1. Declare variables with explicit types for:\n   - A student's name (String)\n   - Their grade point average (Double)\n   - Whether they graduated (Boolean)\n   - The year they started school (Int)\n2. Print all information in a formatted string\n3. Try changing types and see compilation errors"
                    it[solution] = "fun main() {\n    val studentName: String = \"Alice\"\n    val gpa: Double = 3.8\n    val hasGraduated: Boolean = true\n    val startYear: Int = 2018\n    \n    println(\"Student: ${'$'}studentName\")\n    println(\"GPA: ${'$'}gpa\")\n    println(\"Graduated: ${'$'}hasGraduated\")\n    println(\"Started: ${'$'}startYear\")\n    \n    // This would cause error:\n    // studentName = 123 // Type mismatch\n}"
                    it[hint] = "Use explicit type declarations with colon (:) after variable names."
                    it[order] = 2
                }

                // Add sample quizzes
                val quiz1Id = Quizzes.insert {
                    it[courseId] = course1Id
                    it[title] = "Kotlin Basics Quiz"
                    it[description] = "Test your knowledge of Kotlin basics"
                    it[passingScore] = 70
                    it[maxAttempts] = 3
                    it[isPublished] = true
                }[Quizzes.id]

                // Add questions to quiz
                val question1Id = Questions.insert {
                    it[quizId] = quiz1Id
                    it[questionText] = "What keyword is used to declare an immutable variable in Kotlin?"
                    it[points] = 1
                    it[order] = 1
                }[Questions.id]

                // Add options for question 1
                Options.insert { it[questionId] = question1Id; it[optionText] = "var"; it[isCorrect] = false; it[order] = 1 }
                Options.insert { it[questionId] = question1Id; it[optionText] = "val"; it[isCorrect] = true; it[order] = 2 }
                Options.insert { it[questionId] = question1Id; it[optionText] = "let"; it[isCorrect] = false; it[order] = 3 }
                Options.insert { it[questionId] = question1Id; it[optionText] = "const"; it[isCorrect] = false; it[order] = 4 }

                val question2Id = Questions.insert {
                    it[quizId] = quiz1Id
                    it[questionText] = "Which of the following is a valid function declaration in Kotlin?"
                    it[points] = 1
                    it[order] = 2
                }[Questions.id]

                Options.insert { it[questionId] = question2Id; it[optionText] = "function greet() { }"; it[isCorrect] = false; it[order] = 1 }
                Options.insert { it[questionId] = question2Id; it[optionText] = "fun greet() { }"; it[isCorrect] = true; it[order] = 2 }
                Options.insert { it[questionId] = question2Id; it[optionText] = "def greet() { }"; it[isCorrect] = false; it[order] = 3 }
                Options.insert { it[questionId] = question2Id; it[optionText] = "void greet() { }"; it[isCorrect] = false; it[order] = 4 }

            }
        }
    }
}
