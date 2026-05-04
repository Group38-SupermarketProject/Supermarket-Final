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

/**
 * Defines functions to be performed relating to orders.
 *
 * These can be applied throughout the whole site as there are functions for:
 * - Customers viewing their order details
 * - Warehouse staff viewing order detials during picking
 * - Marketing values being drawn from the OrderProducts tables
 */
object OrderQueries {
    /**
     * Retrieves all orders placed by a specific user, including full product details.
     *
     * Orders are grouped so each returned OrderData holds all related order and product details for that order
     *
     * @param userId The ID of the user whose orders should be returned.
     * @return A list of OrderData representing the user's order history.
     */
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

    /**
     * Retrieves a specific order returning all relevant details needed by the warehouse.
     *
     * Orders are grouped so each returned OrderData contains:
     * - The order ID
     * - The order status
     * - A list of all products in that order
     * - Shelf locations for each product's available stock
     * - Quantity of each item
     *
     * @param orderId The ID of the order which all the details should be returned for
     * @return A list of WarehouseOrderData representing the order details relevant to a picker.
     *
     * The returned list should either be empty or hold one set of data since order ID should be distinct
     */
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

    /**
     * Creates a new order, storing the products, user ID and way the user payed for the order
     *
     * @param userId The ID of the user whose orders should be returned.
     * @param paymentIntent_id The identifier related to the payment made for the order
     * @return the ID of the newly created order
     */
    fun createNewOrder(user_id: Int, paymentIntent_id: String): Int {
        return transaction {
            Orders.insert {
                it[Orders.user_id] = user_id
                it[Orders.status] = database.OrderStatus.ORDERED
                it[Orders.paymentIntent_id] = paymentIntent_id
            } get Orders.order_id
        }
    }

    /**
     * Adds a single product entry to an order.
     *
     * Each call inserts one row into the OrderProducts table.
     *
     * @param order_id The order to add the product to.
     * @param product_id The product being added.
     */
    fun addProductOrder(order_id: Int, product_id: Int) {
        transaction {
            OrderProducts.insert {
                it[OrderProducts.order_id] = order_id
                it[OrderProducts.product_id] = product_id
            }
        }
    }

    /**
     * Retrieves all orders without loading product details.
     *
     * Used for the picking list to display generic order details
     *
     * @return A list of OrderData with empty product lists.
     */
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

    /**
     * Retrieves the Stripe PaymentIntent ID associated with an order.
     *
     * @param orderId The order to look up.
     * @return The PaymentIntent ID, or null if not found.
     */
    fun getPaymentIntentId(orderId: Int): String? {
        return transaction {
            Orders
                .selectAll()
                .where { Orders.order_id eq orderId }
                .firstOrNull()
                ?.get(Orders.paymentIntent_id)
        }
    }

    /**
     * Retrieves all orders matching a specific status.
     *
     * @param status The status to filter by.
     * @return A list of OrderData with empty product lists.
     */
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

    /**
     * Updates the status of an order.
     *
     * @param order_id The order to update.
     * @param status The new status value.
     */
    fun UpdateStatus(order_id: Int, status: database.OrderStatus) {
        transaction {
            Orders.update({ Orders.order_id eq order_id }) {
                it[Orders.status] = status
            }
        }
    }

    /**
     * Function to get the sales data for the marketing page
     *
     * For each product, this calculates:
     * - Total units sold
     * - Total revenue
     * - Percentage of total sales
     *
     * If a limit is provided, only the most recent N orders are included.(used for trending calculations)
     *
     * @param limit Optional number of most recent orders to analyse.
     * @return A list of ProductSalesData with metrics related to sales of each product
     */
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

    /**
     * Finds all orders that contain at least one of the given product IDs.
     *
     * Part of the "Users who bought this also like..." algorithm
     *
     * @param product_ids The products to search for.
     * @return A list of order IDs containing those products.
     */
    fun getOrderContaining(product_ids: List<Int>): List<Int> {
        return transaction {
            OrderProducts
                .selectAll()
                .where { OrderProducts.product_id inList product_ids }
                .map { it[OrderProducts.order_id] }
                .distinct()
        }
    }

    /**
     * Retrieves all product IDs that appear in the given list of orders.
     *
     * The same product ID can have multiple occurences in return value
     *
     * Part of the "Users who bought this also like..." algorithm
     *
     * @param orderIds The orders to inspect.
     * @return A list of product IDs across those orders.
     */
    fun getProductsForOrders(orderIds: List<Int>): List<Int> {
        return transaction {
            OrderProducts
                .selectAll()
                .where { OrderProducts.order_id inList orderIds }
                .map { it[OrderProducts.product_id] }
        }
    }
}
