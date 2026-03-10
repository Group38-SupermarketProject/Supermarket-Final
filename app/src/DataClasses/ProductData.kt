package database

data class ProductData(
    val product_id: Int,
    val copy_id: Int,
    val product_name: String,
    val price: Double,
    val rating: Double,
    val category: String,
    val description: String,
    //val image_path: String,
    val dietary_info: String
)