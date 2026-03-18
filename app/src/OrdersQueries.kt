package org.example

import database.ProductData
import database.OrderData
import database.Products
import database.OrderProducts
import database.Orders
import database.order_status
import org.jetbrains.exposed.v1.core.JoinType
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.jetbrains.exposed.v1.jdbc.insert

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
                }
                .selectAll()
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
                                image_path = it[Products.image_path]
                            )
                        }
                    )
                }
        }
    }

    fun getAllOrders(): List<OrderData> {

        return transaction {

            val rows = Orders
                .join(OrderProducts, JoinType.INNER) {
                    Orders.order_id eq OrderProducts.order_id
                }
                .join(Products, JoinType.INNER) {
                    Products.product_id eq OrderProducts.product_id
                }
                .selectAll()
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
                                image_path = it[Products.image_path]
                            )
                        }
                    )
                }
        }
    }

    fun createNewOrder(user_id: Int): Int {

        return transaction {

            Orders.insert {
                it[Orders.user_id] = user_id
                it[Orders.status] = order_status.PAID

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
}