package org.example

import database.ProductData
import database.Products
import org.jetbrains.exposed.v1.core.count
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.like
import org.jetbrains.exposed.v1.core.lowerCase
import org.jetbrains.exposed.v1.core.or
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction

/**
 * Provides database queries for handling products from the database.
 *
 * These queries are used throughout the application
 * for product listings, search results, and product detail pages.
 */
object ProductQueries {

      /**
     * Searches for products whose name or tags contain the given search term.
     *
     * The search is case‑insensitive and matches partial substrings.
     *
     * @param search The text to search for.
     * @return A list of ProductData for products matching the search criteria.
     */
    fun searchProducts(search: String): List<ProductData> {
        return transaction {
            Products.selectAll()
                .where {
                    Products.product_name.lowerCase() like "%${search.lowercase()}%" or
                        (Products.tags.lowerCase() like "%${search.lowercase()}%")
                }
                .map {
                    ProductData(
                        product_id = it[Products.product_id],
                        product_name = it[Products.product_name],
                        price = it[Products.price],
                        rating = it[Products.rating],
                        category = it[Products.category],
                        description = it[Products.description],
                        image_path = it[Products.image_path],
                        tags = it[Products.tags],
                    )
                }
        }
    }

      /**
     * Gets a product related to a specific product ID
     *
     * The search doesn't have to return a product
     *
     * @product_id the ID of the product to be found
     * @return The ProductData matching the ID or null if not found.
     */
    fun getProduct(productId: Int): ProductData? {
        return transaction {
            Products.selectAll()
                .where { Products.product_id eq productId }
                .map {
                    ProductData(
                        product_id = it[Products.product_id],
                        product_name = it[Products.product_name],
                        price = it[Products.price],
                        rating = it[Products.rating],
                        category = it[Products.category],
                        description = it[Products.description],
                        image_path = it[Products.image_path],
                        tags = it[Products.tags],
                    )
                }
                .singleOrNull()
        }
    }

      /**
     * gets all products from the database
     *
     * Best used for the product grid on the index page
     *
     * @return A list of ProductData representing all products
     */
    fun getAllProducts(): List<ProductData> {
        return transaction {
            Products.selectAll()
                .map {
                    ProductData(
                        product_id = it[Products.product_id],
                        product_name = it[Products.product_name],
                        price = it[Products.price],
                        rating = it[Products.rating],
                        category = it[Products.category],
                        description = it[Products.description],
                        image_path = it[Products.image_path],
                        tags = it[Products.tags],
                    )
                }
        }
    }

      /**
     * Find how many products there are in total in the database
     *
     * Mainly used for validation
     *
     * @return Number of products represented as a Long
     */
    fun totalProducts(): Long {
        return transaction {
            Products
                .selectAll()
                .count()
        }
    }

      /**
     * Checks if a product exists in the database given an ID
     *
     * @param product_id ID of the product being searched for
     * @return A Boolean, true if the produt exists, false otherwise
     */
    fun productExists(product_id: Int): Boolean {
        return transaction {
            Products.selectAll()
                .where {
                    (Products.product_id eq product_id)
                }
                .count() > 0
        }
    }
}
