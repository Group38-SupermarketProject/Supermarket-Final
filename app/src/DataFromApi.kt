/*Sends HTTP requests to the API and retrieves the JSON data*/
package org.example

import database.ApiProduct
import database.ProductApiResponse
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.engine.apache.Apache
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.get
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

/**
 * Shared HTTP client used for communicating with the external product API.
 *
 * The client is configured with:
 * - Apache engine for HTTP transport
 * - Kotlinx Serialization JSON support
 * - ignoreUnknownKeys = true to allow the API to include fields not present
 *   in the local data classes without causing deserialization errors.
 */
val client = HttpClient(Apache) {
    install(ContentNegotiation) {
        json(
            Json {
                ignoreUnknownKeys = true // Allow fields not in data class
            },
        )
    }
}

/**
 * Fetches product data from the external REST API.
 *
 * Sends a GET request to `https://dummyjson.com/products` and deserializes
 * the response into a [ProductApiResponse]. The function returns the list
 * of products contained in the response.
 *
 * @return A list of [ApiProduct] objects representing the products retrieved
 *         from the API.
 */
suspend fun DataFromApi(): List<ApiProduct> {
    val response: ProductApiResponse = client.get("https://dummyjson.com/products").body()
    return response.products
}
