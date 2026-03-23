package database

data class OrderData(
    val order_id: Int,
    val status: database.order_status,
    val products: List<ProductData>,
)
