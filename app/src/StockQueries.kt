package org.example

import database.Products
import database.Stock
import database.WarehouseProductData
import org.jetbrains.exposed.v1.core.JoinType
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.deleteWhere
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction

/**
 * Provides fucntions managing the stock database
 *
 * Each stock entry links a product to a physical shelf location.
 * These queries are used by warehouse picking features.
 */
object StockQueries {

    /**
     * Creates a new stock entry for a product on a specific shelf.
     *
     * @param product_id The ID pf the product being assigned to a shelf.
     * @param shelf The shelf stock is being stored on (e.g., "A3", "B12").
     * @return The generated stock ID for the new entry.
     */
    fun createStock(product_id: Int, shelf: String): Int {
        return transaction {
            Stock.insert {
                it[Stock.product_id] = product_id
                it[Stock.shelf] = shelf
            } get Stock.stock_id
        }
    }

    /**
     * Retrieves the stock ID for a product located on a specific shelf.
     *
     * @param product_id The product ID of the product being searched for.
     * @param shelf The shelf where the product is stored.
     * @return The stock ID if found, otherwise null.
     */
    fun getStockId(product_id: Int, shelf: String): Int? {
        return transaction {
            Stock
                .selectAll()
                .where { (Stock.product_id eq product_id) and (Stock.shelf eq shelf) }
                .limit(1)
                .firstOrNull()
                ?.get(Stock.stock_id)
        }
    }

    /**
     * Deletes a stock entry by its ID.
     *
     * Used when stock is picked and removed from the storage
     *
     * @param stock_id The ID of the stock entry to delete.
     */
    fun deleteStock(stock_id: Int) {
        transaction {
            Stock.deleteWhere { Stock.stock_id eq stock_id }
        }
    }

    /**
     * Gets all stock entries for each product
     *
     * Used when Inventory is being checked
     *
     * @return The list of all product data including how many are in stock and which shelves they're stored in
     */
    fun getAllStock(): List<WarehouseProductData> {
        return transaction {
            val stock = Stock.join(Products, JoinType.INNER) {
                Products.product_id eq Stock.product_id
            }.selectAll().toList()
            stock
                .groupBy { it[Stock.product_id] }
                .map { (product_id, stockRows) ->

                    val product = stockRows.first()
                    val shelfList = stockRows.map { it[Stock.shelf] }

                    WarehouseProductData(
                        product_id = product_id,
                        product_name = product[Products.product_name],
                        price = product[Products.price],
                        rating = product[Products.rating],
                        category = product[Products.category],
                        description = product[Products.description],
                        image_path = product[Products.image_path],
                        shelf = shelfList,
                        quantity = shelfList.size,
                    )
                }
        }
    }
}
