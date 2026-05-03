package database

/**
 * Represents data sumarised from the orderProducts database.
 *
 * Since each item in OrderProducts represents an item sale,
 * Statistics can be deduced about products using sums.
 * These all get stored here for ease of access throughout the marketing page
 *
 * This is typically used for marketing analytics
 */
data class ProductSalesData(
    val product_id: Int,
    val product_name: String,
    val category: String,
    val total_sold: Int,
    val total_revenue: Double,
    val percentage_sales: Double,
)
