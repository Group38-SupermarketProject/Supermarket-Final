package database

data class OrderData(
    val order_id: Int,
    val status: database.OrderStatus,
    val products: List<ProductData>,
)
