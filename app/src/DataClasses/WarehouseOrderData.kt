package database

data class WarehouseOrderData(
    val order_id: Int,
    val status: database.order_status,
    val products: List<WarehouseProductData>,
)
