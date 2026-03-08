import io.ktor.clinet.*
import io.ktor.client.call.*
import io.ktor.client.request.*
import ktor.client.engine.apache.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.serialization.kotlinx.json.*

import database.ApiProduct
import database.ProductData
import database.ProductApiResponse

// Establish client to send HTTP request for data
val client = HttpClient(Apache){
    install(ContentNegotiation) { json() }
}

// Retrieve data from the REST API
fun DataFromApi(): List<ApiProduct> {
    val response: ProductApiResponse = client.get("https://dummyjson.com/products").body()
    return response.products
}

