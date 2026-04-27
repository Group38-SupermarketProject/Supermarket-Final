package test

import org.example.StockQueries
import database.Stock
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldNotBeEmpty
import com.password4j.Password
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.SchemaUtils
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.update
import org.jetbrains.exposed.v1.jdbc.deleteWhere
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.deleteAll
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.or
import org.jetbrains.exposed.v1.core.lowerCase

class StockQueriesTest : FunSpec({

    beforeSpec {
        Database.connect(
            url = "jdbc:h2:mem:userlogin;DB_CLOSE_DELAY=-1;",
            driver = "org.h2.Driver"
        )

        transaction {
            SchemaUtils.create(Stock)
        }
    }

    beforeTest {
        transaction {
            Stock.deleteAll()

            Stock.insert {
                it[stock_id] = 1
                it[product_id] = 1
                it[shelf] = "2A"
            }
        }
    }

    // createStock
    test("createStock should add stock to the database") {
        val id = StockQueries.createStock(1,"2A")
        val results = transaction{Stock.selectAll().count()}
        results shouldBe 2
    }

    //Get stock id
    test("Get stock ID for valid product") {
        val result_id = StockQueries.getStockId(1,"2A")
        result_id shouldBe 1
    }

    test("No stock ID for invalid stock") {
        val result_id = StockQueries.getStockId(4,"2A")
        result_id shouldBe null
    }

    test("No stock ID for non-existant product") {
        val result_id = StockQueries.getStockId(400,"2A")
        result_id shouldBe null
    }

    //delete stock
    test("Delete stock from database") {
        val id = StockQueries.deleteStock(1)
        val results = transaction{Stock.selectAll().count()}
        results shouldBe 0
    }

    test("Delete stock from database when empty doesn't cause an error") {
        val id = StockQueries.deleteStock(1)
        val id_2 = StockQueries.deleteStock(1)
        val results = transaction{Stock.selectAll().count()}
        results shouldBe 0
    }
})