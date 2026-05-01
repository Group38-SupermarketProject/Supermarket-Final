package database

/**
 * Represents a singluar order's data from the database.
 *
 * This is typically used when users view their previous orders
 */
data class OrderData(
    val order_id: Int,
    val status: database.OrderStatus,
    val products: List<ProductData>,
)
