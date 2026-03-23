/*Sends HTTP requests to the API and retrieves the JSON data*/
package org.example

import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.request.*
import io.ktor.client.engine.apache.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.serialization.kotlinx.json.*
import kotlinx.serialization.json.Json

import database.ApiProduct
import database.ProductApiResponse

// Establish client to send HTTP request for data
val client = HttpClient(Apache) {
    install(ContentNegotiation) {
        json(
            Json {
                ignoreUnknownKeys = true // Allow fields not in data class
            },
        )
    }
}

// Retrieve data from the REST API
suspend fun DataFromApi(): List<ApiProduct> {
    val response: ProductApiResponse = client.get("https://dummyjson.com/products").body() // Doing products for now, but switch to groceries later
    return response.products
}
