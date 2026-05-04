package database

/**
 * Represents the data related to a product from the database.
 *
 * This is typically used on the index page to show all products,
 * Or on the product page where all details are shown
 */
data class ProductData(
    val product_id: Int,
    val product_name: String,
    val price: Double,
    val rating: Double,
    val category: String,
    val description: String,
    val image_path: String,
    val tags: String,
)
