package org.example

import database.Products
import database.toProductData
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.transactions.transaction

/**
* Contains functions for converting test/example product data from an API
*/
object ApiFunction {
    /**
     * Converts API product data into products for our database
     *
     * Gets API product data from DataFromAPI()
     * Maps between API products and products that match our database schema
     * Inserts each product into our products database
     */
    suspend fun ApiToDatabase() {
        val api_products = DataFromApi()
        val products = api_products.map { it.toProductData() }

        transaction {
            products.forEach { product ->
                Products.insert {
                    it[Products.product_id] = product.product_id
                    it[Products.product_name] = product.product_name
                    it[Products.price] = product.price
                    it[Products.rating] = product.rating
                    it[Products.category] = product.category
                    it[Products.description] = product.description
                    it[Products.image_path] = product.image_path
                    it[Products.tags] = product.tags
                }
            }
        }
    }
}
