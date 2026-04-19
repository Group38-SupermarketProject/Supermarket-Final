package database

data class ProductSalesData(
    val product_id: Int,
    val product_name: String,
    val category: String,
    val total_sold: Int,
    val total_revenue: Double,
    val percentage_sales: Double,
)
