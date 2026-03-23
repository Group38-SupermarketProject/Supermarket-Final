package org.example

import database.Stock
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.transactions.transaction

object StockQueries {

    fun createStock(product_id: Int, shelf: String): Int {
        return transaction {
            Stock.insert {
                it[Stock.product_id] = product_id
                it[Stock.warehouse_id] = 1
                it[Stock.shelf] = shelf
                it[Stock.status_ordered] = false
            } get Stock.stock_id
        }
    }
}
