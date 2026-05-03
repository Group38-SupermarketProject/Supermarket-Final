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
import org.jetbrains.exposed.v1.core.SortOrder
import org.jetbrains.exposed.v1.core.eq
import org.jetbrains.exposed.v1.core.inList
import org.jetbrains.exposed.v1.jdbc.insert
import org.jetbrains.exposed.v1.jdbc.selectAll
import org.jetbrains.exposed.v1.jdbc.transactions.transaction
import org.jetbrains.exposed.v1.jdbc.update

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
                .toSortedMap(compareByDescending { it })
                .map { (orderId, group) ->
                    val orderTotal = group.sumOf { it[Products.price] }

                    OrderData(
                        order_id = orderId,
                        status = group.first()[Orders.status],
                        products = group
                            .groupBy { it[Products.product_id] }
                            .toSortedMap()
                            .values
                            .mapIndexed { index, productRows ->
                                val first = productRows.first()
                                val quantity = productRows.size

                                ProductData(
                                    product_id = first[Products.product_id],
                                    product_name = first[Products.product_name],
                                    price = first[Products.price],
                                    rating = first[Products.rating],
                                    category = first[Products.category],
                                    description = if (index == 0) String.format("%.2f", orderTotal) else "",
                                    image_path = first[Products.image_path],
                                    tags = quantity.toString(),
                                )
                            },
                    )
                }
        }
    }

    fun getOrdersForWarehouse(orderId: Int): List<WarehouseOrderData> {
        return transaction {
            val productRows = Orders
                .join(OrderProducts, JoinType.INNER) {
                    Orders.order_id eq OrderProducts.order_id
                }
                .join(Products, JoinType.INNER) {
                    Products.product_id eq OrderProducts.product_id
                }
                .selectAll()
                .where { Orders.order_id eq orderId }
                .toList()

            // Extract product IDs in this order
            val productIds = productRows.map { it[Products.product_id] }.distinct()

            val stockRows = Stock
                .selectAll()
                .where { Stock.product_id inList productIds }
                .toList()

            // Group stock rows by product
            val stockByProduct = stockRows.groupBy { it[Stock.product_id] }

            val products = productRows
                .groupBy { it[Products.product_id] }
                .map { (productId, rowsForProduct) ->

                    // Quantity in order = number of OrderProducts rows
                    val quantity = rowsForProduct
                        .map { it[OrderProducts.id] }
                        .distinct()
                        .size

                    // Stock rows for this product
                    val shelvesForProduct = stockByProduct[productId].orEmpty()

                    // Count units per shelf
                    val shelfCounts = shelvesForProduct
                        .groupBy { it[Stock.shelf] }
                        .mapValues { (_, rows) -> rows.size }

                    // Expand shelves into repeated list
                    val shelfList = shelfCounts.flatMap { (shelf, count) ->
                        List(count) { shelf }
                    }

                    WarehouseProductData(
                        product_id = productId,
                        product_name = rowsForProduct.first()[Products.product_name],
                        price = rowsForProduct.first()[Products.price],
                        rating = rowsForProduct.first()[Products.rating],
                        category = rowsForProduct.first()[Products.category],
                        description = rowsForProduct.first()[Products.description],
                        image_path = rowsForProduct.first()[Products.image_path],
                        shelf = shelfList,
                        quantity = quantity,
                    )
                }

            listOf(
                WarehouseOrderData(
                    order_id = orderId,
                    status = productRows.first()[Orders.status],
                    products = products,
                ),
            )
        }
    }

    fun createNewOrder(user_id: Int, paymentIntent_id: String): Int {
        return transaction {
            Orders.insert {
                it[Orders.user_id] = user_id
                it[Orders.status] = database.OrderStatus.ORDERED
                it[Orders.paymentIntent_id] = paymentIntent_id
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

    fun getPaymentIntentId(orderId: Int): String? {
        return transaction {
            Orders
                .selectAll()
                .where { Orders.order_id eq orderId }
                .firstOrNull()
                ?.get(Orders.paymentIntent_id)
        }
    }

    fun getOrdersByStatus(status: database.OrderStatus): List<OrderData> {
        return transaction {
            Orders.selectAll().where { Orders.status eq status }.map {
                OrderData(
                    order_id = it[Orders.order_id],
                    status = it[Orders.status],
                    products = emptyList(),
                )
            }
        }
    }

    fun UpdateStatus(order_id: Int, status: database.OrderStatus) {
        transaction {
            Orders.update({ Orders.order_id eq order_id }) {
                it[Orders.status] = status
            }
        }
    }

    // Function to get the sales data for the marketing page
    fun getSalesData(limit: Int? = null): List<ProductSalesData> {
        return transaction {
            val rows = if (limit != null) {
                Orders
                    .join(OrderProducts, JoinType.INNER) {
                        Orders.order_id eq OrderProducts.order_id
                    }
                    .join(Products, JoinType.INNER) {
                        Products.product_id eq OrderProducts.product_id
                    }
                    .selectAll()
                    .orderBy(Orders.order_id, SortOrder.DESC)
                    .limit(limit)
                    .toList()
            } else {
                Orders
                    .join(OrderProducts, JoinType.INNER) {
                        Orders.order_id eq OrderProducts.order_id
                    }
                    .join(Products, JoinType.INNER) {
                        Products.product_id eq OrderProducts.product_id
                    }
                    .selectAll()
                    .toList()
            }

            val totalRows = rows.size

            // Calculating revenue and num sold of each product
            rows.groupBy { it[Products.product_id] }
                .map { (_, productRows) ->

                    val totalSold = productRows.size
                    val totalRevenue = productRows.sumOf { it[Products.price] }

                    // Store result of calc
                    ProductSalesData(
                        // product_id and name will be the same, so we use the first in the list.
                        product_id = productRows.first()[Products.product_id],
                        product_name = productRows.first()[Products.product_name],
                        category = productRows.first()[Products.category],
                        total_sold = totalSold,
                        total_revenue = totalRevenue,
                        percentage_sales = (totalSold.toDouble() / totalRows) * 100,
                    )
                }
        }
    }

    fun getOrderContaining(product_ids: List<Int>): List<Int> {
        return transaction {
            OrderProducts
                .selectAll()
                .where { OrderProducts.product_id inList product_ids }
                .map { it[OrderProducts.order_id] }
                .distinct()
        }
    }

    fun getProductsForOrders(orderIds: List<Int>): List<Int> {
        return transaction {
            OrderProducts
                .selectAll()
                .where { OrderProducts.order_id inList orderIds }
                .map { it[OrderProducts.product_id] }
        }
    }
}
