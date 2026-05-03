package database

/**
 * Represents product information from the database.
 *
 * Shares a lot of values with ProductData.
 * (Data classes don't allow inheritance so rewritten)
 * Also stores shelves that the stock is available in
 *
 * This is typically used in warehouse order picking
 */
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
