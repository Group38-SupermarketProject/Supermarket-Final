package database

data class WarehouseOrderData(
    val order_id: Int,
    val status: database.OrderStatus,
    val products: List<WarehouseProductData>,
)
