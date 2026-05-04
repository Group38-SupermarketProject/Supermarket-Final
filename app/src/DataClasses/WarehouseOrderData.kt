package database

/**
 * Represents a customer's order from the database.
 *
 * Shares a lot of attributes with orderData but is adapted
 * Stores warehouseProductData which allows extra information
 * Information such as shelf locations of stock and quantity
 *
 * This is typically used for the warehouse picking
 */
data class WarehouseOrderData(
    val order_id: Int,
    val status: database.OrderStatus,
    val products: List<WarehouseProductData>,
)
