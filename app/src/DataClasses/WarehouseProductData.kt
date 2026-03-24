package database

data class WarehouseProductData(
    val product_id: Int,
    val product_name: String,
    val price: Double,
    val rating: Double,
    val category: String,
    val description: String,
    val image_path: String,
    val shelf: List<String>,
    val quantity: Int,
)
