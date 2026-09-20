package com.apols.services

import io.ktor.client.*
import io.ktor.client.engine.cio.CIO
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonIgnoreUnknownKeys

class PaystackService(private val secretKey: String) {
    val client = HttpClient(CIO) {
        install(ContentNegotiation) {
            json(Json {
                ignoreUnknownKeys = true
                isLenient = true
            })
        }
    }

    private val baseUrl = "https://api.paystack.co"

    @Serializable
    data class InitializeTransactionRequest(
        val email: String,
        val amount: String, // in kobo
        val reference: String,
        val callback_url: String? = null,
        val metadata: Map<String, String> = emptyMap()
    )

    @Serializable
    data class InitializeTransactionResponse(
        val status: Boolean,
        val message: String,
        val data: TransactionData?
    )

    @Serializable
    data class TransactionData(
        val authorization_url: String,
        val access_code: String,
        val reference: String
    )

    @Serializable
    data class VerifyTransactionResponse(
        val status: Boolean,
        val message: String,
        val data: TransactionVerifyData?
    )

    @Serializable
    data class WebhookEvent(
        val event: String,
        val data: TransactionVerifyData
    )

    @OptIn(ExperimentalSerializationApi::class)
    @Serializable
    @JsonIgnoreUnknownKeys
    data class TransactionVerifyData(
        val id: Long,
        val reference: String,
        val amount: Int,
        val status: String,
        val domain: String,
        val paid_at: String?,
        val created_at: String,
        val message: String?,
        val receipt_number: String?,
        val gateway_response: String
    )

    suspend fun initializeTransaction(
        email: String,
        amount: Double,
        reference: String,
        callbackUrl: String? = null,
        metadata: Map<String, String> = emptyMap()
    ): InitializeTransactionResponse {

        val converter = CurrencyConverterService()
        val convAmountNgn = converter.convert(amount) ?: (amount * 1450.0)

        val amountInKobo = (convAmountNgn * 100).toInt().toString()

        val response = client.post("$baseUrl/transaction/initialize") {
            header(HttpHeaders.Authorization, "Bearer $secretKey")
            header(HttpHeaders.ContentType, ContentType.Application.Json.toString())
            setBody(InitializeTransactionRequest(
                email = email,
                amount = amountInKobo,
                reference = reference,
                callback_url = callbackUrl,
                metadata = metadata
            ))
        }

        return Json.decodeFromString<InitializeTransactionResponse>(response.bodyAsText())
    }

    suspend fun verifyTransaction(reference: String): VerifyTransactionResponse {
        val response = client.get("$baseUrl/transaction/verify/$reference") {
            header(HttpHeaders.Authorization, "Bearer $secretKey")
        }

        return Json.decodeFromString<VerifyTransactionResponse>(response.bodyAsText())
    }
}
