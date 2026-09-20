package com.apols.models

import com.apols.services.PaystackService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.days
import kotlin.time.Duration.Companion.minutes

class PaymentJob(val courseRepository: CourseRepository, val paystackService: PaystackService, val quizRepository: QuizRepository) {
    val scope = CoroutineScope(Dispatchers.IO + SupervisorJob())

    fun start() {
        scope.launch {
            while (isActive) {
                try {
                    checkPaymentCompletion()
                    delay(2.minutes)
                } catch (e: Exception) {
                    e.printStackTrace()
                    delay(3.minutes)
                }
            }
        }

        scope.launch {
            while (isActive) {
                try {
                    quizRepository.markAttemptsAsExpired()
                    delay(5.minutes)
                } catch (e: Exception) {
                    e.printStackTrace()
                    delay(3.minutes)
                }
            }
        }

        scope.launch {
            while (isActive) {
                try {
                    courseRepository.clearPendingPayment()
                    delay(2.minutes)
                } catch (e: Exception) {
                    e.printStackTrace()
                    delay(3.minutes)
                }
            }
        }
    }

    fun stop() {
        scope.cancel()
    }

    private suspend fun checkPaymentCompletion() {

        try {
            val pendingPayments = courseRepository.getPendingPayments()

            if (pendingPayments.isNotEmpty()) {
                pendingPayments.forEach { payment ->
                    val checked = paystackService.verifyTransaction(payment.paystackReference)

                    when (checked.data?.status) {
                        "success" -> {
                            courseRepository.updatePaymentStatus(payment.paystackReference, "success")
                            courseRepository.enrollUser(payment.userId, payment.courseId)
                        }
                        "ongoing" -> {
                            courseRepository.updatePaymentStatus(payment.paystackReference, "pending")
                        }
                        else -> {
                            courseRepository.updatePaymentStatus(payment.paystackReference, "failed")
                        }
                    }
                }
            }

        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}