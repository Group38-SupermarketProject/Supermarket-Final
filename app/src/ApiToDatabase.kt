/*Code to create database from DummyJSON API products*/
package org.example

import database.ProductData
import database.Products
import database.toProductData
import org.jetbrains.exposed.v1.jdbc.insert

import org.jetbrains.exposed.v1.core.*

import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.SchemaUtils
import org.jetbrains.exposed.v1.jdbc.transactions.transaction

object ApiFunction {

    suspend fun ApiToDatabase() {
        val api_products = DataFromApi()
        val products = api_products.map { it.toProductData() }

        transaction {
            products.forEach { product -> 
                Products.insert {
                    it[Products.product_id] = product.product_id
                    it[Products.copy_id] = product.copy_id
                    it[Products.product_name] = product.product_name
                    it[Products.price] = product.price
                    it[Products.rating] = product.rating
                    it[Products.category] = product.category
                    it[Products.description] = product.description
                    //it[Products.image_path] = product.image_path
                    it[Products.dietary_info] = product.dietary_info
                }
            }
        }
    }
}