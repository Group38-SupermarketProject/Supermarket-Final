package org.example

import database.Products
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.like
import org.jetbrains.exposed.v1.core.lowerCase
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction

object ProductQueries {

    fun searchProducts(search: String): List<ProductData> {

        return transaction {

            Products.selectAll()
                .where { Products.product_name.lowerCase() like "${search.lowercase()}%" }
                .map {

                    ProductData(
                        product_id = it[Products.product_id],
                        copy_id = it[Products.copy_id],
                        product_name = it[Products.product_name],
                        price = it[Products.price],
                        rating = it[Products.rating],
                        category = it[Products.category],
                        description = it[Products.description],
                        dietary_info = it[Products.dietary_info]
                    )
                }
        }
    }

    fun getProduct(productId: Int): ProductData? {

        return transaction {

            Products.selectAll()
                .where { Products.product_id eq productId }
                .map {

                    ProductData(
                        product_id = it[Products.product_id],
                        copy_id = it[Products.copy_id],
                        product_name = it[Products.product_name],
                        price = it[Products.price],
                        rating = it[Products.rating],
                        category = it[Products.category],
                        description = it[Products.description],
                        dietary_info = it[Products.dietary_info]
                    )
                }
                .singleOrNull()
        }
    }

    fun getAllProducts(): List<ProductData> {

        return transaction {

            Products.selectAll()
                .map {

                    ProductData(
                        product_id = it[Products.product_id],
                        copy_id = it[Products.copy_id],
                        product_name = it[Products.product_name],
                        price = it[Products.price],
                        rating = it[Products.rating],
                        category = it[Products.category],
                        description = it[Products.description],
                        dietary_info = it[Products.dietary_info]
                    )
                }
        }
    }
}