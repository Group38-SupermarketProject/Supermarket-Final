package org.example

import database.Stock
import org.jetbrains.exposed.v1.core.and
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.deleteWhere
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll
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

    fun deleteStock(stock_id: Int) {
        transaction {
            Stock.deleteWhere { Stock.stock_id eq stock_id }
        }
    }
}
