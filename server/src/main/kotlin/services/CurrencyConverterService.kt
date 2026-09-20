package com.apols.services

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.cio.CIO
import io.ktor.client.request.HttpRequestBuilder
import io.ktor.client.request.request
import io.ktor.client.statement.HttpResponse
import io.ktor.http.HttpMethod
import io.ktor.http.URLBuilder
import io.ktor.http.takeFrom
import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonIgnoreUnknownKeys

class CurrencyConverterService {
    private suspend fun getExchangeRate(): EurExchange? {
        val client = HttpClient(CIO) // No extra plugin needed

        try {
            val result = client.requestWithFallback(
                urls = listOf(
                    "https://latest.currency-api.pages.dev/v1/currency/eur.json",
                    "https://cdn.jsdelivr.net/v1/currency/eur.json"
                ),
                builder = {
                    method = HttpMethod.Get
                    // Add headers, body, etc. as usual
                },
                responseHandler = { response ->
                    // Process the successful response
                    response.body<EurExchange>()
                }
            )
            return result
        } catch (e: AllUrlsFailedException) {
            e.causes.forEach { it.printStackTrace() }
            return null
        }
    }

    suspend fun convert(price: Double): Double? {
        val exchange = getExchangeRate() ?: return null

        val usd = exchange.eur.usd
        val ngn = exchange.eur.ngn

        val convNgn = ngn/usd

        return price * convNgn
    }
}

/**
 * Exception thrown when all fallback URLs fail.
 */
class AllUrlsFailedException(causes: List<Throwable>) : Exception("All URLs failed") {
    val causes = causes.toList()
}

/**
 * Executes an HTTP request with automatic fallback to alternative URLs.
 *
 * @param urls List of URLs to try in order (first is primary).
 * @param builder Request configuration (same as in regular `request`).
 * @param responseHandler Function to process a successful response.
 * @return The result of `responseHandler` for the first successful URL.
 * @throws AllUrlsFailedException if all URLs fail (with all captured exceptions).
 */
suspend fun <T> HttpClient.requestWithFallback(
    urls: List<String>,
    builder: HttpRequestBuilder.() -> Unit,
    responseHandler: suspend (HttpResponse) -> T
): T {
    // Build a prototype request from the lambda (without a specific URL)
    val prototype = HttpRequestBuilder().apply(builder)
    val failures = mutableListOf<Throwable>()

    for (url in urls) {
        try {
            // Create a new request builder based on the prototype, but with the current URL
            val requestBuilder = HttpRequestBuilder().takeFrom(prototype).apply {
                this.url.takeFrom(URLBuilder(url))
            }

            val response = request(requestBuilder)

            // Consider only responses with status <500 as successful
            if (response.status.value < 500) {
                return responseHandler(response)
            } else {
                failures.add(ServerErrorException("HTTP ${response.status} from $url"))
            }
        } catch (e: Throwable) {
            failures.add(e)
        }
    }

    throw AllUrlsFailedException(failures)
}

// Helper exception for server errors (optional)
class ServerErrorException(message: String) : Exception(message)


@Serializable
data class EurExchange(
    val date: String,
    val eur: ExchangeRate
)

@OptIn(ExperimentalSerializationApi::class)
@Serializable
@JsonIgnoreUnknownKeys
data class ExchangeRate(
    val usd: Double,
    val ngn: Double,
    val xaf: Double
)
