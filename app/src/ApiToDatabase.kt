/*Code to create database from DummyJSON API products*/

import database.ApiProduct
import database.ProductData
import database.ProductApiResponse
import database.Products

import io.ktor.client.*
import io.ktor.client.call.*
import io.ktor.client.request.*
import io.ktor.client.engine.apache.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.serialization.kotlinx.json.*

import org.jetbrains.exposed.sql.*
import org.jetbrains.exposed.sql.transactions.transaction

fun ApiToDatabase() {
    val api_products = DataFromApi()
    val products = api_products.map { it.toProductData() }

    transaction {
        products.forEach { product -> 
            Products.insert {
                it[product_id] = product.product_id
                it[copy_id] = product.copy_id
                it[product_name] = product.product_name
                it[price] = product.price
                it[rating] = product.rating
                it[category] = product.category
                it[description] = product.description
                it[image_path] = product.image_path
                it[dietary_info] = product.dietary_info
            }
        }
    }
}