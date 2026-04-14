package org.example
import database.OrderData
import database.OrderProducts
import database.Orders
import database.ProductData
import database.ProductSalesData
import database.Products
import database.Stock
import database.WarehouseOrderData
import database.WarehouseProductData
import org.jetbrains.exposed.v1.core.JoinType
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction

// Joins Orders table with Users table, filters it and
// returns a list of OrderData objects

object OrderQueries {

    fun getOrdersForUser(userId: Int): List<OrderData> {
        return transaction {
            val rows = Orders
                .join(OrderProducts, JoinType.INNER) {
                    Orders.order_id eq OrderProducts.order_id
                }
                .join(Products, JoinType.INNER) {
                    Products.product_id eq OrderProducts.product_id
                }.selectAll()
                .where { Orders.user_id eq userId }
                .toList()

            rows.groupBy { it[Orders.order_id] }
                .map { (orderId, group) ->
                    OrderData(
                        order_id = orderId,
                        status = group.first()[Orders.status],
                        products = group.map {
                            ProductData(
                                product_id = it[Products.product_id],
                                product_name = it[Products.product_name],
                                price = it[Products.price],
                                rating = it[Products.rating],
                                category = it[Products.category],
                                description = it[Products.description],
                                image_path = it[Products.image_path],
                            )
                        },
                    )
                }
        }
    }

    fun getOrdersForWarehouse(orderId: Int): List<WarehouseOrderData> {
        return transaction {
            val rows = Orders
                .join(OrderProducts, JoinType.INNER) {
                    Orders.order_id eq OrderProducts.order_id
                }
                .join(Products, JoinType.INNER) {
                    Products.product_id eq OrderProducts.product_id
                }
                .join(Stock, JoinType.INNER) {
                    Products.product_id eq Stock.product_id
                }.selectAll()
                .where { Orders.order_id eq orderId }
                .toList()

            rows.groupBy { it[Orders.order_id] }
                .map { (orderId, group) ->

                    val products = group
                        .groupBy { it[Products.product_id] }
                        .map { (_, productRows) ->

                            val quantity = productRows
                                .map { it[OrderProducts.id] } // primary key
                                .distinct()
                                .size

                            WarehouseProductData(
                                product_id = productRows.first()[Products.product_id],
                                product_name = productRows.first()[Products.product_name],
                                price = productRows.first()[Products.price],
                                rating = productRows.first()[Products.rating],
                                category = productRows.first()[Products.category],
                                description = productRows.first()[Products.description],
                                image_path = productRows.first()[Products.image_path],
                                shelf = productRows.map { it[Stock.shelf] },
                                quantity = quantity,
                            )
                        }

                    WarehouseOrderData(
                        order_id = orderId,
                        status = group.first()[Orders.status],
                        products = products,
                    )
                }
        }
    }

    fun createNewOrder(user_id: Int): Int {
        return transaction {
            Orders.insert {
                it[Orders.user_id] = user_id
                it[Orders.status] = database.OrderStatus.ORDERED
            } get Orders.order_id
        }
    }

    fun addProductOrder(order_id: Int, product_id: Int) {
        transaction {
            OrderProducts.insert {
                it[OrderProducts.order_id] = order_id
                it[OrderProducts.product_id] = product_id
            }
        }
    }

    fun getOrders(): List<OrderData> {
        return transaction {
            Orders.selectAll().map {
                OrderData(
                    order_id = it[Orders.order_id],
                    status = it[Orders.status],
                    products = emptyList(),
                )
            }
        }
    }

// Function to get the sales data for the marketing page
    fun getSalesData(): List<ProductSalesData> {
        return transaction {
            val rows = Orders
                .join(OrderProducts, JoinType.INNER){
                    Orders.order_id eq OrderProducts.order_id
                }
                .join(Products, JoinType.INNER){
                    Products.product_id eq OrderProducts.product_id
                }
                .selectAll()
                .toList()

            // Calculating revenue and num sold of each product
            rows.groupBy { it[Products.product_id] }
                .map { (_ , productRows) -> 

                    val totalSold = productRows.size
                    val totalRevenue = productRows.sumOf { it[Products.price] }
                

                // Store result of calc
                ProductSalesData(
                    // product_id and name will be the same, so we use the first in the list.
                    product_id = productRows.first()[Products.product_id],
                    product_name = productRows.first()[Products.product_name],
                    total_sold = totalSold,
                    total_revenue = totalRevenue
                )
            }
        }
    }
}
