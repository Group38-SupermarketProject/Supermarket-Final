package test

import org.example.ProductQueries
import database.ProductData
import database.Products
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldBeEmpty
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.SchemaUtils
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.deleteAll

class ProductQueriesTest : FunSpec({

    beforeSpec {
        // Connect to in-memory H2 database
        Database.connect(
            url = "jdbc:h2:mem:test;DB_CLOSE_DELAY=-1;",
            driver = "org.h2.Driver"
        )

        transaction {
            SchemaUtils.create(Products)
        }
    }

    beforeTest {
        // Clean table before each test
        transaction {
            Products.deleteAll()
        }

        // Insert sample data
        transaction {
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

            Products.insert {
                it[product_id] = 2
                it[product_name] = "Green Apple"
                it[price] = 1.49
                it[rating] = 4.2
                it[category] = "Fruit"
                it[description] = "Crisp green apple"
                it[image_path] = "/img/green_apple.png"
                it[tags] = "fruit,green"
            }
        }
    }
    // Search products tests
    test("searchProducts should match by product_name (case-insensitive)") {
        val results = ProductQueries.searchProducts("apple")
        results shouldHaveSize 2
    }

    test("searchProducts should match by tags (case-insensitive)") {
        val results = ProductQueries.searchProducts("fresh")
        results shouldHaveSize 1
        results.first().product_name shouldBe "Red Apple"
    }

    test("searchProducts should return empty list when no matches") {
        val results = ProductQueries.searchProducts("nonexistent")
        results.shouldBeEmpty()
    }

    test("searchProducts should handle uppercase search input") {
        val results = ProductQueries.searchProducts("APPLE")
        results shouldHaveSize 2
    }

    test("searchProducts should handle partial search input") {
        val results = ProductQueries.searchProducts("app")
        results shouldHaveSize 2
    }

    // get products tests
    test("getProduct returns correct product when it exists") {
        val product = ProductQueries.getProduct(1)
        product?.product_name shouldBe "Red Apple"
    }

    test("getProduct returns null when product does not exist") {
        val product = ProductQueries.getProduct(500)
        product shouldBe null
    }

    // get all products test
    test("getAllProducts returns all products") {
        val products = ProductQueries.getAllProducts()
        products shouldHaveSize 2
    }

    test("getAllProducts returns empty list when table empty") {
        transaction { Products.deleteAll() }
        val products = ProductQueries.getAllProducts()
        products.shouldBeEmpty()
    }

    // total products test
    test("totalProducts returns correct count") {
        ProductQueries.totalProducts() shouldBe 2
    }

    test("totalProducts returns 0 when table empty") {
        transaction { Products.deleteAll() }
        ProductQueries.totalProducts() shouldBe 0
    }

    // product exists test
     test("productExists returns true when product exists") {
        ProductQueries.productExists(2) shouldBe true
    }

    test("productExists returns false when product does not exist") {
        ProductQueries.productExists(151) shouldBe false
    }

    test("productExists returns false for edge case, ID starts at 1") {
        ProductQueries.productExists(0) shouldBe false
    }
})

