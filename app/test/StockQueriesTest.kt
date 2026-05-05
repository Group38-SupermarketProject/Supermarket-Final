package test

import database.Products
import database.Stock
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.shouldBe
import org.example.StockQueries
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.SchemaUtils
import org.jetbrains.exposed.v1.jdbc.deleteAll
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction

class StockQueriesTest : FunSpec({

    beforeSpec {
        Database.connect(
            url = "jdbc:h2:mem:userlogin;DB_CLOSE_DELAY=-1;",
            driver = "org.h2.Driver",
        )

        transaction {
            SchemaUtils.create(Stock)
            SchemaUtils.create(Products)
        }
    }

    beforeTest {
        transaction {
            Stock.deleteAll()
            Products.deleteAll()

            Stock.insert {
                it[stock_id] = 1
                it[product_id] = 1
                it[shelf] = "2A"
            }

            Products.insert {
                it[product_id] = 1
                it[product_name] = "Red Apple"
                it[price] = 1.99
                it[rating] = 4.5
                it[category] = "Fruit"
                it[description] = "Fresh red apple"
                it[image_path] = "/img/apple.png"
                it[tags] = "fresh,fruit,red"
            }
        }
    }

    // createStock
    test("createStock should add stock to the database") {
        val id = StockQueries.createStock(2, "2A")
        val results = transaction { Stock.selectAll().count() }
        results shouldBe 2
    }

    // Get stock id
    test("Get stock ID for valid product") {
        val result_id = StockQueries.getStockId(1, "2A")
        result_id shouldBe 1
    }

    test("No stock ID for invalid stock") {
        val result_id = StockQueries.getStockId(4, "2A")
        result_id shouldBe null
    }

    test("No stock ID for non-existant product") {
        val result_id = StockQueries.getStockId(400, "2A")
        result_id shouldBe null
    }

    // delete stock
    test("Delete stock from database") {
        val id = StockQueries.deleteStock(1)
        val results = transaction { Stock.selectAll().count() }
        results shouldBe 0
    }

    test("Delete stock from database when empty doesn't cause an error") {
        val id = StockQueries.deleteStock(1)
        val id_2 = StockQueries.deleteStock(1)
        val results = transaction { Stock.selectAll().count() }
        results shouldBe 0
    }

    // Get all stock
    test("Gets stock correctly for a single product") {
        transaction {
            Stock.insert {
                it[product_id] = 1
                it[shelf] = "4C"
            }
        }

        val results = StockQueries.getAllStock()

        results.size shouldBe 1
        val product = results.first()

        product.product_id shouldBe 1
        product.product_name shouldBe "Red Apple"
        product.shelf shouldBe listOf("2A", "4C")
        product.quantity shouldBe 2
    }

    test("Handles no stock correctly") {
        transaction {
            Stock.deleteAll()
        }
        val results = StockQueries.getAllStock()
        results.shouldBeEmpty()
    }
})
