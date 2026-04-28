package test

import database.OrderProducts
import database.OrderStatus
import database.Orders
import database.Products
import database.Stock
import io.kotest.core.spec.style.FunSpec
import io.kotest.matchers.collections.shouldHaveSize
import io.kotest.matchers.shouldBe
import org.example.OrderQueries
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.Database
import org.jetbrains.exposed.v1.jdbc.SchemaUtils
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction

class OrderQueriesTest : FunSpec({

    beforeSpec {
        Database.connect(
            "jdbc:h2:mem:test;DB_CLOSE_DELAY=-1;",
            driver = "org.h2.Driver",
        )
    }

    beforeTest {
        transaction {
            SchemaUtils.drop(Orders, OrderProducts, Products, Stock)
            SchemaUtils.create(Orders, OrderProducts, Products, Stock)

            // Generate test values
            Products.insert {
                it[product_id] = 1
                it[product_name] = "Blush"
                it[price] = 10.0
                it[rating] = 5.0
                it[category] = "Beauty"
                it[description] = "pallet of blush"
                it[image_path] = "/image test"
                it[tags] = "tags"
            }
            Products.insert {
                it[product_id] = 2
                it[product_name] = "couch"
                it[price] = 2000.0
                it[rating] = 4.0
                it[category] = "Furniture"
                it[description] = "Big couch to sit on"
                it[image_path] = "/test image 2"
                it[tags] = "tags"
            }

            val order1 = Orders.insert {
                it[user_id] = 3
                it[status] = OrderStatus.ORDERED
                it[paymentIntent_id] = "test id"
            } get Orders.order_id

            val order2 = Orders.insert {
                it[user_id] = 4
                it[status] = OrderStatus.SHIPPING
                it[paymentIntent_id] = "tester id 2"
            } get Orders.order_id

            OrderProducts.insert {
                it[OrderProducts.order_id] = order1
                it[product_id] = 1
            }

            OrderProducts.insert {
                it[OrderProducts.order_id] = order1
                it[product_id] = 1
            }

            OrderProducts.insert {
                it[OrderProducts.order_id] = order1
                it[product_id] = 2
            }

            OrderProducts.insert {
                it[OrderProducts.order_id] = order2
                it[product_id] = 2
            }

            repeat(3) {
                Stock.insert {
                    it[product_id] = 1
                    it[shelf] = "2A"
                }
            }

            Stock.insert {
                it[product_id] = 1
                it[shelf] = "5B"
            }

            repeat(2) {
                Stock.insert {
                    it[product_id] = 2
                    it[shelf] = "9C"
                }
            }
        }
    }

    test("getOrdersForUser returns the correct products for that order") {
        val orders = OrderQueries.getOrdersForUser(3)
        orders.size shouldBe 1
        orders.first().products.map { it.product_id } shouldBe listOf(1, 1, 2)
    }

    test("getOrdersForWarehouse returns correct shelf and quantity info") {
        val warehouse = OrderQueries.getOrdersForWarehouse(1)
        val product = warehouse.first().products.first { it.product_id == 1 }

        product.quantity shouldBe 2
        product.shelf.sorted() shouldBe listOf("2A", "2A", "2A", "5B")
    }

    test("getOrders returns all order") {
        val orders = OrderQueries.getOrders()
        orders.size shouldBe 2
    }

    test("getOrdersByStatus filters correctly") {
        val shipped = OrderQueries.getOrdersByStatus(OrderStatus.SHIPPING)
        shipped.size shouldBe 1
        shipped.first().status shouldBe OrderStatus.SHIPPING
    }

    test("UpdateStatus updates the order status") {
        OrderQueries.UpdateStatus(1, OrderStatus.SHIPPING)
        val updated = transaction { Orders.selectAll().where { Orders.status eq OrderStatus.SHIPPING }.toList() }
        updated shouldHaveSize 2
    }

    test("getSalesData calculates total number of that product sold correctly") {
        val sales = OrderQueries.getSalesData()

        val blush = sales.first { it.product_id == 1 }
        val couch = sales.first { it.product_id == 2 }

        blush.total_sold shouldBe 2
        couch.total_sold shouldBe 2 // 1 in each order
    }

    test("getOrderContaining returns all order IDs containing a given product ID") {
        val result = OrderQueries.getOrderContaining(listOf(1))
        result shouldBe listOf(1)
    }

    test("getProductsForOrders returns all product IDs for a given order") {
        val result = OrderQueries.getProductsForOrders(listOf(1))
        result shouldBe listOf(1, 1, 2)
    }
})
